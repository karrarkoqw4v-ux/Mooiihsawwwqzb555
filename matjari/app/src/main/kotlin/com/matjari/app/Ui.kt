package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).card(14.dp).then(if (onClick != null) Modifier.click(onClick) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(iconColor(icon).copy(alpha = .16f)), Alignment.Center) { Ico(icon, if (tint == C.Text) iconColor(icon) else tint, 22.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { T(title, 15, tint, true); if (sub.isNotEmpty()) T(sub, 12, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
        if (trailing != null) trailing() else if (onClick != null) Ico("chev", C.Muted, 18.dp)
    }
}

@Composable
fun ToggleRow(st: AppState, key: String, icon: String, title: String, sub: String = "", def: Boolean = true) =
    SettingRow(icon, title, sub, trailing = { Toggle(st.pb(key, def)) { st.setPb(key, it) } }, onClick = { st.setPb(key, !st.pb(key, def)) })

@Composable
fun Group(title: String) = T(title, 14, C.PSoft, true, Modifier.padding(top = 12.dp, bottom = 8.dp))

@Composable
fun StatBox(label: String, value: String, icon: String, modifier: Modifier, color: Color = iconColor(icon)) =
    Column(modifier.card(14.dp).padding(12.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = .18f)), Alignment.Center) { Ico(icon, color, 18.dp) }
        T(value, 16, bold = true, modifier = Modifier.padding(top = 8.dp)); T(label, 11, C.Muted, modifier = Modifier.padding(top = 2.dp))
    }

@Composable
fun SmallBtn(text: String, color: Color = C.P, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(color).click(onClick).padding(horizontal = 12.dp, vertical = 8.dp), Alignment.Center) { T(text, 12, Color.White, true) }

@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Card).border(1.dp, if (on) C.P else C.Line, RoundedCornerShape(99.dp)).click(onClick).padding(horizontal = 16.dp, vertical = 8.dp)) { T(text, 13, if (on) Color.White else C.Text, on) }

@Composable
fun Empty(s: String) = T(s, 14, C.Muted, modifier = Modifier.fillMaxWidth().padding(36.dp), align = androidx.compose.ui.text.style.TextAlign.Center)

@Composable
fun Labeled(label: String, value: String, hint: String = "", kb: KeyboardType = KeyboardType.Text, secret: Boolean = false, height: Int = 0, onChange: (String) -> Unit) {
    SectionLabel(label, 8); Field(value, hint.ifEmpty { label }, secret, kb, height, onChange)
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

/** بطاقة المحفظة */
@Composable
fun WalletCard(st: AppState, number: String, name: String, exp: String, flipped: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Box(modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(22.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(C.pal.bannerA, C.P, C.pal.bannerB))).border(1.dp, Color.White.copy(alpha = .25f), RoundedCornerShape(22.dp)).click(onClick).padding(18.dp)) {
        if (!flipped) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { T("بطاقة المحفظة", 14, Color.White, true); AppLogo(38.dp) }
            Box(Modifier.padding(top = 46.dp).size(40.dp, 30.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFBBF24)))
            Column(Modifier.align(Alignment.BottomStart)) {
                T(ltr(cardGroups(number)), 22, Color.White, true)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Column { T("صاحب البطاقة", 10, Color.White.copy(alpha = .7f)); T(name, 14, Color.White, true) }
                    Column { T("صالحة حتى", 10, Color.White.copy(alpha = .7f)); T(ltr(exp), 14, Color.White, true) }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Barcode(number, Modifier.fillMaxWidth().height(78.dp))
                        T(ltr(cardGroups(number)), 14, Color.Black, true, Modifier.padding(top = 8.dp))
                    }
                }
                T("اضغط للعودة إلى البطاقة", 11, Color.White.copy(alpha = .8f), modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}
