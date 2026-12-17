package com.devicecare.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devicecare.app.core.AppIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Near-black background with two soft "aurora" glows (the colour follows the current section). */
@Composable
fun Backdrop(glow: Color = C.accent, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1020), Color(0xFF04060C))))
            .drawBehind {
                val r = size.width * 1.05f
                drawCircle(
                    Brush.radialGradient(listOf(glow.copy(alpha = 0.26f), Color.Transparent), center = Offset(size.width * 0.85f, -size.width * 0.05f), radius = r),
                    radius = r, center = Offset(size.width * 0.85f, -size.width * 0.05f),
                )
                drawCircle(
                    Brush.radialGradient(listOf(C.cyan.copy(alpha = 0.10f), Color.Transparent), center = Offset(0f, size.height * 0.92f), radius = r),
                    radius = r, center = Offset(0f, size.height * 0.92f),
                )
            },
        content = content,
    )
}

/** Full-screen page with a glass back button and a title. */
@Composable
fun Page(title: String, onBack: () -> Unit, glow: Color = C.accent, content: @Composable () -> Unit) {
    BackHandler(onBack = onBack)
    Backdrop(glow) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, C.line, CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Glyph(Ic.BACK, C.text, 22.dp) }
                Spacer(Modifier.width(12.dp))
                Text(title, color = C.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

/** Frosted-glass card: translucent fill, light-catching gradient hairline. */
@Composable
fun Card(modifier: Modifier = Modifier, color: Color = C.card, border: Color = C.line, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val hairline = if (border == C.line) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.10f)))
    else Brush.linearGradient(listOf(border, border.copy(alpha = border.alpha * 0.35f)))
    val fill = if (color == C.card) Color.White.copy(alpha = 0.055f) else if (color == C.card2) Color.White.copy(alpha = 0.09f) else color.copy(alpha = 0.72f)
    Column(
        modifier.fillMaxWidth().clip(shape).background(fill)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.04f), Color.Transparent)))
            .border(1.dp, hairline, shape).padding(18.dp),
        content = content,
    )
}

@Composable
fun Chip(text: String, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 3.dp),
    ) { Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

/** Main action: gradient pill. */
@Composable
fun Primary(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.accent, onClick: () -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Box(
        modifier.height(54.dp).clip(shape).alpha(if (enabled) 1f else 0.4f)
            .background(Brush.horizontalGradient(listOf(color, lerp(color, Color.White, 0.28f))))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color(0xFF06140F), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, textAlign = TextAlign.Center) }
}

/** Secondary action: glass pill. */
@Composable
fun Ghost(text: String, modifier: Modifier = Modifier, color: Color = C.text, onClick: () -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier.height(38.dp).clip(shape).background(color.copy(alpha = 0.10f)).border(1.dp, color.copy(alpha = 0.28f), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
}

val LocalHeroColor = androidx.compose.runtime.compositionLocalOf { C.accent }

/** Main action inside a section hero: gradient in the section's own colour. */
@Composable
fun HeroButton(text: String, ink: Color, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = LocalHeroColor.current
    Box(
        modifier.height(54.dp).clip(RoundedCornerShape(18.dp)).alpha(if (enabled) 1f else 0.5f)
            .background(Brush.horizontalGradient(listOf(c, lerp(c, Color.White, 0.25f))))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color(0xFF07101A), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
}

@Composable
fun Bar(fraction: Float, color: Color = C.accent, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0.02f, 1f)).height(8.dp).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color, lerp(color, Color.White, 0.3f)))),
        )
    }
}

@Composable
fun Dim(text: String, modifier: Modifier = Modifier) =
    Text(text, color = C.dim, fontSize = 13.sp, modifier = modifier, lineHeight = 19.sp)

@Composable
fun H(text: String, modifier: Modifier = Modifier) =
    Text(text, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = modifier)

@Composable
fun Gap(h: Dp = 10.dp) = Spacer(Modifier.height(h))

@Composable
fun Labeled(label: String, value: String, valueColor: Color = C.text) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.dim, fontSize = 14.sp)
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** The real launcher icon of an installed app. */
@Composable
fun AppIcon(pkg: String, size: Dp = 44.dp) {
    val ctx = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) { AppIcons.load(ctx, pkg) }
    }
    val shape = RoundedCornerShape(size / 4.2f)
    val ic = icon
    if (ic != null) Image(ic, null, Modifier.size(size).clip(shape))
    else Box(Modifier.size(size).clip(shape).background(C.card2))
}

/** iOS-settings style icon: white line glyph on a coloured squircle. */
@Composable
fun IosBadge(ic: Ic, color: Color, size: Dp = 40.dp) {
    val shape = RoundedCornerShape(size * 0.27f)
    Box(
        Modifier.size(size).clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.16f), color)))
            .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center,
    ) { Glyph(ic, Color.White, size * 0.58f, 1.9f) }
}

@Composable
fun IconBadge(sec: Sec, size: Dp = 52.dp) = IosBadge(sec.ic, sec.a, size)

/** Section header: dark glass panel, coloured glow orb, gradient icon badge. */
@Composable
fun SectionHero(sec: Sec, text: String, content: @Composable ColumnScope.() -> Unit = {}) {
    val shape = RoundedCornerShape(30.dp)
    androidx.compose.runtime.CompositionLocalProvider(LocalHeroColor provides sec.a) {
        Box(
            Modifier.fillMaxWidth().clip(shape)
                .background(Color.White.copy(alpha = 0.05f))
                .drawBehind {
                    drawCircle(Brush.radialGradient(listOf(sec.a.copy(alpha = 0.42f), Color.Transparent), center = Offset(size.width * 0.9f, 0f), radius = size.width * 0.75f), radius = size.width * 0.75f, center = Offset(size.width * 0.9f, 0f))
                    drawCircle(Brush.radialGradient(listOf(sec.b.copy(alpha = 0.18f), Color.Transparent), center = Offset(0f, size.height), radius = size.width * 0.6f), radius = size.width * 0.6f, center = Offset(0f, size.height))
                }
                .border(1.dp, Brush.linearGradient(listOf(sec.a.copy(alpha = 0.55f), Color.White.copy(alpha = 0.05f), sec.b.copy(alpha = 0.25f))), shape),
        ) {
            Box(Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 4.dp).alpha(0.06f)) { Glyph(sec.ic, Color.White, 170.dp, 1.2f) }
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(sec, 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(sec.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp, modifier = Modifier.weight(1f))
                }
                Gap(12.dp)
                Text(text, color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, lineHeight = 22.sp)
                content()
            }
        }
    }
}

/** Animated circular gauge with a number in the middle. */
@Composable
fun ScoreRing(score: Int, color: Color, size: Dp = 128.dp, label: String = "") {
    val sweep by animateFloatAsState(score / 100f, tween(900), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.minDimension * 0.095f
            val inset = w / 2
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(Color.White.copy(alpha = 0.08f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            drawArc(
                Brush.sweepGradient(listOf(lerp(color, Color.White, 0.35f), color, lerp(color, Color.White, 0.35f))),
                -90f, 360f * sweep, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", color = C.text, fontSize = (size.value * 0.31f).sp, fontWeight = FontWeight.Black)
            if (label.isNotEmpty()) Text(label, color = C.dim, fontSize = 11.sp)
        }
    }
}

/** Small ring gauge with a label underneath. */
@Composable
fun Gauge(fraction: Float, valueText: String, label: String, color: Color, size: Dp = 78.dp) {
    val sweep by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800), label = "gauge")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size)) {
                val w = this.size.minDimension * 0.12f
                val arcSize = Size(this.size.width - w, this.size.height - w)
                drawArc(Color.White.copy(alpha = 0.08f), 0f, 360f, false, Offset(w / 2, w / 2), arcSize, style = Stroke(w))
                drawArc(color, -90f, 360f * sweep, false, Offset(w / 2, w / 2), arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
            Text(valueText, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
        Gap(4.dp)
        Text(label, color = C.dim, fontSize = 12.sp)
    }
}

/** Big progress ring used while a scan is running. */
@Composable
fun ScanRing(progress: Float, title: String, sub: String, color: Color) {
    Card(border = color.copy(alpha = 0.35f)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ScoreRing((progress * 100).toInt().coerceIn(0, 100), color, 104.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                H(title)
                Gap(2.dp)
                Dim(sub)
            }
        }
    }
}

/** Green dot that breathes, used for "active". */
@Composable
fun PulseDot(color: Color = C.ok) {
    val t = rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Box(Modifier.size(14.dp).alpha(a).clip(CircleShape).background(color))
}
