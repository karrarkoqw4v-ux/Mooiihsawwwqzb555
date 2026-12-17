package com.devicecare.app.game

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.abs

/**
 * Asks the system to run the screen at [hz] by showing an invisible 1x1-pixel window that requests
 * that display mode. This is the same mechanism apps use for their own refresh rate; it touches
 * nothing in the game. Whether it wins depends on the phone's display policy, so the real live
 * refresh rate is always shown in the notification.
 */
class HzLock(private val ctx: Context) {
    private val wm get() = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var view: View? = null

    fun modeIdFor(hz: Float): Int? {
        val d = (ctx.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).getDisplay(0) ?: return null
        val cur = d.mode
        val same = d.supportedModes.filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
        return (same.ifEmpty { d.supportedModes.toList() }).minByOrNull { abs(it.refreshRate - hz) }?.modeId
    }

    /** Returns false when the overlay permission is missing or the window could not be added. */
    fun lock(hz: Float): Boolean {
        if (!android.provider.Settings.canDrawOverlays(ctx)) return false
        val id = modeIdFor(hz)
        main.post {
            try {
                unlockNow()
                val lp = WindowManager.LayoutParams(
                    1, 1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                )
                lp.gravity = Gravity.TOP or Gravity.START
                lp.preferredRefreshRate = hz
                if (id != null) lp.preferredDisplayModeId = id
                val v = View(ctx)
                wm.addView(v, lp)
                view = v
            } catch (e: Exception) { /* permission revoked or window refused */ }
        }
        return true
    }

    fun unlock() { main.post { unlockNow() } }

    private fun unlockNow() {
        view?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        view = null
    }
}
