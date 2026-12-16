package com.matjari.app

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun googleLogin(st: AppState, scope: CoroutineScope, ctx: Context) {
    if (st.busy) return
    if (!st.cfg.googleReady) { st.error = "تسجيل جوجل غير مفعّل في هذه النسخة."; return }
    st.busy = true; st.error = ""
    scope.launch {
        try { Auth.google(st.cfg, ctx)?.let { st.login(it); st.reset(if (it.isNew) "gsetup" else "home") } }
        catch (e: Exception) { st.error = e.message ?: "خطأ غير معروف" } finally { st.busy = false }
    }
}

// ---------------- الترحيب ----------------
@Composable
fun WelcomeScreen(st: AppState) {
    val scope = rememberCoroutineScope(); val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(if (D.fam == 2 || D.fam == 3) 24.dp else 52.dp)); Appear(0) { Column(Modifier.then(if (D.fam == 1 || D.fam == 4 || D.fam == 5) Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(C.Banner).padding(vertical = 18.dp) else Modifier), horizontalAlignment = Alignment.CenterHorizontally) { AppLogo(160.dp); Spacer(Modifier.height(4.dp))
        T(st.cs("welcomeTitle").ifEmpty { "متجري" }, 52, bold = true); Spacer(Modifier.height(8.dp))
        T(st.cs("welcomeSub").ifEmpty { "منصة بيع وشراء الحسابات والخدمات\nوالمنتجات بكل آمان وسهولة" }, 16, C.Sub, align = TextAlign.Center) } }
        Spacer(Modifier.height(24.dp))
        Appear(250) { Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            listOf("store" to "متجر متكامل", "bolt" to "شراء سريع", "shield" to "معاملات آمنة").forEach { (ic, l) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(56.dp).card(16.dp), Alignment.Center) { Ico(ic, iconColor(ic), 28.dp) }; T(l, 13, modifier = Modifier.padding(top = 8.dp)) }
            }
        } }
        Spacer(Modifier.height(52.dp))
        LastLoginCard(st)
        Appear(450) { Column { PrimaryBtn("إنشاء حساب") { st.authMode = "signup"; st.error = ""; st.go("signup") }
        Spacer(Modifier.height(12.dp))
        PrimaryBtn("تسجيل الدخول", outline = true) { st.authMode = "login"; st.error = ""; st.go("login") } } }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(C.Line)); T("أو المتابعة عبر", 13, C.Muted, modifier = Modifier.padding(horizontal = 10.dp)); Box(Modifier.weight(1f).height(1.dp).background(C.Line))
        }
        GoogleButton(busy = st.busy) { googleLogin(st, scope, ctx) }
        if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp), align = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------- تسجيل / إنشاء حساب ----------------
@Composable
fun AuthScreen(st: AppState) {
    val scope = rememberCoroutineScope(); val ctx = LocalContext.current
    val signup = st.screen == "signup"
    var user by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }; var pass2 by remember { mutableStateOf("") }
    var avail by remember { mutableIntStateOf(0) }   // 0 غير معروف، 1 متاح، 2 مأخوذ، 3 جاري الفحص
    LaunchedEffect(user, signup) {
        avail = 0
        if (signup && Auth.validUsername(user)) { avail = 3; delay(350); avail = try { if (Auth.usernameFree(user)) 1 else 2 } catch (e: Exception) { 0 } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        val title = if (signup) "إنشاء حساب" else "تسجيل الدخول"
        val sub = if (signup) "انضم لمتجري وابدأ التسوق بأمان" else "أهلاً بعودتك، سجّل دخولك للمتابعة"
        when (D.fam) {
            1 -> { Header(title, { st.back() }); Appear(0) { Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(28.dp)).background(C.Banner).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) { AppLogo(84.dp); T(title, 26, Color.White, true); T(sub, 13, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 4.dp), align = TextAlign.Center) } } }
            2 -> { Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), Arrangement.End) { IconBtn("backl", onClick = { st.back() }) }; Appear(0) { Column(Modifier.padding(bottom = 18.dp)) { Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.Btn)); T(title, 32, bold = true, modifier = Modifier.padding(top = 10.dp)); T(sub, 14, C.Muted, modifier = Modifier.padding(top = 4.dp)) } } }
            3 -> { Header(title, { st.back() }); Appear(0) { Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp, bottom = 12.dp)) { AppLogo(84.dp) } } }
            4 -> { Header(title, { st.back() }); Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(99.dp).padding(5.dp)) { listOf("login" to "دخول", "signup" to "إنشاء حساب").forEach { (k, l) -> val on = (if (signup) "signup" else "login") == k; Box(Modifier.weight(1f).clip(RoundedCornerShape(99.dp)).then(if (on) Modifier.background(C.Btn) else Modifier).click { st.error = ""; st.screen = k }.padding(vertical = 11.dp), Alignment.Center) { T(l, 14, if (on) Color.White else C.Muted, true) } } } }
            5 -> { Header(title, { st.back() }); Appear(0) { Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { AppLogo(124.dp); T(if (signup) "ابدأ رحلتك" else "أهلاً بعودتك", 30, bold = true); T(sub, 13, C.Muted, modifier = Modifier.padding(top = 4.dp), align = TextAlign.Center) } } }
            else -> { Row(Modifier.fillMaxWidth(), Arrangement.End) { IconBtn("backl", onClick = { st.back() }) }
                Appear(0) { Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) { AppLogo(84.dp); T(if (signup) "إنشاء حساب" else "أهلاً بعودتك", 28, bold = true, modifier = Modifier.padding(top = 14.dp)); T(sub, 13, C.Muted, modifier = Modifier.padding(top = 4.dp), align = androidx.compose.ui.text.style.TextAlign.Center) } } }
        }
        Column(if (D.fam == 1 || D.fam == 3 || D.fam == 4) Modifier.fillMaxWidth().card(24.dp).padding(16.dp) else Modifier) {
        Appear(120) { Column { SectionLabel("اسم المستخدم", 6); Field(user, "مثال: ahmed_92") { user = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(20) }
        if (signup) when (avail) {
            1 -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ico("check", C.Ok, 16.dp, 3f); Spacer(Modifier.width(6.dp)); T("اسم المستخدم متاح", 12, C.Ok, true) }
            2 -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ico("close", C.Danger, 16.dp, 3f); Spacer(Modifier.width(6.dp)); T("اسم المستخدم مأخوذ، اختر اسماً آخر", 12, C.Danger, true) }
            3 -> T("جاري التحقق من الاسم...", 12, C.Muted, modifier = Modifier.padding(top = 6.dp))
            else -> {}
        }
        } }
        Appear(260) { Column { SectionLabel("كلمة المرور"); Field(pass, "••••••", true, KeyboardType.Password) { pass = it }
        if (signup) { SectionLabel("تأكيد كلمة المرور"); Field(pass2, "أعد كتابة كلمة المرور", true, KeyboardType.Password) { pass2 = it } } } }
        if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(18.dp))
        PrimaryBtn(if (st.busy) "جاري المعالجة..." else if (signup) "إنشاء الحساب" else "دخول", loading = st.busy) {
            if (st.busy) return@PrimaryBtn
            if (!Auth.validUsername(user)) { st.error = "اسم المستخدم 3-20 حرفاً إنجليزياً أو أرقاماً أو _ ."; return@PrimaryBtn }
            if (pass.length < 6 && !Auth.isAdminName(user)) { st.error = "كلمة المرور 6 أحرف على الأقل"; return@PrimaryBtn }
            if (signup && pass != pass2) { st.error = "كلمتا المرور غير متطابقتين"; return@PrimaryBtn }
            if (signup && avail == 2) { st.error = "اسم المستخدم مأخوذ، اختر اسماً آخر"; return@PrimaryBtn }
            st.busy = true; st.error = ""
            scope.launch {
                try {
                    if (signup) { st.login(Auth.signUp(st.cfg, ctx, user, pass)); st.editImages = false; st.reset("email") }
                    else { st.login(Auth.signIn(st.cfg, ctx, user, pass)); st.reset("home") }
                } catch (e: Exception) { st.error = e.message ?: "خطأ" } finally { st.busy = false }
            }
        }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(C.Line)); T("أو", 13, C.Muted, modifier = Modifier.padding(horizontal = 10.dp)); Box(Modifier.weight(1f).height(1.dp).background(C.Line))
        }
        GoogleButton(busy = st.busy) { googleLogin(st, scope, ctx) }
        T(if (signup) "عندك حساب؟ تسجيل الدخول" else "ما عندك حساب؟ إنشاء حساب", 14, C.PSoft, true,
            Modifier.fillMaxWidth().padding(top = 20.dp).click { st.error = ""; st.screen = if (signup) "login" else "signup" }, align = TextAlign.Center)
    }
}

// ---------------- تعيين الصورة والخلفية ----------------
@Composable
fun SetupScreen(st: AppState) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val u = st.user ?: return
    var avatar by remember { mutableStateOf(u.avatar) }; var cover by remember { mutableStateOf(u.cover) }; var err by remember { mutableStateOf("") }
    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) scope.launch { runCatching { imageToBase64(ctx, uri, 360, true) }.onSuccess { avatar = it }.onFailure { err = "تعذّر قراءة الصورة" } } }
    val pickC = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) scope.launch { runCatching { imageToBase64(ctx, uri, 900, false) }.onSuccess { cover = it }.onFailure { err = "تعذّر قراءة الصورة" } } }
    val img = ActivityResultContracts.PickVisualMedia.ImageOnly
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (st.editImages) Header("تعديل الصورة والخلفية", { st.back() }) else SkipBar { st.reset("home") }
        if (!st.editImages) Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Ico("check", C.Ok, 28.dp, 3f); Spacer(Modifier.width(8.dp)); T("صورة حسابك", 24, bold = true) }
        T("يمكنك تعيين صورة حسابك وخلفية صفحتك الآن، أو تخطي والإضافة لاحقاً.", 14, C.Sub, modifier = Modifier.padding(bottom = 18.dp), align = TextAlign.Center)
        val cb = remember(cover) { if (cover.isNotEmpty()) base64ToBitmap(cover)?.asImageBitmap() else null }
        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(C.P, C.P2))).click { pickC.launch(PickVisualMediaRequest(img)) }, Alignment.Center) {
            if (cb != null) Image(cb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Row(Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(99.dp)).background(Color.Black.copy(alpha = .45f)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ico("image", Color.White, 16.dp); Spacer(Modifier.width(6.dp)); T("تغيير الخلفية", 12, Color.White) }
        }
        Box(Modifier.offset(y = (-48).dp).click { pickA.launch(PickVisualMediaRequest(img)) }) {
            Avatar(avatar, u.name, 100.dp)
            Box(Modifier.align(Alignment.BottomEnd).size(32.dp).clip(CircleShape).background(C.P).border(2.dp, C.Bg, CircleShape), Alignment.Center) { Ico("plus", Color.White, 18.dp, 2.2f) }
        }
        T(u.name, 20, bold = true, modifier = Modifier.offset(y = (-38).dp)); T("\u202A@" + u.username + "\u202C", 13, C.Muted, modifier = Modifier.offset(y = (-36).dp))
        if (err.isNotEmpty()) T(err, 13, C.Danger)
        Spacer(Modifier.height(8.dp))
        PrimaryBtn(if (st.busy) "جاري الحفظ..." else "حفظ ومتابعة", loading = st.busy) {
            if (st.busy) return@PrimaryBtn
            st.busy = true
            scope.launch {
                val nu = u.copy(avatar = avatar, cover = cover)
                runCatching { Db.patch("users/${u.uid}", org.json.JSONObject().put("avatar", avatar).put("cover", cover)) }.onFailure { err = it.message ?: "تعذّر الحفظ" }
                st.updateUser(nu); st.busy = false
                if (st.editImages) { st.editImages = false; st.back() } else st.reset("home")
            }
        }
    }
}

// ---------------- إضافة بريد (اختياري) ----------------
@Composable
fun EmailScreen(st: AppState) {
    val u = st.user ?: return; var email by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SkipBar { st.reset("setup") }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(96.dp).clip(CircleShape).background(iconColor("mail").copy(alpha = .18f)), Alignment.Center) { Ico("mail", iconColor("mail"), 54.dp) }
        T("أهلاً ${u.name}، تم إنشاء حسابك", 20, bold = true, modifier = Modifier.padding(top = 20.dp), align = TextAlign.Center)
        T("يمكنك إضافة بريدك الإلكتروني لاستعادة حسابك والتواصل معك، أو تخطي هذه الخطوة والإضافة لاحقاً من الإعدادات.", 14, C.Sub, modifier = Modifier.padding(vertical = 14.dp), align = TextAlign.Center)
        Field(email, "name@example.com", kb = KeyboardType.Email) { email = it.trim() }
        if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(18.dp))
        PrimaryBtn("حفظ ومتابعة") {
            if (!Auth.validEmail(email)) { st.error = "أدخل بريداً إلكترونياً صحيحاً أو اضغط تخطي"; return@PrimaryBtn }
            st.error = ""; st.saveProfile(u.name, email); st.reset("setup")
        }
    }
}


// ---------------- إكمال حساب جوجل الجديد ----------------
@Composable
fun GoogleSetupScreen(st: AppState) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val u = st.user ?: return
    var avatar by remember { mutableStateOf(u.avatar) }; var name by remember { mutableStateOf(u.name) }; var uname by remember { mutableStateOf(u.username) }
    var free by remember { mutableStateOf<Boolean?>(true) }; var err by remember { mutableStateOf("") }; var welcome by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) scope.launch { runCatching { imageToBase64(ctx, uri, 360, true) }.onSuccess { avatar = it }.onFailure { err = "تعذّر قراءة الصورة" } } }
    LaunchedEffect(uname) {
        if (uname.equals(u.username, true)) { free = true; return@LaunchedEffect }
        free = null; if (!Auth.validUsername(uname)) { free = false; return@LaunchedEffect }
        delay(400); free = runCatching { Auth.usernameFree(uname) }.getOrDefault(true)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(30.dp))
        Appear(0) { T("أكمل حسابك", 26, bold = true, align = TextAlign.Center) }
        T("هذه بيانات حساب جوجل، تقدر تعدّلها قبل الدخول", 14, C.Sub, modifier = Modifier.padding(top = 6.dp, bottom = 22.dp), align = TextAlign.Center)
        Appear(150) { Box(Modifier.click { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Avatar(avatar, name, 120.dp)
            Box(Modifier.align(Alignment.BottomEnd).size(36.dp).clip(CircleShape).background(C.P).border(2.dp, C.Bg, CircleShape), Alignment.Center) { Ico("edit", Color.White, 18.dp, 2.2f) }
        } }
        Spacer(Modifier.height(20.dp))
        Labeled("الاسم", name, "اسمك الظاهر") { name = it.take(30) }
        Labeled("اسم المستخدم", uname, "مثال: ahmed_99") { uname = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(20) }
        when (free) { null -> T("جاري التحقق...", 12, C.Muted, modifier = Modifier.fillMaxWidth()); true -> T("اسم المستخدم متاح", 12, C.Ok, modifier = Modifier.fillMaxWidth()); else -> T("اسم غير صالح أو مستخدم", 12, C.Danger, modifier = Modifier.fillMaxWidth()) }
        if (err.isNotEmpty()) T(err, 13, C.Danger, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(20.dp))
        PrimaryBtn("دخول", loading = st.busy) {
            if (st.busy || free != true) return@PrimaryBtn
            st.busy = true; err = ""
            scope.launch { try { st.finishGoogle(name.trim(), uname, avatar); welcome = true } catch (e: Exception) { err = e.message ?: "خطأ" } finally { st.busy = false } }
        }
    }
    if (welcome) androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
        Column(Modifier.clip(RoundedCornerShape(24.dp)).background(C.Card).padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(76.dp).clip(CircleShape).background(C.Ok.copy(alpha = .2f)), Alignment.Center) { Ico("check", C.Ok, 44.dp, 3.5f) }
            T("تم إنشاء حسابك بنجاح", 20, bold = true, modifier = Modifier.padding(top = 14.dp), align = TextAlign.Center)
            T("جهّزنا لك محفظة جديدة تلقائياً، تقدر تشحنها وتشتري منها فوراً.", 13, C.Sub, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp), align = TextAlign.Center)
            PrimaryBtn("ابدأ الآن") { welcome = false; st.reset("home") }
        }
    }
}
