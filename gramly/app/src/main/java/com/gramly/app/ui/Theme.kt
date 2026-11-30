package com.gramly.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFFB13CF5)
val Blue = Accent // alias kept for existing call sites
val Red = Color(0xFFFF4D6A)
val Glass = Color(0x1FFFFFFF)
val GlassStroke = Color(0x1AFFFFFF)

private val Dark = darkColorScheme(
    primary = Accent, onPrimary = Color.White,
    secondaryContainer = Color(0x33B13CF5), onSecondaryContainer = Color.White,
    background = Color(0xFF0B0510), onBackground = Color.White,
    surface = Color(0xFF1B1024), onSurface = Color.White,
    surfaceVariant = Color(0x1FFFFFFF), onSurfaceVariant = Color(0xFFBDB3C9),
    outline = Color(0x33FFFFFF), error = Red,
)

@Composable
fun GramlyTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Dark, content = content)
}
