package com.gramly.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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

val instaBrush = Brush.linearGradient(listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976), Color(0xFF962FBF), Color(0xFF4F5BD5)))

@Composable
fun GradientArt(seed: Int, modifier: Modifier = Modifier, animated: Boolean = false) {
    val pair = palette[Math.floorMod(seed, palette.size)]
    val shift = if (animated && !isDebuggable()) {
        val t = rememberInfiniteTransition(label = "art")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse), label = "shift").value
    } else 0f
    Canvas(modifier) {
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
    val withRing = if (ring) base.border(2.dp, if (viewed) androidx.compose.ui.graphics.SolidColor(Color(0xFF9A9A9A)) else instaBrush, CircleShape).padding(pad) else base
    val click = if (onClick != null) withRing.clip(CircleShape).clickable { onClick() } else withRing
    Box(click.clip(CircleShape), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else {
            GradientArt(user.seed, Modifier.fillMaxSize())
            Text(user.fullName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
        }
    }
}

@Composable
fun Wordmark(size: Int = 30, modifier: Modifier = Modifier) {
    Text(
        "Gramly", modifier = modifier,
        style = TextStyle(
            brush = instaBrush, fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic, fontSize = size.sp,
        ),
    )
}

@Composable
fun AppField(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true,
) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, modifier = modifier.fillMaxWidth(),
        singleLine = singleLine, shape = RoundedCornerShape(12.dp),
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
        trailingIcon = if (password) {
            { IconButton({ show = !show }) { Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null) } }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, loading: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled && !loading, modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Blue, disabledContainerColor = Blue.copy(alpha = 0.4f), disabledContentColor = Color.White),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        else Text(text, fontWeight = FontWeight.SemiBold)
    }
}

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

@Composable
fun <T> vmData(vm: AppVM, vararg keys: Any?, load: suspend () -> T): State<T?> =
    produceState<T?>(null, vm.version, keys.toList()) { value = withContext(Dispatchers.IO) { load() } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } else Spacer(Modifier.width(12.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

@Composable
fun FollowButton(following: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (following) OutlinedButton(onClick, modifier.height(34.dp), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) { Text("تتابعه", fontSize = 13.sp) }
    else Button(onClick, modifier.height(34.dp), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 16.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("متابعة", fontSize = 13.sp, color = Color.White) }
}

@Composable
fun isDebuggable(): Boolean {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return remember { (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0 }
}
