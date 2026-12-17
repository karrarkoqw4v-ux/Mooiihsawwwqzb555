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
    val allowCalls get() = p.getB(FocusKeys.ALLOW_CALLS, true)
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
    /** Strong stop: also stops apps with no launcher icon, and runs twice. */
    val strong get() = p.getB(FocusKeys.STRONG, true)
    val liveSec get() = p.getI(FocusKeys.LIVE_SEC, 1)
    val fahrenheit get() = p.getB(FocusKeys.UNIT_F, false)
    val autoBoostOpen get() = p.getB(FocusKeys.AUTO_BOOST_OPEN, false)
    /** Opt-in: automatically deletes only thumbnail caches and log files (never user files). */
    val autoClean get() = p.getB(FocusKeys.AUTO_CLEAN, false)
    val largeMb get() = p.getI(FocusKeys.LARGE_MB, 100)
}
