package com.devicecare.app.core

import android.content.Context
import android.content.SharedPreferences

/** Small persistent settings store (game picks, boost options, values to restore). */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.applicationContext.getSharedPreferences("devicecare", Context.MODE_PRIVATE)

    var selectedGame: String?
        get() = sp.getString("game", null)
        set(v) = sp.edit().putString("game", v).apply()

    var extraGames: Set<String>
        get() = sp.getStringSet("extra_games", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("extra_games", v).apply()

    var killBackground: Boolean
        get() = sp.getBoolean("opt_kill", true)
        set(v) = sp.edit().putBoolean("opt_kill", v).apply()

    var blockNetwork: Boolean
        get() = sp.getBoolean("opt_net", true)
        set(v) = sp.edit().putBoolean("opt_net", v).apply()

    var keepGoogleServices: Boolean
        get() = sp.getBoolean("opt_gms", true)
        set(v) = sp.edit().putBoolean("opt_gms", v).apply()

    var silenceNotifications: Boolean
        get() = sp.getBoolean("opt_dnd", true)
        set(v) = sp.edit().putBoolean("opt_dnd", v).apply()

    var forceRefresh: Boolean
        get() = sp.getBoolean("opt_hz", true)
        set(v) = sp.edit().putBoolean("opt_hz", v).apply()

    var autoExit: Boolean
        get() = sp.getBoolean("opt_auto_exit", true)
        set(v) = sp.edit().putBoolean("opt_auto_exit", v).apply()

    var secureDelete: Boolean
        get() = sp.getBoolean("secure_delete", false)
        set(v) = sp.edit().putBoolean("secure_delete", v).apply()

    // ---- values saved while a focus session is active, so they can always be restored ----
    var sessionActive: Boolean
        get() = sp.getBoolean("s_active", false)
        set(v) = sp.edit().putBoolean("s_active", v).apply()

    var savedFilter: Int
        get() = sp.getInt("s_filter", -1)
        set(v) = sp.edit().putInt("s_filter", v).apply()

    fun savedFloat(key: String): Float? = if (sp.contains("s_$key")) sp.getFloat("s_$key", 0f) else null
    fun saveFloat(key: String, v: Float?) {
        val e = sp.edit()
        if (v == null) e.remove("s_$key") else e.putFloat("s_$key", v)
        e.apply()
    }
    var hzApplied: Boolean
        get() = sp.getBoolean("s_hz_applied", false)
        set(v) = sp.edit().putBoolean("s_hz_applied", v).apply()
    var hadMin: Boolean
        get() = sp.getBoolean("s_had_min", false)
        set(v) = sp.edit().putBoolean("s_had_min", v).apply()
    var hadPeak: Boolean
        get() = sp.getBoolean("s_had_peak", false)
        set(v) = sp.edit().putBoolean("s_had_peak", v).apply()

    // ---- generic helpers for the many focus-mode settings ----
    fun getB(k: String, d: Boolean) = sp.getBoolean(k, d)
    fun putB(k: String, v: Boolean) = sp.edit().putBoolean(k, v).apply()
    fun getI(k: String, d: Int) = sp.getInt(k, d)
    fun putI(k: String, v: Int) = sp.edit().putInt(k, v).apply()
    fun getSet(k: String): Set<String> = sp.getStringSet(k, emptySet()) ?: emptySet()
    fun putSet(k: String, v: Set<String>) = sp.edit().putStringSet(k, v).apply()
    fun hasI(k: String) = sp.contains(k)
    fun remove(k: String) = sp.edit().remove(k).apply()
}
