package com.jusoor.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen() {
    val a = Store.m()
    var q by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    val fr = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.activity.compose.BackHandler(searching) { searching = false; q = "" }
    LaunchedEffect(q) { if (Cloud.enabled && q.length >= 2) { delay(400); Cloud.searchUsers(q) } }
    LaunchedEffect(searching) { if (searching) try { fr.requestFocus() } catch (_: Throwable) {} }
    val recent = (a.extra["recent"] ?: "").split(",").filter { it.isNotBlank() }
    fun setRecent(l: List<String>) { a.extra["recent"] = l.joinToString(","); Store.save() }
    fun open(id: String) { setRecent((listOf(id) + recent.filter { it != id }).take(8)); Store.go("profile", id) }
    if (searching) {
        val people = PEOPLE.filter { q.isBlank() || it.name.contains(q) || it.handle.contains(q, true) }
        val posts = if (q.isBlank()) emptyList() else visiblePosts().filter { it.caption.contains(q) }.take(9)
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("arrowL", { searching = false; q = "" }, 26.dp)
                Box(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    if (q.isEmpty()) T("بحث", 20.sp, 500, pal.m, lh = 1.3f)
                    androidx.compose.foundation.text.BasicTextField(q, { q = it }, Modifier.fillMaxWidth().focusRequester(fr), singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 20.sp, color = pal.t), cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.t))
                }
                IconBtn("send", { Store.go("messages") }, 26.dp, Color(0xFF6C7BFF), true)
            }
            Divider()
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                if (q.isBlank() && recent.isNotEmpty()) {
                    item { Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { T("الأحدث", 19.sp, 800, modifier = Modifier.weight(1f)); Box(Modifier.pressScale({ setRecent(emptyList()) }, 0.95f).padding(6.dp)) { T("عرض الكل", 16.sp, 600, pal.t) } } }
                    items(recent, key = { "r$it" }) { id ->
                        val p = person(id)
                        SearchRow(p, { open(id) }) { setRecent(recent - id) }
                    }
                }
                item { T(if (q.isBlank()) "مزيد من الاقتراحات" else "الحسابات", 19.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) }
                items(people.filter { q.isNotBlank() || it.id !in recent }, key = { "p${it.id}" }) { p -> SearchRow(p, { open(p.id) }, null) }
                if (posts.isNotEmpty()) item { T("منشورات", 19.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) }
                items(posts, key = { "q${it.id}" }) { p -> Row(Modifier.fillMaxWidth().pressScale({ Store.go("post", p.id) }, 0.98f).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Photo(p.img, Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))); T(p.caption, 15.sp, 500, maxLines = 2, lh = 1.4f, modifier = Modifier.weight(1f)) } }
            }
        }
        return
    }
    val list = visiblePosts()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(pal.s1).pressScale({ searching = true }, 0.99f).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Ic("search", 22.dp, pal.m); T("بحث", 17.sp, 400, pal.m, lh = 1.3f)
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(list.size, key = { list[it].id }) { i ->
                val p = list[i]
                Box(Modifier.aspectRatio(1f).pressScale({ Store.go("post", p.id) }, 0.96f)) {
                    Photo(p.img, Modifier.fillMaxSize(), filter = postFilter(p.filter, p.bright, p.contrast, p.sat))
                    if (mediaList(p.img).size > 1) Ic("grid", 18.dp, Color.White, filled = true, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                    else if (i % 4 == 1) Ic("reel", 20.dp, Color.White, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                }
            }
        }
    }
}

@Composable
private fun SearchRow(p: Person, onClick: () -> Unit, onX: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().pressScale(onClick, 0.985f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Avatar(p.av, 58.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(p.name, 17.sp, 700, maxLines = 1, lh = 1.3f, modifier = Modifier.weight(1f, false)); if (p.verified) Badge() }
            T(p.handle, 15.sp, 400, pal.m, maxLines = 1, lh = 1.3f)
        }
        if (onX != null) Box(Modifier.size(40.dp).pressScale(onX, 0.85f), contentAlignment = Alignment.Center) { Ic("x", 20.dp, pal.m) }
    }
}

@Composable
fun ReelsScreen() {
    val a = Store.m()
    val mineR = a.posts.filter { it.cat == "ريلز" }
    val items = remember(mineR.size, POSTS.size) { mineR + POSTS.filter { it.cat == "ريلز" } }
    val pager = rememberPagerState { items.size }
    LaunchedEffect(pager.currentPage, items.size) { items.getOrNull(pager.currentPage)?.let { if (it !in a.posts) Cloud.viewPost(it.id) } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (items.isEmpty()) Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Ic("ig_reel", 56.dp, Color(0x99FFFFFF), sw = 2.2f); T("لا يوجد ريلز", 19.sp, 700, Color.White, Modifier.padding(top = 12.dp), lh = 1.3f); T("انشر أول ريلز أو تابع ناس ينشرون", 14.sp, 400, Color(0xAAFFFFFF), lh = 1.4f) }
        VerticalPager(pager, Modifier.fillMaxSize()) { i ->
            val p = items[i]
            val liked = a.likes[p.id] == true
            val scope = rememberCoroutineScope()
            val heart = remember { Animatable(0f) }
            val zoom = remember { Animatable(1.0f) }
            val prog = remember { Animatable(0f) }
            LaunchedEffect(pager.currentPage == i) { if (pager.currentPage == i) { prog.snapTo(0f); zoom.animateTo(1.12f, tween(9000, easing = LinearEasing)) } else zoom.snapTo(1f) }
            LaunchedEffect(pager.currentPage == i) { if (pager.currentPage == i) prog.animateTo(1f, tween(9000, easing = LinearEasing)) }
            Box(Modifier.fillMaxSize().pointerInput(p.id) {
                detectTapGestures(onDoubleTap = { if (a.likes[p.id] != true) Store.toggleLike(p); scope.launch { heart.snapTo(0f); heart.animateTo(1.1f, spring(Spring.DampingRatioMediumBouncy)); delay(350); heart.animateTo(0f, tween(180)) } })
            }) {
                val ml = remember(p.id) { mediaList(p.img) }
                var mi by remember(p.id) { mutableIntStateOf(0) }
                LaunchedEffect(pager.currentPage == i, ml.size) { if (ml.size > 1 && pager.currentPage == i) while (true) { delay(3500); mi = (mi + 1) % ml.size } }
                val fls = remember(p.id) { (a.extra["fl_${p.id}"] ?: "").split(",").map { it.toIntOrNull() ?: 0 } }
                val ovs = remember(p.id) { (a.extra["ov_${p.id}"] ?: "").split("\u0003").map { decOv(it) } }
                val fi = fls.getOrNull(mi) ?: p.filter
                if (ml.isNotEmpty()) Photo(ml[mi.coerceAtMost(ml.lastIndex)], Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }, filter = postFilter(fi, p.bright, p.contrast, p.sat))
                ovs.getOrNull(mi)?.let { if (it.isNotEmpty()) OvLayer(it, false) }
                if (ml.size > 1) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 58.dp).fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { ml.indices.forEach { k -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(if (k == mi) Color.White else Color(0x66FFFFFF))) } }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xDD000000))))
                Box(Modifier.align(Alignment.Center)) { Ic("heart", 100.dp, Color.White, filled = true, modifier = Modifier.graphicsLayer { scaleX = heart.value; scaleY = heart.value; alpha = heart.value.coerceIn(0f, 1f) }) }
                CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Column(Modifier.align(Alignment.BottomEnd).padding(start = 8.dp, bottom = 18.dp).width(52.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RAct("heart", arK(p.likes + if (liked) 1 else 0), if (liked) pal.red else Color.White, liked) { Store.toggleLike(p) }
                    RAct("comment", arNum(Store.commentsOf(p).size.toString()), Color.White) { UI.commentPost = p }
                    RAct("send", "", Color.White) { UI.sharePost = p }
                    RAct("bookmark", "", Color.White, a.saves[p.id] == true) { Store.toggleSave(p) }
                    IconBtn("menu", { UI.optPost = p }, 22.dp, Color.White)
                }
                }
                Column(Modifier.align(Alignment.BottomEnd).fillMaxWidth().padding(start = 14.dp, end = 80.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Brush.sweepGradient(listOf(Color(0xFFF59E0B), Color(0xFFDD2A7B), Color(0xFF8A3FF0), Color(0xFFF59E0B)))).padding(2.5.dp).pressScale({ Store.go("profile", p.user) })) { Avatar(Store.avatarOf(p.user), 31.dp) }
                        T(Store.handleOf(p.user), 14.sp, 800, Color.White, lh = 1.2f, maxLines = 1, modifier = Modifier.weight(1f, false, ).widthIn(max = 150.dp)); Badge()
                        val on = a.follows[p.user] == true
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).border(1.2.dp, Color.White, RoundedCornerShape(10.dp)).pressScale({ Store.toggleFollow(p.user) }, 0.92f).widthIn(min = 70.dp).padding(horizontal = 12.dp, vertical = 5.dp), contentAlignment = Alignment.Center) { T(if (on) "تتابعه" else "متابعة", 12.5.sp, 700, Color.White, lh = 1.2f, maxLines = 1, align = TextAlign.Center) }
                    }
                    Rich("", p.caption, maxLines = 2)
                }
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(prog.value).height(2.dp).background(Color.White))
            }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("plus", { UI.createMenu = true }, 24.dp, Color.White)
            Spacer(Modifier.width(8.dp))
            T("ريلز", 17.sp, 800, Color.White, Modifier.padding(horizontal = 12.dp), lh = 1.3f)
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                T("الأصدقاء", 17.sp, 600, Color(0xCCFFFFFF), lh = 1.3f)
            }
        }
    }
}

fun arK(n: Int): String = if (n >= 1000) arNum("%.1f".format(n / 1000.0).removeSuffix(".0")).replace(".", "٫") + " ألف" else arNum(n.toString())

@Composable
fun RAct(icon: String, label: String, tint: Color, filled: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressScale(onClick, 0.85f)) { Ic(icon, 24.dp, tint, filled); T(label, 11.sp, 600, Color.White, lh = 1.2f) }
}
