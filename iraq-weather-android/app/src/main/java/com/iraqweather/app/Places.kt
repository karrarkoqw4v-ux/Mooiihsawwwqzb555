package com.iraqweather.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

const val MAX_PLACES = 8

/** مكان محفوظ يضيفه المستخدم بالبحث (مدينة/قضاء غير المحافظات الـ19). */
data class Place(val key: String, val name: String, val admin: String, val lat: Double, val lon: Double) {
    fun toCity() = City(key, name, lat, lon, 14f, -10f, 'R')
}

fun placeKey(lat: Double, lon: Double) = "x_${Math.round(lat * 100)}_${Math.round(lon * 100)}"

fun geocodeUrl(q: String) = "https://geocoding-api.open-meteo.com/v1/search?name=" +
    URLEncoder.encode(q.trim(), "UTF-8") + "&count=10&language=ar&format=json&countryCode=IQ"

fun parseGeocode(raw: String): List<Place> {
    val arr = JSONObject(raw).optJSONArray("results") ?: return emptyList()
    val seen = HashSet<String>(); val out = ArrayList<Place>()
    for (i in 0 until arr.length()) {
        val x = arr.getJSONObject(i)
        if (x.optString("country_code", "IQ") != "IQ") continue
        val lat = x.getDouble("latitude"); val lon = x.getDouble("longitude")
        val k = placeKey(lat, lon); if (!seen.add(k)) continue
        out.add(Place(k, x.optString("name"), x.optString("admin1", ""), lat, lon))
    }
    return out
}

fun placesToJson(ps: List<Place>): String = JSONArray().also { a ->
    ps.forEach { a.put(JSONObject().put("key", it.key).put("name", it.name).put("admin", it.admin).put("lat", it.lat).put("lon", it.lon)) }
}.toString()

fun placesFromJson(s: String): List<Place> = try {
    val a = JSONArray(s)
    (0 until a.length()).map { a.getJSONObject(it) }.map { Place(it.getString("key"), it.getString("name"), it.optString("admin"), it.getDouble("lat"), it.getDouble("lon")) }.take(MAX_PLACES)
} catch (_: Exception) { emptyList() }
