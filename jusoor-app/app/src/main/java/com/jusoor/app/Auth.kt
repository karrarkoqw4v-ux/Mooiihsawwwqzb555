package com.jusoor.app

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Enter(i: Int = 0, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var s by remember { mutableStateOf(false) }
    val calm = Store.m().settings.on("reduceMotion", false) || Store.m().settings.on("reduce", false)
    LaunchedEffect(Unit) { if (!calm) delay(70L * i + 40); s = true }
    val a by animateFloatAsState(if (s) 1f else 0f, tween(if (calm) 0 else 560, easing = FastOutSlowInEasing), label = "enter")
    Box(modifier.graphicsLayer { alpha = a; translationY = (1 - a) * 44.dp.toPx() }) { content() }
}

@Composable
fun SocialRow(full: Boolean) {
    val go: (String) -> Unit = { Social.start(it.lowercase()) }
    if (full) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn("", { go("Google") }, Modifier.fillMaxWidth(), "o") { GoogleLogo(); T("المتابعة عبر Google", 15.sp, 700) }
        Btn("", { go("Facebook") }, Modifier.fillMaxWidth(), "o") { FacebookLogo(); T("المتابعة عبر Facebook", 15.sp, 700) }
    } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn("", { go("Google") }, Modifier.weight(1f), "o") { GoogleLogo(); T("Google", 15.sp, 700) }
        Btn("", { go("Facebook") }, Modifier.weight(1f), "o") { FacebookLogo(); T("Facebook", 15.sp, 700) }
    }
}

@Composable
fun Sep(text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).height(1.dp).background(pal.line)); T(text, 13.sp, 400, pal.m); Box(Modifier.weight(1f).height(1.dp).background(pal.line))
    }
}

@Composable
fun LogoMark(size: Int = 52) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.3f).dp)).background(pal.t), contentAlignment = Alignment.Center) {
        Ic("camera", (size * 0.5f).dp, pal.onBtn)
    }
}

@Composable
fun AuthScaffold(back: Boolean = true, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    AuthBackdrop {
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (back) Box(Modifier.size(40.dp).clip(CircleShape).background(pal.s1).pressScale({ Store.back() }, 0.88f), contentAlignment = Alignment.Center) { Ic("chevR", 22.dp) }
            Spacer(Modifier.weight(1f)); trailing?.invoke()
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 24.dp), content = content)
    }
    }
}

// ================= WELCOME =================
@Composable
fun WelcomeScreen() {
    val inf = rememberInfiniteTransition(label = "hero")
    val f1 by inf.animateFloat(-8f, 8f, infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f1")
    val f2 by inf.animateFloat(8f, -8f, infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f2")
    val f3 by inf.animateFloat(-6f, 10f, infiniteRepeatable(tween(4600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f3")
    var go by remember { mutableStateOf(false) }
    var keyOpen by remember { mutableStateOf(false) }
    var keyTxt by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { go = true }
    val spr = spring<Float>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
    val e1 by animateFloatAsState(if (go) 1f else 0f, spr, label = "e1")
    val e2 by animateFloatAsState(if (go) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessVeryLow), label = "e2")
    AuthBackdrop {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) { LangButton() }
        if (false) Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Spacer(Modifier.weight(1f)); Box(Modifier.size(44.dp).clip(CircleShape).background(pal.s1).border(1.dp, pal.line, CircleShape).tap { Store.toast("اللغات الأخرى قريباً") }, contentAlignment = Alignment.Center) { T("AR", 13.sp, 700, pal.m, lh = 1.1f) } }
        BoxWithConstraints(Modifier.fillMaxWidth().height(250.dp).padding(top = 10.dp)) {
            val w = maxWidth
            fun card(key: String, x: Float, y: Float, cw: Float, ch: Float, rot: Float, fl: Float, e: Float, z: Float) = @Composable {
                Photo(key, Modifier.offset(x = w * x, y = (y + fl * 1f).dp + ((1 - e) * 120).dp).size(w * cw, ch.dp).graphicsLayer { alpha = e; shadowElevation = 24f * z }
                    .rotate(rot * e).shadow(16.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).border(1.dp, pal.line, RoundedCornerShape(18.dp)))
            }
            card("s12", 0.02f, 40f, 0.34f, 150f, -8f, f1, e1, 1f)()
            card("s7", 0.64f, 40f, 0.34f, 150f, 8f, f2, e1, 1f)()
            card("s1", 0.30f, 6f, 0.40f, 200f, 0f, f3, e2, 2f)()
            Tag("✨ استكشاف", Modifier.align(Alignment.TopStart).offset(x = 2.dp, y = 10.dp + (f2 * 0.6f).dp))
            Tag("📷 بعدسة 35مم", Modifier.align(Alignment.TopEnd).offset(y = (f1 * 0.6f).dp))
            Tag("📍 بغداد، العراق", Modifier.align(Alignment.BottomStart).offset(x = 28.dp, y = (f3 * 0.5f).dp))
        }
        Spacer(Modifier.height(18.dp))
        Enter(2) { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.logo_mark), null, Modifier.size(width = 132.dp, height = 119.dp)) }
        Spacer(Modifier.height(14.dp))
        Enter(3) { AnimTitle(48) }
        Enter(4) { T("وين تنبض القصص البصرية بالحياة", 15.sp, 500, pal.m) }
        Spacer(Modifier.weight(1f).defaultMinSize(minHeight = 28.dp))
        Enter(5) { Btn("ابدأ الآن", { Store.go("signup") }, Modifier.fillMaxWidth(), "s", "arrowL") }
        Spacer(Modifier.height(10.dp))
        Enter(6) {
            Btn("", { Store.go("login") }, Modifier.fillMaxWidth(), "o") { T("عندي حساب", 16.sp, 500); T("تسجيل الدخول", 16.sp, 800, underline = true) }
        }
        Enter(7) { Sep("أو تابع باستخدام") }
        Enter(8) { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Btn("", { Social.start("facebook") }, Modifier.weight(1f), "o") { FacebookLogo(); T("Facebook", 15.sp, 700) }
            Btn("", { Social.start("google") }, Modifier.weight(1f), "o") { GoogleLogo(); T("Google", 15.sp, 700) }
        } }
        Spacer(Modifier.height(16.dp))
        Enter(9) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                T("بالمتابعة أنت توافق على ", 12.sp, 400, pal.m); T("شروط الخدمة", 12.sp, 700, underline = true); T(" و", 12.sp, 400, pal.m); T("سياسة الخصوصية", 12.sp, 700, underline = true)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    }
    if (keyOpen) androidx.compose.ui.window.Dialog({ keyOpen = false }) {
        Column(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.s1).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("ربط السيرفر", 20.sp, 800); T("الصق مفتاح Web API Key من إعدادات مشروع Firebase (Project settings → General).", 13.5.sp, 400, pal.m, lh = 1.5f)
            Field(keyTxt, { keyTxt = it }, "AIza...", ltr = true)
            Btn("حفظ وتفعيل", { if (keyTxt.trim().length > 20) { Cloud.setKey(keyTxt); Store.onCloudEnabled(); keyOpen = false; Store.toast("تم تفعيل السيرفر، سجّل حساباً جديداً") } else Store.toast("المفتاح غير صالح") }, Modifier.fillMaxWidth(), "b")
        }
    }
}

@Composable
private fun Tag(t: String, m: Modifier) {
    Box(m.shadow(6.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(pal.s1).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) { T(t, 12.sp, 600) }
}

// ================= LOGIN =================
@Composable
fun LoginScreen() {
    var u by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    fun fail(e: String) { err = e; scope.launch { repeat(3) { shake.animateTo(12f, tween(50)); shake.animateTo(-12f, tween(50)) }; shake.animateTo(0f, tween(50)) } }
    fun submit() {
        if (busy) return
        if (Cloud.enabled) { busy = true; Store.cloudLogin(u, p) { r -> busy = false; if (r != null) fail(r) }; return }
        val e = Store.login(u, p)
        if (e != null) { err = e; scope.launch { repeat(3) { shake.animateTo(12f, tween(50)); shake.animateTo(-12f, tween(50)) }; shake.animateTo(0f, tween(50)) } }
    }
    AuthBackdrop {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) { LangButton() }
        if (false) Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { T("العربية", 14.sp, 500, pal.m); Ic("chevL", 14.dp, pal.m, modifier = Modifier.graphicsLayer { rotationZ = -90f }) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(36.dp))
            Enter(0) { Column(horizontalAlignment = Alignment.CenterHorizontally) { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.logo_mark), null, Modifier.size(width = 110.dp, height = 99.dp)); Spacer(Modifier.height(8.dp)); AnimTitle(48) } }
            Spacer(Modifier.height(34.dp))
            Column(Modifier.graphicsLayer { translationX = shake.value }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Enter(1) { Field(u, { u = it; err = null }, if (Cloud.enabled) "البريد الإلكتروني أو اسم المستخدم" else "رقم الهاتف أو اسم المستخدم أو البريد", ltr = true) }
                Enter(2) { Field(p, { p = it; err = null }, "كلمة السر", password = true, ltr = true, onDone = ::submit) }
            }
            AnimatedVisibility(err != null) { T(err ?: "", 13.sp, 600, pal.red, Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(10.dp))
            Enter(3) { Row(Modifier.fillMaxWidth()) { T("هل نسيت كلمة السر؟", 13.5.sp, 600, Color(0xFF6AB6F5), modifier = Modifier.tap { Store.go("reset") }.padding(vertical = 4.dp)) } }
            Spacer(Modifier.height(14.dp))
            Enter(4) { Btn(if (busy) "جارٍ الدخول..." else "تسجيل الدخول", ::submit, Modifier.fillMaxWidth(), "b") }
            Spacer(Modifier.height(18.dp))
            Enter(5) { Sep("أو") }
            Enter(6) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Btn("", { Social.start("google") }, Modifier.weight(1f), "o") { GoogleLogo(); T("Google", 15.sp, 700) }; Btn("", { Social.start("facebook") }, Modifier.weight(1f), "o") { FacebookLogo(); T("Facebook", 15.sp, 700) } } }
            if (false) Enter(6) { Row(Modifier.tap { Social.start("facebook") }.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { FacebookLogo(22.dp); T("المتابعة بحساب فيسبوك", 15.sp, 700, Color(0xFF6AB6F5)) } }
            Spacer(Modifier.height(8.dp))
        }
        Divider()
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            T("ليس لديك حساب؟ ", 14.sp, 400, pal.m); T("إنشاء حساب جديد", 14.sp, 800, Color(0xFF6AB6F5), modifier = Modifier.tap { Store.go("signup") })
        }
    }
    }
}

// ================= SIGNUP =================
@Composable
fun SignupScreen() {
    var n by remember { mutableStateOf("") }
    var h by remember { mutableStateOf("") }
    var e by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val hl = h.trim().lowercase()
    val hState = when {
        hl.isEmpty() -> 0
        !Regex("^[a-z0-9_.]{3,20}$").matches(hl) -> 2
        Store.accounts.containsKey(hl) || PEOPLE.any { it.handle == hl } -> 3
        else -> 1
    }
    val score = listOf(p.length >= 8, p.any { it.isUpperCase() } && p.any { it.isLowerCase() }, p.any { it.isDigit() }, p.any { !it.isLetterOrDigit() }).count { it }
    AuthScaffold(trailing = { T("دخول", 14.sp, 800, underline = true, modifier = Modifier.tap { Store.go("login") }.padding(12.dp)) }) {
        Enter(0) { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { AnimTitle(54) } }
        Spacer(Modifier.height(8.dp))
        Enter(2) { T("سجّل لمشاهدة صور وفيديوهات أصدقائك.", 15.sp, 600, pal.m, Modifier.fillMaxWidth(), TextAlign.Center) }
        Spacer(Modifier.height(20.dp))
        Enter(3) { Field(n, { n = it; err = null }, "الاسم الكامل", "user") }
        Spacer(Modifier.height(10.dp))
        Enter(4) {
            Field(h, { h = it; err = null }, "اسم المستخدم", "at", ltr = true, trailing = {
                when (hState) { 1 -> T("متاح", 13.sp, 700, pal.green); 2 -> T("غير صالح", 13.sp, 700, pal.red); 3 -> T("مستخدم", 13.sp, 700, pal.red); else -> {} }
            })
        }
        Spacer(Modifier.height(10.dp))
        Enter(5) { Field(e, { e = it; err = null }, "البريد الإلكتروني", "mail", keyboard = KeyboardType.Email, ltr = true) }
        Spacer(Modifier.height(10.dp))
        Enter(6) { Field(p, { p = it; err = null }, "كلمة المرور", "lock", password = true, ltr = true) }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().tap { ok = !ok }.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val bg by animateColorAsState(if (ok) pal.t else Color.Transparent, label = "chk")
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(bg).border(1.5.dp, if (ok) pal.t else pal.m, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(visible = ok, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)), exit = scaleOut()) { Ic("check", 14.dp, pal.onBtn, sw = 3f) }
            }
            T("أوافق على شروط الخدمة وسياسة الخصوصية", 14.sp)
        }
        AnimatedVisibility(err != null) { T(err ?: "", 13.sp, 600, pal.red, Modifier.padding(bottom = 8.dp)) }
        Btn(if (busy) "جارٍ إنشاء الحساب..." else "إنشاء الحساب", {
            if (busy) return@Btn
            if (!ok) err = "وافق على الشروط أولاً" else {
                val r = Store.signup(n, h, e, p)
                if (r == "cloud") {
                    busy = true
                    Store.scope.launch {
                        if (Cloud.handleOwner(hl).let { it != null && it != Cloud.FAIL }) { busy = false; err = "اسم المستخدم مستخدم"; return@launch }
                        if (Cloud.emailExists(e.trim().lowercase()) == true) { busy = false; err = "هذا البريد مسجّل من قبل"; return@launch }
                        val m = Mail.call("send", e.trim(), "signup")
                        if (m == null) { busy = false; Store.pendingVerify = PendingVerify("signup", e.trim().lowercase(), n, h, p); Store.go("verify") }
                        else if (Mail.notConfigured(m)) { Store.toast("التحقق بالبريد غير مفعّل بعد، سيتم إنشاء الحساب مباشرة"); Store.cloudSignup(n, h, e, p) { x -> busy = false; err = x } }
                        else { busy = false; err = Mail.text(m) }
                    }
                } else err = r
            }
        }, Modifier.fillMaxWidth(), "b")
        Sep("أو سجّل عبر")
        SocialRow(false)
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.Center) {
            T("عندك حساب؟ ", 14.sp, 400, pal.m); T("تسجيل الدخول", 14.sp, 800, Color(0xFF6AB6F5), modifier = Modifier.tap { Store.go("login") })
        }
    }
}

// ================= RESET =================
@Composable
fun ResetScreen() {
    var e by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val inf = rememberInfiniteTransition(label = "lock")
    val pulse by inf.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "p")
    AuthScaffold(trailing = { T("مساعدة", 14.sp, 700, underline = true, modifier = Modifier.tap { Store.go("help") }.padding(12.dp)) }) {
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Crossfade(sent, label = "x") { s -> if (s) Box(Modifier.size(150.dp).clip(CircleShape).background(pal.s1).border(1.dp, pal.line, CircleShape), contentAlignment = Alignment.Center) { Ic("check", 64.dp, pal.green, sw = 2.6f) } else LockArt() }
        }
        T(if (sent) "تم الإرسال!" else "استعادة كلمة المرور", 26.sp, 900, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        T(if (sent) "فحصنا حسابك وأرسلنا تعليمات إعادة التعيين إلى بريدك. افحص صندوق الوارد." else "أدخل البريد المرتبط بحسابك وسنرسل لك رمز تحقق لإعادة التعيين",
            14.5.sp, 400, pal.m, Modifier.fillMaxWidth().padding(bottom = 20.dp), TextAlign.Center)
        if (!sent) {
            Field(e, { e = it; err = null }, "name@example.com", "mail", keyboard = KeyboardType.Email, ltr = true, label = "البريد الإلكتروني", clearable = true)
            AnimatedVisibility(err != null) { T(err ?: "", 13.sp, 600, pal.red, Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(14.dp))
            Btn(if (busy) "جارٍ الإرسال..." else "إرسال رمز التحقق", {
                val ok = Regex("^\\S+@\\S+\\.\\S+$").matches(e.trim()) || Store.accounts.containsKey(e.trim().lowercase())
                if (!ok) err = "اكتب بريداً صحيحاً" else if (Cloud.enabled) { busy = true; Store.scope.launch {
                    val ex = Cloud.emailExists(e.trim().lowercase())
                    if (ex == null) { busy = false; err = "تعذّر الاتصال بالإنترنت"; return@launch }
                    if (!ex) { busy = false; err = "لا يوجد حساب بهذا البريد"; return@launch }
                    val m = Mail.call("send", e.trim(), "reset"); busy = false
                    if (m == null) { Store.pendingVerify = PendingVerify("reset", e.trim().lowercase()); Store.go("verify") } else err = Mail.text(m)
                } } else sent = true
            }, Modifier.fillMaxWidth(), "p", "arrowL", pill = true)
            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.height(0.dp))
        } else Btn("العودة لتسجيل الدخول", { Store.back() }, Modifier.fillMaxWidth(), "p")
        Row(Modifier.fillMaxWidth().padding(top = 22.dp).tap { Store.back() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Ic("arrowL", 18.dp); Spacer(Modifier.width(6.dp)); T("الرجوع لتسجيل الدخول", 14.sp, 700, underline = true)
        }
    }
}

@Composable
fun LockArt() {
    val tr = rememberInfiniteTransition(label = "lk")
    val rot by tr.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "rot")
    val bob by tr.animateFloat(-4f, 4f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    androidx.compose.foundation.Canvas(Modifier.size(240.dp, 200.dp)) {
        val cx = size.width / 2; val cy = size.height / 2 + bob
        listOf(30f, -30f).forEachIndexed { i, ang ->
            withTransform({ rotate(ang + (if (i == 0) rot * 0.05f else -rot * 0.05f), androidx.compose.ui.geometry.Offset(cx, cy)) }) {
                drawOval(androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color(0x55FFFFFF), Color(0xCCFFFFFF), Color(0x33FFFFFF), Color(0xAAFFFFFF), Color(0x55FFFFFF))), androidx.compose.ui.geometry.Offset(cx - 118.dp.toPx(), cy - 46.dp.toPx()), androidx.compose.ui.geometry.Size(236.dp.toPx(), 92.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx()))
            }
        }
        val bw = 84.dp.toPx(); val bh = 74.dp.toPx(); val bx = cx - bw / 2; val by = cy - 8.dp.toPx()
        drawArc(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFE6E6EA), Color(0xFF8C8C94))), 180f, 180f, false, androidx.compose.ui.geometry.Offset(cx - 26.dp.toPx(), by - 50.dp.toPx()), androidx.compose.ui.geometry.Size(52.dp.toPx(), 80.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(13.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Butt))
        drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF2F2F5), Color(0xFF9A9AA3), Color(0xFFD0D0D6)), androidx.compose.ui.geometry.Offset(bx, by), androidx.compose.ui.geometry.Offset(bx + bw, by + bh)), androidx.compose.ui.geometry.Offset(bx, by), androidx.compose.ui.geometry.Size(bw, bh), androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()))
        drawCircle(Color(0xFF2A2A30), 8.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, by + 28.dp.toPx()))
        drawRoundRect(Color(0xFF2A2A30), androidx.compose.ui.geometry.Offset(cx - 3.5.dp.toPx(), by + 30.dp.toPx()), androidx.compose.ui.geometry.Size(7.dp.toPx(), 22.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
        withTransform({ rotate(30f, androidx.compose.ui.geometry.Offset(cx, cy)) }) {
            drawArc(Color(0x66FFFFFF), 10f, 70f, false, androidx.compose.ui.geometry.Offset(cx - 118.dp.toPx(), cy - 46.dp.toPx()), androidx.compose.ui.geometry.Size(236.dp.toPx(), 92.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx()))
        }
    }
}
