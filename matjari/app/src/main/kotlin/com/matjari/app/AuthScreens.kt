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

private fun googleLogin(st: AppState, scope: CoroutineScope, ctx: Context) {
    if (st.busy) return
    if (!st.cfg.googleReady) { st.error = "تسجيل جوجل غير مفعّل بعد في هذه النسخة (يحتاج إعداد Firebase). استخدم اسم المستخدم وكلمة المرور."; return }
    st.busy = true; st.error = ""
    scope.launch {
        try { Auth.google(st.cfg, ctx)?.let { st.login(it); st.reset("home") } }
        catch (e: Exception) { st.error = e.message ?: "خطأ غير معروف" } finally { st.busy = false }
    }
}

// ---------------- الترحيب ----------------
@Composable
fun WelcomeScreen(st: AppState) {
    val scope = rememberCoroutineScope(); val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(52.dp)); AppLogo(160.dp); Spacer(Modifier.height(4.dp))
        T("متجري", 52, bold = true); Spacer(Modifier.height(8.dp))
        T("منصة نشر وبيع الحسابات والخدمات\nوالمنتجات بكل آمان وسهولة", 16, C.Sub, align = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            listOf("store" to "متجر متكامل", "bolt" to "نشر سريع", "shield" to "معاملات آمنة").forEach { (ic, l) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(56.dp).card(16.dp), Alignment.Center) { Ico(ic, iconColor(ic), 28.dp) }; T(l, 13, modifier = Modifier.padding(top = 8.dp)) }
            }
        }
        Spacer(Modifier.height(52.dp))
        PrimaryBtn("إنشاء حساب") { st.authMode = "signup"; st.error = ""; st.go("signup") }
        Spacer(Modifier.height(12.dp))
        PrimaryBtn("تسجيل الدخول", outline = true) { st.authMode = "login"; st.error = ""; st.go("login") }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header(if (signup) "إنشاء حساب" else "تسجيل الدخول", { st.back() })
        Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)) { AppLogo(96.dp) }
        SectionLabel("اسم المستخدم", 6); Field(user, "مثال: ahmed_92") { user = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(20) }
        SectionLabel("كلمة المرور"); Field(pass, "••••••", true, KeyboardType.Password) { pass = it }
        if (signup) { SectionLabel("تأكيد كلمة المرور"); Field(pass2, "أعد كتابة كلمة المرور", true, KeyboardType.Password) { pass2 = it } }
        if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(18.dp))
        PrimaryBtn(if (st.busy) "جاري المعالجة..." else if (signup) "إنشاء الحساب" else "دخول") {
            if (st.busy) return@PrimaryBtn
            if (!Auth.validUsername(user)) { st.error = "اسم المستخدم 3-20 حرفاً إنجليزياً أو أرقاماً أو _ ."; return@PrimaryBtn }
            if (pass.length < 6) { st.error = "كلمة المرور 6 أحرف على الأقل"; return@PrimaryBtn }
            if (signup && pass != pass2) { st.error = "كلمتا المرور غير متطابقتين"; return@PrimaryBtn }
            st.busy = true; st.error = ""
            scope.launch {
                try {
                    if (signup) { st.login(Auth.signUp(st.cfg, ctx, user, pass)); st.editImages = false; st.reset("setup") }
                    else { st.login(Auth.signIn(st.cfg, ctx, user, pass)); st.reset("home") }
                } catch (e: Exception) { st.error = e.message ?: "خطأ" } finally { st.busy = false }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(C.Line)); T("أو", 13, C.Muted, modifier = Modifier.padding(horizontal = 10.dp)); Box(Modifier.weight(1f).height(1.dp).background(C.Line))
        }
        GoogleButton(busy = st.busy) { googleLogin(st, scope, ctx) }
        T(if (signup) "عندك حساب؟ تسجيل الدخول" else "ما عندك حساب؟ إنشاء حساب", 14, C.PSoft, true,
            Modifier.fillMaxWidth().padding(top = 20.dp).click { st.error = ""; st.screen = if (signup) "login" else "signup" }, align = TextAlign.Center)
        if (!st.cfg.cloud) T("الحسابات الحالية محفوظة على هذا الجهاز. اربطها بـ Firebase لتعمل على كل الأجهزة.", 11, C.Muted, modifier = Modifier.fillMaxWidth().padding(top = 16.dp), align = TextAlign.Center)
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
        if (st.editImages) Header("تعديل الصورة والخلفية", { st.back() }) else Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Ico("check", C.Ok, 28.dp, 3f); Spacer(Modifier.width(8.dp)); T("حسابك جاهز", 24, bold = true) }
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
        PrimaryBtn(if (st.busy) "جاري الحفظ..." else "حفظ ومتابعة") {
            if (st.busy) return@PrimaryBtn
            st.busy = true
            scope.launch {
                val nu = u.copy(avatar = avatar, cover = cover)
                runCatching { Auth.saveImages(st.cfg, ctx, nu) }.onFailure { err = it.message ?: "تعذّر الحفظ" }
                st.updateUser(nu); st.busy = false
                if (st.editImages) { st.editImages = false; st.back() } else st.reset("home")
            }
        }
        if (!st.editImages) { Spacer(Modifier.height(12.dp)); PrimaryBtn("تخطي الآن", outline = true) { st.reset("home") } }
    }
}

// ---------------- الملف الشخصي ----------------
@Composable
fun ProfileScreen(st: AppState) {
    val u = st.user ?: return
    val cb = remember(u.cover) { if (u.cover.isNotEmpty()) base64ToBitmap(u.cover)?.asImageBitmap() else null }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.linearGradient(listOf(C.P, C.P2)))) { if (cb != null) Image(cb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.offset(y = (-48).dp)) { Avatar(u.avatar, u.name, 100.dp) }
            T(u.name, 22, bold = true, modifier = Modifier.offset(y = (-38).dp)); T("\u202A@" + u.username + "\u202C", 13, C.Muted, modifier = Modifier.offset(y = (-36).dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(10.dp)) {
                Stat("الرصيد", money(st.balance), Modifier.weight(1f)); Stat("الطلبات", st.orders.size.toString(), Modifier.weight(1f)); Stat("إعلاناتي", st.myAds.size.toString(), Modifier.weight(1f))
            }
            T("المظهر", 15, bold = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(8.dp)) {
                PALS.forEachIndexed { i, p ->
                    val on = st.themeIdx == i
                    Column(Modifier.weight(1f).card(14.dp, C.Card, if (on) C.P else C.Line).click { st.setTheme(i) }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { listOf(p.bg, p.p, p.card).forEach { Box(Modifier.size(16.dp).clip(CircleShape).background(it).border(1.dp, C.Line, CircleShape)) } }
                        T(p.name, 11, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            MenuRow("wallet", "المحفظة والأرباح") { st.go("wallet") }
            MenuRow("bolt", "اربح من مشاهدة الإعلانات") { st.go("earn") }
            MenuRow("chat", "طلباتي") { st.otab = 0; st.go("orders") }
            MenuRow("image", "تعديل الصورة والخلفية") { st.editImages = true; st.go("setup") }
            if (st.isAdmin) MenuRow("shield", "لوحة المسؤول") { st.go("admin") }
            MenuRow("close", "تسجيل الخروج", C.Danger) { st.logout() }
            T(if (u.provider == "local") "الحساب محفوظ على هذا الجهاز" else "حساب سحابي • " + (if (u.provider == "google") "Google" else "اسم مستخدم"), 11, C.Muted, modifier = Modifier.padding(vertical = 14.dp))
        }
    }
}

@Composable private fun Stat(l: String, v: String, m: Modifier) = Column(m.card(14.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(v, 14, bold = true); T(l, 11, C.Muted) }

@Composable
private fun MenuRow(ic: String, l: String, tint: Color = C.Text, f: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(14.dp).click(f).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico(ic, if (tint == C.Text) iconColor(ic) else tint); Spacer(Modifier.width(12.dp)); T(l, 15, tint, modifier = Modifier.weight(1f)); Ico("chev", C.Muted, 18.dp)
    }

// ---------------- الأرباح من الإعلانات ----------------
@Composable
fun EarnScreen(st: AppState) = Page {
    Header("اربح من الإعلانات", { st.reset("home") })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Banner).padding(18.dp)) {
        T("رصيدك الحالي", 13, Color(0xFFE3DEFF)); T(money(st.balance), 30, Color.White, true)
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { T("اليوم: ${st.adsToday} / $DAILY_LIMIT مشاهدة", 13, Color.White) }
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = .25f))) { Box(Modifier.fillMaxWidth(st.adsToday.toFloat() / DAILY_LIMIT).fillMaxHeight().background(Color.White)) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp).card(14.dp).padding(14.dp), Arrangement.SpaceBetween) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { T("ربحك من المشاهدة", 11, C.Muted); T(money(USER_SHARE), 15, C.Ok, true) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { T("حصة المنصة ($ADMIN_SHARE_PCT%)", 11, C.Muted); T(money(ADMIN_SHARE), 15, bold = true) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { T("إيراد الإعلان", 11, C.Muted); T(money(GROSS_PER_VIEW), 15, bold = true) }
    }
    T("اختر إعلاناً", 17, bold = true, modifier = Modifier.padding(bottom = 10.dp))
    CAMPAIGNS.forEachIndexed { i, c ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().click { if (st.canWatch()) { st.watchIdx = i; st.go("watch") } }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(c.logo, 54.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { T(c.title, 15, bold = true); T(c.text, 12, C.Muted) }
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (st.canWatch()) C.P else C.Line).padding(horizontal = 12.dp, vertical = 8.dp)) { T("+$USER_SHARE", 13, Color.White, true) }
        }
    }
    if (!st.canWatch()) T("وصلت للحد اليومي، عُد غداً لمشاهدة المزيد.", 13, C.Warn, modifier = Modifier.padding(top = 6.dp))
}

@Composable
fun WatchScreen(st: AppState) = Page {
    val c = CAMPAIGNS[st.watchIdx.coerceIn(0, CAMPAIGNS.lastIndex)]; val scope = rememberCoroutineScope()
    var sec by remember { mutableIntStateOf(10) }; var claimed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (sec > 0) { delay(1000); sec-- } }
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T(if (sec > 0) "المكافأة بعد $sec ثانية" else "اكتملت المشاهدة", 14, C.Sub)
        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(C.Card).padding(horizontal = 8.dp, vertical = 3.dp)) { T("إعلان", 11, C.Muted) }
    }
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(C.Line)) { Box(Modifier.fillMaxWidth((10 - sec) / 10f).fillMaxHeight().background(C.Btn)) }
    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp).clip(RoundedCornerShape(22.dp)).background(C.Banner).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(c.logo, 110.dp); T(c.title, 24, Color.White, true, Modifier.padding(top = 18.dp), TextAlign.Center); T(c.text, 15, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 8.dp), align = TextAlign.Center)
        T(c.brand, 13, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 14.dp))
    }
    PrimaryBtn(if (sec > 0) "انتظر $sec" else "استلام $USER_SHARE $CUR") {
        if (sec > 0 || claimed) return@PrimaryBtn
        claimed = true; st.creditAd(); st.user?.let { u -> scope.launch { runCatching { Auth.logAdView(st.cfg, u) } } }; st.back()
    }
    T("حصتك ${100 - ADMIN_SHARE_PCT}% من إيراد الإعلان، و$ADMIN_SHARE_PCT% لصاحب التطبيق.", 12, C.Muted, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), align = TextAlign.Center)
}

// ---------------- المحفظة ----------------
@Composable
fun WalletScreen(st: AppState) = Page {
    Header("المحفظة", { st.reset("home") })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Banner).padding(20.dp)) {
        T("الرصيد المتاح", 13, Color(0xFFE3DEFF)); T(money(st.balance), 32, Color.White, true)
        T("إجمالي المشاهدات: ${st.totalViews}", 13, Color.White, modifier = Modifier.padding(top = 8.dp))
    }
    var msg by remember { mutableStateOf("") }
    Spacer(Modifier.height(14.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        PrimaryBtn("اربح المزيد", "bolt", modifier = Modifier.weight(1f)) { st.go("earn") }
        PrimaryBtn("طلب سحب", outline = true, modifier = Modifier.weight(1f)) { msg = st.withdraw() ?: "تم إرسال طلب السحب للمراجعة" }
    }
    if (msg.isNotEmpty()) T(msg, 13, C.Warn, modifier = Modifier.padding(top = 8.dp))
    T("الحد الأدنى للسحب ${money(MIN_WITHDRAW)}", 11, C.Muted, modifier = Modifier.padding(top = 8.dp, bottom = 14.dp))
    T("سجل العمليات", 17, bold = true, modifier = Modifier.padding(bottom = 10.dp))
    if (st.ledger.isEmpty()) T("لا توجد عمليات بعد", 14, C.Muted, modifier = Modifier.fillMaxWidth().padding(30.dp), align = TextAlign.Center)
    val f = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }
    st.ledger.reversed().take(60).forEach { e ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(C.Sel), Alignment.Center) { Ico(when (e.kind) { "ad" -> "bolt"; "buy" -> "cart"; else -> "wallet" }, C.PSoft, 20.dp) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(e.note, 14, bold = true); T(f.format(Date(e.ts)), 11, C.Muted) }
            T((if (e.amount > 0) "+" else "") + money(e.amount), 14, if (e.amount > 0) C.Ok else C.Danger, true)
        }
    }
}

// ---------------- لوحة المسؤول ----------------
@Composable
fun AdminScreen(st: AppState) = Page {
    Header("لوحة المسؤول", { st.back() })
    var stats by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }; var loading by remember { mutableStateOf(true) }; var err by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val u = st.user
        if (u != null) try { stats = Auth.adStats(st.cfg, u) } catch (e: Exception) { err = e.message ?: "" }
        loading = false
    }
    val (n, g, a) = stats ?: Triple(st.totalViews, st.totalViews * GROSS_PER_VIEW, st.totalViews * ADMIN_SHARE)
    T(if (stats != null) "إحصائيات كل المستخدمين (Firebase)" else "إحصائيات هذا الجهاز فقط", 13, C.Muted, modifier = Modifier.padding(bottom = 12.dp))
    listOf("عدد مشاهدات الإعلانات" to n.toString(), "إجمالي إيراد الإعلانات" to money(g), "حصتك كمسؤول ($ADMIN_SHARE_PCT%)" to money(a), "حصة المستخدمين" to money(g - a)).forEach { (l, v) ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().padding(16.dp), Arrangement.SpaceBetween) { T(l, 14, C.Sub); T(v, 16, if (l.startsWith("حصتك")) C.Ok else C.Text, true) }
    }
    if (loading) T("جاري التحميل...", 12, C.Muted)
    if (err.isNotEmpty()) T(err, 12, C.Danger)
}
