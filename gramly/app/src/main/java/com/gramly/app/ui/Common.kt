package com.gramly.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramly.app.data.Media
import com.gramly.app.data.PostView
import com.gramly.app.data.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Random

private val palette = listOf(
    0xFF833AB4 to 0xFFFD1D1D, 0xFF0F2027 to 0xFF2C5364, 0xFFF09819 to 0xFFEDDE5D, 0xFF11998E to 0xFF38EF7D,
    0xFFEE0979 to 0xFFFF6A00, 0xFF4776E6 to 0xFF8E54E9, 0xFF134E5E to 0xFF71B280, 0xFFDA22FF to 0xFF9733EE,
    0xFFFF512F to 0xFFDD2476, 0xFF1D976C to 0xFF93F9B9, 0xFF283048 to 0xFF859398, 0xFFC33764 to 0xFF1D2671,
)

@Composable
fun isDebuggable(): Boolean {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return remember { (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0 }
}

@Composable
fun GradientArt(seed: Int, modifier: Modifier = Modifier, animated: Boolean = false) {
    val pair = palette[Math.floorMod(seed, palette.size)]
    val shift = if (animated && !isDebuggable()) {
        val t = rememberInfiniteTransition(label = "art")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse), label = "shift").value
    } else 0f
    Canvas(modifier.clipToBounds()) {
        drawRect(
            Brush.linearGradient(
                listOf(Color(pair.first), Color(pair.second)),
                start = Offset(size.width * shift * 0.6f, 0f),
                end = Offset(size.width * (1f - shift * 0.4f), size.height),
            )
        )
        val r = Random(seed.toLong() * 31 + 7)
        repeat(6) {
            drawCircle(
                Color.White.copy(alpha = 0.06f + r.nextFloat() * 0.12f),
                radius = size.minDimension * (0.12f + r.nextFloat() * 0.35f),
                center = Offset(r.nextFloat() * size.width + shift * 40f, r.nextFloat() * size.height),
            )
        }
    }
}

@Composable
fun rememberBitmap(path: String?): ImageBitmap? {
    val s = produceState<ImageBitmap?>(null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) { Media.load(path) }
    }
    return s.value
}

@Composable
fun PostImage(p: PostView, modifier: Modifier = Modifier, animated: Boolean = false) {
    val bmp = rememberBitmap(p.post.image)
    if (bmp != null) Image(bmp, null, modifier, contentScale = ContentScale.Crop)
    else GradientArt(p.post.seed, modifier, animated)
}

@Composable
fun Avatar(user: User, size: Dp, modifier: Modifier = Modifier, ring: Boolean = false, viewed: Boolean = false, onClick: (() -> Unit)? = null) {
    val bmp = rememberBitmap(user.avatar)
    val pad = if (ring) 3.dp else 0.dp
    val base = modifier.size(size)
    val withRing = if (ring) base.border(2.dp, if (viewed) androidx.compose.ui.graphics.SolidColor(Color(0xFF55555F)) else accentBrush, CircleShape).padding(pad) else base
    val click = if (onClick != null) withRing.clip(CircleShape).clickable { onClick() } else withRing
    Box(click.clip(CircleShape), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else {
            GradientArt(user.seed, Modifier.fillMaxSize())
            Text(user.fullName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
        }
    }
}

/** Brand mark: a rounded square with a "V", drawn in the accent gradient (not any third-party logo). */
@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.07f
        val brush = Brush.linearGradient(listOf(Accent2, Color(0xFF7A1FD6)), start = Offset(0f, 0f), end = Offset(s, s))
        drawRoundRect(Accent.copy(alpha = 0.22f), Offset(sw / 2, sw / 2), Size(s - sw, s - sw), CornerRadius(s * 0.28f), style = Stroke(sw * 2.6f))
        drawRoundRect(brush, Offset(sw / 2, sw / 2), Size(s - sw, s - sw), CornerRadius(s * 0.28f), style = Stroke(sw))
        val v = Path().apply {
            moveTo(s * 0.3f, s * 0.34f); lineTo(s * 0.5f, s * 0.68f); lineTo(s * 0.7f, s * 0.34f)
        }
        drawPath(v, brush, style = Stroke(sw * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun Wordmark(size: Int = 28, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            append("karii ")
            withStyle(SpanStyle(brush = accentBrush)) { append("Voi") }
        },
        modifier = modifier, fontSize = size.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
    )
}

@Composable
fun AppField(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, icon: ImageVector? = null,
    password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, minLines: Int = 1,
) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onChange, placeholder = { Text(hint, color = Muted, fontSize = 14.sp) },
        modifier = modifier.fillMaxWidth(), singleLine = singleLine, minLines = minLines, shape = RoundedCornerShape(14.dp),
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
        leadingIcon = if (icon != null) ({ Icon(icon, null, tint = Muted) }) else null,
        trailingIcon = if (password) {
            { IconButton({ show = !show }) { Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null, tint = Muted) } }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = FieldBg, focusedContainerColor = FieldBg,
            unfocusedBorderColor = FieldStroke, focusedBorderColor = Accent,
        ),
    )
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, loading: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val on = enabled && !loading
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().height(54.dp)
            .then(if (on) Modifier.shadow(10.dp, shape, ambientColor = Accent, spotColor = Accent) else Modifier)
            .clip(shape)
            .background(if (on) accentBrush else Brush.horizontalGradient(listOf(FieldBg, FieldBg)))
            .border(1.5.dp, if (on) Color(0x40FFFFFF) else FieldStroke, shape)
            .clickable(enabled = on, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        else Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (on) Color.White else Muted)
    }
}

@Composable
fun OutlineButton(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val c = if (color == Color.Unspecified) MaterialTheme.colorScheme.onBackground else color
    Box(
        modifier.height(50.dp).clip(shape).background(FieldBg).border(1.5.dp, if (color == Color.Unspecified) Accent.copy(alpha = 0.7f) else color.copy(alpha = 0.8f), shape).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c) }
}

@Composable
fun SmallButton(text: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.height(38.dp).clip(shape)
            .then(if (filled) Modifier.background(accentBrush).border(1.dp, Color(0x40FFFFFF), shape) else Modifier.background(FieldBg).border(1.5.dp, Accent.copy(alpha = 0.7f), shape))
            .clickable { onClick() }.padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (filled) Color.White else MaterialTheme.colorScheme.onBackground) }
}

@Composable
fun TopIcon(icon: ImageVector, desc: String, modifier: Modifier = Modifier, tint: Color = Color.Unspecified, onClick: () -> Unit) {
    Box(
        modifier.size(44.dp).clip(CircleShape).background(FieldBg).border(1.dp, FieldStroke, CircleShape).clickable { onClick() }.semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onBackground else tint, modifier = Modifier.size(24.dp))
    }
}

/** Title bar: actions on the start side, centred title, back chevron on the end side (as in the design). */
@Composable
fun ScreenBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.widthIn(min = 42.dp), content = actions)
        Text(title, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Box(Modifier.widthIn(min = 42.dp)) {
            if (onBack != null) TopIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "رجوع", onClick = onBack)
        }
    }
}

@Composable
fun <T> vmData(vm: AppVM, vararg keys: Any?, load: suspend () -> T): State<T?> =
    produceState<T?>(null, vm.version, keys.toList()) { value = withContext(Dispatchers.IO) { load() } }

fun ago(ts: Long): String {
    val s = (System.currentTimeMillis() - ts) / 1000
    return when {
        s < 60 -> "الآن"
        s < 3600 -> "منذ ${s / 60} د"
        s < 86400 -> "منذ ${s / 3600} س"
        s < 604800 -> "منذ ${s / 86400} ي"
        else -> "منذ ${s / 604800} أ"
    }
}

fun compact(n: Int): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000f)
    n >= 10_000 -> "${n / 1000}K"
    n >= 1000 -> "%.1fK".format(n / 1000f)
    else -> n.toString()
}
