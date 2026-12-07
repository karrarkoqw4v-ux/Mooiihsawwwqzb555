package com.iraqweather.app

import android.graphics.*
import kotlin.math.*

private fun lrm(s: String) = "‭$s‬"

/** ارتفاع تبويب التنبؤ (إحداثيات التصميم). */
const val FORECAST_H = 1180f

fun Canvas.drawForecast(st: AppState) {
    val w = st.w(); val city = CITIES.first { it.key == st.sel }
    txt("التنبؤ — " + city.name, 740f, 40f, 34f, Th.TEXT, true)
    // رسم 48 ساعة
    val box = R(20f, 80f, 720f, 330f); glass(box)
    txt("الحرارة خلال 48 ساعة", 724f, 112f, 22f, Th.TEXT_DIM, true)
    val hs = w.h48
    if (hs.size >= 2) {
        val lo = hs.minOf { it.temp } - 2; val hi = hs.maxOf { it.temp } + 2
        val gx0 = 60f; val gx1 = 710f; val gy0 = 150f; val gy1 = 340f
        fun px(i: Int) = gx0 + (gx1 - gx0) * i / (hs.size - 1)
        fun py(v: Double) = (gy1 - (v - lo) / (hi - lo) * (gy1 - gy0)).toFloat()
        for (k in 0..3) { val y = gy0 + (gy1 - gy0) * k / 3; drawLine(gx0, y, gx1, y, P.stroke(c(140, 205, 255, 35), 1f)) }
        val path = Path(); hs.forEachIndexed { i, p -> if (i == 0) path.moveTo(px(i), py(p.temp)) else path.lineTo(px(i), py(p.temp)) }
        val fillP = Path(path).apply { lineTo(gx1, gy1); lineTo(gx0, gy1); close() }
        drawPath(fillP, P.shade(lin(0f, gy0, 0f, gy1, c(76, 201, 240, 110), c(76, 201, 240, 0))))
        drawPath(path, P.stroke(Th.ACCENT, 3.4f))
        for (i in hs.indices step 6) {
            drawCircle(px(i), py(hs[i].temp), 5f, P.fill(Th.TEXT))
            txt(lrm(st.temp(hs[i].temp)), px(i), py(hs[i].temp) - 18, 19f, Th.TEXT, true, 'c')
            txt("${hs[i].hour}:00", px(i), gy1 + 28, 17f, Th.TEXT_DIM, false, 'c')
        }
    } else txt("لا توجد بيانات ساعية", 380f, 250f, 24f, Th.TEXT_DIM, false, 'c')
    // 7 أيام
    val dbox = R(20f, 430f, 720f, 80f + 7 * 84f); glass(dbox)
    txt("7 أيام", 724f, 462f, 22f, Th.TEXT_DIM, true)
    val ds = w.daily; val lo = (ds.minOfOrNull { it.min } ?: 0.0); val hi = (ds.maxOfOrNull { it.max } ?: 1.0)
    ds.take(7).forEachIndexed { i, d ->
        val y = 520f + i * 84f
        txt(d.label, 720f, y + 30, 25f, Th.TEXT, true)
        weather(codeToKind(d.code), 520f, y + 30, 54f, st.t)
        txt(lrm(st.temp(d.max)), 60f, y + 30, 25f, Th.TEXT, true, 'l')
        val bx0 = 140f; val bx1 = 400f
        val a = bx0 + (bx1 - bx0) * ((d.min - lo) / max(1.0, hi - lo)).toFloat()
        val b = bx0 + (bx1 - bx0) * ((d.max - lo) / max(1.0, hi - lo)).toFloat()
        drawRoundRect(R(bx0, y + 24, bx1 - bx0, 10f), 5f, 5f, P.fill(c(255, 255, 255, 25)))
        drawRoundRect(R(a, y + 24, max(10f, b - a), 10f), 5f, 5f, P.shade(lin(a, 0f, max(a + 10, b), 0f, Th.ramp(Th.TEMP, d.min.toFloat()), Th.ramp(Th.TEMP, d.max.toFloat()))))
        txt(lrm(st.temp(d.min)), 130f, y + 30, 22f, Th.TEXT_DIM, false, 'r')
    }
    // تفاصيل
    val ex = R(20f, 1030f - 0f, 720f, 130f); glass(ex)
    val air = w.pm10?.let { "PM10: ${Math.round(it)} µg/m³" } ?: "جودة الهواء: غير متوفرة"
    txt(air, 720f, 1066f, 24f, Th.TEXT, true)
    txt("مطر متوقع: " + lrm("${"%.1f".format(w.mm)} مم") + "   ·   احتمال: " + lrm("${Math.round(w.rain)}%"), 720f, 1110f, 22f, Th.TEXT_DIM)
}

private val SEV_COL = mapOf(3 to c(255, 92, 92), 2 to c(255, 160, 60), 1 to c(255, 205, 70))

fun alertsHeight(st: AppState): Float = 150f + max(1, computeAlerts(st.weather, st.windUnit).size) * 170f

fun Canvas.drawAlerts(st: AppState) {
    val list = computeAlerts(st.weather, st.windUnit)
    txt("التنبيهات", 740f, 40f, 34f, Th.TEXT, true)
    if (list.isEmpty()) {
        val r = R(20f, 90f, 720f, 150f); glass(r)
        icon("bell", 640f, 165f, 56f, Th.OK)
        txt("لا توجد تنبيهات حالياً", 580f, 165f, 28f, Th.TEXT, true)
        return
    }
    list.forEachIndexed { i, a ->
        val y = 90f + i * 170f; val r = R(20f, y, 720f, 150f); glass(r)
        val col = SEV_COL[a.sev] ?: Th.GOLD
        rrect(R(724f, y + 14, 8f, 122f), 4f, P.fill(col))
        txt(a.title, 700f, y + 36, 28f, Th.TEXT, true)
        txt(a.sevAr, 60f, y + 36, 22f, col, true, 'l')
        txt(a.window, 700f, y + 76, 21f, Th.TEXT_DIM)
        txt(a.cities.take(4).joinToString("، ") { it.first + " " + it.second }, 700f, y + 116, 21f, Th.TEXT)
    }
}

fun Canvas.drawSoon(title: String, note: String) {
    txt(title, 740f, 40f, 34f, Th.TEXT, true)
    val r = R(20f, 90f, 720f, 200f); glass(r)
    txt("قيد التطوير في نسخة الأندرويد", 380f, 160f, 28f, Th.TEXT, true, 'c')
    txt(note, 380f, 215f, 21f, Th.TEXT_DIM, false, 'c')
}

const val STATS_H = 930f

fun Canvas.drawStats(st: AppState) {
    val city = CITIES.first { it.key == st.sel }
    txt("الإحصائيات — " + city.name, 740f, 40f, 34f, Th.TEXT, true)
    val h = st.history
    if (h == null || st.historyKey != st.sel) {
        val r = R(20f, 90f, 720f, 160f); glass(r)
        txt(if (st.historyState == "fail") "تعذّر تحميل البيانات التاريخية" else "جاري تحميل البيانات التاريخية…", 380f, 170f, 26f, Th.TEXT_DIM, false, 'c')
        return
    }
    val cards = listOf(Triple("أعلى درجة خلال سنة", st.temp(h.max.max()), Th.ramp(Th.TEMP, h.max.max().toFloat())),
        Triple("أدنى درجة خلال سنة", st.temp(h.min.min()), Th.ramp(Th.TEMP, h.min.min().toFloat())),
        Triple("مجموع الأمطار (سنة)", "${Math.round(h.rain.sum())} مم", Th.RAIN))
    cards.forEachIndexed { i, (lb, v, col) ->
        val r = R(20f + (720f - 20f) / 3 * (2 - i) + (if (i == 1) 0f else if (i == 0) 10f else -10f) * 0f, 90f, 226f, 130f); glass(r)
        txt(lb, r.centerX(), 122f, 18f, Th.TEXT_DIM, false, 'c')
        txt("\u202d$v\u202c", r.centerX(), 175f, 42f, col, true, 'c')
    }
    val box = R(20f, 250f, 720f, 330f); glass(box)
    txt("العظمى والصغرى — آخر 30 يوماً", 724f, 282f, 22f, Th.TEXT_DIM, true)
    val mx = h.max.takeLast(30); val mn = h.min.takeLast(30)
    val lo = mn.min() - 2; val hi = mx.max() + 2
    val gx0 = 50f; val gx1 = 710f; val gy0 = 320f; val gy1 = 550f
    fun px(i: Int) = gx0 + (gx1 - gx0) * i / 29f
    fun py(v: Double) = (gy1 - (v - lo) / (hi - lo) * (gy1 - gy0)).toFloat()
    for (k in 0..3) { val y = gy0 + (gy1 - gy0) * k / 3; drawLine(gx0, y, gx1, y, P.stroke(c(140, 205, 255, 35), 1f)) }
    val pMax = Path(); val pMin = Path()
    mx.indices.forEach { i -> if (i == 0) { pMax.moveTo(px(i), py(mx[i])); pMin.moveTo(px(i), py(mn[i])) } else { pMax.lineTo(px(i), py(mx[i])); pMin.lineTo(px(i), py(mn[i])) } }
    drawPath(pMax, P.stroke(c(255, 140, 50), 3.2f)); drawPath(pMin, P.stroke(Th.ACCENT, 3.2f))
    txt("\u202d${st.temp(hi)}\u202c", 40f, gy0, 17f, Th.TEXT_DIM, false, 'r'); txt("\u202d${st.temp(lo)}\u202c", 40f, gy1, 17f, Th.TEXT_DIM, false, 'r')
    val box2 = R(20f, 600f, 720f, 310f); glass(box2)
    txt("الأمطار الشهرية (مم)", 724f, 632f, 22f, Th.TEXT_DIM, true)
    val months = h.rain.chunked(30).filter { it.size >= 25 }.takeLast(12).map { it.sum() }
    val peak = max(10.0, months.maxOrNull() ?: 10.0)
    val bw = 660f / max(1, months.size)
    months.forEachIndexed { i, v ->
        val bh = (v / peak * 190).toFloat(); val x = 50f + i * bw
        rrect(R(x + 4, 880f - bh, bw - 8, bh), 6f, P.fill(withA(Th.RAIN, 200)))
        if (v >= 1) txt(Math.round(v).toString(), x + bw / 2, 866f - bh, 16f, Th.TEXT, false, 'c')
    }
}
