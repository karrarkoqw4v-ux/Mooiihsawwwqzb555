package com.devicecare.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.devicecare.app.R

object C {
    val bg0 = Color(0xFF060A14)
    val bg1 = Color(0xFF0D1629)
    val bg = bg0
    val card = Color(0xFF111B31)
    val card2 = Color(0xFF1A2745)
    val line = Color(0x1AFFFFFF)
    val accent = Color(0xFF2DD4A7)
    val cyan = Color(0xFF22C7EE)
    val gold = Color(0xFFFFB020)
    val danger = Color(0xFFFF5470)
    val warn = Color(0xFFFFA24B)
    val ok = Color(0xFF4ADE80)
    val text = Color(0xFFF1F5FF)
    val dim = Color(0xFF93A3C4)
}

val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold),
    Font(R.font.tajawal_extrabold, FontWeight.Black),
)

/** Every section has its own colour identity, used by its home card, hero banner and buttons. */
enum class Sec(
    val title: String,
    val short: String,
    val ic: Ic,
    val a: Color,
    val b: Color,
    val deepA: Color,
    val deepB: Color,
) {
    APPS("فحص التطبيقات غير المرغوبة", "تطبيقات خطرة ومخفية وصلاحيات مشبوهة", Ic.SHIELD,
        Color(0xFFFF5470), Color(0xFFFF8A4C), Color(0xFFC62845), Color(0xFFE8612C)),
    CLEAN("تنظيف وتسريع شامل", "ملفات مشبوهة ومكررة وكبيرة + تسريع الرام", Ic.SPARKLE,
        Color(0xFF2DD4A7), Color(0xFF22C7EE), Color(0xFF0E9F85), Color(0xFF1783C9)),
    QUICK("فحص التقطيع والحرارة", "3–5 ثواني: مين يبطّئ جهازك ويسخّنه", Ic.BOLT,
        Color(0xFFFFC23D), Color(0xFFFF8F3D), Color(0xFFD98A0B), Color(0xFFD9540B)),
    TEMP("الملفات المؤقتة والمحذوفة", "سلة المحذوفات والمؤقتات والكاش", Ic.TRASH,
        Color(0xFF5B8CFF), Color(0xFF9B6BFF), Color(0xFF3B63E8), Color(0xFF7B3FE0)),
    GAME("وضع التركيز على اللعبة", "Hz و FPS ورسوم مناسبة + قطع الخلفية", Ic.GAMEPAD,
        Color(0xFFFFB020), Color(0xFFFF5C9A), Color(0xFFE0841A), Color(0xFFD63A82)),
    FILES("مدير الملفات والصور", "كل ملفاتك بتواريخها: افتح، شوف، واحذف بعد التأكيد", Ic.FOLDER,
        Color(0xFF34C8FF), Color(0xFF4F7CFF), Color(0xFF1E8FD0), Color(0xFF3558D8));

    val brush: Brush get() = Brush.linearGradient(listOf(a, b))
    val heroBrush: Brush get() = Brush.linearGradient(listOf(deepA, deepB))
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

/** Always dark, always right-to-left, Tajawal Arabic font everywhere. */
@Composable
fun DeviceCareTheme(content: @Composable () -> Unit) {
    // Same proportions on every phone: the layout is always designed for a 400dp-wide screen,
    // whatever "display size" or "font size" the user picked in system settings.
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val d = androidx.compose.ui.platform.LocalDensity.current
    val fixed = if (cfg.screenWidthDp in 1..599) androidx.compose.ui.unit.Density(d.density * cfg.screenWidthDp / 400f, 1f)
    else androidx.compose.ui.unit.Density(d.density, 1f)
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides fixed,
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalTextStyle provides TextStyle(fontFamily = Tajawal, color = C.text),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
