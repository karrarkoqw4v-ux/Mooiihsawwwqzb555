package com.tawasol.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Mode { OPTIONS, LOGIN, SIGNUP }

private val tileSet = listOf(
    Triple(Color(0xFFFF6A88), Color(0xFFFF99AC), 230), Triple(Color(0xFF6A8BFF), Color(0xFF99B4FF), 300),
    Triple(Color(0xFFFFB36A), Color(0xFFFFD09C), 250), Triple(Color(0xFF6AFFC4), Color(0xFF9CFFDC), 280),
    Triple(Color(0xFFC46AFF), Color(0xFFDC9CFF), 240), Triple(Color(0xFF6AD7FF), Color(0xFF9CE6FF), 290),
)

@Composable
private fun TileColumn(modifier: Modifier, seconds: Int, reverse: Boolean, startOffsetDp: Int) {
    val density = LocalDensity.current
    val setPx = with(density) { (tileSet.sumOf { it.third } + 10 * tileSet.size).dp.toPx() }
    val t by rememberInfiniteTransition(label = "tiles").animateFloat(
        0f, 1f, infiniteRepeatable(tween(seconds * 1000, easing = LinearEasing), RepeatMode.Restart), label = "t"
    )
    Box(modifier.fillMaxHeight().clip(RoundedCornerShape(0.dp))) {
        Column(
            Modifier.wrapContentHeight(Alignment.Top, unbounded = true).fillMaxWidth().graphicsLayer {
                val p = if (reverse) (1f - t) else t
                translationY = -p * setPx + with(density) { startOffsetDp.dp.toPx() }
            },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(3) { tileSet.forEach { (a, b, h) -> Box(Modifier.fillMaxWidth().height(h.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(a, b)))) } }
        }
    }
}

@Composable
private fun MethodButton(label: String, primary: Boolean, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier.pressable(onClick = onClick).fillMaxWidth().height(56.dp)
            .then(if (primary) Modifier.primaryFill(shape) else Modifier.glass(shape, dark = true)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.align(Alignment.CenterStart).padding(start = 20.dp)) { icon() }
        Text(label, color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 54.dp), textAlign = TextAlign.Center)
    }
}

@Composable
internal fun FormRow(label: String, value: String, onChange: (String) -> Unit, placeholder: String, password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, last: Boolean = false) {
    var shown by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = Color(0xFF111111), modifier = Modifier.width(100.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, fontFamily = Plex, fontSize = 17.sp, color = C.Hint)
            BasicTextField(
                value, onChange, singleLine = true,
                textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Color(0xFF111111)),
                cursorBrush = SolidColor(C.Blue),
                visualTransformation = if (password && !shown) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (password) Text(if (shown) "إخفاء" else "إظهار", color = C.Link, fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.pressable { shown = !shown })
    }
    if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Sep))
}

@Composable
fun WelcomeScreen(onAuthed: () -> Unit, onForgot: () -> Unit = {}) {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(Mode.OPTIONS) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var notReady by remember { mutableStateOf<String?>(null) }

    fun goBack() {
        error = null
        mode = Mode.OPTIONS
    }
    BackHandler(enabled = mode != Mode.OPTIONS) { goBack() }

    val inForm = mode != Mode.OPTIONS

    Box(Modifier.fillMaxSize().background(C.Dark)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TileColumn(Modifier.weight(1f), 12, false, 0)
            TileColumn(Modifier.weight(1f), 16, true, -200)
            TileColumn(Modifier.weight(1f), 14, false, 0)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x400B0B10), 0.52f to Color(0xE00B0B10), 0.8f to C.Dark)))

        Column(Modifier.fillMaxSize().imePadding()) {
            Column(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().padding(top = 90.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("سجّل في تواصل", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 34.sp)
                Text("أنشئ حساباً وشاهد وشارك ما تحب", color = Color(0xFFCCCCCC), fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                AnimatedVisibility(mode == Mode.LOGIN || mode == Mode.SIGNUP, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) {
                            if (mode == Mode.SIGNUP) FormRow("المستخدم", username, { username = it }, "اسم المستخدم")
                            FormRow("البريد", email, { email = it }, "name@example.com", keyboard = KeyboardType.Email)
                            FormRow("كلمة السر", pass, { pass = it }, "••••••••", password = true, last = mode == Mode.LOGIN)
                            if (mode == Mode.SIGNUP) FormRow("التأكيد", pass2, { pass2 = it }, "أعد كتابة كلمة السر", password = true, last = true)
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (mode == Mode.SIGNUP) "عندي حساب" else "نسيت كلمة السر؟", color = C.LinkDark, fontFamily = Plex, fontSize = 15.sp,
                                modifier = Modifier.pressable { error = null; if (mode == Mode.SIGNUP) mode = Mode.LOGIN else { onForgot() } })
                            if (mode == Mode.LOGIN) Text("إنشاء حساب جديد", color = C.LinkDark, fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.pressable { mode = Mode.SIGNUP; error = null })
                        }
                    }
                }
                error?.let { Text(it, color = Color(0xFFFF8A80), fontFamily = Plex, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) }
                run {
                    MethodButton(
                        when (mode) {
                            Mode.OPTIONS -> "المتابعة بالبريد الإلكتروني"; Mode.LOGIN -> "دخول"; Mode.SIGNUP -> "إنشاء الحساب"
                        },
                        primary = true,
                        icon = { Icon(Icons.Outlined.Email, null, tint = Color.White) },
                    ) {
                        when (mode) {
                            Mode.OPTIONS -> mode = Mode.LOGIN
                            Mode.LOGIN -> UserStore.logIn(ctx, email, pass).let { error = it; if (it == null) onAuthed() }
                            Mode.SIGNUP -> UserStore.signUp(ctx, username, email, pass, pass2).let { error = it; if (it == null) onAuthed() }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                AnimatedVisibility(!inForm, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MethodButton("المتابعة عبر Google", false, { GoogleLogo() }) { notReady = "Google" }
                        MethodButton("المتابعة عبر فيسبوك", false, { FacebookLogo() }) { notReady = "فيسبوك" }
                    }
                }
                AnimatedVisibility(inForm, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Box(Modifier.pressable { goBack() }.fillMaxWidth().height(56.dp).glass(RoundedCornerShape(28.dp), true), contentAlignment = Alignment.Center) {
                        Text("‹ خيارات الدخول الأخرى", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                    }
                }
                Text("بالمتابعة أنت توافق على الشروط وسياسة الخصوصية", color = Color.White.copy(alpha = .65f), fontFamily = Plex, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp))
            }
            Box(Modifier.fillMaxWidth().background(Color(0x14FFFFFF)).border(1.dp, Color(0x33FFFFFF)).navigationBarsPadding().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                Row {
                    Text("عندك حساب؟ ", color = Color(0xFFDDDDDD), fontFamily = Plex, fontSize = 16.sp)
                    Text("سجّل دخولك", color = C.LinkDark, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.pressable { mode = Mode.LOGIN; error = null })
                }
            }
        }
    }

    notReady?.let { name ->
        AlertDialog(
            onDismissRequest = { notReady = null },
            confirmButton = { TextButton({ notReady = null }) { Text("حسناً", fontFamily = Plex) } },
            title = { Text("الدخول عبر $name غير مفعّل", fontFamily = Plex) },
            text = { Text("يحتاج ربط التطبيق بحساب مطوّر عند $name وسيرفر للحسابات، وهذا غير موجود في هذه النسخة. استخدم البريد الإلكتروني.", fontFamily = Plex) },
        )
    }
}
