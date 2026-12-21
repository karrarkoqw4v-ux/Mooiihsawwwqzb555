package com.jusoor.app

import android.graphics.BitmapFactory
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------- images ----------
@Composable
fun Photo(key0: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop, filter: ColorFilter? = null) {
    val key = key0.substringBefore("|")
    if (key.startsWith("v:")) {
        val bmp by produceState<ImageBitmap?>(null, key) {
            value = withContext(Dispatchers.IO) { try { val r = android.media.MediaMetadataRetriever(); r.setDataSource(key.removePrefix("v:")); val b = r.getFrameAtTime(0); r.release(); b?.asImageBitmap() } catch (_: Throwable) { null } }
        }
        Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
            bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = scale) }
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) { Ic("play", 22.dp, Color.White, filled = true) }
        }
    } else if (key.startsWith("f:")) {
        val bmp by produceState<ImageBitmap?>(null, key) {
            value = withContext(Dispatchers.IO) {
                try {
                    val o = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeFile(key.removePrefix("f:"), o)?.asImageBitmap()
                } catch (_: Throwable) { null }
            }
        }
        val b = bmp
        if (b != null) Image(b, null, modifier, contentScale = scale, colorFilter = filter)
        else Box(modifier.background(pal.s2))
    } else if (Imgs.ids[key] == null) {
        androidx.compose.foundation.Canvas(modifier.background(Color(0xFFF0F0F3))) {
            val w = size.width; val h = size.height
            drawCircle(Color(0xFFC3C5CC), radius = w * 0.17f, center = androidx.compose.ui.geometry.Offset(w / 2, h * 0.38f))
            drawOval(Color(0xFFC3C5CC), topLeft = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.62f), size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.55f))
        }
    } else {
        val id = Imgs.ids[key] ?: R.drawable.s1
        Image(painterResource(id), null, modifier, contentScale = scale, colorFilter = filter)
    }
}

@Composable
fun Avatar(key: String, size: Dp, modifier: Modifier = Modifier, online: Boolean = false) {
    Box(modifier.size(size)) {
        Photo(key, Modifier.fillMaxSize().clip(CircleShape).background(pal.s2))
        if (online) Box(
            Modifier.align(Alignment.BottomStart).size(size * 0.27f).clip(CircleShape).background(pal.bg).padding(size * 0.05f)
                .clip(CircleShape).background(pal.green)
        )
    }
}

@Composable
fun StoryRing(key: String, size: Dp, seen: Boolean = false, add: Boolean = false, onClick: () -> Unit = {}) {
    val lineC = pal.line
    Box(Modifier.size(size + 12.dp).pressScale(onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                val brush = if (seen || add) Brush.sweepGradient(listOf(lineC, lineC)) else Brush.sweepGradient(
                    listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFD946EF), Color(0xFF6366F1), Color(0xFFF59E0B))
                )
                drawCircle(brush, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx()))
            }
        )
        Avatar(key, size)
        if (add) Box(
            Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape).background(pal.bg).padding(2.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center
        ) { Ic("plus2", 14.dp, Color.Black, sw = 2.8f) }
    }
}

// ---------- interaction ----------
fun Modifier.pressScale(onClick: (() -> Unit)?, to: Float = 0.95f, enabled: Boolean = true): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) to else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "p")
    this.scale(s).then(
        if (onClick != null) Modifier.clickable(src, null, enabled = enabled, onClick = onClick) else Modifier
    )
}

fun Modifier.tap(onClick: () -> Unit): Modifier = composed {
    clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
}

// ---------- buttons ----------
@Composable
fun Btn(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, style: String = "p",
    icon: String? = null, enabled: Boolean = true, height: Dp = 52.dp, small: Boolean = false, pill: Boolean = false, content: (@Composable () -> Unit)? = null
) {
    val rad = if (pill) 40.dp else if (small) 10.dp else 14.dp
    val bgc = when (style) { "p" -> pal.t; "b" -> Color(0xFF0095F6); "s" -> pal.s2; "o" -> pal.s1; else -> Color.Transparent }
    val fg = when (style) { "p" -> pal.onBtn; "b" -> Color.White; else -> pal.t }
    val h = if (small) 36.dp else height
    Row(
        modifier.height(h).alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(rad)).background(bgc)
            .then(if (style == "o") Modifier.border(1.dp, pal.line, RoundedCornerShape(rad)) else Modifier)
            .pressScale(onClick, 0.96f, enabled).padding(horizontal = if (small) 16.dp else 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
    ) {
        if (content != null) content() else {
            T(text, if (small) 14.sp else 16.sp, 700, fg)
            if (icon != null) Ic(icon, 20.dp, fg)
        }
    }
}

@Composable
fun IconBtn(name: String, onClick: () -> Unit, size: Dp = 24.dp, tint: Color = pal.t, filled: Boolean = false, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).pressScale(onClick, 0.85f), contentAlignment = Alignment.Center) { Ic(name, size, tint, filled) }
}

@Composable
fun Chip(text: String, on: Boolean, check: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) pal.t else Color.Transparent, label = "c")
    val fg by animateColorAsState(if (on) pal.onBtn else pal.t, label = "c2")
    Box(
        Modifier.clip(CircleShape).background(bg).border(1.dp, if (on) pal.t else pal.line, CircleShape).pressScale(onClick, 0.94f).padding(horizontal = 16.dp, vertical = 7.dp)
    ) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { if (check && on) Ic("check", 15.dp, fg, sw = 2.8f); T(text, 14.sp, if (on) 700 else 500, fg) } }
}

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (on) 21.dp else 2.dp, spring(Spring.DampingRatioMediumBouncy), label = "x")
    val bg by animateColorAsState(if (on) Color(0xFFDCDCE1) else pal.s2, label = "bg")
    val knob by animateColorAsState(if (on) Color.White else Color(0xFF8E8E93), label = "k")
    Box(Modifier.width(46.dp).height(27.dp).clip(CircleShape).background(bg).tap { onChange(!on) }) {
        Box(Modifier.offset(x = x, y = 2.dp).size(23.dp).shadow(if (on) 2.dp else 0.dp, CircleShape).clip(CircleShape).background(knob))
    }
}

// ---------- fields ----------
@Composable
fun Field(
    value: String, onChange: (String) -> Unit, placeholder: String, icon: String? = null,
    password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, ltr: Boolean = false,
    trailing: (@Composable () -> Unit)? = null, singleLine: Boolean = true, minLines: Int = 1, modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null, label: String? = null, clearable: Boolean = false,
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val border by animateColorAsState(if (focused) pal.m else Color.Transparent, label = "b")
    var show by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(14.dp)).background(pal.s1)
            .border(1.dp, border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (icon != null) Ic(icon, 22.dp, if (focused) pal.t else pal.m)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty() && label == null) T(placeholder, 15.sp, 400, pal.m)
            Column { if (label != null) T(label, 12.5.sp, 500, pal.m, lh = 1.2f)
            if (value.isEmpty() && label != null) T(placeholder, 15.sp, 400, pal.m.copy(alpha = 0.6f), modifier = Modifier.padding(top = 2.dp))
            BasicTextField(
                value, onChange, Modifier.fillMaxWidth(), singleLine = singleLine, minLines = minLines,
                textStyle = TextStyle(fontFamily = Cairo, fontSize = 16.sp, color = pal.t, fontWeight = FontWeight.Medium,
                    textDirection = if (ltr) androidx.compose.ui.text.style.TextDirection.Ltr else androidx.compose.ui.text.style.TextDirection.Content),
                cursorBrush = SolidColor(pal.t), interactionSource = src,
                visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone?.invoke() }, onGo = { onDone?.invoke() }, onSend = { onDone?.invoke() }),
            ) }
        }
        if (clearable && value.isNotEmpty()) Box(Modifier.size(24.dp).clip(CircleShape).background(pal.m).tap { onChange("") }, contentAlignment = Alignment.Center) { Ic("x", 14.dp, pal.bg, sw = 2.6f) }
        if (password) Box(Modifier.size(32.dp).tap { show = !show }, contentAlignment = Alignment.Center) { Ic(if (show) "eyeoff" else "eye", 22.dp, pal.m) }
        trailing?.invoke()
    }
}

// ---------- bars ----------
@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = { Store.back() }, right: (@Composable RowScope.() -> Unit)? = null, left: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp).height(56.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (onBack != null) IconBtn("chevR", onBack, 26.dp)
        T(title, 22.sp, 800, modifier = Modifier.weight(1f).padding(horizontal = 6.dp), maxLines = 1)
        right?.invoke(this)
    }
}

@Composable
fun Dots(count: Int, idx: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val c by animateColorAsState(if (i <= idx) pal.t else pal.s2, label = "d")
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(c))
        }
    }
}

// ---------- sheet ----------
@Composable
fun Sheet(show: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(show, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Box(Modifier.fillMaxSize().background(Color(0xAA000000)).tap(onDismiss))
    }
    AnimatedVisibility(
        show, Modifier, enter = slideInVertically(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)) { it },
        exit = slideOutVertically(tween(220)) { it }
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(pal.s1)
                    .tap {}.navigationBarsPadding().padding(top = 10.dp, bottom = 12.dp, start = 8.dp, end = 8.dp)
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(4.dp).clip(CircleShape).background(pal.s2))
                Spacer(Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
fun SheetRow(icon: String, text: String, color: Color = pal.t, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressScale(onClick, 0.98f).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) { Ic(icon, 22.dp, color); T(text, 16.sp, 500, color, Modifier.weight(1f)) }
}

// ---------- toast ----------
@Composable
fun ToastHost() {
    val t = Store.toastMsg
    AnimatedVisibility(
        t != null, enter = slideInVertically(spring(Spring.DampingRatioMediumBouncy)) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 86.dp), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(pal.t).padding(horizontal = 20.dp, vertical = 11.dp)) {
                T(t ?: "", 14.sp, 600, pal.onBtn)
            }
        }
    }
}

// ---------- misc ----------
@Composable
fun Divider(modifier: Modifier = Modifier) { Box(modifier.fillMaxWidth().height(1.dp).background(pal.line)) }

@Composable
fun Badge() {
    Box(Modifier.size(15.dp).clip(CircleShape).background(pal.acc), contentAlignment = Alignment.Center) { Ic("check", 10.dp, Color.White, sw = 3f) }
}

@Composable
fun Empty(icon: String, text: String, sub: String = "") {
    Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Ic(icon, 48.dp, pal.m); T(text, 16.sp, 600, pal.m, align = androidx.compose.ui.text.style.TextAlign.Center)
        if (sub.isNotEmpty()) T(sub, 13.sp, 400, pal.m, align = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun Reaction(e: String, size: Dp) {
    val id = Imgs.rx[e]
    if (id != null) Image(painterResource(id), null, Modifier.size(size)) else T(e, (size.value * 0.8f).sp)
}

fun Modifier.noRipple(onClick: () -> Unit) = this
