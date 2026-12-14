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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Modifier.card(r: Dp = 16.dp, bg: Color = C.Card, border: Color = C.Line) =
    this.clip(RoundedCornerShape(r)).background(bg).border(1.dp, border, RoundedCornerShape(r))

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
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().height(54.dp)
            .then(if (outline) Modifier.card(14.dp, C.Card, C.P) else Modifier.shadow(10.dp, shape, ambientColor = C.P, spotColor = C.P).clip(shape).background(C.Btn))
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
    Box(Modifier.size(size).clip(CircleShape).background(if (hidden) Color.Transparent else bg).then(if (hidden) Modifier else Modifier.border(1.dp, C.Line, CircleShape)).click(onClick), Alignment.Center) {
        if (!hidden) Ico(icon, tint, size * .5f)
        if (dot && !hidden) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(8.dp).clip(CircleShape).background(C.P))
    }
}

/** عنوان الشاشة: زر الرجوع يسار، العنوان بالوسط */
@Composable
fun Header(title: String, onBack: () -> Unit, right: String? = null, onRight: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconBtn(right ?: "plus", hidden = right == null, onClick = onRight)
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
            Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Card).border(1.dp, if (on) C.P else C.Line, RoundedCornerShape(99.dp)).click { onSelect(i) }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(s, 13, if (on) Color.White else C.Text) }
        }
    }
}

@Composable
fun BottomNav(current: String, admin: Boolean, unread: Int, go: (String) -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black).clip(shape).background(C.Card).border(1.dp, C.Line, shape).padding(horizontal = 4.dp, vertical = 10.dp),
            Arrangement.SpaceAround, Alignment.CenterVertically,
        ) {
            @Composable fun Item(icon: String, label: String, on: Boolean, target: String, badge: Int = 0) {
                Column(Modifier.click { go(target) }.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box { Ico(icon, if (on) iconColor(icon) else C.Muted, 26.dp, if (on) 2.8f else 2.4f); if (badge > 0) Box(Modifier.align(Alignment.TopEnd).size(10.dp).clip(CircleShape).background(C.Danger)) }
                    T(label, 10, if (on) C.Text else C.Muted, bold = on, modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                }
            }
            Item("home", "الرئيسية", current == "home", "home")
            Item("grid", "المتجر", current == "browse", "browse")
            if (admin) Box(Modifier.size(52.dp).shadow(12.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(C.Btn).click { go("admin") }, Alignment.Center) { Ico("shield", Color.White, 27.dp, 2.8f) }
            Item("wallet", "المحفظة", current == "wallet", "wallet")
            Item("chat", "الرسائل", current == "chats", "chats", unread)
            Item("user", "صفحتي", current == "profile", "profile")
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
fun ProdLogo(p: Product, size: Dp, fill: Boolean = false) {
    val bmp = remember(p.img) { if (p.img.isNotEmpty()) base64ToBitmap(p.img)?.asImageBitmap() else null }
    if (bmp != null) {
        val m = if (fill) Modifier.fillMaxSize() else Modifier.size(size).clip(RoundedCornerShape(size * .22f))
        androidx.compose.foundation.Image(bmp, null, m, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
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
