package com.jusoor.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun fmtTime(ts: Long): String = SimpleDateFormat("h:mm a", Locale("ar")).format(Date(ts))
fun fmtDay(ts: Long): String {
    val d = (System.currentTimeMillis() - ts) / 86400000L
    return if (d < 1 && SimpleDateFormat("d", Locale.US).format(Date(ts)) == SimpleDateFormat("d", Locale.US).format(Date())) "اليوم" else if (d < 2) "أمس" else SimpleDateFormat("d MMMM", Locale("ar")).format(Date(ts))
}

@Composable
fun MessagesScreen() {
    val a = Store.m()
    var q by remember { mutableStateOf("") }
    Store.chatTick
    val ps = PEOPLE.filter { a.blocked[it.id] != true && (!Cloud.enabled || q.isNotBlank() || Store.lastMsg(it.id) != null) && (q.isBlank() || it.name.contains(q) || it.handle.contains(q, true)) }
        .sortedByDescending { Store.lastMsg(it.id)?.ts ?: 0L }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("chevR", { Store.back() }, 26.dp)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(a.handle, 21.sp, 800, maxLines = 1, lh = 1.3f, modifier = Modifier.weight(1f, false)); Box(Modifier.graphicsLayer { rotationZ = -90f }) { Ic("chevL", 16.dp) } }
            IconBtn("edit", { Store.toast("اختر شخصاً من القائمة لبدء محادثة") }, 25.dp)
        }
        Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { Field(q, { q = it }, "بحث", "search") }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            T("الرسائل", 16.sp, 800, modifier = Modifier.weight(1f)); T("الطلبات", 15.sp, 700, Color(0xFF3797F0), Modifier.tap { Store.toast("لا توجد طلبات رسائل") })
        }
        if (ps.isEmpty()) {
            val tr = rememberInfiniteTransition(label = "bob")
            val bob by tr.animateFloat(-6f, 6f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
            val wig = remember { Animatable(0f) }
            val sc = rememberCoroutineScope()
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(Modifier.graphicsLayer { translationY = bob * density; rotationZ = wig.value }.pressScale({ sc.launch { for (v in listOf(-14f, 12f, -8f, 5f, 0f)) wig.animateTo(v, tween(80)) } }, 0.88f).padding(12.dp)) { Ic("comment", 58.dp, pal.m) }
                T("ما عندك محادثات بعد", 17.sp, 700, modifier = Modifier.padding(top = 8.dp), lh = 1.3f)
                T("ابحث عن شخص وابدأ المحادثة", 14.sp, 400, pal.m, lh = 1.4f)
            }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) {
            items(ps, key = { it.id }) { p ->
                val last = Store.lastMsg(p.id); val mt = Store.meta(p.id)
                Row(Modifier.fillMaxWidth().animateItem().pressScale({ Store.go("chat", p.id) }, 0.985f).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Avatar(p.av, 58.dp, online = p.online)
                    Column(Modifier.weight(1f)) {
                        T(p.short, 15.sp, if (mt.unread > 0) 800 else 500, maxLines = 1, lh = 1.3f)
                        val typing = Store.typing[p.id] == true
                        T(if (typing) "يكتب الآن..." else (if (last?.me == true && !last.deleted) "أنت: " else "") + Store.preview(last) + (if (last != null) " · " + arNum(fmtTime(last.ts)) else ""), 13.5.sp, if (mt.unread > 0) 700 else 400, if (typing) pal.green else if (mt.unread > 0) pal.t else pal.m, maxLines = 1, lh = 1.3f)
                    }
                    if (mt.unread > 0) Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF0095F6))) else Ic("camera", 24.dp, pal.m)
                }
            }
        }
    }
}

val OLDER = listOf(false to "صباح الخير 🌞", true to "صباح النور", false to "شلون الأحوال؟", true to "الحمد لله، الله يسلمك")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(id: String) {
    val a = Store.m()
    val p = person(id)
    val msgs = Store.conv(id)
    val mt = Store.meta(id)
    var txt by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf<Msg?>(null) }
    var editing by remember { mutableStateOf<Msg?>(null) }
    var sel by remember { mutableStateOf<Msg?>(null) }
    var fwd by remember { mutableStateOf<Msg?>(null) }
    var emoji by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var creditOpen by remember { mutableStateOf(false) }
    var reqOpen by remember { mutableStateOf(false) }
    var reqAmt by remember { mutableStateOf("") }
    var creditAmt by remember { mutableStateOf("") }
    var wall by remember { mutableStateOf(false) }
    val ls = rememberLazyListState()
    val typing = Store.typing[id] == true
    var pending by remember { mutableStateOf<List<String>>(emptyList()) }
    var pcap by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { us ->
        if (us.isNotEmpty()) { loading = true; Store.scope.launch(kotlinx.coroutines.Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { pending = r; loading = false } } }
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var gallery by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { g -> if (g) recording = true else Store.toast("لازم تسمح بالميكروفون") }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) saveBitmapImage(b)?.let { k -> pending = listOf(k) } }
    DisposableEffect(id) { Store.curChat = id; mt.unread = 0; onDispose { Store.curChat = "" } }
    val list = if (q.isBlank()) msgs.toList() else msgs.filter { it.text.contains(q) }
    LaunchedEffect(msgs.size, typing) { if (list.isNotEmpty()) ls.animateScrollToItem(list.size + (if (typing) 1 else 0)) }
    fun doSend() {
        val t = txt.trim(); if (t.isEmpty()) return
        val e = editing
        if (e != null) { e.text = t; e.edited = true; editing = null; Store.save() } else Store.send(id, t, replyTo = reply?.id ?: "")
        txt = ""; reply = null
    }
    Box(Modifier.fillMaxSize()) {
        if (mt.bg != "dark") { Photo(mt.bg, Modifier.fillMaxSize()); Box(Modifier.fillMaxSize().background(Color(0xBB000000))) } else ChatDoodleBg(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().imePadding()) {
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().background(Color(0x0AFFFFFF)).statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(38.dp).glass().pressScale({ Store.back() }, 0.9f), contentAlignment = Alignment.Center) { Ic("chevL", 22.dp, Color.White) }
                if (searching) { Box(Modifier.weight(1f)) { Field(q, { q = it }, "بحث في المحادثة", "search") }; IconBtn("x", { searching = false; q = "" }, 22.dp) }
                else {
                    Row(Modifier.weight(1f).pressScale({ Store.go("profile", id) }, 0.98f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(p.av, 38.dp, online = p.online)
                        Column { Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { T(p.short, 16.sp, 700, Color.White, maxLines = 1, lh = 1.25f); if (p.verified) Badge() }
                            T(if (typing) "يكتب الآن..." else if (p.online) "متصل الآن" else p.seen, 12.sp, 400, if (typing || p.online) Color(0xFFB8C4D6) else Color(0xFF9AA3BB), maxLines = 1, lh = 1.3f) }
                    }
                    Row(Modifier.height(38.dp).glass(RoundedCornerShape(22.dp)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(28.dp).tap { Store.startCall(id, false) }, contentAlignment = Alignment.Center) { Ic("phone", 22.dp, Color.White) }
                        Box(Modifier.width(1.dp).height(18.dp).background(Color(0x40FFFFFF)))
                        Box(Modifier.size(28.dp).tap { Store.startCall(id, true) }, contentAlignment = Alignment.Center) { Ic("video", 22.dp, Color.White) }
                    }
                    IconBtn("more", { menu = true }, 22.dp)
                }
            }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = ls, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(list.size) { i ->
                    val m = list[i]; val prev = list.getOrNull(i - 1)
                    if (prev == null || fmtDay(prev.ts) != fmtDay(m.ts)) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Box(Modifier.clip(CircleShape).border(1.dp, pal.line, CircleShape).padding(horizontal = 14.dp, vertical = 4.dp)) { T(fmtDay(m.ts), 12.5.sp, 500, pal.m, lh = 1.2f) } }
                    val lastMine = m.me && list.lastOrNull { it.me && !it.isCall } == m
                    Bubble(m, msgs, p, lastMine, showAv = !m.me && (list.getOrNull(i + 1)?.me != false).not().not() && (list.getOrNull(i + 1)?.me ?: true),
                        onLong = { sel = m }, onRetry = { m.status = 0; Store.deliver(id, m) })
                }
                if (typing) item { Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) { TypingDots() } }
            }
            // composer
            Column(Modifier.fillMaxWidth().background(Color(0x1A000000))) {
                AnimatedVisibility(reply != null || editing != null) {
                    val m = reply ?: editing
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.width(3.dp).height(34.dp).background(Salmon))
                        Column(Modifier.weight(1f)) { T(if (editing != null) "تعديل الرسالة" else "رد على ${if (m?.me == true) "نفسك" else p.first}", 12.sp, 700, Salmon); T(m?.text ?: "", 13.sp, 400, pal.m, maxLines = 1) }
                        IconBtn("x", { reply = null; editing = null; txt = "" }, 20.dp)
                    }
                }
                if (recording) VoiceBar({ recording = false }, { k -> recording = false; Store.send(id, "", img = k) })
                else Row(Modifier.fillMaxWidth().background(Color(0x14FFFFFF)).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val glassFill = GlassFill; val glassEdge = GlassEdge
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0x33141A24)).background(glassFill).border(1.dp, glassEdge, CircleShape).pressScale({ gallery = true }, 0.88f), contentAlignment = Alignment.Center) { Box(Modifier.size(18.dp)) { Box(Modifier.align(Alignment.Center).width(18.dp).height(2.dp).background(Color.White, CircleShape)); Box(Modifier.align(Alignment.Center).width(2.dp).height(18.dp).background(Color.White, CircleShape)) } }
                    Row(Modifier.weight(1f).heightIn(min = 42.dp).clip(RoundedCornerShape(26.dp)).background(Color(0x33141A24)).background(glassFill).border(1.dp, glassEdge, RoundedCornerShape(26.dp)).padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0x33FFFFFF)).border(1.dp, glassEdge, CircleShape).pressScale({ cam.launch(null) }, 0.88f), contentAlignment = Alignment.Center) { Ic("camera", 18.dp, Color.White) }
                        Box(Modifier.size(28.dp).tap { emoji = !emoji }, contentAlignment = Alignment.Center) { Ic("smile", 20.dp, Color.White) }
                        Box(Modifier.weight(1f)) {
                            if (txt.isEmpty()) T("اكتب رسالة...", 16.sp, 400, Color(0xB3FFFFFF))
                            androidx.compose.foundation.text.BasicTextField(txt, { txt = it; if (it.isNotEmpty()) Cloud.sendTyping(id) }, Modifier.fillMaxWidth(), maxLines = 5,
                                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 16.sp, color = Color.White), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White))
                        }
                        Box(Modifier.size(32.dp).tap { if (ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) recording = true else micPerm.launch(android.Manifest.permission.RECORD_AUDIO) }, contentAlignment = Alignment.Center) { Ic("mic", 20.dp, Color.White) }
                    }
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFEDA75), Color(0xFFE1306C), Color(0xFF833AB4)))).border(1.dp, glassEdge, CircleShape).pressScale({ if (txt.isNotBlank()) doSend() }, 0.88f), contentAlignment = Alignment.Center) { Ic("send", 20.dp, Color.White) }
                }
                AnimatedVisibility(emoji) {
                    Row(Modifier.fillMaxWidth().background(pal.s1).padding(8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) { EMOJI_PANEL.forEach { e -> T(e, 28.sp, modifier = Modifier.pressScale({ txt += e }, 0.8f).padding(6.dp)) } }
                }
            }
        }
        if (gallery) GallerySheet({ gallery = false }, { us -> gallery = false; loading = true; Store.scope.launch(kotlinx.coroutines.Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { pending = r; loading = false } } })
        if (pending.isNotEmpty() || loading) Column(Modifier.fillMaxSize().background(Color.Black).imePadding().tap {}) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) { IconBtn("x", { pending = emptyList(); pcap = "" }, 24.dp, Color.White); T(if (loading) "جارٍ التحضير..." else "${pending.size} من الوسائط", 16.sp, 700, Color.White) }
            if (!loading) {
                val pg = androidx.compose.foundation.pager.rememberPagerState { pending.size }
                androidx.compose.foundation.pager.HorizontalPager(pg, Modifier.weight(1f).fillMaxWidth()) { i -> Box(Modifier.fillMaxSize().padding(8.dp)) { Photo(pending[i], Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)), androidx.compose.ui.layout.ContentScale.Fit) } }
                LazyRow(contentPadding = PaddingValues(12.dp, 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(pending.size) { i -> Box { Photo(pending[i], Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))); Box(Modifier.align(Alignment.TopStart).size(20.dp).clip(CircleShape).background(Color(0xCC000000)).tap { pending = pending.filterIndexed { j, _ -> j != i }; if (pending.isEmpty()) pcap = "" }, contentAlignment = Alignment.Center) { Ic("x", 12.dp, Color.White) } } } }
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) { Field(pcap, { pcap = it }, "أضف وصفاً...") }
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Salmon).pressScale({ Store.send(id, pcap.trim(), img = pending.joinToString("|")); pending = emptyList(); pcap = "" }, 0.88f), contentAlignment = Alignment.Center) { Ic("send", 22.dp, SalmonText) }
                }
            }
        }
        // message actions
        val sm = sel
        var last by remember { mutableStateOf<Msg?>(null) }
        if (sm != null) last = sm
        Sheet(sm != null, { sel = null }) {
            val m = last
            if (m != null && !m.isCall) {
                if (!m.deleted) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        REACTIONS.forEach { e -> Box(Modifier.pressScale({ m.reaction = if (m.reaction == e) "" else e; sel = null; Store.save() }, 0.75f).padding(6.dp)) { Reaction(e, 34.dp) } }
                    }
                    SheetRow("reply", "رد") { reply = m; editing = null; sel = null }
                    SheetRow("copy", "نسخ") { sel = null; Store.toast("تم النسخ") }
                    SheetRow("fwd", "إعادة توجيه") { sel = null; fwd = m }
                    if (m.me && m.img.isEmpty()) SheetRow("edit", "تعديل") { editing = m; reply = null; txt = m.text; sel = null }
                    if (m.me) SheetRow("trash", "حذف", pal.red) { m.deleted = true; m.text = ""; sel = null; Store.save() }
                }
            }
        }
        Sheet(fwd != null, { fwd = null }) {
            T("إعادة توجيه إلى", 18.sp, 800, modifier = Modifier.padding(14.dp))
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
                PEOPLE.filter { it.id != id }.forEach { pr -> var sent by remember { mutableStateOf(false) }
                    PersonRow(pr, onClick = {}, right = { Btn(if (sent) "تم" else "إرسال", { if (!sent) { sent = true; fwd?.let { Store.send(pr.id, it.text, img = it.img, fwd = true) } } }, style = if (sent) "s" else "p", small = true) }) }
            }
        }
        if (reqOpen) androidx.compose.ui.window.Dialog({ reqOpen = false }) {
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.s1).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T("طلب أموال من ${p.first}", 16.sp, 800)
                AmountField(reqAmt, { reqAmt = it }, "المبلغ بالدينار")
                Btn("إرسال الطلب", { val n = reqAmt.toLongOrNull() ?: 0L; if (n > 0) { Store.send(id, "\u0001REQ|$n|p"); reqOpen = false; reqAmt = "" } else Store.toast("أدخل المبلغ") }, Modifier.fillMaxWidth(), "b")
            }
        }
        if (creditOpen) androidx.compose.ui.window.Dialog({ creditOpen = false }) {
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.s1).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T("إضافة رصيد إلى ${p.first}", 16.sp, 800)
                Field(creditAmt, { creditAmt = it.filter { ch -> ch.isDigit() } }, "المبلغ بالدينار", keyboard = androidx.compose.ui.text.input.KeyboardType.Number, ltr = true)
                Btn("إضافة", { val n = creditAmt.toLongOrNull() ?: 0L; Store.scope.launch { val ok = Wallet.supportCredit(id, n); Store.toast(if (ok) "تمت إضافة ${iqd(n)}" else "تعذّر الإضافة (المستخدم ما عنده محفظة بعد؟)") }; creditOpen = false; creditAmt = "" }, Modifier.fillMaxWidth(), "b")
            }
        }
        Sheet(menu, { menu = false }) {
            SheetRow("plus", "طلب أموال") { menu = false; reqOpen = true }
            if (Store.m().email.lowercase() == SUPPORT_EMAIL) SheetRow("plus", "إضافة رصيد للمستخدم") { menu = false; creditOpen = true }
            SheetRow("search", "بحث في المحادثة") { menu = false; searching = true }
            SheetRow("palette", "خلفية المحادثة") { menu = false; wall = true }
            SheetRow("bell", if (mt.muted) "إلغاء كتم الإشعارات" else "كتم الإشعارات") { mt.muted = !mt.muted; menu = false; Store.save() }
            SheetRow("trash", "مسح المحادثة", pal.red) { menu = false; msgs.clear(); a.chats.remove(id); Store.save(); Store.back() }
            SheetRow("ban", "حظر ${p.first}", pal.red) { menu = false; a.blocked[id] = true; Store.save(); Store.back() }
        }
        Sheet(wall, { wall = false }) {
            T("خلفية المحادثة", 18.sp, 800, modifier = Modifier.padding(14.dp))
            LazyRow(contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(listOf("dark", "s1", "s3", "s5", "s8", "s10", "s12")) { k ->
                    Box(Modifier.size(70.dp, 100.dp).clip(RoundedCornerShape(12.dp)).border(if (mt.bg == k) 2.dp else 0.dp, pal.t, RoundedCornerShape(12.dp)).background(pal.bg).pressScale({ mt.bg = k; wall = false; Store.save() }, 0.92f)) { if (k != "dark") Photo(k, Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("داكن", 12.sp) } }
                }
            }
        }
    }
}

@Composable
fun TypingDots() {
    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Bubble).padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val tr = rememberInfiniteTransition(label = "t")
        repeat(3) { i -> val y by tr.animateFloat(0f, -5f, infiniteRepeatable(tween(420, delayMillis = i * 130), RepeatMode.Reverse), label = "d")
            Box(Modifier.size(7.dp).graphicsLayer { translationY = y.dp.toPx() }.clip(CircleShape).background(Color(0xFFAAAAAA))) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(m: Msg, all: List<Msg>, p: Person, lastMine: Boolean, showAv: Boolean, onLong: () -> Unit, onRetry: () -> Unit) {
    if (m.text.startsWith("\u0001REQ|")) { RequestCard(m, p); return }
    if (m.isCall && m.callDur == 0) {
        val vid = m.callKind == "video"
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = if (m.me) Alignment.End else Alignment.Start) {
            Column(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF262629)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(50.dp).clip(CircleShape).background(Color(0xFFEF7B88)), contentAlignment = Alignment.Center) { Ic(if (vid) "video" else "endcall", 26.dp, Color.White, filled = true) }
                    Column {
                        T(if (vid) "مكالمة فيديو لم يتم الرد" else "مكالمة صوتية لم يتم الرد", 17.sp, 700, Color.White, lh = 1.3f)
                        T(fmtTime(m.ts), 14.sp, 400, Color(0xCCFFFFFF), lh = 1.3f)
                    }
                }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF38383C)).pressScale({ Store.startCall(p.id, vid) }, 0.97f).padding(vertical = 13.dp), contentAlignment = Alignment.Center) { T("إعادة الاتصال", 17.sp, 700, Color.White, lh = 1.2f) }
            }
            T("اضغط ضغطًا مزدوجًا للتفاعل باستخدام ❤️", 13.sp, 400, pal.m, Modifier.padding(top = 4.dp, start = 6.dp, end = 6.dp))
        }
        return
    }
    if (m.isCall) {
        val vid = m.callKind == "video"
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = if (m.me) Arrangement.End else Arrangement.Start) {
            Row(Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFF262629)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF3A3A3D)), contentAlignment = Alignment.Center) { Ic(if (vid) "video" else "phone", 20.dp, Color.White) }
                Column {
                    T(if (vid) "انتهت مكالمة الفيديو" else "انتهت المكالمة الصوتية", 15.sp, 700, Color.White, lh = 1.3f)
                    T(mmss(m.callDur) + " • " + fmtTime(m.ts), 12.sp, 400, Color(0xAAFFFFFF), lh = 1.3f)
                }
            }
        }
        return
    }
    val ent = remember { Animatable(0f) }
    LaunchedEffect(Unit) { ent.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium)) }
    val quoted = if (m.replyTo.isNotEmpty()) all.firstOrNull { it.id == m.replyTo } else null
    Row(Modifier.fillMaxWidth().graphicsLayer { alpha = ent.value.coerceIn(0f, 1f); scaleX = 0.92f + 0.08f * ent.value; scaleY = 0.92f + 0.08f * ent.value }, horizontalArrangement = if (m.me) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
        Column(horizontalAlignment = if (m.me) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 290.dp)) {
            if (m.fwd) T("↪ معاد توجيهها", 11.sp, 400, pal.m)
            Box {
                val shape = RoundedCornerShape(20.dp)
                val isVoice = m.img.startsWith("a:") && !m.deleted
                val hasMedia = m.img.isNotEmpty() && !m.deleted && !isVoice
                Column(horizontalAlignment = if (m.me) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isVoice) VoiceBubble(m, onLong)
                    if (hasMedia) MediaBlock(m.img, m.text, onLong)
                    if (m.deleted || m.text.isNotEmpty() || quoted != null) Column(Modifier.clip(if (m.me) RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp) else RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp)).then(if (m.deleted) Modifier else if (m.me) Modifier.background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF7B48CE), Color(0xFFD04681)))) else Modifier.background(Color(0x22141A24)).background(GlassFill).border(1.dp, Color(0x2EFFFFFF), if (m.me) RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp) else RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp))).then(if (m.deleted) Modifier.border(1.dp, pal.line, shape) else Modifier)
                        .combinedClickable(onClick = { if (m.status == 3) onRetry() }, onLongClick = onLong).padding(12.dp, 8.dp)) {
                        if (m.deleted) T("🚫 تم حذف الرسالة", 13.5.sp, 400, pal.m)
                        else {
                            if (quoted != null) Row(Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x22000000)).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.width(3.dp).height(26.dp).background(Salmon)); T(if (quoted.deleted) "رسالة محذوفة" else Store.preview(quoted), 12.5.sp, 400, pal.m, maxLines = 1)
                            }
                            if (m.text.isNotEmpty()) LinkText(m.text)
                            if (m.text.isNotEmpty() && !hasMedia && !isVoice) Row(Modifier.align(Alignment.Start).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                T(arNum(fmtTime(m.ts)) + if (m.edited) " • معدّلة" else "", 11.sp, 400, Color(0xB3FFFFFF), lh = 1.2f)
                                if (m.me && m.status != 3) { if (m.status == 0) Ic("refresh", 13.dp, Color(0xB3FFFFFF)) else Ic(if (m.status == 2) "tick" else "check", 14.dp, Color(0xFFE6E0FF), sw = 2.2f) }
                            }
                        }
                    }
                }
                if (m.reaction.isNotEmpty()) Row(Modifier.align(Alignment.BottomEnd).offset(y = 14.dp, x = (-6).dp).clip(CircleShape).background(pal.s2).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { Reaction(m.reaction, 16.dp); T("1", 12.sp, 600, pal.m, lh = 1.1f) }
            }
            if (!(m.text.isNotEmpty() && m.img.isEmpty() && !m.deleted) || m.status == 3) Row(Modifier.padding(top = if (m.reaction.isNotEmpty()) 14.dp else 2.dp, start = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                T(arNum(fmtTime(m.ts)) + if (m.edited) " • معدّلة" else "", 11.sp, 400, pal.m)
                if (m.me && m.status == 3) T("فشل الإرسال • اضغط للإعادة", 11.sp, 700, pal.red)
                else if (m.me) { if (m.status == 0) Ic("refresh", 13.dp, pal.m) else Ic(if (m.status == 2) "tick" else "check", 14.dp, if (m.status == 2) Color(0xFF9DB8FF) else pal.m, sw = 2.2f) }
            }
        }
    }
}

// ---------------- CALL ----------------
@Composable
fun RtcView(track: org.webrtc.VideoTrack, mirror: Boolean, modifier: Modifier, overlay: Boolean = false) {
    androidx.compose.runtime.key(track) {
        val r = remember { mutableStateOf<org.webrtc.SurfaceViewRenderer?>(null) }
        androidx.compose.ui.viewinterop.AndroidView({ ctx ->
            org.webrtc.SurfaceViewRenderer(ctx).apply {
                init(Rtc.egl.eglBaseContext, null); setScalingType(org.webrtc.RendererCommon.ScalingType.SCALE_ASPECT_FILL); setEnableHardwareScaler(true)
                setMirror(mirror); if (overlay) setZOrderMediaOverlay(true); track.addSink(this); r.value = this
            }
        }, modifier, update = { it.setMirror(mirror) }, onRelease = { try { track.removeSink(it); it.release() } catch (_: Throwable) {} })
    }
}

// ---- global call host: keeps the call alive while the user browses the app ----
@Composable
fun CallHost() {
    val c = Store.call ?: return
    val p = person(c.id)
    val cctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(c) {
        if (c.state == "ring") { delay(45000); if (Store.call === c && c.state == "ring") { Store.endCall(); if (Store.stack.lastOrNull()?.name == "call") Store.back() } }
    }
    DisposableEffect(c.state) {
        var rt: android.media.Ringtone? = null; var tg: android.media.ToneGenerator? = null; var vb: android.os.Vibrator? = null
        try {
            if (c.state == "in") {
                rt = android.media.RingtoneManager.getRingtone(cctx, android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE))
                if (android.os.Build.VERSION.SDK_INT >= 28) rt?.isLooping = true
                rt?.play()
                @Suppress("DEPRECATION") run { vb = cctx.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator; vb?.vibrate(longArrayOf(0, 800, 900), 0) }
            } else if (c.state == "ring") {
                tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_VOICE_CALL, 80); tg?.startTone(android.media.ToneGenerator.TONE_SUP_RINGTONE)
            }
        } catch (_: Throwable) {}
        onDispose { try { rt?.stop(); tg?.release(); vb?.cancel() } catch (_: Throwable) {} }
    }
    LaunchedEffect(c.state) { if (c.state == "on") { while (true) { delay(1000); c.sec++ } } }
    val fl = Store.m().settings.flags
    val secScreen = if (c.video) fl["sec_scr_cam"] == true else fl["sec_scr_call"] == true
    val secAudio = if (c.video) fl["sec_aud_cam"] == true else fl["sec_aud_call"] == true
    val am0 = cctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
    DisposableEffect(c.state == "on") {
        if (c.state == "on") am0.mode = android.media.AudioManager.MODE_IN_COMMUNICATION
        onDispose { try { am0.mode = android.media.AudioManager.MODE_NORMAL; am0.isSpeakerphoneOn = false } catch (_: Throwable) {} }
    }
    LaunchedEffect(c.spk, c.video, c.state) { if (c.state == "on") am0.isSpeakerphoneOn = c.spk || c.video }
    LaunchedEffect(c.mute, c.camOff) { Rtc.setMuted(c.mute); Rtc.setCamOff(c.camOff) }
    DisposableEffect(secScreen, secAudio) {
        var ac: android.content.Context = cctx; var act: android.app.Activity? = null
        while (ac is android.content.ContextWrapper) { if (ac is android.app.Activity) { act = ac; break }; ac = ac.baseContext }
        val w = act?.window
        if (secScreen) w?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val am = cctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        if (android.os.Build.VERSION.SDK_INT >= 29) am.setAllowedCapturePolicy(if (secAudio) android.media.AudioAttributes.ALLOW_CAPTURE_BY_NONE else android.media.AudioAttributes.ALLOW_CAPTURE_BY_ALL)
        onDispose {
            w?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            if (android.os.Build.VERSION.SDK_INT >= 29) am.setAllowedCapturePolicy(android.media.AudioAttributes.ALLOW_CAPTURE_BY_ALL)
        }
    }
}

@Composable
fun CallBanner() {
    val c = Store.call ?: return
    val p = person(c.id)
    Row(Modifier.fillMaxWidth().background(Color(0xFF2EB86B)).tap { Store.go("call") }.statusBarsPadding().height(34.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Ic(if (c.video) "video" else "phone", 16.dp, Color.White)
        T(if (c.state == "on") "اضغط للعودة للمكالمة • " + "\u202A" + arNum(mmss(c.sec)) + "\u202C" else "جارٍ الاتصال بـ ${p.first}...", 13.5.sp, 700, Color.White, Modifier.weight(1f), lh = 1.2f)
    }
}

@Composable
fun CallScreen() {
    val c = Store.call
    if (c == null) { LaunchedEffect(Unit) { Store.back() }; return }
    val p = person(c.id)
    val fl = Store.m().settings.flags
    val secScreen = if (c.video) fl["sec_scr_cam"] == true else fl["sec_scr_call"] == true
    val secAudio = if (c.video) fl["sec_aud_cam"] == true else fl["sec_aud_call"] == true
    val cctx = androidx.compose.ui.platform.LocalContext.current
    var secOpen by remember { mutableStateOf(false) }
    val remoteV = Rtc.remoteTrack; val localV = Rtc.localTrack
    val camOn = remoteV != null
    val perms = remember(c.video) { if (c.video) arrayOf(android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA) else arrayOf(android.Manifest.permission.RECORD_AUDIO) }
    val permL = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[android.Manifest.permission.RECORD_AUDIO] == true) { if (c.incoming) Cloud.acceptCall(c) else Cloud.beginOutgoing(c) }
        else { Store.toast("لازم تسمح بالميكروفون للمكالمة"); Store.endCall(); Store.back() }
    }
    LaunchedEffect(c) { if (!c.incoming && c.state == "ring") permL.launch(perms) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Photo(p.av, Modifier.fillMaxSize().blur(50.dp).alpha(0.75f))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99000000), Color(0x55000000), Color(0xCC000000)))))
        if (remoteV != null) { RtcView(remoteV, false, Modifier.fillMaxSize()); Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent, Color(0x99000000))))) }
        if (localV != null && c.video && !c.camOff) RtcView(localV, Rtc.frontCam, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(top = 70.dp, start = 14.dp).size(width = 112.dp, height = 168.dp).clip(RoundedCornerShape(18.dp)).border(1.5.dp, Color(0x88FFFFFF), RoundedCornerShape(18.dp)), overlay = true)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("userplus", { Store.toast("إضافة شخص للمكالمة قريباً") }, 26.dp, Color.White)
                Spacer(Modifier.weight(1f))
                Row(Modifier.clip(CircleShape).background(Color(0x40FFFFFF)).pressScale({ secOpen = true }, 0.94f).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Ic("shield", 20.dp, if (secScreen || secAudio) Color(0xFF30D158) else Color.White); T("أمان الاتصال", 15.sp, 700, Color.White, lh = 1.2f) }
                Spacer(Modifier.weight(1f))
                IconBtn("shrink", { Store.back() }, 26.dp, Color.White)
            }
            Spacer(Modifier.weight(1f))
            val tr = rememberInfiniteTransition(label = "pulse")
            val br by tr.animateFloat(1f, 1.035f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "r")
            if (!camOn) { Box(Modifier.graphicsLayer { scaleX = br; scaleY = br }) { Avatar(p.av, 150.dp) }; Spacer(Modifier.height(18.dp)) }
            T(p.handle, 26.sp, 800, Color.White, lh = 1.3f)
            T(when (c.state) { "on" -> "\u202A" + arNum(mmss(c.sec)) + "\u202C"; "in" -> "مكالمة واردة..."; else -> "جارٍ الاتصال..." }, 16.sp, 500, Color(0xCCFFFFFF), lh = 1.3f)
            if (secScreen || secAudio) Row(Modifier.padding(top = 14.dp).clip(CircleShape).background(Color(0x4030D158)).padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Ic("lock", 16.dp, Color.White); T("أمان الاتصال مفعّل — تم تنبيه ${p.first}", 13.sp, 600, Color.White, lh = 1.2f) }
            Spacer(Modifier.weight(1.3f))
            if (c.video && c.state == "on") Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                Box(Modifier.size(50.dp).clip(CircleShape).background(Color(0x66000000)).pressScale({ Rtc.switchCamera() }, 0.88f), contentAlignment = Alignment.Center) { Ic("flip", 26.dp, Color.White) }
            }
            if (c.state == "in") Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallBtn("endcall", Color(0xFFE23B3B), "رفض", big = true) { Store.endCall(); Store.back() }
                CallBtn("phone", Color(0xFF2EB86B), "قبول", big = true) { permL.launch(perms) }
            } else Row(Modifier.fillMaxWidth().padding(bottom = 18.dp).clip(RoundedCornerShape(40.dp)).background(Color(0x40FFFFFF)).padding(horizontal = 18.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IG("endcall", Color(0xFFE23B3B), Color.White) { Store.endCall(); Store.back() }
                IG(if (c.mute) "micoff" else "mic", if (c.mute) Color(0xFF0095F6) else Color(0x40FFFFFF), Color.White) { c.mute = !c.mute; Rtc.setMuted(c.mute) }
                IG("vol", if (c.spk) Color(0xFF0095F6) else Color(0x40FFFFFF), Color.White) { c.spk = !c.spk }
                IG(if (c.video && !c.camOff) "video" else "videooff", if (c.video && !c.camOff) Color(0xFF0095F6) else Color(0x40FFFFFF), Color.White) { if (!c.video) Store.toast("ابدأ مكالمة فيديو لتشغيل الكاميرا") else { c.camOff = !c.camOff; Rtc.setCamOff(c.camOff) } }
            }
        }
        Sheet(secOpen, { secOpen = false }) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Ic("shield", 26.dp); T("أمان الاتصال", 20.sp, 800, lh = 1.3f) }
            T("عند التفعيل يُمنع الطرف الثاني من تصوير الشاشة أو تسجيل الصوت، ويتم تنبيهه.", 13.5.sp, 400, pal.m, Modifier.padding(horizontal = 14.dp, vertical = 2.dp), lh = 1.5f)
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                listOf("sec_scr_call" to "منع تصوير الشاشة أثناء الاتصال", "sec_scr_cam" to "منع تصوير الشاشة أثناء الكاميرا", "sec_aud_call" to "منع تسجيل الصوت أثناء الاتصال", "sec_aud_cam" to "منع تسجيل الصوت أثناء الكاميرا").forEach { (k, n) ->
                    ToggleRow(n, fl[k] == true) { fl[k] = it; Store.save(); if (it) Store.toast("تم تفعيل الحماية وتنبيه ${p.first}") }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun IG(icon: String, bg: Color, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(62.dp).clip(CircleShape).background(bg).pressScale(onClick, 0.86f), contentAlignment = Alignment.Center) { Ic(icon, 28.dp, tint) }
}

@Composable
fun Waveform(active: Boolean) {
    val tr = rememberInfiniteTransition(label = "wv")
    val t by tr.animateFloat(0f, 6.2832f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "t")
    val col = pal.t
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(60.dp)) {
        val n = 43; val gap = size.width / n
        for (i in 0 until n) {
            val d = kotlin.math.abs(i - n / 2) / (n / 2f)
            val env = (1f - d * d).coerceAtLeast(0.06f)
            val amp = if (active) 0.45f + 0.55f * kotlin.math.sin(t + i * 0.55f).let { (it + 1f) / 2f } else 0.15f
            val h = (6f + size.height * 0.9f * env * amp).coerceAtMost(size.height)
            drawLine(col.copy(alpha = 0.25f + 0.65f * env), androidx.compose.ui.geometry.Offset(gap * (i + 0.5f), size.height / 2 - h / 2), androidx.compose.ui.geometry.Offset(gap * (i + 0.5f), size.height / 2 + h / 2), strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
fun CallBtn(icon: String, bg: Color, label: String, tint: Color = Color.White, big: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(if (big) 76.dp else 64.dp).clip(CircleShape).background(bg).border(1.dp, Color(0xFF3A3A42), CircleShape).pressScale(onClick, 0.86f), contentAlignment = Alignment.Center) { Ic(icon, if (big) 32.dp else 27.dp, tint) }
        T(label, 12.5.sp, 500, pal.m, lh = 1.2f)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaBlock(img: String, caption: String, onLong: () -> Unit) {
    val l = mediaList(img)
    val shape = RoundedCornerShape(16.dp)
    fun open(i: Int) = Store.go("viewer", img, "$i#$caption")
    if (l.size == 1) Photo(l[0], Modifier.width(250.dp).height(240.dp).clip(shape).combinedClickable(onClick = { open(0) }, onLongClick = onLong))
    else {
        val shown = l.take(4)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            shown.chunked(2).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEachIndexed { c, k ->
                        val i = r * 2 + c
                        Box(Modifier.size(123.dp).clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = { open(i) }, onLongClick = onLong)) {
                            Photo(k, Modifier.fillMaxSize())
                            if (i == 3 && l.size > 4) Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) { T("+${l.size - 3}", 24.sp, 800, Color.White) }
                        }
                    }
                }
            }
        }
    }
}

fun fxPaint(i: Int): android.graphics.Paint? {
    if (i == 0) return null
    val cm = when (i) {
        1 -> android.graphics.ColorMatrix(floatArrayOf(0.96f, 0f, 0f, 0f, 28f, 0f, 0.92f, 0f, 0f, 24f, 0f, 0f, 0.88f, 0f, 22f, 0f, 0f, 0f, 1f, 0f))
        2 -> android.graphics.ColorMatrix(floatArrayOf(1.12f, 0f, 0f, 0f, 6f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0.85f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
        3 -> android.graphics.ColorMatrix(floatArrayOf(0.9f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1.14f, 0f, 8f, 0f, 0f, 0f, 1f, 0f))
        4 -> android.graphics.ColorMatrix().apply { setSaturation(0f) }
        else -> android.graphics.ColorMatrix().apply { setSaturation(1.6f) }
    }
    return android.graphics.Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(cm) }
}

@Composable
fun SelfCam(front: Boolean, fx: Int, modifier: Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    val req = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) req.launch(android.Manifest.permission.CAMERA) }
    val pv = remember { androidx.camera.view.PreviewView(ctx).apply { implementationMode = androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE; scaleType = androidx.camera.view.PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(granted, front) {
        var prov: androidx.camera.lifecycle.ProcessCameraProvider? = null
        if (granted) {
            val f = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(ctx)
            f.addListener({
                try {
                    val pr = f.get(); prov = pr
                    val prev = androidx.camera.core.Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    pr.unbindAll()
                    pr.bindToLifecycle(owner, if (front) androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA else androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA, prev)
                } catch (_: Throwable) { Store.toast("تعذّر تشغيل الكاميرا") }
            }, androidx.core.content.ContextCompat.getMainExecutor(ctx))
        }
        onDispose { try { prov?.unbindAll() } catch (_: Throwable) {} }
    }
    LaunchedEffect(fx) { pv.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, fxPaint(fx)) }
    if (granted) androidx.compose.ui.viewinterop.AndroidView({ pv }, modifier) else Box(modifier.background(Color(0xFF222226)), contentAlignment = Alignment.Center) { Ic("camera", 30.dp, Color.White) }
}
