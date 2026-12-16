package com.matjari.app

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject
import androidx.compose.material3.Text
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ---------------- صندوق الرسائل ----------------
@Composable
fun ChatsScreen(st: AppState) = Page {
    LaunchedEffect(Unit) { while (true) { runCatching { st.refreshAll() }; delay(6000) } }
    Header("الرسائل", { st0(st) })
    if (st.inbox.isEmpty()) Empty("لا توجد محادثات بعد.\nافتح صفحة أي بائع واضغط (مراسلة).")
    if (D.fam == 4 && st.inbox.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).card(16.dp).padding(14.dp)) { T("محادثات", 12, C.Muted); T(st.inbox.size.toString(), 24, bold = true) }
        Column(Modifier.weight(1f).card(16.dp).padding(14.dp)) { T("غير مقروءة", 12, C.Muted); T(st.inbox.sumOf { it.second.optInt("unread") }.toString(), 24, C.PSoft, true) }
    }
    if ((D.fam == 1 || D.fam == 5) && st.inbox.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 14.dp), Arrangement.spacedBy(14.dp)) {
        st.inbox.forEach { (peer, o) -> Column(Modifier.click { st.go("chat", peer) }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.border(2.dp, C.Btn, CircleShape).padding(3.dp)) { Avatar("", o.optString("name", "؟"), 58.dp, ring = peer == st.adminUid) }; T(o.optString("name").take(9), 11, C.Sub, modifier = Modifier.padding(top = 4.dp), maxLines = 1) } }
    }
    st.inbox.forEach { (peer, o) ->
        val un = o.optInt("unread")
        val flat = D.fam == 2 || D.fam == 3
        val big = D.fam == 5
        val base = if (flat) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().padding(bottom = if (big) 14.dp else 10.dp).then(if (big) Modifier.clip(RoundedCornerShape(26.dp, 26.dp, 26.dp, 6.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(26.dp, 26.dp, 26.dp, 6.dp)) else Modifier.card())
        Column {
        Row(base.click { st.go("chat", peer) }.padding(horizontal = if (flat) 2.dp else 12.dp, vertical = if (big) 16.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (D.fam == 4) { Box(Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(if (un > 0) C.P else C.Line)); Spacer(Modifier.width(8.dp)) }
            if (D.fam != 3) { Avatar("", o.optString("name", "؟"), if (big) 58.dp else if (flat) 44.dp else 48.dp, ring = peer == st.adminUid); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) { T(o.optString("name"), if (big) 16 else 15, bold = true); if (peer == st.adminUid) { Spacer(Modifier.width(6.dp)); Badge("المسؤول") } }
                T(o.optString("last"), 12, if (un > 0) C.Text else C.Muted, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                T(fmtDate(o.optLong("ts"), "HH:mm"), 11, C.Muted)
                if (un > 0) Box(Modifier.padding(top = 4.dp).size(22.dp).clip(CircleShape).background(C.P), Alignment.Center) { T(un.toString(), 11, Color.White, true) }
            }
        }
        if (flat) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
        }
    }
}

fun bubbleShape(mine: Boolean): RoundedCornerShape { val r = listOf(18, 26, 6, 12, 10, 24)[D.fam].dp; val t = if (D.fam == 2) 2.dp else 4.dp; return RoundedCornerShape(r, r, if (mine) t else r, if (mine) r else t) }

@Composable
fun Badge(s: String, color: Color = C.P) = Box(Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = .22f)).padding(horizontal = 7.dp, vertical = 2.dp)) { T(s, 10, color, true) }

// ---------------- محادثة ----------------
/** نص الرسالة: الروابط تُفتح، و@اسم_مستخدم يفتح الملف الشخصي */
@Composable
fun MsgText(text: String, color: Color, linkColor: Color, onUser: (String) -> Unit, onLink: (String) -> Unit, modifier: Modifier = Modifier) {
    val ann = remember(text, color, linkColor) {
        buildAnnotatedString {
            val rx = Regex("(https?://\\S+|www\\.\\S+|@[A-Za-z0-9_.]{3,20})"); var last = 0
            rx.findAll(text).forEach { m ->
                append(text.substring(last, m.range.first)); val v = m.value
                val style = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.ExtraBold))
                if (v.startsWith("@")) withLink(LinkAnnotation.Clickable("u", style) { onUser(v.drop(1)) }) { append(v) }
                else withLink(LinkAnnotation.Clickable("l", style) { onLink(v) }) { append(v) }
                last = m.range.last + 1
            }
            append(text.substring(last))
        }
    }
    Text(ann, modifier, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(st: AppState) {
    val peer = st.arg; val me = st.user ?: return; val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }; var pname by remember { mutableStateOf("") }; var pavatar by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }; var editKey by remember { mutableStateOf<String?>(null) }
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    var panel by remember { mutableStateOf(false) }; var usd by remember { mutableStateOf(false) }; var amt by remember { mutableStateOf("") }; var preview by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scroll = rememberScrollState()
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) st.sendMedia(peer, pname, uri) }
    LaunchedEffect(peer) {
        st.messages.clear()
        Db.obj("users/$peer")?.let { pname = it.optString("name"); pavatar = it.optString("avatar") }
        if (peer == st.adminUid) pname = "المسؤول"
        while (true) { runCatching { st.loadMessages(peer) }; delay(3000) }
    }
    LaunchedEffect(st.messages.size) { scroll.animateScrollTo(scroll.maxValue) }
    Column(Modifier.fillMaxSize()) {
        // الرأس
        Row(Modifier.fillMaxWidth().then(if (D.fam == 1 || D.fam == 5) Modifier.background(C.Banner) else if (D.card == 9) Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).card(34.dp) else Modifier.background(C.Card).border(1.dp, C.Line)).padding(horizontal = 12.dp, vertical = if (D.fam == 5) 16.dp else 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(Modifier.weight(1f).click { st.go("userinfo", peer) }, verticalAlignment = Alignment.CenterVertically) {
                Box { Avatar(pavatar, pname.ifEmpty { "؟" }, 44.dp); Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(C.Ok).border(2.dp, C.Card, CircleShape)) }
                Spacer(Modifier.width(10.dp))
                Column { Row(verticalAlignment = Alignment.CenterVertically) { T(pname.ifEmpty { "..." }, 16, bold = true, maxLines = 1); if (peer == st.adminUid) { Spacer(Modifier.width(6.dp)); Badge("المسؤول") } }; T(if (peer == st.adminUid) "الدعم والمدفوعات" else "اضغط لعرض الملف الشخصي", 11, C.Muted) }
            }
            if (!st.isAdmin) { IconBtn("money", 40.dp, tint = C.Warn) { panel = !panel }; Spacer(Modifier.width(8.dp)) }
            IconBtn("backl", 40.dp) { st.back() }
        }
        // الرسائل
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (st.messages.isEmpty()) Empty("ابدأ المحادثة بإرسال رسالة أو صورة")
            var lastDay = ""
            st.messages.toList().forEach { (mkey, m) ->
                val day = fmtDate(m.optLong("ts"), "yyyy/MM/dd")
                if (day != lastDay) { lastDay = day; Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), Alignment.Center) { Box(Modifier.clip(RoundedCornerShape(99.dp)).background(C.Card).padding(horizontal = 12.dp, vertical = 4.dp)) { T(day, 11, C.Muted) } } }
                val mine = m.optString("from") == me.uid; val req = m.optString("req"); val mid = m.optString("mid")
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.Start else Alignment.End) {
                    if (req.isNotEmpty()) RequestCard(st, req, m, mine)
                    else Column(Modifier.widthIn(max = if (D.fam == 5) 310.dp else 290.dp).clip(bubbleShape(mine)).then(if (mine) Modifier.background(C.Btn) else Modifier.background(C.Card).border(1.dp, C.Line, RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))).combinedClickable(onClick = {}, onLongClick = { menu = mkey to m }).padding(if (mid.isNotEmpty()) 4.dp else 12.dp)) {
                        if (mid.isNotEmpty()) MediaBubble(mid, m.optString("mt")) { preview = it }
                        if (m.optString("text").isNotEmpty()) MsgText(m.optString("text"), if (mine) Color.White else C.Text, if (mine) Color(0xFFFDE68A) else C.PSoft,
                            onUser = { un -> st.run { val uid = Db.str("usernames/${un.lowercase()}"); if (uid != null) st.go("userinfo", uid) else st.say("المستخدم @$un غير موجود") } },
                            onLink = { l -> runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(if (l.startsWith("http")) l else "https://$l")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                            modifier = Modifier.padding(if (mid.isNotEmpty()) 8.dp else 0.dp))
                        T((if (m.optBoolean("edited")) "معدّلة • " else "") + fmtDate(m.optLong("ts"), "HH:mm"), 10, if (mine) Color.White.copy(alpha = .75f) else C.Muted, modifier = Modifier.padding(top = 3.dp, start = if (mid.isNotEmpty()) 8.dp else 0.dp, bottom = if (mid.isNotEmpty()) 4.dp else 0.dp))
                    }
                }
            }
        }
        // لوحة طلب الأموال
        if (panel && !st.isAdmin) Column(Modifier.fillMaxWidth().background(C.Card).border(1.dp, C.Line).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Ico("money", C.Warn, 22.dp); Spacer(Modifier.width(8.dp)); T("طلب أموال من المسؤول", 15, bold = true, modifier = Modifier.weight(1f)); Box(Modifier.click { panel = false }) { Ico("close", C.Muted, 20.dp) } }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(8.dp)) { Chip("دينار (IQD)", !usd) { usd = false }; Chip("دولار (USD)", usd) { usd = true } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { AmountField(amt, if (usd) "المبلغ بالدولار" else "المبلغ بالدينار") { amt = it } }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.height(50.dp).clip(RoundedCornerShape(12.dp)).background(C.Btn).click { val n = amt.toIntOrNull() ?: 0; if (n > 0) { st.submitFund(n, if (usd) "usd" else "iqd", stay = peer != st.adminUid) { e -> if (e == null) { amt = ""; panel = false } else st.say(e) } } else st.say("أدخل المبلغ") }.padding(horizontal = 18.dp), Alignment.Center) { T("إرسال الطلب", 14, Color.White, true) }
            }
        }
        // شريط الكتابة
        if (editKey != null) Row(Modifier.fillMaxWidth().background(C.Sel).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico("edit", C.PSoft, 18.dp); Spacer(Modifier.width(8.dp)); T("تعديل الرسالة", 13, C.PSoft, true, Modifier.weight(1f)); Box(Modifier.click { editKey = null; text = "" }) { Ico("close", C.Muted, 18.dp) }
        }
        Row(Modifier.fillMaxWidth().then(if (D.card == 9) Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp).card(34.dp) else Modifier.background(C.Card).border(1.dp, C.Line)).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("camera", 42.dp, tint = iconColor("camera")) { pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { Field(text, "اكتب رسالتك...") { text = it } }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(46.dp).clip(CircleShape).background(C.Btn).click {
                val t = text.trim(); if (t.isEmpty()) return@click; text = ""
                val ek = editKey; editKey = null
                if (ek != null) st.run { Db.patch("chats/${st.pair(me.uid, peer)}/$ek", JSONObject().put("text", t).put("edited", true)); st.loadMessages(peer) }
                else st.run { st.sendMsg(peer, pname, t); st.loadMessages(peer) }
            }, Alignment.Center) { Ico("send", Color.White, 22.dp) }
        }
    }
    preview?.let { (kind, b64) -> MediaDialog(kind, b64) { preview = null } }
    menu?.let { (key, m) ->
        val mineM = m.optString("from") == me.uid; val txt = m.optString("text"); val plain = m.optString("req").isEmpty() && m.optString("mid").isEmpty()
        androidx.compose.ui.window.Dialog(onDismissRequest = { menu = null }) {
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(C.Card).padding(8.dp).widthIn(min = 240.dp)) {
                @Composable fun Act(icon: String, label: String, col: Color = C.Text, f: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).click { menu = null; f() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Ico(icon, col, 22.dp); Spacer(Modifier.width(12.dp)); T(label, 15, col, true) }
                if (txt.isNotEmpty()) Act("share", "نسخ الرسالة") { clip.setText(androidx.compose.ui.text.AnnotatedString(txt)); st.say("تم النسخ") }
                Regex("(https?://\\S+|www\\.\\S+)").find(txt)?.let { lm -> Act("globe", "نسخ الرابط") { clip.setText(androidx.compose.ui.text.AnnotatedString(lm.value)); st.say("تم نسخ الرابط") } }
                if (mineM && plain && txt.isNotEmpty()) Act("edit", "تعديل") { editKey = key; text = txt }
                if (mineM && plain) Act("trash", "حذف", C.Danger) { st.run { Db.delete("chats/${st.pair(me.uid, peer)}/$key"); st.loadMessages(peer) } }
            }
        }
    }
}

@Composable
private fun MediaBubble(mid: String, mt: String, onOpen: (Pair<String, String>) -> Unit) {
    var data by remember(mid) { mutableStateOf<String?>(null) }
    LaunchedEffect(mid) { data = runCatching { Db.obj("media/$mid")?.optString("d") }.getOrNull() }
    val bmp = remember(data, mt) { if (mt == "image" && !data.isNullOrEmpty()) base64ToBitmap(data!!)?.asImageBitmap() else null }
    Box(Modifier.size(220.dp, 170.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF111133)).click { data?.let { onOpen(mt to it) } }, Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else if (data == null) T("جاري التحميل...", 12, Color.White.copy(alpha = .7f))
        if (mt == "video") Box(Modifier.size(54.dp).clip(CircleShape).background(Color.Black.copy(alpha = .55f)), Alignment.Center) { Ico("play", Color.White, 28.dp) }
    }
}

@Composable
fun MediaDialog(kind: String, b64: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) {
            if (kind == "video") {
                val file = remember(b64) { java.io.File(ctx.cacheDir, "chat_video.mp4").also { it.writeBytes(android.util.Base64.decode(b64, android.util.Base64.DEFAULT)) } }
                androidx.compose.ui.viewinterop.AndroidView(factory = { c -> android.widget.VideoView(c).apply { val mc = android.widget.MediaController(c); mc.setAnchorView(this); setMediaController(mc); setVideoPath(file.absolutePath); setOnPreparedListener { start() } } }, modifier = Modifier.fillMaxWidth().height(320.dp))
            } else {
                val bmp = remember(b64) { base64ToBitmap(b64)?.asImageBitmap() }
                if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
            Box(Modifier.align(Alignment.TopEnd).padding(18.dp)) { IconBtn("close", 44.dp, onClick = onClose) }
        }
    }
}

/** بطاقة طلب أموال داخل المحادثة */
@Composable
private fun RequestCard(st: AppState, id: String, m: JSONObject, mine: Boolean) {
    val info = st.reqInfo[id]; val s = st.reqStatus[id] ?: "waiting"
    val (label, col) = when (s) { "approved" -> "تمت الموافقة" to C.Ok; "rejected" -> "مرفوض" to C.Danger; "hold" -> "قيد الانتظار" to C.Warn; else -> "بانتظار قرار المسؤول" to C.Warn }
    Column(Modifier.widthIn(max = 300.dp).fillMaxWidth(.85f).clip(RoundedCornerShape(18.dp)).background(C.Card).border(1.5.dp, col.copy(alpha = .6f), RoundedCornerShape(18.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = .16f)), Alignment.Center) { Ico("money", col, 22.dp) }; Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { T("طلب إضافة رصيد", 14, bold = true); T(fmtDate(m.optLong("ts")), 10, C.Muted) }
            Badge(label, col)
        }
        if (info != null) {
            T(if (info.optString("unit") == "usd") "$" + info.optInt("amount") else money(info.optInt("iqd")), 26, bold = true, modifier = Modifier.padding(top = 10.dp))
            if (info.optString("unit") == "usd") T("≈ " + money(info.optInt("iqd")), 12, C.Muted)
            T("من: " + info.optString("name", info.optString("username")), 12, C.Sub, modifier = Modifier.padding(top = 4.dp))
        } else T(m.optString("text"), 13, C.Sub, modifier = Modifier.padding(top = 8.dp))
        if (st.isAdmin && s != "approved") Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(6.dp)) {
            SmallBtn("موافقة", C.Ok, Modifier.weight(1f)) { st.decideRequest(id, "approved") }
            SmallBtn("رفض", C.Danger, Modifier.weight(1f)) { st.decideRequest(id, "rejected") }
            SmallBtn("انتظار", C.Warn, Modifier.weight(1f)) { st.decideRequest(id, "hold") }
        }
    }
}

// ---------------- معلومات مستخدم ----------------
@Composable
fun UserInfoScreen(st: AppState) {
    val uid = st.arg.ifEmpty { st.adminUid }; var o by remember { mutableStateOf<JSONObject?>(null) }; var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(uid) { o = Db.obj("users/$uid"); count = st.products.count { it.sellerUid == uid } }
    val u = o
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        val cb = remember(u?.optString("cover")) { u?.optString("cover")?.takeIf { it.isNotEmpty() }?.let { base64ToBitmap(it)?.asImageBitmap() } }
        Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.linearGradient(listOf(C.P, C.P2)))) {
            if (cb != null) Image(cb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) { IconBtn("backl") { st.back() } }
        }
        if (u == null) { Empty("جاري التحميل..."); return@Column }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.offset(y = (-48).dp)) { Avatar(u.optString("avatar"), u.optString("name", "؟"), 100.dp) }
            Row(Modifier.offset(y = (-38).dp), verticalAlignment = Alignment.CenterVertically) { T(u.optString("name"), 22, bold = true); if (u.optString("role") == "admin") { Spacer(Modifier.width(8.dp)); Badge("مسؤول") } }
            T(ltr("@" + u.optString("username")), 13, C.Muted, modifier = Modifier.offset(y = (-36).dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
                StatBox("انضم", if (u.optLong("createdAt") > 0) fmtDate(u.optLong("createdAt"), "yyyy/MM/dd") else "-", "clock", Modifier.weight(1f))
                StatBox("إعلاناته", count.toString(), "tag", Modifier.weight(1f))
            }
            if (st.isAdmin) {
                Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(14.dp, C.Card, C.Warn).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Ico("lock", C.Warn, 18.dp); Spacer(Modifier.width(6.dp)); T("بيانات تظهر للمسؤول فقط", 12, C.Warn, true) }
                    T("رقم البطاقة", 12, C.Muted, modifier = Modifier.padding(top = 8.dp)); T(ltr(cardGroups(u.optString("cardId"))), 17, bold = true)
                    T("الرصيد: ${money(u.optInt("balance"))}  •  النقاط: ${u.optInt("points")}", 13, C.Sub, modifier = Modifier.padding(top = 6.dp))
                    if (u.optString("email").isNotEmpty()) T("البريد: " + u.optString("email"), 12, C.Muted, modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (uid != st.user?.uid) PrimaryBtn("مراسلة خاصة", "chat") { st.go("chat", uid) }
            if (st.isAdmin && uid != st.user?.uid) { Spacer(Modifier.height(10.dp)); PrimaryBtn("إدارة المستخدم", "settings", outline = true) { st.go("adm_user", uid) } }
            Spacer(Modifier.height(24.dp))
        }
    }
}
