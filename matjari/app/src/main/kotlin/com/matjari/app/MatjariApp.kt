package com.matjari.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.json.JSONObject
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.delay
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.sp

private val NAV = listOf("home", "browse", "wallet", "profile", "cart")

@Composable
fun MatjariApp(demoScreen: String? = null, demoTheme: Int = 0, demoAdmin: Boolean = false, demoArg: String = "") {
    val ctx = LocalContext.current
    val st = remember { AppState(ctx) }
    var splash by remember { mutableStateOf(demoScreen == null || demoScreen == "splash") }
    LaunchedEffect(Unit) {
        if (demoScreen == null) { st.remote = Remote.fetch(); val lt = Remote.latest(st.remote); val cur = Updater.currentCode(ctx)
            if (lt != null && lt.optInt("code") > cur) { st.updateAvail = lt; if (st.prefs.getInt("updNotified", 0) < lt.optInt("code")) { st.prefs.edit().putInt("updNotified", lt.optInt("code")).apply(); Notifier.show(ctx, 9001, "تحديث جديد لمتجري", "نسخة جديدة متاحة. افتح التطبيق ثم الإعدادات ثم التحديثات التلقائية.") } } }
    }
    LaunchedEffect(Unit) {
        if (demoScreen != null) { st.seedDemo(demoScreen, demoTheme, demoAdmin, demoArg); return@LaunchedEffect }
        if (!st.cfg.cloud) { runCatching { Auth.localAdmin() } }
        else if (!st.prefs.getBoolean("installSent", false)) { Auth.logEvent("install"); st.prefs.edit().putBoolean("installSent", true).apply() }
        st.store.load()?.let { saved ->
            Db.token = saved.idToken
            st.login(saved); st.reset("home")
            if (saved.provider != "local" && st.cfg.cloud) runCatching { Auth.refresh(st.cfg, saved) }.onSuccess { st.updateUser(it); Db.token = it.idToken; st.run { st.refreshAll() } }
        }
    }
    LaunchedEffect(st.user?.uid) { while (st.user != null && st.cfg.cloud) { kotlinx.coroutines.delay(15000); runCatching { st.refreshAll() } } }
    BackHandler(enabled = st.canBack) { st.back() }
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect { val w = (view.context as android.app.Activity).window; androidx.core.view.WindowCompat.getInsetsController(w, view).apply { isAppearanceLightStatusBars = !C.pal.dark; isAppearanceLightNavigationBars = !C.pal.dark } }
    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(st.user?.uid, st.pb("pushOn", true)) {
        val u = st.user ?: return@LaunchedEffect
        if (demoScreen != null) return@LaunchedEffect
        if (st.pb("pushOn", true)) {
            if (android.os.Build.VERSION.SDK_INT >= 33 && !Notifier.allowed(ctx)) permLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            if (st.cfg.cloud && u.provider != "local") runCatching { androidx.core.content.ContextCompat.startForegroundService(ctx, android.content.Intent(ctx, NotifyService::class.java)) }
        } else runCatching { ctx.stopService(android.content.Intent(ctx, NotifyService::class.java)) }
    }
    val dens = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dens.density, st.fontScale),
    ) {
        Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(C.Bg).background(C.Screen).then(if (st.screen == "profile" && !splash) Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.systemBars.only(androidx.compose.foundation.layout.WindowInsetsSides.Bottom + androidx.compose.foundation.layout.WindowInsetsSides.Horizontal)) else Modifier.systemBarsPadding()).imePadding(), Alignment.TopCenter) {
            Backdrop()
            Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth()) {
                if (D.nav == 3 && st.screen in NAV) BottomNav(st.screen, st.isAdmin, if (st.pb("notifChat")) st.unread else 0, st.cart.sumOf { it.qty }) { st.reset(it) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    androidx.compose.animation.AnimatedContent(st.screen, transitionSpec = screenTransition(),label = "screens") { scr ->
                    when (scr) {
                        "welcome" -> WelcomeScreen(st)
                        "login", "signup" -> AuthScreen(st)
                        "email" -> EmailScreen(st)
                        "setup" -> SetupScreen(st)
                        "gsetup" -> GoogleSetupScreen(st)
                        "lastlogin" -> LastLoginScreen(st)
                        "recover" -> RecoverScreen(st)
                        "updates" -> UpdatesScreen(st)
                        "looks" -> LooksScreen(st)
                        "adm_cats" -> AdmProductCats(st)
                        "home" -> HomeScreen(st)
                        "browse" -> BrowseScreen(st)
                        "product" -> ProductScreen(st)
                        "options" -> OptionsScreen(st)
                        "cart" -> CartScreen(st)
                        "checkout" -> CheckoutScreen(st)
                        "success" -> SuccessScreen(st)
                        "orders" -> OrdersScreen(st)
                        "earn" -> EarnScreen(st)
                        "watch" -> WatchScreen(st)
                        "gifts" -> GiftsScreen(st)
                        "wallet" -> WalletScreen(st)
                        "receipt" -> ReceiptScreen(st)
                        "orderreceipt" -> OrderReceiptScreen(st)
                        "boost" -> BoostScreen(st)
                        "addfunds" -> AddFundsScreen(st)
                        "transfer" -> TransferScreen(st)
                        "profile" -> ProfileScreen(st)
                        "favs" -> FavsScreen(st)
                        "settings" -> SettingsScreen(st)
                        "editprofile" -> EditProfileScreen(st)
                        "cardreq" -> CardReqScreen(st)
                        "adm_cardreq" -> AdmCardReqs(st)
                        "password" -> PasswordScreen(st)
                        "chats" -> ChatsScreen(st)
                        "chat" -> ChatScreen(st)
                        "userinfo" -> UserInfoScreen(st)
                        "admin" -> AdminScreen(st)
                        "adm_stats" -> AdmStatsScreen(st)
                        "adm_users" -> AdmUsersScreen(st)
                        "adm_user" -> AdmUserScreen(st)
                        "adm_money" -> AdmMoneyScreen(st)
                        "adm_orders" -> AdmOrdersScreen(st)
                        "adm_earn" -> AdmEarnScreen(st)
                        "adm_products" -> AdmProducts(st)
                        "adm_campaigns" -> AdmCampaigns(st)
                        "adm_gifts" -> AdmGifts(st)
                        "adm_broadcasts" -> AdmBroadcasts(st)
                        "adm_internal" -> AdmInternal(st)
                        "adm_external" -> AdmExternal(st)
                        "adm_tools" -> AdmToolsScreen(st)
                        "adm_status" -> AdmStatusScreen(st)
                        "adm_coupons" -> AdmCoupons(st)
                        "adm_reports" -> AdmReportsScreen(st)
                        "adm_activity" -> AdmActivityScreen(st)
                    } }
                    if (st.user != null && st.screen in NAV) st.visibleBroadcast()?.let { (bid, b) -> BroadcastOverlay(st, bid, b) }
                    if (st.toast.isNotEmpty()) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp, start = 24.dp, end = 24.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xE6202040)).padding(horizontal = 18.dp, vertical = 12.dp)) { T(st.toast, 14, Color.White, true, align = TextAlign.Center) }
                }
                if (D.nav != 3 && st.screen in NAV) BottomNav(st.screen, st.isAdmin, if (st.pb("notifChat")) st.unread else 0, st.cart.sumOf { it.qty }) { st.reset(it) }
            }
        }
        if (splash) SplashScreen(hold = demoScreen == "splash") { splash = false }
        }
    }
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    val side = when (D.fam) { 2, 3 -> 12; 1, 5 -> 20; else -> 16 }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = side.dp, end = side.dp, top = 12.dp, bottom = 30.dp), content = content)
}

/** حركة الانتقال بين الشاشات حسب التصميم (سلسة بنَفَس مائي) */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
fun screenTransition(): androidx.compose.animation.AnimatedContentTransitionScope<String>.() -> androidx.compose.animation.ContentTransform = {
    val sp = androidx.compose.animation.core.spring<Float>(dampingRatio = .75f, stiffness = 260f)
    val spI = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = .8f, stiffness = 300f)
    val fi = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260)); val fo = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))
    when (D.fam) {
        1 -> (fi + androidx.compose.animation.scaleIn(sp, .92f)) togetherWith (fo + androidx.compose.animation.scaleOut(targetScale = 1.04f))
        2 -> (fi + androidx.compose.animation.slideInHorizontally(spI) { -it / 5 }) togetherWith (fo + androidx.compose.animation.slideOutHorizontally { it / 5 })
        3 -> androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(380)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))
        4 -> (fi + androidx.compose.animation.slideInVertically(spI) { it / 6 } + androidx.compose.animation.scaleIn(sp, .96f)) togetherWith fo
        5 -> (fi + androidx.compose.animation.slideInVertically(spI) { -it / 8 }) togetherWith (fo + androidx.compose.animation.slideOutVertically { it / 10 })
        else -> (fi + androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(240)) { it / 14 }) togetherWith fo
    }
}

fun st0(st: AppState) { if (!st.back()) st.reset("home") }

// ---------------- الرئيسية ----------------
@Composable
fun HomeScreen(st: AppState) = Page {
    when (D.fam) { 1 -> HomeMagazine(st); 2 -> HomeApps(st); 3 -> HomeMinimal(st); 4 -> HomeDash(st); 5 -> HomeStory(st); else -> HomeClassic(st) }
}

@Composable
fun ColumnScope.HomeClassic(st: AppState) {
    val u = st.user
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(Modifier.click { st.go("profile") }, verticalAlignment = Alignment.CenterVertically) { Avatar(u?.avatar ?: "", u?.name ?: "؟", 44.dp); Spacer(Modifier.width(10.dp)); Column { T("مرحباً بعودتك", 11, C.Muted); T(u?.name ?: "متجري", 17, bold = true, maxLines = 1) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBtn("chat", dot = st.unread > 0 && st.pb("notifChat"), onClick = { st.go("chats") })
            IconBtn("bell", dot = st.orders.any { it.status == "قيد التنفيذ" } && st.pb("notifOrders"), onClick = { st.otab = 0; st.go("orders") })
        }
    }
    st.updateAvail?.let { Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(C.Banner).click { st.go("updates") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Ico("refresh", Color.White, 24.dp); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { T("تحديث جديد متاح", 14, Color.White, true); T("اضغط لتحميله وتثبيته", 11, Color(0xFFE3DEFF)) } } }
    if (st.cs("notice").isNotEmpty()) T(st.cs("notice"), 13, C.Warn, true, Modifier.fillMaxWidth().padding(bottom = 12.dp).card(12.dp, C.Card, C.Warn).padding(12.dp))
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(14.dp).click { st.go("browse") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico("search", Color(0xFF60A5FA)); Spacer(Modifier.width(10.dp)); T("ابحث عن حسابات، خدمات، منتجات ...", 14, C.Muted)
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(24.dp).padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { T("رصيدك", 12, C.Muted); T(if (st.pb("hideBalance", false)) "••••••" else money(st.balance), 30, bold = true, modifier = Modifier.padding(top = 2.dp)) }
            Row(Modifier.clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Ico("star", C.Warn, 17.dp); Spacer(Modifier.width(5.dp)); T(num(st.points), 14, bold = true) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { PrimaryBtn("شحن", "plus") { st.go("addfunds") } }
            Box(Modifier.weight(1f)) { PrimaryBtn("تحويل", "send", outline = true) { st.go("transfer") } }
        }
    }
    val pager = rememberPagerState(pageCount = { 3 })
    LaunchedEffect(Unit) { while (true) { delay(4500); pager.animateScrollToPage((pager.currentPage + 1) % 3) } }
    HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = 10.dp) { i ->
        val (title, sub, btn, target) = when (i) {
            0 -> listOf("اشحن محفظتك", "عبر الدعم أو الماستر كي", "شحن الرصيد", "addfunds")
            1 -> listOf("شاهد إعلانات واربح", "${st.ci("adGross") - st.ci("adGross") * st.ci("adminSharePct") / 100} $CUR عن كل مشاهدة", "ابدأ الربح", "earn")
            else -> listOf("تسوق بأمان", "حسابات وخدمات موثوقة", "تصفح المتجر", "browse")
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Banner).border(1.dp, C.Line, RoundedCornerShape(18.dp)).padding(18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(title, 21, Color.White, bold = true); T(sub, 14, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                Row(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .2f)).border(1.dp, Color.White.copy(alpha = .35f), RoundedCornerShape(10.dp)).click { st.go(target) }.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(btn, 14, Color.White, bold = true)
                }
            }
            if (i == 1) CoinArt() else Bag3D()
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.Center) {
        for (i in 0..2) Box(Modifier.padding(horizontal = 3.dp).size(6.dp).clip(CircleShape).background(if (i == pager.currentPage) C.Text else C.Muted.copy(alpha = .5f)))
    }
    if (st.pb("giftTip")) Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(14.dp).click { st.go("gifts") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(C.Warn.copy(alpha = .18f)), Alignment.Center) { Ico("gift", C.Warn, 24.dp) }; Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { T("الهدايا اليومية", 15, bold = true); T("شاهدت ${st.adsToday} إعلاناً اليوم • نقاطك ${num(st.points)}", 12, C.Muted) }; Ico("chev", C.Muted, 18.dp)
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(9.dp)) {
        CATS.forEach { (l, ic) ->
            Column(Modifier.weight(1f).card(14.dp).click { st.cat = l; st.query = ""; st.go("browse") }.padding(top = 12.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ico(ic, iconColor(ic), 26.dp); T(l, 11, C.Sub, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T("أحدث المنتجات", 18, bold = true)
        Row(Modifier.click { st.cat = ""; st.go("browse") }, verticalAlignment = Alignment.CenterVertically) { Ico("chev", C.Muted, 16.dp); T("عرض الكل", 13, C.Muted) }
    }
    if (st.products.isEmpty()) Column(Modifier.fillMaxWidth().card(16.dp).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico("cube", C.Muted, 40.dp); T("لا توجد منتجات بعد", 16, bold = true, modifier = Modifier.padding(top = 10.dp)); T(if (st.isAdmin) "أضف منتجاتك من لوحة التحكم ← المنتجات" else "سيضيف المسؤول المنتجات قريباً", 13, C.Muted, modifier = Modifier.padding(top = 4.dp), align = TextAlign.Center); if (st.isAdmin) { Spacer(Modifier.height(12.dp)); PrimaryBtn("فتح لوحة التحكم") { st.go("admin") } } }
    val n = cols()
    st.products.take(n * 3).chunked(n).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
            row.forEach { p -> ProdCard(st, p, Modifier.weight(1f)) }
            repeat(n - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun CoinArt() {
    androidx.compose.foundation.Canvas(Modifier.size(110.dp, 90.dp)) {
        val gold = Color(0xFFFBBF24); val dark = Color(0xFFB45309)
        for (i in 0..2) { val y = 58f - i * 16f * density / density
            drawOval(dark, Offset(10f, y * density / 1.6f + 12f), Size(70f * density / 1.6f, 22f * density / 1.6f))
            drawOval(gold, Offset(10f, y * density / 1.6f + 6f), Size(70f * density / 1.6f, 22f * density / 1.6f)) }
        drawCircle(gold, 22f * density / 1.6f, Offset(size.width * .72f, size.height * .3f))
        drawCircle(dark, 15f * density / 1.6f, Offset(size.width * .72f, size.height * .3f), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
    }
}

@Composable
fun ProdCard(st: AppState, p: Product, modifier: Modifier) {
    Column(modifier.card(14.dp).click { st.sel = p.id; st.go("product") }) {
        Box(Modifier.fillMaxWidth().height(84.dp)) {
            ProdLogo(p, 84.dp, fill = true)
            Box(Modifier.align(Alignment.TopStart).padding(6.dp).size(18.dp).clip(CircleShape).background(C.P), Alignment.Center) { Ico("check", Color.White, 11.dp, 3f) }
        }
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            T(p.name, 11, C.Sub, modifier = Modifier.heightIn(min = 30.dp), align = TextAlign.Start)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                T((if (p.prices.size > 1) "من " else "") + money(p.from), 12, bold = true)
                Box(Modifier.click { st.toggleFav(p.id) }) { Ico("heart", if (p.id in st.favs) C.Danger else C.Muted, 16.dp) }
            }
        }
    }
}

// ---------------- تصفح ----------------
@Composable
fun BrowseScreen(st: AppState) = Page {
    Header("الإعلانات", { st0(st) }, right = "filter")
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(14.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico("search", C.Muted); Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), Alignment.CenterStart) { androidx.compose.foundation.text.BasicTextField(st.query, { st.query = it }, Modifier.fillMaxWidth().padding(vertical = 14.dp), singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = C.Text, fontSize = 15.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(C.P)); if (st.query.isEmpty()) T("ابحث...", 14, C.Muted) }
        if (st.query.isNotEmpty()) Box(Modifier.click { st.query = "" }) { Ico("close", C.Muted, 18.dp) }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), Arrangement.spacedBy(8.dp)) {
        (listOf("") + CATS.map { it.first }).forEach { c ->
            val on = st.cat == c
            Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Card).border(1.dp, if (on) C.P else C.Line, RoundedCornerShape(99.dp)).click { st.cat = c }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(c.ifEmpty { "الكل" }, 13, if (on) Color.White else C.Text) }
        }
    }
    Tabs(listOf("الافتراضي", "الأحدث", "الأقل سعراً"), st.sort) { st.sort = it }
    var l = st.products.filter { (st.cat.isEmpty() || it.cat == st.cat) && (st.query.isEmpty() || it.name.contains(st.query, true) || it.sub.contains(st.query, true)) }
    l = when (st.sort) { 1 -> l.sortedByDescending { it.ts }; 2 -> l.sortedBy { it.from }; else -> l }
    if (l.isEmpty()) T("لا توجد نتائج", 15, C.Muted, modifier = Modifier.fillMaxWidth().padding(50.dp), align = TextAlign.Center)
    if (D.prod == 1) l.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
            row.forEach { p -> Column(Modifier.weight(1f).card().click { st.sel = p.id; st.go("product") }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth(), Alignment.Center) { ProdMedia(p, Modifier.fillMaxWidth(if (p.shape == "circle") .8f else 1f), 14.dp); Box(Modifier.align(Alignment.TopStart).padding(6.dp).size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = .35f)).click { st.toggleFav(p.id) }, Alignment.Center) { Ico("heart", if (p.id in st.favs) C.Danger else Color.White, 16.dp) } }
                T(p.name, 14, bold = true, modifier = Modifier.padding(top = 8.dp), maxLines = 1, align = TextAlign.Center)
                T((if (p.prices.size > 1) "من " else "") + money(p.from), 13, C.PSoft, true, Modifier.padding(top = 4.dp))
            } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    } else if (D.prod == 2) l.forEach { p ->
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(20.dp).click { st.sel = p.id; st.go("product") }) {
            Box(Modifier.fillMaxWidth()) { ProdMedia(p, Modifier.fillMaxWidth(), 0.dp, if (p.shape in listOf("sq", "tall", "circle")) "wide" else p.shape); Box(Modifier.align(Alignment.TopStart).padding(10.dp).click { st.toggleFav(p.id) }) { Ico("heart", if (p.id in st.favs) C.Danger else Color.White, 22.dp) } }
            Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T(p.name, 17, bold = true); T(p.sub, 12, C.Muted, modifier = Modifier.padding(top = 3.dp), maxLines = 1) }
                T((if (p.prices.size > 1) "من " else "") + money(p.from), 16, C.PSoft, true)
            }
        }
    } else l.forEach { p ->
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp).card().click { st.sel = p.id; st.go("product") }.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProdLogo(p, 72.dp); Spacer(Modifier.width(12.dp))
                Column { T(p.name, 16, bold = true); T(p.sub, 12, C.Muted, modifier = Modifier.padding(top = 3.dp)); T((if (p.prices.size > 1) "من " else "") + money(p.from), 16, bold = true, modifier = Modifier.padding(top = 8.dp)) }
            }
            Box(Modifier.align(Alignment.TopStart).click { st.toggleFav(p.id) }) { Ico("heart", if (p.id in st.favs) C.Danger else C.Muted, 20.dp) }
            Row(Modifier.align(Alignment.BottomStart)) { T("★ ", 12, C.Warn); T(p.rating, 12, C.Sub) }
        }
    }
}

// ---------------- تفاصيل المنتج ----------------
@Composable
fun ProductScreen(st: AppState) {
    val p = st.product(st.sel); val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(when (D.fam) { 1, 5 -> 240; 2, 3 -> 110; 4 -> 180; else -> 150 }.dp).clip(RoundedCornerShape(if (D.fam == 1 || D.fam == 5) 28.dp else 18.dp)).then(if (D.fam == 1 || D.fam == 4 || D.fam == 5) Modifier.background(C.Banner) else Modifier.background(C.Card)).border(1.dp, C.Line, RoundedCornerShape(if (D.fam == 1 || D.fam == 5) 28.dp else 18.dp)), Alignment.Center) {
                ProdLogo(p, when (D.fam) { 1, 5 -> 150; 2, 3 -> 70; else -> 92 }.dp, fill = p.img.isNotEmpty(), fit = p.shape == "sq")
                Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconBtn("heart", 38.dp, tint = if (p.id in st.favs) C.Danger else C.Text, onClick = { st.toggleFav(p.id) }); IconBtn("backl", 38.dp, onClick = { st0(st) }) } }
                Box(Modifier.align(Alignment.TopStart).padding(10.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBtn("share", 38.dp, onClick = { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "${p.name} - ${money(p.from)} على تطبيق متجري"), null)) })
                } }
            }
            T(p.name, 23, bold = true, modifier = Modifier.padding(top = 14.dp))
            T(p.sub, 13, C.Muted, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 4.dp)) { T("★ ", 13, C.Warn); T(p.rating + " • " + p.seller, 13, C.Muted) }
            T((if (p.prices.size > 1) "ابتداءً من " else "") + money(p.from), 28, bold = true, modifier = Modifier.padding(top = 10.dp))
            Row(Modifier.padding(top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (st.pb("showUsd", true)) Box(Modifier.clip(RoundedCornerShape(8.dp)).background(C.Ok.copy(alpha = .16f)).padding(horizontal = 9.dp, vertical = 4.dp)) { T("≈ $" + String.format("%.2f", p.from.toDouble() / st.usdRate), 12, C.Ok, true) }
                if (p.pts > 0) Box(Modifier.clip(RoundedCornerShape(8.dp)).background(C.Warn.copy(alpha = .16f)).padding(horizontal = 9.dp, vertical = 4.dp)) { T("أو ${num(p.pts)} نقطة", 12, C.Warn, true) }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(14.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(if (p.delivery == "instant") "bolt" else "shield", C.Ok, 22.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { T(deliveryLabel(p.delivery), 14, bold = true); T(if (p.stock < 0) "متوفر" else if (p.stock == 0) "نفدت الكمية" else "المتوفر: ${p.stock}", 12, if (p.stock == 0) C.Danger else C.Muted) }
            }
            T("الخدمات المتوفرة", 17, bold = true, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
            p.prices.forEachIndexed { i, pr ->
                val pt = p.opts.getOrNull(i)?.pts?.takeIf { it > 0 } ?: p.pts
                val op = p.opts.getOrNull(i); val isBoost = op != null && op.boost
                val ci = st.cart.indexOfFirst { it.pid == p.id && it.period == pr.first }; val inCart = if (ci >= 0) st.cart[ci].qty else 0
                Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(18.dp, if (inCart > 0) C.Sel else C.Card, if (inCart > 0) C.P else C.Line).click { if (p.stock != 0) { if (isBoost) { st.boostIdx = i; st.go("boost") } else if (inCart == 0) { st.addToCart(p, pr, 1); st.say("تمت إضافة " + pr.first + " إلى السلة") } } }.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(if (inCart > 0) C.P else Color.Transparent).border(2.dp, if (inCart > 0) C.P else C.Muted.copy(alpha = .6f), CircleShape), Alignment.Center) { if (inCart > 0) Ico("check", Color.White, 14.dp, 3.2f) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { T(pr.first, 15, bold = true, maxLines = 2); if (isBoost && op!!.hint.isNotEmpty()) T(op.hint, 11, C.Muted, modifier = Modifier.padding(top = 2.dp), maxLines = 1) }
                        Column(horizontalAlignment = Alignment.End) { T(money(pr.second), 16, C.Text, true); if (isBoost && op!!.unit > 0) T("لكل ${num(op.unit)}", 10, C.Muted) }
                    }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (pt > 0) Box(Modifier.clip(RoundedCornerShape(8.dp)).background(C.Warn.copy(alpha = .16f)).padding(horizontal = 8.dp, vertical = 3.dp)) { T("${num(pt)} نقطة", 11, C.Warn, true) }
                        if (isBoost) { Box(Modifier.clip(RoundedCornerShape(8.dp)).background(C.P.copy(alpha = .16f)).padding(horizontal = 8.dp, vertical = 3.dp)) { T("الكمية ${num(op!!.min)} – ${num(op.max)}", 11, C.PSoft, true) }; Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = .08f)).padding(horizontal = 8.dp, vertical = 3.dp)) { T("يتطلب رابط", 11, C.Sub, true) } }
                        Spacer(Modifier.weight(1f))
                        if (isBoost) T("اختيار ←", 12, C.PSoft, true)
                        else if (inCart > 0) Row(Modifier.clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = .1f)).padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f)).click { if (st.cart[ci].qty <= 1) st.cart.removeAt(ci) else st.cart[ci] = st.cart[ci].copy(qty = st.cart[ci].qty - 1) }, Alignment.Center) { Ico(if (inCart <= 1) "trash" else "minus", if (inCart <= 1) C.Danger else C.Text, 16.dp) }
                            T(inCart.toString(), 14, bold = true, modifier = Modifier.widthIn(min = 30.dp), align = TextAlign.Center)
                            Box(Modifier.size(30.dp).clip(CircleShape).background(C.P).click { st.addToCart(p, pr, 1) }, Alignment.Center) { Ico("plus", Color.White, 16.dp, 3f) }
                        } else Box(Modifier.height(34.dp).clip(RoundedCornerShape(99.dp)).background(C.Btn).padding(horizontal = 16.dp), Alignment.Center) { T(if (p.stock == 0) "نفدت" else "إضافة", 13, Color.White, true) }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(14.dp).click { st.go("userinfo", p.sellerUid.ifEmpty { st.adminUid }) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar("", p.seller, 36.dp, ring = false); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { T(p.seller, 14, bold = true); T("اضغط لعرض معلومات البائع ومراسلته", 11, C.Muted) }; Ico("chev", C.Muted, 18.dp)
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(8.dp)) {
                listOf("bolt" to "تسليم سريع", "shield" to "100% آمن", "chat" to "ضمان العمل").forEach { (ic, l) ->
                    Column(Modifier.weight(1f).card(12.dp).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico(ic, iconColor(ic), 26.dp); T(l, 13, modifier = Modifier.padding(top = 6.dp)) }
                }
            }
            T("تفاصيل المنتج", 17, bold = true, modifier = Modifier.padding(bottom = 6.dp))
            p.bullets.forEach { Row(Modifier.padding(vertical = 3.dp)) { T("• ", 14, C.P); T(it, 14, C.Sub) } }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryBtn(if (p.stock == 0) "نفدت الكمية" else if (st.cart.isEmpty()) "اختر خدمة لإضافتها للسلة" else "الذهاب إلى السلة (${st.cart.size})", modifier = Modifier.weight(1f)) { if (st.cart.isNotEmpty()) st.go("cart") }
            Box(Modifier.size(54.dp).card(14.dp).click { st.go("cart") }, Alignment.Center) {
                Ico("cart"); if (st.cart.isNotEmpty()) Box(Modifier.align(Alignment.TopStart).padding(6.dp).size(16.dp).clip(CircleShape).background(C.P), Alignment.Center) { T(st.cart.size.toString(), 10, Color.White, true) }
            }
        }
    }
}

@Composable
fun OptionsScreen(st: AppState) = Page {
    val p = st.product(st.sel); val d = p.prices[st.dur.coerceIn(0, p.prices.lastIndex)]
    Column(Modifier.fillMaxWidth().card(22.dp, C.Bg2).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Spacer(Modifier.size(34.dp)); T("اختر الكمية والمدة", 17, bold = true)
            Box(Modifier.size(34.dp).click { st.back() }, Alignment.Center) { Ico("close", size = 20.dp) }
        }
        Row(Modifier.fillMaxWidth().card(16.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ProdLogo(p, 44.dp); Spacer(Modifier.width(12.dp)); Column { T(p.name, 15, bold = true); T(p.sub, 12, C.Muted) }
        }
        SectionLabel("المدة / الخيار")
        p.prices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
                row.forEach { pr ->
                    val i = p.prices.indexOf(pr); val on = st.dur == i
                    Column(Modifier.weight(1f).card(12.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { st.dur = i }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(pr.first, 14, bold = true); T(money(pr.second), 11, C.PSoft, modifier = Modifier.padding(top = 3.dp))
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        SectionLabel("الكمية", 8)
        Row(Modifier.fillMaxWidth().card(14.dp).padding(10.dp), Arrangement.Center, Alignment.CenterVertically) {
            Step("+") { if (st.qty < 20 && (p.stock < 0 || st.qty < p.stock)) st.qty++ }; T(st.qty.toString(), 22, modifier = Modifier.padding(horizontal = 26.dp)); Step("−") { if (st.qty > 1) st.qty-- }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 14.dp).card(14.dp).padding(14.dp), Arrangement.SpaceBetween) { T("الإجمالي", 17, bold = true); T(money(d.second * st.qty), 17, bold = true) }
        PrimaryBtn("إضافة إلى السلة", "cart") { st.addToCart(p, d, st.qty); st.go("cart") }
    }
}

@Composable private fun Step(s: String, f: () -> Unit) = Box(Modifier.size(46.dp, 42.dp).card(12.dp, C.Sel).click(f), Alignment.Center) { T(s, 22) }

// ---------------- السلة ----------------
@Composable
fun CartScreen(st: AppState) = Page {
    Header("سلة التسوق", { st0(st) })
    if (st.cart.isEmpty()) {
        T("السلة فارغة", 16, C.Muted, modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), align = TextAlign.Center)
        PrimaryBtn("تصفح المتجر") { st.reset("browse") }
        return@Page
    }
    st.cart.toList().forEachIndexed { i, c ->
        val qtyRow: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically) { Mini("+") { st.cart[i] = c.copy(qty = minOf(20, c.qty + 1)) }; T(c.qty.toString(), 14, modifier = Modifier.padding(horizontal = 10.dp)); Mini("−") { if (c.qty > 1) st.cart[i] = c.copy(qty = c.qty - 1) } } }
        when (D.fam) {
            1, 5 -> Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(22.dp)) {
                Box(Modifier.fillMaxWidth().height(110.dp).background(C.Banner), Alignment.Center) { Logo(c.logo, 76.dp); Box(Modifier.align(Alignment.TopStart).padding(10.dp).click { st.cart.removeAt(i) }) { Ico("trash", Color.White, 22.dp) } }
                Column(Modifier.padding(14.dp)) {
                    T(c.name, 17, bold = true); T(c.period, 12, C.Muted); if (c.link.isNotEmpty()) T(c.link, 11, C.PSoft, maxLines = 1)
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { qtyRow(); T(money(c.price * c.qty), 17, C.PSoft, true) }
                }
            }
            2, 3 -> Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Logo(c.logo, 46.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { T(c.name, 14, bold = true, maxLines = 1); T(c.period, 11, C.Muted, maxLines = 1); if (c.link.isNotEmpty()) T(c.link, 10, C.PSoft, maxLines = 1) }
                    Column(horizontalAlignment = Alignment.End) { T(money(c.price * c.qty), 14, bold = true); Spacer(Modifier.height(4.dp)); qtyRow() }
                    Spacer(Modifier.width(8.dp)); Box(Modifier.click { st.cart.removeAt(i) }) { Ico("trash", C.Danger, 20.dp) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
            }
            4 -> Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(14.dp).height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(5.dp).fillMaxHeight().background(C.Btn)); Spacer(Modifier.width(10.dp)); Logo(c.logo, 52.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) { T(c.name, 14, bold = true, maxLines = 1); T(c.period, 11, C.Muted); qtyRow() }
                T(money(c.price * c.qty), 15, C.PSoft, true); Spacer(Modifier.width(8.dp)); Box(Modifier.click { st.cart.removeAt(i) }.padding(end = 10.dp)) { Ico("trash", C.Danger, 20.dp) }
            }
            else -> Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).card().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(c.logo, 60.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(c.name, 15, bold = true); T(c.period, 12, C.Muted)
                    if (c.link.isNotEmpty()) T(c.link, 11, C.PSoft, maxLines = 1)
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { qtyRow(); Spacer(Modifier.weight(1f)); T(money(c.price * c.qty), 14, bold = true) }
                }
                Spacer(Modifier.width(8.dp)); Box(Modifier.click { st.cart.removeAt(i) }) { Ico("trash", C.Danger) }
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp).card().padding(14.dp)) {
        T("ملخص الطلب", 16, bold = true, modifier = Modifier.padding(bottom = 10.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("عدد المنتجات", 14, C.Sub); T(st.cart.sumOf { it.qty }.toString(), 14) }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("المجموع", 17, bold = true); T(money(st.total), 17, bold = true) }
    }
    PrimaryBtn("متابعة الدفع", "card") { st.error = ""; st.method = st.pi("pay", 0); st.go("checkout") }
}

@Composable private fun Mini(s: String, f: () -> Unit) = Box(Modifier.size(26.dp).card(7.dp, C.Sel).click(f), Alignment.Center) { T(s, 14) }

// ---------------- إتمام الطلب ----------------
@Composable
fun CheckoutScreen(st: AppState) = Page {
    var confirm by remember { mutableStateOf(false) }
    Header("إتمام الطلب", { st0(st) })
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("المنتج", "الدفع", "التأكيد").forEachIndexed { i, l ->
            val done = i == 0; val on = i == 1
            Box(Modifier.size(26.dp).clip(CircleShape).background(if (done) C.Ok else if (on) C.P else C.Card).border(1.dp, if (done || on) Color.Transparent else C.Line, CircleShape), Alignment.Center) { if (done) Ico("check", Color.White, 14.dp, 3f) else T((i + 1).toString(), 12, if (on) Color.White else C.Muted, true) }
            Spacer(Modifier.width(6.dp)); T(l, 12, if (done || on) C.Text else C.Muted, done || on)
            if (i < 2) Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (i == 0) C.Ok else C.Line))
        }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(20.dp).padding(12.dp)) {
        st.cart.forEachIndexed { i, c ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                Logo(c.logo, 42.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { T(c.name, 14, bold = true, maxLines = 1); T("${c.period} • الكمية ${c.qty}", 11, C.Muted, maxLines = 1) }
                T(money(c.price * c.qty), 14, bold = true)
            }
            if (i < st.cart.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
        }
    }
    LaunchedEffect(Unit) { if (st.receiver.isEmpty()) st.receiver = st.user?.name ?: "" }
    T("اسم المستلم", 15, bold = true, modifier = Modifier.padding(bottom = 8.dp))
    Field(st.receiver, "اسم الشخص الذي سيستلم الطلب") { st.receiver = it.take(40) }
    T("رقم التواصل", 15, bold = true, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
    Field(st.phone, "07XXXXXXXXX", kb = androidx.compose.ui.text.input.KeyboardType.Phone) { st.phone = it.filter { c -> c.isDigit() || c == '+' } }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF0A63E0), Color(0xFF5E5CE6)))).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column { T("رصيد محفظتك", 11, Color.White.copy(alpha = .8f)); T(money(st.balance), 22, Color.White, true) }
        if (st.balance >= st.total) Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .22f)).padding(horizontal = 10.dp, vertical = 4.dp)) { T("يكفي للطلب ✓", 11, Color.White, true) }
        else Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = .25f)).padding(horizontal = 10.dp, vertical = 4.dp)) { T("الرصيد لا يكفي", 11, Color.White, true) }
    }
    T("طريقة الدفع", 15, bold = true, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
    listOf(Triple("wallet", "الدفع من محفظتي", "رصيدك ${money(st.balance)}"), Triple("star", "الدفع بالنقاط", if (st.cart.any { it.pts <= 0 }) "غير متاح لبعض الخدمات • نقاطك ${num(st.points)}" else "نقاطك ${num(st.points)} • المطلوب ${num(st.totalPts)}"), Triple("bank", "دفع خارجي عبر المسؤول", "يُنفَّذ الطلب بعد تأكيد المسؤول للدفع"), Triple("card", "الدفع التلقائي عبر ماستر كي", "قريباً")).forEachIndexed { i, (ic, l, sub) ->
        val on = st.method == i; val soon = i == 3
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).alpha(if (soon) .45f else 1f).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { if (!soon) st.method = i else st.say("الدفع التلقائي عبر ماستر كي قريباً") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            val g = when (ic) { "wallet" -> listOf(Color(0xFF7CC0FF), Color(0xFF0A63E0)); "star" -> listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A)); "bank" -> listOf(Color(0xFF30D158), Color(0xFF0E9F4E)); else -> listOf(Color(0xFFBF5AF2), Color(0xFF6B3BEF)) }
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(g)), Alignment.Center) { Ico(ic, Color.White, 24.dp) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Row(verticalAlignment = Alignment.CenterVertically) { T(l, 15, bold = true); if (i == 0) { Spacer(Modifier.width(8.dp)); Box(Modifier.clip(RoundedCornerShape(8.dp)).background(C.Ok.copy(alpha = .2f)).padding(horizontal = 7.dp, vertical = 2.dp)) { T("فوري", 10, C.Ok, true) } } }; T(sub, 12, C.Muted) }
            if (soon) Box(Modifier.clip(RoundedCornerShape(8.dp)).background(C.Warn.copy(alpha = .25f)).padding(horizontal = 9.dp, vertical = 3.dp)) { T("قريباً", 12, C.Warn, true) } else Box(Modifier.size(22.dp).clip(CircleShape).background(if (on) C.P else Color.Transparent).border(2.dp, if (on) C.P else C.Muted, CircleShape), Alignment.Center) { if (on) Ico("check", Color.White, 13.dp, 3f) }
        }
    }
    if (st.method == 2 && st.cs("payInfo").isNotEmpty()) T(st.cs("payInfo"), 12, C.Sub, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).card(12.dp).padding(12.dp))
    if (st.method == 2) {
        val ctx2 = LocalContext.current
        val msg = "مرحباً، أريد إتمام طلب بالدفع الخارجي.\nالمنتجات: " + st.cart.joinToString("، ") { it.name + " ×" + it.qty } + "\nالمبلغ: " + money(st.total) + "\nالمستلم: " + st.receiver
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(14.dp).padding(14.dp)) {
            T("الدفع الخارجي عبر المسؤول", 15, bold = true, modifier = Modifier.padding(bottom = 10.dp))
            listOf("حوّل المبلغ حسب بيانات الدفع أعلاه", "أرسل الرسالة وصورة الإيصال للمسؤول", "ينفّذ المسؤول طلبك بعد التأكد").forEachIndexed { i, l ->
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(C.P.copy(alpha = .2f)), Alignment.Center) { T((i + 1).toString(), 12, C.PSoft, true) }
                    Spacer(Modifier.width(10.dp)); T(l, 13, C.Sub)
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(12.dp)).background(C.Bg).border(1.dp, C.Line, RoundedCornerShape(12.dp)).padding(12.dp)) { T("الرسالة", 11, C.Muted); T(msg, 12, C.Text, modifier = Modifier.padding(top = 4.dp)) }
            Spacer(Modifier.height(10.dp))
            PrimaryBtn("نسخ الرسالة وفتح المحادثة", "chat") {
                (ctx2.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("msg", msg))
                if (st.adminUid.isNotEmpty()) { st.say("تم نسخ الرسالة"); st.go("chat", st.adminUid) } else st.say("المسؤول غير متاح الآن")
            }
        }
    }
    var code by remember { mutableStateOf(st.couponCode) }; var cerr by remember { mutableStateOf("") }
    T("كود الخصم", 15, bold = true, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Field(code, "أدخل كود الخصم") { code = it.trim().uppercase() } }; Spacer(Modifier.width(8.dp))
        Box(Modifier.height(50.dp).clip(RoundedCornerShape(12.dp)).background(C.Btn).click { if (st.couponPct > 0) { st.clearCoupon(); code = ""; cerr = "" } else st.applyCoupon(code) { e -> cerr = e ?: "" } }.padding(horizontal = 16.dp), Alignment.Center) { T(if (st.couponPct > 0) "إزالة" else "تطبيق", 14, Color.White, true) }
    }
    if (st.couponPct > 0) T("تم تطبيق خصم ${st.couponPct}%", 13, C.Ok, true, Modifier.padding(top = 6.dp)) else if (cerr.isNotEmpty()) T(cerr, 12, C.Danger, modifier = Modifier.padding(top = 6.dp))
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).card(20.dp).padding(14.dp)) {
        if (st.couponPct > 0) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.SpaceBetween) { T("خصم الكوبون", 13, C.Sub); T("${st.couponPct}%", 13, C.Ok, true) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { T("الإجمالي", 16, bold = true); T(if (st.method == 1) "${num(st.totalPts)} نقطة" else money(st.total), 20, bold = true) }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Ico("shield", C.Ok, 14.dp); Spacer(Modifier.width(5.dp)); T("دفع آمن ومحمي", 11, C.Muted) }
    }
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(vertical = 6.dp))
    PrimaryBtn(if (st.busy) "جاري التنفيذ..." else if (confirm) "اضغط مرة أخرى للتأكيد" else "تأكيد الدفع", "check") {
        if (st.busy) return@PrimaryBtn
        if (st.pb("confirmBuy") && !confirm) { confirm = true; return@PrimaryBtn }
        st.busy = true; st.checkout { e -> st.busy = false; confirm = false; if (e == null) { st.error = ""; st.go("orderreceipt") } else st.error = e }
    }
}

@Composable
fun SuccessScreen(st: AppState) = Page {
    Spacer(Modifier.height(50.dp))
    Box(Modifier.align(Alignment.CenterHorizontally).size(110.dp).shadow(24.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(C.Btn), Alignment.Center) { Ico("check", Color.White, 62.dp, 3f) }
    T("تمت العملية بنجاح", 26, bold = true, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), align = TextAlign.Center)
    if (st.lastOrder.isNotEmpty()) Column(Modifier.fillMaxWidth().card(14.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { T("رقم الطلب", 13, C.Muted); T(st.lastOrder, 20, bold = true) }
    T("ستجد تفاصيل الطلب وحالته في قسم (طلباتي).", 14, C.Sub, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), align = TextAlign.Center)
    PrimaryBtn("متابعة طلباتي") { st.otab = 0; st.reset("orders") }
    Spacer(Modifier.height(12.dp))
    PrimaryBtn("العودة إلى الرئيسية", outline = true) { st.reset("home") }
}

// ---------------- طلباتي ----------------
@Composable
fun OrdersScreen(st: AppState) = Page {
    Header("طلباتي", { st.reset("home") })
    Tabs(listOf("الكل", "قيد التنفيذ", "مكتمل", "ملغي"), st.otab) { st.otab = it }
    val f = listOf("", "قيد التنفيذ", "مكتمل", "ملغي")[st.otab]
    val l = st.orders.filter { f.isEmpty() || it.status == f || (f == "قيد التنفيذ" && it.status == "بانتظار الدفع") }
    if (l.isEmpty()) T("لا توجد طلبات", 15, C.Muted, modifier = Modifier.fillMaxWidth().padding(50.dp), align = TextAlign.Center)
    l.forEach { o ->
        val col = when (o.status) { "مكتمل" -> C.Ok; "ملغي" -> C.Danger; else -> C.Warn }
        val flatO = D.fam == 2 || D.fam == 3
        Column(Modifier.fillMaxWidth().padding(bottom = if (flatO) 4.dp else 12.dp).then(if (flatO) Modifier.background(Color.Transparent) else if (D.fam == 1 || D.fam == 5) Modifier.card(24.dp, C.Card, col.copy(alpha = .55f)) else if (D.fam == 4) Modifier.card(14.dp, C.Card, col.copy(alpha = .5f)) else Modifier.card()).padding(if (flatO) 2.dp else 12.dp)) {
            if (D.fam == 1 || D.fam == 5) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(99.dp)).background(col.copy(alpha = .18f)).padding(horizontal = 12.dp, vertical = 6.dp), Arrangement.SpaceBetween) { T(o.status, 12, col, true); T(money(o.total), 13, bold = true) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrderThumb(st, o, 58.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(ltr(o.code.ifEmpty { o.id }), 12, C.Muted); T(o.name, 15, bold = true, modifier = Modifier.padding(vertical = 2.dp))
                    T("${o.period} × ${o.qty} • ${money(o.total)}", 12, C.Sub); Row { T("الحالة: ", 12, C.Muted); T(o.status, 12, col, true) }
                }
            }
            if (o.receiver.isNotEmpty()) Row(Modifier.padding(top = 8.dp)) { Ico("user", C.Muted, 16.dp); Spacer(Modifier.width(6.dp)); T("المستلم: " + o.receiver, 12, C.Sub); Spacer(Modifier.width(10.dp)); T(deliveryLabel(o.delivery).substringBefore(" ("), 12, C.PSoft) }
            if (o.delivered.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(C.Sel).padding(10.dp)) {
                T("بيانات الاستلام", 11, C.Muted)
                val txt = o.delivered.lines().filter { !it.startsWith("FILE:") }.joinToString("\n"); val fl = o.delivered.lines().firstOrNull { it.startsWith("FILE:") }?.removePrefix("FILE:")
                if (txt.isNotEmpty()) Text(txt, color = C.Text, fontSize = 14.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                if (fl != null) { val ctx = LocalContext.current
                    Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.Btn).click { st.run { runCatching { openDeliveredFile(ctx, fl) }.onFailure { st.say("تعذّر فتح الملف") } } }.padding(11.dp), Arrangement.Center, Alignment.CenterVertically) { Ico("download", Color.White, 20.dp); Spacer(Modifier.width(8.dp)); T("تحميل: " + fl.substringAfter("|"), 13, Color.White, true, maxLines = 1) } }
            }
            if (o.link.isNotEmpty()) Row(Modifier.padding(top = 8.dp)) { Ico("globe", C.Muted, 16.dp); Spacer(Modifier.width(6.dp)); T(o.link, 12, C.PSoft, maxLines = 1) }
            T("عرض الإيصال", 13, C.PSoft, true, Modifier.padding(top = 10.dp).click { st.lastReceipt = JSONObject().put("code", o.code.ifEmpty { o.id }).put("ts", o.ts).put("total", o.total).put("pts", o.pts).put("method", o.method).put("receiver", o.receiver).put("name", st.user?.name ?: "").put("lines", org.json.JSONArray().put(JSONObject().put("name", o.name).put("period", o.period).put("qty", o.qty).put("link", o.link))); st.go("orderreceipt") })
            if (o.status == "بانتظار الدفع") T("إلغاء الطلب", 13, C.Danger, true, Modifier.padding(top = 10.dp).click { st.cancelOrder(o) })
            if (flatO) Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(1.dp).background(C.Line))
        }
    }
}

// ---------------- نشر إعلان ----------------
@Composable
fun PublishScreen(st: AppState) = Page {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { runCatching { imageToBase64(ctx, uri, 480, false) }.onSuccess { st.pImg = it } }
    }
    Header("نشر إعلان جديد", { st0(st) })
    T("نوع الإعلان", 15, bold = true, modifier = Modifier.padding(bottom = 8.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        listOf("user" to "حسابات", "layers" to "خدمات", "cube" to "منتجات", "game" to "ألعاب", "more" to "أخرى").forEachIndexed { i, (ic, l) ->
            val on = st.otype == i
            Column(Modifier.weight(1f).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { st.otype = i }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico(ic, iconColor(ic), 26.dp); T(l, 12, modifier = Modifier.padding(top = 6.dp)) }
        }
    }
    SectionLabel("عنوان الإعلان"); Field(st.pTitle, "مثال: حساب ببجي مستوى عالي") { st.pTitle = it }
    SectionLabel("وصف الإعلان"); Field(st.pDesc, "اكتب تفاصيل الإعلان بدقة ...", height = 96) { st.pDesc = it }
    SectionLabel("السعر")
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f)) { Field(st.pPrice, "أدخل السعر", kb = androidx.compose.ui.text.input.KeyboardType.Number) { st.pPrice = it.filter(Char::isDigit).take(9) } }
        Spacer(Modifier.width(8.dp)); Box(Modifier.width(60.dp).height(50.dp).card(12.dp), Alignment.Center) { T(CUR, 13, C.Muted) }
    }
    SectionLabel("إضافة صورة")
    val bmp = remember(st.pImg) { if (st.pImg.isNotEmpty()) base64ToBitmap(st.pImg)?.asImageBitmap() else null }
    Column(Modifier.fillMaxWidth().height(120.dp).card(14.dp).click { pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Arrangement.Center, Alignment.CenterHorizontally) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else { Ico("image", size = 34.dp, width = 1.5f); T("اضغط لإضافة صورة", 14, C.Sub, modifier = Modifier.padding(top = 8.dp)) }
    }
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
    Spacer(Modifier.height(16.dp))
    PrimaryBtn("نشر الإعلان", "send") { val e = st.publish(); if (e == null) { st.error = ""; st.cat = ""; st.sort = 1; st.reset("browse") } else st.error = e }
}

/** إعلان الإدارة: يظهر بملء الشاشة مباشرة والخلفية هي الإعلان، ويُغلق بعلامة X */
@Composable
fun BroadcastOverlay(st: AppState, id: String, b: org.json.JSONObject) {
    val img = remember(id) { b.optString("img").takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it)?.asImageBitmap() } }
    Box(Modifier.fillMaxSize().background(C.Bg).click {}) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(C.Banner), Alignment.Center) { Logo(b.optString("logo", "c:!").ifEmpty { "c:!" }, 150.dp) }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .85f)), startY = 900f)))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) { Ico("megaphone", Color.White, 18.dp); Spacer(Modifier.width(6.dp)); T("إعلان من الإدارة", 12, Color.White.copy(alpha = .8f), true) }
            T(b.optString("title"), 26, Color.White, true, Modifier.padding(top = 8.dp), TextAlign.Center)
            T(b.optString("text"), 15, Color.White.copy(alpha = .9f), modifier = Modifier.padding(top = 6.dp), align = TextAlign.Center)
            if (b.optString("details").isNotEmpty()) T(b.optString("details"), 12, Color.White.copy(alpha = .75f), modifier = Modifier.padding(top = 6.dp), align = TextAlign.Center, maxLines = 4)
            Spacer(Modifier.height(18.dp))
            PrimaryBtn("متابعة إلى المتجر") { st.deleteBroadcastLocal(id) }
        }
        var vid by remember { mutableStateOf<String?>(null) }
        if (b.optString("vid").isNotEmpty()) Box(Modifier.align(Alignment.Center).size(78.dp).clip(CircleShape).background(Color.Black.copy(alpha = .55f)).border(2.dp, Color.White, CircleShape).click { st.run { vid = Db.obj("media/${b.optString("vid")}")?.optString("d") } }, Alignment.Center) { Ico("play", Color.White, 40.dp) }
        vid?.let { MediaDialog("video", it) { vid = null } }
        Box(Modifier.align(Alignment.TopEnd).padding(16.dp).size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .5f), CircleShape).click { st.deleteBroadcastLocal(id) }, Alignment.Center) { Ico("close", Color.White, 24.dp, 3.2f) }
    }
}

@Composable
fun OrderThumb(st: AppState, o: Order, size: androidx.compose.ui.unit.Dp) {
    val p = st.products.firstOrNull { it.id == o.pid }
    if (p != null) ProdLogo(p, size) else Logo(o.logo, size)
}

/** تنزيل الملف المرفق بالمنتج (مثل APK) من التخزين السحابي ثم فتحه */
suspend fun openDeliveredFile(ctx: android.content.Context, ref: String) {
    val mid = ref.substringBefore("|"); val name = ref.substringAfter("|").ifEmpty { "file" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val d = Db.obj("media/$mid")?.optString("d").orEmpty(); if (d.isEmpty()) throw AuthException("الملف غير موجود")
    val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { val dir = ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)!!; java.io.File(dir, name).also { it.writeBytes(android.util.Base64.decode(d, android.util.Base64.DEFAULT)) } }
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fp", f)
    val mime = if (name.endsWith(".apk", true)) "application/vnd.android.package-archive" else (android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "*/*")
    if (mime.contains("android.package") && !ctx.packageManager.canRequestPackageInstalls()) { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return }
    ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** شاشة خدمة الرشق: الرابط والكمية والسعر المباشر */
@Composable
fun BoostScreen(st: AppState) = Page {
    val p = st.product(st.sel); val o = p.opts.getOrNull(st.boostIdx) ?: run { st.back(); return@Page }
    var link by remember { mutableStateOf("") }; var qty by remember { mutableStateOf(if (o.min > 0) o.min.toString() else "") }; var err by remember { mutableStateOf("") }
    val q = qty.toIntOrNull() ?: 0
    val price = if (q > 0) (o.price.toLong() * q / o.unit.coerceAtLeast(1)).coerceAtMost(2_000_000_000L).toInt() else 0
    Header(p.name, { st.back() })
    Column(Modifier.fillMaxWidth().card(20.dp).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)), Alignment.Center) { ProdLogo(p, 56.dp) }; Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { T(o.name, 17, bold = true); T(p.name + " • " + p.seller, 12, C.Muted) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            Chp(money(o.price) + if (o.unit > 0) " / " + num(o.unit) else "", C.PSoft)
            if (o.min > 0 || o.max > 0) Chp("الكمية " + num(o.min) + " – " + num(o.max), C.Sub)
            if (o.pts > 0) Chp(num(o.pts) + " نقطة", C.Warn)
            Chp("يتطلب رابط", C.Muted); Chp("ضمان العمل", C.Ok)
        }
    }
    if (p.sub.isNotEmpty() || p.bullets.any { it != p.name }) Column(Modifier.fillMaxWidth().padding(top = 10.dp).card(18.dp).padding(14.dp)) {
        T("تفاصيل الخدمة", 14, bold = true)
        if (p.sub.isNotEmpty()) T(p.sub, 13, C.Sub, modifier = Modifier.padding(top = 6.dp))
        p.bullets.filter { it != p.name }.forEach { b -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ico("check", C.Ok, 15.dp, 3f); Spacer(Modifier.width(8.dp)); T(b, 13, C.Sub) } }
    }
    SectionLabel(o.hint.ifEmpty { "رابط المنشور / الستوري / الفيديو" }, 14)
    Field(link, "الصق الرابط هنا", kb = androidx.compose.ui.text.input.KeyboardType.Uri) { link = it.trim() }
    SectionLabel("الكمية المطلوبة", 12)
    Field(qty, "اكتب الكمية", kb = androidx.compose.ui.text.input.KeyboardType.Number) { qty = it.filter(Char::isDigit).take(9) }
    if (o.min > 0) Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
        listOf(o.min, o.min * 5, o.min * 10, o.max).filter { it > 0 && (o.max == 0 || it <= o.max) }.distinct().take(4).forEach { v -> Box(Modifier.weight(1f).card(12.dp, if (q == v) C.Sel else C.Card, if (q == v) C.P else C.Line).click { qty = v.toString() }.padding(vertical = 9.dp), Alignment.Center) { T(num(v), 12, bold = q == v) } }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp).card(14.dp).padding(14.dp), Arrangement.SpaceBetween) { T("المجموع", 16, bold = true); T(if (price > 0) money(price) else "—", 16, C.Ok, true) }
    if (err.isNotEmpty()) T(err, 13, C.Danger, modifier = Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(14.dp))
    PrimaryBtn("إضافة إلى السلة", "cart") {
        if (link.length < 5) { err = "أدخل الرابط المطلوب"; return@PrimaryBtn }
        if (q <= 0 || (o.min > 0 && q < o.min) || (o.max > 0 && q > o.max)) { err = "الكمية يجب أن تكون بين ${num(o.min)} و ${num(o.max)}"; return@PrimaryBtn }
        st.addBoost(p, o, q, link); st.say("تمت إضافة الخدمة إلى السلة"); st.back()
    }
}

/** إيصال الاشتراك مباشرة بعد الشراء */
@Composable
fun OrderReceiptScreen(st: AppState) = Page {
    val r = st.lastReceipt ?: run { st.reset("home"); return@Page }
    val ctx = LocalContext.current
    val method = r.optInt("method"); val lines = r.optJSONArray("lines") ?: org.json.JSONArray()
    val amountTxt = if (method == 1) "${num(r.optInt("pts"))} نقطة" else money(r.optInt("total"))
    fun shareText(): String = buildString {
        append("إيصال اشتراك — متجري\nرقم الطلب: ${r.optString("code")}\n")
        for (i in 0 until lines.length()) { val l = lines.getJSONObject(i); append("الخدمة: ${l.optString("name")} — ${l.optString("period")}" + (if (l.optInt("qty") > 1) " ×${l.optInt("qty")}" else "") + "\n"); if (l.optString("link").isNotEmpty()) append("الرابط: ${l.optString("link")}\n") }
        append("المبلغ: $amountTxt\nالتاريخ: ${fmtDate(r.optLong("ts"))}")
    }
    Header("إيصال الاشتراك", { st.reset("home") })
    Column(Modifier.fillMaxWidth().card(22.dp).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(C.Ok.copy(alpha = .18f)), Alignment.Center) { Box(Modifier.size(52.dp).clip(CircleShape).background(C.Ok), Alignment.Center) { Ico("check", Color.White, 30.dp, 3.2f) } }
        T("تم الاشتراك بنجاح", 16, C.Ok, true, Modifier.padding(top = 12.dp))
        T(amountTxt, 30, bold = true, modifier = Modifier.padding(top = 4.dp))
        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(1.dp).background(C.Line))
        for (i in 0 until lines.length()) { val l = lines.getJSONObject(i)
            ReceiptRow("المنتج", l.optString("name")); ReceiptRow("الخدمة", l.optString("period") + if (l.optInt("qty") > 1) " ×${l.optInt("qty")}" else "")
            if (l.optString("link").isNotEmpty()) ReceiptRow("الرابط", l.optString("link"), true) }
        if (r.optString("receiver").isNotEmpty()) ReceiptRow("المستلم", r.optString("receiver"))
        ReceiptRow("طريقة الدفع", listOf("الرصيد", "النقاط", "دفع خارجي")[method.coerceIn(0, 2)])
        ReceiptRow("التاريخ والوقت", fmtDate(r.optLong("ts")))
        ReceiptRow("اسم الحساب", r.optString("name"))
        ReceiptRow("الرقم المرجعي", ltr(r.optString("code")), true)
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(1.dp).background(C.Line))
        Barcode(r.optString("code").filter(Char::isDigit).padEnd(12, '0').take(12), Modifier.fillMaxWidth().height(44.dp), C.Text)
    }
    Spacer(Modifier.height(14.dp))
    if (!st.isAdmin) PrimaryBtn("مشاركة للمسؤول", "chat") {
        st.run { if (st.adminUid.isEmpty()) st.adminUid = Db.str("meta/adminUid") ?: ""
            if (st.adminUid.isEmpty()) { st.say("حساب المسؤول غير متاح"); return@run }
            st.sendMsg(st.adminUid, "المسؤول", shareText(), notify = true); st.go("chat", st.adminUid) }
    }
    Spacer(Modifier.height(10.dp))
    PrimaryBtn("مشاركة الإيصال", "share", outline = true) { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, shareText()), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
fun Chp(text: String, c: Color) = Box(Modifier.clip(RoundedCornerShape(9.dp)).background(c.copy(alpha = .16f)).padding(horizontal = 10.dp, vertical = 4.dp)) { T(text, 11, c, true, maxLines = 1) }
