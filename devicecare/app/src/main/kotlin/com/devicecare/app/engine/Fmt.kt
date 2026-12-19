package com.devicecare.app.engine

import java.util.Locale

/** Small formatting helpers (pure Kotlin so they can be unit-tested on the JVM). */
object Fmt {
    /** Left-to-right isolate so "110 GB" keeps its order inside Arabic (RTL) text. */
    private fun ltr(s: String) = "\u2066$s\u2069"

    fun bytes(b: Long): String = ltr(rawBytes(b))

    fun rawBytes(b: Long): String {
        if (b < 1024) return "$b B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var v = b.toDouble()
        var i = -1
        while (v >= 1024 && i < units.size - 1) {
            v /= 1024
            i++
        }
        return String.format(Locale.US, if (v >= 100) "%.0f %s" else "%.1f %s", v, units[i])
    }

    fun percent(part: Long, total: Long): Int =
        if (total <= 0) 0 else ((part * 100.0) / total).toInt().coerceIn(0, 100)

    fun minutes(ms: Long): String {
        val m = ms / 60_000
        return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
    }
}
