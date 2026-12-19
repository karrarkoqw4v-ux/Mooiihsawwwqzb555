package com.devicecare.app.game

import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import com.devicecare.app.core.Prefs

/**
 * Reversible system changes for a focus session (brightness, screen timeout, rotation, haptics,
 * Do-Not-Disturb policy). Every original value is saved first and [restore] only undoes what
 * [apply] actually changed.
 */
class SystemTweaks(private val ctx: Context, private val prefs: Prefs) {
    private val r get() = ctx.contentResolver

    private fun saveInt(key: String, now: Int?) { if (now == null) prefs.remove("s_i_$key") else prefs.putI("s_i_$key", now) }

    private fun readInt(key: String): Int? = try { Settings.System.getInt(r, key) } catch (e: Exception) { null }

    private fun change(key: String, value: Int) {
        saveInt(key, readInt(key))
        prefs.putB("s_i_has_$key", readInt(key) != null)
        Settings.System.putInt(r, key, value)
        prefs.putB("s_i_set_$key", true)
    }

    /** Returns human notes for things that could not be applied. */
    fun apply(cfg: FocusConfig): List<String> {
        val notes = ArrayList<String>()
        val needsWrite = cfg.brightLock || cfg.screenOn || cfg.rotate || cfg.hapticOff
        if (!needsWrite) return notes
        if (!Settings.System.canWrite(ctx)) {
            notes.add("ما طبّقت إعدادات الشاشة/الاهتزاز: صلاحية تعديل إعدادات النظام مو ممنوحة")
            return notes
        }
        try {
            if (cfg.brightLock) {
                change(Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                change(Settings.System.SCREEN_BRIGHTNESS, (cfg.bright.coerceIn(5, 100) * 255 / 100))
            }
            if (cfg.screenOn) change(Settings.System.SCREEN_OFF_TIMEOUT, 30 * 60 * 1000)
            if (cfg.rotate) change(Settings.System.ACCELEROMETER_ROTATION, 1)
            if (cfg.hapticOff) {
                change(Settings.System.HAPTIC_FEEDBACK_ENABLED, 0)
                change(Settings.System.SOUND_EFFECTS_ENABLED, 0)
            }
        } catch (e: Exception) {
            notes.add("بعض إعدادات الشاشة ما انطبّقت")
        }
        return notes
    }

    fun restore() {
        if (!Settings.System.canWrite(ctx)) return
        for (key in KEYS) {
            if (!prefs.getB("s_i_set_$key", false)) continue
            try {
                if (prefs.getB("s_i_has_$key", false) && prefs.hasI("s_i_$key")) Settings.System.putInt(r, key, prefs.getI("s_i_$key", 0))
            } catch (e: Exception) { }
            prefs.putB("s_i_set_$key", false)
        }
    }

    // ---- Do-Not-Disturb ----
    fun applyDnd(nm: NotificationManager, cfg: FocusConfig): Boolean {
        if (!nm.isNotificationPolicyAccessGranted) return false
        prefs.savedFilter = nm.currentInterruptionFilter
        val old = nm.notificationPolicy
        prefs.putI("s_pol_cat", old.priorityCategories)
        prefs.putI("s_pol_calls", old.priorityCallSenders)
        prefs.putI("s_pol_msg", old.priorityMessageSenders)
        prefs.putB("s_pol_set", true)
        // Media (game sound) and alarms are always allowed through; everything else, calls included, is muted.
        var cats = NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA or NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS
        if (cfg.allowCalls) cats = cats or NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
        val effects = NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or NotificationManager.Policy.SUPPRESSED_EFFECT_STATUS_BAR or NotificationManager.Policy.SUPPRESSED_EFFECT_LIGHTS or NotificationManager.Policy.SUPPRESSED_EFFECT_AMBIENT
        nm.notificationPolicy = NotificationManager.Policy(cats, NotificationManager.Policy.PRIORITY_SENDERS_STARRED, NotificationManager.Policy.PRIORITY_SENDERS_ANY, effects)
        // "Total silence" would also mute the game, so every mode keeps the priority filter.
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        return true
    }

    fun restoreDnd(nm: NotificationManager) {
        if (!nm.isNotificationPolicyAccessGranted) return
        if (prefs.getB("s_pol_set", false)) {
            try {
                nm.notificationPolicy = NotificationManager.Policy(prefs.getI("s_pol_cat", 0), prefs.getI("s_pol_calls", 0), prefs.getI("s_pol_msg", 0))
            } catch (e: Exception) { }
            prefs.putB("s_pol_set", false)
        }
        if (prefs.savedFilter != -1) nm.setInterruptionFilter(prefs.savedFilter)
        prefs.savedFilter = -1
    }

    companion object {
        val KEYS = listOf(
            Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS, Settings.System.SCREEN_OFF_TIMEOUT,
            Settings.System.ACCELEROMETER_ROTATION, Settings.System.HAPTIC_FEEDBACK_ENABLED, Settings.System.SOUND_EFFECTS_ENABLED,
        )
    }
}
