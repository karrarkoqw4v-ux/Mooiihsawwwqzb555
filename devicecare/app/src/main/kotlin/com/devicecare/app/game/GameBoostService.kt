package com.devicecare.app.game

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.devicecare.app.MainActivity
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Perms
import com.devicecare.app.core.Prefs
import com.devicecare.app.engine.GamePlanner
import com.devicecare.app.perf.Boost
import com.devicecare.app.perf.QuickScan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Focus session for one game. On start it (optionally) silences notifications, pins the refresh
 * rate, stops background processes and cuts the internet of every other app. It watches the game
 * and, when the game closes, puts everything back. The original values are saved in [Prefs] so
 * they can be restored even if the process dies.
 */
class GameBoostService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private lateinit var prefs: Prefs

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> endSession("أوقفت وضع التركيز")
            ACTION_START -> intent.getStringExtra(EXTRA_PKG)?.let { begin(it) }
        }
        return START_NOT_STICKY
    }

    private fun channel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "وضع التركيز على اللعبة", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(text: String): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, GameBoostService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("وضع التركيز شغّال")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(0, "إيقاف وإرجاع كل شي", stop)
            .build()
    }

    private fun notify(text: String) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, notification(text))
    }

    private fun begin(game: String) {
        if (job?.isActive == true) return
        channel()
        ServiceCompat.startForeground(this, NOTIF_ID, notification("يجهّز الجهاز للعبة…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        prefs.sessionActive = true
        BoostState.flow.value = BoostInfo(active = true, pkg = game)
        job = scope.launch {
            val notes = ArrayList<String>()
            var hz = 0f
            var dnd = false
            val tuner = DisplayTuner(this@GameBoostService, prefs)

            if (prefs.silenceNotifications) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.isNotificationPolicyAccessGranted) {
                    prefs.savedFilter = nm.currentInterruptionFilter
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    dnd = true
                } else notes.add("ما سكّتّ الإشعارات: صلاحية عدم الإزعاج مو ممنوحة")
            }
            if (prefs.forceRefresh) {
                val rec = GamePlanner.plan(DeviceProbe.profile(this@GameBoostService))
                if (tuner.apply(rec.refreshHz)) hz = rec.refreshHz
                else notes.add("ما غيّرت الهيرتز: صلاحية تعديل إعدادات النظام مو ممنوحة")
            }
            var killed = 0
            var freed = 0L
            if (prefs.killBackground) {
                val r = Boost.killBackground(this@GameBoostService, setOf(game))
                killed = r.signalled
                freed = r.freed
            }
            var vpn = false
            if (prefs.blockNetwork) {
                if (Perms.granted(this@GameBoostService, Perm.VPN)) {
                    val exempt = HashSet<String>()
                    exempt.add(game)
                    if (prefs.keepGoogleServices) exempt.addAll(listOf("com.google.android.gms", "com.google.android.gsf", "com.android.vending"))
                    FocusVpnService.start(this@GameBoostService, exempt)
                    vpn = true
                } else notes.add("ما قطعت الإنترنت عن التطبيقات: موافقة الـ VPN مو ممنوحة")
            }
            BoostState.flow.value = BoostState.flow.value.copy(
                killedApps = killed, freedBytes = freed, hz = hz, dnd = dnd, vpn = vpn, notes = notes,
            )
            monitor(game)
        }
    }

    /** Watches which app is in front; ends the session when the game has been closed for a while. */
    private suspend fun monitor(game: String) {
        val usageOk = Perms.usageGranted(this)
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val startedAt = System.currentTimeMillis()
        var lastPoll = startedAt - 30_000
        var current: String? = null
        var seen = false
        var lastSeen = startedAt
        var tick = 0
        val ev = UsageEvents.Event()
        while (scope.isActive) {
            delay(2000)
            val now = System.currentTimeMillis()
            if (usageOk) {
                val events = usm.queryEvents(lastPoll, now)
                while (events.hasNextEvent()) {
                    events.getNextEvent(ev)
                    if (ev.eventType == 1) current = ev.packageName
                    else if (ev.eventType == 2 && current == ev.packageName) current = null
                }
                lastPoll = now
                if (current == game) {
                    if (!seen) BoostState.flow.value = BoostState.flow.value.copy(gameSeen = true)
                    seen = true
                    lastSeen = now
                }
                if (prefs.autoExit) {
                    if (seen && current != game && now - lastSeen > 12_000) { endSession("اللعبة انسدّت: رجّعت كل شي"); return }
                    if (!seen && now - startedAt > 90_000) { endSession("اللعبة ما انفتحت: رجّعت كل شي"); return }
                }
            }
            if (++tick % 5 == 0) {
                val t = QuickScan.batteryTemp(this)
                BoostState.flow.value = BoostState.flow.value.copy(tempC = t)
                notify("الحرارة ${"%.1f".format(t)}°م" + if (BoostState.flow.value.vpn) " • الإنترنت مقطوع عن باقي التطبيقات" else "")
            }
        }
    }

    private fun endSession(reason: String) {
        job?.cancel()
        job = null
        restoreAll(this, prefs)
        BoostState.flow.value = BoostInfo(notes = listOf(reason))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (prefs.sessionActive) restoreAll(this, prefs)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.devicecare.app.BOOST_START"
        const val ACTION_STOP = "com.devicecare.app.BOOST_STOP"
        const val EXTRA_PKG = "pkg"
        private const val CHANNEL = "focus"
        private const val NOTIF_ID = 42

        fun start(ctx: Context, pkg: String) {
            ctx.startForegroundService(Intent(ctx, GameBoostService::class.java).setAction(ACTION_START).putExtra(EXTRA_PKG, pkg))
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, GameBoostService::class.java).setAction(ACTION_STOP))
        }

        /** Puts back everything a session changed. Safe to call any number of times. */
        fun restoreAll(ctx: Context, prefs: Prefs) {
            FocusVpnService.stop(ctx)
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (prefs.savedFilter != -1 && nm.isNotificationPolicyAccessGranted) {
                nm.setInterruptionFilter(prefs.savedFilter)
            }
            prefs.savedFilter = -1
            DisplayTuner(ctx, prefs).restore()
            prefs.sessionActive = false
        }

        /** Call when the app opens: undoes a session that was cut short (crash, force-stop). */
        fun restoreIfStale(ctx: Context) {
            val prefs = Prefs(ctx)
            if (prefs.sessionActive && !BoostState.flow.value.active) restoreAll(ctx, prefs)
        }
    }
}
