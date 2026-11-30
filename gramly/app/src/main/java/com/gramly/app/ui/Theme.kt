package com.gramly.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

object AppTheme {
    var light by mutableStateOf(false)
}

val Accent = Color(0xFFA724F0)
val Accent2 = Color(0xFFC85CFF)
val Red = Color(0xFFFF4D6A)
val accentBrush: Brush = Brush.horizontalGradient(listOf(Accent2, Accent))

val FieldBg: Color get() = if (AppTheme.light) Color(0xFFF3F1F7) else Color(0xFF14141A)
val FieldStroke: Color get() = if (AppTheme.light) Color(0xFFDCD6E6) else Color(0xFF2B2B35)
val Muted: Color get() = if (AppTheme.light) Color(0xFF6F6A7C) else Color(0xFF8E8E9B)
val CardBg: Color get() = if (AppTheme.light) Color(0xFFF3F1F7) else Color(0xFF121217)
val appBrush: Brush
    get() = if (AppTheme.light) SolidColor(Color.White)
    else Brush.verticalGradient(0f to Color(0xFF1A0824), 0.3f to Color.Black, 1f to Color.Black)

@Composable
fun GramlyTheme(content: @Composable () -> Unit) {
    val scheme = if (AppTheme.light) lightColorScheme(
        primary = Accent, onPrimary = Color.White,
        secondaryContainer = Accent.copy(alpha = 0.16f), onSecondaryContainer = Color(0xFF14111A),
        background = Color.White, onBackground = Color(0xFF14111A),
        surface = Color.White, onSurface = Color(0xFF14111A),
        surfaceVariant = Color(0xFFF3F1F7), onSurfaceVariant = Color(0xFF6F6A7C),
        outline = Color(0xFFDCD6E6), error = Red,
    ) else darkColorScheme(
        primary = Accent, onPrimary = Color.White,
        secondaryContainer = Accent.copy(alpha = 0.25f), onSecondaryContainer = Color.White,
        background = Color.Black, onBackground = Color.White,
        surface = Color(0xFF121217), onSurface = Color.White,
        surfaceVariant = Color(0xFF1C1C24), onSurfaceVariant = Color(0xFF8E8E9B),
        outline = Color(0xFF2B2B35), error = Red,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
