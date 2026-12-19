package com.devicecare.app.game

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.LinearLayout
import com.devicecare.app.core.Prefs

/**
 * Small transparent bubble over the game with a fan of round buttons (boost, cool, strip, exit).
 * The window is only as big as the bubble (and the fan while open), so every other touch reaches
 * the game untouched. Tap = open/close the fan, drag = move (position is remembered).
 */
class FloatBubble(
    private val ctx: Context, private val prefs: Prefs,
    private val onBoost: () -> Unit, private val onCool: () -> Unit,
    private val onHud: () -> Unit, private val onExit: () -> Unit,
) {
    private val wm get() = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var lp: WindowManager.LayoutParams? = null
    private val d = ctx.resources.displayMetrics.density

    /** [onResult] gets null when the bubble is on screen, otherwise the real reason it is not. */
    fun show(onResult: (String?) -> Unit = {}) {
        if (!android.provider.Settings.canDrawOverlays(ctx)) { onResult("صلاحية الظهور فوق التطبيقات مو ممنوحة"); return }
        main.post {
            try { build(); onResult(null) } catch (e: Throwable) { onResult("${e.javaClass.simpleName}: ${e.message}") }
        }
    }

    fun hide() { main.post { try { root?.let { wm.removeView(it) } } catch (e: Exception) { }; root = null } }

    private enum class G { BOLT, SNOW, STRIP, CLOSE, SHIELD, HEX }

    private inner class Btn(val g: G, val size: Int, val bg: Int, val edge: Int) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        init { layoutParams = LinearLayout.LayoutParams(size, size).apply { topMargin = (7 * d).toInt() } }
        override fun onDraw(c: Canvas) {
            val cx = width / 2f; val cy = height / 2f; val r = width / 2f - 2 * d
            p.style = Paint.Style.FILL; p.color = bg; c.drawCircle(cx, cy, r, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * d; p.color = edge; c.drawCircle(cx, cy, r, p)
            p.strokeWidth = 2.1f * d; p.color = 0xF2FFFFFF.toInt(); p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
            val s = width * 0.22f
            when (g) {
                G.BOLT -> c.drawPath(Path().apply { moveTo(cx + s * .3f, cy - s * 1.2f); lineTo(cx - s * .7f, cy + s * .15f); lineTo(cx, cy + s * .15f); lineTo(cx - s * .3f, cy + s * 1.2f); lineTo(cx + s * .7f, cy - s * .15f); lineTo(cx, cy - s * .15f); close() }, p)
                G.SNOW -> for (k in 0 until 3) { val a = Math.toRadians(k * 60.0 + 90); val x = (Math.cos(a) * s * 1.2).toFloat(); val y = (Math.sin(a) * s * 1.2).toFloat(); c.drawLine(cx - x, cy - y, cx + x, cy + y, p) }
                G.STRIP -> c.drawRoundRect(cx - s * 1.2f, cy - s * .55f, cx + s * 1.2f, cy + s * .55f, s * .4f, s * .4f, p)
                G.CLOSE -> { c.drawLine(cx - s, cy - s, cx + s, cy + s, p); c.drawLine(cx + s, cy - s, cx - s, cy + s, p) }
                G.HEX -> {
                    p.style = Paint.Style.FILL; p.color = 0xFFFF2A46.toInt()
                    c.drawPath(Path().apply { val q = s * 1.25f; for (k in 0 until 6) { val a = Math.toRadians(k * 60.0 - 90); val x = cx + (Math.cos(a) * q).toFloat(); val y = cy + (Math.sin(a) * q).toFloat(); if (k == 0) moveTo(x, y) else lineTo(x, y) }; close() }, p)
                }
                G.SHIELD -> c.drawPath(Path().apply {
                    val q = s * 1.15f
                    moveTo(cx, cy - q); lineTo(cx + q, cy - q * .55f); lineTo(cx + q, cy + q * .1f)
                    quadTo(cx + q, cy + q * .8f, cx, cy + q * 1.1f); quadTo(cx - q, cy + q * .8f, cx - q, cy + q * .1f); lineTo(cx - q, cy - q * .55f); close()
                }, p)
            }
        }
    }

    private fun build() {
        if (root != null) return
        val r = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR; gravity = Gravity.CENTER_VERTICAL }
        val fan = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE; gravity = Gravity.CENTER_HORIZONTAL }
        val small = (40 * d).toInt()
        val dark = 0xD90A0A0E.toInt(); val rim = 0xCCFF2A46.toInt()
        fun add(g: G, shift: Float, edge: Int = rim, click: () -> Unit) {
            val b = Btn(g, small, dark, edge)
            b.translationX = shift * d
            b.setOnClickListener { b.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); click() }
            fan.addView(b)
        }
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val sw = ctx.resources.displayMetrics.widthPixels
            x = prefs.getI("bubble_x", sw - (80 * d).toInt()); y = prefs.getI("bubble_y", (90 * d).toInt())
        }
        fun close() { fan.visibility = View.GONE; relayout(r, p) }
        add(G.BOLT, 10f) { close(); onBoost() }
        add(G.SNOW, 0f) { close(); onCool() }
        add(G.STRIP, 0f) { close(); onHud() }
        add(G.CLOSE, 10f, 0xCCFF5C6C.toInt()) { close(); onExit() }
        val bubble = Btn(G.HEX, (50 * d).toInt(), 0x800A0A0E.toInt(), 0xFFFF2A46.toInt())
        (bubble.layoutParams as LinearLayout.LayoutParams).topMargin = 0
        (fan.layoutParams ?: LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        r.addView(fan, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = (4 * d).toInt() })
        r.addView(bubble)

        val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                fan.visibility = if (fan.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                relayout(r, p); return true
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                p.x -= dx.toInt(); p.y -= dy.toInt(); relayout(r, p); return true
            }
        })
        bubble.setOnTouchListener { _, e ->
            val res = gd.onTouchEvent(e)
            if (e.action == MotionEvent.ACTION_UP) { prefs.putI("bubble_x", p.x); prefs.putI("bubble_y", p.y) }
            res
        }
        wm.addView(r, p); root = r; lp = p
    }

    private fun relayout(v: View, p: WindowManager.LayoutParams) { try { wm.updateViewLayout(v, p) } catch (_: Exception) { } }

    companion object {
        private var test: FloatBubble? = null
        /** Settings "try it now": shows or hides a bubble without a game session; [onMsg] gets the real result. */
        fun toggleTest(ctx: Context, onMsg: (String) -> Unit) {
            val app = ctx.applicationContext
            test?.let { it.hide(); test = null; onMsg("انشالت دائرة التجربة"); return }
            val b = FloatBubble(app, Prefs(app), {}, {}, {}, {})
            b.show { err ->
                if (err == null) { test = b; onMsg("طلعت الدائرة (أعلى يمين الشاشة). اضغط الزر مرة ثانية لإخفائها.") }
                else onMsg("ما طلعت: $err")
            }
        }
    }
}
