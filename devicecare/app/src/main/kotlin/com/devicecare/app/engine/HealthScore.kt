package com.devicecare.app.engine

data class Health(val score: Int, val label: String, val tips: List<String>)

/** One 0-100 number summarising RAM, storage and heat, with the reasons behind it. */
object HealthScore {
    fun compute(ramFreePct: Int, storageFreePct: Int, tempC: Float, thermal: Int): Health {
        val tips = ArrayList<String>()
        val ram = when {
            ramFreePct < 8 -> 30
            ramFreePct < 15 -> 20
            ramFreePct < 25 -> 10
            else -> 0
        }
        val storage = when {
            storageFreePct < 5 -> 30
            storageFreePct < 10 -> 20
            storageFreePct < 20 -> 10
            else -> 0
        }
        val heatByTemp = when {
            tempC >= 45f -> 30
            tempC >= 41f -> 20
            tempC >= 38f -> 8
            else -> 0
        }
        val heatByThermal = when {
            thermal >= 3 -> 25
            thermal == 2 -> 12
            else -> 0
        }
        val heat = maxOf(heatByTemp, heatByThermal)
        if (ram >= 20) tips.add("الرام ممتلية: سرّع الجهاز")
        if (storage >= 20) tips.add("التخزين قريب يمتلي: نظّف الملفات")
        if (heat >= 20) tips.add("الجهاز حار: خلّيه يبرد")
        val score = (100 - ram - storage - heat).coerceIn(5, 100)
        val label = when {
            score >= 85 -> "جهازك بحالة ممتازة"
            score >= 65 -> "جهازك بحالة جيدة"
            score >= 40 -> "جهازك يحتاج تنظيف"
            else -> "جهازك بحالة ضعيفة"
        }
        return Health(score, label, tips)
    }
}
