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
import org.json.JSONObject

// ---------------- صندوق الرسائل ----------------
@Composable
fun ChatsScreen(st: AppState) = Page {
    LaunchedEffect(Unit) { while (true) { runCatching { st.refreshAll() }; delay(6000) } }
    Header("الرسائل", { st0(st) })
    if (st.inbox.isEmpty()) Empty("لا توجد محادثات بعد.\nافتح صفحة أي بائع واضغط (مراسلة).")
    st.inbox.forEach { (peer, o) ->
        val un = o.optInt("unread")
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card().click { st.go("chat", peer) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar("", o.optString("name", "؟"), 48.dp, ring = peer == st.adminUid)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) { T(o.optString("name"), 15, bold = true); if (peer == st.adminUid) { Spacer(Modifier.width(6.dp)); Badge("المسؤول") } }
                T(o.optString("last"), 12, C.Muted, modifier = Modifier.padding(top = 2.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                T(fmtDate(o.optLong("ts"), "HH:mm"), 11, C.Muted)
                if (un > 0) Box(Modifier.padding(top = 4.dp).size(22.dp).clip(CircleShape).background(C.P), Alignment.Center) { T(un.toString(), 11, Color.White, true) }
            }
        }
    }
}

@Composable
fun Badge(s: String, color: Color = C.P) = Box(Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = .22f)).padding(horizontal = 7.dp, vertical = 2.dp)) { T(s, 10, color, true) }

// ---------------- محادثة ----------------
@Composable
fun ChatScreen(st: AppState) {
    val peer = st.arg; val me = st.user ?: return
    var text by remember { mutableStateOf("") }; var pname by remember { mutableStateOf("") }; var pavatar by remember { mutableStateOf("") }
    val scroll = rememberScrollState()
    LaunchedEffect(peer) {
        st.messages.clear()
        Db.obj("users/$peer")?.let { pname = it.optString("name"); pavatar = it.optString("avatar") }
        if (peer == st.adminUid) pname = "المسؤول"
        while (true) { runCatching { st.loadMessages(peer) }; delay(3000) }
    }
    LaunchedEffect(st.messages.size) { scroll.animateScrollTo(scroll.maxValue) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(Modifier.click { st.go("userinfo", peer) }, verticalAlignment = Alignment.CenterVertically) {
                Avatar(pavatar, pname.ifEmpty { "؟" }, 42.dp); Spacer(Modifier.width(10.dp))
                Column { T(pname.ifEmpty { "..." }, 16, bold = true); T(if (peer == st.adminUid) "مسؤول التطبيق" else "اضغط لعرض المعلومات", 11, C.Muted) }
            }
            IconBtn("backl") { st.back() }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (st.messages.isEmpty()) Empty("ابدأ المحادثة بإرسال رسالة")
            st.messages.toList().forEach { (_, m) ->
                val mine = m.optString("from") == me.uid; val req = m.optString("req")
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.Start else Alignment.End) {
                    Column(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp)).background(if (mine) C.P else C.Card).then(if (mine) Modifier else Modifier.border(1.dp, C.Line, RoundedCornerShape(16.dp))).padding(12.dp)) {
                        T(m.optString("text"), 14, if (mine) Color.White else C.Text)
                        if (req.isNotEmpty()) RequestBox(st, req, mine)
                        T(fmtDate(m.optLong("ts"), "HH:mm"), 10, if (mine) Color.White.copy(alpha = .7f) else C.Muted, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field(text, "اكتب رسالتك...") { text = it } }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(50.dp).clip(CircleShape).background(C.Btn).click {
                val t = text.trim(); if (t.isEmpty()) return@click; text = ""
                st.run { st.sendMsg(peer, pname, t); st.loadMessages(peer) }
            }, Alignment.Center) { Ico("send", Color.White, 24.dp) }
        }
    }
}

@Composable
private fun RequestBox(st: AppState, id: String, mine: Boolean) {
    val s = st.reqStatus[id] ?: "waiting"
    val (label, col) = when (s) { "approved" -> "تمت الموافقة" to C.Ok; "rejected" -> "مرفوض" to C.Danger; "hold" -> "قيد الانتظار" to C.Warn; else -> "بانتظار قرار المسؤول" to C.Warn }
    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = .22f)).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Ico("money", col, 18.dp); Spacer(Modifier.width(6.dp)); T("حالة الطلب: ", 12, if (mine) Color.White else C.Sub); T(label, 12, col, true) }
        if (st.isAdmin && s != "approved") Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallBtn("موافقة", C.Ok) { st.decideRequest(id, "approved") }
            SmallBtn("رفض", C.Danger) { st.decideRequest(id, "rejected") }
            SmallBtn("انتظار", C.Warn) { st.decideRequest(id, "hold") }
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
