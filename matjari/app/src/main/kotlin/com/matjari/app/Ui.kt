package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import java.text.SimpleDateFormat
import java.util.*

fun fmtDate(ts: Long, f: String = "yyyy/MM/dd HH:mm"): String = SimpleDateFormat(f, Locale.US).format(Date(ts))
fun ltr(s: String) = "‪$s‬"
fun cardGroups(id: String) = id.chunked(4).joinToString("  ")

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    Box(Modifier.width(50.dp).height(28.dp).clip(CircleShape).background(if (on) C.P else C.Line).click { onChange(!on) }.padding(3.dp), if (on) Alignment.CenterStart else Alignment.CenterEnd) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
fun SettingRow(icon: String, title: String, sub: String = "", tint: Color = C.Text, trailing: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null) {
    val flat = D.fam == 2 || D.fam == 3; val big = D.fam == 1 || D.fam == 5
    val base = if (flat) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().padding(bottom = if (big) 12.dp else 9.dp).card(if (big) 20.dp else 14.dp)
    Column {
    Row(base.then(if (onClick != null) Modifier.click(onClick) else Modifier).padding(horizontal = if (flat) 4.dp else 14.dp, vertical = if (big) 16.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (D.fam == 4) { Box(Modifier.width(4.dp).height(34.dp).clip(RoundedCornerShape(2.dp)).background(iconColor(icon))); Spacer(Modifier.width(10.dp)) }
        Box(Modifier.size(if (big) 46.dp else 38.dp).clip(if (big) CircleShape else RoundedCornerShape(11.dp)).background(iconColor(icon).copy(alpha = .16f)), Alignment.Center) { Ico(icon, if (tint == C.Text) iconColor(icon) else tint, if (big) 25.dp else 22.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { T(title, if (big) 16 else 15, tint, true); if (sub.isNotEmpty()) T(sub, 12, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
        if (trailing != null) trailing() else if (onClick != null) Ico("chev", C.Muted, 18.dp)
    }
    if (flat) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
    }
}

@Composable
fun ToggleRow(st: AppState, key: String, icon: String, title: String, sub: String = "", def: Boolean = true) =
    SettingRow(icon, title, sub, trailing = { Toggle(st.pb(key, def)) { st.setPb(key, it) } }, onClick = { st.setPb(key, !st.pb(key, def)) })

@Composable
fun Group(title: String) = when (D.fam) {
    1, 5 -> Row(Modifier.padding(top = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(CircleShape).background(C.Btn)); Spacer(Modifier.width(8.dp)); T(title, 15, C.Text, true) }
    2, 3 -> Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { T(title.uppercase(), 12, C.Muted, true); Spacer(Modifier.width(8.dp)); Box(Modifier.weight(1f).height(1.dp).background(C.Line)) }
    4 -> Row(Modifier.padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(4.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(C.P)); Spacer(Modifier.width(8.dp)); T(title, 14, C.PSoft, true) }
    else -> T(title, 14, C.PSoft, true, Modifier.padding(top = 12.dp, bottom = 8.dp))
}

@Composable
fun StatBox(label: String, value: String, icon: String, modifier: Modifier, color: Color = iconColor(icon)) = when (D.fam) {
    1, 5 -> Column(modifier.clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(color.copy(alpha = .38f), color.copy(alpha = .1f)))).border(1.dp, color.copy(alpha = .35f), RoundedCornerShape(22.dp)).padding(14.dp)) {
        Ico(icon, Color.White, 22.dp); T(value, 17, bold = true, modifier = Modifier.padding(top = 8.dp)); T(label, 11, C.Sub, modifier = Modifier.padding(top = 2.dp)) }
    2, 3 -> Column(modifier.padding(vertical = 6.dp)) { T(label, 11, C.Muted); T(value, 17, bold = true, modifier = Modifier.padding(top = 2.dp)); Box(Modifier.padding(top = 6.dp).width(28.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(color)) }
    4 -> Row(modifier.card(14.dp).height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(4.dp).fillMaxHeight().background(color)); Column(Modifier.padding(12.dp)) { T(label, 11, C.Muted); T(value, 16, bold = true, modifier = Modifier.padding(top = 2.dp)) } }
    else -> Column(modifier.card(14.dp).padding(12.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = .18f)), Alignment.Center) { Ico(icon, color, 18.dp) }
        T(value, if (value.length > 10) 13 else 16, bold = true, modifier = Modifier.padding(top = 8.dp), maxLines = 1); T(label, 11, C.Muted, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun SmallBtn(text: String, color: Color = C.P, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Box(modifier.clip(RoundedCornerShape(listOf(10, 99, 3, 14, 8, 12, 99).getOrElse(D.btn) { 12 }.dp)).background(color).then(if (D.btn == 6) Modifier.waterFx(androidx.compose.ui.graphics.lerp(color, Color.Black, .25f)) else Modifier).click(onClick).padding(horizontal = 14.dp, vertical = 8.dp), Alignment.Center) { T(text, 12, Color.White, true) }

@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Card).border(1.dp, if (on) C.P else C.Line, RoundedCornerShape(99.dp)).click(onClick).padding(horizontal = 16.dp, vertical = 8.dp)) { T(text, 13, if (on) Color.White else C.Text, on) }

@Composable
fun Empty(s: String) = T(s, 14, C.Muted, modifier = Modifier.fillMaxWidth().padding(36.dp), align = androidx.compose.ui.text.style.TextAlign.Center)

@Composable
fun Labeled(label: String, value: String, hint: String = "", kb: KeyboardType = KeyboardType.Text, secret: Boolean = false, height: Int = 0, onChange: (String) -> Unit) {
    SectionLabel(label, 8); Field(value, hint.ifEmpty { label }, secret, kb, height, null, onChange)
}

/** شريط علوي مع زر "تخطي" في الزاوية العليا */
@Composable
fun SkipBar(onSkip: () -> Unit) = Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Box(Modifier.clip(RoundedCornerShape(99.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(99.dp)).click(onSkip).padding(horizontal = 16.dp, vertical = 8.dp)) { T("تخطي", 14, C.Text, true) }
    Spacer(Modifier.size(1.dp))
}

private val ITF = listOf("nnwwn", "wnnnw", "nwnnw", "wwnnn", "nnwnw", "wnwnn", "nwwnn", "nnnww", "wnnwn", "nwnwn")

/** باركود ITF (Interleaved 2 of 5) للأرقام */
@Composable
fun Barcode(digits: String, modifier: Modifier = Modifier, color: Color = Color.Black) {
    val d = digits.filter(Char::isDigit).let { if (it.length % 2 == 1) "0$it" else it }
    val els = remember(d) {
        val l = mutableListOf<Pair<Boolean, Int>>()   // (bar?, width units)
        "nnnn".forEachIndexed { i, c -> l.add((i % 2 == 0) to if (c == 'w') 3 else 1) }
        d.chunked(2).forEach { p -> val a = ITF[p[0] - '0']; val b = ITF[p[1] - '0']; for (i in 0..4) { l.add(true to if (a[i] == 'w') 3 else 1); l.add(false to if (b[i] == 'w') 3 else 1) } }
        "wnn".forEachIndexed { i, c -> l.add((i % 2 == 0) to if (c == 'w') 3 else 1) }
        l
    }
    Canvas(modifier) {
        val total = els.sumOf { it.second }.toFloat(); val u = size.width / total; var x = 0f
        els.forEach { (bar, w) -> if (bar) drawRect(color, Offset(x, 0f), Size(w * u, size.height)); x += w * u }
    }
}

/** بطاقة المحفظة: تصميم دفع احترافي (شريحة، لمس لاسلكي، دائرتان للشعار، رقم بخط ثابت) */
@Composable
fun WalletCard(st: AppState, number0: String, name0: String, exp0: String, flipped: Boolean, modifier: Modifier = Modifier, masked: Boolean = false, locked: Boolean = false, onClick: () -> Unit = {}) {
    val number = if (masked || locked) "••••••••••••" + number0.takeLast(4) else number0; val name = if (masked || locked) "••••••" else name0; val exp = if (masked || locked) "••/••" else exp0
    val shape = RoundedCornerShape(24.dp)
    Box(modifier.fillMaxWidth().aspectRatio(1.62f).shadow(18.dp, shape, ambientColor = C.P, spotColor = C.P).clip(shape)
        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1B1464), C.P2, C.P, Color(0xFF2A1F8F)))).border(1.dp, Color.White.copy(alpha = .28f), shape).click(onClick)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = .07f), size.height * .75f, Offset(size.width * .95f, -size.height * .1f))
            drawCircle(Color.White.copy(alpha = .06f), size.height * .55f, Offset(size.width * .1f, size.height * 1.05f))
            drawCircle(Color.White.copy(alpha = .05f), size.height * .3f, Offset(size.width * .55f, size.height * .45f))
        }
        if (!flipped) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) { AppLogo(34.dp); Spacer(Modifier.width(6.dp)); T("متجري Pay", 15, Color.White, true) }
                    Canvas(Modifier.size(26.dp)) {
                        for (i in 1..3) drawArc(Color.White.copy(alpha = .9f), -50f, 100f, false, Offset(size.width * (.1f - i * .08f) + size.width * .05f, size.height * (.5f - i * .16f)), Size(size.width * (i * .32f), size.height * (i * .32f)), style = androidx.compose.ui.graphics.drawscope.Stroke(3.2f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp, 34.dp).clip(RoundedCornerShape(7.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFD99B1E))))) {
                        Canvas(Modifier.fillMaxSize()) { val c = Color(0x66000000); drawLine(c, Offset(0f, size.height / 3), Offset(size.width, size.height / 3), 2f); drawLine(c, Offset(0f, size.height * 2 / 3), Offset(size.width, size.height * 2 / 3), 2f); drawLine(c, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 2f) }
                    }
                }
                Text(ltr(cardGroups(number)), color = Color.White, fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, letterSpacing = 1.sp, maxLines = 1)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        Column { T("صاحب البطاقة", 9, Color.White.copy(alpha = .7f)); T(name, 14, Color.White, true, maxLines = 1) }
                        Column { T("صالحة حتى", 9, Color.White.copy(alpha = .7f)); Text(ltr(exp), color = Color.White, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace) }
                    }
                    Box(Modifier.size(52.dp, 32.dp)) { Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFFF5F6D).copy(alpha = .9f))); Box(Modifier.offset(x = 20.dp).size(32.dp).clip(CircleShape).background(Color(0xFFFFC371).copy(alpha = .85f))) }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Barcode(number, Modifier.fillMaxWidth().height(70.dp))
                        Text(ltr(cardGroups(number)), color = Color.Black, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                T("اضغط للعودة إلى البطاقة", 11, Color.White.copy(alpha = .85f), modifier = Modifier.padding(top = 10.dp))
            }
        }
        if (locked) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .62f)), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Ico("lock", Color.White, 44.dp, 2.8f); T("البطاقة مقفلة", 16, Color.White, true, Modifier.padding(top = 6.dp)); T("افتحها بالبصمة أو الوجه", 11, Color.White.copy(alpha = .8f)) }
        }
    }
}


/** بطاقة إيصال/عملية بتصميم دفع */
@Composable
fun ReceiptRow(title: String, value: String, strong: Boolean = false) =
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { T(title, 13, C.Muted); T(value, 14, bold = strong, modifier = Modifier.weight(1f, false).padding(start = 12.dp), align = androidx.compose.ui.text.style.TextAlign.End) }

/** تنسيق المبلغ بفاصلة كل ثلاث خانات أثناء الكتابة */
fun groupDigits(d: String): String = d.reversed().chunked(3).joinToString(",").reversed()
object ThousandsTransform : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val d = text.text; val f = groupDigits(d); val n = d.length
        val map = object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int): Int { var c = 0; for (k in 0 until offset.coerceIn(0, n)) if (k < n - 1 && (n - k - 1) % 3 == 0) c++; return offset + c }
            override fun transformedToOriginal(offset: Int): Int { val tail = f.substring(offset.coerceIn(0, f.length)); return n - tail.count { it != ',' } }
        }
        return androidx.compose.ui.text.input.TransformedText(androidx.compose.ui.text.AnnotatedString(f), map)
    }
}

const val MAX_AMOUNT = 100_000_000

/** حقل مبلغ: يعرض 1,000 ثم 10,000 ... حتى 100,000,000 */
@Composable
fun AmountField(value: String, hint: String, onChange: (String) -> Unit) =
    Field(value, hint, kb = KeyboardType.Number, transform = ThousandsTransform) { raw -> val d = raw.filter(Char::isDigit).trimStart('0').take(9); if ((d.toLongOrNull() ?: 0L) <= MAX_AMOUNT) onChange(d) }

/** ظهور ناعم متتابع للعناصر */
@Composable
fun Appear(ms: Int = 0, content: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(ms.toLong()); go = true }
    val a by androidx.compose.animation.core.animateFloatAsState(if (go) 1f else 0f, androidx.compose.animation.core.tween(520, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "appear")
    Box(Modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 48f }) { content() }
}
