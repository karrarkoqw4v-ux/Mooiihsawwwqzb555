package com.jusoor.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifier {
    private const val CH = "jusoor_events"
    private fun ensure(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH) == null) nm.createNotificationChannel(NotificationChannel(CH, "Jusoor", NotificationManager.IMPORTANCE_HIGH))
        if (nm.getNotificationChannel("jusoor_sync") == null) nm.createNotificationChannel(NotificationChannel("jusoor_sync", "Sync", NotificationManager.IMPORTANCE_MIN))
    }

    fun post(id: Int, title: String, text: String) {
        try {
            val c = Store.ctx; ensure(c)
            val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(c, CH).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(text).setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_ALL).setContentIntent(pi).build()
            if (c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED || android.os.Build.VERSION.SDK_INT < 33)
                NotificationManagerCompat.from(c).notify(id, n)
        } catch (_: Throwable) {}
    }

    fun ongoing(c: Context): android.app.Notification {
        ensure(c)
        return NotificationCompat.Builder(c, "jusoor_sync").setSmallIcon(R.mipmap.ic_launcher).setContentTitle("Jusoor").setContentText("متصل").setOngoing(true).setPriority(NotificationCompat.PRIORITY_MIN).build()
    }
}

class SyncService : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        try { startForeground(7001, Notifier.ongoing(this), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) } catch (_: Throwable) { try { startForeground(7001, Notifier.ongoing(this)) } catch (_: Throwable) {} }
        return START_STICKY
    }
}
