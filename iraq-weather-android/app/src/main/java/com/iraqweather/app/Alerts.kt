package com.iraqweather.app

data class Alert(val kind: String, val title: String, val window: String, val sev: Int,
                 val cities: List<Pair<String, String>>) {
    val sevAr: String get() = when (sev) { 3 -> "خطر"; 2 -> "تحذير"; else -> "تنبيه" }
}

private val ALERT_KINDS = mapOf(
    "storm" to ("عواصف رعدية" to "خلال 48 ساعة"), "flood" to ("أمطار غزيرة واحتمال سيول" to "خلال 3 أيام"),
    "heat" to ("موجة حر" to "خلال 3 أيام"), "cold" to ("برد وصقيع" to "خلال 3 أيام"),
    "wind" to ("رياح قوية" to "الآن"), "dust" to ("غبار وعواصف ترابية" to "الآن"),
    "air" to ("جودة هواء سيئة" to "الآن"), "uv" to ("أشعة فوق بنفسجية شديدة" to "اليوم"),
    "fog" to ("ضباب" to "الآن"))

/** نفس قواعد نسخة بايثون تماماً (عتبات ثابتة) — الأخطر أولاً. */
fun computeAlerts(weather: Map<String, Weather>, windUnit: String = "kmh"): List<Alert> {
    class G(var sev: Int, val cities: MutableList<Triple<String, String, Int>> = mutableListOf())
    val groups = LinkedHashMap<String, G>()
    fun add(kind: String, sev: Int, city: City, note: String) {
        val g = groups.getOrPut(kind) { G(sev) }
        g.sev = maxOf(g.sev, sev); g.cities.add(Triple(city.name, note, sev))
    }
    for (city in CITIES) {
        val w = weather[city.key] ?: continue
        val days = w.daily.take(3)
        if (w.h48.any { it.code >= 95 } || w.kind == "storm") add("storm", 3, city, "")
        else if (w.daily.take(2).any { it.code >= 95 }) add("storm", 2, city, "")
        val mm = w.mm7.take(3).maxOrNull() ?: 0.0
        if (mm >= 30) add("flood", 3, city, "${Math.round(mm)} مم") else if (mm >= 15) add("flood", 2, city, "${Math.round(mm)} مم")
        if (days.isNotEmpty()) {
            val mx = days.maxOf { it.max }; val mn = days.minOf { it.min }
            if (mx >= 46) add("heat", 3, city, "${Math.round(mx)}°") else if (mx >= 43) add("heat", 2, city, "${Math.round(mx)}°")
            if (mn <= 0) add("cold", 3, city, "${Math.round(mn)}°") else if (mn <= 3) add("cold", 2, city, "${Math.round(mn)}°")
        }
        val (wv, wu) = fmtWind(w.wind, windUnit)
        if (w.wind >= 60) add("wind", 3, city, "$wv $wu") else if (w.wind >= 40) add("wind", 2, city, "$wv $wu")
        val pm = w.pm10 ?: 0.0
        if (pm >= 500) add("dust", 3, city, "PM10 ${Math.round(pm)}")
        else if (pm >= 300) add("dust", 2, city, "PM10 ${Math.round(pm)}")
        else if (pm >= 150) add("dust", 1, city, "PM10 ${Math.round(pm)}")
        val aqi = w.aqi ?: 0.0
        if (aqi >= 200) add("air", 3, city, "AQI ${Math.round(aqi)}") else if (aqi >= 150) add("air", 2, city, "AQI ${Math.round(aqi)}")
        if (w.uv >= 11) add("uv", 2, city, "UV ${Math.round(w.uv)}") else if (w.uv >= 8) add("uv", 1, city, "UV ${Math.round(w.uv)}")
        if (w.code == 45 || w.code == 48) add("fog", 1, city, "")
    }
    return groups.map { (k, g) ->
        val (title, window) = ALERT_KINDS.getValue(k)
        Alert(k, title, window, g.sev, g.cities.sortedByDescending { it.third }.map { it.first to it.second })
    }.sortedWith(compareBy({ -it.sev }, { -it.cities.size }))
}

private val WIND_UNITS = mapOf("kmh" to (1.0 to "كم/س"), "ms" to (1 / 3.6 to "م/ث"), "mph" to (0.621371 to "ميل/س"))

fun windUnitLabel(unit: String) = WIND_UNITS.getValue(unit).second

fun fmtWind(kmh: Double, unit: String = "kmh"): Pair<String, String> {
    val (f, label) = WIND_UNITS.getValue(unit)
    val v = kmh * f
    return (if (unit == "ms") "%.1f".format(java.util.Locale.US, v) else Math.round(v).toString()) to label
}
