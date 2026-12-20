package com.jusoor.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

class Pal(
    val bg: Color, val s1: Color, val s2: Color, val line: Color,
    val t: Color, val m: Color, val onBtn: Color, val light: Boolean = false
) {
    val acc = Color(0xFF3B82F6)
    val red = Color(0xFFEF4444)
    val green = Color(0xFF34C759)
}

val PalMidnight = Pal(Color(0xFF000000), Color(0xFF1C1C1E), Color(0xFF2A2A2D), Color(0xFF2C2C2F), Color(0xFFF5F5F7), Color(0xFF8E8E93), Color(0xFF000000))
val PalNavy = Pal(Color(0xFF060C1C), Color(0xFF0F172E), Color(0xFF19223D), Color(0xFF222D4D), Color(0xFFF5F5F7), Color(0xFF8E8E93), Color(0xFF060C1C))
val PalLight = Pal(Color(0xFFFAFAFA), Color(0xFFFFFFFF), Color(0xFFEFEFF2), Color(0xFFE1E1E6), Color(0xFF111114), Color(0xFF6B6B75), Color(0xFFFFFFFF), true)

val LocalPal = compositionLocalOf { PalMidnight }
val pal: Pal @Composable get() = LocalPal.current

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Cairo = FontFamily(
    listOf(400, 500, 600, 700, 800, 900).map {
        Font(R.font.cairo, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    }
)

val Salmon = Color(0xFFF0A48E)
val SalmonText = Color(0xFF2A1410)
val Bubble = Color(0xFF1E1E22)
val MeBub = Color(0xFF2E2E34)

@Composable
fun T(
    text: String,
    size: TextUnit = 15.sp,
    weight: Int = 500,
    color: Color = pal.t,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    lh: Float = 1.5f,
    underline: Boolean = false,
    tr: Boolean = true,
) {
    Text(
        text = if (tr) Lang.tr(text) else text,
        modifier = modifier,
        color = color,
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        textAlign = align,
        style = TextStyle(
            fontFamily = Cairo,
            fontSize = size,
            fontWeight = FontWeight(weight),
            lineHeight = size * lh,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else null,
        )
    )
}
