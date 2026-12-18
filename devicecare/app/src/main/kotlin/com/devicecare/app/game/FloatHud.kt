package com.devicecare.app.game

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView

/** Small always-on-top read-out (temperature, ping, free RAM, Hz). Drag to move, tap = strong optimise. */
class FloatHud(private val ctx: Context, private val onTap: () -> Unit) {
    private val wm get() = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var tv: TextView? = null
    private var lp: WindowManager.LayoutParams? = null

    fun show(): Boolean {
        if (!android.provider.Settings.canDrawOverlays(ctx)) return false
        main.post {
            try {
                if (tv != null) return@post
                val d = ctx.resources.displayMetrics.density
                val v = TextView(ctx).apply {
                    setTextColor(Color.WHITE); textSize = 11f; setPadding((8 * d).toInt(), (5 * d).toInt(), (8 * d).toInt(), (5 * d).toInt())
                    background = GradientDrawable().apply { setColor(0x99000000.toInt()); cornerRadius = 12 * d }
                    text = "…"
                }
                val p = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply { gravity = Gravity.TOP or Gravity.START; x = (12 * d).toInt(); y = (40 * d).toInt() }
                var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
                v.setOnTouchListener { _, e ->
                    when (e.action) {
                        MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = p.x; oy = p.y; moved = false }
                        MotionEvent.ACTION_MOVE -> {
                            if (Math.abs(e.rawX - sx) > 12 || Math.abs(e.rawY - sy) > 12) moved = true
                            if (moved) { p.x = ox + (e.rawX - sx).toInt(); p.y = oy + (e.rawY - sy).toInt(); try { wm.updateViewLayout(v, p) } catch (_: Exception) { } }
                        }
                        MotionEvent.ACTION_UP -> if (!moved) onTap()
                    }
                    true
                }
                wm.addView(v, p); tv = v; lp = p
            } catch (e: Exception) { }
        }
        return true
    }

    fun update(text: String) { main.post { tv?.text = text } }

    fun hide() {
        main.post { try { tv?.let { wm.removeView(it) } } catch (e: Exception) { }; tv = null }
    }
}
