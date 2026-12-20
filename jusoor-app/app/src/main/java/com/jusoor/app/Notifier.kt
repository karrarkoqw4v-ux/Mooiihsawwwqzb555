package com.jusoor.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person

object Notifier {
    private const val CH = "jusoor_events"
    private const val CALLS = "jusoor_calls_v2"

    private fun ensure(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH) == null) nm.createNotificationChannel(NotificationChannel(CH, "Jusoor", NotificationManager.IMPORTANCE_HIGH))
        if (nm.getNotificationChannel(CALLS) == null) nm.createNotificationChannel(NotificationChannel(CALLS, "Calls", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
            enableVibration(true); vibrationPattern = longArrayOf(0, 800, 600, 800)
        })
    }

    fun bmp(key: String, circle: Boolean = false): Bitmap? = try {
        val b = when {
            key.startsWith("f:") -> BitmapFactory.decodeFile(key.removePrefix("f:"), BitmapFactory.Options().apply { inSampleSize = 2 })
            Imgs.ids[key] != null -> BitmapFactory.decodeResource(Store.ctx.resources, Imgs.ids[key]!!)
            else -> null
        }
        if (b != null && circle) {
            val s = minOf(b.width, b.height); val o = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); val cv = Canvas(o); val p = Paint(Paint.ANTI_ALIAS_FLAG)
            cv.drawCircle(s / 2f, s / 2f, s / 2f, p); p.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
            cv.drawBitmap(b, (s - b.width) / 2f, (s - b.height) / 2f, p); o
        } else b
    } catch (_: Throwable) { null }

    private fun open(c: Context, id: Int, route: String, a: String, b: String = "", extra: String = ""): PendingIntent =
        PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("nr", route).putExtra("na", a).putExtra("nb", b).putExtra("nx", extra), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun post(id: Int, title: String, text: String, avatar: String = "", image: String = "", route: String = "", a: String = "", b: String = "") {
        try {
            val c = Store.ctx; ensure(c)
            val nb = NotificationCompat.Builder(c, CH).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(text).setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_ALL).setContentIntent(open(c, id, route, a, b)).setCategory(NotificationCompat.CATEGORY_MESSAGE)
            if (avatar.isNotEmpty()) bmp(avatar, true)?.let { nb.setLargeIcon(it) }
            val pic = if (image.isNotEmpty()) bmp(image) else null
            if (pic != null) nb.setStyle(NotificationCompat.BigPictureStyle().bigPicture(pic).setSummaryText(text)) else nb.setStyle(NotificationCompat.BigTextStyle().bigText(text))
            if (android.os.Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)
                NotificationManagerCompat.from(c).notify(id, nb.build())
        } catch (_: Throwable) {}
    }

    fun call(name: String, avatar: String, video: Boolean) {
        try {
            val c = Store.ctx; ensure(c)
            val ans = open(c, 9001, "call", "", "", "answer"); val dec = open(c, 9002, "call", "", "", "decline")
            val nb = NotificationCompat.Builder(c, CALLS).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(name).setContentText(if (video) "مكالمة فيديو واردة" else "مكالمة صوتية واردة")
                .setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_CALL).setOngoing(true).setAutoCancel(false)
                .setFullScreenIntent(ans, true).setContentIntent(ans)
                .addAction(0, "رفض", dec).addAction(0, "رد", ans)
            if (avatar.isNotEmpty()) bmp(avatar, true)?.let { nb.setLargeIcon(it) }
            if (android.os.Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)
                NotificationManagerCompat.from(c).notify(9001, nb.build())
        } catch (_: Throwable) {}
    }

    fun cancel(id: Int) { try { NotificationManagerCompat.from(Store.ctx).cancel(id) } catch (_: Throwable) {} }
}

class SyncService : Service() {
    override fun onBind(i: Intent?): IBinder? = null
}
