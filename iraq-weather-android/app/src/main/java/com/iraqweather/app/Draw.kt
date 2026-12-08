package com.iraqweather.app

import android.graphics.*
import kotlin.math.*

fun c(r: Int, g: Int, b: Int, a: Int = 255): Int = Color.argb(a, r, g, b)
fun withA(color: Int, a: Int): Int = (color and 0x00ffffff) or (a.coerceIn(0, 255) shl 24)

object Th {
    val BG_TOP = c(5, 14, 30); val BG_MID = c(8, 30, 56); val BG_BOT = c(6, 18, 36)
    val ACCENT = c(76, 201, 240); val GOLD = c(255, 200, 61); val TEXT = c(240, 247, 255)
    val TEXT_DIM = c(150, 178, 208); val WARN = c(255, 92, 92); val OK = c(90, 220, 150); val RAIN = c(120, 190, 255)
    val CARD_TOP = c(22, 56, 94, 175); val CARD_BOT = c(9, 26, 50, 205)

    val TEMP = listOf(0f to c(70, 130, 255), 10f to c(80, 190, 255), 16f to c(80, 225, 220), 21f to c(170, 230, 110),
        27f to c(255, 205, 70), 34f to c(255, 140, 50), 42f to c(255, 70, 60))
    val WIND = listOf(0f to c(60, 120, 170), 15f to c(80, 200, 210), 30f to c(180, 240, 230), 50f to c(255, 255, 255))
    val HUM = listOf(0f to c(200, 170, 110), 35f to c(150, 200, 160), 65f to c(70, 170, 230), 100f to c(60, 100, 255))
    val DUST = listOf(0f to c(70, 150, 190), 50f to c(150, 215, 140), 100f to c(240, 205, 90), 200f to c(240, 130, 50), 400f to c(200, 60, 60))
    val RAINR = listOf(0f to c(60, 90, 130), 30f to c(80, 150, 230), 60f to c(110, 120, 255), 100f to c(170, 90, 255))

    fun ramp(stops: List<Pair<Float, Int>>, v: Float): Int {
        if (v <= stops.first().first) return stops.first().second
        for (i in 0 until stops.size - 1) {
            val (v0, c0) = stops[i]; val (v1, c1) = stops[i + 1]
            if (v <= v1) {
                val t = (v - v0) / (v1 - v0)
                fun l(a: Int, b: Int) = (a + (b - a) * t).toInt()
                return c(l(Color.red(c0), Color.red(c1)), l(Color.green(c0), Color.green(c1)), l(Color.blue(c0), Color.blue(c1)))
            }
        }
        return stops.last().second
    }
}

object Fonts { lateinit var regular: Typeface; lateinit var bold: Typeface }

/** مرسام مشترك (الرسم كله على خيط الواجهة). */
val P = Paint(Paint.ANTI_ALIAS_FLAG)
private val TP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)

fun Paint.fill(color: Int): Paint { reset(); isAntiAlias = true; style = Paint.Style.FILL; this.color = color; return this }
fun Paint.stroke(color: Int, w: Float, cap: Paint.Cap = Paint.Cap.ROUND): Paint {
    reset(); isAntiAlias = true; style = Paint.Style.STROKE; this.color = color; strokeWidth = w
    strokeCap = cap; strokeJoin = Paint.Join.ROUND; return this
}
fun Paint.shade(sh: Shader): Paint { reset(); isAntiAlias = true; style = Paint.Style.FILL; shader = sh; return this }

fun lin(x0: Float, y0: Float, x1: Float, y1: Float, vararg cs: Int) =
    LinearGradient(x0, y0, x1, y1, cs, null, Shader.TileMode.CLAMP)
fun lin(x0: Float, y0: Float, x1: Float, y1: Float, pos: FloatArray, cs: IntArray) =
    LinearGradient(x0, y0, x1, y1, cs, pos, Shader.TileMode.CLAMP)
fun rad(cx: Float, cy: Float, r: Float, c0: Int, c1: Int) =
    RadialGradient(cx, cy, max(r, 0.01f), c0, c1, Shader.TileMode.CLAMP)

fun Canvas.circle(cx: Float, cy: Float, r: Float, p: Paint) = drawCircle(cx, cy, r, p)
fun Canvas.rrect(r: RectF, rx: Float, p: Paint) = drawRoundRect(r, rx, rx, p)
fun Canvas.line(x0: Float, y0: Float, x1: Float, y1: Float, p: Paint) = drawLine(x0, y0, x1, y1, p)

fun textWidth(s0: String, px: Float, bold: Boolean = false): Float {
    val s = I18n.tr(s0)
    TP.textSize = px; TP.typeface = if (bold) Fonts.bold else Fonts.regular
    return TP.measureText(s)
}

/** نص: (x,y)= نقطة الاتجاه (r/l/c) ومركز الارتفاع. يرجع المستطيل المشغول. */
fun Canvas.txt(s0: String, x: Float, y: Float, px: Float, color: Int = Th.TEXT, bold: Boolean = false,
               al: Char = 'r', shadow: Boolean = false): RectF {
    val s = I18n.tr(s0)
    TP.textSize = px; TP.typeface = if (bold) Fonts.bold else Fonts.regular; TP.style = Paint.Style.FILL
    val w = TP.measureText(s)
    val left = when (al) { 'r' -> x - w; 'l' -> x; else -> x - w / 2 }
    val fm = TP.fontMetrics
    val base = y - (fm.ascent + fm.descent) / 2
    if (shadow) { TP.color = c(0, 8, 20, 190); drawText(s, left + 1.2f, base + 1.6f, TP) }
    TP.color = color
    drawText(s, left, base, TP)
    return RectF(left, y - px / 2, left + w, y + px / 2)
}

fun Canvas.glass(r: RectF, radius: Float = 26f, tintTop: Int = Th.CARD_TOP) {
    rrect(r, radius, P.shade(lin(r.left, r.top, r.left, r.bottom, tintTop, Th.CARD_BOT)))
    rrect(r, radius, P.stroke(c(140, 205, 255, 80), 1.6f).also {
        it.shader = lin(r.left, r.top, r.right, r.bottom, c(170, 225, 255, 120), c(120, 190, 255, 60)) })
}

// ------------------------- أيقونات الطقس -------------------------
fun cloudPath(cx: Float, cy: Float, w: Float): Path {
    val h = w * 0.62f
    return Path().apply {
        addRoundRect(RectF(cx - w / 2, cy + h * 0.02f, cx + w / 2, cy + h * 0.48f), h * 0.23f, h * 0.23f, Path.Direction.CW)
        addCircle(cx - 0.24f * w, cy + 0.07f * h, 0.17f * w, Path.Direction.CW)
        addCircle(cx + 0.02f * w, cy - 0.02f * h, 0.27f * w, Path.Direction.CW)
        addCircle(cx + 0.29f * w, cy + 0.10f * h, 0.18f * w, Path.Direction.CW)
    }
}

fun Canvas.cloud(cx: Float, cy: Float, w: Float, dark: Float = 0f, alpha: Int = 255) {
    val path = cloudPath(cx, cy, w)
    val top = c((250 - 45 * dark).toInt(), (252 - 38 * dark).toInt(), (255 - 25 * dark).toInt(), alpha)
    val bot = c((172 - 70 * dark).toInt(), (194 - 72 * dark).toInt(), (228 - 78 * dark).toInt(), alpha)
    val sh = Path(path); sh.offset(0f, w * 0.035f)
    drawPath(sh, P.fill(c(0, 10, 30, 60 * alpha / 255)))
    drawPath(path, P.shade(lin(cx, cy - 0.28f * w, cx, cy + 0.32f * w, top, bot)))
    drawPath(path, P.stroke(c(255, 255, 255, 70 * alpha / 255), max(0.6f, w * 0.012f)))
}

fun Canvas.sun(cx: Float, cy: Float, r: Float, t: Float, rays: Boolean = true) {
    drawCircle(cx, cy, r * 2.6f, P.shade(rad(cx, cy, r * 2.6f, c(255, 205, 70, 120), c(255, 190, 40, 0))))
    if (rays) {
        val pen = P.stroke(c(255, 196, 52), max(1.2f, r * 0.17f))
        for (i in 0 until 12) {
            val a = t * 0.35f + i * PI.toFloat() / 6
            val r1 = r * if (i % 2 == 1) 1.38f else 1.34f
            val r2 = r * if (i % 2 == 1) 1.78f else 1.62f
            drawLine(cx + cos(a) * r1, cy + sin(a) * r1, cx + cos(a) * r2, cy + sin(a) * r2, pen)
        }
    }
    val g = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f,
        intArrayOf(c(255, 249, 180), c(255, 204, 48), c(255, 148, 0)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    drawCircle(cx, cy, r, P.shade(g))
}

fun Canvas.moon(cx: Float, cy: Float, r: Float) {
    drawCircle(cx, cy, r * 2.2f, P.shade(rad(cx, cy, r * 2.2f, c(190, 215, 255, 80), c(190, 215, 255, 0))))
    val a = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
    val b = Path().apply { addCircle(cx + r * 0.5f, cy - r * 0.28f, r * 0.86f, Path.Direction.CW) }
    a.op(b, Path.Op.DIFFERENCE)
    drawPath(a, P.shade(lin(cx - r, cy - r, cx + r, cy + r, c(255, 250, 220), c(200, 215, 245))))
}

private fun Canvas.drops(cx: Float, y0: Float, w: Float, t: Float, n: Int = 5) {
    for (i in 0 until n) {
        val ph = (t * 0.9f + i.toFloat() / n) % 1f
        val x = cx + (i - (n - 1) / 2f) * w * 0.16f - ph * w * 0.03f
        val y = y0 + ph * w * 0.2f
        val pen = P.stroke(c(120, 190, 255, (255 * min(1f, (1 - ph) * 2.2f)).toInt()), max(1.2f, w * 0.035f))
        drawLine(x, y, x - w * 0.045f, y + w * 0.13f, pen)
    }
}

private fun Canvas.bolt(cx: Float, cy: Float, s: Float) {
    val pts = arrayOf(0.10f to -0.50f, -0.30f to 0.10f, -0.04f to 0.10f, -0.16f to 0.55f, 0.32f to -0.12f, 0.04f to -0.12f, 0.22f to -0.50f)
    val path = Path()
    pts.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(cx + x * s, cy + y * s) else path.lineTo(cx + x * s, cy + y * s) }
    path.close()
    drawPath(path, P.shade(lin(cx, cy - s * 0.5f, cx, cy + s * 0.55f, c(255, 244, 150), c(255, 170, 20))))
}

fun Canvas.weather(kind: String, cx: Float, cy: Float, s: Float, t: Float, night: Boolean = false) {
    when (kind) {
        "clear" -> if (night) moon(cx, cy, s * 0.28f) else sun(cx, cy, s * 0.24f, t)
        "partly" -> {
            if (night) moon(cx - s * 0.12f, cy - s * 0.14f, s * 0.2f) else sun(cx + s * 0.16f, cy - s * 0.16f, s * 0.2f, t)
            cloud(cx - s * 0.04f, cy + s * 0.1f, s * 0.8f)
        }
        "cloud" -> { cloud(cx + s * 0.2f, cy - s * 0.14f, s * 0.5f, 0.45f, 235); cloud(cx - s * 0.03f, cy + s * 0.06f, s * 0.82f) }
        "rain" -> { cloud(cx, cy - s * 0.12f, s * 0.82f, 0.55f); drops(cx, cy + s * 0.2f, s, t) }
        "storm" -> { cloud(cx, cy - s * 0.14f, s * 0.84f, 0.8f); drops(cx - s * 0.22f, cy + s * 0.22f, s * 0.8f, t, 2); bolt(cx + s * 0.04f, cy + s * 0.24f, s * 0.38f) }
        "fog" -> {
            cloud(cx, cy - s * 0.1f, s * 0.8f, 0.25f)
            val pen = P.stroke(c(200, 215, 240, 210), s * 0.045f)
            listOf(0.62f, 0.5f, 0.36f).forEachIndexed { i, w -> val y = cy + s * (0.24f + i * 0.1f); drawLine(cx - s * w / 2, y, cx + s * w / 2, y, pen) }
        }
        else -> {
            cloud(cx, cy - s * 0.12f, s * 0.82f, 0.3f)
            for (i in 0 until 3) { val ph = (t * 0.5f + i / 3f) % 1f
                drawCircle(cx + (i - 1) * s * 0.2f, cy + s * 0.2f + ph * s * 0.16f, s * 0.032f, P.fill(c(240, 248, 255))) }
        }
    }
}

// ------------------------- أيقونات خطية -------------------------
fun Canvas.icon(name: String, cx: Float, cy: Float, s: Float, color: Int, width: Float = s * 0.075f) {
    save(); translate(cx, cy); scale(s, s)
    val pen = P.stroke(color, width / s)
    fun L(a: Float, b: Float, c2: Float, d: Float) = drawLine(a, b, c2, d, pen)
    fun path(block: Path.() -> Unit) = Path().apply(block)
    when (name) {
        "bell" -> {
            drawPath(path { moveTo(-.28f, .2f); cubicTo(-.2f, .12f, -.24f, -.02f, -.24f, -.1f); cubicTo(-.24f, -.3f, .24f, -.3f, .24f, -.1f)
                cubicTo(.24f, -.02f, .2f, .12f, .28f, .2f); close() }, pen)
            drawArc(RectF(-.09f, .2f, .09f, .34f), 0f, 180f, false, pen); L(0f, -.34f, 0f, -.28f)
        }
        "search" -> { drawCircle(-.08f, -.08f, .24f, pen); L(.1f, .1f, .3f, .3f) }
        "gear" -> {
            drawCircle(0f, 0f, .2f, pen); drawCircle(0f, 0f, .075f, pen)
            for (i in 0 until 8) { val a = i * PI.toFloat() / 4; L(cos(a) * .28f, sin(a) * .28f, cos(a) * .38f, sin(a) * .38f) }
        }
        "locate" -> drawPath(path { moveTo(.32f, -.32f); lineTo(-.28f, -.04f); lineTo(-.02f, .04f); lineTo(.06f, .3f); close() }, pen)
        "pin" -> {
            drawPath(path { moveTo(0f, .34f); cubicTo(-.36f, -.02f, -.24f, -.32f, 0f, -.32f); cubicTo(.24f, -.32f, .36f, -.02f, 0f, .34f) }, pen)
            drawCircle(0f, -.1f, .08f, pen)
        }
        "drop" -> drawPath(path { moveTo(0f, -.34f); cubicTo(.08f, -.16f, .26f, -.02f, .26f, .12f)
            cubicTo(.26f, .34f, -.26f, .34f, -.26f, .12f); cubicTo(-.26f, -.02f, -.08f, -.16f, 0f, -.34f) }, pen)
        "wind" -> listOf(Triple(-.16f, .16f, -.12f), Triple(0f, .26f, -.12f), Triple(.16f, .1f, .12f)).forEach { (y, x2, r) ->
            drawPath(path { moveTo(-.34f, y); lineTo(x2, y); cubicTo(x2 + .16f, y, x2 + .16f, y + r * 1.4f, x2, y + r * 1.4f) }, pen) }
        "gauge" -> { drawCircle(0f, 0f, .3f, pen); L(0f, 0f, .14f, -.14f); drawCircle(0f, 0f, .03f, pen) }
        "thermo" -> { drawRoundRect(RectF(-.08f, -.36f, .08f, .14f), .08f, .08f, pen); drawCircle(0f, .22f, .14f, pen); L(0f, -.14f, 0f, .2f) }
        "rain" -> { drawPath(cloudPath(0f, -.08f, .78f), pen); L(-.14f, .18f, -.2f, .32f); L(0f, .18f, -.06f, .32f); L(.14f, .18f, .08f, .32f) }
        "calendar" -> {
            drawRoundRect(RectF(-.32f, -.26f, .32f, .34f), .08f, .08f, pen); L(-.32f, -.08f, .32f, -.08f)
            L(-.16f, -.36f, -.16f, -.2f); L(.16f, -.36f, .16f, -.2f)
            val dot = P.stroke(color, .1f)
            for (x in listOf(-.16f, 0f, .16f)) for (y in listOf(.06f, .2f)) drawPoint(x, y, dot)
        }
        "radar" -> {
            drawArc(RectF(-.34f, -.18f, .14f, .3f), 190f, 190f, false, pen); L(-.1f, .05f, .08f, .34f); L(-.2f, .34f, .12f, .34f)
            drawArc(RectF(0f, -.36f, .34f, -.02f), 270f, 90f, false, pen); drawArc(RectF(-.08f, -.44f, .44f, .08f), 270f, 90f, false, pen)
        }
        "house" -> {
            drawPath(path { moveTo(-.36f, 0f); lineTo(0f, -.34f); lineTo(.36f, 0f) }, pen)
            drawPath(path { moveTo(-.26f, -.1f); lineTo(-.26f, .32f); lineTo(.26f, .32f); lineTo(.26f, -.1f) }, pen)
            drawRoundRect(RectF(-.08f, .1f, .08f, .32f), .08f, .04f, pen)
        }
        "doc" -> { drawRoundRect(RectF(-.28f, -.34f, .28f, .34f), .08f, .08f, pen); L(-.14f, -.12f, .14f, -.12f); L(-.14f, .02f, .14f, .02f); L(-.14f, .16f, .04f, .16f) }
        "bars" -> { drawRoundRect(RectF(-.32f, 0f, -.16f, .32f), .04f, .04f, pen); drawRoundRect(RectF(-.08f, -.32f, .08f, .32f), .04f, .04f, pen)
            drawRoundRect(RectF(.16f, -.14f, .32f, .32f), .04f, .04f, pen) }
        "sun" -> { drawCircle(0f, 0f, .14f, pen); for (i in 0 until 8) { val a = i * PI.toFloat() / 4; L(cos(a) * .24f, sin(a) * .24f, cos(a) * .38f, sin(a) * .38f) } }
        "dust" -> { val dot = P.stroke(color, .11f)
            listOf(-.28f to -.2f, -.05f to -.28f, .2f to -.16f, -.18f to 0f, .08f to .02f, .3f to .08f, -.3f to .22f, -.02f to .26f, .22f to .28f)
                .forEach { (x, y) -> drawPoint(x, y, dot) } }
        "arrow_left" -> { L(.3f, 0f, -.3f, 0f); L(-.3f, 0f, -.12f, -.18f); L(-.3f, 0f, -.12f, .18f) }
        "arrow_right" -> { L(-.3f, 0f, .3f, 0f); L(.3f, 0f, .12f, -.18f); L(.3f, 0f, .12f, .18f) }
    }
    restore()
}
