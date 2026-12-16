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

private fun mix(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)
private fun dk(name: String, bg: Long, card: Long, line: Long, p: Long, p2: Long, soft: Long, text: Long = 0xFFFFFFFF): Pal {
    val B = Color(bg); val P = Color(p)
    return Pal(name, true, B, mix(B, Color.White, .03f), Color(card), Color(line), P, Color(p2), Color(soft), mix(Color(soft), B, .45f), Color(text), Color(0xFFE2E2E2),
        mix(B, P, .28f), Color(p2), mix(B, P, .12f), mix(B, P, .22f))
}
val PALS2 = PALS + listOf(
    dk("ذهبي ملكي", 0xFF120E05, 0xFF211A0C, 0xFF4A3A18, 0xFFF59E0B, 0xFFB45309, 0xFFFCD34D),
    dk("أزرق محيط", 0xFF061222, 0xFF0D2038, 0xFF1D3F6B, 0xFF3B82F6, 0xFF1D4ED8, 0xFF93C5FD),
    dk("وردي ليلي", 0xFF1A0714, 0xFF2A0E21, 0xFF5A1F47, 0xFFEC4899, 0xFFBE185D, 0xFFF9A8D4),
    dk("ناري", 0xFF170805, 0xFF26100A, 0xFF59271A, 0xFFF97316, 0xFFC2410C, 0xFFFDBA74),
    dk("أسود AMOLED", 0xFF000000, 0xFF0E0E10, 0xFF26262B, 0xFF8B5CF6, 0xFF6D28D9, 0xFFC4B5FD),
    dk("سماوي", 0xFF041A1E, 0xFF082A30, 0xFF145058, 0xFF06B6D4, 0xFF0E7490, 0xFF67E8F9),
    Pal("فاتح أخضر", false, Color(0xFFF1F8F4), Color.White, Color.White, Color(0xFFD7EBDF), Color(0xFF16A34A), Color(0xFF15803D), Color(0xFF16A34A), Color(0xFF6B8577), Color(0xFF14231B), Color(0xFF2E4A3B), Color(0xFFDDF3E6), Color(0xFF16A34A), Color(0xFF15803D), Color(0xFFE3F5EA)),
    dk("نيون بنفسجي", 0xFF07021A, 0xFF120830, 0xFF3B1B7A, 0xFFA855F7, 0xFF7E22CE, 0xFFD8B4FE),
    dk("عنابي", 0xFF16060A, 0xFF260C13, 0xFF5A1A2A, 0xFFE11D48, 0xFF9F1239, 0xFFFDA4AF),
    dk("ليموني", 0xFF0B1204, 0xFF152108, 0xFF35511A, 0xFF84CC16, 0xFF4D7C0F, 0xFFBEF264),
    dk("فولاذي", 0xFF0B0F14, 0xFF151B23, 0xFF2B3644, 0xFF64748B, 0xFF334155, 0xFFCBD5E1),
    dk("ليلي أزرق ملكي", 0xFF05081F, 0xFF0B1038, 0xFF1E2A6B, 0xFF6366F1, 0xFF4338CA, 0xFFA5B4FC),
    Pal("iOS داكن", true, Color(0xFF000000), Color(0xFF0A0A0C), Color(0xFF1C1C1E), Color(0xFF38383A), Color(0xFF0A84FF), Color(0xFF0060DF), Color(0xFF64D2FF), Color(0xFF8E8E93), Color.White, Color(0xFFAEAEB2), Color(0xFF0B2B55), Color(0xFF0A84FF), Color(0xFF5E5CE6), Color(0xFF0B1730)),
    Pal("iOS فاتح", false, Color(0xFFF2F2F7), Color.White, Color.White, Color(0xFFD1D1D6), Color(0xFF007AFF), Color(0xFF0062CC), Color(0xFF007AFF), Color(0xFF8E8E93), Color(0xFF000000), Color(0xFF3A3A3C), Color(0xFFD6E8FF), Color(0xFF007AFF), Color(0xFF5856D6), Color(0xFFE5EEFB)),
    Pal("فاتح وردي", false, Color(0xFFFCF3F7), Color.White, Color.White, Color(0xFFF1D9E4), Color(0xFFDB2777), Color(0xFFBE185D), Color(0xFFDB2777), Color(0xFF8A6A79), Color(0xFF2A1520), Color(0xFF4A2A3A), Color(0xFFFCE3EE), Color(0xFFDB2777), Color(0xFFBE185D), Color(0xFFFBE6EF)),
)

object C {
    var pal by mutableStateOf(PALS2[0])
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
    val Ok = Color(0xFF30D158)
    val Warn = Color(0xFFFF9F0A)
    val Danger = Color(0xFFFF453A)
    val Btn get() = Brush.horizontalGradient(listOf(pal.p.let { it }, pal.p2))
    val Screen get() = Brush.verticalGradient(listOf(pal.top, pal.bg), endY = 900f)
    val Banner get() = Brush.linearGradient(listOf(pal.bannerA, pal.bannerB))
}

val IOS_DARK get() = PALS2.indexOfFirst { it.name == "iOS داكن" }
