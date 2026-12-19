package com.devicecare.app.game

import android.content.Context
import android.provider.Settings
import com.devicecare.app.core.Prefs

/**
 * Pins the screen refresh rate through the system "min/peak refresh rate" settings and puts the
 * user's original values back afterwards. How strictly a phone obeys these keys depends on the
 * manufacturer (stock Android/Pixel obey them; some skins use their own switch).
 */
class DisplayTuner(private val ctx: Context, private val prefs: Prefs) {
    private val r get() = ctx.contentResolver

    private fun read(key: String): Float? = try {
        Settings.System.getFloat(r, key)
    } catch (e: Settings.SettingNotFoundException) {
        null
    }

    fun apply(hz: Float): Boolean {
        if (!Settings.System.canWrite(ctx)) return false
        return try {
            if (!prefs.hzApplied) { // keep the ORIGINAL values even if we re-apply (e.g. cooling down to 60Hz)
                val min = read(MIN)
                val peak = read(PEAK)
                prefs.hadMin = min != null
                prefs.hadPeak = peak != null
                prefs.saveFloat("min", min)
                prefs.saveFloat("peak", peak)
            }
            Settings.System.putFloat(r, MIN, hz)
            Settings.System.putFloat(r, PEAK, hz)
            prefs.hzApplied = true
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Only undoes what this app changed (hzApplied), never touches the user's own values otherwise. */
    fun restore() {
        if (!prefs.hzApplied || !Settings.System.canWrite(ctx)) return
        try {
            restoreKey(MIN, prefs.hadMin, prefs.savedFloat("min"))
            restoreKey(PEAK, prefs.hadPeak, prefs.savedFloat("peak"))
            prefs.hzApplied = false
        } catch (e: Exception) {
            // nothing else we can do
        }
    }

    private fun restoreKey(key: String, had: Boolean, saved: Float?) {
        if (had && saved != null) {
            Settings.System.putFloat(r, key, saved)
        } else {
            // the key did not exist before: remove it again (a null value deletes it)
            Settings.System.putString(r, key, null)
        }
    }

    companion object {
        const val MIN = "min_refresh_rate"
        const val PEAK = "peak_refresh_rate"
    }
}
