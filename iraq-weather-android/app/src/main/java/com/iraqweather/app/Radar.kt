package com.iraqweather.app

import android.graphics.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

const val GRID_N = 13
val RADAR_LONS = List(GRID_N) { 38.8 + it * (48.6 - 38.8) / (GRID_N - 1) }
val RADAR_LATS = List(GRID_N) { 37.4 - it * (37.4 - 29.1) / (GRID_N - 1) }   // الصف 0 = الشمال

/** إطارات ساعية (12 ساعة ماضية + 12 قادمة) على شبكة 13×13. ناتج نموذج جوي وليس رادار فعلياً. */
class RadarData(val times: List<String>, val precip: List<FloatArray>, val cloud: List<FloatArray>, val now: Int) {
    fun stats(i: Int): Triple<Float, Float, Float> {
        val p = precip[i]; val c = cloud[i]
        return Triple(p.max(), 100f * p.count { it >= 0.1f } / p.size, c.average().toFloat())
    }
}

fun radarUrl(): String {
    val pts = RADAR_LATS.flatMap { la -> RADAR_LONS.map { lo -> la to lo } }
    return "https://api.open-meteo.com/v1/forecast?latitude=${pts.joinToString(",") { "%.3f".format(java.util.Locale.US, it.first) }}" +
        "&longitude=${pts.joinToString(",") { "%.3f".format(java.util.Locale.US, it.second) }}" +
        "&hourly=precipitation,cloud_cover&past_hours=12&forecast_hours=12&timezone=Asia%2FBaghdad"
}

/** nowIso = الساعة الحالية بتوقيت بغداد بصيغة yyyy-MM-dd'T'HH:mm (تُمرَّر لسهولة الاختبار). */
fun parseRadar(raw: String, nowIso: String): RadarData {
    val t = raw.trim()
    val items = if (t.startsWith("[")) JSONArray(t).let { a -> (0 until a.length()).map { a.getJSONObject(it) } } else listOf(JSONObject(t))
    require(items.size == GRID_N * GRID_N) { "unexpected grid size" }
    val tm = items[0].getJSONObject("hourly").getJSONArray("time")
    val nt = tm.length(); val times = List(nt) { tm.getString(it) }
    val precip = List(nt) { FloatArray(GRID_N * GRID_N) }; val cloud = List(nt) { FloatArray(GRID_N * GRID_N) }
    items.forEachIndexed { k, it ->
        val h = it.getJSONObject("hourly"); val pr = h.getJSONArray("precipitation"); val cl = h.getJSONArray("cloud_cover")
        for (i in 0 until nt) {
            precip[i][k] = if (pr.isNull(i)) 0f else pr.getDouble(i).toFloat()
            cloud[i][k] = if (cl.isNull(i)) 0f else cl.getDouble(i).toFloat()
        }
    }
    val now = times.indices.lastOrNull { times[it] <= nowIso } ?: 0
    return RadarData(times, precip, cloud, now)
}

val RADAR_RAMP = listOf(0.1f to c(120, 200, 255), 1f to c(60, 140, 255), 3f to c(120, 90, 255), 8f to c(235, 90, 255))

private val radarBmpCache = HashMap<Pair<RadarData, Int>, Bitmap>()
fun radarBitmap(r: RadarData, i: Int): Bitmap = radarBmpCache.getOrPut(r to i) {
    val bmp = Bitmap.createBitmap(GRID_N, GRID_N, Bitmap.Config.ARGB_8888)
    for (y in 0 until GRID_N) for (x in 0 until GRID_N) {
        val pr = r.precip[i][y * GRID_N + x]; val cl = r.cloud[i][y * GRID_N + x]
        bmp.setPixel(x, y, if (pr >= 0.1f) withA(Th.ramp(RADAR_RAMP, pr), min(235f, 110 + pr * 28).toInt())
        else c(232, 240, 250, (max(0f, cl - 15) / 85 * 150).toInt()))
    }
    bmp
}

const val RADAR_MAP_H = 770f
const val RADAR_CARD_H = 560f

fun Canvas.drawRadarMap(st: AppState) {
    save(); translate(0f, -190f)
    val rect = MapGeo.RECT
    for ((w, a) in listOf(26f to 16, 14f to 30, 7f to 60)) drawPath(MapGeo.border, P.stroke(c(76, 201, 240, a), w))
    val tr = st.terrain
    if (tr != null) {
        val f = Paint(Paint.FILTER_BITMAP_FLAG)
        f.alpha = 128; drawBitmap(tr.outside, null, rect, f); f.alpha = 255; drawBitmap(tr.land, null, rect, f)
    }
    drawRect(rect, P.fill(c(2, 8, 24, 70)))
    val r = st.radar
    if (r == null) {
        txt(if (st.radarState == "fail") "تعذّر تحميل بيانات الرادار" else "جاري تحميل بيانات الرادار…", 380f, 560f, 28f, Th.TEXT_DIM, true, 'c')
    } else {
        val i = min(st.radarIdx, r.times.size - 1)
        val dlon = (RADAR_LONS.last() - RADAR_LONS.first()) / (GRID_N - 1); val dlat = (RADAR_LATS.first() - RADAR_LATS.last()) / (GRID_N - 1)
        val dst = RectF(MapGeo.x(RADAR_LONS.first() - dlon / 2), MapGeo.y(RADAR_LATS.first() + dlat / 2),
            MapGeo.x(RADAR_LONS.last() + dlon / 2), MapGeo.y(RADAR_LATS.last() - dlat / 2))
        save(); clipPath(MapGeo.border)
        drawBitmap(radarBitmap(r, i), null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        restore()
    }
    for (line in listOf(MapGeo.tigris, MapGeo.euphrates)) drawPath(line, P.stroke(c(120, 205, 255, 70), 1.4f))
    drawPath(MapGeo.border, P.stroke(c(160, 228, 255), 2.4f))
    for (city in CITIES) {
        val d = MapGeo.dots.getValue(city.key)
        drawCircle(d.x, d.y, 3.2f, P.fill(c(235, 247, 255, 230)))
        txt(city.name, d.x, d.y - 14, 16f, Th.TEXT, false, 'c', true)
    }
    restore()
}

fun Canvas.drawRadarCard(st: AppState, h: Hits) {
    val r = st.radar
    val card = R(20f, 0f, 720f, 330f); glass(card)
    txt("الرادار الجوي", 724f, 40f, 32f, Th.TEXT, true)
    val label = when (st.radarState) { "live" -> "مباشر"; "cache" -> "محفوظ"; else -> "" }
    val col = if (st.radarState == "live") Th.OK else Th.ACCENT
    if (label.isNotEmpty()) {
        val cw = textWidth(label, 17f, true) + 44
        rrect(R(44f, 24f, cw, 30f), 15f, P.fill(c(6, 20, 40, 170)))
        drawCircle(44f + cw - 16, 39f, 4.5f, P.fill(col)); txt(label, 44f + cw - 28, 39f, 17f, Th.TEXT, true)
    }
    if (r == null) { txt("المصدر: نموذج جوي من Open-Meteo", 724f, 100f, 18f, Th.TEXT_DIM); return }
    val i = min(st.radarIdx, r.times.size - 1)
    val delta = i - r.now
    txt(r.times[i].substring(11, 16), 724f, 120f, 70f, Th.TEXT, true)
    txt(if (delta == 0) "الآن" else if (delta > 0) "بعد $delta س" else "قبل ${-delta} س", 724f, 184f, 26f, if (delta == 0) Th.ACCENT else Th.TEXT_DIM, true)
    val (mx, wet, cl) = r.stats(i)
    listOf("أعلى هطول" to "%.1f مم/س".format(java.util.Locale.US, mx), "مساحة الأمطار" to "${Math.round(wet)}%", "معدل الغيوم" to "${Math.round(cl)}%")
        .forEachIndexed { k, (a, b) -> txt(a, 724f, 240f + k * 36, 21f, Th.TEXT_DIM); txt("‭$b‬", 44f, 240f + k * 36, 22f, Th.TEXT, true, 'l') }

    val c2 = R(20f, 350f, 720f, 200f); glass(c2)
    val pb = R(640f, 366f, 76f, 76f); h.add(pb) { st.radarPlaying = !st.radarPlaying }
    drawCircle(pb.centerX(), pb.centerY(), 38f, P.fill(c(30, 100, 170, 220))); drawCircle(pb.centerX(), pb.centerY(), 38f, P.stroke(c(120, 215, 255), 1.8f))
    if (st.radarPlaying) {
        drawRoundRect(R(pb.centerX() - 14, pb.centerY() - 16, 10f, 32f), 3f, 3f, P.fill(Th.TEXT)); drawRoundRect(R(pb.centerX() + 4, pb.centerY() - 16, 10f, 32f), 3f, 3f, P.fill(Th.TEXT))
    } else drawPath(Path().apply { moveTo(pb.centerX() - 10, pb.centerY() - 17); lineTo(pb.centerX() + 18, pb.centerY()); lineTo(pb.centerX() - 10, pb.centerY() + 17); close() }, P.fill(Th.TEXT))
    button(h, R(560f, 376f, 56f, 56f), "arrow_right") { st.radarPlaying = false; st.radarIdx = max(0, st.radarIdx - 1) }
    button(h, R(488f, 376f, 56f, 56f), "arrow_left") { st.radarPlaying = false; st.radarIdx = min(r.times.size - 1, st.radarIdx + 1) }
    txt("الأقدم يميناً — الأحدث يساراً", 724f, 470f, 17f, Th.TEXT_DIM)
    val bx1 = 716f; val bx0 = 44f; val by = 506f; val n = r.times.size
    drawRoundRect(R(bx0, by - 4, bx1 - bx0, 8f), 4f, 4f, P.fill(c(255, 255, 255, 30)))
    for (k in 0 until n) {
        val x = bx1 - (bx1 - bx0) * k / (n - 1)
        val mxk = r.precip[k].max()
        drawRoundRect(R(x - 5, by - 4 - min(26f, mxk * 6), 10f, 8 + min(26f, mxk * 6)), 3f, 3f, P.fill(if (k == i) Th.ACCENT else withA(Th.ramp(RADAR_RAMP, max(0.1f, mxk)), if (mxk >= 0.1f) 200 else 60)))
        h.add(R(x - 12, by - 40, 24f, 80f)) { st.radarPlaying = false; st.radarIdx = k }
    }
    drawCircle(bx1 - (bx1 - bx0) * i / (n - 1), by + 20, 6f, P.fill(Th.TEXT))
}
