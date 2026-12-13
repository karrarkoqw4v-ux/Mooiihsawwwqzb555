package com.matjari.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

class Pal(
    val name: String, val dark: Boolean,
    val bg: Color, val bg2: Color, val card: Color, val line: Color,
    val p: Color, val p2: Color, val pSoft: Color, val muted: Color, val text: Color, val sub: Color,
    val sel: Color, val bannerA: Color, val bannerB: Color, val top: Color,
)

val PALS = listOf(
    Pal("بنفسجي ليلي", true, Color(0xFF0B0820), Color(0xFF0E0A28), Color(0xFF17133A), Color(0xFF2A2459), Color(0xFF7C4DFF), Color(0xFF5B36E8), Color(0xFFA78BFF),
        Color(0xFF9A95C4), Color.White, Color(0xFFDDDDDD), Color(0xFF2A1F6E), Color(0xFF3A1FA8), Color(0xFF1C1450), Color(0xFF1B1250)),
    Pal("زمرد وذهب", true, Color(0xFF07130F), Color(0xFF0A1A15), Color(0xFF11271F), Color(0xFF1F4A3A), Color(0xFF10B981), Color(0xFF047857), Color(0xFF6EE7B7),
        Color(0xFF8FB3A5), Color.White, Color(0xFFD5EBE1), Color(0xFF0F3D2E), Color(0xFF0F5A43), Color(0xFF062A20), Color(0xFF0E3B2C)),
    Pal("فاتح أنيق", false, Color(0xFFF4F3FA), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFFE2DFF0), Color(0xFF6C4CF1), Color(0xFF4F35C9), Color(0xFF6C4CF1),
        Color(0xFF7A7791), Color(0xFF1D1B2E), Color(0xFF3A3750), Color(0xFFEAE5FF), Color(0xFF6C4CF1), Color(0xFF4F35C9), Color(0xFFEDE9FF)),
)

object C {
    var pal by mutableStateOf(PALS[0])
    val Bg get() = pal.bg
    val Bg2 get() = pal.bg2
    val Card get() = pal.card
    val Line get() = pal.line
    val P get() = pal.p
    val P2 get() = pal.p2
    val PSoft get() = pal.pSoft
    val Muted get() = pal.muted
    val Text get() = pal.text
    val Sub get() = pal.sub
    val Sel get() = pal.sel
    val Ok = Color(0xFF22C55E)
    val Warn = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val Btn get() = Brush.horizontalGradient(listOf(pal.p.let { it }, pal.p2))
    val Screen get() = Brush.verticalGradient(listOf(pal.top, pal.bg), endY = 900f)
    val Banner get() = Brush.linearGradient(listOf(pal.bannerA, pal.bannerB))
}
