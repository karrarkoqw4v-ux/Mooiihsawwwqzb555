package com.apkanalyzer.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Lang { AR, EN }

object L {
    var current by mutableStateOf(Lang.AR)
}

/** t("نص عربي", "English text") — switches with the language toggle. */
fun t(ar: String, en: String): String = if (L.current == Lang.AR) ar else en
