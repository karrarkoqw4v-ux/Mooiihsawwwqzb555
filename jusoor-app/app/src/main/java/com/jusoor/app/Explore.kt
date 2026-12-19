package com.jusoor.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
    var cat by remember { mutableIntStateOf(0) }
    val cats = listOf("الكل") + CATS
    val list = visiblePosts().filter { p -> (cat == 0 || p.cat == cats[cat]) && (q.isBlank() || p.caption.contains(q) || Store.nameOf(p.user).contains(q) || Store.handleOf(p.user).contains(q, true)) }
    val people = if (q.isBlank()) emptyList() else PEOPLE.filter { it.name.contains(q) || it.handle.contains(q, true) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) { Field(q, { q = it }, "بحث", "search") }
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(cats.size) { i -> Chip(cats[i], cat == i) { cat = i } } }
        Spacer(Modifier.height(10.dp))
        LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalItemSpacing = 8.dp) {
            if (people.isNotEmpty()) item(span = StaggeredGridItemSpan.FullLine) {
                Column { people.forEach { PersonRow(it) { Store.go("profile", it.id) } } }
            }
            items(list, key = { it.id }) { p ->
                val ph = if (p.ratio < 1.1f) 1f else minOf(p.ratio, 1.5f)
                Box(Modifier.fillMaxWidth().aspectRatio(1f / ph).clip(RoundedCornerShape(14.dp)).pressScale({ Store.go("post", p.id) }, 0.96f)) {
                    Photo(p.img, Modifier.fillMaxSize(), filter = postFilter(p.filter, p.bright, p.contrast, p.sat))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000)))))
                    Row(Modifier.align(Alignment.BottomStart).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Ic("hmm".let { "heart" }, 14.dp, Color.White, filled = true); T(fmtK(p.views), 12.sp, 700, Color.White)
                    }
                }
            }
            if (list.isEmpty() && people.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) { Empty("search", "ما لقينا نتائج", "جرّب كلمة ثانية") }
        }
    }
}

@Composable
fun ReelsScreen() {
    val a = Store.m()
    val items = remember { POSTS.filter { it.ratio >= 1.1f }.ifEmpty { POSTS } }
    val pager = rememberPagerState { items.size }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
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
                Photo(p.img, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value })
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xDD000000))))
                Box(Modifier.align(Alignment.Center)) { Ic("heart", 100.dp, Color.White, filled = true, modifier = Modifier.graphicsLayer { scaleX = heart.value; scaleY = heart.value; alpha = heart.value.coerceIn(0f, 1f) }) }
                CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Column(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(52.dp).pressScale({ Store.go("profile", p.user) }, 0.9f)) {
                        Avatar(Store.avatarOf(p.user), 48.dp, Modifier.border(2.dp, Color.White, CircleShape))
                        Box(Modifier.align(Alignment.BottomCenter).size(20.dp).clip(CircleShape).background(pal.acc), contentAlignment = Alignment.Center) { Ic("plus2", 12.dp, Color.White, sw = 3f) }
                    }
                    RAct("heart", arK(p.likes * 5 + if (liked) 1 else 0), if (liked) pal.red else Color.White, liked) { Store.toggleLike(p) }
                    RAct("comment", arNum("%,d".format(Store.commentsOf(p).size * 600 + 1220)), Color.White) { Store.go("post", p.id) }
                    RAct("refresh", arNum("%,d".format(p.views * 3)), Color.White) { UI.sharePost = p }
                    RAct("bookmark", arNum("%,d".format(p.views + 2000)), Color.White, a.saves[p.id] == true) { Store.toggleSave(p) }
                    IconBtn("more", { UI.optPost = p }, 26.dp, Color.White)
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).border(2.dp, Color.White, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) { Ic("vol", 18.dp, Color.White) }
                }
                }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 80.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Avatar(Store.avatarOf(p.user), 36.dp, Modifier.pressScale({ Store.go("profile", p.user) }))
                        T(Store.handleOf(p.user), 15.sp, 800, Color.White, lh = 1.2f); Badge()
                        val on = a.follows[p.user] == true
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).border(1.dp, Color.White, RoundedCornerShape(8.dp)).pressScale({ Store.toggleFollow(p.user) }, 0.92f).padding(horizontal = 12.dp, vertical = 4.dp)) { T(if (on) "تتابعه" else "متابعة", 13.sp, 700, Color.White, lh = 1.2f) }
                    }
                    Rich("", p.caption, maxLines = 3)
                    Row(Modifier.clip(CircleShape).background(Color(0x66000000)).padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic("vol", 14.dp, Color.White); T("${Store.handleOf(p.user)} • الصوت الأصلي", 12.sp, 500, Color.White, maxLines = 1, lh = 1.2f) }
                }
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(prog.value).height(2.dp).background(Color.White))
            }
        }
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Ic("vol", 26.dp, Color.White, modifier = Modifier.tap { Store.toast("الصوت مكتوم") })
                T("الريلز", 22.sp, 900, Color.White, Modifier.weight(1f), TextAlign.Center)
                Ic("camera", 26.dp, Color.White); Ic("search", 26.dp, Color.White, modifier = Modifier.tap { Store.tab("explore") })
            }
        }
    }
}

fun arK(n: Int): String = if (n >= 1000) arNum("%.1f".format(n / 1000.0)).replace(".", "٫") + " ألف" else arNum(n.toString())

@Composable
fun RAct(icon: String, label: String, tint: Color, filled: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressScale(onClick, 0.85f)) { Ic(icon, 30.dp, tint, filled); T(label, 12.sp, 600, Color.White, lh = 1.2f) }
}
