package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Calendar

// ---------------- المحفظة ----------------
@Composable
fun WalletScreen(st: AppState) = Page {
    val u = st.user ?: return@Page
    var tab by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { st.run { st.refreshAll() } }
    Header("المحفظة", { st.reset("home") }, right = "refresh", onRight = { st.run { st.refreshAll(); st.say("تم التحديث") } })
    WalletCard(st, st.cardId.ifEmpty { "9000000000000000" }, u.name, st.cardExp.ifEmpty { "--/--" }, st.flipCard) { st.flipCard = !st.flipCard }
    T("اضغط على البطاقة لعرض الباركود", 11, C.Muted, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), align = TextAlign.Center)
    val hide = st.pb("hideBalance", false)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f).card(16.dp).padding(14.dp)) {
            T("الرصيد", 12, C.Muted); T(if (hide) "••••••" else money(st.balance), 20, bold = true, modifier = Modifier.padding(top = 4.dp))
            if (st.pb("showUsd", true) && !hide) T("≈ $" + String.format("%.2f", st.balance.toDouble() / st.usdRate), 12, C.PSoft, modifier = Modifier.padding(top = 2.dp))
        }
        Column(Modifier.weight(1f).card(16.dp).padding(14.dp)) { T("النقاط", 12, C.Muted); T(if (hide) "••••" else num(st.points), 20, C.Warn, true, Modifier.padding(top = 4.dp)); T("نقطة", 12, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
        PrimaryBtn("إضافة رصيد", "plus", modifier = Modifier.weight(1f)) { st.error = ""; st.go("addfunds") }
        PrimaryBtn("تحويل رصيد", "send", outline = true, modifier = Modifier.weight(1f)) { st.error = ""; st.go("transfer") }
    }
    // إحصائيات
    val cal = Calendar.getInstance(); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); val dayStart = cal.timeInMillis
    cal.set(Calendar.DAY_OF_MONTH, 1); val monthStart = cal.timeInMillis
    val iq = st.ledger.filter { it.unit == "iqd" }
    val todaySpend = -iq.filter { it.amount < 0 && it.ts >= dayStart }.sumOf { it.amount }
    val monthSpend = -iq.filter { it.amount < 0 && it.ts >= monthStart }.sumOf { it.amount }
    val income = iq.filter { it.amount > 0 }.sumOf { it.amount }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
        StatBox("إنفاق اليوم", money(todaySpend), "down", Modifier.weight(1f), C.Danger)
        StatBox("إنفاق الشهر", money(monthSpend), "chart", Modifier.weight(1f), C.Warn)
        StatBox("إجمالي الوارد", money(income), "up", Modifier.weight(1f), C.Ok)
    }
    Spacer(Modifier.height(14.dp))
    Tabs(listOf("الكل", "الوارد (الإيصالات)", "الصرف (المشتريات)"), tab) { tab = it }
    val l = st.ledger.filter { tab == 0 || (tab == 1 && it.amount > 0) || (tab == 2 && it.amount < 0) }
    if (l.isEmpty()) Empty("لا توجد عمليات بعد")
    l.take(80).forEach { e ->
        val pos = e.amount > 0
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background((if (pos) C.Ok else C.Danger).copy(alpha = .18f)), Alignment.Center) { Ico(if (pos) "down" else "up", if (pos) C.Ok else C.Danger, 22.dp) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(e.note, 14, bold = true); T(fmtDate(e.ts), 11, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
            T((if (pos) "+" else "") + (if (e.unit == "pts") "${num(e.amount)} نقطة" else money(e.amount)), 14, if (pos) C.Ok else C.Danger, true)
        }
    }
}

// ---------------- إضافة رصيد ----------------
@Composable
fun AddFundsScreen(st: AppState) = Page {
    var amt by remember { mutableStateOf("") }; var usd by remember { mutableStateOf(false) }
    Header("إضافة رصيد", { st.back() })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Banner).padding(16.dp)) {
        T("كيف تعمل الإضافة؟", 15, Color.White, true)
        T("أدخل المبلغ وأرسل الطلب، وستُفتح لك محادثة مباشرة مع المسؤول. بعد تحويلك يوافق المسؤول فيُضاف الرصيد لمحفظتك فوراً.", 13, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 6.dp))
    }
    SectionLabel("العملة", 16)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        listOf("دينار عراقي (IQD)" to false, "دولار (USD)" to true).forEach { (l, v) ->
            val on = usd == v
            Box(Modifier.weight(1f).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { usd = v }.padding(vertical = 14.dp), Alignment.Center) { T(l, 14, bold = on) }
        }
    }
    Labeled("المبلغ" + if (usd) " بالدولار" else " بالدينار", amt, "0", KeyboardType.Number) { amt = it.filter(Char::isDigit).take(9) }
    val n = amt.toIntOrNull() ?: 0
    if (n > 0) T(if (usd) "≈ ${money(n * st.usdRate)}  (سعر الصرف ${num(st.usdRate)} $CUR للدولار)" else "≈ $" + String.format("%.2f", n.toDouble() / st.usdRate), 13, C.PSoft, modifier = Modifier.padding(top = 8.dp))
    if (st.cs("payInfo").isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 14.dp).card(14.dp).padding(14.dp)) { T("معلومات الدفع", 14, bold = true); T(st.cs("payInfo"), 13, C.Sub, modifier = Modifier.padding(top = 4.dp)) }
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
    Spacer(Modifier.height(16.dp))
    PrimaryBtn(if (st.busy) "جاري الإرسال..." else "إرسال الطلب للمسؤول", "send") {
        if (st.busy) return@PrimaryBtn
        st.busy = true; st.submitFund(n, if (usd) "usd" else "iqd") { e -> st.error = e ?: ""; st.busy = false }
    }
}

// ---------------- تحويل رصيد ----------------
@Composable
fun TransferScreen(st: AppState) = Page {
    var card by remember { mutableStateOf("") }; var amt by remember { mutableStateOf("") }
    Header("تحويل رصيد", { st.back() })
    Row(Modifier.fillMaxWidth().card(14.dp).padding(14.dp), Arrangement.SpaceBetween) { T("رصيدك المتاح", 14, C.Sub); T(money(st.balance), 16, bold = true) }
    Labeled("رقم بطاقة المستلم (16 رقماً)", card, "9XXX XXXX XXXX XXXX", KeyboardType.Number) { card = it.filter(Char::isDigit).take(16) }
    Labeled("المبلغ بالدينار", amt, "0", KeyboardType.Number) { amt = it.filter(Char::isDigit).take(9) }
    T("لا يظهر رقم بطاقة أي مستخدم للآخرين، يحصل عليه المسؤول فقط. اطلب الرقم من المستلم مباشرة.", 12, C.Muted, modifier = Modifier.padding(top = 10.dp))
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
    Spacer(Modifier.height(16.dp))
    PrimaryBtn(if (st.busy) "جاري التحويل..." else "تأكيد التحويل", "send") {
        if (st.busy) return@PrimaryBtn
        st.busy = true; st.transfer(card, amt.toIntOrNull() ?: 0) { e -> st.busy = false; if (e == null) { st.say("تم التحويل بنجاح"); st.error = ""; st.back() } else st.error = e }
    }
}

// ---------------- اربح من الإعلانات ----------------
@Composable
fun EarnScreen(st: AppState) = Page {
    val gross = st.ci("adGross"); val adm = gross * st.ci("adminSharePct") / 100; val lim = st.ci("dailyAdLimit").coerceAtLeast(1)
    Header("اربح من الإعلانات", { st.reset("home") })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Banner).padding(18.dp)) {
        T("رصيدك الحالي", 13, Color(0xFFE3DEFF)); T(money(st.balance), 30, Color.White, true)
        T("اليوم: ${st.adsToday} / $lim مشاهدة", 13, Color.White, modifier = Modifier.padding(top = 10.dp))
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(7.dp).clip(CircleShape).background(Color.White.copy(alpha = .25f))) { Box(Modifier.fillMaxWidth((st.adsToday.toFloat() / lim).coerceIn(0f, 1f)).fillMaxHeight().background(Color.White)) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp).card(14.dp).padding(14.dp), Arrangement.SpaceBetween) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { T("ربحك من المشاهدة", 11, C.Muted); T(money(gross - adm), 15, C.Ok, true) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { T("حصة المنصة (${st.ci("adminSharePct")}%)", 11, C.Muted); T(money(adm), 15, bold = true) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { T("إيراد الإعلان", 11, C.Muted); T(money(gross), 15, bold = true) }
    }
    SettingRow("gift", "الهدايا اليومية", "شاهد إعلانات واستلم نقاطاً مجانية") { st.go("gifts") }
    T("اختر إعلاناً", 17, bold = true, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp))
    if (st.campaigns.isEmpty()) Empty("لا توجد إعلانات متاحة الآن")
    st.campaigns.forEach { (id, c) ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().click { if (st.canWatch()) { st.watchId = id; st.go("watch") } else st.say("وصلت للحد اليومي") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(c.optString("logo", "c:" + c.optString("brand").take(1)), 54.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { T(c.optString("title"), 15, bold = true); T(c.optString("text"), 12, C.Muted) }
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (st.canWatch()) C.P else C.Line).padding(horizontal = 12.dp, vertical = 8.dp)) { T("+" + (gross - adm), 13, Color.White, true) }
        }
    }
    if (!st.canWatch()) T("وصلت للحد اليومي، عُد غداً لمشاهدة المزيد.", 13, C.Warn, modifier = Modifier.padding(top = 6.dp))
}

@Composable
fun WatchScreen(st: AppState) = Page {
    val c = st.campaigns.firstOrNull { it.first == st.watchId }?.second ?: st.campaigns.firstOrNull()?.second ?: org.json.JSONObject()
    val total = st.ci("adSeconds").coerceIn(3, 60)
    var sec by remember { mutableIntStateOf(total) }; var claimed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (sec > 0) { delay(1000); sec-- } }
    val gross = st.ci("adGross"); val usr = gross - gross * st.ci("adminSharePct") / 100
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T(if (sec > 0) "المكافأة بعد $sec ثانية" else "اكتملت المشاهدة", 14, C.Sub)
        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(C.Card).padding(horizontal = 8.dp, vertical = 3.dp)) { T("إعلان", 11, C.Muted) }
    }
    Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(C.Line)) { Box(Modifier.fillMaxWidth((total - sec) / total.toFloat()).fillMaxHeight().background(C.Btn)) }
    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp).clip(RoundedCornerShape(22.dp)).background(C.Banner).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(c.optString("logo", "c:؟"), 110.dp); T(c.optString("title"), 24, Color.White, true, Modifier.padding(top = 18.dp), TextAlign.Center); T(c.optString("text"), 15, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 8.dp), align = TextAlign.Center)
        T(c.optString("brand"), 13, Color(0xFFE3DEFF), modifier = Modifier.padding(top = 14.dp))
    }
    PrimaryBtn(if (sec > 0) "انتظر $sec" else "استلام $usr $CUR") { if (sec > 0 || claimed) return@PrimaryBtn; claimed = true; st.creditAd(); st.back() }
    T("حصتك ${100 - st.ci("adminSharePct")}% من إيراد الإعلان، و${st.ci("adminSharePct")}% لصاحب التطبيق.", 12, C.Muted, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), align = TextAlign.Center)
}

// ---------------- الهدايا اليومية ----------------
@Composable
fun GiftsScreen(st: AppState) = Page {
    Header("الهدايا اليومية", { st.back() })
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Banner).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Ico("gift", Color.White, 34.dp); Spacer(Modifier.width(12.dp)); Column { T("شاهدت اليوم ${st.adsToday} إعلاناً", 17, Color.White, true); T("رصيد نقاطك: ${num(st.points)} نقطة", 13, Color(0xFFE3DEFF)) } }
    }
    Spacer(Modifier.height(14.dp))
    if (st.gifts.isEmpty()) Empty("لا توجد هدايا حالياً")
    st.gifts.sortedBy { it.second.optInt("adsRequired") }.forEach { (id, g) ->
        val need = g.optInt("adsRequired"); val done = id in st.claims; val ready = st.adsToday >= need
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(C.Warn.copy(alpha = .18f)), Alignment.Center) { Ico("gift", C.Warn, 26.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(g.optString("title"), 16, bold = true); T("شاهد $need إعلانات لتحصل على ${g.optInt("points")} نقطة", 12, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (done) C.Line else if (ready) C.Ok else C.P).click { if (done) st.say("استلمتها اليوم") else if (ready) st.claimGift(id, g) else st.go("earn") }.padding(horizontal = 14.dp, vertical = 9.dp)) { T(if (done) "تم الاستلام" else if (ready) "استلم" else "شاهد", 13, Color.White, true) }
            }
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(7.dp).clip(CircleShape).background(C.Line)) { Box(Modifier.fillMaxWidth((st.adsToday.toFloat() / need.coerceAtLeast(1)).coerceIn(0f, 1f)).fillMaxHeight().background(if (ready) C.Ok else C.P)) }
            T("${minOf(st.adsToday, need)} / $need", 11, C.Muted, modifier = Modifier.padding(top = 4.dp))
        }
    }
    T("تتجدد الهدايا كل يوم، والنقاط تُستخدم لشراء المنتجات التي يحدد المسؤول سعرها بالنقاط.", 12, C.Muted, modifier = Modifier.padding(top = 8.dp))
}
