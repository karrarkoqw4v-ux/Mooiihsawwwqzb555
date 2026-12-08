package com.iraqweather.app

import android.content.Context
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

/** حالة التطبيق: التبويب، الطبقة، المحافظة، الطقس ومصدره (live/cache/demo)، الإعدادات. */
class AppState(private val ctx: Context) {
    var tab by mutableStateOf("map")
    var layer by mutableStateOf("temp")
    var sel by mutableStateOf("baghdad")
    var weather by mutableStateOf<Map<String, Weather>>(emptyMap())
    var source by mutableStateOf("demo")          // live | cache | demo
    var updatedMs by mutableLongStateOf(0L)
    var toast by mutableStateOf("")
    var toastUntil by mutableFloatStateOf(0f)
    var t by mutableFloatStateOf(0f)
    var terrain by mutableStateOf<TerrainMaps?>(null)
    var showSettings by mutableStateOf(false)
    var history by mutableStateOf<History?>(null)
    var showSearch by mutableStateOf(false)
    var places by mutableStateOf<List<Place>>(emptyList())
    var placeWeather by mutableStateOf<Map<String, Weather>>(emptyMap())
    var radar by mutableStateOf<RadarData?>(null)
    var radarState by mutableStateOf("idle")        // idle | loading | live | cache | fail
    var radarIdx by mutableIntStateOf(0)
    var radarPlaying by mutableStateOf(false)
    var historyKey by mutableStateOf("")
    var historyState by mutableStateOf("idle")   // idle | loading | ok | fail

    private val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var unit by mutableStateOf(prefs.getString("unit", "C")!!.takeIf { it in listOf("C", "F") } ?: "C")
    var windUnit by mutableStateOf(prefs.getString("wind", "kmh")!!.takeIf { it in listOf("kmh", "ms", "mph") } ?: "kmh")
    var refreshMin by mutableIntStateOf(prefs.getInt("refresh", 15).takeIf { it in listOf(0, 15, 30, 60) } ?: 15)

    var lang by mutableStateOf(prefs.getString("lang", "ar")!!.also { I18n.en = it == "en" })
    fun chooseLang(v: String) { lang = v; I18n.en = v == "en"; prefs.edit().putString("lang", v).apply() }

    init {
        val cal = Calendar.getInstance()
        weather = demoData(cal.get(Calendar.HOUR_OF_DAY), (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7)
        loadCache()
        places = placesFromJson(prefs.getString("places", "[]")!!)
    }

    private fun savePlaces() { prefs.edit().putString("places", placesToJson(places)).apply() }

    /** يجلب طقس المكان ويحفظه؛ يرجع نجاح/فشل. */
    suspend fun addPlace(p: Place): Boolean {
        if (places.none { it.key == p.key }) {
            if (places.size >= MAX_PLACES) { say("الحد الأقصى $MAX_PLACES أماكن — احذف مكاناً أولاً"); return false }
            val w = withContext(Dispatchers.IO) { try { Api.parseWeather(Api.get(Api.weatherUrl(listOf(p.toCity()))), listOf(p.toCity())) } catch (_: Exception) { null } }
            if (w == null) { say("تعذّر جلب طقس المكان — جرّب لاحقاً"); return false }
            placeWeather = placeWeather + w; places = places + p; savePlaces()
        }
        sel = p.key; tab = "map"; say("تمت إضافة " + p.name); return true
    }

    fun removePlace(key: String) {
        places = places.filter { it.key != key }; placeWeather = placeWeather - key; savePlaces()
        if (sel == key) sel = "baghdad"
        say("تم الحذف من المحفوظات")
    }

    /** يحدّث طقس الأماكن المحفوظة (طلب واحد). */
    private suspend fun refreshPlaces() {
        if (places.isEmpty()) return
        val cs = places.map { it.toCity() }
        val w = withContext(Dispatchers.IO) { try { Api.parseWeather(Api.get(Api.weatherUrl(cs)), cs) } catch (_: Exception) { null } }
        if (w != null) placeWeather = w
    }

    suspend fun loadRadar() {
        if (radarState == "loading") return
        val f = file("radar.json")
        radarState = "loading"
        val nowIso = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Baghdad")).truncatedTo(java.time.temporal.ChronoUnit.HOURS)
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))
        val res = withContext(Dispatchers.IO) {
            try { val raw = Api.get(radarUrl()); val d = parseRadar(raw, nowIso); f.writeText(raw); d to "live" }
            catch (_: Exception) { try { if (f.exists()) parseRadar(f.readText(), nowIso) to "cache" else null } catch (_: Exception) { null } }
        }
        if (res != null) { radar = res.first; radarState = res.second; if (radarIdx == 0) radarIdx = res.first.now }
        else radarState = if (radar != null) radarState else "fail"
    }

    fun chooseUnit(v: String) { unit = v; prefs.edit().putString("unit", v).apply() }
    fun setWind(v: String) { windUnit = v; prefs.edit().putString("wind", v).apply() }
    fun setRefresh(v: Int) { refreshMin = v; prefs.edit().putInt("refresh", v).apply() }

    fun say(msg: String) { toast = msg; toastUntil = t + 2.6f }

    fun temp(c: Double, deg: Boolean = true): String {
        val v = if (unit == "C") c else c * 9 / 5 + 32
        return Math.round(v).toString() + if (deg) "°" else ""
    }

    fun w(key: String = sel): Weather = weather[key] ?: placeWeather[key] ?: weather.getValue("baghdad")
    fun cityOf(key: String): City = CITIES.firstOrNull { it.key == key } ?: places.firstOrNull { it.key == key }?.toCity() ?: CITIES.first { it.key == "baghdad" }

    fun ageAr(): String {
        val m = ((System.currentTimeMillis() - updatedMs) / 60000).toInt()
        return when { m < 1 -> "الآن"; m < 60 -> "قبل $m د"; m < 1440 -> "قبل ${m / 60} س"; else -> "قبل ${m / 1440} يوم" }
    }

    private fun file(n: String) = File(ctx.filesDir, n)

    private fun loadCache() {
        try {
            val f = file("weather.json")
            if (!f.exists()) return
            var w = Api.parseWeather(f.readText())
            val a = file("air.json"); if (a.exists()) w = Api.mergeAir(w, a.readText())
            weather = w; source = "cache"; updatedMs = f.lastModified()
        } catch (_: Exception) { }
    }

    /** يجلب الطقس الحقيقي؛ عند الفشل يبقى آخر كاش (أو التجريبي) ويعرض رسالة صريحة. */
    suspend fun refresh() {
        val res = withContext(Dispatchers.IO) {
            try {
                val raw = Api.get(Api.weatherUrl())
                var w = Api.parseWeather(raw)
                file("weather.json").writeText(raw)
                try {
                    val air = Api.get(Api.airUrl())
                    w = Api.mergeAir(w, air); file("air.json").writeText(air)
                } catch (_: Exception) { }
                w
            } catch (_: Exception) { null }
        }
        refreshPlaces()
        if (res != null) { weather = res; source = "live"; updatedMs = System.currentTimeMillis(); say("تم تحديث الطقس") }
        else if (source == "cache") say("لا يوجد اتصال — آخر بيانات حقيقية (${ageAr()})")
        else say("لا يوجد اتصال — بيانات تجريبية")
    }

    /** يحمّل إحصائيات السنة للمحافظة المختارة (كاش يومي بالقرص). */
    suspend fun loadHistory() {
        val key = sel; if (key == historyKey && historyState == "ok") return
        historyState = "loading"
        val f = file("hist_$key.json")
        val h = withContext(Dispatchers.IO) {
            try {
                if (f.exists() && System.currentTimeMillis() - f.lastModified() < 24 * 3600_000L) return@withContext parseHistory(f.readText())
                val raw = Api.get(historyUrl(cityOf(key)))
                val p = parseHistory(raw); f.writeText(raw); p
            } catch (_: Exception) {
                try { if (f.exists()) parseHistory(f.readText()) else null } catch (_: Exception) { null }
            }
        }
        if (key != sel) return
        history = h; historyKey = key; historyState = if (h != null) "ok" else "fail"
    }
}
