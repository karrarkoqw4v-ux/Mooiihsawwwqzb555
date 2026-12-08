package com.iraqweather.app

import android.graphics.*
import java.util.Calendar

val LAYERS = listOf(Triple("temp", "الحرارة", "thermo"), Triple("wind", "الرياح", "wind"), Triple("humidity", "الرطوبة", "drop"),
    Triple("dust", "الغبار", "dust"), Triple("rain", "الأمطار", "rain"))

fun Canvas.drawLayerBar(st: AppState, h: Hits) {
    val bw = 140f; val gap = 12f
    LAYERS.forEachIndexed { i, (key, name, ic) ->
        val r = R(760f - 20f - bw * (i + 1) - gap * i, 6f, bw, 96f)
        val on = st.layer == key
        h.add(r) { st.layer = key }
        if (on) {
            rrect(r, 24f, P.shade(lin(r.left, r.top, r.left, r.bottom, c(60, 150, 220, 210), c(20, 70, 130, 230))))
            rrect(r, 24f, P.stroke(Th.ACCENT, 2.4f))
        } else glass(r, 24f)
        icon(ic, r.centerX(), r.top + 38, 44f, if (on) Th.TEXT else Th.TEXT_DIM)
        txt(name, r.centerX(), r.bottom - 22, 22f, if (on) Th.TEXT else Th.TEXT_DIM, on, 'c')
    }
}

private fun lrm(s: String) = "‭$s‬"

fun Canvas.drawCurrent(st: AppState, h: Hits) {
    val w = st.w(); val city = CITIES.first { it.key == st.sel }
    val r = R(20f, 0f, 720f, 330f)
    glass(r)
    save(); clipRect(r); weather(w.kind, 150f, 150f, 190f, st.t, !w.isDay); restore()
    txt(city.name, 720f, 48f, 40f, Th.TEXT, true)
    txt(KIND_AR[w.kind] ?: "", 720f, 94f, 26f, Th.TEXT_DIM)
    txt(lrm(st.temp(w.temp)), 560f, 190f, 110f, Th.TEXT, true, 'r')
    val hi = w.daily.firstOrNull()
    if (hi != null) txt(lrm("${st.temp(hi.max)} / ${st.temp(hi.min)}"), 720f, 262f, 28f, Th.TEXT_DIM)
    val items = mutableListOf(
        Triple("drop", "الرطوبة", "${Math.round(w.hum)}%"),
        Triple("wind", "الرياح", fmtWind(w.wind, st.windUnit).let { it.first + " " + it.second }),
        Triple("gauge", "الضغط", "${Math.round(w.pres)} hPa"),
        Triple("sun", "UV", "${Math.round(w.uv)} ${uvLevel(w.uv)}"))
    val cw = 170f
    items.forEachIndexed { i, (ic, lb, v) ->
        val cx = 720f - cw * i - cw / 2 - 5
        icon(ic, cx, 292f, 30f, Th.ACCENT)
        txt(lrm(v), cx - 20, 280f, 21f, Th.TEXT, true, 'c'); txt(lb, cx - 20, 308f, 17f, Th.TEXT_DIM, false, 'c')
    }
    if (w.feels != null) txt("تبدو كـ " + lrm(st.temp(w.feels)), 300f, 160f, 22f, Th.TEXT_DIM, false, 'l')
    txt("☀ " + w.sunrise + "   ☾ " + w.sunset, 300f, 118f, 21f, Th.GOLD, false, 'l')
}

fun Canvas.drawHourly(st: AppState) {
    val w = st.w(); val r = R(20f, 0f, 720f, 190f); glass(r)
    txt("ساعة بساعة", 724f, 30f, 22f, Th.TEXT_DIM, true)
    val hs = w.hourly.take(6); val cw = 700f / 6
    hs.forEachIndexed { i, hr ->
        val cx = 730f - cw * i - cw / 2
        txt(hr.label, cx, 72f, 20f, Th.TEXT_DIM, false, 'c')
        weather(codeToKind(hr.code), cx, 118f, 54f, st.t, !hr.day)
        txt(lrm(st.temp(hr.temp)), cx, 166f, 24f, Th.TEXT, true, 'c')
    }
}

fun Canvas.drawDaily(st: AppState) {
    val w = st.w(); val r = R(20f, 0f, 720f, 190f); glass(r)
    txt("الأيام القادمة", 724f, 30f, 22f, Th.TEXT_DIM, true)
    val ds = w.daily.take(5); val cw = 700f / 5
    ds.forEachIndexed { i, d ->
        val cx = 730f - cw * i - cw / 2
        txt(d.label, cx, 72f, 20f, Th.TEXT_DIM, false, 'c')
        weather(codeToKind(d.code), cx, 116f, 54f, st.t)
        txt(lrm("${st.temp(d.max)} / ${st.temp(d.min)}"), cx, 166f, 20f, Th.TEXT, true, 'c')
    }
}

val TABS = listOf(Triple("map", "الخريطة", "house"), Triple("forecast", "التنبؤ", "calendar"), Triple("stats", "إحصائيات", "bars"),
    Triple("alerts", "تنبيهات", "bell"), Triple("radar", "رادار", "radar"))

fun Canvas.drawNav(st: AppState, h: Hits) {
    val r = R(14f, 8f, 732f, 100f); glass(r, 30f)
    val cw = 732f / 5
    TABS.forEachIndexed { i, (key, name, ic) ->
        val cx = 14f + 732f - cw * i - cw / 2; val on = st.tab == key
        val cell = R(cx - cw / 2, 8f, cw, 100f); h.add(cell) { st.tab = key }
        if (on) rrect(R(cx - cw / 2 + 6, 14f, cw - 12, 88f), 24f, P.fill(c(76, 201, 240, 60)))
        icon(ic, cx, 46f, 40f, if (on) Th.ACCENT else Th.TEXT_DIM)
        txt(name, cx, 88f, 20f, if (on) Th.TEXT else Th.TEXT_DIM, on, 'c')
    }
}

fun Canvas.drawStatus(st: AppState) {
    val (txtS, col) = when (st.source) {
        "live" -> "بيانات حقيقية · " + st.ageAr() to Th.OK
        "cache" -> "آخر بيانات حقيقية · " + st.ageAr() to Th.GOLD
        else -> "بيانات تجريبية (لا يوجد اتصال)" to Th.WARN
    }
    drawCircle(730f, 20f, 7f, P.fill(col))
    txt(txtS, 716f, 20f, 19f, col, false, 'r')
}

fun Canvas.drawToast(st: AppState) {
    if (st.toast.isEmpty() || st.t > st.toastUntil) return
    val wd = textWidth(st.toast, 24f, true) + 60
    val r = R(380f - wd / 2, 6f, wd, 56f)
    rrect(r, 28f, P.fill(c(6, 20, 40, 235))); rrect(r, 28f, P.stroke(Th.ACCENT, 1.6f))
    txt(st.toast, 380f, 34f, 24f, Th.TEXT, true, 'c')
}

fun Canvas.drawSettings(st: AppState, h: Hits) {
    h.add(R(0f, 0f, 760f, 2000f)) { st.showSettings = false }
    drawRect(R(0f, 0f, 760f, 2000f), P.fill(c(0, 6, 16, 190)))
    val r = R(40f, 40f, 680f, 740f); h.add(r) { }
    rrect(r, 30f, P.fill(c(10, 28, 52))); rrect(r, 30f, P.stroke(c(140, 205, 255, 110), 2f))
    txt("الإعدادات", 700f, 110f, 36f, Th.TEXT, true)
    fun row(y: Float, title: String, opts: List<Pair<String, String>>, cur: String, set: (String) -> Unit) {
        txt(title, 700f, y, 24f, Th.TEXT_DIM, true)
        val bw = 190f
        opts.forEachIndexed { i, (v, lb) ->
            val b = R(700f - bw * (i + 1) - 10f * i, y + 24, bw, 64f); val on = v == cur
            h.add(b) { set(v) }
            rrect(b, 18f, P.fill(if (on) c(40, 130, 200) else c(255, 255, 255, 18)))
            if (on) rrect(b, 18f, P.stroke(Th.ACCENT, 2f))
            txt(lb, b.centerX(), b.centerY(), 24f, Th.TEXT, on, 'c')
        }
    }
    row(170f, "وحدة الحرارة", listOf("C" to "مئوية °C", "F" to "فهرنهايت °F"), st.unit) { st.chooseUnit(it) }
    row(310f, "وحدة الرياح", listOf("kmh" to "كم/س", "ms" to "م/ث", "mph" to "ميل/س"), st.windUnit) { st.setWind(it) }
    row(450f, "التحديث التلقائي", listOf("0" to "يدوي", "15" to "15 د", "30" to "30 د", "60" to "ساعة"), st.refreshMin.toString()) { st.setRefresh(it.toInt()) }
    row(590f, "اللغة", listOf("ar" to "العربية", "en" to "English"), st.lang) { st.chooseLang(it) }
    val cl = R(250f, 700f, 260f, 70f); h.add(cl) { st.showSettings = false }
    rrect(cl, 22f, P.fill(Th.ACCENT)); txt("تم", cl.centerX(), cl.centerY(), 28f, c(4, 20, 40), true, 'c')
}
