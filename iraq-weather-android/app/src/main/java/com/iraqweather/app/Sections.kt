package com.iraqweather.app

import android.graphics.*
import kotlin.math.*

/** مناطق اللمس داخل قسم مرسوم (إحداثيات التصميم). */
class Hits {
    private val list = ArrayList<Pair<RectF, () -> Unit>>()
    fun clear() = list.clear()
    fun add(r: RectF, act: () -> Unit) { list.add(r to act) }
    fun tap(x: Float, y: Float) { for (i in list.indices.reversed()) if (list[i].first.contains(x, y)) { list[i].second(); return } }
}

fun R(x: Float, y: Float, w: Float, h: Float) = RectF(x, y, x + w, y + h)

fun Canvas.button(h: Hits, r: RectF, icon: String, badge: Boolean = false, act: () -> Unit) {
    h.add(r, act)
    glass(r, 20f)
    icon(icon, r.centerX(), r.centerY(), r.width() * 0.5f, Th.TEXT)
    if (badge) {
        drawCircle(r.right - 14, r.top + 14, 7f, P.fill(c(10, 24, 44)))
        drawCircle(r.right - 14, r.top + 14, 5f, P.fill(Th.WARN))
    }
}

// ============================ الهيدر ============================
fun Canvas.drawHeader(st: AppState, h: Hits) {
    val alerts = computeAlerts(st.weather, st.windUnit)
    button(h, R(28f, 30f, 60f, 60f), "bell", alerts.isNotEmpty()) {
        st.say(if (alerts.isEmpty()) "لا توجد تنبيهات حالياً" else alerts[0].title + " — " + alerts[0].cities.take(3).joinToString("، ") { it.first })
    }
    button(h, R(104f, 30f, 60f, 60f), "search") { st.say("البحث عن المدن: قيد التطوير") }
    button(h, R(656f, 30f, 60f, 60f), "gear") { st.showSettings = true }
    weather("partly", 508f, 48f, 78f, st.t)
    txt("الأحوال الجوية", 462f, 44f, 42f, Th.TEXT, true)
    txt("جمهورية العراق", 472f, 104f, 28f, Th.TEXT_DIM)
    icon("pin", 496f, 104f, 26f, Th.TEXT_DIM)
}

// ============================ الخريطة ============================
private fun layerColor(st: AppState, w: Weather): Int = when (st.layer) {
    "temp" -> Th.ramp(Th.TEMP, w.temp.toFloat())
    "wind" -> Th.ramp(Th.WIND, w.wind.toFloat())
    "humidity" -> Th.ramp(Th.HUM, w.hum.toFloat())
    "dust" -> Th.ramp(Th.DUST, (w.pm10 ?: 0.0).toFloat())
    else -> Th.ramp(Th.RAINR, w.rain.toFloat())
}

private fun rainLevel(st: AppState, w: Weather): Float =
    if (st.layer == "rain") (if (w.rain >= 22) (w.rain / 100).toFloat() else 0f)
    else when (w.kind) { "storm" -> 0.95f; "rain" -> 0.7f; else -> 0f }

private fun dropsFor(i: Int): FloatArray {          // (ox, oy, speed, phase, len) ثابتة لكل محافظة
    val r = java.util.Random(i * 31L + 9)
    return FloatArray(70 * 5) { k -> when (k % 5) { 0, 1 -> r.nextFloat() * 2 - 1; 2 -> 0.7f + r.nextFloat() * 0.6f; 3 -> r.nextFloat(); else -> 9 + r.nextFloat() * 8 } }
}
private val DROPS = CITIES.indices.map { dropsFor(it) }

fun Canvas.drawMap(st: AppState, h: Hits) {
    save(); translate(0f, -190f)
    val rect = MapGeo.RECT
    val t = st.t
    for ((w, a) in listOf(26f to 16, 14f to 30, 7f to 60)) drawPath(MapGeo.border, P.stroke(c(76, 201, 240, a), w))
    val tr = st.terrain
    if (tr != null) {
        val flt = Paint(Paint.FILTER_BITMAP_FLAG)
        flt.alpha = 128; drawBitmap(tr.outside, null, rect, flt)
        flt.alpha = 255; drawBitmap(tr.land, null, rect, flt)
    } else {
        drawPath(MapGeo.border, P.fill(c(60, 54, 42)))
        txt("جاري تحضير التضاريس…", 380f, 500f, 24f, Th.TEXT_DIM, false, 'c')
    }
    save(); clipPath(MapGeo.border)
    for (city in CITIES) {                               // طبقة البيانات الملوّنة
        val d = MapGeo.dots.getValue(city.key); val col = layerColor(st, st.w(city.key))
        drawCircle(d.x, d.y, 120f, P.shade(rad(d.x, d.y, 120f, withA(col, 78), withA(col, 0))))
    }
    if (tr != null) {                                    // غيوم متحركة
        val cover = st.weather.values.map { when (it.kind) { "clear" -> 0.05f; "partly" -> 0.4f; "cloud" -> 0.8f; "fog" -> 0.9f; "snow" -> 0.8f; else -> 1f } }.average().toFloat()
        val tw = rect.width() * 1.5f; val th = rect.height() * 1.2f
        val flt = Paint(Paint.FILTER_BITMAP_FLAG)
        for ((tex, sp, op) in listOf(Triple(tr.clouds, 7f, 0.5f), Triple(tr.clouds2, -4f, 0.38f))) {
            val off = ((t * sp) % (tw - rect.width())).let { if (it < 0) it + (tw - rect.width()) else it }
            flt.alpha = (min(0.8f, (0.12f + cover * 0.9f) * op) * 255).toInt()
            drawBitmap(tex, null, RectF(rect.left - off, rect.top - (th - rect.height()) / 2, rect.left - off + tw, rect.top - (th - rect.height()) / 2 + th), flt)
        }
    }
    if (!st.w("baghdad").isDay) {
        drawRect(rect, P.fill(c(4, 12, 34, 120)))
        for (city in CITIES) { val d = MapGeo.dots.getValue(city.key); drawCircle(d.x, d.y, 20f, P.shade(rad(d.x, d.y, 20f, c(255, 210, 120, 150), c(255, 190, 90, 0)))) }
    }
    drawRain(st); drawDust(st)
    restore()
    for ((i, line) in listOf(MapGeo.tigris, MapGeo.euphrates, MapGeo.shatt).withIndex()) {
        val wd = if (i < 2) 1f else 1.5f
        drawPath(line, P.stroke(c(120, 205, 255, 30), 8f * wd)); drawPath(line, P.stroke(c(120, 205, 255, 80), 3.8f * wd))
        drawPath(line, P.stroke(c(120, 205, 255, 230), 1.8f * wd))
    }
    drawPath(MapGeo.border, P.stroke(c(160, 228, 255), 2.4f))
    for (city in CITIES.sortedBy { it.key == st.sel }) drawCity(st, h, city)
    restore()
    button(h, R(28f, 8f, 66f, 66f), "locate") { st.sel = "baghdad"; st.say("تم تحديد بغداد") }
    drawLegendCompass(st)
}

private fun Canvas.drawRain(st: AppState) {
    val R = 108f; val t = st.t
    CITIES.forEachIndexed { ci, city ->
        val lv = rainLevel(st, st.w(city.key)); if (lv <= 0f) return@forEachIndexed
        val d = MapGeo.dots.getValue(city.key)
        drawCircle(d.x, d.y, R * 1.5f, P.shade(rad(d.x, d.y, R * 1.5f, c(10, 25, 60, (120 * lv).toInt()), c(10, 25, 60, 0))))
        val n = (14 + 56 * lv).toInt(); val dr = DROPS[ci]
        for (i in 0 until n) {
            val ox = dr[i * 5]; val oy = dr[i * 5 + 1]; val sp = dr[i * 5 + 2]; val ph = dr[i * 5 + 3]; val ln = dr[i * 5 + 4]
            val f = (ph + t * 0.9f * sp) % 1f
            val x = d.x + ox * R - f * 14; val y = d.y - R + f * R * 2.3f
            val dist = hypot(x - d.x, y - d.y); if (dist > R) continue
            val a = (255 * sqrt(1 - dist / R) * min(1f, f * 6)).toInt()
            drawLine(x, y, x - ln * 0.4f, y + ln * 1.5f, P.stroke(c(190, 225, 255, a), 1.9f))
            if (i % 2 == 0) {
                val g = (ph * 3 + t * 0.7f * sp) % 1f
                val rx = d.x + ox * R * 0.9f; val ry = d.y + oy * R * 0.9f
                if (hypot(rx - d.x, ry - d.y) < R * 0.9f)
                    drawOval(RectF(rx - (2 + g * 9), ry - (2 + g * 9) * 0.45f, rx + (2 + g * 9), ry + (2 + g * 9) * 0.45f), P.stroke(c(190, 225, 255, (150 * (1 - g)).toInt()), 1.1f))
            }
        }
    }
}

private fun Canvas.drawDust(st: AppState) {
    if (st.layer != "dust") return
    CITIES.forEachIndexed { ci, city ->
        val pm = st.w(city.key).pm10 ?: 0.0; if (pm < 80) return@forEachIndexed
        val lv = min(1.0, pm / 350).toFloat(); val d = MapGeo.dots.getValue(city.key)
        val col = Th.ramp(Th.DUST, pm.toFloat()); val n = (12 + 50 * lv).toInt(); val dr = DROPS[ci]
        for (i in 0 until n) {
            val oy = dr[i * 5 + 1]; val sp = dr[i * 5 + 2]; val ph = dr[i * 5 + 3]; val ln = dr[i * 5 + 4]
            val f = (ph + st.t * 0.08f * sp) % 1f
            val x = d.x - 110 + f * 220; val y = d.y + oy * 80 + sin(st.t * sp + ph * 6.28f) * 6
            val a = (190 * sin(f * PI.toFloat()) * (1 - abs(oy) * 0.5f)).toInt()
            drawCircle(x, y, 1.4f + ln * 0.08f, P.fill(withA(col, max(0, a))))
        }
    }
}

private fun Canvas.drawCity(st: AppState, h: Hits, city: City) {
    val w = st.w(city.key); val dot = MapGeo.dots.getValue(city.key); val sel = city.key == st.sel
    val big = if (sel) 1.18f else 1f
    val (val_, unit) = when (st.layer) {
        "temp" -> st.temp(w.temp) to ""
        "wind" -> fmtWind(w.wind, st.windUnit).let { it.first to " " + it.second }
        "humidity" -> "${Math.round(w.hum)}%" to ""
        "dust" -> (w.pm10?.let { Math.round(it).toString() } ?: "—") to " µg"
        else -> "${Math.round(w.rain)}%" to ""
    }
    val npx = 21 * big; val vpx = 30 * big; val ipx = 46 * big
    val vw = textWidth(val_, vpx, true) + if (unit.isNotEmpty()) textWidth(unit, 15f) else 0f
    val nw = textWidth(city.name, npx, true)
    val bx = dot.x + city.dx; val by = dot.y + city.dy
    val right = city.side == 'R'
    val bwid = max(nw, vw + ipx + 8)
    val icx = if (right) bx + vw + 8 + ipx * 0.5f else bx - vw - 8 - ipx * 0.5f
    val rect = if (right) RectF(bx, by - 30 * big, bx + bwid, by + 32 * big) else RectF(bx - bwid, by - 30 * big, bx, by + 32 * big)
    rect.union(dot.x - 18, dot.y - 18); rect.union(dot.x + 18, dot.y + 18)
    h.add(RectF(rect.left, rect.top - 190, rect.right, rect.bottom - 190)) { st.sel = city.key }   // نحوّل لمحور القسم
    if (sel) {
        val pulse = (st.t * 0.9f) % 1f
        drawCircle(dot.x, dot.y, 14 + pulse * 22, P.stroke(c(76, 201, 240, (200 * (1 - pulse)).toInt()), 2f))
        drawCircle(dot.x, dot.y, 26f, P.shade(rad(dot.x, dot.y, 26f, c(76, 201, 240, 150), c(76, 201, 240, 0))))
        drawCircle(dot.x, dot.y, 11f, P.fill(c(6, 22, 44))); drawCircle(dot.x, dot.y, 11f, P.stroke(Th.ACCENT, 3.2f))
        drawCircle(dot.x, dot.y, 4.6f, P.fill(c(255, 255, 255)))
    } else {
        drawCircle(dot.x, dot.y, 3.6f, P.fill(c(235, 247, 255, 230)))
    }
    val al = if (right) 'l' else 'r'
    txt(city.name, bx, by - 15 * big, npx, Th.TEXT, true, al, true)
    val vr = txt(val_, bx, by + 14 * big, vpx, Th.TEXT, true, al, true)
    if (unit.isNotEmpty()) txt(unit, if (al == 'l') vr.right + 2 else vr.left - 2, by + 20 * big, 15f, Th.TEXT_DIM, false, al, true)
    when (st.layer) {
        "temp", "rain" -> weather(if (st.layer == "temp") w.kind else if (w.rain >= 40) "rain" else w.kind, icx, by + 6 * big, ipx, st.t, !w.isDay)
        "wind" -> { save(); translate(icx, by + 8 * big); rotate((w.wdir + 180 - 270).toFloat()); icon("arrow_left", 0f, 0f, ipx * 0.7f, Th.ramp(Th.WIND, (w.wind + 10).toFloat()), 3.4f); restore() }
        "dust" -> icon("dust", icx, by + 8 * big, ipx * 0.7f, Th.ramp(Th.DUST, ((w.pm10 ?: 0.0) + 20).toFloat()), 3.4f)
        else -> icon("drop", icx, by + 6 * big, ipx * 0.62f, c(120, 200, 255), 3.2f)
    }
}

private fun Canvas.drawLegendCompass(st: AppState) {
    val (ramp, lo, hi, u) = when (st.layer) {
        "temp" -> listOf<Any>(Th.TEMP, 0f, 42f, "°"); "wind" -> listOf<Any>(Th.WIND, 0f, 50f, " " + windUnitLabel(st.windUnit))
        "humidity" -> listOf<Any>(Th.HUM, 0f, 100f, "%"); "dust" -> listOf<Any>(Th.DUST, 0f, 400f, " µg")
        else -> listOf<Any>(Th.RAINR, 0f, 100f, "%")
    }
    @Suppress("UNCHECKED_CAST") val rp = ramp as List<Pair<Float, Int>>
    val l = lo as Float; val hh = hi as Float
    val x0 = 44f; val y0 = 724f; val w = 210f
    val cols = IntArray(9) { Th.ramp(rp, l + (hh - l) * it / 8) }
    drawRoundRect(RectF(x0, y0, x0 + w, y0 + 9), 4.5f, 4.5f, P.shade(lin(x0, 0f, x0 + w, 0f, *cols)))
    txt(if (st.layer == "temp") st.temp(l.toDouble()) else "${l.toInt()}$u", x0, y0 + 24, 16f, Th.TEXT_DIM, false, 'l')
    txt(if (st.layer == "temp") st.temp(hh.toDouble()) else "${hh.toInt()}$u", x0 + w, y0 + 24, 16f, Th.TEXT_DIM, false, 'r')
    val cx = 700f; val cy = 72f
    drawCircle(cx, cy, 24f, P.fill(c(6, 20, 40, 150))); drawCircle(cx, cy, 24f, P.stroke(c(160, 215, 255, 120), 1.2f))
    drawPath(Path().apply { moveTo(cx, cy - 19); lineTo(cx + 6, cy + 4); lineTo(cx, cy); lineTo(cx - 6, cy + 4); close() }, P.fill(Th.ACCENT))
    txt("N", cx, cy - 36, 15f, Th.TEXT_DIM, true, 'c')
}
