package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Modifier.card(r: Dp = 16.dp, bg: Color = C.Card, border: Color = C.Line): Modifier {
    val rr = when (D.card) { 0 -> r * 1.2f; 9 -> r * 1.35f; 2 -> r * 0.3f; 5 -> r * 1.6f; 6, 8 -> r * 1.25f; else -> r }
    val sh = RoundedCornerShape(rr)
    val plain = border == C.Line
    var m = this
    if (D.card == 3) m = m.shadow(7.dp, sh, ambientColor = Color.Black, spotColor = Color.Black)
    if (D.card == 7) m = m.shadow(10.dp, sh, ambientColor = C.P, spotColor = C.P)
    m = m.clip(sh)
    m = when (D.card) {
        9 -> { val dk = C.pal.dark; val tint = if (bg != C.Card) bg.copy(alpha = .5f) else Color.Transparent
            m.background(if (dk) Brush.linearGradient(listOf(Color.White.copy(alpha = .15f), Color.White.copy(alpha = .05f))) else Brush.linearGradient(listOf(Color.White.copy(alpha = .85f), Color.White.copy(alpha = .6f)))).background(tint)
                .border(1.dp, if (plain) Brush.linearGradient(listOf(Color.White.copy(alpha = if (dk) .32f else .9f), Color.White.copy(alpha = if (dk) .06f else .3f))) else Brush.linearGradient(listOf(border, border)), sh) }
        6 -> m.background(Brush.linearGradient(listOf(Color.White.copy(alpha = .13f), Color.White.copy(alpha = .03f)))).background(bg.copy(alpha = .55f)).border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = .45f), Color.White.copy(alpha = .05f))), sh)
        8 -> m.background(bg).border(1.6.dp, if (plain) Brush.linearGradient(listOf(C.P, C.PSoft, C.P2)) else Brush.linearGradient(listOf(border, border)), sh)
        else -> {
            val b = when (D.card) { 1, 3 -> Color.Transparent; 4 -> if (plain) C.P.copy(alpha = .65f) else border; 7 -> if (plain) C.P else border; else -> border }
            m.background(bg).then(if (b == Color.Transparent) Modifier else Modifier.border(if (D.card == 4 || D.card == 7) 1.5.dp else 1.dp, b, sh))
        }
    }
    return m
}

fun Modifier.click(f: () -> Unit): Modifier = composed {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    // حركة مائية: ضغطة نابضة مع تموّج ماء من نقطة اللمس
    val k by androidx.compose.animation.core.animateFloatAsState(if (down) .93f else 1f, androidx.compose.animation.core.spring(dampingRatio = .36f, stiffness = 420f), label = "press")
    this.graphicsLayer { scaleX = k; scaleY = k }.clickable(interactionSource = src, indication = androidx.compose.material3.ripple(color = C.PSoft), onClick = f)
}

@Composable
fun T(s: String, size: Int = 14, color: Color = C.Text, bold: Boolean = false, modifier: Modifier = Modifier, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) =
    Text(s, modifier, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, textAlign = align, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)

@Composable
fun PrimaryBtn(text: String, icon: String? = null, outline: Boolean = false, modifier: Modifier = Modifier, loading: Boolean = false, onClick: () -> Unit) {
    val rad = listOf(14, 99, 6, 22, 12, 18, 99)[D.btn]; val hh = listOf(52, 54, 50, 54, 56, 62, 54)[D.btn]; val sd = listOf(10, 10, 0, 0, 4, 18, 14)[D.btn]
    val sheen by androidx.compose.animation.core.rememberInfiniteTransition(label = "sheen").animateFloat(-0.4f, 1.4f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2600, delayMillis = 900, easing = androidx.compose.animation.core.FastOutSlowInEasing)), label = "s")
    val shape = RoundedCornerShape(rad.dp)
    Row(
        modifier.fillMaxWidth().height(hh.dp)
            .then(if (outline) Modifier.card(rad.dp, C.Card, C.P) else Modifier.then(if (sd > 0) Modifier.shadow(sd.dp, shape, ambientColor = C.P, spotColor = C.P) else Modifier).clip(shape).then(if (D.btn == 3) Modifier.background(C.P) else if (D.btn == 6) Modifier.background(Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(C.P, Color.White, .22f), C.P, C.P2))).border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .55f), Color.White.copy(alpha = .05f))), shape).waterFx(C.P2).drawWithContent { drawContent(); drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .42f), Color.Transparent), startY = 3.dp.toPx(), endY = size.height * .5f), androidx.compose.ui.geometry.Offset(size.width * .06f, 3.dp.toPx()), androidx.compose.ui.geometry.Size(size.width * .88f, size.height * .46f), androidx.compose.ui.geometry.CornerRadius(size.height * .3f)) } else Modifier.background(C.Btn)).then(if (D.btn == 4) Modifier.border(1.5.dp, Color.White.copy(alpha = .55f), shape) else Modifier).then(if (D.btn == 1 || D.btn == 4 || D.btn == 5) Modifier.drawWithContent { drawContent(); val x = size.width * sheen; drawRect(Brush.horizontalGradient(colors = listOf(Color.Transparent, Color.White.copy(alpha = .28f), Color.Transparent), startX = x - 90f, endX = x + 90f)) } else Modifier))
            .click(onClick),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        val fg = if (outline) C.Text else Color.White
        if (loading) { androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), color = fg, strokeWidth = 2.6.dp); Spacer(Modifier.width(10.dp)) }
        T(text, 17, fg, bold = true)
        if (icon != null) { Spacer(Modifier.width(8.dp)); Ico(icon, fg, size = 22.dp) }
    }
}

@Composable
fun IconBtn(icon: String, size: Dp = 42.dp, hidden: Boolean = false, dot: Boolean = false, tint: Color = C.Text, bg: Color = C.Card, onClick: () -> Unit = {}) {
    val ibs = if (D.card == 0 || D.card == 1) RoundedCornerShape(size * .3f) else CircleShape
    val gl = D.card == 9
    Box(Modifier.size(size).clip(ibs).background(if (hidden) Color.Transparent else if (gl) (if (C.pal.dark) Color.White.copy(alpha = .13f) else Color.White.copy(alpha = .8f)) else bg).then(if (hidden) Modifier else if (gl) Modifier.border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = if (C.pal.dark) .3f else .9f), Color.White.copy(alpha = .06f))), ibs) else Modifier.border(1.dp, C.Line, ibs)).click(onClick), Alignment.Center) {
        if (!hidden) Ico(icon, tint, size * .5f)
        if (dot && !hidden) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(8.dp).clip(CircleShape).background(C.P))
    }
}

/** عنوان الشاشة: يتغير شكله حسب التصميم */
@Composable
fun Header(title: String, onBack: () -> Unit, right: String? = null, onRight: () -> Unit = {}) {
    when (D.head) {
        1 -> Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(5.dp).height(28.dp).clip(RoundedCornerShape(3.dp)).background(C.Btn)); Spacer(Modifier.width(10.dp)); T(title, 25, bold = true, maxLines = 1) }
            if (right != null) { IconBtn(right, onClick = onRight); Spacer(Modifier.width(8.dp)) }
            IconBtn("backl", onClick = onBack)
        }
        2 -> Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(99.dp).padding(horizontal = 6.dp, vertical = 5.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            IconBtn(right ?: "plus", size = 38.dp, hidden = right == null, onClick = onRight)
            T(title, 17, bold = true)
            IconBtn("backl", size = 38.dp, onClick = onBack)
        }
        else -> Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            IconBtn(right ?: "plus", hidden = right == null, onClick = onRight)
            T(title, 19, bold = true)
            IconBtn("backl", onClick = onBack)
        }
    }
}

@Composable
fun SectionLabel(s: String, top: Int = 14) = T(s, 15, bold = true, modifier = Modifier.padding(top = top.dp, bottom = 8.dp))

@Composable
fun Tabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { i, s ->
            val on = i == selected
            Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Card).border(1.dp, if (on) C.P else C.Line, RoundedCornerShape(99.dp)).click { onSelect(i) }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(s, 13, if (on) Color.White else C.Text) }
        }
    }
}

private class NavIt(val icon: String, val label: String, val target: String, val badge: Int = 0)

@Composable
fun BottomNav(current: String, admin: Boolean, unread: Int, cartN: Int = 0, go: (String) -> Unit) {
    val items = buildList {
        add(NavIt("home", "الرئيسية", "home")); add(NavIt("grid", "المتجر", "browse"))
        add(NavIt("wallet", "المحفظة", "wallet")); add(NavIt("user", "صفحتي", "profile", unread))
    }
    fun on(it: NavIt) = current == it.target
    @Composable fun Badge(n: Int, m: Modifier) { if (n > 0) Box(m.size(10.dp).clip(CircleShape).background(C.Danger)) }
    val style = D.nav
    when (style) {
        7 -> { // زجاج عائم
            val dk = C.pal.dark; val pill = RoundedCornerShape(34.dp)
            val left = items.take(2); val right = items.drop(2)
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth().height(70.dp).shadow(18.dp, pill, ambientColor = Color.Black, spotColor = Color.Black).clip(pill)
                    .background(if (dk) Brush.linearGradient(listOf(Color(0xFF2C2C2E).copy(alpha = .94f), Color(0xFF1C1C1E).copy(alpha = .94f))) else Brush.linearGradient(listOf(Color.White.copy(alpha = .94f), Color(0xFFF2F2F7).copy(alpha = .94f))))
                    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = if (dk) .3f else .9f), Color.White.copy(alpha = .06f))), pill).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    @Composable fun Tab(it: NavIt) {
                        val act = on(it)
                        Column(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(27.dp)).background(if (act) (if (dk) Color.White.copy(alpha = .16f) else C.P.copy(alpha = .12f)) else Color.Transparent).click { go(it.target) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box { Ico(it.icon, if (act) C.P else C.Muted, 24.dp, if (act) 2.7f else 2.2f); if (it.badge > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-3).dp).size(10.dp).clip(CircleShape).background(C.Danger).border(2.dp, Color(0xFF1C1C1E), CircleShape)) }
                            T(it.label, 10, if (act) C.P else C.Muted, bold = act, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
                        }
                    }
                    left.forEach { Tab(it) }
                    Box(Modifier.padding(horizontal = 4.dp).size(54.dp).shadow(10.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(C.P, Color.White, .25f), C.P, C.P2))).border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .6f), Color.White.copy(alpha = .05f))), CircleShape).click { go("cart") }, Alignment.Center) {
                        Ico("cart", Color.White, 25.dp, 2.7f)
                        if (cartN > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-2).dp).defaultMinSize(18.dp, 18.dp).clip(CircleShape).background(C.Danger).padding(horizontal = 4.dp), Alignment.Center) { T(cartN.toString(), 10, Color.White, bold = true) }
                    }
                    right.forEach { Tab(it) }
                }
            }
        }
        6 -> { // زر مركزي (السلة) داخل قوس
            val tabs = items
            val half = (tabs.size + 1) / 2
            Box(Modifier.fillMaxWidth().navigationBarsPadding().height(100.dp)) {
                val fill = C.Card; val line = C.Line
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val d = density; val w = size.width; val cx = w / 2; val top = 28 * d; val bot = 64 * d; val hw = 60 * d
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, top); lineTo(cx - hw, top)
                        cubicTo(cx - hw + 20 * d, top, cx - 34 * d, bot, cx, bot)
                        cubicTo(cx + 34 * d, bot, cx + hw - 20 * d, top, cx + hw, top)
                        lineTo(w, top); lineTo(w, size.height); lineTo(0f, size.height); close()
                    }
                    drawPath(p, fill)
                    val ln = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, top); lineTo(cx - hw, top)
                        cubicTo(cx - hw + 20 * d, top, cx - 34 * d, bot, cx, bot)
                        cubicTo(cx + 34 * d, bot, cx + hw - 20 * d, top, cx + hw, top); lineTo(w, top)
                    }
                    drawPath(ln, line, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                }
                Row(Modifier.fillMaxWidth().padding(top = 34.dp).height(48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    @Composable fun Tab(it: NavIt) {
                        Column(Modifier.weight(1f).click { go(it.target) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box { Ico(it.icon, if (on(it)) C.P else C.Muted, 24.dp, if (on(it)) 2.8f else 2.3f); if (it.badge > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-3).dp).size(10.dp).clip(CircleShape).background(C.Danger).border(2.dp, C.Card, CircleShape)) }
                            T(it.label, 11, if (on(it)) C.P else C.Muted, bold = on(it), modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                        }
                    }
                    tabs.take(half).forEach { Tab(it) }
                    Spacer(Modifier.weight(1.2f))
                    tabs.drop(half).forEach { Tab(it) }
                }
                Box(Modifier.align(Alignment.TopCenter).size(60.dp).shadow(10.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(C.Btn).click { go("cart") }, Alignment.Center) {
                    Ico("cart", Color.White, 26.dp, 2.8f)
                }
                if (cartN > 0) Box(Modifier.align(Alignment.TopCenter).offset(x = 22.dp, y = 0.dp).defaultMinSize(18.dp, 18.dp).clip(CircleShape).background(C.Danger).border(2.dp, C.Bg, CircleShape).padding(horizontal = 4.dp), Alignment.Center) { T(cartN.toString(), 10, Color.White, bold = true) }
            }
        }
        1, 3 -> { // شريط ثابت (سفلي أو علوي) بخط مؤشر
            val top = style == 3
            Column(Modifier.fillMaxWidth().background(C.Card).then(if (top) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())) {
                if (!top) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
                    items.forEach { it ->
                        Column(Modifier.click { go(it.target) }.width(64.dp).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.width(26.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (on(it)) C.P else Color.Transparent))
                            Box(Modifier.padding(top = 5.dp)) { Ico(it.icon, if (on(it)) iconColor(it.icon) else C.Muted, 25.dp, if (on(it)) 2.8f else 2.3f); Badge(it.badge, Modifier.align(Alignment.TopEnd)) }
                            T(it.label, 10, if (on(it)) C.Text else C.Muted, bold = on(it), maxLines = 1)
                        }
                    }
                }
                if (top) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
            }
        }
        2 -> { // أيقونات مضغوطة
            val shape = RoundedCornerShape(99.dp)
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 40.dp, vertical = 10.dp), Alignment.Center) {
                Row(Modifier.shadow(12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black).clip(shape).background(C.Card).border(1.dp, C.Line, shape).padding(6.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
                    items.forEach { it ->
                        Box(Modifier.size(46.dp).clip(CircleShape).background(if (on(it)) C.P.copy(alpha = .22f) else Color.Transparent).click { go(it.target) }, Alignment.Center) {
                            Ico(it.icon, if (on(it)) iconColor(it.icon) else C.Muted, 24.dp, if (on(it)) 2.8f else 2.3f); Badge(it.badge, Modifier.align(Alignment.TopEnd).padding(9.dp))
                        }
                    }
                }
            }
        }
        4 -> { // كبسولة نشطة تتوسع
            val shape = RoundedCornerShape(26.dp)
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth().shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black).clip(shape).background(C.Card).border(1.dp, C.Line, shape).padding(8.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
                    items.forEach { it ->
                        Row(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on(it)) C.Btn else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))).click { go(it.target) }.padding(horizontal = if (on(it)) 14.dp else 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box { Ico(it.icon, if (on(it)) Color.White else C.Muted, 23.dp, 2.6f); Badge(it.badge, Modifier.align(Alignment.TopEnd)) }
                            if (on(it)) { Spacer(Modifier.width(6.dp)); T(it.label, 12, Color.White, true, maxLines = 1) }
                        }
                    }
                }
            }
        }
        5 -> { // فقاعة بارزة للأيقونة النشطة
            Box(Modifier.fillMaxWidth().padding(top = 18.dp).navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().background(C.Card).border(1.dp, C.Line, RoundedCornerShape(0.dp)).padding(horizontal = 4.dp, vertical = 8.dp), Arrangement.SpaceAround, Alignment.Bottom) {
                    items.forEach { it ->
                        Column(Modifier.click { go(it.target) }.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (on(it)) Box(Modifier.offset(y = (-20).dp).size(50.dp).shadow(10.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(C.Btn).border(3.dp, C.Bg, CircleShape), Alignment.Center) { Ico(it.icon, Color.White, 25.dp, 2.8f) }
                            else Box(Modifier.height(28.dp), Alignment.Center) { Ico(it.icon, C.Muted, 25.dp, 2.3f); Badge(it.badge, Modifier.align(Alignment.TopEnd)) }
                            T(it.label, 10, if (on(it)) C.Text else C.Muted, bold = on(it), modifier = Modifier.offset(y = if (on(it)) (-18).dp else 0.dp), maxLines = 1)
                        }
                    }
                }
            }
        }
        else -> {
            val shape = RoundedCornerShape(32.dp)
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth().shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black).clip(shape).background(C.Card).border(1.dp, C.Line, shape).padding(horizontal = 4.dp, vertical = 10.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
                    items.forEach { it ->
                        if (it.target == "admin") Box(Modifier.size(52.dp).shadow(12.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(C.Btn).click { go("admin") }, Alignment.Center) { Ico("shield", Color.White, 27.dp, 2.8f) }
                        else Column(Modifier.click { go(it.target) }.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box { Ico(it.icon, if (on(it)) iconColor(it.icon) else C.Muted, 26.dp, if (on(it)) 2.8f else 2.4f); Badge(it.badge, Modifier.align(Alignment.TopEnd)) }
                            T(it.label, 10, if (on(it)) C.Text else C.Muted, bold = on(it), modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** زر Google الرسمي: خلفية بيضاء، شعار G الملوّن الرسمي، نص بلون #1F1F1F */
@Composable
fun GoogleButton(text: String = "المتابعة باستخدام Google", busy: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(99.dp)
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(shape).background(Color.White).border(1.dp, Color(0xFF747775), shape).click { if (!busy) onClick() }.padding(horizontal = 14.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        GoogleG(22.dp); Spacer(Modifier.width(12.dp))
        Text(if (busy) "جاري الاتصال..." else text, color = Color(0xFF1F1F1F), fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun GoogleG(size: Dp) {
    val parts = remember {
        listOf(
            "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" to Color(0xFF4285F4),
            "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" to Color(0xFF34A853),
            "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" to Color(0xFFFBBC05),
            "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" to Color(0xFFEA4335),
        ).map { (d, c) -> androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toPath() to c }
    }
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        this.scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) { parts.forEach { (p, c) -> drawPath(p, c) } }
    }
}

@Composable
fun ProdLogo(p: Product, size: Dp, fill: Boolean = false, fit: Boolean = false) {
    val bmp = remember(p.img) { if (p.img.isNotEmpty()) base64ToBitmap(p.img)?.asImageBitmap() else null }
    if (bmp != null) {
        val m = if (fill) Modifier.fillMaxSize() else Modifier.size(size).clip(RoundedCornerShape(size * .22f))
        if (fit) Box(m) {
            androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize().blur(28.dp).alpha(.65f), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        } else androidx.compose.foundation.Image(bmp, null, m, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    } else Logo(p.logo, size, fill)
}

@Composable
fun Avatar(b64: String, name: String, size: Dp, ring: Boolean = true) {
    val bmp = remember(b64) { if (b64.isNotEmpty()) base64ToBitmap(b64)?.asImageBitmap() else null }
    Box(Modifier.size(size).clip(CircleShape).background(C.Sel).then(if (ring) Modifier.border(2.dp, C.P, CircleShape) else Modifier), Alignment.Center) {
        if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else T(name.take(1).uppercase(), (size.value * .4f).toInt(), C.Text, bold = true)
    }
}

@Composable
fun Field(value: String, hint: String, secret: Boolean = false, kb: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text, height: Int = 0, transform: androidx.compose.ui.text.input.VisualTransformation? = null, onChange: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().height(if (height > 0) height.dp else 50.dp).card(12.dp).padding(13.dp), if (height > 0) Alignment.TopStart else Alignment.CenterStart) {
        if (secret) Box(Modifier.align(Alignment.CenterEnd).click { show = !show }) { Ico("eye", if (show) C.P else C.Muted, 22.dp) }
        androidx.compose.foundation.text.BasicTextField(
            value, onChange, Modifier.fillMaxWidth().padding(end = if (secret) 32.dp else 0.dp), singleLine = height == 0,
            textStyle = androidx.compose.ui.text.TextStyle(color = C.Text, fontSize = 15.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(C.P),
            visualTransformation = transform ?: if (secret && !show) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = kb),
        )
        if (value.isEmpty()) T(hint, 14, C.Muted)
    }
}

@Composable
fun cols(): Int = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtMost(640) / 118).coerceIn(2, 5)

/** صورة المنتج بشكل العرض الذي اختاره المسؤول (يُقصّ تلقائياً) */
@Composable
fun ProdMedia(p: Product, modifier: Modifier = Modifier, radius: Dp = 16.dp, shapeOverride: String? = null) {
    val shp = shapeOverride ?: p.shape
    val bmp = remember(p.img) { if (p.img.isNotEmpty()) base64ToBitmap(p.img)?.asImageBitmap() else null }
    val clipS = if (shp == "circle") CircleShape else RoundedCornerShape(radius)
    Box(modifier.aspectRatio(shapeRatio(shp)).clip(clipS).background(C.Banner), Alignment.Center) {
        if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else Logo(p.logo, 64.dp)
    }
}
