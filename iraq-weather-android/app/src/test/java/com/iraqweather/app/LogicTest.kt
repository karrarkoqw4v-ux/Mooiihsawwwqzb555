package com.iraqweather.app

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    @Test fun nineteenCities() { assertEquals(19, CITIES.size); assertEquals(19, CITIES.map { it.key }.toSet().size) }

    @Test fun englishTranslation() {
        I18n.en = true
        try {
            assertEquals("Baghdad", I18n.tr("بغداد"))
            assertEquals("3 saved of 20", I18n.tr("3 مكان محفوظ من 20"))
            assertEquals("Heat wave", I18n.tr("موجة حر"))
            assertEquals("abc", I18n.tr("abc"))
        } finally { I18n.en = false }
        assertEquals("بغداد", I18n.tr("بغداد"))
    }

    @Test fun demoDataCoversAllAndAlertsRun() {
        val w = demoData(12, 0)
        assertEquals(19, w.size)
        CITIES.forEach { assertNotNull(w[it.key]) }
        computeAlerts(w, "kmh")   // لا يرمي استثناء
    }

    @Test fun codeMapping() {
        assertEquals("clear", codeToKind(0)); assertEquals("storm", codeToKind(95))
    }
}
