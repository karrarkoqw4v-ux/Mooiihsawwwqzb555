package com.iraqweather.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** جلب وتحليل بيانات Open-Meteo. التحليل منفصل عن الشبكة ليسهل اختباره. */
object Api {
    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 12000
        c.readTimeout = 25000
        c.setRequestProperty("User-Agent", "iraq-weather-app")
        try {
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun lats(cs: List<City>) = cs.joinToString(",") { it.lat.toString() }
    private fun lons(cs: List<City>) = cs.joinToString(",") { it.lon.toString() }

    fun weatherUrl(cs: List<City> = CITIES) = "https://api.open-meteo.com/v1/forecast?latitude=${lats(cs)}&longitude=${lons(cs)}" +
        "&current=temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m,weather_code,is_day,apparent_temperature" +
        "&hourly=temperature_2m,weather_code,is_day,precipitation_probability" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max,precipitation_sum" +
        "&forecast_days=7&timezone=Asia%2FBaghdad"

    fun airUrl() = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${lats(CITIES)}&longitude=${lons(CITIES)}" +
        "&current=pm10,pm2_5,us_aqi&timezone=Asia%2FBaghdad"

    private fun items(raw: String): List<JSONObject> {
        val t = raw.trim()
        return if (t.startsWith("[")) JSONArray(t).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        else listOf(JSONObject(t))
    }

    private fun dbl(a: JSONArray, i: Int): Double? = if (i < a.length() && !a.isNull(i)) a.getDouble(i) else null

    /** يحلل رد الطقس. يرمي استثناء إذا عدد العناصر لا يطابق المحافظات. */
    fun parseWeather(raw: String, cs: List<City> = CITIES): Map<String, Weather> {
        val its = items(raw)
        require(its.size == cs.size) { "unexpected response size" }
        val out = HashMap<String, Weather>()
        cs.zip(its).forEach { (city, d) ->
            val cur = d.getJSONObject("current"); val hr = d.getJSONObject("hourly"); val dy = d.getJSONObject("daily")
            val times = hr.getJSONArray("time"); val nT = times.length()
            val nowStr = cur.getString("time")
            var i0 = 0
            for (i in 0 until nT) if (times.getString(i) <= nowStr) i0 = i   // ISO تُقارن نصياً
            val temps = hr.getJSONArray("temperature_2m"); val codes = hr.getJSONArray("weather_code")
            val days = hr.getJSONArray("is_day"); val probs = hr.optJSONArray("precipitation_probability")
            val hourly = listOf(0, 3, 6, 9, 12).mapIndexed { n, step ->
                val i = minOf(i0 + step, nT - 1)
                Hr(if (n == 0) "الآن" else times.getString(i).substring(11, 13) + ":00",
                    dbl(temps, i) ?: 0.0, codes.optInt(i), days.optInt(i) == 1)
            }
            val h48 = (i0 until minOf(i0 + 48, nT)).map { i ->
                val hour = times.getString(i).substring(11, 13).toInt()
                H48(hour, dbl(temps, i) ?: 0.0, codes.optInt(i), days.optInt(i) == 1,
                    probs?.let { dbl(it, i) } ?: 0.0,
                    if (hour == 0) DAYS_AR[weekdayMon0(times.getString(i).substring(0, 10))] else "")
            }
            val dt = dy.getJSONArray("time"); val mx = dy.getJSONArray("temperature_2m_max")
            val mn = dy.getJSONArray("temperature_2m_min"); val dc = dy.getJSONArray("weather_code")
            val daily = (0 until minOf(7, dt.length())).map { i ->
                Day(dayLabel(i, weekdayMon0(dt.getString(i))), dbl(mx, i) ?: 0.0, dbl(mn, i) ?: 0.0, dc.optInt(i))
            }
            val pp = dy.getJSONArray("precipitation_probability_max"); val ps = dy.getJSONArray("precipitation_sum")
            val rain7 = (0 until minOf(7, pp.length())).map { dbl(pp, it) ?: 0.0 }
            val mm7 = (0 until minOf(7, ps.length())).map { dbl(ps, it) ?: 0.0 }
            out[city.key] = Weather(
                cur.getDouble("temperature_2m"), cur.getInt("weather_code"), cur.getInt("is_day") == 1,
                cur.getDouble("relative_humidity_2m"), cur.getDouble("wind_speed_10m"),
                cur.getDouble("wind_direction_10m"), cur.getDouble("surface_pressure"), rain7.firstOrNull() ?: 0.0,
                hourly, daily, if (cur.has("apparent_temperature") && !cur.isNull("apparent_temperature")) cur.getDouble("apparent_temperature") else null,
                dbl(dy.getJSONArray("uv_index_max"), 0) ?: 0.0, mm7.firstOrNull() ?: 0.0,
                dy.getJSONArray("sunrise").getString(0).substring(11, 16), dy.getJSONArray("sunset").getString(0).substring(11, 16),
                null, null, null, h48, rain7, mm7)
        }
        return out
    }

    /** يدمج جودة الهواء (PM10/PM2.5/AQI) داخل الطقس. */
    fun mergeAir(w: Map<String, Weather>, raw: String): Map<String, Weather> {
        val its = items(raw)
        if (its.size != CITIES.size) return w
        val out = HashMap(w)
        CITIES.zip(its).forEach { (c, d) ->
            val cur = d.optJSONObject("current") ?: return@forEach
            fun g(k: String) = if (cur.has(k) && !cur.isNull(k)) cur.getDouble(k) else null
            out[c.key]?.let { out[c.key] = it.copy(pm10 = g("pm10"), pm25 = g("pm2_5"), aqi = g("us_aqi")) }
        }
        return out
    }

    /** يوم الأسبوع (الاثنين=0) لتاريخ yyyy-MM-dd. */
    fun weekdayMon0(date: String): Int {
        val (y, m, d) = date.split("-").map { it.toInt() }
        val cal = java.util.Calendar.getInstance()
        cal.clear(); cal.set(y, m - 1, d)
        return (cal.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7   // SUNDAY=1 → 6
    }
}

/** آخر سنة يومياً من Open-Meteo Archive (متأخر ~5 أيام). يرجع JSON خام. */
fun historyUrl(city: City): String {
    val end = java.time.LocalDate.now().minusDays(6); val start = end.minusDays(365)
    return "https://archive-api.open-meteo.com/v1/archive?latitude=${city.lat}&longitude=${city.lon}&start_date=$start&end_date=$end" +
        "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum&timezone=Asia%2FBaghdad"
}

class History(val max: List<Double>, val min: List<Double>, val rain: List<Double>)

fun parseHistory(raw: String): History {
    val d = org.json.JSONObject(raw).getJSONObject("daily")
    fun arr(k: String) = d.getJSONArray(k).let { a -> List(a.length()) { if (a.isNull(it)) Double.NaN else a.getDouble(it) } }
    val mx = arr("temperature_2m_max"); val mn = arr("temperature_2m_min"); val pr = arr("precipitation_sum")
    val keep = mx.indices.filter { !mx[it].isNaN() && !mn[it].isNaN() }
    require(keep.size >= 30) { "history too short" }
    return History(keep.map { mx[it] }, keep.map { mn[it] }, keep.map { if (pr[it].isNaN()) 0.0 else pr[it] })
}
