package com.devicecare.app.engine

/** Measured activity of one app over the scan window. */
data class AppActivity(
    val pkg: String,
    val label: String,
    val foregroundMs: Long,
    val backgroundServiceMs: Long,
    val backgroundNetBytes: Long,
    val cacheBytes: Long,
)

data class Suspect(
    val activity: AppActivity,
    val score: Int,
    val reasons: List<String>,
    /** True when stopping its background processes can help right now. */
    val canStop: Boolean,
)

/** Ranks the apps most likely to cause lag, heat and battery drain. */
object QuickScoring {
    private const val MB = 1024L * 1024

    fun rank(items: List<AppActivity>, windowMs: Long, limit: Int = 8): List<Suspect> {
        val out = ArrayList<Suspect>()
        for (a in items) {
            var score = 0
            val reasons = ArrayList<String>()
            // Time an app held a foreground service while the screen wasn't on it.
            val bgMin = a.backgroundServiceMs / 60_000
            if (bgMin >= 5) {
                val pts = (bgMin / 5).toInt().coerceAtMost(30)
                score += pts
                reasons.add("شغّال بالخلفية ${Fmt.minutes(a.backgroundServiceMs)} من آخر ${Fmt.minutes(windowMs)}")
            }
            val netMb = a.backgroundNetBytes / MB
            if (netMb >= 20) {
                val pts = (netMb / 20).toInt().coerceAtMost(30)
                score += pts
                reasons.add("استهلك ${Fmt.bytes(a.backgroundNetBytes)} إنترنت بالخلفية")
            }
            if (a.cacheBytes >= 1024 * MB) {
                score += 10
                reasons.add("كاش ضخم ${Fmt.bytes(a.cacheBytes)}")
            }
            val fgMin = a.foregroundMs / 60_000
            if (fgMin >= 90) {
                score += 8
                reasons.add("استخدام شاشة طويل ${Fmt.minutes(a.foregroundMs)}")
            }
            if (score > 0) out.add(Suspect(a, score, reasons, bgMin >= 5 || netMb >= 20))
        }
        return out.sortedByDescending { it.score }.take(limit)
    }
}
