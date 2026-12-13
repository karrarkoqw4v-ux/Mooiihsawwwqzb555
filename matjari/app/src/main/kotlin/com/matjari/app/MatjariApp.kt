package com.matjari.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text

class AppState {
    var screen by mutableStateOf("splash")
    val stack = mutableListOf<String>()
    val cart = mutableStateListOf(
        CartLine("netflix", "حساب Netflix مشترك", "شهر واحد", 10000, 1),
        CartLine("gpt", "اشتراك ChatGPT Plus", "شهر واحد", 45000, 1),
    )
    var dur by mutableIntStateOf(0)
    var qty by mutableIntStateOf(1)
    var method by mutableIntStateOf(0)
    var otype by mutableIntStateOf(0)
    var tab by mutableIntStateOf(0)
    var otab by mutableIntStateOf(1)
    var title by mutableStateOf("")
    var desc by mutableStateOf("")
    var price by mutableStateOf("")
    var user by mutableStateOf<User?>(null)
    var authMode by mutableStateOf("login")
    var busy by mutableStateOf(false)
    var error by mutableStateOf("")
    lateinit var cfg: AuthConfig
    lateinit var store: SessionStore

    fun go(s: String) { if (s != screen) { stack.add(screen); screen = s } }
    fun reset(s: String) { stack.clear(); screen = s }
    fun back(): Boolean { if (stack.isEmpty()) return false; screen = stack.removeAt(stack.lastIndex); return true }
    val total get() = cart.sumOf { it.price * it.qty }
}

@Composable
fun MatjariApp() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val st = remember { AppState().also { it.cfg = AuthConfig(ctx); it.store = SessionStore(ctx) } }
    LaunchedEffect(Unit) {
        // دخول تلقائي إذا في جلسة محفوظة
        st.store.load()?.let { saved ->
            st.user = saved; st.reset("home")
            if (st.cfg.ready) runCatching { Auth.refresh(st.cfg, saved) }.onSuccess { st.user = it; st.store.save(it) }
        }
    }
    BackHandler(enabled = st.stack.isNotEmpty()) { st.back() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(Modifier.fillMaxSize().background(C.Bg).background(C.Screen).systemBarsPadding().imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (st.screen) {
                    "splash" -> SplashScreen(st)
                    "home" -> HomeScreen(st)
                    "products" -> ProductsScreen(st)
                    "product" -> ProductScreen(st)
                    "qty" -> QtyScreen(st)
                    "cart" -> CartScreen(st)
                    "checkout" -> CheckoutScreen(st)
                    "success" -> SuccessScreen(st)
                    "orders" -> OrdersScreen(st)
                    "publish" -> PublishScreen(st)
                    "auth" -> AuthScreen(st)
                    "profile" -> ProfileScreen(st)
                }
            }
            if (st.screen in listOf("home", "products", "orders", "profile")) BottomNav(st.screen) { st.reset(it) }
        }
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), content = content)
}

// ---------------- الترحيب ----------------
@Composable
fun SplashScreen(st: AppState) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(48.dp))
        AppLogo(150.dp)
        Spacer(Modifier.height(4.dp))
        T("متجري", 52, bold = true)
        Spacer(Modifier.height(8.dp))
        T("منصة نشر وبيع الحسابات والخدمات\nوالمنتجات بكل آمان وسهولة", 16, Color(0xFFDDDDDD), align = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            for ((ic, l) in listOf("store" to "متجر متكامل", "bolt" to "نشر سريع", "shield" to "معاملات آمنة")) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp).card(16.dp), Alignment.Center) { Ico(ic, C.PSoft, 28.dp) }
                    T(l, 13, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        Spacer(Modifier.height(44.dp))
        PrimaryBtn("إنشاء حساب") { st.authMode = "signup"; st.error = ""; st.go("auth") }
        Spacer(Modifier.height(12.dp))
        PrimaryBtn("تسجيل الدخول", outline = true) { st.authMode = "login"; st.error = ""; st.go("auth") }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(C.Line))
            T("أو المتابعة عبر", 13, C.Muted, modifier = Modifier.padding(horizontal = 10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(C.Line))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            val scope = rememberCoroutineScope(); val ctx = androidx.compose.ui.platform.LocalContext.current
            for (s in listOf("G", "send", "")) {
                Box(Modifier.weight(1f).height(48.dp).card(12.dp).click { if (s == "G") googleLogin(st, scope, ctx) }, Alignment.Center) {
                    when (s) {
                        "G" -> Text("G", color = Color(0xFF4285F4), fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        "send" -> Ico("send", size = 24.dp)
                        else -> Text("", color = Color.White, fontSize = 22.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

// ---------------- الرئيسية ----------------
@Composable
fun HomeScreen(st: AppState) = Page {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconBtn("user", bg = C.Sel, onClick = { st.go("profile") })
        Row(verticalAlignment = Alignment.CenterVertically) { AppLogo(44.dp); Spacer(Modifier.width(6.dp)); T("متجري", 22, bold = true) }
        IconBtn("bell", dot = true)
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(14.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico("search", C.Muted); Spacer(Modifier.width(10.dp)); T("ابحث عن حسابات، خدمات، منتجات ...", 14, C.Muted)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF3A1FA8), Color(0xFF1C1450)))).border(1.dp, C.Line, RoundedCornerShape(18.dp)).padding(18.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Column {
            T("انشر إعلانك الآن", 21, bold = true)
            T("ووصل لآلاف العملاء", 14, Color(0xFFCFC8FF), modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            Row(Modifier.clip(RoundedCornerShape(10.dp)).background(C.P).click { st.go("publish") }.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico("plus", size = 18.dp); Spacer(Modifier.width(6.dp)); T("نشر إعلان", 14, bold = true)
            }
        }
        Bag3D()
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.Center) {
        for (i in 0..2) Box(Modifier.padding(horizontal = 3.dp).size(6.dp).clip(CircleShape).background(if (i == 2) Color.White else Color(0xFF4A4285)))
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(9.dp)) {
        for ((ic, l) in listOf("user" to "حسابات", "game" to "ألعاب", "grid" to "برامج", "layers" to "باقات", "cube" to "منتجات")) {
            Column(Modifier.weight(1f).card(14.dp).click { st.go("products") }.padding(top = 12.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ico(ic, C.PSoft, 26.dp); T(l, 12, Color(0xFFDDDDDD), modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T("أحدث الإعلانات", 18, bold = true)
        Row(Modifier.click { st.go("products") }, verticalAlignment = Alignment.CenterVertically) { Ico("chev", C.Muted, 16.dp); T("عرض الكل", 13, C.Muted) }
    }
    ADS.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
            row.forEach { ad -> AdCard(ad, Modifier.weight(1f)) { st.go("product") } }
        }
    }
}

@Composable
fun AdCard(ad: Ad, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.card(14.dp).click(onClick)) {
        Box(Modifier.fillMaxWidth().height(84.dp)) {
            Logo(ad.logo, 84.dp, fill = true)
            Box(Modifier.align(Alignment.TopStart).padding(6.dp).size(18.dp).clip(CircleShape).background(C.P), Alignment.Center) { Ico("check", size = 11.dp, width = 3f) }
        }
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            T(ad.title, 11, Color(0xFFE8E5FF)); T(ad.sub, 11, Color(0xFFE8E5FF), modifier = Modifier.heightIn(min = 30.dp))
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                T(money(ad.price), 12, bold = true); Ico("heart", C.Muted, 16.dp)
            }
        }
    }
}

// ---------------- المنتجات ----------------
@Composable
fun ProductsScreen(st: AppState) = Page {
    Header("المنتجات", { if (!st.back()) st.reset("home") }, right = "filter")
    Tabs(listOf("الكل", "الأحدث", "الأكثر مبيعاً"), st.tab) { st.tab = it }
    PRODS.forEach { p ->
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp).card().click { st.go("product") }.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Logo(p.logo, 72.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    T(p.name, 16, bold = true); T(p.sub, 12, C.Muted, modifier = Modifier.padding(top = 3.dp))
                    T(money(p.price), 16, bold = true, modifier = Modifier.padding(top = 8.dp))
                }
            }
            Ico("heart", C.Muted, 20.dp, modifier = Modifier.align(Alignment.TopStart))
            Row(Modifier.align(Alignment.BottomStart)) { T("★ ", 12, C.Warn); T(p.rating, 12, Color(0xFFDDDDDD)) }
        }
    }
}

// ---------------- تفاصيل المنتج ----------------
@Composable
fun ProductScreen(st: AppState) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF2A0F1A), Color(0xFF150F35)))).border(1.dp, C.Line, RoundedCornerShape(18.dp)), Alignment.Center) {
                Logo("netflix", 84.dp)
                Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) { IconBtn("share", 36.dp) }
                Box(Modifier.align(Alignment.TopStart).padding(10.dp)) { IconBtn("heart", 36.dp) }
            }
            T("حساب Netflix مشترك", 23, bold = true, modifier = Modifier.padding(top = 14.dp))
            T("حساب رسمي - كامل المزايا - مدة شهر", 13, C.Muted, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 4.dp)) { T("★ ", 13, C.Warn); T("4.9 (356)", 13, C.Muted) }
            T(money(10000), 30, bold = true, modifier = Modifier.padding(top = 10.dp, bottom = 14.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(8.dp)) {
                for ((ic, l) in listOf("bolt" to "تسليم سريع", "shield" to "100% آمن", "chat" to "ضمان العمل")) {
                    Column(Modifier.weight(1f).card(12.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Ico(ic, C.PSoft); T(l, 11, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
            T("تفاصيل المنتج", 17, bold = true, modifier = Modifier.padding(bottom = 6.dp))
            for (l in listOf("حساب مشترك Netflix رسمي.", "مدة الاشتراك: شهر كامل.", "مشاهدة بجودة عالية (4K).", "يعمل على جميع الأجهزة."))
                Row(Modifier.padding(vertical = 3.dp)) { T("• ", 14, C.P); T(l, 14, Color(0xFFDDDDDD)) }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryBtn("إضافة إلى السلة", modifier = Modifier.weight(1f)) { st.go("qty") }
            Box(Modifier.size(54.dp).card(14.dp).click { st.go("cart") }, Alignment.Center) { Ico("cart") }
        }
    }
}

// ---------------- اختيار الكمية والمدة ----------------
@Composable
fun QtyScreen(st: AppState) = Page {
    Column(Modifier.fillMaxWidth().card(22.dp, C.Bg2).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Spacer(Modifier.size(34.dp)); T("اختر الكمية والمدة", 17, bold = true)
            Box(Modifier.size(34.dp).click { st.back() }, Alignment.Center) { Ico("close", size = 20.dp) }
        }
        Row(Modifier.fillMaxWidth().card(16.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo("netflix", 44.dp); Spacer(Modifier.width(12.dp))
            Column { T("حساب Netflix مشترك", 15, bold = true); T("حساب رسمي - كامل المزايا", 12, C.Muted) }
        }
        SectionLabel("المدة")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            DURATIONS.forEachIndexed { i, (l, p) ->
                val on = st.dur == i
                Column(Modifier.weight(1f).card(12.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { st.dur = i }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    T(l, 12); T(money(p), 10, Color(0xFFCFC8FF), modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        SectionLabel("الكمية", 16)
        Row(Modifier.fillMaxWidth().card(14.dp).padding(10.dp), Arrangement.Center, Alignment.CenterVertically) {
            StepBtn("+") { st.qty++ }
            T(st.qty.toString(), 22, modifier = Modifier.padding(horizontal = 26.dp))
            StepBtn("−") { if (st.qty > 1) st.qty-- }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 14.dp).card(14.dp).padding(14.dp), Arrangement.SpaceBetween) {
            T("الإجمالي", 17, bold = true); T(money(DURATIONS[st.dur].second * st.qty), 17, bold = true)
        }
        PrimaryBtn("إضافة إلى السلة", "cart") {
            val d = DURATIONS[st.dur]
            st.cart.add(CartLine("netflix", "حساب Netflix مشترك", d.first, d.second, st.qty)); st.qty = 1
            st.go("cart")
        }
    }
}

@Composable
private fun StepBtn(s: String, onClick: () -> Unit) =
    Box(Modifier.size(46.dp, 42.dp).card(12.dp, Color(0xFF1F1950)).click(onClick), Alignment.Center) { T(s, 22) }

// ---------------- السلة ----------------
@Composable
fun CartScreen(st: AppState) = Page {
    Header("سلة التسوق", { if (!st.back()) st.reset("home") })
    if (st.cart.isEmpty()) T("السلة فارغة", 15, C.Muted, modifier = Modifier.fillMaxWidth().padding(60.dp), align = TextAlign.Center)
    st.cart.toList().forEachIndexed { i, c ->
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).card().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(c.logo, 60.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(c.name, 15, bold = true); T(c.period, 12, C.Muted)
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    MiniBtn("+") { st.cart[i] = c.copy(qty = c.qty + 1) }
                    T(c.qty.toString(), 14, modifier = Modifier.padding(horizontal = 10.dp))
                    MiniBtn("−") { if (c.qty > 1) st.cart[i] = c.copy(qty = c.qty - 1) }
                    Spacer(Modifier.weight(1f))
                    T(money(c.price * c.qty), 14, bold = true)
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.click { st.cart.removeAt(i) }) { Ico("trash", C.Danger) }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp).card().padding(14.dp)) {
        T("ملخص الطلب", 16, bold = true, modifier = Modifier.padding(bottom = 10.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("عدد المنتجات", 14, Color(0xFFDDDDDD)); T(st.cart.sumOf { it.qty }.toString(), 14) }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("المجموع", 17, bold = true); T(money(st.total), 17, bold = true) }
    }
    PrimaryBtn("متابعة الدفع", "card") { st.go("checkout") }
}

@Composable
private fun MiniBtn(s: String, onClick: () -> Unit) =
    Box(Modifier.size(26.dp).card(7.dp, Color(0xFF1F1950)).click(onClick), Alignment.Center) { T(s, 14) }

// ---------------- إتمام الطلب ----------------
@Composable
fun CheckoutScreen(st: AppState) = Page {
    Header("إتمام الطلب", { st.back() })
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.Center, Alignment.CenterVertically) {
        for (i in 1..3) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(if (i == 1) C.Sel else C.Card).border(1.5.dp, if (i == 1) C.P else C.Line, CircleShape), Alignment.Center) { T(i.toString(), 13) }
            if (i < 3) Box(Modifier.width(60.dp).height(2.dp).background(if (i == 1) C.P else C.Line))
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp), Arrangement.SpaceAround) { for (l in listOf("الدفع", "المراجعة", "التوصيل")) T(l, 12, C.Muted) }
    T("طريقة الدفع", 15, bold = true, modifier = Modifier.padding(bottom = 8.dp))
    listOf("wallet" to "الدفع داخل التطبيق (الرصيد)", "bank" to "تحويل بنكي", "card" to "زين كاش / آسيا حوالة", "chat" to "دفع عند التواصل مع البائع").forEachIndexed { i, (ic, l) ->
        val on = st.method == i
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(14.dp, if (on) Color(0xFF241A63) else C.Card, if (on) C.P else C.Line).click { st.method = i }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(ic, C.PSoft); Spacer(Modifier.width(12.dp)); T(l, 14, modifier = Modifier.weight(1f))
            Box(Modifier.size(22.dp).clip(CircleShape).background(if (on) C.P else Color.Transparent).border(2.dp, if (on) C.P else Color(0xFF5A4AA8), CircleShape), Alignment.Center) { if (on) Ico("check", size = 13.dp, width = 3f) }
        }
    }
    Spacer(Modifier.height(10.dp))
    PrimaryBtn("متابعة") { st.cart.clear(); st.go("success") }
}

// ---------------- نجاح ----------------
@Composable
fun SuccessScreen(st: AppState) = Page {
    Spacer(Modifier.height(50.dp))
    Box(Modifier.align(Alignment.CenterHorizontally).size(110.dp).clip(CircleShape).background(Color(0x337C4DFF)).border(3.dp, C.P, CircleShape), Alignment.Center) { Ico("check", size = 60.dp, width = 2.4f) }
    T("تم إنشاء طلبك بنجاح", 26, bold = true, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), align = TextAlign.Center)
    Column(Modifier.fillMaxWidth().card(14.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { T("رقم الطلب", 13, C.Muted); T("#ORD-78432", 20, bold = true) }
    T("تم إرسال طلبك إلى البائع، ستصلك التفاصيل خلال دقائق في قسم (طلباتي).", 14, Color(0xFFCCCCCC), modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), align = TextAlign.Center)
    PrimaryBtn("متابعة طلباتي") { st.reset("orders") }
    Spacer(Modifier.height(12.dp))
    PrimaryBtn("العودة إلى الرئيسية", outline = true) { st.reset("home") }
}

// ---------------- طلباتي ----------------
@Composable
fun OrdersScreen(st: AppState) = Page {
    Header("طلباتي", { st.reset("home") })
    Tabs(listOf("الكل", "قيد التنفيذ", "مكتمل", "ملغي"), st.otab) { st.otab = it }
    ORDERS.forEach { o ->
        val col = when (o.kind) { 1 -> C.Warn; 2 -> C.PSoft; else -> C.Ok }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).card().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(o.logo, 58.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(o.id, 12, C.Muted); T(o.name, 15, bold = true, modifier = Modifier.padding(vertical = 2.dp))
                Row { T("الحالة: ", 12, C.Muted); T(o.status, 12, col) }
            }
            Ico("chev", C.Muted)
        }
    }
}

// ---------------- نشر إعلان ----------------
@Composable
fun PublishScreen(st: AppState) = Page {
    Header("نشر إعلان جديد", { if (!st.back()) st.reset("home") })
    T("نوع الإعلان", 15, bold = true, modifier = Modifier.padding(bottom = 8.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        listOf("user" to "حسابات", "layers" to "خدمات", "cube" to "منتجات", "game" to "ألعاب", "more" to "أخرى").forEachIndexed { i, (ic, l) ->
            val on = st.otype == i
            Column(Modifier.weight(1f).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { st.otype = i }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ico(ic, size = 26.dp); T(l, 12, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
    SectionLabel("عنوان الإعلان"); Field(st.title, "مثال: حساب ببجي مستوى عالي") { st.title = it }
    SectionLabel("وصف الإعلان"); Field(st.desc, "اكتب تفاصيل الإعلان بدقة ...", 96) { st.desc = it }
    SectionLabel("السعر")
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.width(60.dp).height(48.dp).card(12.dp), Alignment.Center) { T("د.ع", 13, C.Muted) }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) { Field(st.price, "أدخل السعر", 0, true) { st.price = it.filter(Char::isDigit) } }
    }
    SectionLabel("إضافة صور")
    Column(Modifier.fillMaxWidth().height(120.dp).card(14.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Ico("image", size = 34.dp, width = 1.5f); T("اضغط لإضافة صور", 14, Color(0xFFDDDDDD), modifier = Modifier.padding(top = 8.dp)); T("(حتى 5 صور)", 12, C.Muted)
    }
    Spacer(Modifier.height(18.dp))
    PrimaryBtn("نشر الإعلان", "send") { st.title = ""; st.desc = ""; st.price = ""; st.go("success") }
}

@Composable
private fun Field(value: String, hint: String, height: Int = 0, number: Boolean = false, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().then(if (height > 0) Modifier.height(height.dp) else Modifier.height(48.dp)).card(12.dp).padding(13.dp)) {
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth(), textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(C.P),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = if (number) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Text),
            singleLine = height == 0,
        )
        if (value.isEmpty()) T(hint, 14, C.Muted)
    }
}
