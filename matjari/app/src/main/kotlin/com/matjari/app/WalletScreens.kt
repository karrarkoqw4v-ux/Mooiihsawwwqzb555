package com.matjari.app

import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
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
    val act = androidx.compose.ui.platform.LocalContext.current as androidx.fragment.app.FragmentActivity
    WalletCard(st, st.cardId.ifEmpty { "9000000000000000" }, u.name, st.cardExp.ifEmpty { "--/--" }, st.flipCard && !st.cardLocked, masked = st.hideCard, locked = st.cardLocked) { if (st.cardLocked) st.unlockCard(act) else if (!st.hideCard) st.flipCard = !st.flipCard }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
        Row(Modifier.weight(1f).card(14.dp).click { st.hideCard = !st.hideCard }.padding(vertical = 11.dp), Arrangement.Center, Alignment.CenterVertically) { Ico("eye", if (st.hideCard) C.Warn else C.PSoft, 20.dp); Spacer(Modifier.width(6.dp)); T(if (st.hideCard) "إظهار المعلومات" else "إخفاء المعلومات", 12, bold = true, maxLines = 1) }
        Row(Modifier.weight(1f).card(14.dp, if (st.cardLocked) C.Danger.copy(alpha = .15f) else C.Card, if (st.cardLocked) C.Danger else C.Line).click { if (st.cardLocked) st.unlockCard(act) else st.lockCard() }.padding(vertical = 11.dp), Arrangement.Center, Alignment.CenterVertically) { Ico("lock", if (st.cardLocked) C.Danger else C.Warn, 20.dp); Spacer(Modifier.width(6.dp)); T(if (st.cardLocked) "فتح بالبصمة" else "قفل البطاقة", 12, bold = true, maxLines = 1) }
    }
    if (!st.cardLocked) T("اضغط على البطاقة لعرض الباركود", 11, C.Muted, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), align = TextAlign.Center)
    val hide = st.pb("hideBalance", false) || st.cardLocked
    // الرصيد: شكل مختلف لكل تصميم
    val balTap = Modifier.click { if (!st.cardLocked) st.setPb("hideBalance", !st.pb("hideBalance", false)) }
    when (D.fam) {
        1, 4, 5 -> Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(if (D.fam == 4) 16.dp else 26.dp)).background(C.Banner).then(balTap).padding(20.dp)) {
            T("الرصيد المتاح", 13, Color(0xFFE3DEFF)); T(if (hide) "••••••" else money(st.balance), 34, Color.White, true, Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Ico("star", C.Warn, 20.dp); Spacer(Modifier.width(4.dp)); T(if (hide) "••••" else num(st.points) + " نقطة", 15, Color.White, true) }
        }
        2, 3 -> Row(Modifier.fillMaxWidth().padding(top = 14.dp).then(balTap), Arrangement.SpaceBetween, Alignment.Bottom) {
            Column { T("الرصيد", 12, C.Muted); T(if (hide) "••••••" else money(st.balance), 30, bold = true) }
            Row(verticalAlignment = Alignment.CenterVertically) { Ico("star", C.Warn, 20.dp); Spacer(Modifier.width(4.dp)); T(if (hide) "••••" else num(st.points), 18, bold = true) }
        }
        else -> Column(Modifier.fillMaxWidth().padding(top = 12.dp).card(24.dp).click { if (!st.cardLocked) st.setPb("hideBalance", !st.pb("hideBalance", false)) }.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { Row(verticalAlignment = Alignment.CenterVertically) { T("الرصيد المتاح", 12, C.Muted); Spacer(Modifier.width(6.dp)); Ico("eye", if (hide) C.Warn else C.Muted, 16.dp) }; T(if (hide) "••••••" else money(st.balance), 26, bold = true, modifier = Modifier.padding(top = 2.dp)); if (st.pb("showUsd", true) && !hide) T("≈ $" + String.format("%.2f", st.balance.toDouble() / st.usdRate), 12, C.PSoft) }
            Column(horizontalAlignment = Alignment.End) { T("النقاط", 12, C.Muted); Row(verticalAlignment = Alignment.CenterVertically) { Ico("star", C.Warn, 20.dp); Spacer(Modifier.width(4.dp)); T(if (hide) "••••" else num(st.points), 22, C.Warn, true) } }
        }
    }
    }
    // أزرار سريعة
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween) {
        listOf(Triple("plus", "إضافة رصيد", "addfunds"), Triple("send", "تحويل", "transfer"), Triple("chat", "الرسائل", "chats"), Triple("gift", "الهدايا", "gifts")).forEachIndexed { i, (ic, l, t) ->
            Column(Modifier.weight(1f).click { st.error = ""; if (st.cardLocked && (t == "transfer" || t == "addfunds")) st.say("البطاقة مقفلة، افتحها بالبصمة أولاً") else st.go(t) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(62.dp).then(if (i == 0) Modifier.shadow(12.dp, CircleShape, ambientColor = C.P, spotColor = C.P).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(C.P, Color.White, .22f), C.P, C.P2))) else Modifier.card(40.dp)), Alignment.Center) { Ico(ic, if (i == 0) Color.White else C.PSoft, 25.dp, 2.6f) }
                T(l, 12, modifier = Modifier.padding(top = 7.dp), bold = true, maxLines = 1)
            }
        }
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
    // مخطط الإنفاق لآخر 6 أشهر
    val months = (5 downTo 0).map { k -> val c = Calendar.getInstance(); c.set(Calendar.DAY_OF_MONTH, 1); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.add(Calendar.MONTH, -k); val s = c.timeInMillis; c.add(Calendar.MONTH, 1); Triple(c.also { it.add(Calendar.MONTH, -1) }.get(Calendar.MONTH) + 1, s, s + 31L * 86400000) }
    val vals = months.map { (_, s, e) -> val ms = Calendar.getInstance().apply { timeInMillis = s; add(Calendar.MONTH, 1) }.timeInMillis; -iq.filter { it.amount < 0 && it.ts >= s && it.ts < ms }.sumOf { it.amount } }
    val mx = (vals.maxOrNull() ?: 0).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).card(18.dp).padding(16.dp)) {
        T("الإنفاق خلال 6 أشهر", 14, bold = true)
        Row(Modifier.fillMaxWidth().height(110.dp).padding(top = 10.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
            months.forEachIndexed { i, (mo, _, _) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(Modifier.width(22.dp).height((8 + 70f * vals[i] / mx).dp).clip(RoundedCornerShape(6.dp)).background(if (i == 5) C.Btn else androidx.compose.ui.graphics.Brush.verticalGradient(listOf(C.PSoft.copy(alpha = .55f), C.PSoft.copy(alpha = .25f)))))
                    T(mo.toString(), 11, C.Muted, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    if (st.cardLocked) { Column(Modifier.fillMaxWidth().card(16.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico("lock", C.Danger, 36.dp); T("البطاقة مقفلة", 16, bold = true, modifier = Modifier.padding(top = 8.dp)); T("المعاملات والأرصدة مخفية ولا يمكن تنفيذ أي عملية حتى تفتحها بالبصمة أو الوجه.", 12, C.Muted, modifier = Modifier.padding(top = 4.dp), align = TextAlign.Center) }; return@Page }
    Tabs(listOf("الكل", "الوارد (الإيصالات)", "الصرف (المشتريات)"), tab) { tab = it }
    val l = st.ledger.filter { tab == 0 || (tab == 1 && it.amount > 0) || (tab == 2 && it.amount < 0) }
    if (l.isEmpty()) Empty("لا توجد عمليات بعد")
    l.take(80).forEach { e ->
        val pos = e.amount > 0
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(16.dp).click { st.go("receipt", e.key) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background((if (pos) C.Ok else C.Danger).copy(alpha = .18f)), Alignment.Center) { Ico(if (pos) "down" else "up", if (pos) C.Ok else C.Danger, 22.dp) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(e.note, 14, bold = true, maxLines = 1); T(fmtDate(e.ts), 11, C.Muted, modifier = Modifier.padding(top = 2.dp)) }
            Column(horizontalAlignment = Alignment.End) { T((if (pos) "+" else "") + (if (e.unit == "pts") "${num(e.amount)} نقطة" else money(e.amount)), 14, if (pos) C.Ok else C.Danger, true); T("ناجحة", 10, C.Ok) }
        }
    }
}

// ---------------- إيصال عملية ----------------
@Composable
fun ReceiptScreen(st: AppState) = Page {
    val e = st.ledger.firstOrNull { it.key == st.arg }
    Header("إيصال العملية", { st.back() })
    if (e == null) { Empty("العملية غير موجودة"); return@Page }
    val pos = e.amount > 0; val col = if (pos || e.note.contains("شراء")) C.Ok else C.Danger
    Column(Modifier.fillMaxWidth().card(22.dp).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(col.copy(alpha = .18f)), Alignment.Center) { Box(Modifier.size(52.dp).clip(CircleShape).background(col), Alignment.Center) { Ico("check", Color.White, 30.dp, 3.2f) } }
        T("عملية ناجحة", 16, col, true, Modifier.padding(top = 12.dp))
        T((if (pos) "+" else "-") + (if (e.unit == "pts") "${num(kotlin.math.abs(e.amount))} نقطة" else money(kotlin.math.abs(e.amount))), 30, bold = true, modifier = Modifier.padding(top = 4.dp))
        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(1.dp).background(C.Line))
        ReceiptRow("نوع العملية", if (pos) "إيداع / وارد" else "سحب / صرف")
        ReceiptRow("الوصف", e.note)
        ReceiptRow("التاريخ والوقت", fmtDate(e.ts))
        ReceiptRow("اسم الحساب", st.user?.name ?: "")
        ReceiptRow("رقم البطاقة", ltr("•••• " + st.cardId.takeLast(4)))
        ReceiptRow("الرقم المرجعي", ltr(e.key.takeLast(10).uppercase()), true)
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(1.dp).background(C.Line))
        Barcode(e.key.filter(Char::isDigit).padEnd(12, '0').take(12), Modifier.fillMaxWidth().height(44.dp), C.Text)
    }
    Spacer(Modifier.height(14.dp))
    PrimaryBtn("مشاركة الإيصال", "share", outline = true) {
        val t = "إيصال متجري\n${e.note}\n${if (e.unit == "pts") num(e.amount) + " نقطة" else money(e.amount)}\n${fmtDate(e.ts)}\nالمرجع: ${e.key.takeLast(10).uppercase()}"
        st.ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, t), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

// ---------------- شحن الرصيد ----------------
@Composable
fun AddFundsScreen(st: AppState) = Page {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var amt by remember { mutableStateOf("") }; var usd by remember { mutableStateOf(false) }; var via by remember { mutableStateOf("support") }; var receipt by remember { mutableStateOf<android.net.Uri?>(null) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { if (it != null) receipt = it }
    Header("شحن الرصيد", { st.back() })
    SectionLabel("طريقة الشحن", 0)
    listOf(Triple("support", "شحن عبر الدعم", "تتواصل مع المسؤول مباشرة وتتسلّم طريقة الدفع"), Triple("masterkey", "شحن عبر الماستر كي", "حوّل المبلغ وأرفق صورة الوصل ليعتمده المسؤول")).forEach { (k, l, sub) ->
        val on = via == k
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(16.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { via = k }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(iconColor(if (k == "support") "chat" else "card").copy(alpha = .18f)), Alignment.Center) { Ico(if (k == "support") "chat" else "card", iconColor(if (k == "support") "chat" else "card"), 26.dp) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(l, 15, bold = true); T(sub, 12, C.Muted) }
            Box(Modifier.size(22.dp).clip(CircleShape).background(if (on) C.P else Color.Transparent).border(2.dp, if (on) C.P else C.Muted, CircleShape), Alignment.Center) { if (on) Ico("check", Color.White, 13.dp, 3f) }
        }
    }
    if (via == "masterkey") Column(Modifier.fillMaxWidth().padding(bottom = 6.dp).card(16.dp, C.Card, C.Warn).padding(14.dp)) {
        T("حوّل إلى حساب الماستر كي التالي", 13, C.Warn, true)
        T(st.cs("masterKey").ifEmpty { "لم يضف المسؤول رقم الحساب بعد (الإعدادات الخارجية)" }, 18, bold = true, modifier = Modifier.padding(top = 6.dp))
        T("ثم ارفع صورة وصل التحويل أدناه وأرسل الطلب.", 12, C.Sub, modifier = Modifier.padding(top = 4.dp))
        val bm = remember(receipt) { receipt?.let { u -> runCatching { ctx.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull() } }
        Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(130.dp).card(14.dp).click { pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Alignment.Center) {
            if (bm != null) Image(bm, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else Column(horizontalAlignment = Alignment.CenterHorizontally) { Ico("image", C.Muted, 32.dp); T("اضغط لرفع صورة الوصل", 13, C.Muted, modifier = Modifier.padding(top = 6.dp)) }
        }
    } else if (st.cs("payInfo").isNotEmpty()) Column(Modifier.fillMaxWidth().padding(bottom = 6.dp).card(14.dp).padding(14.dp)) { T("معلومات الدفع", 14, bold = true); T(st.cs("payInfo"), 13, C.Sub, modifier = Modifier.padding(top = 4.dp)) }
    SectionLabel("العملة", 10)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        listOf("دينار عراقي (IQD)" to false, "دولار (USD)" to true).forEach { (l, v) ->
            val on = usd == v
            Box(Modifier.weight(1f).card(14.dp, if (on) C.Sel else C.Card, if (on) C.P else C.Line).click { usd = v }.padding(vertical = 14.dp), Alignment.Center) { T(l, 14, bold = on) }
        }
    }
    SectionLabel("المبلغ" + if (usd) " بالدولار" else " بالدينار", 8); AmountField(amt, "0") { amt = it }
    val n = amt.toIntOrNull() ?: 0
    if (n > 0) T(if (usd) "≈ ${money(n * st.usdRate)}  (سعر الصرف ${num(st.usdRate)} $CUR للدولار)" else "≈ $" + String.format("%.2f", n.toDouble() / st.usdRate), 13, C.PSoft, modifier = Modifier.padding(top = 8.dp))
    if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
    Spacer(Modifier.height(16.dp))
    PrimaryBtn(if (st.busy) "جاري الإرسال..." else "إرسال الطلب للمسؤول", "send", loading = st.busy) {
        if (st.busy) return@PrimaryBtn
        if (via == "masterkey" && receipt == null) { st.error = "ارفع صورة وصل التحويل"; return@PrimaryBtn }
        st.busy = true; st.submitFund(n, if (usd) "usd" else "iqd", via = via, receipt = if (via == "masterkey") receipt else null) { e -> st.error = e ?: ""; st.busy = false }
    }
}

// ---------------- تحويل رصيد ----------------
@Composable
fun TransferScreen(st: AppState) = Page {
    var card by remember { mutableStateOf("") }; var amt by remember { mutableStateOf("") }
    Header("تحويل رصيد", { st.back() })
    Row(Modifier.fillMaxWidth().card(14.dp).padding(14.dp), Arrangement.SpaceBetween) { T("رصيدك المتاح", 14, C.Sub); T(money(st.balance), 16, bold = true) }
    Labeled("رقم بطاقة المستلم (16 رقماً)", card, "9XXX XXXX XXXX XXXX", KeyboardType.Number) { card = it.filter(Char::isDigit).take(16) }
    SectionLabel("المبلغ بالدينار", 8); AmountField(amt, "0") { amt = it }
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
    var dReady by remember { mutableStateOf(false) }; var wReady by remember { mutableStateOf(false) }
    LaunchedEffect(st.balance, st.points) { dReady = st.cashReady("daily"); wReady = st.cashReady("weekly") }
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
        listOf(Triple("daily", "الهدية اليومية", if (st.hasCfg("dailyGift")) st.ci("dailyGift") else 10), Triple("weekly", "الهدية الأسبوعية", if (st.hasCfg("weeklyGift")) st.ci("weeklyGift") else 15)).forEach { (k, title, amt) ->
            val ready = if (k == "daily") dReady else wReady
            Column(Modifier.weight(1f).card(18.dp).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(C.Ok.copy(alpha = .18f)), Alignment.Center) { Ico("gift", C.Ok, 30.dp) }
                T(title, 15, bold = true, modifier = Modifier.padding(top = 10.dp), maxLines = 1)
                T("${num(amt)} $CUR", 20, C.Ok, true, Modifier.padding(top = 4.dp), maxLines = 1)
                T(if (k == "daily") "كل يوم" else "كل أسبوع", 11, C.Muted, modifier = Modifier.padding(bottom = 10.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (ready) C.Ok else C.Line).click { st.claimCash(k) }.padding(vertical = 10.dp), Alignment.Center) { T(if (ready) "استلام الهدية" else "تم الاستلام", 13, Color.White, true) }
            }
        }
    }
    if (st.cbd("contestOn", true)) Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFF59E0B)))).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Ico("star", Color.White, 30.dp); Spacer(Modifier.width(10.dp)); T("مسابقة أعلى المستخدمين", 17, Color.White, true) }
        T(st.cs("contestText").ifEmpty { "المسابقة تنطلق قريباً! الأكثر نشاطاً وشراءً يفوز بجوائز قيّمة. ترقّب الإعلان." }, 13, Color.White.copy(alpha = .92f), modifier = Modifier.padding(top = 6.dp))
        Box(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(99.dp)).background(Color.Black.copy(alpha = .28f)).padding(horizontal = 12.dp, vertical = 5.dp)) { T("قريباً", 12, Color.White, true) }
    }
    if (st.gifts.isNotEmpty()) T("هدايا مشاهدة الإعلانات", 15, C.PSoft, true, Modifier.padding(bottom = 8.dp))
    if (st.gifts.isEmpty()) Empty("لا توجد هدايا إعلانية حالياً")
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
