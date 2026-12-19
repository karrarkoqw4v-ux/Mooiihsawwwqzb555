package com.devicecare.app.game

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ContentResolver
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
    private var hzLock: HzLock? = null
    private var hud: FloatHud? = null
    private var bubble: FloatBubble? = null
    @Volatile private var manualCool = false
    private var wifiLock: android.net.wifi.WifiManager.WifiLock? = null
    private var cpuLock: android.os.PowerManager.WakeLock? = null
    private var supportedHz: List<Int> = emptyList()
    private var targetHz = 0f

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
            .setContentTitle("وضع التركيز شغّال")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(0, "إلغاء ورجوع", stop)
            .addAction(0, "تحسين أقوى", strong)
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
        job = scope.launch(kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
            BoostState.flow.value = BoostState.flow.value.let { it.copy(notes = it.notes + "خطأ بالجلسة: ${e.javaClass.simpleName}: ${e.message}") }
        }) {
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
            val profile = DeviceProbe.profile(this@GameBoostService)
            supportedHz = profile.supportedHz.map { it.toInt() }.distinct().sorted()
            var hzLocked = false
            if (cfg.hz) {
                val rec = GamePlanner.plan(profile)
                val target = if (cfg.hzTarget > 0) cfg.hzTarget.toFloat() else rec.refreshHz
                targetHz = target
                if (tuner.apply(target)) hz = target
                else notes.add("ما غيّرت الهيرتز: صلاحية تعديل إعدادات النظام مو ممنوحة")
                if (cfg.hzOverlay) {
                    hzLock = HzLock(this@GameBoostService)
                    if (hzLock!!.lock(target)) hzLocked = true
                    else notes.add("قفل الهيرتز بالنافذة الشفافة ما اشتغل: صلاحية الظهور فوق التطبيقات مو ممنوحة")
                }
            }
            if (cfg.wifiLock) try {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
                wifiLock = wm.createWifiLock(
                    if (android.os.Build.VERSION.SDK_INT >= 29) android.net.wifi.WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    else @Suppress("DEPRECATION") android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "devicecare:focus",
                ).also { it.acquire() }
            } catch (e: Exception) { notes.add("ما قدرت أقفل الواي فاي على الأداء العالي") }
            if (cfg.cpuLock) try {
                cpuLock = (getSystemService(Context.POWER_SERVICE) as android.os.PowerManager)
                    .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "devicecare:focus").also { it.acquire(4 * 60 * 60 * 1000L) }
            } catch (e: Exception) { }
            if (cfg.syncOff) try {
                if (ContentResolver.getMasterSyncAutomatically()) {
                    prefs.putB("s_sync_changed", true)
                    ContentResolver.setMasterSyncAutomatically(false)
                }
            } catch (e: Exception) { notes.add("ما قدرت أوقف المزامنة التلقائية") }
            if (cfg.bubble) {
                bubble = FloatBubble(this@GameBoostService, prefs, { strongNow() }, { toggleCool() }, { hud?.toggle() }, { endSession("أنهيت وضع التركيز من الدائرة") })
                bubble!!.show { err ->
                    if (err != null) BoostState.flow.value = BoostState.flow.value.let { it.copy(notes = it.notes + "الدائرة العائمة ما طلعت: $err") }
                }
            }
            if (cfg.hud) {
                hud = FloatHud(this@GameBoostService, cfg.hudStyle) { strongNow() }
                if (!hud!!.show()) { hud = null; notes.add("العدّاد العائم يحتاج صلاحية الظهور فوق التطبيقات") }
            }
            notes.addAll(tweaks.apply(cfg))
            var killed = 0
            var freed = 0L
            if (cfg.kill) {
                val r = Boost.killBackground(this@GameBoostService, keep, strong = cfg.strong)
                killed = r.signalled
                freed = r.freed
            }
            BoostState.flow.value = BoostState.flow.value.copy(
                killedApps = killed, freedBytes = freed, hz = hz, dnd = dnd, hzLocked = hzLocked, notes = notes,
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
        val protectedSet = Boost.protectedPackages(this)
        val pm = packageManager
        var lastGuard = startedAt
        var lastSweep = startedAt
        var lastReapply = startedAt
        var blocked = 0
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                val ms = try {
                    val t0 = System.nanoTime()
                    java.net.Socket().use { it.connect(java.net.InetSocketAddress("1.1.1.1", 443), 1500) }
                    ((System.nanoTime() - t0) / 1_000_000).toInt()
                } catch (e: Exception) { -1 }
                BoostState.flow.value = BoostState.flow.value.copy(pingMs = ms)
                delay(2000)
            }
        }
        val ev = UsageEvents.Event()
        val gev = UsageEvents.Event()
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
            // ---- session guard: stop anything that tries to run behind the game ----
            if (cfg.guard && usageOk && tick % cfg.guardSec.coerceAtLeast(1) == 0) {
                val keepNow = cfg.keepApps + game
                val events = usm.queryEvents(lastGuard, now)
                lastGuard = now
                val toStop = LinkedHashSet<String>()
                while (events.hasNextEvent()) {
                    events.getNextEvent(gev)
                    val pkg = gev.packageName ?: continue
                    if (pkg in keepNow || pkg in protectedSet) continue
                    // 2 = app left the screen, 19 = app started a foreground service
                    if (gev.eventType == 2 || (cfg.killFgs && gev.eventType == 19)) toStop.add(pkg)
                }
                if (toStop.isNotEmpty()) {
                    val am = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                    toStop.forEach { try { am.killBackgroundProcesses(it) } catch (e: Exception) { } }
                    blocked += toStop.size
                    val name = try { pm.getApplicationLabel(pm.getApplicationInfo(toStop.last(), 0)).toString() } catch (e: Exception) { toStop.last() }
                    BoostState.flow.value = BoostState.flow.value.copy(blocked = blocked, lastBlocked = name)
                }
            }
            if (cfg.guard && now - lastSweep >= 15_000) {
                lastSweep = now
                Boost.sweep(this, cfg.keepApps + game, cfg.strong)
            }
            if (cfg.ramFloor > 0 && tick % 10 == 5 && Boost.memory(this).freePct < cfg.ramFloor) {
                val r = Boost.killBackground(this, cfg.keepApps + game, strong = true)
                BoostState.flow.value = BoostState.flow.value.let { it.copy(killedApps = it.killedApps + r.signalled, freedBytes = it.freedBytes + r.freed) }
            }
            // Only reapply when the live rate has actually drifted away from the target: writing
            // the same Settings value and re-locking the same mode every few seconds for no reason
            // forces real display mode-switch hitches (a visible stutter) during gameplay.
            if (cfg.hz && cfg.hzReapply && !cooled && !manualCool && targetHz > 0 && now - lastReapply >= 10_000) {
                lastReapply = now
                if (kotlin.math.abs(liveHz() - targetHz) > 1.5f) {
                    DisplayTuner(this, prefs).apply(targetHz)
                    hzLock?.lock(targetHz)
                }
            }
            tick++
            run {
                val t = QuickScan.batteryTemp(this)
                val hzNow = liveHz()
                val batt = QuickScan.batteryPercent(this)
                BoostState.flow.value = BoostState.flow.value.copy(tempC = t, liveHz = hzNow, battery = batt)
                val headroom = try {
                    if (android.os.Build.VERSION.SDK_INT >= 30 && tick % 3 == 0)
                        (getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).getThermalHeadroom(10).takeIf { !it.isNaN() } ?: -1f
                    else BoostState.flow.value.headroom
                } catch (e: Exception) { -1f }
                BoostState.flow.value = BoostState.flow.value.copy(headroom = headroom)
                val thermalHot = cfg.thermalListen && (QuickScan.thermalStatus(this) >= 2 || headroom >= 0.95f)
                if (((cfg.tempAlert > 0 && t >= cfg.tempAlert) || thermalHot) && !hotNotified) {
                    hotNotified = true
                    alert("جهازك غير مستقر", "الحرارة ${tempText(t, cfg.fahrenheit)} — خفف الرسوم أو خذ استراحة قصيرة.")
                    if (cfg.autoCool && !cooled) {
                        cooled = true
                        val coolTo = coolHz(cfg)
                        DisplayTuner(this, prefs).apply(coolTo)
                        hzLock?.lock(coolTo)
                        val r = Boost.killBackground(this, cfg.keepApps + game, strong = cfg.strong)
                        BoostState.flow.value = BoostState.flow.value.let { it.copy(hz = coolTo, cooling = true, killedApps = it.killedApps + r.signalled, freedBytes = it.freedBytes + r.freed, notes = it.notes + "نزّلت الهيرتز لـ ${coolTo.toInt()} لتخفيف الحرارة") }
                    }
                }
                if (hotNotified && !thermalHot && (cfg.tempAlert <= 0 || t < cfg.tempAlert - 4)) {
                    hotNotified = false
                    if (cooled && targetHz > 0) { // cool again: go back to the chosen refresh rate
                        cooled = false
                        DisplayTuner(this, prefs).apply(targetHz)
                        hzLock?.lock(targetHz)
                        BoostState.flow.value = BoostState.flow.value.copy(hz = targetHz, cooling = false)
                    }
                }
                val b = QuickScan.batteryPercent(this)
                if (cfg.battAlert > 0 && b in 0..cfg.battAlert && !battNotified) { battNotified = true; alert("البطارية $b%", "وصّل الشاحن قبل ما ينطفي الجهاز.") }
                hud?.update(HudData(
                    hz = hzNow.toInt(), tempText = tempText(t, cfg.fahrenheit), tempHot = (cfg.tempAlert > 0 && t >= cfg.tempAlert) || thermalHot,
                    pingMs = BoostState.flow.value.pingMs, ramPct = Boost.memory(this).freePct, battery = batt,
                    blocked = BoostState.flow.value.blocked + BoostState.flow.value.blockedNotifs, cooling = BoostState.flow.value.cooling,
                ))
                if (tick % cfg.liveSec.coerceAtLeast(1) == 0) {
                    val live = "${tempText(t, cfg.fahrenheit)}  •  ${hzNow.toInt()}Hz  •  ${if (batt >= 0) "$batt%" else "يشحن"}" + (BoostState.flow.value.pingMs.let { if (it >= 0) "  •  ping $it ms" else "" })
                    val st = BoostState.flow.value
                    notify(live + "" +
                        "\nمنعت ${st.blocked} تطبيق من الخلفية" + (if (st.blockedNotifs > 0) " • ${st.blockedNotifs} إشعار/مكالمة" else "") + (if (st.lastBlocked.isNotEmpty()) " • آخرهم ${st.lastBlocked}" else "") +
                        (if (st.cooling) "\nوضع التبريد شغّال" else ""))
                }
            }
        }
    }

    /** Bubble "cool" toggle: drops to the cool refresh rate, or returns to the target. */
    private fun toggleCool() {
        val cfg = FocusConfig(prefs)
        if (targetHz <= 0f) return
        manualCool = !manualCool
        val hz = if (manualCool) coolHz(cfg) else targetHz
        DisplayTuner(this, prefs).apply(hz)
        hzLock?.lock(hz)
        BoostState.flow.value = BoostState.flow.value.copy(hz = hz, cooling = manualCool)
        if (manualCool) scope.launch { Boost.sweep(this@GameBoostService, cfg.keepApps + (BoostState.flow.value.pkg ?: ""), true) }
    }

    /** "تحسين أقوى" button: stops everything it can (twice), right now. */
    private fun strongNow() {
        val game = BoostState.flow.value.pkg ?: return
        if (!BoostState.flow.value.active) return
        scope.launch {
            val cfg = FocusConfig(prefs)
            notify("تحسين أقوى: جاري إعادة التعيين…")
            val before = Boost.memory(this@GameBoostService)
            // 1) reset the display lock so the refresh rate is re-requested from scratch
            if (targetHz > 0f) {
                hzLock?.unlock()
                hzLock?.lock(targetHz)
            }
            // 2) stop every other package, three quick rounds (apps that restart themselves are hit again)
            var total = 0
            repeat(3) {
                total += Boost.sweep(this@GameBoostService, cfg.keepApps + game, strong = true)
                delay(500)
            }
            // 3) give memory back from this app and ask the system to trim
            try { System.gc() } catch (e: Exception) { }
            val after = Boost.memory(this@GameBoostService)
            val freed = (after.avail - before.avail).coerceAtLeast(0)
            BoostState.flow.value = BoostState.flow.value.let {
                it.copy(killedApps = it.killedApps + total, freedBytes = it.freedBytes + freed, strongRuns = it.strongRuns + 1)
            }
            notify("تحسين أقوى خلّص: أوقفت ${total} حزمة • الرام الفاضية ${after.freePct}% (${com.devicecare.app.engine.Fmt.bytes(after.avail)})")
        }
    }

    /** Refresh rate to fall back to while hot: the user's choice, else the supported rate nearest to 90 (but lower than the target), else 60. */
    private fun coolHz(cfg: FocusConfig): Float {
        if (cfg.coolHz > 0) return cfg.coolHz.toFloat()
        val lower = supportedHz.filter { it < targetHz.toInt() }
        return (lower.filter { it <= 90 }.maxOrNull() ?: lower.maxOrNull() ?: 60).toFloat()
    }

    private fun releaseLocks() {
        try { wifiLock?.takeIf { it.isHeld }?.release() } catch (e: Exception) { }
        try { cpuLock?.takeIf { it.isHeld }?.release() } catch (e: Exception) { }
        wifiLock = null; cpuLock = null
        hzLock?.unlock(); hzLock = null
        hud?.hide(); hud = null
        bubble?.hide(); bubble = null; manualCool = false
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
        releaseLocks()
        restoreAll(this, prefs)
        BoostState.flow.value = BoostInfo(notes = listOf(reason))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseLocks()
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
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            SystemTweaks(ctx, prefs).restoreDnd(nm)
            SystemTweaks(ctx, prefs).restore()
            DisplayTuner(ctx, prefs).restore()
            if (prefs.getB("s_sync_changed", false)) {
                try { ContentResolver.setMasterSyncAutomatically(true) } catch (e: Exception) { }
                prefs.putB("s_sync_changed", false)
            }
            prefs.sessionActive = false
        }

        /** Call when the app opens: undoes a session that was cut short (crash, force-stop). */
        fun restoreIfStale(ctx: Context) {
            val prefs = Prefs(ctx)
            if (prefs.sessionActive && !BoostState.flow.value.active) restoreAll(ctx, prefs)
        }
    }
}
