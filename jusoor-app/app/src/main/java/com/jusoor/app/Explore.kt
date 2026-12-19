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
            LaunchedEffect(pager.currentPage == i) { if (pager.currentPage == i) zoom.animateTo(1.12f, tween(9000, easing = LinearEasing)) else zoom.snapTo(1f) }
            Box(Modifier.fillMaxSize().pointerInput(p.id) {
                detectTapGestures(onDoubleTap = { if (a.likes[p.id] != true) Store.toggleLike(p); scope.launch { heart.snapTo(0f); heart.animateTo(1.1f, spring(Spring.DampingRatioMediumBouncy)); delay(350); heart.animateTo(0f, tween(180)) } })
            }) {
                Photo(p.img, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value })
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xDD000000))))
                Box(Modifier.align(Alignment.Center)) { Ic("heart", 100.dp, Color.White, filled = true, modifier = Modifier.graphicsLayer { scaleX = heart.value; scaleY = heart.value; alpha = heart.value.coerceIn(0f, 1f) }) }
                Column(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { IconBtn("heart", { Store.toggleLike(p) }, 32.dp, if (liked) pal.red else Color.White, liked); T(fmtK(p.likes + if (liked) 1 else 0), 12.sp, 700, Color.White) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { IconBtn("comment", { Store.go("post", p.id) }, 30.dp, Color.White); T("${Store.commentsOf(p).size}", 12.sp, 700, Color.White) }
                    IconBtn("send", { UI.sharePost = p }, 30.dp, Color.White)
                    IconBtn("bookmark", { Store.toggleSave(p) }, 30.dp, Color.White, a.saves[p.id] == true)
                    IconBtn("more", { UI.optPost = p }, 28.dp, Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 84.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.pressScale({ if (p.user != "me") Store.go("profile", p.user) })) {
                        Avatar(Store.avatarOf(p.user), 38.dp); T(Store.nameOf(p.user), 15.sp, 800, Color.White)
                    }
                    T(p.caption, 14.sp, 400, Color.White, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic("vol", 16.dp, Color.White); T("الصوت الأصلي • ${Store.nameOf(p.user)}", 12.sp, 500, Color(0xDDFFFFFF)) }
                }
            }
        }
        Row(Modifier.statusBarsPadding().padding(16.dp)) { T("ريلز", 24.sp, 900, Color.White, Modifier.weight(1f)); Ic("camera", 26.dp, Color.White) }
    }
}
