package com.devicecare.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

object C {
    val bg = Color(0xFF0A0F1C)
    val card = Color(0xFF121A2B)
    val card2 = Color(0xFF1A2540)
    val accent = Color(0xFF2DD4A7)
    val gold = Color(0xFFFFB020)
    val danger = Color(0xFFFF5470)
    val warn = Color(0xFFFFA24B)
    val ok = Color(0xFF4ADE80)
    val text = Color(0xFFEAF0FF)
    val dim = Color(0xFF8FA0C0)
}

private val scheme = darkColorScheme(
    primary = C.accent,
    onPrimary = Color(0xFF04120E),
    secondary = C.gold,
    background = C.bg,
    onBackground = C.text,
    surface = C.card,
    onSurface = C.text,
    surfaceVariant = C.card2,
    onSurfaceVariant = C.dim,
    error = C.danger,
)

/** Always dark and always right-to-left: the whole app is Arabic. */
@Composable
fun DeviceCareTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
