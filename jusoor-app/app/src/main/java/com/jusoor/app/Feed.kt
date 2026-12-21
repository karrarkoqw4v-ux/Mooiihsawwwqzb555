package com.jusoor.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun visiblePosts(): List<Post> { val a = Store.m(); return Store.allPosts().filter { a.hidden[it.id] != true && a.blocked[it.user] != true } }

@Composable
fun HomeScreen() {
    val a = Store.m()
    val posts = visiblePosts()
    val grid = a.settings.layout == "grid"
    val people = PEOPLE.filter { a.blocked[it.id] != true && (!Cloud.enabled || Cloud.stories.containsKey(it.id)) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 6.dp)) {
            val igT = rememberInfiniteTransition(label = "ig")
            val igX by igT.animateFloat(0f, 1f, infiniteRepeatable(tween(3500, easing = LinearEasing)), label = "igx")
            androidx.compose.material3.Text("Jusoor", Modifier.align(Alignment.Center), fontSize = 32.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                style = androidx.compose.ui.text.TextStyle(brush = Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFDD2A7B), Color(0xFF8A3FF0), Color(0xFF3B82F6), Color(0xFFF59E0B), Color(0xFFDD2A7B)), start = androidx.compose.ui.geometry.Offset(igX * 400f - 400f, 0f), end = androidx.compose.ui.geometry.Offset(igX * 400f + 200f, 60f), tileMode = androidx.compose.ui.graphics.TileMode.Repeated), fontSize = 32.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif))
            IconBtn("plus", { UI.createMenu = true }, 30.dp, modifier = Modifier.align(Alignment.CenterStart))
            val nf = if (Cloud.enabled) Cloud.notifs.filter { it.week } else emptyList()
            val nFol = nf.count { it.kind == "follow" }; val nCom = nf.count { it.kind == "comment" }
            Box(Modifier.align(Alignment.CenterEnd)) { IconBtn("heart", { Store.go("notifs") }, 28.dp); if (nFol + nCom > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 8.dp).size(10.dp).clip(CircleShape).background(pal.red)) }
            var showB by remember { mutableStateOf(true) }
            LaunchedEffect(nFol, nCom) { showB = true; kotlinx.coroutines.delay(8000); showB = false }
            if (nFol + nCom > 0 && showB) Row(Modifier.align(Alignment.BottomEnd).offset(y = 26.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFEF4444)).tap { Store.go("notifs") }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (nFol > 0) { T(arNum(nFol.toString()), 15.sp, 700, Color.White, lh = 1.1f); Ic("user", 16.dp, Color.White, filled = true) }
                if (nCom > 0) { T(arNum(nCom.toString()), 15.sp, 700, Color.White, lh = 1.1f); Ic("comment", 16.dp, Color.White, filled = true) }
            }
        }
        val stories: @Composable () -> Unit = {
            LazyRow(contentPadding = PaddingValues(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                item { val has = myStories().isNotEmpty(); Box(Modifier.width(84.dp)) { StoryItem("قصتك", a.avatar, add = !has, size = 70.dp) { if (has) Store.go("story", "me") else Store.go("create", "story") } } }
                items(people) { p -> Box(Modifier.width(84.dp)) { StoryItem(p.first, p.av, seen = a.settings.flags["seen_${p.id}"] == true, size = 70.dp) { Store.go("story", p.id) } } }
            }
        }
        if (grid) {
            LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalItemSpacing = 8.dp) {
                item(span = StaggeredGridItemSpan.FullLine) { stories() }
                items(posts, key = { it.id }) { p -> GridTile(p) }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                item { stories(); Spacer(Modifier.height(4.dp)); Divider() }
                items(posts, key = { it.id }) { p -> PostCard(p); Spacer(Modifier.height(6.dp)) }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
fun StoryItem(name: String, av: String, add: Boolean = false, seen: Boolean = false, size: androidx.compose.ui.unit.Dp = 56.dp, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        StoryRing(av, size, seen, add, onClick)
        T(name, 12.sp, 500, if (add || seen) pal.m else pal.t, maxLines = 1, modifier = Modifier.padding(top = 2.dp), lh = 1.3f, align = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun GridTile(p: Post) {
    Box(Modifier.fillMaxWidth().aspectRatio(1f / (if (p.ratio < 1.1f) 1f else minOf(p.ratio, 1.35f))).clip(RoundedCornerShape(14.dp)).pressScale({ Store.go("post", p.id) }, 0.96f)) {
        Photo(p.img, Modifier.fillMaxSize(), filter = postFilter(p.filter, p.bright, p.contrast, p.sat))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000)))))
        Row(Modifier.align(Alignment.BottomStart).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Avatar(Store.avatarOf(p.user), 22.dp); T(Store.nameOf(p.user), 12.sp, 700, Color.White, maxLines = 1)
        }
    }
}

@Composable
fun PostCard(p: Post, detail: Boolean = false) {
    val a = Store.m()
    val liked = a.likes[p.id] == true
    val saved = a.saves[p.id] == true
    val ph = PEOPLE.firstOrNull { it.id == p.user }
    val heartScale = remember { Animatable(0f) }
    val likeBounce = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    fun burst() { scope.launch { heartScale.snapTo(0f); heartScale.animateTo(1.15f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)); delay(380); heartScale.animateTo(0f, tween(200)) } }
    fun like() { Store.toggleLike(p); scope.launch { likeBounce.snapTo(0.6f); likeBounce.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium)) } }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.pressScale({ if (p.user != "me") Store.go("profile", p.user) else Store.tab("profile") })) { Avatar(Store.avatarOf(p.user), 36.dp) }
            Column(Modifier.weight(1f).pressScale({ if (p.user != "me") Store.go("profile", p.user) else Store.tab("profile") }, 0.98f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(Store.handleOf(p.user), 14.5.sp, 700, maxLines = 1, modifier = Modifier.weight(1f, false)); if (ph?.verified == true || (p.user == "me" && a.verified)) Badge() }
                if (p.place.isNotEmpty()) T(p.place, 12.sp, 400, pal.m, maxLines = 1)
            }
            IconBtn("menu", { UI.optPost = p }, 22.dp)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1f / (if (p.ratio < 1.05f) 1f else minOf(p.ratio, if (detail) 1.1f else 1.35f))).pointerInput(p.id) {
            detectTapGestures(onLongPress = { UI.optPost = p }, onDoubleTap = { if (a.likes[p.id] != true) like(); burst() }, onTap = { if (!detail) Store.go("post", p.id) else Store.go("viewer", p.img, "0#${p.caption}") })
        }, contentAlignment = Alignment.Center) {
            val ml = remember(p.img) { mediaList(p.img) }
            if (ml.size > 1) {
                val pg = androidx.compose.foundation.pager.rememberPagerState { ml.size }
                androidx.compose.foundation.pager.HorizontalPager(pg, Modifier.fillMaxSize()) { i -> Photo(ml[i], Modifier.fillMaxSize(), filter = postFilter(p.filter, p.bright, p.contrast, p.sat)) }
                Box(Modifier.align(Alignment.TopStart).padding(10.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 10.dp, vertical = 3.dp)) { T("${pg.currentPage + 1}/${ml.size}", 12.sp, 700, Color.White, lh = 1.2f) }
                Row(Modifier.align(Alignment.BottomCenter).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) { ml.indices.forEach { i -> Box(Modifier.size(if (i == pg.currentPage) 7.dp else 6.dp).clip(CircleShape).background(if (i == pg.currentPage) Color.White else Color(0x88FFFFFF))) } }
            } else Photo(p.img, Modifier.fillMaxSize(), filter = postFilter(p.filter, p.bright, p.contrast, p.sat))
            Ic("heart", 96.dp, Color.White, filled = true, modifier = Modifier.graphicsLayer { scaleX = heartScale.value; scaleY = heartScale.value; alpha = heartScale.value.coerceIn(0f, 1f) })
        }
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) { Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.graphicsLayer { scaleX = likeBounce.value; scaleY = likeBounce.value }) { IconBtn("heart", { like() }, 27.dp, if (liked) pal.red else pal.t, liked) }
            IconBtn("comment", { if (p.user == "me" && !a.settings.on("commentsOn")) Store.toast("التعليقات متوقفة على هذا المنشور") else if (!detail) Store.go("post", p.id) }, 26.dp)
            IconBtn("send", { UI.sharePost = p }, 25.dp)
            Spacer(Modifier.weight(1f))
            IconBtn("bookmark", { Store.toggleSave(p) }, 26.dp, filled = saved)
        } }
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val lk = p.likes + if (liked) 1 else 0
            if (lk > 0 && a.settings.on("showLikes")) T(arNum(fmtN(lk)) + " إعجاب", 14.sp, 800, lh = 1.3f)
            Store.m().extra["pm_${p.id}"]?.let { optsLabel(it) }?.takeIf { it.isNotEmpty() }?.let { T(it, 12.5.sp, 600, pal.m, Modifier.clip(RoundedCornerShape(8.dp)).background(pal.s1).padding(horizontal = 8.dp, vertical = 3.dp), lh = 1.3f) }
            Rich(Store.handleOf(p.user), p.caption, maxLines = if (detail) Int.MAX_VALUE else 3)
            if (!detail) { val n = Store.commentsOf(p).size; if (n > 0) T("عرض جميع التعليقات (${arNum(n.toString())})", 14.sp, 400, pal.m, Modifier.tap { Store.go("post", p.id) }) }
            T(p.time, 12.sp, 400, pal.m)
            if (!detail) Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Avatar(a.avatar, 34.dp)
                T("إضافة تعليق...", 14.sp, 400, pal.m, Modifier.weight(1f).tap { Store.go("post", p.id) })
                T("❤️", 18.sp, modifier = Modifier.tap { if (!liked) Store.toggleLike(p) }); T("😍", 18.sp, modifier = Modifier.tap { Store.go("post", p.id) })
                Box(Modifier.size(22.dp).border(1.dp, pal.m, CircleShape), contentAlignment = Alignment.Center) { Ic("plus2", 12.dp, pal.m) }
            }
        }
    }
}

fun arNum(s: String): String = s.map { if (it in '0'..'9') ('٠' + (it - '0')) else if (it == ',') '،' else it }.joinToString("")

@Composable
fun Rich(handle: String, text: String, maxLines: Int = Int.MAX_VALUE) {
    val tag = androidx.compose.ui.graphics.Color(0xFF8FC1F0)
    val str = androidx.compose.ui.text.buildAnnotatedString {
        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)); append(handle); pop(); append("  ")
        Regex("(#\\S+)|([^#]+)").findAll(text).forEach { m -> if (m.value.startsWith("#")) { pushStyle(androidx.compose.ui.text.SpanStyle(color = tag)); append(m.value); pop() } else append(m.value) }
    }
    Text(str, color = pal.t, fontSize = 14.5.sp, fontFamily = Cairo, lineHeight = 22.sp, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}

fun fmtN(n: Int) = "%,d".format(n)

@Composable
fun PostScreen(id: String) {
    val a = Store.m()
    val p = Store.postById(id)
    if (p == null) { TopBar("منشور"); return }
    LaunchedEffect(id) { if (Cloud.enabled) Cloud.loadComments(id) }
    var txt by remember { mutableStateOf("") }
    val state = rememberLazyListStateCompat()
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("المنشور")
        LazyColumn(Modifier.weight(1f)) {
            item { PostCard(p, detail = true); Spacer(Modifier.height(6.dp)); Divider() }
            val cs = Store.commentsOf(p)
            items(cs.size) { i ->
                val c = cs[i]
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatar(Store.avatarOf(c.user), 34.dp)
                    Column(Modifier.weight(1f)) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { T(Store.nameOf(c.user), 13.5.sp, 700); T("الآن", 12.sp, 400, pal.m) }; T(c.text, 14.sp, 400) }
                }
            }
            if (cs.isEmpty()) item { Empty("comment", "لا توجد تعليقات بعد", "كن أول من يعلّق") }
        }
        Divider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("❤️", "🙌", "🔥", "👏", "😍", "😮", "😂").forEach { e -> T(e, 24.sp, modifier = Modifier.pressScale({ txt += e }, 0.8f).padding(2.dp), lh = 1.2f) }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(a.avatar, 36.dp)
            Box(Modifier.weight(1f)) { Field(txt, { txt = it }, "أضف تعليقاً...", onDone = { }) }
            val ok = txt.isNotBlank()
            Box(Modifier.size(44.dp).clip(CircleShape).background(if (ok) pal.t else pal.s2).pressScale({
                if (ok) { a.cmts[p.id] = (a.cmts[p.id] ?: emptyList()) + Cmt("me", txt.trim()); if (Cloud.enabled) Cloud.comment(p.id, txt.trim(), p.user); txt = ""; Store.save() }
            }, 0.88f), contentAlignment = Alignment.Center) { Ic("send", 20.dp, if (ok) pal.onBtn else pal.m) }
        }
    }
}

@Composable
fun rememberLazyListStateCompat() = androidx.compose.foundation.lazy.rememberLazyListState()

@Composable
fun StoryScreen(startId: String) {
    val a = Store.m()
    val hlId = if (startId.startsWith("hl:")) startId.removePrefix("hl:") else null
    val order = remember { if (startId == "me" || hlId != null) listOf("me") else PEOPLE.filter { Store.m().blocked[it.id] != true && (!Cloud.enabled || Cloud.stories.containsKey(it.id)) }.map { it.id } }
    var idx by remember { mutableIntStateOf(order.indexOf(startId).coerceAtLeast(0)) }
    val hl = remember { hlId?.let { id -> loadHl().firstOrNull { it.id == id } } }
    val prog = remember { Animatable(0f) }
    var reply by remember { mutableStateOf("") }
    var paused by remember { mutableStateOf(false) }
    val pid = order[idx]
    val isMe = pid == "me"
    val person = person(pid)
    val pAv = if (isMe) a.avatar else person.av
    val pHandle = if (isMe) a.handle else person.handle
    val pFirst = if (hl != null) hl.name else if (isMe) "قصتك" else person.first
    val imgs = remember(pid, a.extra["story"]) { if (hl != null) hl.entries.map { parseEntry(it) }.ifEmpty { listOf(SEntry("none", 0, emptyList())) } else if (isMe) myStories().ifEmpty { listOf(SEntry("none", 0, emptyList())) } else if (Cloud.enabled) (Cloud.stories[pid] ?: emptyList()).ifEmpty { listOf(SEntry("none", 0, emptyList())) } else POSTS.filter { it.user == pid }.take(5).map { SEntry(it.img, 0, emptyList()) }.ifEmpty { listOf(SEntry("none", 0, emptyList())) } }
    var si by remember(pid) { mutableIntStateOf(0) }
    fun next() { if (si < imgs.size - 1) si++ else if (idx < order.size - 1) { a.settings.flags["seen_$pid"] = true; idx++ } else { a.settings.flags["seen_$pid"] = true; Store.back() } }
    fun prev() { if (si > 0) si-- else if (idx > 0) idx-- }
    LaunchedEffect(pid, si, paused) {
        if (paused) return@LaunchedEffect
        val remaining = ((1f - prog.value) * 5000).toInt().coerceAtLeast(300)
        prog.animateTo(1f, tween(remaining, easing = LinearEasing))
        prog.snapTo(0f); next()
    }
    LaunchedEffect(pid, si) { prog.snapTo(0f) }
    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clip(RoundedCornerShape(22.dp)).pointerInput(Unit) {
            detectTapGestures(onPress = { paused = true; tryAwaitRelease(); paused = false }, onTap = { o -> if (o.x > size.width * 0.5f) prev() else next() })
        }) {
            StoryMedia(imgs[si].media, Modifier.fillMaxSize(), imgs[si].filter)
            OvLayer(imgs[si].ovs, false)
            Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent))))
            Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    imgs.forEachIndexed { i, _ -> Box(Modifier.weight(1f).height(2.5.dp).clip(CircleShape).background(Color(0x66FFFFFF))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (i < si) 1f else if (i == si) prog.value else 0f).background(Color.White)) } }
                }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatar(pAv, 32.dp)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(pHandle, 13.sp, 800, Color.White, lh = 1.25f); Badge() }
                        T(pFirst, 12.sp, 400, Color(0xCCFFFFFF), lh = 1.25f)
                    }
                    IconBtn("more", { if (hl != null) Store.go("hlnew", hl.id) else if (isMe) UI.confirm = Triple("حذف القصة؟", "راح تنحذف هذي القصة نهائياً (الأبرز تبقى).") { val raw = imgs[si].raw; val l = (a.extra["story"] ?: "").split("\n").filter { it.isNotBlank() && it != raw }; a.extra["story"] = l.joinToString("\n"); Store.save(); Store.back() } else UI.confirm = Triple("خيارات القصة", "كتم هذه القصة أو الإبلاغ عنها؟") { Store.toast("تم كتم القصة") } }, 20.dp, Color.White)
                    IconBtn("x", { Store.back() }, 22.dp, Color.White)
                }
            }
        }
        if (isMe) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ic("eye", 22.dp, Color.White); T(if (hl != null) "أبرز القصص" else "قصتك", 15.sp, 600, Color.White) }
        else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f).height(40.dp).clip(CircleShape).background(pal.s1).border(1.dp, pal.line, CircleShape).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (reply.isEmpty()) T("إرسال رسالة...", 14.sp, 400, pal.m)
                    androidx.compose.foundation.text.BasicTextField(reply, { reply = it; paused = it.isNotEmpty() }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 15.sp, color = Color.White), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White))
                }
                Ic("image", 19.dp, pal.t)
            }
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBtn("heart", { Store.toast("أُرسل إعجابك ❤️") }, 22.dp, Color.White)
                    IconBtn("smile", { reply += "😍" }, 22.dp, Color.White)
                    IconBtn("send", { if (reply.isNotBlank()) { Store.send(pid, reply); reply = ""; paused = false; Store.toast("تم إرسال الرد") } else POSTS.firstOrNull { it.user == pid }?.let { UI.sharePost = it } }, 22.dp, Color.White)
                }
            }
        }
    }
}

@Composable
fun HdrBtn(icon: String, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).clip(CircleShape).border(1.dp, pal.line, CircleShape).pressScale(onClick, 0.88f), contentAlignment = Alignment.Center) { Ic(icon, 22.dp) }
}
