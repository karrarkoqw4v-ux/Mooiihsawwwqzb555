package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import kotlinx.coroutines.withContext

private data class Tile(val icon: String, val title: String, val sub: String, val target: String, val badge: Int = 0)

// ---------------- لوحة التحكم الرئيسية ----------------
@Composable
fun AdminScreen(st: AppState) = Page {
    var pending by remember { mutableIntStateOf(0) }; var users by remember { mutableIntStateOf(0) }; var openOrders by remember { mutableIntStateOf(0) }; var earn by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        runCatching { pending = Db.list("requests").count { it.second.optString("status") == "waiting" || it.second.optString("status") == "hold" } }
        runCatching { users = Db.obj("users")?.length() ?: 0 }
        runCatching { openOrders = Db.list("orders").count { it.second.optString("status") in listOf(ORDER_STATUS[0], ORDER_STATUS[1]) } }
        runCatching { earn = Db.int("meta/adminEarn") }
    }
    Header("لوحة التحكم", { st0(st) }, right = "refresh", onRight = { st.reset("admin") })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Banner).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Ico("shield", Color.White, 30.dp); Spacer(Modifier.width(10.dp)); Column { T("مرحباً أيها المسؤول", 17, Color.White, true); T(ltr("@" + (st.user?.username ?: "")) + " • " + if (st.cfg.cloud) "متصل بالسحابة" else "وضع الجهاز المحلي", 12, Color(0xFFE3DEFF)) } }
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { HeadStat("users", "المستخدمون", users.toString(), Modifier.weight(1f)); HeadStat("cart", "طلبات مفتوحة", openOrders.toString(), Modifier.weight(1f)) }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { HeadStat("money", "طلبات الأموال", pending.toString(), Modifier.weight(1f)); HeadStat("wallet", "أرباحك", money(earn), Modifier.weight(1f)) }
        }
    }
    val sections = listOf(
        "المال والمدفوعات" to listOf(
            Tile("money", "طلبات الأموال", "قبول / رفض / انتظار", "adm_money", pending), Tile("cart", "الطلبات", "إدارة طلبات الشراء", "adm_orders", openOrders),
            Tile("wallet", "أرباح الإعلانات", "حصتك وسحبها لمحفظتك", "adm_earn"), Tile("chart", "الإحصائيات", "ملخص المتجر كله", "adm_stats"),
            Tile("chart", "تقارير المبيعات", "مبيعات آخر 7 أيام وأفضل المنتجات", "adm_reports"), Tile("tag", "كوبونات الخصم", "أكواد خصم بنسبة وعدد استخدام", "adm_coupons")),
        "المتجر والمحتوى" to listOf(
            Tile("cube", "المنتجات", "5 أقسام: شحن، رقمية، قنوات، رشق، تطبيقات", "adm_cats"), Tile("play", "إعلانات المشاهدة", "حملات تدرّ أرباحاً", "adm_campaigns"),
            Tile("gift", "الهدايا اليومية", "نقاط حسب الإعلانات", "adm_gifts"), Tile("megaphone", "إعلانات للجميع", "صورة / فيديو / تفاصيل + إشعار", "adm_broadcasts")),
        "المستخدمون والتواصل" to listOf(
            Tile("users", "المستخدمون", "بحث وإدارة وأرصدة", "adm_users"), Tile("chat", "المحادثات", "رسائل المستخدمين لك", "chats", st.unread),
            Tile("card", "طلبات تحديث البطاقة", "موافقة وإصدار بطاقة جديدة", "adm_cardreq"), Tile("star", "منح جماعي", "نقاط أو رصيد للجميع", "adm_tools"), Tile("ban", "الحظر", "المحظورون", "adm_users")),
        "الإعدادات" to listOf(
            Tile("settings", "إعدادات داخلية", "الأرباح والمحفظة والمتجر", "adm_internal"), Tile("globe", "إعدادات خارجية", "الدفع والدعم والروابط", "adm_external"),
            Tile("refresh", "أدوات الصيانة", "تهيئة وتنظيف البيانات", "adm_tools"), Tile("info", "حالة النظام", "الاتصال والإصدار", "adm_status"),
            Tile("list", "سجل النشاط", "آخر الطلبات والشحن والمستخدمين", "adm_activity")),
    )
    sections.forEach { (title, tiles) ->
        T(title, 15, C.PSoft, true, Modifier.padding(top = 16.dp, bottom = 8.dp))
        when (D.fam) {
            2, 3 -> Column(Modifier.fillMaxWidth().card(16.dp)) { tiles.forEachIndexed { i, t ->
                Row(Modifier.fillMaxWidth().click { st.go(t.target) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico(t.icon, iconColor(t.icon), 24.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(t.title, 14, bold = true); T(t.sub, 11, C.Muted) }
                    if (t.badge > 0) Box(Modifier.clip(CircleShape).background(C.Danger).padding(horizontal = 8.dp, vertical = 2.dp)) { T(t.badge.toString(), 11, Color.White, true) } else Ico("chev", C.Muted, 16.dp)
                }
                if (i < tiles.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line)) } }
            4 -> tiles.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), Arrangement.spacedBy(9.dp)) {
                    row.forEach { t -> Column(Modifier.weight(1f).card(16.dp).click { st.go(t.target) }.padding(vertical = 14.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box { Box(Modifier.size(46.dp).clip(CircleShape).background(iconColor(t.icon).copy(alpha = .18f)), Alignment.Center) { Ico(t.icon, iconColor(t.icon), 26.dp) }
                            if (t.badge > 0) Box(Modifier.align(Alignment.TopEnd).size(16.dp).clip(CircleShape).background(C.Danger), Alignment.Center) { T(t.badge.toString(), 9, Color.White, true) } }
                        T(t.title, 11, bold = true, modifier = Modifier.padding(top = 8.dp), maxLines = 2, align = TextAlign.Center) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            1, 5 -> tiles.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    row.forEach { t -> Column(Modifier.weight(1f).card(24.dp).click { st.go(t.target) }.padding(16.dp)) {
                        Box(Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(iconColor(t.icon).copy(alpha = .45f), iconColor(t.icon).copy(alpha = .12f)))), Alignment.Center) { Ico(t.icon, Color.White, 28.dp) }
                        T(t.title, 16, bold = true, modifier = Modifier.padding(top = 12.dp)); T(t.sub, 11, C.Muted, modifier = Modifier.padding(top = 3.dp))
                        if (t.badge > 0) Box(Modifier.padding(top = 8.dp).clip(CircleShape).background(C.Danger).padding(horizontal = 9.dp, vertical = 2.dp)) { T(t.badge.toString(), 11, Color.White, true) } } }
                    repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            else -> tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), Arrangement.spacedBy(9.dp)) {
                row.forEach { t ->
                    Column(Modifier.weight(1f).card(16.dp).click { st.go(t.target) }.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(iconColor(t.icon).copy(alpha = .18f)), Alignment.Center) { Ico(t.icon, iconColor(t.icon), 26.dp) }
                            if (t.badge > 0) Box(Modifier.clip(CircleShape).background(C.Danger).padding(horizontal = 8.dp, vertical = 2.dp)) { T(t.badge.toString(), 11, Color.White, true) }
                        }
                        T(t.title, 15, bold = true, modifier = Modifier.padding(top = 10.dp)); T(t.sub, 11, C.Muted, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        }
    }
}

@Composable private fun HeadStat(icon: String, l: String, v: String, m: Modifier) = Row(m.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .14f)).padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = .18f)), Alignment.Center) { Ico(icon, Color.White, 20.dp) }; Spacer(Modifier.width(8.dp))
    Column { T(v, 16, Color.White, true, maxLines = 1); T(l, 11, Color(0xFFE3DEFF), maxLines = 1) }
}
@Composable private fun MiniStat(l: String, v: String, m: Modifier) = Column(m.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .16f)).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(v, 13, Color.White, true, align = TextAlign.Center); T(l, 10, Color(0xFFE3DEFF), align = TextAlign.Center) }

// ---------------- الإحصائيات ----------------
@Composable
fun AdmStatsScreen(st: AppState) = Page {
    var m by remember { mutableStateOf<Map<String, String>?>(null) }
    LaunchedEffect(Unit) {
        val users = Db.list("users"); val orders = Db.list("orders"); val views = Db.list("adViews"); val reqs = Db.list("requests")
        val done = orders.filter { it.second.optString("status") == ORDER_STATUS[2] }
        m = linkedMapOf(
            "عدد المستخدمين" to users.size.toString(), "مجموع أرصدة المستخدمين" to money(users.sumOf { it.second.optInt("balance") }), "مجموع النقاط" to num(users.sumOf { it.second.optInt("points") }),
            "عدد الطلبات" to orders.size.toString(), "طلبات مكتملة" to done.size.toString(), "مبيعات مكتملة" to money(done.sumOf { it.second.optInt("total") }),
            "طلبات بانتظار الدفع" to orders.count { it.second.optString("status") == ORDER_STATUS[0] }.toString(), "مشاهدات الإعلانات" to views.size.toString(),
            "إيراد الإعلانات الكلي" to money(views.sumOf { it.second.optInt("gross") }), "حصتك من الإعلانات" to money(views.sumOf { it.second.optInt("admin") }),
            "طلبات أموال معلقة" to reqs.count { it.second.optString("status") in listOf("waiting", "hold") }.toString(), "طلبات أموال مقبولة" to reqs.count { it.second.optString("status") == "approved" }.toString(),
            "مجموع الأموال المضافة" to money(reqs.filter { it.second.optString("status") == "approved" }.sumOf { it.second.optInt("iqd") }), "عدد المنتجات" to (Db.obj("products")?.length() ?: 0).toString())
    }
    Header("الإحصائيات", { st.back() })
    val mm = m ?: run { Empty("جاري التحميل..."); return@Page }
    mm.forEach { (l, v) -> Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).card(14.dp).padding(15.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { T(l, 14, C.Sub); T(v, 15, bold = true) } }
}

// ---------------- المستخدمون ----------------
@Composable
fun AdmUsersScreen(st: AppState) = Page {
    var list by remember { mutableStateOf<List<Pair<String, JSONObject>>?>(null) }; var q by remember { mutableStateOf("") }; var banned by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { list = Db.list("users").sortedByDescending { it.second.optLong("createdAt") } }
    Header("المستخدمون", { st.back() })
    Field(q, "ابحث بالاسم أو اسم المستخدم") { q = it }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("الكل", !banned) { banned = false }; Chip("المحظورون", banned) { banned = true } }
    Spacer(Modifier.height(12.dp))
    val l = list ?: run { Empty("جاري التحميل..."); return@Page }
    T("${l.size} مستخدم", 12, C.Muted, modifier = Modifier.padding(bottom = 8.dp))
    l.filter { (!banned || it.second.optBoolean("banned")) && (q.isEmpty() || it.second.optString("username").contains(q, true) || it.second.optString("name").contains(q, true)) }.forEach { (uid, o) ->
        Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).card().click { st.go("adm_user", uid) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(o.optString("avatar"), o.optString("name", "؟"), 46.dp, ring = false); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) { T(o.optString("name"), 15, bold = true); if (o.optString("role") == "admin") { Spacer(Modifier.width(6.dp)); Badge("مسؤول") }; if (o.optBoolean("banned")) { Spacer(Modifier.width(6.dp)); Badge("محظور", C.Danger) } }
                T(ltr("@" + o.optString("username")), 12, C.Muted)
            }
            Column(horizontalAlignment = Alignment.End) { T(money(o.optInt("balance")), 12, C.Ok, true); T(num(o.optInt("points")) + " نقطة", 11, C.Warn) }
        }
    }
}

@Composable
fun AdmUserScreen(st: AppState) = Page {
    val uid = st.arg; var o by remember { mutableStateOf<JSONObject?>(null) }; var amt by remember { mutableStateOf("") }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(uid, tick) { o = Db.obj("users/$uid") }
    Header("إدارة مستخدم", { st.back() })
    val u = o ?: run { Empty("جاري التحميل..."); return@Page }
    Row(Modifier.fillMaxWidth().card(16.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(u.optString("avatar"), u.optString("name", "؟"), 62.dp); Spacer(Modifier.width(12.dp))
        Column { T(u.optString("name"), 18, bold = true); T(ltr("@" + u.optString("username")), 12, C.Muted); T(u.optString("email").ifEmpty { "بدون بريد" }, 12, C.Sub) }
    }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp).card(14.dp, C.Card, C.Warn).padding(14.dp)) {
        T("رقم البطاقة (للمسؤول فقط)", 12, C.Warn, true); T(ltr(cardGroups(u.optString("cardId"))), 19, bold = true, modifier = Modifier.padding(top = 4.dp))
        T("الانتهاء: " + ltr(u.optString("cardExp")), 12, C.Muted, modifier = Modifier.padding(top = 4.dp))
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(10.dp)) { StatBox("الرصيد", money(u.optInt("balance")), "wallet", Modifier.weight(1f)); StatBox("النقاط", num(u.optInt("points")), "star", Modifier.weight(1f)) }
    SectionLabel("المبلغ / عدد النقاط", 8); AmountField(amt, "0") { amt = it }
    val n = amt.toIntOrNull() ?: 0
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        SmallBtn("+ رصيد", C.Ok, Modifier.weight(1f)) { if (n > 0) st.run { st.credit(uid, n, "iqd", "إضافة من الإدارة"); tick++; st.say("تمت الإضافة") } }
        SmallBtn("− رصيد", C.Danger, Modifier.weight(1f)) { if (n > 0) st.run { st.credit(uid, -n, "iqd", "خصم من الإدارة"); tick++; st.say("تم الخصم") } }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        SmallBtn("+ نقاط", C.Ok, Modifier.weight(1f)) { if (n > 0) st.run { st.credit(uid, n, "pts", "نقاط من الإدارة"); tick++; st.say("تمت الإضافة") } }
        SmallBtn("− نقاط", C.Danger, Modifier.weight(1f)) { if (n > 0) st.run { st.credit(uid, -n, "pts", "خصم نقاط من الإدارة"); tick++; st.say("تم الخصم") } }
    }
    Spacer(Modifier.height(14.dp))
    SettingRow("chat", "مراسلة المستخدم", "فتح محادثة خاصة") { st.go("chat", uid) }
    val b = u.optBoolean("banned")
    if (u.optString("role") != "admin") SettingRow(if (b) "check" else "ban", if (b) "رفع الحظر" else "حظر المستخدم", if (b) "السماح له بالدخول مجدداً" else "يمنعه من استخدام التطبيق", tint = if (b) C.Ok else C.Danger) { st.run { Db.put("users/$uid/banned", !b); tick++; st.say(if (b) "تم رفع الحظر" else "تم الحظر") } }
    SettingRow("cart", "طلبات المستخدم", "عرض في قائمة الطلبات") { st.go("adm_orders", uid) }
}

// ---------------- طلبات الأموال ----------------
@Composable
fun AdmMoneyScreen(st: AppState) = Page {
    var list by remember { mutableStateOf<List<Pair<String, JSONObject>>?>(null) }; var tab by remember { mutableIntStateOf(0) }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { list = Db.list("requests").sortedByDescending { it.second.optLong("ts") } }
    Header("طلبات الأموال", { st.back() })
    Tabs(listOf("بانتظار القرار", "المقبولة", "المرفوضة", "الكل"), tab) { tab = it }
    val l = (list ?: run { Empty("جاري التحميل..."); return@Page }).filter { val s = it.second.optString("status"); when (tab) { 0 -> s == "waiting" || s == "hold"; 1 -> s == "approved"; 2 -> s == "rejected"; else -> true } }
    if (l.isEmpty()) Empty("لا توجد طلبات")
    l.forEach { (id, r) ->
        val s = r.optString("status"); val col = when (s) { "approved" -> C.Ok; "rejected" -> C.Danger; "hold" -> C.Warn; else -> C.PSoft }
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(col.copy(alpha = .18f)), Alignment.Center) { Ico("money", col, 26.dp) }; Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(r.optString("name", r.optString("username")), 15, bold = true); T(ltr("@" + r.optString("username")) + " • " + fmtDate(r.optLong("ts")), 11, C.Muted) }
                Badge(when (s) { "approved" -> "مقبول"; "rejected" -> "مرفوض"; "hold" -> "انتظار"; else -> "جديد" }, col)
            }
            T((if (r.optString("unit") == "usd") "$" + r.optInt("amount") + "  ≈  " else "") + money(r.optInt("iqd")), 20, bold = true, modifier = Modifier.padding(top = 10.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(6.dp)) {
                if (s != "approved") { SmallBtn("موافقة", C.Ok, Modifier.weight(1f)) { st.decideRequest(id, "approved"); tick++ }; SmallBtn("رفض", C.Danger, Modifier.weight(1f)) { st.decideRequest(id, "rejected"); tick++ }; SmallBtn("انتظار", C.Warn, Modifier.weight(1f)) { st.decideRequest(id, "hold"); tick++ } }
                SmallBtn("المحادثة", C.P2, Modifier.weight(1f)) { st.go("chat", r.optString("uid")) }
            }
        }
    }
}

// ---------------- الطلبات ----------------
@Composable
fun AdmOrdersScreen(st: AppState) = Page {
    var list by remember { mutableStateOf<List<Order>?>(null) }; var tab by remember { mutableIntStateOf(0) }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { list = Db.list("orders").map { it.second.toOrder(it.first) }.sortedByDescending { it.ts } }
    Header("إدارة الطلبات", { st.back() })
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) { (listOf("الكل") + ORDER_STATUS).forEachIndexed { i, s -> Chip(s, tab == i) { tab = i } } }
    val l = (list ?: run { Empty("جاري التحميل..."); return@Page }).filter { (tab == 0 || it.status == ORDER_STATUS[tab - 1]) && (st.arg.isEmpty() || it.uid == st.arg) }
    if (l.isEmpty()) Empty("لا توجد طلبات")
    l.forEach { o ->
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrderThumb(st, o, 50.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(o.name, 15, bold = true); T("المشتري: ${o.userName} • ${o.period} × ${o.qty}", 12, C.Sub); if (o.receiver.isNotEmpty()) T("المستلم: ${o.receiver} • ${deliveryLabel(o.delivery).substringBefore(" (")}", 12, C.PSoft); T(METHODS[o.method.coerceIn(0, 2)] + " • " + fmtDate(o.ts), 11, C.Muted) }
                T(if (o.pts > 0 && o.method == 1) "${o.pts} نقطة" else money(o.total), 13, bold = true)
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                ORDER_STATUS.forEach { s -> val on = o.status == s; Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) C.P else C.Sel).click { st.setOrderStatus(o, s); tick++ }.padding(horizontal = 12.dp, vertical = 6.dp)) { T(s, 12, if (on) Color.White else C.Sub, on) } }
                Box(Modifier.clip(RoundedCornerShape(99.dp)).background(C.Sel).click { st.go("chat", o.uid) }.padding(horizontal = 12.dp, vertical = 6.dp)) { T("مراسلة", 12, C.Sub) }
            }
        }
    }
}

// ---------------- أرباح الإعلانات ----------------
@Composable
fun AdmEarnScreen(st: AppState) = Page {
    var earn by remember { mutableIntStateOf(0) }; var views by remember { mutableStateOf<List<Pair<String, JSONObject>>>(emptyList()) }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { earn = Db.int("meta/adminEarn"); views = Db.list("adViews").sortedByDescending { it.second.optLong("ts") } }
    Header("أرباح الإعلانات", { st.back() })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Banner).padding(20.dp)) {
        T("أرباحك المتاحة (${st.ci("adminSharePct")}% من كل مشاهدة)", 13, Color(0xFFE3DEFF)); T(money(earn), 32, Color.White, true)
        T("من ${views.size} مشاهدة إعلان", 12, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 4.dp))
    }
    Spacer(Modifier.height(12.dp))
    PrimaryBtn("تحويل الأرباح إلى محفظتي", "wallet") {
        if (earn <= 0) { st.say("لا توجد أرباح للتحويل"); return@PrimaryBtn }
        val e = earn; st.run { Db.put("meta/adminEarn", 0); st.credit(st.user!!.uid, e, "iqd", "أرباح الإعلانات (حصة المسؤول)"); tick++; st.say("تم تحويل ${money(e)} إلى محفظتك") }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
        StatBox("إيراد المشاهدات", money(views.sumOf { it.second.optInt("gross") }), "chart", Modifier.weight(1f)); StatBox("حصة المستخدمين", money(views.sumOf { it.second.optInt("user") }), "users", Modifier.weight(1f))
    }
    SettingRow("play", "إدارة إعلانات المشاهدة", "أضف معلومات الإعلانات التي تدرّ أرباحاً") { st.go("adm_campaigns") }
    SettingRow("settings", "نسبة وأرباح الإعلان", "تعديل الإيراد والنسبة والحد اليومي") { st.go("adm_internal") }
    T("آخر المشاهدات", 15, bold = true, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp))
    if (views.isEmpty()) Empty("لا توجد مشاهدات بعد")
    views.take(15).forEach { (_, v) -> Row(Modifier.fillMaxWidth().padding(bottom = 7.dp).card(12.dp).padding(12.dp), Arrangement.SpaceBetween) { T(fmtDate(v.optLong("ts")), 12, C.Muted); T("+" + money(v.optInt("admin")), 13, C.Ok, true) } }
}

// ---------------- CRUD عام ----------------
data class F(val key: String, val label: String, val kind: String = "text", val hint: String = "", val opts: List<Pair<String, String>> = emptyList())

@Composable
fun CrudScreen(st: AppState, title: String, path: String, icon: String, fields: List<F>, defaults: JSONObject, itemTitle: (JSONObject) -> String, itemSub: (JSONObject) -> String, afterSave: Boolean = true, filter: (JSONObject) -> Boolean = { true }) = Page {
    var list by remember { mutableStateOf<List<Pair<String, JSONObject>>?>(null) }; var editKey by remember { mutableStateOf<String?>(null) }; var tick by remember { mutableIntStateOf(0) }
    val form = remember { mutableStateMapOf<String, String>() }; var err by remember { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current; var imgKey by remember { mutableStateOf("") }
    val vpicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) st.run {
        val bytes = withContext(kotlinx.coroutines.Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } } ?: throw AuthException("تعذّر قراءة الفيديو")
        if (bytes.size > 3_000_000) throw AuthException("الفيديو كبير، الحد الأقصى 3 ميغابايت")
        val mid = Db.newKey(); Db.put("media/$mid", JSONObject().put("t", "video").put("d", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))); form[imgKey] = mid; st.say("تم رفع الفيديو")
    } }
    val fpicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) st.run {
        val bytes = withContext(kotlinx.coroutines.Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } } ?: throw AuthException("تعذّر قراءة الملف")
        if (bytes.size > 8_000_000) throw AuthException("الملف كبير، الحد الأقصى 8 ميغابايت. للملفات الأكبر ضع رابط تنزيل في عناصر الاستلام")
        val nm = ctx.contentResolver.query(uri, null, null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)) else null } ?: "file"
        val mid = Db.newKey(); Db.put("media/$mid", JSONObject().put("t", "file").put("name", nm).put("d", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))); form[imgKey] = "$mid|$nm"; st.say("تم رفع الملف")
    } }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) st.run { form[imgKey] = imageToBase64(ctx, uri, if (path == "broadcasts") 1100 else 600, false) } }
    LaunchedEffect(tick) { list = Db.list(path).sortedByDescending { it.second.optLong("ts") } }
    fun open(k: String?, o: JSONObject) { editKey = k ?: "new"; err = ""; form.clear(); fields.forEach { f -> form[f.key] = if (f.kind == "bool") o.optBoolean(f.key, true).toString() else o.opt(f.key)?.toString()?.takeIf { it != "null" } ?: "" } }
    if (editKey == null) {
        Header(title, { st.back() }, right = "plus", onRight = { open(null, defaults) })
        val l = list ?: run { Empty("جاري التحميل..."); return@Page }
        if (l.isEmpty()) Empty("لا توجد عناصر، اضغط + للإضافة")
        l.filter { filter(it.second) }.forEach { (k, o) ->
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).card().click { open(k, o) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                val tb = remember(k) { o.optString("img").takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it)?.asImageBitmap() } }
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(iconColor(icon).copy(alpha = .18f)), Alignment.Center) { if (tb != null) Image(tb, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else Ico(icon, iconColor(icon), 26.dp) }; Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(itemTitle(o), 15, bold = true); T(itemSub(o), 12, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
                Badge(if (o.optBoolean("active", true)) "فعّال" else "متوقف", if (o.optBoolean("active", true)) C.Ok else C.Warn)
            }
        }
    } else {
        Header(if (editKey == "new") "إضافة" else "تعديل", { editKey = null })
        fields.forEach { f ->
            if (f.kind == "bool") SettingRow("check", f.label, trailing = { Toggle(form[f.key] == "true") { form[f.key] = it.toString() } }, onClick = { form[f.key] = (form[f.key] != "true").toString() })
            else if (f.kind == "choice") { SectionLabel(f.label, 8); f.opts.forEach { (k, l) -> val on = (form[f.key] ?: f.opts.first().first).ifEmpty { f.opts.first().first } == k; Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { form[f.key] = k }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) C.P else Color.Transparent).border(2.dp, if (on) C.P else C.Muted, CircleShape)); Spacer(Modifier.width(10.dp)); T(l, 14, bold = on) } } }
            else if (f.kind == "shape") { SectionLabel(f.label, 8)
                val cur = (form[f.key] ?: "sq").ifEmpty { "sq" }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { SHAPES.forEach { (k, l, r) ->
                    val on = cur == k
                    Column(Modifier.width(86.dp).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { form[f.key] = k }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(40.dp), Alignment.Center) { Box(Modifier.then(if (r >= 1f) Modifier.width(44.dp).height((44f / r).dp) else Modifier.height(40.dp).width((40f * r).dp)).clip(if (k == "circle") CircleShape else RoundedCornerShape(6.dp)).background(if (on) C.P else C.Muted.copy(alpha = .5f))) }
                        T(l, 10, if (on) C.PSoft else C.Sub, on, Modifier.padding(top = 6.dp), align = TextAlign.Center)
                    }
                } }
                val bmS = remember(form["img"]) { form["img"]?.takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it)?.asImageBitmap() } }
                T("معاينة مباشرة", 11, C.Muted, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Box(Modifier.fillMaxWidth(), Alignment.Center) { Box(Modifier.fillMaxWidth(if (cur == "banner" || cur == "wide" || cur == "fill") 1f else .55f).aspectRatio(shapeRatio(cur)).clip(if (cur == "circle") CircleShape else RoundedCornerShape(16.dp)).background(C.Banner), Alignment.Center) {
                    if (bmS != null) Image(bmS, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else Ico("image", C.Muted, 34.dp) } }
            }
            else if (f.kind == "file") { SectionLabel(f.label, 8)
                Row(Modifier.fillMaxWidth().card(14.dp).click { imgKey = f.key; fpicker.launch(arrayOf("*/*")) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico("download", if (!form[f.key].isNullOrEmpty()) C.Ok else C.Muted, 28.dp); Spacer(Modifier.width(10.dp)); T(if (!form[f.key].isNullOrEmpty()) "تم رفع: " + form[f.key]!!.substringAfter("|") else "اضغط لرفع ملف", 14, if (!form[f.key].isNullOrEmpty()) C.Ok else C.Sub, true, Modifier.weight(1f), maxLines = 1)
                    if (!form[f.key].isNullOrEmpty()) T("إزالة", 12, C.Danger, true, Modifier.click { form[f.key] = "" }) } }
            else if (f.kind == "boost") { SectionLabel(f.label, 8); BoostEditor(form[f.key] ?: "") { form[f.key] = it } }
            else if (f.kind == "services") { SectionLabel(f.label, 8); ServicesEditor(form[f.key] ?: "") { form[f.key] = it } }
            else if (f.kind == "video") { SectionLabel(f.label, 8)
                Row(Modifier.fillMaxWidth().card(14.dp).click { imgKey = f.key; vpicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.VideoOnly)) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico("play", if (!form[f.key].isNullOrEmpty()) C.Ok else C.Muted, 28.dp); Spacer(Modifier.width(10.dp)); T(if (!form[f.key].isNullOrEmpty()) "تم رفع فيديو (اضغط لتغييره)" else "اضغط لرفع فيديو (حتى 3 ميغابايت)", 14, if (!form[f.key].isNullOrEmpty()) C.Ok else C.Sub, true, Modifier.weight(1f))
                    if (!form[f.key].isNullOrEmpty()) T("إزالة", 12, C.Danger, true, Modifier.click { form[f.key] = "" }) } }
            else if (f.kind == "img") { SectionLabel(f.label, 8); val bm = remember(form[f.key]) { form[f.key]?.takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it)?.asImageBitmap() } }
                Box(Modifier.fillMaxWidth().height(150.dp).card(14.dp).click { imgKey = f.key; picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Alignment.Center) {
                    if (bm != null) Image(bm, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else Column(horizontalAlignment = Alignment.CenterHorizontally) { Ico("image", C.Muted, 34.dp); T("اضغط لرفع صورة", 13, C.Muted, modifier = Modifier.padding(top = 6.dp)) }
                }
                if (!form[f.key].isNullOrEmpty()) T("إزالة الصورة", 12, C.Danger, true, Modifier.padding(top = 6.dp).click { form[f.key] = "" }) }
            else Labeled(f.label, form[f.key] ?: "", f.hint, if (f.kind == "num") KeyboardType.Number else KeyboardType.Text, height = if (f.kind == "area") 110 else 0) { form[f.key] = if (f.kind == "num") it.filter { c -> c.isDigit() }.take(9) else it }
        }
        if (err.isNotEmpty()) T(err, 13, C.Danger, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(16.dp))
        PrimaryBtn("حفظ") {
            val o = JSONObject(); val k = editKey!!
            fields.forEach { f -> val v = form[f.key] ?: ""; when (f.kind) { "num" -> o.put(f.key, v.toIntOrNull() ?: 0); "bool" -> o.put(f.key, v == "true"); "choice" -> o.put(f.key, v.ifEmpty { f.opts.first().first }); else -> o.put(f.key, v) } }
            if (fields.first().let { (form[it.key] ?: "").isBlank() }) { err = "املأ الحقل الأول"; return@PrimaryBtn }
            st.run {
                if (k == "new") { defaults.keys().forEach { d -> if (!o.has(d)) o.put(d, defaults.get(d)) }; o.put("ts", System.currentTimeMillis()); Db.push(path, o) } else Db.patch("$path/$k", o)
                if (path == "broadcasts" && k == "new" && o.optBoolean("notify", true) && !st.cfg.cloud) Notifier.show(ctx, System.currentTimeMillis().toInt(), o.optString("title"), o.optString("text").ifEmpty { "إعلان جديد من الإدارة" }, o.optString("img").takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it) })
                if (afterSave) st.refreshAll(); st.say(if (path == "broadcasts" && k == "new" && o.optBoolean("notify", true)) "تم النشر وإرسال الإشعار" else "تم الحفظ"); editKey = null; tick++
            }
        }
        if (editKey != "new") { Spacer(Modifier.height(10.dp)); PrimaryBtn("حذف", outline = true) { val k = editKey!!; st.run { Db.delete("$path/$k"); st.refreshAll(); st.say("تم الحذف"); editKey = null; tick++ } } }
    }
}

@Composable
fun AdmProductCats(st: AppState) = Page {
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(Unit) { counts = Db.list("products").groupingBy { it.second.optString("cat") }.eachCount() }
    Header("المنتجات", { st.back() })
    T("اختر القسم لإضافة منتج أو تعديل منتجات القسم", 13, C.Sub, modifier = Modifier.padding(bottom = 12.dp))
    PCATS.forEach { (name, ic) ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(18.dp).click { st.admCat = name; st.go("adm_products") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)).background(iconColor(ic).copy(alpha = .18f)), Alignment.Center) { Ico(ic, iconColor(ic), 30.dp) }; Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { T(name, 17, bold = true); T("${counts[name] ?: 0} منتج", 12, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
            Box(Modifier.size(34.dp).clip(CircleShape).background(C.P.copy(alpha = .2f)), Alignment.Center) { Ico("plus", C.PSoft, 20.dp, 2.4f) }
        }
    }
}

@Composable
fun AdmProducts(st: AppState): Unit {
    val boostCat = st.admCat == "رشق منصات" || st.admCat == "تمويل قنوات وجروبات"
    val fields = if (boostCat) listOf(
        F("name", "اسم المنصة / المنتج (مثل: تيك توك، انستغرام، يوتيوب)"), F("img", "صورة / شعار المنصة", "img"), F("shape", "شكل عرض الصورة", "shape"), F("sub", "وصف المنتج"), F("bullets", "تفاصيل المنتج (سطر لكل نقطة)", "area"),
        F("prices", "الخدمات (متابعين، لايكات، مشاهدات ...)", "boost"), F("rating", "التقييم", hint = "4.9 (100)"), F("active", "معروض في المتجر", "bool"))
    else listOf(
        F("name", "اسم المنتج"), F("img", "صورة المنتج", "img"), F("shape", "شكل عرض الصورة", "shape"), F("sub", "وصف المنتج"), F("bullets", "تفاصيل المنتج (سطر لكل نقطة)", "area"),
        F("prices", "الخدمات والأسعار بالدينار (اسم الخدمة + السعر + النقاط اختيارياً)", "services"),
        F("delivery", "طريقة الاستلام", "choice", opts = DELIVERY), F("stock", "الكمية المتوفرة (اتركها فارغة = غير محدودة)", "num"),
        F("items", "عناصر الاستلام الفوري (سطر لكل كود، تُسلَّم تلقائياً بعد الدفع)", "area"), F("file", "ملف يُسلَّم تلقائياً بعد الدفع (مثل ملف تطبيق APK، حتى 8 ميغابايت)", "file"), F("rating", "التقييم", hint = "4.9 (100)"), F("active", "معروض في المتجر", "bool"))
    CrudScreen(st, st.admCat.ifEmpty { "المنتجات" }, "products", "cube", fields,
        JSONObject().put("official", true).put("seller", "المتجر الرسمي").put("active", true).put("cat", st.admCat).apply { if (boostCat) put("delivery", "admin") },
        { it.optString("name") }, { "${parseOptions(it.optString("prices")).size} خدمة" + if (boostCat) "" else " • ${deliveryLabel(it.optString("delivery")).substringBefore(" (")}" },
        filter = { it.optString("cat") == st.admCat })
}

/** محرر خدمات الرشق: كل الحقول ظاهرة مباشرة */
@Composable
fun BoostEditor(value: String, onChange: (String) -> Unit) {
    val rows = remember { mutableStateListOf<Opt>().also { l -> l.addAll(parseOptions(value)) } }
    fun push() = onChange(rows.filter { it.name.isNotBlank() && it.price > 0 }.joinToString("\n") { "${it.name.replace("|", " ")}|${it.price}|${it.pts}|${it.unit.coerceAtLeast(1)}|${it.min}|${it.max}|${it.hint.replace("|", " ")}" })
    T("لكل خدمة: الاسم، السعر لكمية محددة (مثلاً 5,000 دينار لكل 1,000)، أقل وأكثر كمية يطلبها الزبون، ونوع الرابط الذي يدخله الزبون.", 12, C.Muted, modifier = Modifier.padding(bottom = 8.dp))
    rows.forEachIndexed { i, r ->
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(14.dp).padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { T("خدمة ${i + 1}", 13, C.PSoft, true, Modifier.weight(1f))
                Box(Modifier.size(34.dp).clip(CircleShape).background(C.Danger.copy(alpha = .16f)).click { rows.removeAt(i); push() }, Alignment.Center) { Ico("close", C.Danger, 16.dp, 2.4f) } }
            SectionLabel("اسم الخدمة", 6); Field(r.name, "مثل: متابعين تيك توك") { rows[i] = r.copy(name = it.take(40)); push() }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { SectionLabel("السعر ($CUR)", 6); AmountField(if (r.price > 0) r.price.toString() else "", "5,000") { rows[i] = r.copy(price = it.toIntOrNull() ?: 0); push() } }
                Column(Modifier.weight(1f)) { SectionLabel("لكل كمية", 6); AmountField(if (r.unit > 0) r.unit.toString() else "", "1,000") { rows[i] = r.copy(unit = it.toIntOrNull() ?: 0); push() } }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { SectionLabel("الحد الأدنى", 6); AmountField(if (r.min > 0) r.min.toString() else "", "100") { rows[i] = r.copy(min = it.toIntOrNull() ?: 0); push() } }
                Column(Modifier.weight(1f)) { SectionLabel("الحد الأقصى", 6); AmountField(if (r.max > 0) r.max.toString() else "", "100,000") { rows[i] = r.copy(max = it.toIntOrNull() ?: 0); push() } }
            }
            SectionLabel("نوع الرابط المطلوب من الزبون", 6); Field(r.hint, "رابط الحساب / الفيديو / المنشور") { rows[i] = r.copy(hint = it.take(40)); push() }
            SectionLabel("نقاط لكل الكمية (اختياري)", 6); AmountField(if (r.pts > 0) r.pts.toString() else "", "0") { rows[i] = r.copy(pts = it.toIntOrNull() ?: 0); push() }
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.P.copy(alpha = .16f)).click { rows.add(Opt("", 0, 0, 1000, 100, 100000)); push() }.padding(13.dp), Arrangement.Center, Alignment.CenterVertically) { Ico("plus", C.PSoft, 20.dp, 2.4f); Spacer(Modifier.width(6.dp)); T("إضافة خدمة", 14, C.PSoft, true) }
}

@Composable
fun ServicesEditor(value: String, onChange: (String) -> Unit) {
    val rows = remember { mutableStateListOf<Opt>().also { l -> l.addAll(parseOptions(value)) } }
    val open = remember { mutableStateListOf<Int>().also { l -> rows.forEachIndexed { i, r -> if (r.unit > 0 || r.min > 0 || r.max > 0 || r.hint.isNotEmpty()) l.add(i) } } }
    fun push() = onChange(rows.filter { it.name.isNotBlank() && it.price > 0 }.joinToString("\n") { "${it.name.replace("|", " ")}|${it.price}|${it.pts}|${it.unit}|${it.min}|${it.max}|${it.hint.replace("|", " ")}" })
    rows.forEachIndexed { i, r ->
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp).padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { Field(r.name, "اسم الخدمة مثل: 360 شدة") { rows[i] = r.copy(name = it.take(40)); push() } }
                Spacer(Modifier.width(8.dp)); Box(Modifier.size(38.dp).clip(CircleShape).background(C.Danger.copy(alpha = .16f)).click { rows.removeAt(i); open.clear(); push() }, Alignment.Center) { Ico("close", C.Danger, 18.dp, 2.4f) } }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1.4f)) { AmountField(if (r.price > 0) r.price.toString() else "", "السعر ($CUR)") { rows[i] = r.copy(price = it.toIntOrNull() ?: 0); push() } }; Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) { AmountField(if (r.pts > 0) r.pts.toString() else "", "نقاط") { rows[i] = r.copy(pts = it.toIntOrNull() ?: 0); push() } }
            }
            if (i in open) {
                T("خيارات الرشق: السعر أعلاه يكون لكل (الكمية) المحددة، والمستخدم يختار كمية بين الحد الأدنى والأقصى ويضع رابطاً", 11, C.Muted, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f)) { AmountField(if (r.unit > 0) r.unit.toString() else "", "الكمية") { rows[i] = r.copy(unit = it.toIntOrNull() ?: 0); push() } }
                    Box(Modifier.weight(1f)) { AmountField(if (r.min > 0) r.min.toString() else "", "الحد الأدنى") { rows[i] = r.copy(min = it.toIntOrNull() ?: 0); push() } }
                    Box(Modifier.weight(1f)) { AmountField(if (r.max > 0) r.max.toString() else "", "الحد الأقصى") { rows[i] = r.copy(max = it.toIntOrNull() ?: 0); push() } }
                }
                Box(Modifier.padding(top = 6.dp)) { Field(r.hint, "نوع الرابط: رابط المنشور / الستوري / الفيديو") { rows[i] = r.copy(hint = it.take(40)); push() } }
            } else T("+ خيارات الرشق (كمية، حد أدنى وأقصى، رابط)", 12, C.PSoft, true, Modifier.padding(top = 8.dp).click { open.add(i) })
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.P.copy(alpha = .16f)).click { rows.add(Opt("", 0)) }.padding(13.dp), Arrangement.Center, Alignment.CenterVertically) { Ico("plus", C.PSoft, 20.dp, 2.4f); Spacer(Modifier.width(6.dp)); T("إضافة خدمة", 14, C.PSoft, true) }
}

@Composable
fun AdmCampaigns(st: AppState) = CrudScreen(st, "إعلانات المشاهدة", "campaigns", "play", listOf(F("brand", "اسم المعلن"), F("title", "عنوان الإعلان"), F("text", "نص الإعلان", "area"), F("logo", "الشعار", hint = "netflix / canva / discord"), F("active", "فعّال", "bool")),
    JSONObject().put("active", true), { it.optString("title") }, { it.optString("brand") })

@Composable
fun AdmGifts(st: AppState) = CrudScreen(st, "الهدايا اليومية", "gifts", "gift", listOf(F("title", "اسم الهدية"), F("adsRequired", "عدد الإعلانات المطلوبة", "num"), F("points", "النقاط الممنوحة", "num"), F("active", "فعّالة", "bool")),
    JSONObject().put("active", true), { it.optString("title") }, { "شاهد ${it.optInt("adsRequired")} إعلانات = ${it.optInt("points")} نقطة" })

@Composable
fun AdmBroadcasts(st: AppState) = CrudScreen(st, "إعلانات للجميع", "broadcasts", "megaphone", listOf(F("title", "عنوان الإعلان"), F("text", "الوصف المختصر", "area"), F("details", "التفاصيل الكاملة", "area"), F("img", "صورة الإعلان (تملأ الشاشة)", "img"), F("vid", "فيديو الإعلان (اختياري)", "video"), F("notify", "إرسال إشعار فوري لكل الأجهزة", "bool"), F("active", "ظاهر للجميع", "bool")),
    JSONObject().put("active", true).put("notify", true), { it.optString("title") }, { fmtDate(it.optLong("ts")) + (if (it.optString("vid").isNotEmpty()) " • فيديو" else "") })

// ---------------- الإعدادات ----------------
@Composable
fun ConfigScreen(st: AppState, title: String, groups: List<Pair<String, List<F>>>) = Page {
    val form = remember { mutableStateMapOf<String, String>() }; var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { groups.forEach { g -> g.second.forEach { f -> form[f.key] = if (f.kind == "bool") (if (st.config.has(f.key)) st.cb(f.key) else f.key in setOf("adminNotify", "contestOn", "allowTransfers")).toString() else st.config.opt(f.key)?.toString() ?: (mapOf("dailyGift" to "10", "weeklyGift" to "15")[f.key] ?: "") } }; loaded = true }
    Header(title, { st.back() })
    if (!loaded) return@Page
    groups.forEach { (g, fs) ->
        Group(g)
        fs.forEach { f ->
            if (f.kind == "bool") SettingRow("settings", f.label, f.hint, trailing = { Toggle(form[f.key] == "true") { form[f.key] = it.toString() } }, onClick = { form[f.key] = (form[f.key] != "true").toString() })
            else Labeled(f.label, form[f.key] ?: "", f.hint, if (f.kind == "num") KeyboardType.Number else KeyboardType.Text, height = if (f.kind == "area") 100 else 0) { form[f.key] = if (f.kind == "num") it.filter(Char::isDigit).take(9) else it }
        }
    }
    Spacer(Modifier.height(16.dp))
    PrimaryBtn("حفظ الإعدادات") {
        val o = JSONObject()
        groups.forEach { g -> g.second.forEach { f -> val v = form[f.key] ?: ""; when (f.kind) { "num" -> o.put(f.key, v.toIntOrNull() ?: 0); "bool" -> o.put(f.key, v == "true"); else -> o.put(f.key, v) } } }
        if (o.optInt("adminSharePct", 0) !in 0..100) { st.say("النسبة من 0 إلى 100"); return@PrimaryBtn }
        st.run { Db.patch("config", o); st.refreshAll(); st.say("تم حفظ الإعدادات"); st.back() }
    }
}

@Composable
fun AdmInternal(st: AppState) = ConfigScreen(st, "الإعدادات الداخلية", listOf(
    "الإعلانات والأرباح" to listOf(F("adGross", "إيراد المشاهدة الواحدة ($CUR)", "num"), F("adminSharePct", "حصة المسؤول %", "num"), F("dailyAdLimit", "الحد اليومي لمشاهدات المستخدم", "num"), F("adSeconds", "مدة الإعلان بالثواني", "num")),
    "المحفظة والعملات" to listOf(F("usdRate", "سعر الدولار بالدينار", "num"), F("pointsPerDollar", "عدد النقاط المعادلة لدولار", "num"), F("minWithdraw", "الحد الأدنى للسحب", "num"), F("allowTransfers", "السماح بتحويل الرصيد بين المستخدمين", "bool")),
    "الهدايا والمسابقة" to listOf(F("dailyGift", "الهدية اليومية ($CUR)", "num"), F("weeklyGift", "الهدية الأسبوعية ($CUR)", "num"), F("contestOn", "إظهار بطاقة مسابقة أعلى المستخدمين", "bool"), F("contestText", "نص المسابقة", "area")),
    "إشعاراتي كمسؤول" to listOf(F("adminNotify", "إشعار عند تسجيل مستخدم جديد أو طلب أو شحن أو رسالة", "bool")),
    "المتجر" to listOf(F("maintenance", "وضع الصيانة (يمنع الشراء)", "bool"), F("allowUserAds", "السماح للمستخدمين بنشر إعلانات", "bool"), F("notice", "إشعار أعلى الصفحة الرئيسية", "area", "اتركه فارغاً للإخفاء"))))

@Composable
fun AdmExternal(st: AppState) = ConfigScreen(st, "الإعدادات الخارجية", listOf(
    "الدفع الخارجي" to listOf(F("masterKey", "رقم حساب الماستر كي لاستلام الشحن", hint = "رقم الحساب / الاسم"), F("payInfo", "معلومات الدفع التي تظهر للمستخدمين", "area", "زين كاش / آسيا حوالة / رقم الحساب")),
    "التواصل والدعم" to listOf(F("supportPhone", "رقم الدعم", hint = "07XXXXXXXXX"), F("supportTelegram", "حساب تيليجرام"), F("supportEmail", "بريد الدعم")),
    "نصوص التطبيق" to listOf(F("terms", "الشروط والسياسة", "area"), F("about", "نبذة عن المتجر", "area"))))

// ---------------- أدوات ----------------
@Composable
fun AdmToolsScreen(st: AppState) = Page {
    var amt by remember { mutableStateOf("") }; var pts by remember { mutableStateOf("") }
    Header("الأدوات والمنح الجماعية", { st.back() })
    Group("منح جماعي لكل المستخدمين")
    SectionLabel("رصيد ($CUR) لكل مستخدم", 8); AmountField(amt, "0") { amt = it }
    Spacer(Modifier.height(8.dp)); SmallBtn("منح الرصيد للجميع", C.Ok, Modifier.fillMaxWidth()) { val n = amt.toIntOrNull() ?: 0; if (n > 0) st.run { Db.list("users").forEach { st.credit(it.first, n, "iqd", "منحة من الإدارة") }; st.say("تم المنح للجميع") } }
    Labeled("نقاط لكل مستخدم", pts, "0", KeyboardType.Number) { pts = it.filter(Char::isDigit).take(8) }
    Spacer(Modifier.height(8.dp)); SmallBtn("منح النقاط للجميع", C.Ok, Modifier.fillMaxWidth()) { val n = pts.toIntOrNull() ?: 0; if (n > 0) st.run { Db.list("users").forEach { st.credit(it.first, n, "pts", "منحة نقاط من الإدارة") }; st.say("تم المنح للجميع") } }
    Group("صيانة")
    SettingRow("refresh", "تصفير عدّاد مشاهدات اليوم", "يسمح للجميع بمشاهدة إعلانات جديدة") { st.run { Db.list("users").forEach { Db.put("users/${it.first}/adsCount", 0) }; st.refreshAll(); st.say("تم التصفير") } }
    SettingRow("trash", "حذف الطلبات الملغية", "تنظيف سجل الطلبات", tint = C.Danger) { st.run { Db.list("orders").filter { it.second.optString("status") == ORDER_STATUS[3] }.forEach { Db.delete("orders/${it.first}"); Db.delete("userOrders/${it.second.optString("uid")}/${it.first}") }; st.say("تم الحذف") } }
    SettingRow("bell", "إرسال إعلان للجميع", "إنشاء إعلان يظهر في رئيسية الجميع") { st.go("adm_broadcasts") }
}

@Composable
fun AdmStatusScreen(st: AppState) = Page {
    Header("حالة النظام", { st.back() })
    listOf("وضع التخزين" to if (st.cfg.cloud) "سحابي" else "محلي على هذا الجهاز", "تسجيل جوجل" to if (st.cfg.googleReady) "مفعّل" else "غير مفعّل", "معرّف المسؤول" to st.adminUid.takeLast(10).ifEmpty { "-" }, "إصدار التطبيق" to "1.0", "سعر الدولار" to num(st.usdRate) + " " + CUR, "وضع الصيانة" to if (st.cb("maintenance")) "مفعّل" else "متوقف").forEach { (l, v) ->
        Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).card(14.dp).padding(15.dp), Arrangement.SpaceBetween) { T(l, 14, C.Sub); T(v, 14, bold = true) }
    }
}

@Composable
fun AdmCoupons(st: AppState) = CrudScreen(st, "كوبونات الخصم", "coupons", "tag", listOf(F("code", "كود الخصم", hint = "RAMADAN20"), F("percent", "نسبة الخصم %", "num"), F("maxUses", "أقصى عدد استخدامات (0 = بلا حد)", "num"), F("active", "فعّال", "bool")),
    JSONObject().put("active", true), { it.optString("code") }, { "خصم ${it.optInt("percent")}% • استُخدم ${it.optInt("used")} مرة" })

@Composable
fun AdmReportsScreen(st: AppState) = Page {
    var orders by remember { mutableStateOf<List<Order>?>(null) }
    LaunchedEffect(Unit) { orders = Db.list("orders").map { it.second.toOrder(it.first) } }
    Header("تقارير المبيعات", { st.back() })
    val os = orders ?: run { Empty("جاري التحميل..."); return@Page }
    val valid = os.filter { it.status != ORDER_STATUS[3] }
    val day = 86400000L; val today0 = java.util.Calendar.getInstance().also { it.set(java.util.Calendar.HOUR_OF_DAY, 0); it.set(java.util.Calendar.MINUTE, 0); it.set(java.util.Calendar.SECOND, 0) }.timeInMillis
    val days = (6 downTo 0).map { k -> val s = today0 - k * day; Triple(fmtDate(s, "dd/MM"), valid.filter { it.ts >= s && it.ts < s + day }.sumOf { it.total }, valid.count { it.ts >= s && it.ts < s + day }) }
    val mx = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { StatBox("إجمالي المبيعات", money(valid.sumOf { it.total }), "money", Modifier.weight(1f)); StatBox("عدد الطلبات", valid.size.toString(), "cart", Modifier.weight(1f)) }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).card(18.dp).padding(16.dp)) {
        T("مبيعات آخر 7 أيام", 14, bold = true)
        Row(Modifier.fillMaxWidth().height(130.dp).padding(top = 10.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
            days.forEachIndexed { i, (l, v, n) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                T(if (n > 0) n.toString() else "", 10, C.PSoft, true)
                Box(Modifier.width(20.dp).height((6 + 80f * v / mx).dp).clip(RoundedCornerShape(6.dp)).background(if (i == 6) C.Btn else androidx.compose.ui.graphics.Brush.verticalGradient(listOf(C.PSoft.copy(alpha = .6f), C.PSoft.copy(alpha = .25f)))))
                T(l, 9, C.Muted, modifier = Modifier.padding(top = 4.dp), maxLines = 1) } }
        }
    }
    T("أفضل المنتجات مبيعاً", 15, bold = true, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
    valid.groupBy { it.name }.map { (n, l) -> Triple(n, l.sumOf { it.qty }, l.sumOf { it.total }) }.sortedByDescending { it.second }.take(8).forEachIndexed { i, (n, q, t) ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(C.Sel), Alignment.Center) { T((i + 1).toString(), 13, C.PSoft, true) }; Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { T(n, 14, bold = true, maxLines = 1); T("$q قطعة", 11, C.Muted) }; T(money(t), 13, C.Ok, true)
        }
    }
    if (valid.isEmpty()) Empty("لا توجد مبيعات بعد")
}

@Composable
fun AdmActivityScreen(st: AppState) = Page {
    var ev by remember { mutableStateOf<List<Triple<Long, String, String>>?>(null) }
    LaunchedEffect(Unit) {
        val l = mutableListOf<Triple<Long, String, String>>()
        Db.list("orders").forEach { (_, o) -> l.add(Triple(o.optLong("ts"), "cart", "طلب جديد: ${o.optString("name")} من ${o.optString("userName")} (${money(o.optInt("total"))})")) }
        Db.list("requests").forEach { (_, o) -> l.add(Triple(o.optLong("ts"), "money", "طلب شحن ${if (o.optString("unit") == "usd") "$" + o.optInt("amount") else money(o.optInt("amount"))} من ${o.optString("name", o.optString("username"))} — ${when (o.optString("status")) { "approved" -> "مقبول"; "rejected" -> "مرفوض"; "hold" -> "انتظار"; else -> "جديد" }}")) }
        Db.list("users").forEach { (_, o) -> if (o.optLong("createdAt") > 0) l.add(Triple(o.optLong("createdAt"), "user", "انضم مستخدم جديد: ${o.optString("name")}")) }
        ev = l.sortedByDescending { it.first }.take(60)
    }
    Header("سجل النشاط", { st.back() })
    val l = ev ?: run { Empty("جاري التحميل..."); return@Page }
    if (l.isEmpty()) Empty("لا يوجد نشاط بعد")
    l.forEach { (ts, ic, t) -> Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(iconColor(ic).copy(alpha = .18f)), Alignment.Center) { Ico(ic, iconColor(ic), 22.dp) }; Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { T(t, 13, bold = true); T(fmtDate(ts), 11, C.Muted) } } }
}



@Composable
fun AdmCardReqs(st: AppState) = Page {
    Header("طلبات تحديث البطاقة", { st.back() })
    LaunchedEffect(Unit) { st.loadCardReqs() }
    if (st.cardReqs.isEmpty()) Empty("لا توجد طلبات")
    st.cardReqs.forEach { (k, r) ->
        val status = r.optString("status"); val col = when (status) { "approved" -> C.Ok; "rejected" -> C.Danger; else -> C.Warn }
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(18.dp, C.Card, col.copy(alpha = .5f)).padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { T(r.optString("name") + " (@" + r.optString("username") + ")", 14, bold = true, modifier = Modifier.weight(1f)); T(when (status) { "approved" -> "تمت الموافقة"; "rejected" -> "مرفوض"; else -> "بانتظار" }, 12, col, true) }
            T("البطاقة: " + r.optString("card"), 12, C.Muted, modifier = Modifier.padding(top = 4.dp))
            T("السبب: " + r.optString("reason"), 13, modifier = Modifier.padding(top = 4.dp))
            if (r.optString("details").isNotEmpty()) T(r.optString("details"), 12, C.Sub, modifier = Modifier.padding(top = 2.dp))
            if (status == "approved") T("البطاقة الجديدة: " + r.optString("newCard"), 12, C.Ok, true, Modifier.padding(top = 4.dp))
            if (status == "pending") Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { SmallBtn("موافقة وإصدار بطاقة جديدة", C.Ok, Modifier.weight(1f)) { st.approveCardUpdate(k, r) }; SmallBtn("رفض", C.Danger) { st.rejectCardUpdate(k) } }
        }
    }
}
