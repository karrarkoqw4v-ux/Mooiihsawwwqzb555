package com.tawasol.app

import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Tab(val icon: ImageVector, val label: String, val active: ImageVector)

private val Tabs = listOf(
    Tab(Ic.Home, "الرئيسية", Ic.Home),
    Tab(Ic.Search, "بحث", Ic.Search),
    Tab(Ic.Mail, "الرسائل", Ic.Mail),
    Tab(Ic.Bell, "الإشعارات", Ic.Bell),
    Tab(Ic.User, "حسابي", Ic.User),
)

private val Covers = listOf(
    listOf(Color(0xFF6A8BFF), Color(0xFFC46AFF), Color(0xFFFF6A88)),
    listOf(Color(0xFF06222B), Color(0xFF0E6B6B), Color(0xFF5FD3B0)),
    listOf(Color(0xFFFF9A6A), Color(0xFFFF6A88), Color(0xFFC46AFF)),
    listOf(Color(0xFF1B2A6B), Color(0xFF6A3FB5), Color(0xFFFFB36A)),
)

private sealed interface Overlay {
    data object Settings : Overlay
    data class Other(val username: String) : Overlay
}

@Composable
fun HomeScreen(user: User, onLogout: () -> Unit, onLightBars: (Boolean) -> Unit = {}) {
    var tab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    val darkHome = tab == 0 && overlay == null
    SideEffect { onLightBars(!darkHome) }
    BackHandler(enabled = overlay != null) { overlay = null }

    Box(Modifier.fillMaxSize()) {
        if (darkHome) VideoBackdrop() else LightBackground()
        when (val o = overlay) {
            is Overlay.Settings -> SettingsPage(user, onBack = { overlay = null }, onLogout = onLogout)
            is Overlay.Other -> OtherProfile(user, o.username, onBack = { overlay = null })
            null -> when (tab) {
                0 -> ReelsTab(user)
                1 -> SearchTab(user) { overlay = Overlay.Other(it) }
                2 -> MessagesTab()
                3 -> NotificationsTab()
                else -> ProfileTab(user, onSettings = { overlay = Overlay.Settings })
            }
        }
        if (overlay !is Overlay.Settings) Dock(tab, transparent = darkHome, Modifier.align(Alignment.BottomCenter)) { tab = it; overlay = null }
    }
}

// ───────── الشريط السفلي ─────────

@Composable
private fun Dock(selected: Int, transparent: Boolean, modifier: Modifier, onSelect: (Int) -> Unit) {
    if (transparent) {
        Row(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp).padding(top = 6.dp, bottom = 6.dp)) {
            Tabs.forEachIndexed { i, t ->
                val on = i == selected
                Column(Modifier.weight(1f).pressable { onSelect(i) }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (on) t.active else t.icon, t.label, tint = if (on) Color.White else Color(0xB3FFFFFF), modifier = Modifier.size(26.dp))
                    Text(t.label, color = if (on) Color.White else Color(0xB3FFFFFF), fontFamily = Plex, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
    } else {
        Box(modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 18.dp)) {
            Row(Modifier.fillMaxWidth().height(66.dp).glassClear(RoundedCornerShape(33.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Tabs.forEachIndexed { i, t ->
                    val on = i == selected
                    val w by animateFloatAsState(if (on) 2.3f else 1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow), label = "w")
                    Row(
                        Modifier.weight(w).fillMaxHeight().clip(RoundedCornerShape(28.dp)).then(if (on) Modifier.primaryFill(RoundedCornerShape(28.dp)) else Modifier).pressable { onSelect(i) },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(if (on) t.active else t.icon, t.label, tint = if (on) Color.White else Color(0xFF1C1C1E), modifier = Modifier.size(27.dp))
                        if (on) Text(t.label, color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

// ───────── الرئيسية (فيديوهات) ─────────

@Composable
private fun VideoBackdrop() {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF14142A), Color(0xFF0B0B10)))))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReelsTab(me: User) {
    val ctx = LocalContext.current
    var videos by remember { mutableStateOf(UserStore.videos(ctx)) }
    var liked by remember { mutableStateOf(UserStore.likedVideos(ctx)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            UserStore.addVideo(ctx, uri.toString()); videos = UserStore.videos(ctx)
        }
    }
    if (videos.isEmpty()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            ReelsTop()
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Ic.Play, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(56.dp))
                Text("لا توجد فيديوهات بعد", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 19.sp, modifier = Modifier.padding(top = 12.dp))
                Text("انشر أول فيديو من جهازك وسيظهر هنا،\nوتقلّب بين الفيديوهات بالسحب لأعلى", color = Color(0xB3FFFFFF), fontFamily = Plex, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                Box(Modifier.padding(top = 22.dp).height(52.dp).pressable { picker.launch(arrayOf("video/*")) }.primaryFill(RoundedCornerShape(26.dp)).padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
                    Text("نشر فيديو من الجهاز", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                }
            }
            Spacer(Modifier.height(90.dp))
        }
        return
    }
    val pager = rememberPagerState(pageCount = { videos.size })
    Box(Modifier.fillMaxSize()) {
        VerticalPager(pager, Modifier.fillMaxSize()) { page ->
            val uri = videos[page]
            val active = pager.currentPage == page
            var paused by remember { mutableStateOf(false) }
            var view by remember { mutableStateOf<VideoView?>(null) }
            LaunchedEffect(active, paused, view) { view?.let { if (active && !paused) it.start() else it.pause() } }
            Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { paused = !paused }) {
                AndroidView(factory = { c -> VideoView(c).also { v ->
                    v.setVideoURI(Uri.parse(uri)); v.setOnPreparedListener { it.isLooping = true; it.setVolume(1f, 1f) }; view = v
                } }, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x99000000), 0.22f to Color.Transparent, 0.5f to Color.Transparent, 1f to Color(0xCC000000))))
                if (paused) Box(Modifier.align(Alignment.Center).size(78.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) { Icon(Ic.Play, null, tint = Color.White, modifier = Modifier.size(38.dp)) }
                Column(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 120.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Avatar(me.username, 50, 21)
                    Column(Modifier.pressable { UserStore.toggleLike(ctx, uri); liked = UserStore.likedVideos(ctx) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Ic.Heart, null, tint = if (uri in liked) Color(0xFFFF3B5C) else Color.White, modifier = Modifier.size(32.dp))
                        Text(if (uri in liked) "1" else "0", color = Color.White, fontFamily = Plex, fontSize = 13.sp)
                    }
                    Icon(Ic.Share, null, tint = Color.White, modifier = Modifier.size(32.dp).pressable {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("video/*").putExtra(Intent.EXTRA_STREAM, Uri.parse(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    })
                }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 118.dp, end = 90.dp)) {
                    Text("@${me.username}", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
            }
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding()) { ReelsTop(onAdd = { picker.launch(arrayOf("video/*")) }) }
    }
}

@Composable
private fun ReelsTop(onAdd: (() -> Unit)? = null) {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            Text("لك", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp))
            Text("متابَعون", color = Color(0xA6FFFFFF), fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp))
        }
        if (onAdd != null) Box(Modifier.align(Alignment.CenterStart).padding(start = 16.dp).size(40.dp).pressable(onClick = onAdd).glass(CircleShape, true), contentAlignment = Alignment.Center) {
            Icon(Ic.Plus, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

// ───────── عناصر مشتركة ─────────

@Composable
private fun Avatar(name: String, size: Int, font: Int, brush: Brush = C.PrimaryBrush) =
    Box(Modifier.size(size.dp).clip(CircleShape).background(brush), contentAlignment = Alignment.Center) {
        Text(name.take(1), color = Color.White, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = font.sp)
    }

@Composable
private fun Circle(onClick: () -> Unit, content: @Composable () -> Unit) =
    Box(Modifier.size(44.dp).pressable(onClick = onClick).glass(CircleShape, dark = false), contentAlignment = Alignment.Center) { content() }

@Composable
private fun Title(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = Color(0xFF111111), modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, sub: String, top: Int = 90) {
    Column(Modifier.fillMaxWidth().padding(top = top.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFF3A3A3C), modifier = Modifier.size(46.dp))
        Text(title, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = Color(0xFF333333), modifier = Modifier.padding(top = 12.dp))
        Text(sub, fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF777777), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Soon(title: String, text: String, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = { TextButton(onDismiss) { Text("حسناً", fontFamily = Plex) } },
    title = { Text(title, fontFamily = Plex) },
    text = { Text(text, fontFamily = Plex) },
)

private const val NEEDS_SERVER = "هذه الميزة تحتاج سيرفر لربط المستخدمين ببعض، وهو غير مفعّل في هذه النسخة."

// ───────── البحث (حقيقي: يبحث في حسابات هذا الجهاز) ─────────

@Composable
private fun SearchTab(me: User, open: (String) -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var recents by remember { mutableStateOf(UserStore.recents(ctx)) }
    val results = remember(q) { UserStore.search(ctx, q, me.email) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Title("بحث")
        Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(48.dp).glass(RoundedCornerShape(24.dp), dark = false).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.Search, null, tint = Color(0xFF8A8A90), modifier = Modifier.size(20.dp))
            Box(Modifier.weight(1f).padding(start = 10.dp)) {
                if (q.isEmpty()) Text("ابحث عن أشخاص", fontFamily = Plex, fontSize = 16.sp, color = Color(0xFF8A8A90))
                BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Color(0xFF111111)), cursorBrush = SolidColor(C.Blue), modifier = Modifier.fillMaxWidth())
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("الكل", "فيديوهات", "أشخاص", "وسوم", "أصوات").forEachIndexed { i, t ->
                Box(Modifier.height(36.dp).then(if (i == 0) Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF111111)) else Modifier.glass(RoundedCornerShape(18.dp), false)).padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
                    Text(t, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = if (i == 0) Color.White else Color(0xFF111111))
                }
            }
        }
        if (q.isBlank()) {
            Row(Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("عمليات البحث الأخيرة", fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = Color(0xFF111111), modifier = Modifier.weight(1f))
                if (recents.isNotEmpty()) Text("مسح", color = C.Link, fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.pressable { UserStore.clearRecents(ctx); recents = emptyList() })
            }
            if (recents.isEmpty()) EmptyState(Ic.Clock, "لا توجد عمليات بحث بعد", "ستظهر هنا عمليات بحثك", top = 30)
            else recents.forEach { r -> PersonRow(r) { open(r) } }
            Row(Modifier.fillMaxWidth().padding(top = 28.dp), verticalAlignment = Alignment.CenterVertically) { Text("رائج الآن", fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = Color(0xFF111111), modifier = Modifier.weight(1f)); Icon(Ic.Trend, null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp)) }
            Text("المحتوى الرائج يظهر هنا عند وجود فيديوهات منشورة", fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF777777), modifier = Modifier.padding(top = 10.dp))
        } else if (results.isEmpty()) {
            EmptyState(Ic.Search, "لا توجد نتائج لـ «${q.trim()}»", "جرّب كلمة أخرى أو تحقق من الإملاء", top = 70)
        } else {
            Column(Modifier.padding(top = 14.dp).verticalScroll(rememberScrollState())) {
                results.forEach { r -> PersonRow(r) { UserStore.addRecent(ctx, r); recents = UserStore.recents(ctx); open(r) } }
            }
        }
    }
}

@Composable
private fun PersonRow(name: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(name, 48, 20)
        Column(Modifier.padding(start = 14.dp)) {
            Text(name, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Color(0xFF111111))
            Text("@$name", fontFamily = Plex, fontSize = 14.sp, color = Color(0xFF777777))
        }
    }
}

// ───────── الرسائل والإشعارات ─────────

@Composable
private fun MessagesTab() {
    var info by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Title("الرسائل") { Circle({ info = true }) { Icon(Ic.Edit, null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp)) } }
        Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(48.dp).glass(RoundedCornerShape(24.dp), dark = false).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.Search, null, tint = Color(0xFF8A8A90), modifier = Modifier.size(20.dp))
            Text("بحث", fontFamily = Plex, fontSize = 16.sp, color = Color(0xFF8A8A90), modifier = Modifier.padding(start = 10.dp))
        }
        EmptyState(Ic.Mail, "لا توجد رسائل بعد", "ابدأ محادثة مع أحد أصدقائك", top = 110)
    }
    if (info) Soon("المحادثات غير مفعّلة", NEEDS_SERVER) { info = false }
}

@Composable
private fun NotificationsTab() {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Title("الإشعارات")
        EmptyState(Ic.Bell, "لا توجد إشعارات", "ستظهر هنا إشعاراتك الجديدة", top = 130)
    }
}

// ───────── ملفي الشخصي ─────────

@Composable
private fun Cover(index: Int, height: Int) {
    val c = Covers[index % Covers.size]
    Box(Modifier.fillMaxWidth().height(height.dp).background(Brush.linearGradient(c))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xFFECE7DF))))
    }
}

@Composable
private fun Stat(n: Int, label: String, mod: Modifier = Modifier) = Column(mod, horizontalAlignment = Alignment.CenterHorizontally) {
    Text("$n", fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Color(0xFF111111))
    Text(label, fontFamily = Plex, fontSize = 13.sp, color = Color(0xFF555555))
}

@Composable
private fun ProfileHeader(name: String, followers: Int, following: Int, cover: Int, avatarBrush: Brush) {
    Box(Modifier.fillMaxWidth().height(300.dp)) {
        Cover(cover, 230)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 166.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(92.dp).clip(CircleShape).background(Color(0xFFF4F1EC)).padding(4.dp)) { Avatar(name, 84, 36, avatarBrush) }
            Row(Modifier.weight(1f).padding(top = 34.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat(0, "منشورات", Modifier.weight(1f)); Stat(followers, "متابعون", Modifier.weight(1f)); Stat(following, "يتابع", Modifier.weight(1f))
            }
        }
    }
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(name, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Color(0xFF111111))
        Text("@$name", fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF555555))
    }
}

@Composable
private fun PostsTabs() {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        listOf(Ic.Grid to true, Ic.Play to false, Ic.Image to false).forEach { (ic, on) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(46.dp), contentAlignment = Alignment.Center) { Icon(ic, null, tint = if (on) Color(0xFF111111) else Color(0xFF8A8A90), modifier = Modifier.size(24.dp)) }
                Box(Modifier.fillMaxWidth().height(2.dp).background(if (on) Color(0xFF111111) else Color.Transparent))
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1A000000)))
}

@Composable
private fun ProfileTab(me: User, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    var cover by remember { mutableIntStateOf(UserStore.coverIndex(ctx, me.email)) }
    var bio by remember { mutableStateOf(UserStore.bio(ctx, me.email)) }
    var dlg by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    val share = {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "@${me.username} على تواصل")
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box {
                Column { ProfileHeader(me.username, UserStore.followersOf(ctx, me.username), UserStore.following(ctx, me.email).size, cover, C.PrimaryBrush) }
                Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 70.dp).height(32.dp).pressable { UserStore.nextCover(ctx, me.email, Covers.size); cover = UserStore.coverIndex(ctx, me.email) }
                    .clip(RoundedCornerShape(16.dp)).background(Color(0x40000000)).border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ic.Image, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(" إضافة خلفية", color = Color.White, fontFamily = Plex, fontSize = 14.sp)
                }
            }
            Text(if (bio.isEmpty()) "أضف نبذة عنك" else bio, fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF777777), modifier = Modifier.padding(horizontal = 20.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(44.dp).pressable { draft = bio; dlg = "bio" }.primaryFill(RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    Text("تعديل الملف الشخصي", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                }
                Box(Modifier.weight(1f).height(44.dp).pressable { share() }.glass(RoundedCornerShape(22.dp), dark = false), contentAlignment = Alignment.Center) {
                    Text("مشاركة الملف", color = Color(0xFF111111), fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                }
            }
            Column(Modifier.padding(start = 20.dp, top = 18.dp).pressable { dlg = "story" }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(62.dp).clip(CircleShape).background(Color.White).border(2.dp, Color(0x2A000000), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Ic.Plus, null, tint = C.Blue, modifier = Modifier.size(26.dp))
                }
                Text("جديد", fontFamily = Plex, fontSize = 13.sp, color = Color(0xFF555555), modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(14.dp))
            PostsTabs()
            Box(Modifier.padding(horizontal = 20.dp)) { EmptyState(Ic.Camera, "لا توجد منشورات بعد", "ستظهر منشوراتك هنا", top = 40) }
            Spacer(Modifier.height(120.dp))
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Circle({ share() }) { Icon(Ic.Share, null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp)) }
            Circle(onSettings) { Icon(Ic.Sliders, null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp)) }
        }
    }
    if (dlg == "story") Soon("القصص غير مفعّلة", "نشر القصص ومشاهدتها يحتاج سيرفر، وهو غير مفعّل في هذه النسخة.") { dlg = null }
    if (dlg == "bio") AlertDialog(
        onDismissRequest = { dlg = null },
        confirmButton = { TextButton({ UserStore.setBio(ctx, me.email, draft); bio = UserStore.bio(ctx, me.email); dlg = null }) { Text("حفظ", fontFamily = Plex) } },
        dismissButton = { TextButton({ dlg = null }) { Text("إلغاء", fontFamily = Plex) } },
        title = { Text("تعديل النبذة", fontFamily = Plex) },
        text = { BasicTextField(draft, { draft = it }, textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Color(0xFF111111)), cursorBrush = SolidColor(C.Blue),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x14000000)).padding(14.dp)) },
    )
}

// ───────── ملف شخص آخر ─────────

@Composable
private fun OtherProfile(me: User, name: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var follows by remember { mutableStateOf(UserStore.isFollowing(ctx, me.email, name)) }
    var info by remember { mutableStateOf(false) }
    val brush = Brush.verticalGradient(listOf(Color(0xFFFFB36A), Color(0xFFFF6A88)))
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ProfileHeader(name, UserStore.followersOf(ctx, name), UserStore.following(ctx, name).size, 2, brush)
            Text("لا توجد نبذة", fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF777777), modifier = Modifier.padding(horizontal = 20.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(46.dp).pressable { UserStore.toggleFollow(ctx, me.email, name); follows = !follows }
                    .then(if (follows) Modifier.glass(RoundedCornerShape(23.dp), false) else Modifier.primaryFill(RoundedCornerShape(23.dp))), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (follows) Ic.Check else Ic.Plus, null, tint = if (follows) Color(0xFF111111) else Color.White, modifier = Modifier.size(18.dp))
                        Text(if (follows) " تتابعه" else " متابعة", color = if (follows) Color(0xFF111111) else Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                    }
                }
                Box(Modifier.weight(1f).height(46.dp).pressable { info = true }.glass(RoundedCornerShape(23.dp), false), contentAlignment = Alignment.Center) {
                    Text("رسالة", color = Color(0xFF111111), fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                }
            }
            PostsTabs()
            Box(Modifier.padding(horizontal = 20.dp)) { EmptyState(Ic.Camera, "لا توجد منشورات بعد", "ستظهر منشورات $name هنا", top = 50) }
            Spacer(Modifier.height(120.dp))
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 10.dp)) {
            Circle(onBack) { Text("›", fontFamily = Plex, fontSize = 26.sp, color = Color(0xFF111111)) }
        }
    }
    if (info) Soon("المحادثات غير مفعّلة", NEEDS_SERVER) { info = false }
}

// ───────── الإعدادات ─────────

@Composable
private fun SettingsPage(me: User, onBack: () -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    var recovery by remember { mutableStateOf(UserStore.recovery(ctx, me.email)) }
    var dlg by remember { mutableStateOf<String?>(null) }
    var recText by remember { mutableStateOf("") }
    var recErr by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(top = 10.dp)) { Circle(onBack) { Text("›", fontFamily = Plex, fontSize = 26.sp, color = Color(0xFF111111)) } }
        Text("الإعدادات", fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = Color(0xFF111111), modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
        Group("الحساب") {
            SRow(Ic.User, "الملف الشخصي", me.username)
            SRow(Ic.Mail, "البريد", me.email)
            SRow(Ic.Lock, "بريد أو رقم الاسترداد", recovery ?: "غير مضاف", last = true, onClick = { recText = ""; recErr = null; dlg = "rec" })
        }
        Group("التطبيق") {
            SRow(Ic.Bell, "الإشعارات", "قريباً")
            SRow(Ic.Sliders, "المظهر", "قريباً")
            SRow(Ic.Lock, "الخصوصية والأمان", "قريباً", last = true)
        }
        Group("الجلسة") { SRow(Ic.User, "تسجيل الخروج", "", red = true, last = true, onClick = onLogout) }
        Spacer(Modifier.height(40.dp))
    }
    if (dlg == "rec") AlertDialog(
        onDismissRequest = { dlg = null },
        confirmButton = { TextButton({
            val isMail = recText.contains("@")
            recErr = UserStore.setRecovery(ctx, isMail, recText)
            if (recErr == null) { recovery = UserStore.recovery(ctx, me.email); dlg = null }
        }) { Text("حفظ", fontFamily = Plex) } },
        dismissButton = { TextButton({ dlg = null }) { Text("إلغاء", fontFamily = Plex) } },
        title = { Text("بريد أو رقم الاسترداد", fontFamily = Plex) },
        text = {
            Column {
                BasicTextField(recText, { recText = it }, singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 17.sp, color = Color(0xFF111111)), cursorBrush = SolidColor(C.Blue),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x14000000)).padding(14.dp))
                Text("اكتب بريداً أو رقم هاتف. يُحفظ على هذا الجهاز فقط.", fontFamily = Plex, fontSize = 13.sp, color = Color(0xFF777777), modifier = Modifier.padding(top = 8.dp))
                recErr?.let { Text(it, fontFamily = Plex, fontSize = 14.sp, color = C.Danger, modifier = Modifier.padding(top = 6.dp)) }
            }
        },
    )
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, fontFamily = Plex, fontSize = 14.sp, color = Color(0xFF6B6B70), modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) { content() }
}

@Composable
private fun SRow(icon: ImageVector, title: String, value: String, red: Boolean = false, last: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier).height(52.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (red) C.Danger else Color(0xFF111111), modifier = Modifier.size(22.dp))
        Text(title, fontFamily = Plex, fontSize = 17.sp, color = if (red) C.Danger else Color(0xFF111111), modifier = Modifier.weight(1f).padding(start = 12.dp))
        if (value.isNotEmpty()) Text(value, fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF8A8A90), maxLines = 1)
    }
    if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Sep))
}
