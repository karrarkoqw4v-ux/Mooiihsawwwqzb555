package com.matjari.app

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
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// ---------------- صفحتي ----------------
@Composable
fun ProfileScreen(st: AppState) {
    val u = st.user ?: return
    val cb = remember(u.cover) { if (u.cover.isNotEmpty()) base64ToBitmap(u.cover)?.asImageBitmap() else null }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        val compact = D.fam == 2 || D.fam == 3; val tall = D.fam == 1 || D.fam == 5
        if (compact) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp, 14.dp, 16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.click { st.go("settings") }) { Avatar(u.avatar, u.name, 72.dp) }; Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Row(verticalAlignment = Alignment.CenterVertically) { T(u.name, 22, bold = true); if (st.isAdmin) { Spacer(Modifier.width(8.dp)); Badge("مسؤول") } }; T(ltr("@" + u.username), 13, C.Muted) }
                IconBtn("settings") { st.go("settings") }
            }
        } else {
            val topIn = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(Modifier.fillMaxWidth().height((if (tall) 210.dp else if (D.fam == 4) 110.dp else 150.dp) + topIn).then(if (tall) Modifier.clip(RoundedCornerShape(0.dp, 0.dp, 34.dp, 34.dp)) else Modifier).background(Brush.linearGradient(listOf(C.P, C.P2)))) {
                if (cb != null) Image(cb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.align(Alignment.TopStart).padding(start = 12.dp, end = 12.dp, top = 12.dp + topIn)) { IconBtn("settings", bg = Color.Black.copy(alpha = .35f), tint = Color.White) { st.go("settings") } }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!compact) {
                val off = if (tall) (-62).dp else (-48).dp
                Box(Modifier.offset(y = off).then(if (tall) Modifier.border(4.dp, C.Bg, CircleShape) else Modifier).click { st.go("settings") }) { Avatar(u.avatar, u.name, if (tall) 124.dp else 100.dp) }
                Row(Modifier.offset(y = off + 10.dp), verticalAlignment = Alignment.CenterVertically) { T(u.name, 22, bold = true); if (st.isAdmin) { Spacer(Modifier.width(8.dp)); Badge("مسؤول") } }
                T(ltr("@" + u.username), 13, C.Muted, modifier = Modifier.offset(y = off + 12.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = if (compact) 8.dp else 0.dp, bottom = 14.dp).then(if (tall) Modifier.offset(y = (-30).dp) else Modifier), Arrangement.spacedBy(if (compact) 4.dp else 10.dp)) {
                StatBox("الرصيد", money(st.balance), "wallet", Modifier.weight(1.7f)); StatBox("النقاط", num(st.points), "star", Modifier.weight(1f)); StatBox("الطلبات", st.orders.size.toString(), "cart", Modifier.weight(1f))
            }
            if (st.isAdmin) SettingRow("shield", "لوحة التحكم", "إدارة المتجر والمستخدمين والأموال") { st.go("admin") }
            SettingRow("settings", "الإعدادات", "الحساب، الأمان، المظهر، الإشعارات والمزيد") { st.go("settings") }
            SettingRow("cart", "طلباتي", "${st.orders.size} طلب") { st.otab = 0; st.go("orders") }
            SettingRow("chat", "الرسائل", if (st.unread > 0) "${st.unread} رسائل جديدة" else "محادثاتك الخاصة") { st.go("chats") }
            SettingRow("gift", "الهدايا اليومية", "نقاط مجانية مقابل مشاهدة الإعلانات") { st.go("gifts") }
            SettingRow("bolt", "اربح من الإعلانات", "شاهد واربح رصيداً") { st.go("earn") }
            SettingRow("heart", "المفضلة", "${st.favs.size} منتج") { st.cat = ""; st.query = ""; st.go("favs") }
            SettingRow("logout", "تسجيل الخروج", tint = C.Danger) { st.logout() }
            T(if (u.provider == "local") "الحساب محفوظ على هذا الجهاز" else "حساب سحابي • " + (if (u.provider == "google") "Google" else "اسم مستخدم"), 11, C.Muted, modifier = Modifier.padding(vertical = 14.dp))
        }
    }
}

@Composable
fun FavsScreen(st: AppState) = Page {
    Header("المفضلة", { st.back() })
    val l = st.products.filter { it.id in st.favs }
    if (l.isEmpty()) Empty("لا توجد منتجات في المفضلة")
    val n = cols()
    l.chunked(n).forEach { row -> Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) { row.forEach { p -> ProdCard(st, p, Modifier.weight(1f)) }; repeat(n - row.size) { Spacer(Modifier.weight(1f)) } } }
}

// ---------------- الإعدادات ----------------
@Composable
fun SettingsScreen(st: AppState) = Page {
    val u = st.user ?: return@Page; val ctx = LocalContext.current
    var confirm by remember { mutableStateOf("") }
    Header("الإعدادات", { st.back() })
    Row(Modifier.fillMaxWidth().card(16.dp).click { st.go("editprofile") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(u.avatar, u.name, 56.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { T(u.name, 17, bold = true); T(ltr("@" + u.username), 12, C.Muted); T(u.email.ifEmpty { "لم تضف بريداً إلكترونياً" }, 12, C.Sub) }
        Ico("edit", C.PSoft, 22.dp)
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(C.Banner).click { st.go("updates") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Ico("refresh", Color.White, 28.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T("التحديثات التلقائية", 16, Color.White, true); T("تحقق من وجود نسخة جديدة وحمّلها بالخلفية", 12, Color(0xFFE3DEFF)) } }
    Group("الحساب")
    SettingRow("user", "تعديل الاسم والبريد", "غيّر اسمك الظاهر وأضف بريدك") { st.go("editprofile") }
    SettingRow("camera", "الصورة الشخصية والخلفية", "غيّر صورتك وغلاف صفحتك") { st.editImages = true; st.go("setup") }
    SettingRow("lock", "تغيير كلمة المرور", "حدّث كلمة مرورك بشكل دوري") { st.error = ""; st.go("password") }
    SettingRow("chat", "الرسائل", if (st.unread > 0) "${st.unread} رسالة جديدة" else "محادثاتك مع المسؤول والمستخدمين") { st.go("chats") }
    SettingRow("card", "بطاقة المحفظة", "رقم البطاقة والباركود وتاريخ الانتهاء") { st.go("wallet") }
    Group("المظهر والعرض")
    SettingRow("grid", "التصاميم (36 تصميماً)", "غيّر القائمة والبطاقات والأزرار والألوان وعرض المنتجات") { st.go("looks") }
    T("حجم النص", 13, C.Muted, modifier = Modifier.padding(bottom = 8.dp))
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(16.dp).padding(8.dp)) {
        val sh = RoundedCornerShape(12.dp)
        Row(Modifier.fillMaxWidth().clip(sh).background(C.Bg).padding(4.dp), Arrangement.spacedBy(4.dp)) {
            listOf("صغير", "متوسط", "كبير", "كبير جداً").forEachIndexed { i, l ->
                val on = st.pi("font", 1) == i
                Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(9.dp)).background(if (on) C.P else Color.Transparent).click { st.setPi("font", i) }, Alignment.Center) { T(l, 12, if (on) Color.White else C.Muted, bold = on, maxLines = 1) }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(sh).border(1.dp, C.Line, sh).padding(14.dp)) {
            T("اشتراك Netflix — شهر", 16, bold = true); T("هكذا يظهر النص في المتجر والطلبات", 12, C.Muted, modifier = Modifier.padding(top = 3.dp))
        }
    }
    ToggleRow(st, "showUsd", "money", "عرض الرصيد بالدولار أيضاً", "يظهر تحت رصيدك في المحفظة")
    ToggleRow(st, "hideBalance", "eye", "إخفاء الرصيد", "تظهر النجوم بدل الأرقام في المحفظة", false)
    Group("الإشعارات والعروض")
    ToggleRow(st, "pushOn", "bell", "الإشعارات الفورية", "إشعار على جهازك فور نشر إعلان أو وصول رسالة (باسم التطبيق)")
    ToggleRow(st, "showBroadcast", "megaphone", "عرض إعلانات الإدارة", "تظهر في الصفحة الرئيسية ويمكنك إغلاقها")
    ToggleRow(st, "notifOrders", "bell", "تنبيهات الطلبات", "نقطة على الجرس عند وجود طلب قيد التنفيذ")
    ToggleRow(st, "notifChat", "chat", "تنبيهات الرسائل", "نقطة على أيقونة الرسائل عند وصول جديد")
    ToggleRow(st, "giftTip", "gift", "تذكير الهدايا اليومية", "بطاقة الهدايا في الصفحة الرئيسية")
    Group("الدفع والتسوق")
    T("طريقة الدفع الافتراضية", 13, C.Muted, modifier = Modifier.padding(bottom = 8.dp))
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { listOf("المحفظة", "النقاط", "دفع خارجي").forEachIndexed { i, l -> Chip(l, st.pi("pay", 0) == i) { st.setPi("pay", i); st.method = i } } }
    ToggleRow(st, "confirmBuy", "shield", "تأكيد قبل الشراء", "رسالة تأكيد عند إتمام الطلب")
    SettingRow("phone", "رقم التواصل المحفوظ", st.prefs.getString("phone", "")!!.ifEmpty { "يُحفظ تلقائياً عند أول طلب" }) { st.go("editprofile") }
    Group("الخصوصية")
    var allow by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { allow = Db.obj("users/${u.uid}")?.optBoolean("allowMsgs", true) ?: true }
    SettingRow("chat", "السماح بالرسائل الخاصة", "يمنع الآخرين من مراسلتك عند الإيقاف", trailing = { Toggle(allow) { allow = it; st.run { Db.put("users/${u.uid}/allowMsgs", it) } } }, onClick = { allow = !allow; st.run { Db.put("users/${u.uid}/allowMsgs", allow) } })
    SettingRow("lock", "رقم بطاقتك", "لا يراه إلا المسؤول، ولا يظهر لبقية المستخدمين")
    Group("البيانات والتخزين")
    SettingRow("heart", "مسح المفضلة", "${st.favs.size} منتج") { st.favs.clear(); st.prefs.edit().putStringSet("favs_" + u.uid, emptySet()).apply(); st.say("تم مسح المفضلة") }
    SettingRow("cart", "تفريغ السلة", "${st.cart.size} عنصر") { st.cart.clear(); st.say("تم تفريغ السلة") }
    SettingRow("megaphone", "إظهار إعلانات الإدارة المغلقة", "إعادة عرض ما أغلقته") { st.prefs.edit().remove("dismissed").apply(); st.setPb("showBroadcast", true); st.say("تمت الإعادة") }
    SettingRow("refresh", "تحديث البيانات الآن", "مزامنة كل شيء من الخادم") { st.run { st.refreshAll(); st.say("تم التحديث") } }
    Group("عن التطبيق")
    SettingRow("chat", "تواصل مع الدعم", "محادثة مباشرة مع المسؤول") { if (st.adminUid.isNotEmpty()) st.go("chat", st.adminUid) else st.say("المسؤول غير متاح الآن") }
    SettingRow("info", "عن متجري", "الإصدار 1.0 • " + if (st.cfg.cloud) "متصل بالسحابة" else "وضع الجهاز المحلي")
    SettingRow("globe", "اللغة", "العربية (الاتجاه من اليمين لليسار)")
    Group("منطقة الخطر")
    SettingRow("logout", "تسجيل الخروج", tint = C.Danger) { st.logout() }
    SettingRow("trash", "حذف بياناتي المحلية", "يمسح التفضيلات والمفضلة من الجهاز", tint = C.Danger) { if (confirm == "x") { st.prefs.edit().clear().apply(); st.favs.clear(); st.cart.clear(); st.say("تم المسح"); confirm = "" } else { confirm = "x"; st.say("اضغط مرة أخرى للتأكيد") } }
}

@Composable
fun EditProfileScreen(st: AppState) = Page {
    val u = st.user ?: return@Page
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(u.name) }; var email by remember { mutableStateOf(u.email) }; var phone by remember { mutableStateOf(st.phone) }
    var avatar by remember { mutableStateOf(u.avatar) }; var cover by remember { mutableStateOf(u.cover) }
    val pickAv = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) st.run { avatar = imageToBase64(ctx, uri, 400, true) } }
    val pickCv = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) st.run { cover = imageToBase64(ctx, uri, 1000, false) } }
    val img = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    Header("تعديل الملف الشخصي", { st.back() })
    val cb = remember(cover) { if (cover.isNotEmpty()) base64ToBitmap(cover)?.asImageBitmap() else null }
    Box(Modifier.fillMaxWidth().height(170.dp)) {
        Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(C.P2, C.P))).click { pickCv.launch(img) }, Alignment.Center) {
            if (cb != null) Image(cb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(99.dp)).background(Color.Black.copy(alpha = .4f)).padding(horizontal = 10.dp, vertical = 5.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Ico("image", Color.White, 14.dp); Spacer(Modifier.width(5.dp)); T("تغيير الغلاف", 11, Color.White, true) } }
        }
        Box(Modifier.align(Alignment.BottomCenter).click { pickAv.launch(img) }) {
            Avatar(avatar, name, 84.dp)
            Box(Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape).background(C.P), Alignment.Center) { Ico("image", Color.White, 15.dp) }
        }
    }
    Labeled("الاسم الظاهر", name) { name = it.take(30) }
    SectionLabel("اسم المستخدم", 8)
    Row(Modifier.fillMaxWidth().card(14.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Ico("lock", C.Muted, 18.dp); Spacer(Modifier.width(10.dp)); T("@" + u.username, 14, C.Sub, modifier = Modifier.weight(1f)); T("غير قابل للتغيير", 10, C.Muted) }
    Labeled("البريد الإلكتروني (اختياري)", email, "name@example.com", KeyboardType.Email) { email = it.trim() }
    Labeled("رقم التواصل", phone, "07XXXXXXXXX", KeyboardType.Phone) { phone = it.filter { c -> c.isDigit() || c == '+' } }
    SectionLabel("بطاقة المحفظة", 16)
    Row(Modifier.fillMaxWidth().card(18.dp).click { st.go("cardreq") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFFBF5AF2), Color(0xFF6B3BEF)))), Alignment.Center) { Ico("card", Color.White, 24.dp) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T("طلب تحديث البطاقة", 14, bold = true); T(if (st.cardId.length >= 4) "•••• " + st.cardId.takeLast(4) else "بطاقتك الحالية", 12, C.Muted) }
        Ico("backl", C.Muted, 18.dp)
    }
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(16.dp))
    PrimaryBtn("حفظ التغييرات") {
        if (name.trim().length < 2) { st.error = "أدخل اسماً صحيحاً"; return@PrimaryBtn }
        if (email.isNotEmpty() && !Auth.validEmail(email)) { st.error = "بريد إلكتروني غير صحيح"; return@PrimaryBtn }
        st.error = ""; st.phone = phone; st.prefs.edit().putString("phone", phone).apply(); st.saveProfile(name.trim(), email, avatar, cover); st.back()
    }
}

@Composable
fun CardReqScreen(st: AppState) = Page {
    val u = st.user ?: return@Page
    var reason by remember { mutableStateOf("") }; var details by remember { mutableStateOf("") }
    Header("طلب تحديث البطاقة", { st.back() })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF0A63E0), Color(0xFF5E5CE6)))).padding(18.dp)) {
        T("بطاقتك الحالية", 11, Color.White.copy(alpha = .8f))
        androidx.compose.material3.Text(st.cardId.chunked(4).joinToString("  ").let { if (it.length > 6) it.take(4) + "  ••••  ••••  " + st.cardId.takeLast(4) else it }, color = Color.White, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 10.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { T(u.name, 13, Color.White, true); T(st.cardExp, 13, Color.White.copy(alpha = .85f)) }
    }
    SectionLabel("معلوماتك", 14)
    Column(Modifier.fillMaxWidth().card(16.dp).padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { T("الاسم", 12, C.Muted); T(u.name, 13, bold = true) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) { T("اسم المستخدم", 12, C.Muted); T("@" + u.username, 13, bold = true) }
    }
    SectionLabel("سبب التحديث", 14)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        listOf("فقدان / سرقة", "اشتباه اختراق", "تغيير الرقم", "أخرى").forEach { r -> Chip(r, reason == r) { reason = r } }
    }
    Labeled("تفاصيل إضافية", details, "اكتب التفاصيل...", height = 110) { details = it.take(300) }
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 8.dp))
    T("عند موافقة المسؤول تُصدَر بطاقة جديدة وتتحدّث مباشرة داخل التطبيق.", 12, C.Muted, modifier = Modifier.padding(vertical = 10.dp))
    PrimaryBtn("إرسال الطلب للمسؤول", "send") {
        if (reason.isEmpty()) { st.error = "اختر سبب التحديث"; return@PrimaryBtn }
        st.error = ""; st.requestCardUpdate(reason, details) { st.back() }
    }
}

@Composable
fun PasswordScreen(st: AppState) = Page {
    val u = st.user ?: return@Page; val ctx = LocalContext.current
    var old by remember { mutableStateOf("") }; var n1 by remember { mutableStateOf("") }; var n2 by remember { mutableStateOf("") }
    Header("تغيير كلمة المرور", { st.back() })
    Labeled("كلمة المرور الحالية", old, "••••••", KeyboardType.Password, true) { old = it }
    Labeled("كلمة المرور الجديدة", n1, "6 أحرف على الأقل", KeyboardType.Password, true) { n1 = it }
    Labeled("تأكيد كلمة المرور الجديدة", n2, "أعدها مرة أخرى", KeyboardType.Password, true) { n2 = it }
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(16.dp))
    PrimaryBtn("تحديث كلمة المرور") {
        if (n1.length < 6) { st.error = "كلمة المرور 6 أحرف على الأقل"; return@PrimaryBtn }
        if (n1 != n2) { st.error = "كلمتا المرور غير متطابقتين"; return@PrimaryBtn }
        st.run { try { Auth.changePassword(st.cfg, ctx, u, old, n1); st.say("تم تغيير كلمة المرور"); st.back() } catch (e: Exception) { st.error = e.message ?: "خطأ" } }
    }
}
