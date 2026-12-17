package com.devicecare.app.game

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.devicecare.app.core.Prefs
import com.devicecare.app.perf.Boost

/**
 * While a focus session is active: declines incoming calls of chat/social apps (WhatsApp, TikTok,
 * Instagram…) by pressing the "decline" button of their own call notification, removes the
 * notification and stops the app. Other notifications are snoozed and come back after the game.
 * Game audio is not touched. Needs the "Notification access" permission.
 */
class CallBlocker : NotificationListenerService() {
    private val declineWords = listOf("decline", "reject", "dismiss", "ignore", "hang up", "رفض", "تجاهل", "إنهاء", "انهاء")

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try { handle(sbn) } catch (e: Exception) { }
    }

    private fun handle(sbn: StatusBarNotification) {
        val prefs = Prefs(applicationContext)
        if (!prefs.sessionActive) return
        val cfg = FocusConfig(prefs)
        val st = BoostState.flow.value
        val pkg = sbn.packageName
        if (pkg == packageName || pkg == st.pkg || pkg in cfg.keepApps) return
        if (pkg in Boost.protectedPackages(applicationContext)) return
        val n = sbn.notification
        val isCall = n.category == Notification.CATEGORY_CALL || (n.fullScreenIntent != null && n.category == Notification.CATEGORY_CALL)
        if (isCall && cfg.blockCalls) {
            n.actions?.firstOrNull { a -> val t = a.title?.toString()?.lowercase() ?: ""; declineWords.any { it in t } }
                ?.let { try { it.actionIntent.send() } catch (e: PendingIntent.CanceledException) { } }
            cancelNotification(sbn.key)
            Boost.stopOne(applicationContext, pkg)
            count(pkg)
        } else if (cfg.blockNotifs && !sbn.isOngoing && (n.flags and Notification.FLAG_FOREGROUND_SERVICE) == 0) {
            snoozeNotification(sbn.key, 2 * 60 * 60 * 1000L)
            count(pkg)
        }
    }

    private fun count(pkg: String) {
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }
        BoostState.flow.value = BoostState.flow.value.let { it.copy(blockedNotifs = it.blockedNotifs + 1, lastBlocked = label) }
    }
}
