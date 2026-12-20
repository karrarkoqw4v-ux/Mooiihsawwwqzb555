package com.jusoor.app

import kotlinx.coroutines.launch
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen() {
    val a = Store.m()
    var confirm by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    fun show(t: String) = q.isBlank() || t.contains(q)
    Column(Modifier.fillMaxSize()) {
        TopBar("الإعدادات والنشاط")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Field(q, { q = it }, "بحث", "search")
            Row(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(16.dp)).background(pal.s1).pressScale({ Store.go("editprofile") }, 0.98f).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(a.avatar, 56.dp)
                Column(Modifier.weight(1f)) { T(a.name, 16.sp, 800, maxLines = 1, lh = 1.3f); T("@${a.handle}", 13.sp, 400, pal.m, lh = 1.3f); T("تعديل الملف الشخصي", 12.5.sp, 700, Color(0xFF3797F0), lh = 1.3f) }
                Ic("chevL", 18.dp, pal.m)
            }
            Section("الطريقة التي تستخدم بها جسور")
            if (show("المحفوظات")) Item("bookmark", "العناصر المحفوظة") { Store.go("saved") }
            if (show("الأرشيف")) Item("activity", "الأرشيف") { Store.go("setmore", "archive") }
            if (show("نشاطاتك")) Item("activity", "نشاطاتك") { Store.go("activity") }
            if (show("الإشعارات")) Item("bell", "الإشعارات") { Store.go("setgroup", "notifs") }
            if (show("إدارة الوقت")) Item("activity", "إدارة الوقت") { Store.go("setmore", "time") }
            if (show("للأجهزة اللوحية")) Item("phone", "جسور للأجهزة اللوحية") { Store.go("setmore", "tablet") }
            Section("المحفظة")
            if (show("المحفظة")) Item("bookmark", "المحفظة الرقمية") { Store.go("wallet") }
            if (show("الماسح")) Item("camera", "الماسح") { Store.go("walletscan") }
            Section("من يمكنه رؤية المحتوى الخاص بك")
            if (show("خصوصية الحساب")) Item("lock", "خصوصية الحساب", if (a.settings.on("private", false)) "خاص" else "عام") { Store.go("setgroup", "privacy") }
            if (show("الأصدقاء المقربون")) Item("star", "الأصدقاء المقربون") { Store.go("friends") }
            if (show("المحظورون")) Item("ban", "الحسابات المحظورة", "${a.blocked.size}") { Store.go("blocked") }
            if (show("القصة")) Item("eye", "القصة والموقع") { Store.go("setmore", "sharing") }
            if (show("طلبات المتابعة")) Item("userplus", "طلبات المتابعة", "${(a.reqs - a.reqDone.size).coerceAtLeast(0)}") { Store.go("requests") }
            Section("كيفية تفاعل الآخرين معك")
            if (show("الرسائل")) Item("send", "الرسائل والردود على القصص") { Store.go("setmore", "msgreplies") }
            if (show("الإشارات")) Item("at", "الإشارات وعمليات الذكر") { Store.go("setmore", "mentions") }
            if (show("التعليقات")) Item("comment", "التعليقات") { Store.go("setmore", "comments") }
            if (show("المشاركة")) Item("link", "المشاركة وإعادة الاستخدام") { Store.go("setmore", "sharing") }
            if (show("المقيّدة")) Item("ban", "الحسابات المقيّدة") { Store.go("setmore", "restricted") }
            if (show("تقييد التفاعلات")) Item("lock", "تقييد التفاعلات") { Store.go("setmore", "limitint") }
            if (show("الكلمات المخفية")) Item("eye", "الكلمات المخفية") { Store.go("setmore", "hidden") }
            Section("المحتوى الذي تراه")
            if (show("المفضلة")) Item("star", "المفضلة") { Store.go("setmore", "favs") }
            if (show("مخفية")) Item("eye", "الحسابات المخفية") { Store.go("setmore", "muted") }
            if (show("تفضيلات المحتوى")) Item("image", "تفضيلات المحتوى") { Store.go("setmore", "contentpref") }
            if (show("الإعجاب")) Item("heart", "إعدادات تسجيلات الإعجاب والمشاركات") { Store.go("setmore", "likecounts") }
            Section("التطبيق والوسائط الخاصة بك")
            if (show("أذونات الجهاز")) Item("phone", "أذونات الجهاز") { Store.go("setmore", "perms") }
            if (show("أرشفة وتنزيل")) Item("download", "أرشفة وتنزيل") { Store.go("setmore", "download") }
            if (show("إمكانية الوصول")) Item("user", "إمكانية الوصول") { Store.go("setmore", "access") }
            if (show("اللغة")) Item("globe", "اللغة والترجمات", Lang.name) { Store.go("langs") }
            if (show("البيانات")) Item("activity", "استخدام بيانات الاتصال وجودة الوسائط") { Store.go("setmore", "datause") }
            if (show("المظهر")) Item("palette", "المظهر والعرض") { Store.go("setgroup", "display") }
            Section("مركز العائلة")
            if (show("العائلة")) Item("user", "الإشراف على حسابات المراهقين") { Store.go("setmore", "family") }
            Section("الرؤى والأدوات الخاصة بك")
            if (show("لوحة المعلومات")) Item("activity", "لوحة المعلومات الخاصة بك") { Store.go("setmore", "insights") }
            if (show("نوع الملف")) Item("user", "نوع الملف الشخصي والأدوات") { Store.go("setmore", "acctype") }
            Section("طلباتك والمدفوعات")
            if (show("الطلبات")) Item("bookmark", "الطلبات وعمليات الدفع") { Store.go("setmore", "orders") }
            Section("حسابك")
            if (show("الأمان والخصوصية")) Item("shield", "الأمان والخصوصية") { Store.go("setmore", "privsec") }
            if (show("معلومات الحساب")) Item("user", "معلومات الحساب") { Store.go("setgroup", "account") }
            Section("مساعدة وحول")
            if (show("المساعدة")) Item("help", "المساعدة") { Store.go("help") }
            if (show("حول")) Item("info", "حول جسور", "2.0") { Store.go("setgroup", "about") }
            Spacer(Modifier.height(14.dp))
            T("تسجيل الخروج", 16.sp, 700, Color(0xFF3797F0), Modifier.tap { confirm = true }.padding(vertical = 10.dp))
            Spacer(Modifier.height(28.dp))
        }
    }
    if (confirm) Box(Modifier.fillMaxSize().background(Color(0xAA000000)).tap { confirm = false }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp).clip(RoundedCornerShape(20.dp)).background(pal.s1).tap {}.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("تسجيل الخروج؟", 18.sp, 800); T("تقدر ترجع بأي وقت.", 14.sp, 400, pal.m); Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Btn("إلغاء", { confirm = false }, Modifier.weight(1f), "s", small = true); Btn("خروج", { confirm = false; Store.logout() }, Modifier.weight(1f), "b", small = true) }
        }
    }
}

@Composable
fun Sw(key: String, label: String, desc: String = "", def: Boolean = true) {
    val s = Store.m().settings
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) { T(label, 15.sp, 600); if (desc.isNotEmpty()) T(desc, 12.5.sp, 400, pal.m) }
        Toggle(s.on(key, def)) { s.flags[key] = it; Store.save() }
    }
}

@Composable
fun Choice(title: String, options: List<Pair<String, String>>, current: String, onPick: (String) -> Unit) {
    T(title, 15.sp, 600, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { options.forEach { (k, n) -> Chip(n, current == k) { onPick(k) } } }
}

@Composable
fun SettingsGroupScreen(g: String) {
    val a = Store.m(); val s = a.settings
    var pwSheet by remember { mutableStateOf(false) }
    val title = mapOf("account" to "معلومات الحساب", "privacy" to "الخصوصية", "security" to "الأمان وكلمة السر", "notifs" to "الإشعارات", "display" to "المظهر والعرض", "data" to "البيانات والتخزين", "about" to "حول جسور")[g] ?: "الإعدادات"
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(title)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
            when (g) {
                "account" -> {
                    var name by remember { mutableStateOf(a.name) }; var phone by remember { mutableStateOf(a.extra["phone"] ?: "") }; var bday by remember { mutableStateOf(a.extra["bday"] ?: "") }
                    var gender by remember { mutableStateOf(a.extra["gender"] ?: "") }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(name, { name = it }, "الاسم", "user")
                        Field("@${a.handle}", {}, "اسم المستخدم", "at", ltr = true, modifier = Modifier.alpha2())
                        Field(a.email, {}, "البريد الإلكتروني", "mail", ltr = true, modifier = Modifier.alpha2())
                        Field(phone, { phone = it }, "رقم الهاتف", "phone", keyboard = androidx.compose.ui.text.input.KeyboardType.Phone, ltr = true)
                        Field(bday, { bday = it }, "تاريخ الميلاد (يوم/شهر/سنة)", "star", ltr = true)
                    }
                    Choice("الجنس", listOf("m" to "ذكر", "f" to "أنثى", "n" to "أفضل عدم الذكر"), gender) { gender = it }
                    Spacer(Modifier.height(14.dp))
                    Btn("حفظ التغييرات", { a.name = name.ifBlank { a.name }; a.extra["phone"] = phone; a.extra["bday"] = bday; a.extra["gender"] = gender; Store.save(); Store.toast("تم حفظ معلومات الحساب") }, Modifier.fillMaxWidth())
                    Section("منطقة الخطر")
                    Item("lock", "إيقاف الحساب مؤقتاً") { UI.confirm = Triple("إيقاف الحساب؟", "راح تتسجل خروج، وتقدر ترجع بأي وقت.") { Store.logout() } }
                    Item("trash", "حذف الحساب نهائياً") { UI.confirm = Triple("حذف الحساب؟", "راح تنمسح كل بياناتك من هذا الجهاز ولا ترجع.") { val h = a.handle; Store.scope.launch { if (Cloud.enabled) Cloud.deleteAccount(); Store.logout(); Store.accounts.remove(h); Store.save() } } }
                }
                "privacy" -> {
                    Sw("private", "حساب خاص", "فقط المتابعين المقبولين يشوفون منشوراتك", false)
                    Sw("showActive", "حالة النشاط", "إظهار متى كنت متصلاً")
                    Sw("readRcpt", "إيصالات القراءة", "إظهار تمت المشاهدة للرسائل")
                    Sw("showLikes", "إظهار عدد الإعجابات")
                    Sw("tagging", "السماح بالإشارة إلي")
                    Sw("mention", "السماح بالمنشن بالتعليقات")
                    Sw("shareStory", "السماح بمشاركة قصتي")
                    Choice("من يقدر يراسلني", listOf("all" to "الجميع", "fol" to "المتابعين", "none" to "لا أحد"), a.extra["msgwho"] ?: "all") { a.extra["msgwho"] = it; Store.save() }
                    Choice("من يقدر يتصل بي", listOf("all" to "الجميع", "fol" to "المتابعين", "none" to "لا أحد"), a.extra["callwho"] ?: "fol") { a.extra["callwho"] = it; Store.save() }
                    Item("ban", "الحسابات المحظورة", "${a.blocked.size}") { Store.go("blocked") }
                    Item("x", "المنشورات المخفية", "${a.hidden.size}") { a.hidden.clear(); Store.save(); Store.toast("أُعيدت المنشورات المخفية") }
                }
                "security" -> {
                    Item("lock", "تغيير كلمة السر") { pwSheet = true }
                    Sw("twofa", "المصادقة الثنائية", "رمز إضافي عند تسجيل الدخول", false)
                    Sw("loginAlert", "تنبيهات تسجيل الدخول", "أبلغني عند دخول من جهاز جديد")
                    Sw("biometric", "الدخول بالبصمة", "", false)
                    Section("الأجهزة النشطة")
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.s1).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Ic("phone", 26.dp); Column(Modifier.weight(1f)) { T("هذا الجهاز", 15.sp, 700); T("نشط الآن • ${android.os.Build.MODEL}", 12.5.sp, 400, pal.green) }
                    }
                }
                "notifs" -> {
                    Section("التفاعل")
                    Sw("nLikes", "الإعجابات"); Sw("nCmts", "التعليقات"); Sw("nFol", "متابعون جدد"); Sw("nMention", "الإشارات والمنشن")
                    Section("الرسائل والمكالمات")
                    Sw("nMsgs", "الرسائل"); Sw("nCalls", "المكالمات"); Sw("nReq", "طلبات المراسلة")
                    Section("المحتوى")
                    Sw("nNew", "منشورات جديدة ممن تتابعهم"); Sw("nStory", "القصص"); Sw("nWeekly", "الملخص الأسبوعي", "", false)
                    Section("الطريقة")
                    Sw("nSound", "الصوت"); Sw("nVib", "الاهتزاز"); Sw("nEmail", "إشعارات البريد", "", false)
                }
                "display" -> {
                    Choice("الوضع", listOf("midnight" to "داكن", "navy" to "أزرق", "light" to "فاتح"), s.theme) { s.theme = it; Store.save() }
                    Choice("شكل الصفحة الرئيسية", listOf("cards" to "بطاقات", "grid" to "شبكة"), s.layout) { s.layout = it; Store.save() }
                    val fs = if (s.on("fs_l", false)) "l" else if (s.on("fs_s", false)) "s" else "m"
                    Choice("حجم الخط", listOf("s" to "صغير", "m" to "عادي", "l" to "كبير"), fs) { s.flags["fs_s"] = it == "s"; s.flags["fs_l"] = it == "l"; Store.save() }
                    Choice("اللغة", listOf("ar" to "العربية"), "ar") { Store.toast("لغات أخرى قريباً") }
                    Spacer(Modifier.height(8.dp))
                    Sw("autoplay", "تشغيل الفيديو تلقائياً"); Sw("reduce", "تقليل الحركة", "", false); Sw("haptic", "الاهتزاز عند اللمس")
                }
                "data" -> {
                    val size = remember { (Store.ctx.filesDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } + Store.ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) / 1024 }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.s1).padding(14.dp)) { T("المساحة المستخدمة", 15.sp, 600, modifier = Modifier.weight(1f)); T(if (size > 1024) "${size / 1024} MB" else "$size KB", 15.sp, 800) }
                    Sw("autoSave", "حفظ الصور المستلمة بالمعرض", "", false); Sw("dataSaver", "توفير البيانات", "", false); Sw("hq", "رفع بأعلى جودة")
                    Item("trash", "مسح الذاكرة المؤقتة") { Store.ctx.cacheDir.deleteRecursively(); Store.toast("تم مسح الذاكرة المؤقتة") }
                    Item("refresh", "مسح سجل البحث") { Store.toast("تم مسح سجل البحث") }
                }
                else -> {
                    Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) { LogoMark(64); T("جسور", 28.sp, 900); T("الإصدار 2.0 • Kotlin + Jetpack Compose", 13.sp, 400, pal.m) }
                    Item("info", "شروط الاستخدام") { Store.toast("شروط الاستخدام") }
                    Item("shield", "سياسة الخصوصية") { Store.toast("سياسة الخصوصية") }
                    Item("book", "التراخيص", "Cairo (OFL)") { Store.toast("خط Cairo بترخيص SIL OFL") }
                    Item("mail", "تواصل معنا") { Store.toast("support@jusoor.app") }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
    var o by remember { mutableStateOf("") }; var n1 by remember { mutableStateOf("") }; var n2 by remember { mutableStateOf("") }
    Sheet(pwSheet, { pwSheet = false }) {
        Column(Modifier.padding(14.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("تغيير كلمة السر", 18.sp, 800)
            Field(o, { o = it }, "كلمة السر الحالية", "lock", password = true); Field(n1, { n1 = it }, "كلمة السر الجديدة (٨ أحرف+)", "lock", password = true); Field(n2, { n2 = it }, "تأكيد كلمة السر", "lock", password = true)
            Btn("تغيير", { when { o != a.pw -> Store.toast("كلمة السر الحالية غير صحيحة"); n1.length < 8 -> Store.toast("٨ أحرف على الأقل"); n1 != n2 -> Store.toast("غير متطابقتين"); else -> { a.pw = n1; Store.save(); pwSheet = false; o = ""; n1 = ""; n2 = ""; Store.toast("تم تغيير كلمة السر") } } }, Modifier.fillMaxWidth())
        }
    }
}

fun Modifier.alpha2(): Modifier = this.alpha(0.55f)
