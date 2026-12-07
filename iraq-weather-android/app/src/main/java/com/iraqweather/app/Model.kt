package com.iraqweather.app

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** محافظة + موضع كتلة الاسم/الدرجة بالنسبة للنقطة (dx, dy) والجهة L/R. */
data class City(val key: String, val name: String, val lat: Double, val lon: Double,
                val dx: Float = 14f, val dy: Float = -10f, val side: Char = 'R')

val CITIES = listOf(
    City("duhok", "دهوك", 36.87, 42.99, -14f, -14f, 'L'),
    City("erbil", "أربيل", 36.19, 44.01, 14f, -22f, 'R'),
    City("mosul", "الموصل", 36.34, 43.13, -14f, 24f, 'L'),
    City("kirkuk", "كركوك", 35.47, 44.39, -14f, 20f, 'L'),
    City("sulaymaniyah", "السليمانية", 35.56, 45.43, 14f, -14f, 'R'),
    City("halabja", "حلبجة", 35.18, 45.99, 14f, 20f, 'R'),
    City("diyala", "ديالى", 33.9, 45.1, 14f, -30f, 'R'),
    City("salahuddin", "صلاح الدين", 34.6, 43.68, -14f, 10f, 'L'),
    City("baghdad", "بغداد", 33.31, 44.37, 16f, -10f, 'R'),
    City("anbar", "الأنبار", 33.43, 40.7, 14f, 0f, 'R'),
    City("karbala", "كربلاء", 32.62, 43.8, -14f, -12f, 'L'),
    City("babil", "بابل", 32.48, 44.55, 14f, -10f, 'R'),
    City("najaf", "النجف", 31.95, 44.05, -14f, 14f, 'L'),
    City("diwaniyah", "الديوانية", 31.99, 44.93, 14f, 20f, 'R'),
    City("kut", "الكوت", 32.51, 45.82, 30f, -6f, 'R'),
    City("maysan", "ميسان", 31.84, 47.14, 14f, -4f, 'R'),
    City("dhiqar", "الناصرية", 31.05, 46.26, 14f, -8f, 'R'),
    City("muthanna", "المثنى", 30.6, 44.6, 14f, 0f, 'R'),
    City("basra", "البصرة", 30.51, 47.78, -14f, 8f, 'L'),
)

val DAYS_AR = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")  // Mon..Sun
val KIND_AR = mapOf("clear" to "صافٍ", "partly" to "غائم جزئياً", "cloud" to "غائم", "rain" to "أمطار",
    "storm" to "عواصف رعدية", "fog" to "ضباب", "snow" to "ثلوج")
val KIND_CODE = mapOf("clear" to 0, "partly" to 2, "cloud" to 3, "rain" to 61, "storm" to 95, "fog" to 45, "snow" to 71)

fun codeToKind(code: Int): String = when {
    code == 0 || code == 1 -> "clear"
    code == 2 -> "partly"
    code == 3 -> "cloud"
    code == 45 || code == 48 -> "fog"
    code in setOf(71, 73, 75, 77, 85, 86) -> "snow"
    code >= 95 -> "storm"
    code >= 51 -> "rain"
    else -> "cloud"
}

fun uvLevel(v: Double): String = when {
    v < 3 -> "منخفض"; v < 6 -> "متوسط"; v < 8 -> "عالٍ"; v < 11 -> "عالٍ جداً"; else -> "شديد"
}

data class Hr(val label: String, val temp: Double, val code: Int, val day: Boolean)
data class Day(val label: String, val max: Double, val min: Double, val code: Int)
data class H48(val hour: Int, val temp: Double, val code: Int, val day: Boolean, val prob: Double, val dayName: String)

data class Weather(
    val temp: Double, val code: Int, val isDay: Boolean, val hum: Double, val wind: Double, val wdir: Double,
    val pres: Double, val rain: Double, val hourly: List<Hr>, val daily: List<Day>, val feels: Double?,
    val uv: Double, val mm: Double, val sunrise: String, val sunset: String,
    val pm10: Double? = null, val pm25: Double? = null, val aqi: Double? = null,
    val h48: List<H48> = emptyList(), val rain7: List<Double> = emptyList(), val mm7: List<Double> = emptyList(),
) {
    val kind: String get() = codeToKind(code)
}

// ---------- بيانات تجريبية (بديل صريح عند انقطاع الشبكة) ----------
private val DEMO_NOW = mapOf(
    "duhok" to (13 to "cloud"), "erbil" to (14 to "partly"), "mosul" to (15 to "cloud"),
    "kirkuk" to (16 to "partly"), "sulaymaniyah" to (12 to "cloud"), "baghdad" to (18 to "partly"),
    "anbar" to (17 to "clear"), "karbala" to (18 to "partly"), "babil" to (18 to "partly"),
    "najaf" to (19 to "partly"), "diwaniyah" to (19 to "cloud"), "kut" to (20 to "clear"),
    "maysan" to (22 to "partly"), "dhiqar" to (21 to "clear"), "muthanna" to (20 to "rain"),
    "basra" to (23 to "clear"), "halabja" to (12 to "cloud"), "diyala" to (18 to "partly"),
    "salahuddin" to (16 to "partly"))
private val DEMO_RAIN = mapOf("muthanna" to 85.0, "dhiqar" to 55.0, "najaf" to 45.0, "basra" to 38.0,
    "maysan" to 30.0, "diwaniyah" to 28.0, "duhok" to 35.0, "mosul" to 26.0)
private val DEMO_DUST = mapOf("anbar" to 210.0, "najaf" to 150.0, "karbala" to 130.0, "muthanna" to 170.0, "dhiqar" to 120.0)
private val DEMO_DAILY = listOf(Triple(20, 13, "partly"), Triple(21, 12, "clear"), Triple(19, 11, "cloud"),
    Triple(18, 10, "rain"), Triple(17, 9, "storm"), Triple(18, 10, "rain"), Triple(21, 12, "clear"))

fun dayLabel(i: Int, weekdayMon0: Int) = when (i) { 0 -> "اليوم"; 1 -> "غداً"; else -> DAYS_AR[weekdayMon0] }

fun demoData(nowHour: Int, todayWeekdayMon0: Int): Map<String, Weather> {
    val out = HashMap<String, Weather>()
    CITIES.forEachIndexed { n, c ->
        val (t0, kind) = DEMO_NOW.getValue(c.key)
        val t = t0.toDouble()
        val isDay = nowHour in 6..17
        val offs = listOf(0, 1, 2, 1, -2)
        val hourly = listOf(0, 3, 6, 9, 12).mapIndexed { k, step ->
            val h = (nowHour + step) % 24
            val day = h in 6..17
            val kk = if (k == 0) kind else if (k == 1 || k == 3) "partly" else if (day) "clear" else "partly"
            Hr(if (k == 0) "الآن" else "%02d:00".format(h), t + offs[k], KIND_CODE.getValue(kk), day)
        }
        val daily = DEMO_DAILY.mapIndexed { i, (mx, mn, kk) ->
            val k2 = if (i == 0) kind else kk
            Day(dayLabel(i, (todayWeekdayMon0 + i) % 7), (mx + (t0 - 18)).toDouble(), (mn + (t0 - 18)).toDouble(), KIND_CODE.getValue(k2))
        }
        val baseRain = DEMO_RAIN[c.key] ?: 8.0
        val h48 = (0 until 48).map { k ->
            val hh = (nowHour + k) % 24
            H48(hh, t + 4 * sin((hh - 9) / 24.0 * 2 * PI) - 1.5, KIND_CODE.getValue(if (k < 6) kind else "partly"),
                hh in 6..17, max(0.0, min(100.0, baseRain + 12 * sin(k / 5.0 + n))),
                if (hh == 0) DAYS_AR[(todayWeekdayMon0 + (nowHour + k) / 24) % 7] else "")
        }
        val rain7 = listOf(baseRain, 10.0, 5.0, 60.0, 80.0, 20.0, 5.0)
        out[c.key] = Weather(t, KIND_CODE.getValue(kind), isDay, (62 - n % 5 * 4).toDouble(), (16 + n % 4 * 3).toDouble(),
            (300 + n * 7).toDouble(), 1016.0, baseRain, hourly, daily, t - 1, if (isDay) 3.0 else 0.0,
            Math.round(baseRain * 0.05 * 10) / 10.0, "06:48", "17:03", DEMO_DUST[c.key] ?: (40.0 + n * 6),
            15.0 + n * 2, 60.0 + n * 4, h48, rain7, rain7.map { Math.round(it * 0.06 * 10) / 10.0 })
    }
    return out
}
