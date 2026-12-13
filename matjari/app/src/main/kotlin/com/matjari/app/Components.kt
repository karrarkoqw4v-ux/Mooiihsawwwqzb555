package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Modifier.card(r: Dp = 16.dp, bg: Color = C.Card, border: Color = C.Line) =
    this.clip(RoundedCornerShape(r)).background(bg).border(1.dp, border, RoundedCornerShape(r))

fun Modifier.click(f: () -> Unit) = this.clickable(interactionSource = null, indication = null, onClick = f)

@Composable
fun T(s: String, size: Int = 14, color: Color = Color.White, bold: Boolean = false, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(s, modifier, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align)

@Composable
fun PrimaryBtn(text: String, icon: String? = null, outline: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().height(54.dp)
            .then(if (outline) Modifier.card(14.dp, C.Card, Color(0xFF5A4AA8)) else Modifier.shadow(10.dp, shape, ambientColor = C.P, spotColor = C.P).clip(shape).background(C.Btn))
            .click(onClick),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        T(text, 17, bold = true)
        if (icon != null) { Spacer(Modifier.width(8.dp)); Ico(icon, size = 22.dp) }
    }
}

@Composable
fun IconBtn(icon: String, size: Dp = 42.dp, hidden: Boolean = false, dot: Boolean = false, tint: Color = Color.White, bg: Color = C.Card, onClick: () -> Unit = {}) {
    Box(Modifier.size(size).clip(CircleShape).background(if (hidden) Color.Transparent else bg).then(if (hidden) Modifier else Modifier.border(1.dp, C.Line, CircleShape)).click(onClick), Alignment.Center) {
        if (!hidden) Ico(icon, tint, size * .5f)
        if (dot && !hidden) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(8.dp).clip(CircleShape).background(C.P))
    }
}

/** عنوان الشاشة: زر الرجوع يسار، العنوان بالوسط */
@Composable
fun Header(title: String, onBack: () -> Unit, right: String? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconBtn(right ?: "plus", hidden = right == null)
        T(title, 19, bold = true)
        IconBtn("backl", onClick = onBack)
    }
}

@Composable
fun SectionLabel(s: String, top: Int = 14) = T(s, 15, bold = true, modifier = Modifier.padding(top = top.dp, bottom = 8.dp))

@Composable
fun Tabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { i, s ->
            val on = i == selected
            Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Card).border(1.dp, if (on) C.P else C.Line, RoundedCornerShape(99.dp)).click { onSelect(i) }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(s, 13) }
        }
    }
}

@Composable
fun BottomNav(current: String, go: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF0E0A28)).border(1.dp, C.Line).navigationBarsPadding().padding(top = 8.dp, bottom = 6.dp), Arrangement.SpaceAround, Alignment.Bottom) {
        @Composable fun Item(icon: String, label: String, on: Boolean, target: String) {
            Column(Modifier.click { go(target) }.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ico(icon, if (on) C.PSoft else C.Muted)
                T(label, 11, if (on) C.PSoft else C.Muted, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Item("home", "الرئيسية", current == "home", "home")
        Item("grid", "الإعلانات", current == "products", "products")
        Column(Modifier.click { go("publish") }.width(62.dp).offset(y = (-22).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(54.dp).shadow(14.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(C.Btn), Alignment.Center) { Ico("plus", size = 28.dp, width = 2f) }
            T("نشر", 11, modifier = Modifier.padding(top = 3.dp))
        }
        Item("chat", "الرسائل", current == "orders", "orders")
        Item("user", "صفحتي", current == "profile", "profile")
    }
}
