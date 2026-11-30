package com.gramly.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Blue = Color(0xFF0095F6)
val Red = Color(0xFFED4956)

private val Light = lightColorScheme(
    primary = Blue, onPrimary = Color.White,
    background = Color.White, onBackground = Color(0xFF111111),
    surface = Color.White, onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFEFEFEF), onSurfaceVariant = Color(0xFF737373),
    outline = Color(0xFFDBDBDB), error = Red,
)
private val Dark = darkColorScheme(
    primary = Blue, onPrimary = Color.White,
    background = Color.Black, onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF000000), onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF262626), onSurfaceVariant = Color(0xFFA8A8A8),
    outline = Color(0xFF363636), error = Red,
)

@Composable
fun GramlyTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
