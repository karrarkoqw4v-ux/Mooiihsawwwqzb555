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
    LaunchedEffect(searching) { if (searching) try { fr.requestFocus() } catch (_: Throwable) {} }
    val recent = (a.extra["recent"] ?: "").split(",").filter { it.isNotBlank() }
    fun setRecent(l: List<String>) { a.extra["recent"] = l.joinToString(","); Store.save() }
    fun open(id: String) { setRecent((listOf(id) + recent.filter { it != id }).take(8)); Store.go("profile", id) }
    if (searching) {
        SearchPanel { searching = false }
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

fun arK(n: Int): String = if (n >= 1000) arNum("%.1f".format(n / 1000.0).removeSuffix(".0")).replace(".", "٫") + " ألف" else arNum(n.toString())

