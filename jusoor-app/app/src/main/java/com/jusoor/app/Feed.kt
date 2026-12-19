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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun visiblePosts(): List<Post> { val a = Store.m(); return Store.allPosts().filter { a.hidden[it.id] != true && a.blocked[it.user] != true } }

@Composable
fun HomeScreen() {
    val a = Store.m()
    val posts = visiblePosts()
    val grid = a.settings.layout == "grid"
    val people = PEOPLE.filter { a.blocked[it.id] != true }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T("جسور", 28.sp, 900, modifier = Modifier.weight(1f))
            Box { IconBtn("heart", { Store.go("notifs") }, 26.dp); Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(9.dp).clip(CircleShape).background(pal.red)) }
            Box { IconBtn("send", { Store.go("messages") }, 25.dp)
                val un = a.meta.values.sumOf { it.unread }
                if (un > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 4.dp).size(17.dp).clip(CircleShape).background(pal.red), contentAlignment = Alignment.Center) { T("$un", 10.sp, 800, Color.White, lh = 1f) }
            }
        }
        val stories: @Composable () -> Unit = {
            LazyRow(contentPadding = PaddingValues(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                item { StoryItem("قصتك", a.avatar, add = true) { Store.toast("إضافة قصة تحتاج كاميرا مباشرة، قريباً") } }
                items(people) { p -> StoryItem(p.first, p.av, seen = a.settings.flags["seen_${p.id}"] == true) { Store.go("story", p.id) } }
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
fun StoryItem(name: String, av: String, add: Boolean = false, seen: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.width(80.dp).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        StoryRing(av, 62.dp, seen, add, onClick)
        T(name, 12.sp, 500, if (seen) pal.m else pal.t, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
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
            Box(Modifier.pressScale({ if (p.user != "me") Store.go("profile", p.user) else Store.tab("profile") })) { StoryRing(Store.avatarOf(p.user), 36.dp, seen = true) }
            Column(Modifier.weight(1f).pressScale({ if (p.user != "me") Store.go("profile", p.user) else Store.tab("profile") }, 0.98f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(Store.nameOf(p.user), 14.5.sp, 700, maxLines = 1, modifier = Modifier.weight(1f, false)); if (ph?.verified == true || (p.user == "me" && a.verified)) Badge() }
                if (p.place.isNotEmpty()) T(p.place, 12.sp, 400, pal.m, maxLines = 1)
            }
            IconBtn("more", { UI.optPost = p }, 22.dp)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1f / (if (p.ratio < 1.05f) 1f else minOf(p.ratio, 1.35f))).pointerInput(p.id) {
            detectTapGestures(onDoubleTap = { if (a.likes[p.id] != true) like(); burst() }, onTap = { if (!detail) Store.go("post", p.id) else Store.go("viewer", p.img, "0#${p.caption}") })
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
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.graphicsLayer { scaleX = likeBounce.value; scaleY = likeBounce.value }) { IconBtn("heart", { like() }, 27.dp, if (liked) pal.red else pal.t, liked) }
            IconBtn("comment", { if (!detail) Store.go("post", p.id) }, 26.dp)
            IconBtn("send", { UI.sharePost = p }, 25.dp)
            Spacer(Modifier.weight(1f))
            IconBtn("bookmark", { Store.toggleSave(p) }, 26.dp, filled = saved)
        }
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T("${fmtN(p.likes + if (liked && p.id !in listOf<String>()) 1 else 0)} إعجاب", 14.sp, 800)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { T(Store.nameOf(p.user), 14.sp, 800); T(p.caption, 14.sp, 400, modifier = Modifier.weight(1f, false), maxLines = if (detail) Int.MAX_VALUE else 2) }
            if (!detail) { val n = Store.commentsOf(p).size; if (n > 0) T("عرض كل التعليقات ($n)", 13.sp, 400, pal.m, Modifier.tap { Store.go("post", p.id) }) }
            T(p.time, 11.5.sp, 400, pal.m)
        }
    }
}

fun fmtN(n: Int) = "%,d".format(n)

@Composable
fun PostScreen(id: String) {
    val a = Store.m()
    val p = Store.postById(id)
    if (p == null) { TopBar("منشور"); return }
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
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("❤️", "🙌", "🔥", "👏", "😍", "😮", "😂").forEach { e -> T(e, 26.sp, modifier = Modifier.pressScale({ txt += e }, 0.8f).padding(4.dp)) }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(a.avatar, 36.dp)
            Box(Modifier.weight(1f)) { Field(txt, { txt = it }, "أضف تعليقاً...", onDone = { }) }
            val ok = txt.isNotBlank()
            Box(Modifier.size(44.dp).clip(CircleShape).background(if (ok) pal.t else pal.s2).pressScale({
                if (ok) { a.cmts[p.id] = (a.cmts[p.id] ?: emptyList()) + Cmt("me", txt.trim()); txt = ""; Store.save() }
            }, 0.88f), contentAlignment = Alignment.Center) { Ic("send", 20.dp, if (ok) pal.onBtn else pal.m) }
        }
    }
}

@Composable
fun rememberLazyListStateCompat() = androidx.compose.foundation.lazy.rememberLazyListState()

@Composable
fun StoryScreen(startId: String) {
    val a = Store.m()
    val order = remember { PEOPLE.filter { Store.m().blocked[it.id] != true }.map { it.id } }
    var idx by remember { mutableIntStateOf(order.indexOf(startId).coerceAtLeast(0)) }
    var tick by remember { mutableIntStateOf(0) }
    val prog = remember { Animatable(0f) }
    var reply by remember { mutableStateOf("") }
    var paused by remember { mutableStateOf(false) }
    val pid = order[idx]
    val person = person(pid)
    val imgs = remember(pid) { POSTS.filter { it.user == pid }.take(3).map { it.img }.ifEmpty { listOf("s1") } }
    var si by remember(pid) { mutableIntStateOf(0) }
    fun next() { if (si < imgs.size - 1) si++ else if (idx < order.size - 1) { a.settings.flags["seen_$pid"] = true; idx++ } else { a.settings.flags["seen_$pid"] = true; Store.back() } }
    fun prev() { if (si > 0) si-- else if (idx > 0) idx-- }
    LaunchedEffect(pid, si, tick, paused) {
        if (paused) return@LaunchedEffect
        val remaining = (1f - prog.value) * 5000
        if (prog.value >= 1f) prog.snapTo(0f)
        prog.animateTo(1f, tween(if (remaining < 100) 5000 else remaining.toInt(), easing = LinearEasing))
        prog.snapTo(0f); next()
    }
    LaunchedEffect(pid, si) { prog.snapTo(0f) }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        detectTapGestures(onPress = { paused = true; tryAwaitRelease(); paused = false }, onTap = { o -> if (o.x < size.width * 0.35f) next() else if (o.x > size.width * 0.65f) prev() else {} })
    }) {
        Photo(imgs[si], Modifier.fillMaxSize())
        Box(Modifier.fillMaxWidth().height(180.dp).background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent))))
        Column(Modifier.statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                imgs.forEachIndexed { i, _ -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color(0x55FFFFFF))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (i < si) 1f else if (i == si) prog.value else 0f).background(Color.White)) } }
            }
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Avatar(person.av, 36.dp); T(person.short, 14.sp, 700, Color.White, Modifier.weight(1f)); T("منذ ساعة", 12.sp, 400, Color(0xCCFFFFFF))
                IconBtn("x", { Store.back() }, 24.dp, Color.White)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).height(46.dp).clip(CircleShape).border(1.dp, Color(0x99FFFFFF), CircleShape).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                if (reply.isEmpty()) T("أرسل رسالة...", 14.sp, 400, Color(0xCCFFFFFF))
                androidx.compose.foundation.text.BasicTextField(reply, { reply = it; paused = true }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 15.sp, color = Color.White), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White))
            }
            if (reply.isBlank()) { IconBtn("heart", { Store.toast("أُرسل إعجابك ❤️") }, 28.dp, Color.White) }
            else Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White).pressScale({ Store.send(pid, reply); reply = ""; paused = false; Store.toast("تم إرسال الرد") }), contentAlignment = Alignment.Center) { Ic("send", 20.dp, Color.Black) }
        }
    }
}
