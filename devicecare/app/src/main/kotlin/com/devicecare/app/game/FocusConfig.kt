package com.devicecare.app.game

import com.devicecare.app.core.Prefs

/** Every focus-mode setting, with its default. One place so UI, service and tests agree. */
object FocusKeys {
    // network / apps
    const val KILL = "opt_kill"; const val NET = "opt_net"; const val GMS = "opt_gms"
    const val KEEP_APPS = "f_keep_apps"; const val RE_KILL_MIN = "f_rekill_min"
    // notifications
    const val DND = "opt_dnd"; const val DND_MODE = "f_dnd_mode"; const val ALLOW_CALLS = "f_allow_calls"
    // display / performance
    const val HZ = "opt_hz"; const val HZ_TARGET = "f_hz_target"
    const val BRIGHT_LOCK = "f_bright_lock"; const val BRIGHT = "f_bright"
    const val SCREEN_ON = "f_screen_on"; const val ROTATE = "f_rotate"
    const val HAPTIC_OFF = "f_haptic_off"
    // protection
    const val AUTO_EXIT = "opt_auto_exit"; const val TEMP_ALERT = "f_temp_alert"
    const val AUTO_COOL = "f_auto_cool"; const val BATT_ALERT = "f_batt_alert"
    const val STRONG = "f_strong"; const val LIVE_SEC = "g_live_sec"; const val UNIT_F = "g_unit_f"
    const val AUTO_BOOST_OPEN = "g_auto_boost_open"; const val AUTO_CLEAN = "g_auto_clean"; const val LARGE_MB = "g_large_mb"; const val SECURE_DEFAULT = "secure_delete"

    // session guard / strong lock
    const val GUARD = "f_guard"; const val GUARD_SEC = "f_guard_sec"; const val KILL_FGS = "f_kill_fgs"
    const val HZ_OVERLAY = "f_hz_overlay"; const val HZ_REAPPLY = "f_hz_reapply"
    const val WIFI_LOCK = "f_wifi_lock"; const val CPU_LOCK = "f_cpu_lock"; const val SYNC_OFF = "f_sync_off"
    const val THERMAL_LISTEN = "f_thermal"; const val COOL_HZ = "f_cool_hz"
    const val PROFILE = "f_profile"; const val BATT_SAVER_NOTE = "f_batt_note"
    const val RAM_FLOOR = "f_ram_floor"
    const val BUBBLE = "f_bubble"; const val HUD = "f_hud"; const val HUD_STYLE = "f_hud_style"; const val BLOCK_CALLS = "f_block_calls"; const val BLOCK_NOTIFS = "f_block_notifs"
    const val DND_PRIORITY = 0; const val DND_ALARMS = 1; const val DND_NONE = 2
}

/** Typed read access (defaults live here). */
class FocusConfig(private val p: Prefs) {
    val kill get() = p.getB(FocusKeys.KILL, true)
    val net get() = p.getB(FocusKeys.NET, true)
    val gms get() = p.getB(FocusKeys.GMS, true)
    val keepApps get() = p.getSet(FocusKeys.KEEP_APPS)
    val reKillMin get() = p.getI(FocusKeys.RE_KILL_MIN, 0)
    val dnd get() = p.getB(FocusKeys.DND, true)
    val dndMode get() = p.getI(FocusKeys.DND_MODE, FocusKeys.DND_PRIORITY)
    val allowCalls get() = p.getB(FocusKeys.ALLOW_CALLS, false)
    /** 0 = frosted glass capsule, 1 = red game-console strip. */
    val hudStyle get() = p.getI(FocusKeys.HUD_STYLE, 0)
    val bubble get() = p.getB(FocusKeys.BUBBLE, false)
    val hud get() = p.getB(FocusKeys.HUD, false)
    val blockCalls get() = p.getB(FocusKeys.BLOCK_CALLS, true)
    val blockNotifs get() = p.getB(FocusKeys.BLOCK_NOTIFS, true)
    val hz get() = p.getB(FocusKeys.HZ, true)
    /** 0 = automatic (what the planner recommends for this phone). */
    val hzTarget get() = p.getI(FocusKeys.HZ_TARGET, 0)
    val brightLock get() = p.getB(FocusKeys.BRIGHT_LOCK, false)
    val bright get() = p.getI(FocusKeys.BRIGHT, 70)
    val screenOn get() = p.getB(FocusKeys.SCREEN_ON, true)
    val rotate get() = p.getB(FocusKeys.ROTATE, false)
    val hapticOff get() = p.getB(FocusKeys.HAPTIC_OFF, false)
    val autoExit get() = p.getB(FocusKeys.AUTO_EXIT, true)
    /** 0 = off. */
    val tempAlert get() = p.getI(FocusKeys.TEMP_ALERT, 43)
    val autoCool get() = p.getB(FocusKeys.AUTO_COOL, true)
    val battAlert get() = p.getI(FocusKeys.BATT_ALERT, 15)
    /** Session guard: while playing, any other app that starts is stopped again at once. */
    val guard get() = p.getB(FocusKeys.GUARD, true)
    val guardSec get() = p.getI(FocusKeys.GUARD_SEC, 2)
    val killFgs get() = p.getB(FocusKeys.KILL_FGS, true)
    val hzOverlay get() = p.getB(FocusKeys.HZ_OVERLAY, false)
    val hzReapply get() = p.getB(FocusKeys.HZ_REAPPLY, true)
    val wifiLock get() = p.getB(FocusKeys.WIFI_LOCK, true)
    val cpuLock get() = p.getB(FocusKeys.CPU_LOCK, false)
    val syncOff get() = p.getB(FocusKeys.SYNC_OFF, true)
    val thermalListen get() = p.getB(FocusKeys.THERMAL_LISTEN, true)
    /** Refresh rate to drop to while cooling (0 = automatic). */
    val coolHz get() = p.getI(FocusKeys.COOL_HZ, 0)
    /** 0 = none chosen, 1 = weak device, 2 = strong device. */
    val profile get() = p.getI(FocusKeys.PROFILE, 0)
    /** Clean again when free RAM falls under this percent (0 = off). */
    val ramFloor get() = p.getI(FocusKeys.RAM_FLOOR, 0)
    /** Strong stop: also stops apps with no launcher icon, and runs twice. */
    val strong get() = p.getB(FocusKeys.STRONG, true)
    val liveSec get() = p.getI(FocusKeys.LIVE_SEC, 1)
    val fahrenheit get() = p.getB(FocusKeys.UNIT_F, false)
    val autoBoostOpen get() = p.getB(FocusKeys.AUTO_BOOST_OPEN, false)
    /** Opt-in: automatically deletes only thumbnail caches and log files (never user files). */
    val autoClean get() = p.getB(FocusKeys.AUTO_CLEAN, false)
    val largeMb get() = p.getI(FocusKeys.LARGE_MB, 100)
}

/** The two ready-made profiles shown when focus mode starts. Everything stays editable afterwards. */
object FocusPresets {
    /** [maxHz] = highest refresh rate this phone supports, [hasOverlay] = overlay permission granted. */
    fun weak(p: Prefs, supportedHz: List<Int>) {
        val sixty = supportedHz.firstOrNull { it in 55..65 } ?: 0
        p.putI(FocusKeys.PROFILE, 1)
        p.putB(FocusKeys.KILL, true); p.putB(FocusKeys.STRONG, true); p.putB(FocusKeys.GMS, true)
        p.putI(FocusKeys.RE_KILL_MIN, 3)
        p.putB(FocusKeys.GUARD, true); p.putI(FocusKeys.GUARD_SEC, 1); p.putB(FocusKeys.KILL_FGS, true)
        p.putB(FocusKeys.DND, true); p.putI(FocusKeys.DND_MODE, FocusKeys.DND_ALARMS)
        p.putB(FocusKeys.HZ, true); p.putI(FocusKeys.HZ_TARGET, sixty); p.putB(FocusKeys.HZ_OVERLAY, false)
        p.putB(FocusKeys.BRIGHT_LOCK, true); p.putI(FocusKeys.BRIGHT, 60)
        p.putB(FocusKeys.SCREEN_ON, true); p.putB(FocusKeys.HAPTIC_OFF, true)
        p.putB(FocusKeys.WIFI_LOCK, true); p.putB(FocusKeys.CPU_LOCK, false); p.putB(FocusKeys.SYNC_OFF, true)
        p.putI(FocusKeys.TEMP_ALERT, 41); p.putB(FocusKeys.AUTO_COOL, true); p.putB(FocusKeys.THERMAL_LISTEN, true)
        p.putI(FocusKeys.RAM_FLOOR, 25)
    }

    fun strong(p: Prefs, supportedHz: List<Int>) {
        val max = supportedHz.maxOrNull() ?: 0
        p.putI(FocusKeys.PROFILE, 2)
        p.putB(FocusKeys.KILL, true); p.putB(FocusKeys.STRONG, true); p.putB(FocusKeys.GMS, true)
        p.putI(FocusKeys.RE_KILL_MIN, 0)
        p.putB(FocusKeys.GUARD, true); p.putI(FocusKeys.GUARD_SEC, 2); p.putB(FocusKeys.KILL_FGS, true)
        p.putB(FocusKeys.DND, true); p.putI(FocusKeys.DND_MODE, FocusKeys.DND_PRIORITY); p.putB(FocusKeys.ALLOW_CALLS, false); p.putB(FocusKeys.BLOCK_CALLS, true); p.putB(FocusKeys.BLOCK_NOTIFS, true)
        p.putB(FocusKeys.HZ, true); p.putI(FocusKeys.HZ_TARGET, if (max >= 90) max else 0)
        p.putB(FocusKeys.HZ_OVERLAY, true); p.putB(FocusKeys.HZ_REAPPLY, true); p.putB(FocusKeys.HUD, true); p.putB(FocusKeys.BUBBLE, true)
        p.putB(FocusKeys.BRIGHT_LOCK, false)
        p.putB(FocusKeys.SCREEN_ON, true); p.putB(FocusKeys.HAPTIC_OFF, false)
        p.putB(FocusKeys.WIFI_LOCK, true); p.putB(FocusKeys.CPU_LOCK, true); p.putB(FocusKeys.SYNC_OFF, true)
        p.putI(FocusKeys.TEMP_ALERT, 45); p.putB(FocusKeys.AUTO_COOL, true); p.putB(FocusKeys.THERMAL_LISTEN, true)
        p.putI(FocusKeys.RAM_FLOOR, 15)
    }
}
