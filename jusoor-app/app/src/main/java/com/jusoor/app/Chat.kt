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
    val ps = PEOPLE.filter { a.blocked[it.id] != true && (q.isBlank() || it.name.contains(q) || it.handle.contains(q, true)) }
        .sortedByDescending { Store.lastMsg(it.id)?.ts ?: 0L }
    Column(Modifier.fillMaxSize()) {
        TopBar("الرسائل", right = { IconBtn("edit", { Store.toast("اختر شخصاً من القائمة لبدء محادثة") }, 24.dp) })
        Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) { Field(q, { q = it }, "بحث", "search") }
        Spacer(Modifier.height(6.dp))
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
            items(ps, key = { it.id }) { p ->
                val last = Store.lastMsg(p.id); val mt = Store.meta(p.id)
                Row(Modifier.fillMaxWidth().animateItem().clip(RoundedCornerShape(14.dp)).pressScale({ Store.go("chat", p.id) }, 0.985f).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(p.av, 54.dp, online = p.online)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(p.short, 15.5.sp, if (mt.unread > 0) 800 else 600, maxLines = 1, modifier = Modifier.weight(1f, false)); if (p.verified) Badge(); if (mt.muted) Ic("bell", 14.dp, pal.m) }
                        val typing = Store.typing[p.id] == true
                        T(if (typing) "يكتب الآن..." else (if (last?.me == true && last.deleted.not()) "أنت: " else "") + Store.preview(last), 13.5.sp, if (mt.unread > 0) 700 else 400, if (typing) pal.green else if (mt.unread > 0) pal.t else pal.m, maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (last != null) T(fmtTime(last.ts), 11.5.sp, 400, pal.m)
                        if (mt.unread > 0) Box(Modifier.defaultMinSize(20.dp, 20.dp).clip(CircleShape).background(pal.acc).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { T("${mt.unread}", 11.sp, 800, Color.White, lh = 1.2f) }
                    }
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
    var wall by remember { mutableStateOf(false) }
    val ls = rememberLazyListState()
    val typing = Store.typing[id] == true
    var pending by remember { mutableStateOf<List<String>>(emptyList()) }
    var pcap by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { us ->
        if (us.isNotEmpty()) { loading = true; Store.scope.launch(kotlinx.coroutines.Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { pending = r; loading = false } } }
    }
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
        if (mt.bg != "dark") { Photo(mt.bg, Modifier.fillMaxSize()); Box(Modifier.fillMaxSize().background(Color(0xBB000000))) }
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 68.dp).padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("chevR", { Store.back() }, 26.dp)
                if (searching) { Box(Modifier.weight(1f)) { Field(q, { q = it }, "بحث في المحادثة", "search") }; IconBtn("x", { searching = false; q = "" }, 22.dp) }
                else {
                    Row(Modifier.weight(1f).pressScale({ Store.go("profile", id) }, 0.98f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(p.av, 40.dp, online = p.online)
                        Column { Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { T(p.short, 16.sp, 800, maxLines = 1, lh = 1.25f); if (p.verified) Badge() }
                            T(if (typing) "يكتب الآن..." else if (p.online) "نشط الآن" else p.seen, 12.sp, 400, if (typing || p.online) pal.green else pal.m, maxLines = 1, lh = 1.3f) }
                    }
                    IconBtn("phone", { Store.call = CallState(id, false, "ring"); Store.go("call") }, 24.dp)
                    IconBtn("video", { Store.call = CallState(id, true, "ring"); Store.go("call") }, 26.dp)
                    IconBtn("more", { menu = true }, 24.dp)
                }
            }
            Divider()
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = ls, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item {
                    if (!mt.older) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Btn("تحميل الرسائل الأقدم", {
                        mt.older = true; val t0 = (msgs.firstOrNull()?.ts ?: System.currentTimeMillis()) - 86400000L * 3
                        OLDER.reversed().forEachIndexed { i, (m, t) -> msgs.add(0, Msg(Store.uid(), m, t, t0 - i * 60000L, 2)) }; Store.save()
                    }, style = "s", small = true) }
                }
                items(list.size) { i ->
                    val m = list[i]; val prev = list.getOrNull(i - 1)
                    if (prev == null || fmtDay(prev.ts) != fmtDay(m.ts)) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Box(Modifier.clip(CircleShape).border(1.dp, pal.line, CircleShape).padding(horizontal = 14.dp, vertical = 4.dp)) { T(fmtDay(m.ts), 12.5.sp, 500, pal.m, lh = 1.2f) } }
                    val lastMine = m.me && list.lastOrNull { it.me && !it.isCall } == m
                    Bubble(m, msgs, p, lastMine, showAv = !m.me && (list.getOrNull(i + 1)?.me != false).not().not() && (list.getOrNull(i + 1)?.me ?: true),
                        onLong = { sel = m }, onRetry = { m.status = 0; Store.deliver(id, m) })
                }
                if (typing) item { Row(Modifier.padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Avatar(p.av, 28.dp); TypingDots() } }
            }
            // composer
            Column(Modifier.fillMaxWidth().background(if (mt.bg == "dark") pal.bg else Color.Transparent)) {
                AnimatedVisibility(reply != null || editing != null) {
                    val m = reply ?: editing
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.width(3.dp).height(34.dp).background(Salmon))
                        Column(Modifier.weight(1f)) { T(if (editing != null) "تعديل الرسالة" else "رد على ${if (m?.me == true) "نفسك" else p.first}", 12.sp, 700, Salmon); T(m?.text ?: "", 13.sp, 400, pal.m, maxLines = 1) }
                        IconBtn("x", { reply = null; editing = null; txt = "" }, 20.dp)
                    }
                }
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconBtn("plus", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, 26.dp)
                    IconBtn("camera", { cam.launch(null) }, 26.dp)
                    Row(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(24.dp)).background(pal.s1).border(1.dp, pal.line, RoundedCornerShape(24.dp)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            if (txt.isEmpty()) T("اكتب رسالة...", 15.sp, 400, pal.m)
                            androidx.compose.foundation.text.BasicTextField(txt, { txt = it }, Modifier.fillMaxWidth(), maxLines = 5,
                                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 16.sp, color = pal.t), cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.t))
                        }
                        Box(Modifier.size(30.dp).tap { emoji = !emoji }, contentAlignment = Alignment.Center) { Ic("smile", 24.dp, if (emoji) pal.t else pal.m) }
                        Box(Modifier.size(30.dp).tap { Store.toast("تسجيل الصوت غير متاح بهذه النسخة") }, contentAlignment = Alignment.Center) { Ic("mic", 23.dp, pal.m) }
                    }
                    val has = txt.isNotBlank()
                    Box(Modifier.size(48.dp).clip(CircleShape).background(if (has) Color.White else Color(0x66FFFFFF)).pressScale({ if (has) doSend() }, 0.88f), contentAlignment = Alignment.Center) { Ic("send", 22.dp, Color.Black) }
                }
                AnimatedVisibility(emoji) {
                    Row(Modifier.fillMaxWidth().background(pal.s1).padding(8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) { EMOJI_PANEL.forEach { e -> T(e, 28.sp, modifier = Modifier.pressScale({ txt += e }, 0.8f).padding(6.dp)) } }
                }
            }
        }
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
        Sheet(menu, { menu = false }) {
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
    if (m.isCall) {
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            Row(Modifier.clip(CircleShape).background(pal.s1).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ic(if (m.callKind == "video") "video" else "phone", 16.dp, if (m.callDur == 0) pal.red else pal.green)
                T(if (m.callDur > 0) "مكالمة ${if (m.callKind == "video") "فيديو" else "صوتية"} • ${mmss(m.callDur)}" else if (m.me) "لم يتم الرد" else "مكالمة فائتة", 13.sp, 600); T(fmtTime(m.ts), 11.sp, 400, pal.m)
            }
        }
        return
    }
    val ent = remember { Animatable(0f) }
    LaunchedEffect(Unit) { ent.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium)) }
    val quoted = if (m.replyTo.isNotEmpty()) all.firstOrNull { it.id == m.replyTo } else null
    Row(Modifier.fillMaxWidth().graphicsLayer { alpha = ent.value.coerceIn(0f, 1f); scaleX = 0.92f + 0.08f * ent.value; scaleY = 0.92f + 0.08f * ent.value }, horizontalArrangement = if (m.me) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.Bottom) {
        Column(horizontalAlignment = if (m.me) Alignment.Start else Alignment.End, modifier = Modifier.widthIn(max = 290.dp)) {
            if (m.fwd) T("↪ معاد توجيهها", 11.sp, 400, pal.m)
            Box {
                val shape = RoundedCornerShape(20.dp)
                val hasMedia = m.img.isNotEmpty() && !m.deleted
                Column(horizontalAlignment = if (m.me) Alignment.Start else Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasMedia) MediaBlock(m.img, m.text, onLong)
                    if (m.deleted || m.text.isNotEmpty() || quoted != null) Column(Modifier.clip(shape).background(if (m.deleted) Color.Transparent else if (m.me) MeBub else Bubble).then(if (m.deleted) Modifier.border(1.dp, pal.line, shape) else Modifier)
                        .combinedClickable(onClick = { if (m.status == 3) onRetry() }, onLongClick = onLong).padding(12.dp, 8.dp)) {
                        if (m.deleted) T("🚫 تم حذف الرسالة", 13.5.sp, 400, pal.m)
                        else {
                            if (quoted != null) Row(Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x22000000)).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.width(3.dp).height(26.dp).background(Salmon)); T(if (quoted.deleted) "رسالة محذوفة" else Store.preview(quoted), 12.5.sp, 400, pal.m, maxLines = 1)
                            }
                            if (m.text.isNotEmpty()) T(m.text, 15.sp, 500, Color(0xFFF5F5F5))
                        }
                    }
                }
                if (m.reaction.isNotEmpty()) Row(Modifier.align(Alignment.BottomEnd).offset(y = 14.dp, x = (-6).dp).clip(CircleShape).background(pal.s2).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { Reaction(m.reaction, 16.dp); T("1", 12.sp, 600, pal.m, lh = 1.1f) }
            }
            Row(Modifier.padding(top = if (m.reaction.isNotEmpty()) 14.dp else 2.dp, start = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                T(arNum(fmtTime(m.ts)) + if (m.edited) " • معدّلة" else "", 11.sp, 400, pal.m)
                if (m.me && m.status == 3) T("فشل الإرسال • اضغط للإعادة", 11.sp, 700, pal.red)
                else if (m.me) { if (m.status == 0) Ic("refresh", 13.dp, pal.m) else Ic(if (m.status == 2) "tick" else "check", 14.dp, if (m.status == 2) Color(0xFF9DB8FF) else pal.m, sw = 2.2f) }
            }
        }
    }
}

// ---------------- CALL ----------------
@Composable
fun CallScreen() {
    val c = Store.call
    if (c == null) { LaunchedEffect(Unit) { Store.back() }; return }
    val p = person(c.id)
    LaunchedEffect(c) {
        if (c.state == "ring") { delay(3200); if (Store.call === c) { if ((p.id.hashCode() and 3) == 0) { Store.endCall(); Store.back() } else c.state = "on" } }
    }
    LaunchedEffect(c.state) { if (c.state == "on") { while (true) { delay(1000); c.sec++ } } }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF16181D), Color(0xFF08080A), Color(0xFF08080A))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    HdrBtn("chevL") { Store.back() }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(if (c.video) "مكالمة فيديو" else if (c.state == "on") "اتصال صوتي نشط" else "اتصال صوتي", 16.sp, 800, lh = 1.25f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { T(if (c.state == "on") "مكالمة جارية" else if (c.state == "in") "مكالمة واردة" else "جارٍ الاتصال", 12.sp, 400, pal.m, lh = 1.25f); Ic("lock", 12.dp, pal.m) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { HdrBtn("userplus") { Store.toast("إضافة شخص للمكالمة قريباً") }; HdrBtn("more") { Store.toast("خيارات المكالمة") } }
                }
            }
            Spacer(Modifier.weight(0.7f))
            val tr = rememberInfiniteTransition(label = "pulse")
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                listOf(1f, 0.86f, 0.72f, 0.6f).forEachIndexed { i, sc ->
                    val br by tr.animateFloat(0.985f, 1.015f, infiniteRepeatable(tween(2200, delayMillis = i * 250, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "r")
                    Box(Modifier.size(300.dp * sc).graphicsLayer { scaleX = br; scaleY = br }.border(1.dp, Color.White.copy(alpha = 0.10f + 0.05f * i), CircleShape))
                }
                Avatar(p.av, 190.dp)
            }
            Spacer(Modifier.height(10.dp))
            T(p.short, 28.sp, 900, align = TextAlign.Center, lh = 1.3f)
            T(p.handle, 15.sp, 400, pal.m, lh = 1.3f)
            Spacer(Modifier.height(16.dp))
            T(if (c.state == "on") arNum(mmss(c.sec)) else "--:--", 22.sp, 800, lh = 1.2f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(if (c.state == "on") "متصل" else if (c.state == "in") "يتصل بك..." else "جارٍ الرنين...", 14.sp, 400, pal.m); Ic("phone", 14.dp, pal.m) }
            Spacer(Modifier.height(18.dp))
            Waveform(c.state == "on" && !c.mute)
            Spacer(Modifier.weight(1f))
            if (c.state == "in") Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallBtn("endcall", Color(0xFFB83232), "رفض", big = true) { Store.endCall(); Store.back() }
                CallBtn("phone", Color(0xFF2E9E57), "قبول", big = true) { c.state = "on" }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CallBtn("sliders", Color(0xFF1C1C21), "لوحة المفاتيح") { Store.toast("لوحة المفاتيح") }
                    CallBtn(if (c.camOff || !c.video) "videooff" else "video", if (c.video && !c.camOff) Color.White else Color(0xFF1C1C21), "فيديو", if (c.video && !c.camOff) Color.Black else Color.White) { if (!c.video) c.video = true else c.camOff = !c.camOff }
                    CallBtn("vol", if (c.spk) Color.White else Color(0xFF1C1C21), "مكبر الصوت", if (c.spk) Color.Black else Color.White) { c.spk = !c.spk }
                    CallBtn(if (c.mute) "micoff" else "mic", if (c.mute) Color.White else Color(0xFF1C1C21), "كتم", if (c.mute) Color.Black else Color.White) { c.mute = !c.mute }
                }
                Spacer(Modifier.height(26.dp))
                CallBtn("endcall", Color(0xFFB83232), "إنهاء المكالمة", big = true) { Store.endCall(); Store.back() }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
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
        Box(Modifier.size(if (big) 76.dp else 64.dp).clip(CircleShape).background(bg).border(if (bg == Color(0xFF1C1C21)) 1.dp else 0.dp, pal.line, CircleShape).pressScale(onClick, 0.86f), contentAlignment = Alignment.Center) { Ic(icon, if (big) 32.dp else 27.dp, tint) }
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
