package expo.modules.tvsystem

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.Display
import android.view.WindowManager

/** منطق النظام للواجهة (بدون أي اعتماد على Expo): التطبيقات، الأيقونات، الإعدادات، الشاشة، معلومات الجهاز */
@SuppressLint("QueryPermissionsNeeded")
class TvSys(private val ctx: Context) {

    data class AppInfo(val pkg: String, val label: String, val tv: Boolean, val system: Boolean)

    /** كل التطبيقات القابلة للتشغيل: تطبيقات التلفزيون (Leanback) وتطبيقات الجوال العادية */
    fun apps(): List<AppInfo> {
        val pm = ctx.packageManager
        val out = LinkedHashMap<String, AppInfo>()
        fun scan(category: String, tv: Boolean) {
            val i = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (ri in pm.queryIntentActivities(i, 0)) {
                val p = ri.activityInfo.packageName
                if (p == ctx.packageName) continue
                val sys = (ri.activityInfo.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                val cur = out[p]
                out[p] = AppInfo(p, ri.loadLabel(pm).toString(), tv || (cur?.tv ?: false), sys)
            }
        }
        scan(Intent.CATEGORY_LEANBACK_LAUNCHER, true)
        scan(Intent.CATEGORY_LAUNCHER, false)
        return out.values.sortedBy { it.label.lowercase() }
    }

    /** أيقونة التطبيق الرسمية كـPNG بـbase64 */
    fun icon(pkg: String, size: Int): String? {
        return try {
            val d = ctx.packageManager.getApplicationIcon(pkg)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            d.setBounds(0, 0, size, size); d.draw(c)
            val bos = java.io.ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
            android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.NO_WRAP)
        } catch (_: Exception) { null }
    }

    fun launch(pkg: String): Boolean {
        val pm = ctx.packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { ctx.startActivity(i); true } catch (_: Exception) { false }
    }

    fun uninstall(pkg: String): Boolean = startNew(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
    fun appDetails(pkg: String): Boolean = startNew(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    fun openUrl(url: String): Boolean = startNew(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    fun openAction(action: String): Boolean = startNew(Intent(action))

    private fun startNew(i: Intent): Boolean {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { ctx.startActivity(i); true } catch (_: Exception) { false }
    }

    // ---- الإعدادات الحقيقية: Settings.Global / Secure / System ----
    fun canWriteSecure(): Boolean = ctx.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED
    fun canWriteSystem(): Boolean = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)

    fun get(ns: String, key: String): String? = try {
        val r = ctx.contentResolver
        when (ns) { "global" -> Settings.Global.getString(r, key); "secure" -> Settings.Secure.getString(r, key); else -> Settings.System.getString(r, key) }
    } catch (_: Exception) { null }

    /** يرجع "ok" أو سبب الفشل: NO_PERMISSION / ERROR */
    fun put(ns: String, key: String, value: String): String = try {
        val r = ctx.contentResolver
        val ok = when (ns) { "global" -> Settings.Global.putString(r, key, value); "secure" -> Settings.Secure.putString(r, key, value); else -> Settings.System.putString(r, key, value) }
        if (ok) "ok" else "ERROR"
    } catch (_: SecurityException) { "NO_PERMISSION" } catch (_: Exception) { "ERROR" }

    fun requestWriteSystem(): Boolean = startNew(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}")))

    // ---- الشاشة ----
    data class Mode(val id: Int, val w: Int, val h: Int, val fps: Float)

    @Suppress("DEPRECATION")
    private fun display(): Display = (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay

    fun modes(): List<Mode> = display().supportedModes.map { Mode(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate) }
    fun currentMode(): Mode? = display().mode?.let { Mode(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate) }
    fun hdrTypes(): List<Int> = try { display().hdrCapabilities?.supportedHdrTypes?.toList() ?: emptyList() } catch (_: Exception) { emptyList() }
    fun densityDpi(): Int = ctx.resources.displayMetrics.densityDpi

    /** يفرض وضع شاشة (دقة + هيرتز) لنافذة الواجهة؛ يتغير وضع شاشة التلفزيون ما دامت الواجهة بالأمام */
    fun setPreferredMode(activity: Activity?, modeId: Int): Boolean {
        val a = activity ?: return false
        a.runOnUiThread { val w = a.window; val p = w.attributes; p.preferredDisplayModeId = modeId; w.attributes = p }
        return true
    }

    // ---- معلومات الجهاز (حقيقية) ----
    fun info(): Map<String, Any?> {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val st = StatFs(Environment.getDataDirectory().path)
        @Suppress("DEPRECATION") val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION") val wi = try { wm.connectionInfo } catch (_: Exception) { null }
        val ipInt = wi?.ipAddress ?: 0
        val ip = if (ipInt != 0) "${ipInt and 0xff}.${ipInt shr 8 and 0xff}.${ipInt shr 16 and 0xff}.${ipInt shr 24 and 0xff}" else ""
        return mapOf(
            "model" to Build.MODEL, "brand" to Build.MANUFACTURER, "device" to Build.DEVICE, "android" to Build.VERSION.RELEASE,
            "sdk" to Build.VERSION.SDK_INT, "patch" to (if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH else ""),
            "build" to Build.DISPLAY, "ip" to ip, "ssid" to (wi?.ssid ?: "").trim('"'), "rssi" to (wi?.rssi ?: 0), "linkMbps" to (wi?.linkSpeed ?: 0),
            "ramTotal" to mi.totalMem, "ramFree" to mi.availMem,
            "storageTotal" to st.totalBytes, "storageFree" to st.availableBytes,
        )
    }
}
