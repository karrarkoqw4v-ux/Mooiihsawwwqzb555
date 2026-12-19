package com.devicecare.app.game

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/** Shared state of both HUD looks. */
open class HudBase(ctx: Context) : View(ctx) {
    var data = HudData()
    var collapsed = false
}

/** Live numbers drawn by the HUD (all read from the system, none invented). */
data class HudData(
    val hz: Int = 0, val tempText: String = "—", val tempHot: Boolean = false,
    val pingMs: Int = -1, val ramPct: Int = -1, val battery: Int = -1, val blocked: Int = 0, val cooling: Boolean = false,
)

/**
 * Game-console style read-out: angular dark strip with a red edge. Drag = move,
 * double-tap = hide into a small red tab / show again, long-press = strong optimise.
 */
class FloatHud(private val ctx: Context, private val style: Int = 0, private val onStrong: () -> Unit) {
    private val wm get() = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var view: HudBase? = null
    private var lp: WindowManager.LayoutParams? = null

    fun show(): Boolean {
        if (!android.provider.Settings.canDrawOverlays(ctx)) return false
        main.post {
            try {
                if (view != null) return@post
                val v: HudBase = if (style == 0) HudView(ctx) else RedHudView(ctx)
                val d = ctx.resources.displayMetrics.density
                val p = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; x = 0; y = (10 * d).toInt() }
                val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
                    override fun onDown(e: MotionEvent) = true
                    override fun onDoubleTap(e: MotionEvent): Boolean {
                        v.collapsed = !v.collapsed
                        v.requestLayout(); v.invalidate()
                        try { wm.updateViewLayout(v, p) } catch (_: Exception) { }
                        return true
                    }
                    override fun onLongPress(e: MotionEvent) { v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); onStrong() }
                    override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                        // gravity is TOP|CENTER_HORIZONTAL: x is an offset from the centre
                        p.x -= dx.toInt(); p.y -= dy.toInt()
                        try { wm.updateViewLayout(v, p) } catch (_: Exception) { }
                        return true
                    }
                })
                v.setOnTouchListener { _, e -> gd.onTouchEvent(e) }
                wm.addView(v, p); view = v; lp = p
            } catch (e: Exception) { }
        }
        return true
    }

    fun toggle() {
        main.post {
            val v = view ?: return@post
            v.collapsed = !v.collapsed; v.requestLayout(); v.invalidate()
            try { lp?.let { wm.updateViewLayout(v, it) } } catch (_: Exception) { }
        }
    }

    fun update(d: HudData) { main.post { view?.let { it.data = d; it.requestLayout(); it.invalidate() } } }

    fun hide() {
        main.post { try { view?.let { wm.removeView(it) } } catch (e: Exception) { }; view = null }
    }
}

class HudView(ctx: Context) : HudBase(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val green = 0xFF5BE3B5.toInt(); private val amber = 0xFFFFC23D.toInt(); private val bad = 0xFFFF5C6C.toInt()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * d; color = 0x66FFFFFF }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 13f * d }
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 13f * d; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    private val hzP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 17f * d; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    private val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt(); textSize = 10f * d }

    /** Refresh rate measured from real vsync callbacks of this window (moves with the actual display rate). */
    private var measured = 0
    private var frames = 0
    private var t0 = 0L
    private val choreo = android.view.Choreographer.getInstance()
    private val cb = object : android.view.Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (t0 == 0L) t0 = ns
            frames++
            if (ns - t0 >= 1_000_000_000L) {
                measured = Math.round(frames * 1e9 / (ns - t0)).toInt()
                frames = 0; t0 = ns
                requestLayout(); invalidate()
            }
            if (isAttachedToWindow) choreo.postFrameCallback(this)
        }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); t0 = 0L; frames = 0; choreo.postFrameCallback(cb) }
    override fun onDetachedFromWindow() { choreo.removeFrameCallback(cb); super.onDetachedFromWindow() }

    private val hz get() = if (measured in 20..240) measured else data.hz
    private fun parts(): List<Pair<String, Int>> {
        val x = data
        val l = ArrayList<Pair<String, Int>>()
        l.add(x.tempText to if (x.tempHot) amber else Color.WHITE)
        l.add((if (x.pingMs < 0) "— ms" else "${x.pingMs} ms") to (if (x.pingMs < 0) Color.WHITE else if (x.pingMs <= 60) green else if (x.pingMs <= 120) amber else bad))
        l.add((if (x.ramPct < 0) "—" else "${x.ramPct}%") to if (x.ramPct in 0..14) bad else Color.WHITE)
        return l
    }
    private val hzText get() = if (hz > 0) "${hz}Hz" else "—"
    private val subText get() = buildString {
        if (data.battery >= 0) append("${data.battery}%")
        if (data.blocked > 0) { if (isNotEmpty()) append("  •  "); append("منع ${data.blocked}") }
        if (data.cooling) { if (isNotEmpty()) append("  •  "); append("تبريد") }
    }
    private val pad = 18f * d; private val gap = 14f * d

    private fun rowWidth(): Float {
        var w = pad * 2 + hzP.measureText(hzText)
        parts().forEach { w += gap * 2 + bold.measureText(it.first) }
        return w
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        if (collapsed) { setMeasuredDimension((14 * d).toInt(), (44 * d).toInt()); return }
        val s = subText
        val w = maxOf(rowWidth(), if (s.isEmpty()) 0f else sub.measureText(s) + pad * 2)
        setMeasuredDimension(w.toInt() + 2, ((if (s.isEmpty()) 38 else 50) * d).toInt())
    }

    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (collapsed) {
            fill.shader = null; fill.color = 0x99FFFFFF.toInt()
            cv.drawRoundRect(0f, 0f, w, h, w / 2, w / 2, fill)
            return
        }
        val r = if (subText.isEmpty()) h / 2 else 22f * d
        val rect = RectF(1f, 1f, w - 1f, h - 1f)
        fill.shader = null; fill.color = 0x73101218
        cv.drawRoundRect(rect, r, r, fill)
        fill.shader = LinearGradient(0f, 0f, 0f, h, 0x38FFFFFF, 0x14FFFFFF, Shader.TileMode.CLAMP)
        cv.drawRoundRect(rect, r, r, fill)
        cv.drawRoundRect(rect, r, r, edge)
        val base = (if (subText.isEmpty()) h / 2 else h * 0.43f) + 6f * d
        var x = pad
        cv.drawText(hzText, x, base, hzP); x += hzP.measureText(hzText)
        for (p in parts()) {
            x += gap - 3f * d
            fill.shader = null; fill.color = 0x66FFFFFF
            cv.drawCircle(x + 3f * d, base - 5f * d, 1.8f * d, fill)
            x += 3f * d + gap - 3f * d + 3f * d
            bold.color = p.second
            cv.drawText(p.first, x, base, bold); x += bold.measureText(p.first)
        }
        val s = subText
        if (s.isNotEmpty()) cv.drawText(s, (w - sub.measureText(s)) / 2, h - 9f * d, sub)
    }
}

class RedHudView(ctx: Context) : HudBase(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val red = 0xFFFF2A46.toInt(); private val amber = 0xFFFFC23D.toInt(); private val green = 0xFF2DD4A7.toInt()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * d; color = 0xAAFF2A46.toInt() }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC3C8D6.toInt(); textSize = 11f * d }
    private val value = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 12.5f * d; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    private val hzBig = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red; textSize = 18f * d; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    private val hzUnit = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red; textSize = 12f * d; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    private val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8B92A5.toInt(); textSize = 10f * d }

    private class Item(val label: String, val value: String, val color: Int)

    private fun items(): List<Item> {
        val x = data
        return listOf(
            Item("RAM", if (x.ramPct < 0) "—" else "${x.ramPct}%", if (x.ramPct in 0..14) red else Color.WHITE),
            Item("PING", if (x.pingMs < 0) "—" else "${x.pingMs}", if (x.pingMs < 0) Color.WHITE else if (x.pingMs <= 60) green else if (x.pingMs <= 120) amber else red),
            Item("", x.tempText, if (x.tempHot) amber else Color.WHITE),
        )
    }

    private val hzText get() = if (data.hz > 0) "${data.hz}" else "—"
    private val subText get() = buildString {
        if (data.battery >= 0) append("BAT ${data.battery}%")
        if (data.blocked > 0) { if (isNotEmpty()) append("  •  "); append("BLOCKED ${data.blocked}") }
        if (data.cooling) { if (isNotEmpty()) append("  •  "); append("COOLING") }
    }

    private val pad = 12f * d; private val gap = 14f * d
    private fun rowWidth(): Float {
        var w = pad * 2
        items().forEach { w += (if (it.label.isEmpty()) 0f else label.measureText(it.label + " ")) + value.measureText(it.value) + gap }
        w += hzBig.measureText(hzText) + hzUnit.measureText("Hz")
        return w
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        if (collapsed) { setMeasuredDimension((16 * d).toInt(), (46 * d).toInt()); return }
        val sub = subText
        val w = maxOf(rowWidth(), if (sub.isEmpty()) 0f else this.sub.measureText(sub) + pad * 2)
        setMeasuredDimension(w.toInt() + 1, ((if (sub.isEmpty()) 34 else 48) * d).toInt())
    }

    private fun cutPath(w: Float, h: Float, c: Float, left: Boolean = true) = Path().apply {
        moveTo(c, 0f); lineTo(w, 0f); lineTo(w, h - c); lineTo(w - c, h); lineTo(0f, h); lineTo(0f, c); close()
    }

    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (collapsed) {
            fill.shader = null; fill.color = red; fill.setShadowLayer(8f * d, 0f, 0f, red)
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            cv.drawPath(Path().apply { moveTo(0f, 8f * d); lineTo(w, 0f); lineTo(w, h); lineTo(0f, h - 8f * d); close() }, fill)
            fill.clearShadowLayer()
            return
        }
        fill.shader = LinearGradient(0f, 0f, 0f, h, 0xF2171A22.toInt(), 0xF20A0B10.toInt(), Shader.TileMode.CLAMP)
        val p = cutPath(w - 1f, h - 1f, 10f * d)
        cv.drawPath(p, fill); cv.drawPath(p, edge)
        // right to left: Hz first (red, big), then the others
        val base = (if (subText.isEmpty()) h / 2 else h * 0.42f) + 6f * d
        var x = w - pad
        val hzUnitW = hzUnit.measureText("Hz"); x -= hzUnitW
        cv.drawText("Hz", x, base, hzUnit)
        val hzW = hzBig.measureText(hzText); x -= hzW
        cv.drawText(hzText, x, base, hzBig)
        for (it in items().asReversed()) {
            x -= gap
            sepAt(cv, x + gap * 0.5f, base)
            value.color = it.color
            val vw = value.measureText(it.value); x -= vw
            cv.drawText(it.value, x, base, value)
            if (it.label.isNotEmpty()) { val lw = label.measureText(it.label + " "); x -= lw; cv.drawText(it.label + " ", x, base, label) }
        }
        val s = subText
        if (s.isNotEmpty()) cv.drawText(s, (w - sub.measureText(s)) / 2, h - 9f * d, sub)
    }

    private fun sepAt(cv: Canvas, x: Float, base: Float) {
        fill.shader = null; fill.color = 0x44FFFFFF
        cv.drawRect(x, base - 14f * d, x + 1f, base + 2f * d, fill)
    }
}
