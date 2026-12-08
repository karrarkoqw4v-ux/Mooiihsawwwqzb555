package com.iraqweather.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class RadarPlacesTest {
    private fun fakeRadar(nt: Int = 4): String {
        val arr = JSONArray()
        repeat(GRID_N * GRID_N) { k ->
            val times = JSONArray((0 until nt).map { "2026-12-08T%02d:00".format(it + 10) })
            val pr = JSONArray((0 until nt).map { if (k == 5 && it == 2) 3.5 else 0.0 })
            val cl = JSONArray((0 until nt).map { 40.0 })
            arr.put(JSONObject().put("hourly", JSONObject().put("time", times).put("precipitation", pr).put("cloud_cover", cl)))
        }
        return arr.toString()
    }

    @Test fun radarParse() {
        val r = parseRadar(fakeRadar(), "2026-12-08T11:00")
        assertEquals(4, r.times.size); assertEquals(1, r.now)
        assertEquals(3.5f, r.stats(2).first, 0.001f)
        assertEquals(0f, r.stats(0).first, 0.001f)
        assertEquals(40f, r.stats(0).third, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class) fun radarRejectsWrongSize() { parseRadar("[{}]", "2026-12-08T11:00") }

    @Test fun geocodeParseAndDedupe() {
        val raw = """{"results":[{"name":"سامراء","admin1":"صلاح الدين","latitude":34.2,"longitude":43.87,"country_code":"IQ"},
            {"name":"سامراء","admin1":"صلاح الدين","latitude":34.2,"longitude":43.87,"country_code":"IQ"},
            {"name":"X","latitude":1.0,"longitude":2.0,"country_code":"US"}]}"""
        val r = parseGeocode(raw)
        assertEquals(1, r.size); assertEquals("سامراء", r[0].name); assertEquals("x_3420_4387", r[0].key)
        assertTrue(parseGeocode("{}").isEmpty())
    }

    @Test fun placesRoundTrip() {
        val ps = listOf(Place("x_1_2", "زاخو", "دهوك", 37.14, 42.68))
        assertEquals(ps, placesFromJson(placesToJson(ps)))
        assertTrue(placesFromJson("garbage").isEmpty())
    }
}
