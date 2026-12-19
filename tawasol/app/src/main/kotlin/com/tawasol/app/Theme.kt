package com.tawasol.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val Plex = FontFamily(
    Font(R.font.plex_regular, FontWeight.Normal),
    Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold),
)

object C {
    val Dark = Color(0xFF0B0B10)
    val Blue = Color(0xFF0A6CF0)
    val BlueTop = Color(0xFF4A95FF)
    val Link = Color(0xFF007AFF)
    val LinkDark = Color(0xFF6FB1FF)
    val Hint = Color(0xFFA8A8AE)
    val Sep = Color(0xFFECECF0)
    val Green = Color(0xFF34C759)
    val Danger = Color(0xFFC0392B)
    val PrimaryBrush = Brush.verticalGradient(listOf(BlueTop, Blue))
}

/** لمعان علوي يشبه قطرة ماء زجاجية، يُرسم تحت المحتوى وفوق الخلفية. */
private fun Modifier.specular(strength: Float): Modifier = drawWithContent {
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f * strength), Color.Transparent), endY = size.height * 0.55f), size = Size(size.width, size.height * 0.55f))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.18f * strength)), startY = size.height * 0.7f, endY = size.height), topLeft = Offset(0f, size.height * 0.7f), size = Size(size.width, size.height * 0.3f))
    drawContent()
}

fun Modifier.glass(shape: Shape, dark: Boolean): Modifier {
    val fill = if (dark) listOf(Color(0x38FFFFFF), Color(0x14FFFFFF)) else listOf(Color(0xB8FFFFFF), Color(0x7AFFFFFF))
    val rim = if (dark) listOf(Color(0x99FFFFFF), Color(0x33FFFFFF)) else listOf(Color(0xFFFFFFFF), Color(0x99FFFFFF))
    return this
        .shadow(8.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
        .clip(shape)
        .background(Brush.verticalGradient(fill))
        .specular(if (dark) 0.5f else 0.7f)
        .border(1.dp, Brush.verticalGradient(rim), shape)
}

/** زجاج شفاف للشريط العائم. */
fun Modifier.glassClear(shape: Shape): Modifier = this
    .shadow(14.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x26000000))
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x33FFFFFF))))
    .specular(0.6f)
    .border(1.dp, Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x66FFFFFF))), shape)

fun Modifier.primaryFill(shape: Shape): Modifier = this
    .shadow(10.dp, shape, ambientColor = Color(0x590A6CF0), spotColor = Color(0x590A6CF0))
    .clip(shape)
    .background(C.PrimaryBrush)
    .specular(0.8f)
    .border(1.dp, Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x66FFFFFF))), shape)

@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.38f, stiffness = 420f), label = "press")
    val haptic = LocalHapticFeedback.current
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = src, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

private const val G_RED = "M9 3.48c1.69 0 2.83.73 3.48 1.34l2.54-2.48C13.46.89 11.43 0 9 0 5.48 0 2.44 2.02.96 4.96l2.91 2.26C4.6 5.05 6.62 3.48 9 3.48z"
private const val G_BLUE = "M17.64 9.2c0-.74-.06-1.28-.19-1.84H9v3.34h4.96c-.1.83-.64 2.08-1.84 2.92l2.84 2.2c1.7-1.57 2.68-3.88 2.68-6.62z"
private const val G_YELLOW = "M3.88 10.78A5.54 5.54 0 0 1 3.58 9c0-.62.11-1.22.29-1.78L.96 4.96A9.008 9.008 0 0 0 0 9c0 1.45.35 2.82.96 4.04l2.92-2.26z"
private const val G_GREEN = "M9 18c2.43 0 4.47-.8 5.96-2.18l-2.84-2.2c-.76.53-1.78.9-3.12.9-2.38 0-4.4-1.57-5.12-3.74L.97 13.04C2.45 15.98 5.48 18 9 18z"
private const val FB_F = "M16.671 15.469 17.203 12h-3.328V9.75c0-.949.465-1.875 1.956-1.875h1.513V4.922s-1.373-.234-2.686-.234c-2.741 0-4.533 1.662-4.533 4.669V12H7.078v3.469h3.047V24h3.75v-8.531h2.796z"

@Composable
fun GoogleLogo(size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 18f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(PathParser().parsePathString(G_RED).toPath(), Color(0xFFEA4335))
            drawPath(PathParser().parsePathString(G_BLUE).toPath(), Color(0xFF4285F4))
            drawPath(PathParser().parsePathString(G_YELLOW).toPath(), Color(0xFFFBBC05))
            drawPath(PathParser().parsePathString(G_GREEN).toPath(), Color(0xFF34A853))
        }
    }
}

@Composable
fun FacebookLogo(size: Dp = 26.dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawCircle(Color(0xFF1877F2), radius = 12f, center = Offset(12f, 12f))
            drawPath(PathParser().parsePathString(FB_F).toPath(), Color.White)
        }
    }
}
