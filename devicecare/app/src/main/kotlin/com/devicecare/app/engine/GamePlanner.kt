package com.devicecare.app.engine

data class DeviceProfile(
    val ramMb: Long,
    val cores: Int,
    val supportedHz: List<Float>,
    val gpuName: String,
    val socName: String,
    /** PowerManager thermal status 0..6 (NONE, LIGHT, MODERATE, SEVERE, CRITICAL, EMERGENCY, SHUTDOWN). */
    val thermalStatus: Int,
    val batteryTempC: Float,
)

data class Recommendation(
    val tier: Int,
    val preset: String,
    val targetFps: Int,
    val refreshHz: Float,
    val reasons: List<String>,
)

/**
 * Turns the device's real specs into a graphics/frame-rate suggestion. The suggestion is an
 * estimate: it cannot know the game's internal quality tables, so it names generic presets
 * ("سلس", "متوازن", ...) that every big mobile game has.
 */
object GamePlanner {
    /** 0 = weak ... 4 = flagship, from the GPU name. */
    fun gpuTier(gpu: String): Int {
        val g = gpu.lowercase()
        Regex("adreno.*?(\\d{3})").find(g)?.let {
            val n = it.groupValues[1].toInt()
            return when {
                n >= 730 -> 4
                n >= 650 -> 3
                n >= 610 -> 2
                n >= 540 -> 1
                else -> 0
            }
        }
        if ("immortalis" in g || "xclipse" in g) return 4
        Regex("mali-?g(\\d{2,3})").find(g)?.let {
            val n = it.groupValues[1].toInt()
            return when {
                n >= 710 -> 4
                n >= 78 -> 3
                n >= 57 -> 2
                n >= 51 -> 1
                else -> 0
            }
        }
        if ("powervr" in g) return 0
        if ("apple" in g) return 4
        return -1
    }

    fun plan(d: DeviceProfile): Recommendation {
        val reasons = ArrayList<String>()
        var tier = 0
        tier += when {
            d.ramMb >= 11_000 -> 3
            d.ramMb >= 7_000 -> 2
            d.ramMb >= 3_500 -> 1
            else -> 0
        }
        val gpu = gpuTier(d.gpuName)
        if (gpu >= 0) tier += (gpu + 1) / 2 else reasons.add("المعالج الرسومي غير معروف: اعتمدت على الرام والمعالج")
        if (d.cores >= 8) tier += 1
        tier = tier.coerceIn(0, 5)

        var fps = when (tier) {
            0, 1 -> 30
            2 -> 40
            3 -> 60
            4 -> 90
            else -> 120
        }
        val maxHz = d.supportedHz.maxOrNull() ?: 60f
        var hzCap = when {
            tier >= 5 -> 144f
            tier == 4 -> 120f
            tier == 3 -> 90f
            else -> 60f
        }

        if (d.thermalStatus >= 2 || d.batteryTempC >= 42f) {
            fps = stepDown(fps)
            hzCap = minOf(hzCap, 90f)
            reasons.add("الجهاز حار حالياً (${"%.1f".format(d.batteryTempC)}°م): خفّضت الإطارات لتجنب التقطيع")
        } else if (d.batteryTempC >= 39f) {
            reasons.add("الحرارة ${"%.1f".format(d.batteryTempC)}°م: ابرد الجهاز شوية قبل اللعب الطويل")
        }

        val hz = d.supportedHz.filter { it <= hzCap + 0.5f }.maxOrNull() ?: d.supportedHz.minOrNull() ?: 60f
        fps = minOf(fps, hz.toInt())
        if (maxHz > hz) reasons.add("شاشتك تدعم ${maxHz.toInt()}Hz بس اخترت ${hz.toInt()}Hz للتوازن بين السلاسة والحرارة")

        val preset = when {
            fps >= 90 && tier >= 4 -> "عالي جداً"
            fps >= 60 && tier >= 3 -> "عالي"
            fps >= 40 -> "متوازن"
            else -> "سلس"
        }
        reasons.add("الرام ${d.ramMb / 1024}GB • ${d.cores} أنوية • ${if (d.gpuName.isBlank()) "GPU غير معروف" else d.gpuName}")
        return Recommendation(tier, preset, fps, hz, reasons)
    }

    private fun stepDown(fps: Int) = when {
        fps >= 120 -> 90
        fps >= 90 -> 60
        fps >= 60 -> 40
        else -> 30
    }
}
