package com.devicecare.app.game

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.LinearLayout
import android.widget.TextView
import com.devicecare.app.core.Prefs

/**
 * Small transparent bubble over the game. It only occupies its own few pixels, so every other touch
 * goes straight to the game with no extra hop. Tap = one "boost" button (hides after 2 s),
 * long-press = quick menu, drag = move (position is remembered).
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

    fun show(): Boolean {
        if (!android.provider.Settings.canDrawOverlays(ctx)) return false
        main.post { try { build() } catch (e: Exception) { } }
        return true
    }

    fun hide() { main.post { try { root?.let { wm.removeView(it) } } catch (e: Exception) { }; root = null } }

    private fun pill(text: String, onClick: () -> Unit) = TextView(ctx).apply {
        this.text = text; setTextColor(Color.WHITE); textSize = 13f; typeface = Typeface.DEFAULT_BOLD
        setPadding((16 * d).toInt(), (9 * d).toInt(), (16 * d).toInt(), (9 * d).toInt())
        background = GradientDrawable().apply { setColor(0xC7141620.toInt()); cornerRadius = 24 * d; setStroke((1 * d).toInt(), 0x59FFFFFF) }
        setOnClickListener { onClick() }
    }

    private fun build() {
        if (root != null) return
        val r = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_LTR; gravity = Gravity.END }
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val menu = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE; gravity = Gravity.END }
        val boostPill = pill("⚡  تحسين الاستجابة") { flash(row, null); onBoost(); closeSoon(row) }.apply { visibility = View.GONE }
        val size = (46 * d).toInt()
        val bubble = object : View(ctx) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: Canvas) {
                val cx = width / 2f; val cy = height / 2f; val rr = width / 2f - 2 * d
                p.style = Paint.Style.FILL; p.color = 0x29FFFFFF; c.drawCircle(cx, cy, rr, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * d; p.color = 0x8CFFFFFF.toInt(); c.drawCircle(cx, cy, rr, p)
                // shield glyph (same as the app icon family)
                p.strokeWidth = 2.2f * d; p.color = 0xEBFFFFFF.toInt(); p.strokeJoin = Paint.Join.ROUND
                val s = 9f * d
                val path = Path().apply {
                    moveTo(cx, cy - s); lineTo(cx + s, cy - s * 0.55f); lineTo(cx + s, cy + s * 0.1f)
                    quadTo(cx + s, cy + s * 0.8f, cx, cy + s * 1.1f); quadTo(cx - s, cy + s * 0.8f, cx - s, cy + s * 0.1f)
                    lineTo(cx - s, cy - s * 0.55f); close()
                }
                c.drawPath(path, p)
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(size, size) }
        row.addView(boostPill); row.addView(bubble)
        r.addView(row); r.addView(menu)
        menu.addView(pill("⚡  تحسين") { closeMenu(menu); onBoost() }.also { it.layoutParams = mp() })
        menu.addView(pill("❄  تبريد (تبديل)") { closeMenu(menu); onCool() }.also { it.layoutParams = mp() })
        menu.addView(pill("▭  الشريط (إظهار/إخفاء)") { closeMenu(menu); onHud() }.also { it.layoutParams = mp() })
        menu.addView(pill("✕  إنهاء وضع التركيز") { closeMenu(menu); onExit() }.also { it.layoutParams = mp() })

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
        val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (menu.visibility == View.VISIBLE) { menu.visibility = View.GONE; relayout(r, p); return true }
                boostPill.visibility = if (boostPill.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                relayout(r, p)
                if (boostPill.visibility == View.VISIBLE) main.postDelayed({ boostPill.visibility = View.GONE; relayout(r, p) }, 2000)
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                bubble.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                boostPill.visibility = View.GONE; menu.visibility = View.VISIBLE; relayout(r, p)
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                p.x -= dx.toInt(); p.y -= dy.toInt(); relayout(r, p); return true
            }
        })
        bubble.setOnTouchListener { _, e ->
            val r2 = gd.onTouchEvent(e)
            if (e.action == MotionEvent.ACTION_UP) { prefs.putI("bubble_x", p.x); prefs.putI("bubble_y", p.y) }
            r2
        }
        wm.addView(r, p); root = r; lp = p
    }

    private fun mp() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = (6 * d).toInt() }
    private fun relayout(v: View, p: WindowManager.LayoutParams) { try { wm.updateViewLayout(v, p) } catch (_: Exception) { } }
    private fun closeMenu(m: View) { m.visibility = View.GONE; root?.let { relayout(it, lp!!) } }
    private fun flash(v: View, x: Any?) { v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
    private fun closeSoon(row: LinearLayout) { main.postDelayed({ row.getChildAt(0).visibility = View.GONE; root?.let { relayout(it, lp!!) } }, 300) }
}
