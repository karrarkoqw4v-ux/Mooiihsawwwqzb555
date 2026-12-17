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
            ACTION_STRONG -> strongNow()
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
        val strong = PendingIntent.getService(
            this, 2, Intent(this, GameBoostService::class.java).setAction(ACTION_STRONG), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("🎮 وضع التركيز شغّال")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(0, "✖ إلغاء ورجوع", stop)
            .addAction(0, "🚀 تحسين أقوى", strong)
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
            val cfg = FocusConfig(prefs)
            val tuner = DisplayTuner(this@GameBoostService, prefs)
            val tweaks = SystemTweaks(this@GameBoostService, prefs)
            val keep = cfg.keepApps + game

            if (cfg.dnd) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (tweaks.applyDnd(nm, cfg)) dnd = true
                else notes.add("ما سكّتّ الإشعارات: صلاحية عدم الإزعاج مو ممنوحة")
            }
            if (cfg.hz) {
                val rec = GamePlanner.plan(DeviceProbe.profile(this@GameBoostService))
                val target = if (cfg.hzTarget > 0) cfg.hzTarget.toFloat() else rec.refreshHz
                if (tuner.apply(target)) hz = target
                else notes.add("ما غيّرت الهيرتز: صلاحية تعديل إعدادات النظام مو ممنوحة")
            }
            notes.addAll(tweaks.apply(cfg))
            var killed = 0
            var freed = 0L
            if (cfg.kill) {
                val r = Boost.killBackground(this@GameBoostService, keep, strong = cfg.strong)
                killed = r.signalled
                freed = r.freed
            }
            var vpn = false
            if (cfg.net) {
                if (Perms.granted(this@GameBoostService, Perm.VPN)) {
                    val exempt = HashSet<String>(keep)
                    if (cfg.gms) exempt.addAll(listOf("com.google.android.gms", "com.google.android.gsf", "com.android.vending"))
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
        val cfg = FocusConfig(prefs)
        var lastKill = startedAt
        var hotNotified = false
        var battNotified = false
        var cooled = false
        val ev = UsageEvents.Event()
        while (scope.isActive) {
            delay(1000)
            val now = System.currentTimeMillis()
            val usageTick = tick % 2 == 0
            if (usageOk && usageTick) {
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
            if (cfg.reKillMin > 0 && now - lastKill >= cfg.reKillMin * 60_000L) {
                lastKill = now
                val r = Boost.killBackground(this, cfg.keepApps + game, strong = cfg.strong)
                BoostState.flow.value = BoostState.flow.value.let { it.copy(killedApps = it.killedApps + r.signalled, freedBytes = it.freedBytes + r.freed) }
            }
            tick++
            run {
                val t = QuickScan.batteryTemp(this)
                val hzNow = liveHz()
                val batt = QuickScan.batteryPercent(this)
                BoostState.flow.value = BoostState.flow.value.copy(tempC = t, liveHz = hzNow, battery = batt)
                if (cfg.tempAlert > 0 && t >= cfg.tempAlert && !hotNotified) {
                    hotNotified = true
                    alert("⚠️ جهازك غير مستقر 🔥", "الحرارة ${tempText(t, cfg.fahrenheit)} — خفف الرسوم أو خذ استراحة قصيرة.")
                    if (cfg.autoCool && !cooled) {
                        cooled = true
                        DisplayTuner(this, prefs).let { it.apply(60f) }
                        val r = Boost.killBackground(this, cfg.keepApps + game, strong = cfg.strong)
                        BoostState.flow.value = BoostState.flow.value.let { it.copy(hz = 60f, killedApps = it.killedApps + r.signalled, freedBytes = it.freedBytes + r.freed, notes = it.notes + "نزّلت الهيرتز لـ 60 لتخفيف الحرارة") }
                    }
                }
                if (hotNotified && cfg.tempAlert > 0 && t < cfg.tempAlert - 3) hotNotified = false
                val b = QuickScan.batteryPercent(this)
                if (cfg.battAlert > 0 && b in 0..cfg.battAlert && !battNotified) { battNotified = true; alert("البطارية $b%", "وصّل الشاحن قبل ما ينطفي الجهاز.") }
                if (tick % cfg.liveSec.coerceAtLeast(1) == 0) {
                    val live = "🌡️ ${tempText(t, cfg.fahrenheit)}  •  🖥️ ${hzNow.toInt()}Hz  •  🔋 ${if (batt >= 0) "$batt%" else "يشحن"}"
                    notify(live + if (BoostState.flow.value.vpn) "\n🌐 الإنترنت مقطوع عن باقي التطبيقات" else "")
                }
            }
        }
    }

    /** "تحسين أقوى" button: stops everything it can (twice), right now. */
    private fun strongNow() {
        val game = BoostState.flow.value.pkg ?: return
        if (!BoostState.flow.value.active) return
        scope.launch {
            val cfg = FocusConfig(prefs)
            val r = Boost.killBackground(this@GameBoostService, cfg.keepApps + game, strong = true)
            BoostState.flow.value = BoostState.flow.value.let {
                it.copy(killedApps = it.killedApps + r.signalled, freedBytes = it.freedBytes + r.freed, strongRuns = it.strongRuns + 1)
            }
        }
    }

    private fun liveHz(): Float = try {
        (getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(0)?.refreshRate ?: 0f
    } catch (e: Exception) { 0f }

    private fun tempText(c: Float, f: Boolean) = if (f) "${"%.1f".format(c * 9 / 5 + 32)}°ف" else "${"%.1f".format(c)}°م"

    private fun alert(title: String, text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(ALERT_CH) == null)
            nm.createNotificationChannel(NotificationChannel(ALERT_CH, "تنبيهات وضع التركيز", NotificationManager.IMPORTANCE_HIGH))
        nm.notify(ALERT_ID, NotificationCompat.Builder(this, ALERT_CH).setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title).setContentText(text).setAutoCancel(true).build())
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
        const val ACTION_STRONG = "com.devicecare.app.BOOST_STRONG"
        const val EXTRA_PKG = "pkg"
        private const val CHANNEL = "focus"
        private const val NOTIF_ID = 42
        private const val ALERT_CH = "focus_alert"
        private const val ALERT_ID = 43

        fun start(ctx: Context, pkg: String) {
            ctx.startForegroundService(Intent(ctx, GameBoostService::class.java).setAction(ACTION_START).putExtra(EXTRA_PKG, pkg))
        }

        fun strong(ctx: Context) {
            ctx.startService(Intent(ctx, GameBoostService::class.java).setAction(ACTION_STRONG))
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, GameBoostService::class.java).setAction(ACTION_STOP))
        }

        /** Puts back everything a session changed. Safe to call any number of times. */
        fun restoreAll(ctx: Context, prefs: Prefs) {
            FocusVpnService.stop(ctx)
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            SystemTweaks(ctx, prefs).restoreDnd(nm)
            SystemTweaks(ctx, prefs).restore()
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
