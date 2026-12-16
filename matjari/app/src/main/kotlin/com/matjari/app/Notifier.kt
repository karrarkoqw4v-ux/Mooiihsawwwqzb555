package com.matjari.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** إشعارات التطبيق: باسم التطبيق وبصورته */
object Notifier {
    const val CH = "matjari_news"; const val CH_SVC = "matjari_service_quiet"

    fun channels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "إعلانات وإشعارات متجري", NotificationManager.IMPORTANCE_HIGH).apply { description = "إعلانات الإدارة والرسائل والطلبات" })
        runCatching { nm.deleteNotificationChannel("matjari_service") }
        nm.createNotificationChannel(NotificationChannel(CH_SVC, "الاتصال بالخلفية (يمكن إخفاؤه)", NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_SECRET; setSound(null, null); enableVibration(false) })
    }

    fun appIcon(ctx: Context): Bitmap? = runCatching {
        val d = ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher)!!
        val b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888); val c = Canvas(b); d.setBounds(0, 0, 192, 192); d.draw(c); b
    }.getOrNull()

    fun allowed(ctx: Context) = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(ctx: Context, id: Int, title: String, text: String, image: Bitmap? = null) {
        if (!allowed(ctx)) return
        channels(ctx)
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notif).setLargeIcon(appIcon(ctx)).setContentTitle(title).setContentText(text)
            .setStyle(if (image != null) NotificationCompat.BigPictureStyle().bigPicture(image).setSummaryText(text) else NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_ALL).setAutoCancel(true).setContentIntent(open).setSubText("متجري")
        ctx.getSystemService(NotificationManager::class.java).notify(id, b.build())
    }
}

/** خدمة تبقى متصلة بقاعدة البيانات (SSE) وتصدر إشعاراً فورياً عند نشر إعلان أو وصول رسالة */
class NotifyService : Service() {
    private var job: Job? = null
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notifier.channels(this)
        val n = NotificationCompat.Builder(this, Notifier.CH_SVC).setSmallIcon(R.drawable.ic_notif).setContentTitle("متجري").setPriority(NotificationCompat.PRIORITY_MIN).setSilent(true).setShowWhen(false).setVisibility(NotificationCompat.VISIBILITY_SECRET).setOngoing(false).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(77, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(77, n)
        if (job == null) job = CoroutineScope(Dispatchers.IO + SupervisorJob()).launch { loop() }
        return START_STICKY
    }
    override fun onDestroy() { job?.cancel(); super.onDestroy() }

    private suspend fun loop() {
        val cfg = AuthConfig(this); val store = SessionStore(this); val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        while (currentCoroutineContext().isActive) {
            try {
                var u = store.load() ?: run { delay(15000); null } ?: continue
                if (!cfg.cloud || u.provider == "local") { stopSelf(); return }
                u = runCatching { Auth.refresh(cfg, u).also { store.save(it) } }.getOrDefault(u)
                val admin = Auth.isAdminName(u.username)
                coroutineScope {
                if (admin) launch { try { stream(cfg.dbUrl, "adminEvents", u.idToken, true) { _, o ->
                    if (prefs.getBoolean("adminNotify", true)) {
                        val who = o.optString("name").ifEmpty { o.optString("username") }
                        if (o.optString("title").isNotEmpty()) Notifier.show(this@NotifyService, (o.optLong("ts") % 100000).toInt() + 5000, o.optString("title"), o.optString("text"), null) else when (o.optString("type")) {
                            "signup" -> Notifier.show(this@NotifyService, (o.optLong("ts") % 100000).toInt() + 5000, "مستخدم جديد سجّل", "$who (@${o.optString("username")}) أنشأ حساباً في متجري", null)
                            "login" -> Notifier.show(this@NotifyService, (o.optLong("ts") % 100000).toInt() + 5000, "تسجيل دخول", "$who دخل إلى التطبيق", null)
                            "install" -> Notifier.show(this@NotifyService, (o.optLong("ts") % 100000).toInt() + 5000, "تنزيل جديد", "شخص جديد نزّل التطبيق وفتحه", null)
                        }
                    } } } catch (e: CancellationException) { throw e } catch (e: Exception) { } }
                stream(cfg.dbUrl, "broadcasts", u.idToken, true) { id, o -> if (o.optBoolean("active", true) && o.optBoolean("notify", true) && prefs.getBoolean("showBroadcast", true)) Notifier.show(this@NotifyService, id.hashCode(), o.optString("title"), o.optString("text").ifEmpty { "إعلان جديد من الإدارة" }, o.optString("img").takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it) }) }
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { }
            delay(5000)
        }
    }

    /** يقرأ تدفق الأحداث؛ أول دفعة هي الحالة الحالية فنتجاهلها ونُشعر بما يأتي بعدها فقط */
    private suspend fun stream(db: String, path: String, token: String, newOnly: Boolean, onNew: (String, JSONObject) -> Unit) = withContext(Dispatchers.IO) {
        val c = URL("$db/$path.json?auth=$token").openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "text/event-stream"); c.connectTimeout = 15000; c.readTimeout = 0
        if (c.responseCode != 200) throw Exception("sse ${c.responseCode}")
        val seen = HashSet<String>(); var first = true; var event = ""
        c.inputStream.bufferedReader().useLines { lines ->
            for (l in lines) {
                if (!isActive) break
                if (l.startsWith("event:")) event = l.removePrefix("event:").trim()
                else if (l.startsWith("data:") && (event == "put" || event == "patch")) {
                    val d = runCatching { JSONObject(l.removePrefix("data:").trim()) }.getOrNull() ?: continue
                    val p = d.optString("path"); val data = d.opt("data")
                    if (p == "/" && data is JSONObject) data.keys().forEach { k -> val o = data.optJSONObject(k); if (o != null && seen.add(k) && !first) onNew(k, o) }
                    else if (p.count { it == '/' } == 1 && data is JSONObject) { val k = p.trim('/'); if (seen.add(k) && !first) onNew(k, data) }
                    if (p == "/") first = false
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (AuthConfig(ctx).cloud && SessionStore(ctx).load() != null && ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE).getBoolean("pushOn", true)) runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, NotifyService::class.java)) }
    }
}
