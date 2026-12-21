package com.jusoor.app

import android.view.Gravity
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object ReelAudio { var muted by mutableStateOf(false) }

/** مشغّل فيديو حقيقي بملء الشاشة (crop) مع تكرار وكتم وتقدّم */
@Composable
fun ReelVideo(path: String, active: Boolean, paused: Boolean, modifier: Modifier = Modifier, onProgress: (Float) -> Unit = {}) {
    val vv = remember { arrayOfNulls<VideoView>(1) }
    val mpr = remember { arrayOfNulls<android.media.MediaPlayer>(1) }
    val prepared = remember { mutableStateOf(false) }
    val failed = remember { mutableStateOf(false) }
    val act by rememberUpdatedState(active); val pz by rememberUpdatedState(paused); val mt = ReelAudio.muted
    fun sync() {
        val v = vv[0] ?: return
        if (!prepared.value) return
        try { mpr[0]?.setVolume(if (ReelAudio.muted) 0f else 1f, if (ReelAudio.muted) 0f else 1f) } catch (_: Throwable) {}
        if (act && !pz) { if (!v.isPlaying) v.start() } else { if (v.isPlaying) v.pause(); if (!act) v.seekTo(0) }
    }
    AndroidView({ c ->
        val fl = FrameLayout(c)
        val v = VideoView(c); vv[0] = v
        fl.addView(v, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        v.setVideoPath(path)
        v.setOnErrorListener { _, _, _ -> failed.value = true; true }
        v.setOnPreparedListener { mp ->
            mpr[0] = mp; mp.isLooping = true; prepared.value = true
            val vw = mp.videoWidth.toFloat(); val vh = mp.videoHeight.toFloat()
            fl.post {
                val pw = fl.width.toFloat(); val ph = fl.height.toFloat()
                if (vw > 0 && vh > 0 && pw > 0 && ph > 0) {
                    val ar = vw / vh; val fw = minOf(pw, ph * ar); val fh = minOf(ph, pw / ar)
                    val s = maxOf(pw / fw, ph / fh); v.scaleX = s; v.scaleY = s
                }
                sync()
            }
        }
        fl
    }, modifier, update = { sync() })
    if (failed.value) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("تعذّر تشغيل الفيديو", 14.sp, 600, Color(0xB3FFFFFF)) }
    LaunchedEffect(active, paused, mt, prepared.value) { sync() }
    LaunchedEffect(active) { while (active) { delay(120); val v = vv[0]; if (v != null && prepared.value && v.duration > 0) onProgress(v.currentPosition / v.duration.toFloat()) } }
    DisposableEffect(Unit) { onDispose { try { vv[0]?.stopPlayback() } catch (_: Throwable) {}; vv[0] = null; mpr[0] = null } }
}

@Composable
private fun RailBtn(icon: String, label: String, tint: Color = Color.White, filled: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.pressScale(onClick, 0.82f).widthIn(min = 48.dp)) {
        Ic(icon, 31.dp, tint, filled)
        if (label.isNotEmpty()) T(label, 13.sp, 700, Color.White, lh = 1.1f, tr = false)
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
        if (items.isEmpty()) Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Ic("ig_reel", 56.dp, Color(0x99FFFFFF), sw = 2.2f); T("لا يوجد ريلز", 19.sp, 700, Color.White, Modifier.padding(top = 12.dp), lh = 1.3f)
            T("انشر أول ريلز وسيظهر هنا", 14.sp, 400, Color(0x99FFFFFF), Modifier.padding(top = 6.dp)) }
        VerticalPager(pager, Modifier.fillMaxSize()) { i ->
            val p = items[i]
            val active = pager.currentPage == i
            val liked = a.likes[p.id] == true
            val scope = rememberCoroutineScope()
            val heart = remember { Animatable(0f) }
            val ml = remember(p.id) { mediaList(p.img) }
            var mi by remember(p.id) { mutableIntStateOf(0) }
            val cur = ml.getOrNull(mi.coerceAtMost((ml.size - 1).coerceAtLeast(0))) ?: ""
            val isVid = cur.startsWith("v:")
            var paused by remember(p.id) { mutableStateOf(false) }
            var vprog by remember(p.id) { mutableFloatStateOf(0f) }
            var expand by remember(p.id) { mutableStateOf(false) }
            val zoom = remember { Animatable(1.0f) }
            val prog = remember { Animatable(0f) }
            LaunchedEffect(active) { paused = false; if (!active) { vprog = 0f } }
            LaunchedEffect(active, isVid) { if (active && !isVid) { prog.snapTo(0f); zoom.snapTo(1f); zoom.animateTo(1.1f, tween(9000, easing = LinearEasing)) } else zoom.snapTo(1f) }
            LaunchedEffect(active, isVid) { if (active && !isVid) { prog.snapTo(0f); prog.animateTo(1f, tween(9000, easing = LinearEasing)) } }
            LaunchedEffect(active, ml.size) { if (ml.size > 1 && active && !isVid) while (true) { delay(3500); mi = (mi + 1) % ml.size } }
            val ph = person(p.user)
            Box(Modifier.fillMaxSize().pointerInput(p.id) {
                detectTapGestures(
                    onTap = { if (isVid) paused = !paused },
                    onDoubleTap = { if (a.likes[p.id] != true) Store.toggleLike(p); scope.launch { heart.snapTo(0f); heart.animateTo(1.1f, spring(Spring.DampingRatioMediumBouncy)); delay(350); heart.animateTo(0f, tween(180)) } })
            }) {
                val fls = remember(p.id) { (a.extra["fl_${p.id}"] ?: "").split(",").map { it.toIntOrNull() ?: 0 } }
                val ovs = remember(p.id) { (a.extra["ov_${p.id}"] ?: "").split("\u0003").map { decOv(it) } }
                val fi = fls.getOrNull(mi) ?: p.filter
                if (isVid) ReelVideo(cur.removePrefix("v:"), active, paused, Modifier.fillMaxSize()) { vprog = it }
                else if (ml.isNotEmpty()) Photo(cur, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }, filter = postFilter(fi, p.bright, p.contrast, p.sat))
                ovs.getOrNull(mi)?.let { if (it.isNotEmpty()) OvLayer(it, false) }
                if (ml.size > 1) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 58.dp).fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ml.indices.forEach { k -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(if (k == mi) Color.White else Color(0x66FFFFFF))) } }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x66000000), 0.2f to Color.Transparent, 0.62f to Color.Transparent, 1f to Color(0xE6000000))))
                Box(Modifier.align(Alignment.Center)) { Ic("heart", 110.dp, Color.White, filled = true, modifier = Modifier.graphicsLayer { scaleX = heart.value; scaleY = heart.value; alpha = heart.value.coerceIn(0f, 1f) }) }
                if (isVid && paused) Box(Modifier.align(Alignment.Center).size(76.dp).clip(CircleShape).background(Color(0x80000000)), contentAlignment = Alignment.Center) { Ic("play", 36.dp, Color.White, filled = true) }

                // العمود الجانبي (أيقونات كبيرة مع الأعداد مثل إنستغرام)
                CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Column(Modifier.align(Alignment.BottomEnd).padding(start = 12.dp, bottom = 26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        RailBtn("heart", arK(p.likes + if (liked) 1 else 0), if (liked) pal.red else Color.White, liked) { Store.toggleLike(p) }
                        RailBtn("comment", arK(Store.commentsOf(p).size)) { UI.commentPost = p }
                        RailBtn("send", "") { UI.sharePost = p }
                        RailBtn("bookmark", "", filled = a.saves[p.id] == true) { Store.toggleSave(p) }
                        RailBtn("more", "") { UI.optPost = p }
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).border(2.dp, Color.White, RoundedCornerShape(9.dp)).pressScale({ Store.go("profile", p.user) }, 0.9f)) { Avatar(Store.avatarOf(p.user), 32.dp) }
                    }
                }
                // معلومات الريلز (أسفل اليمين بالـRTL)
                Column(Modifier.align(Alignment.BottomEnd).fillMaxWidth().padding(start = 14.dp, end = 84.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(40.dp).clip(CircleShape).border(1.5.dp, Color.White, CircleShape).padding(2.dp).pressScale({ if (p.user == "me") Store.tab("profile") else Store.go("profile", p.user) })) { Avatar(Store.avatarOf(p.user), 36.dp) }
                        T(Store.handleOf(p.user), 15.sp, 800, Color.White, lh = 1.2f, maxLines = 1, modifier = Modifier.weight(1f, false).widthIn(max = 150.dp), tr = false)
                        if (ph.verified) Badge()
                        if (p.user != "me") {
                            val on = a.follows[p.user] == true
                            Box(Modifier.clip(RoundedCornerShape(10.dp)).border(1.3.dp, Color.White, RoundedCornerShape(10.dp)).background(if (on) Color(0x33FFFFFF) else Color.Transparent).pressScale({ Store.toggleFollow(p.user) }, 0.92f).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                T(if (on) "تتابعه" else "متابعة", 13.sp, 700, Color.White, lh = 1.2f) }
                        }
                    }
                    if (p.caption.isNotBlank()) Box(Modifier.tap { expand = !expand }) { Rich("", p.caption, maxLines = if (expand) 8 else 2) }
                    Row(Modifier.clip(CircleShape).background(Color(0x33FFFFFF)).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Ic("music", 14.dp, Color.White); T("الصوت الأصلي · " + Store.handleOf(p.user), 12.5.sp, 600, Color.White, lh = 1.2f, maxLines = 1, tr = false)
                    }
                }
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x40FFFFFF)))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(if (isVid) vprog.coerceIn(0f, 1f) else prog.value).height(3.dp).background(Color.White))
            }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("plus", { UI.createMenu = true }, 26.dp, Color.White)
            Spacer(Modifier.weight(1f))
            T("ريلز", 18.sp, 800, Color.White, Modifier.padding(horizontal = 12.dp), lh = 1.3f)
            T("الأصدقاء", 18.sp, 600, Color(0xB3FFFFFF), Modifier.padding(horizontal = 12.dp), lh = 1.3f)
            Spacer(Modifier.weight(1f))
            IconBtn("vol", { ReelAudio.muted = !ReelAudio.muted }, 24.dp, if (ReelAudio.muted) Color(0x66FFFFFF) else Color.White)
        }
    }
}
