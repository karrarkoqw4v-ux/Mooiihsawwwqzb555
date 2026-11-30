package com.gramly.app.ui

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.gramly.app.data.PostView
import com.gramly.app.data.StoryItem
import kotlinx.coroutines.delay

@Composable
fun TabTopBar(vm: AppVM, title: String) {
    val me = vm.me ?: return
    var menu by remember { mutableStateOf(false) }
    val notifCount = vmData(vm) { vm.repo.notifications(me.id).count { it.createdAt > System.currentTimeMillis() - 86_400_000 } }.value ?: 0
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            GlassIconButton(Icons.Outlined.Menu, "القائمة") { menu = true }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("ريلز") }, { menu = false; vm.push(Route.Reels) })
                DropdownMenuItem({ Text("المحفوظات") }, { menu = false; vm.push(Route.Saved) })
                DropdownMenuItem({ Text("الإعدادات") }, { menu = false; vm.push(Route.Settings) })
            }
        }
        Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        Box {
            GlassIconButton(Icons.Outlined.Notifications, "الإشعارات") { vm.push(Route.Notifications) }
            if (notifCount > 0) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(10.dp).background(Red, CircleShape))
        }
    }
}

@Composable
fun HomeScreen(vm: AppVM) {
    val me = vm.me ?: return
    val feed = vmData(vm) { vm.repo.feed(me.id) }.value
    val stories = vmData(vm) { vm.repo.stories(me.id) }.value ?: emptyList()

    Column(Modifier.fillMaxSize()) {
        TabTopBar(vm, "اكتشف")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { StoriesBar(vm, stories) }
            if (feed != null && feed.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("لا توجد منشورات بعد", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("تابع حسابات من صفحة البحث أو شارك أول منشور لك.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(feed ?: emptyList(), key = { it.post.id }) { PostCard(vm, it) }
        }
    }
}

@Composable
private fun StoriesBar(vm: AppVM, stories: List<StoryItem>) {
    val me = vm.me ?: return
    val byUser = stories.groupBy { it.user.id }
    val mine = byUser[me.id]
    val others = byUser.filterKeys { it != me.id }.values.map { it.first().user to it }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.width(66.dp).clickable { vm.tab = 2 }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(62.dp).clip(CircleShape).background(Glass).border(1.dp, GlassStroke, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text("أضف قصة", fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (mine != null) item { StoryCell("قصتك", me, mine.all { it.id in vm.viewedStories }) { vm.push(Route.Story(me.id)) } }
        items(others, key = { it.first.id }) { (u, list) ->
            StoryCell(u.username.take(10), u, list.all { it.id in vm.viewedStories }) { vm.push(Route.Story(u.id)) }
        }
    }
}

@Composable
private fun StoryCell(label: String, user: com.gramly.app.data.User, viewed: Boolean, onClick: () -> Unit) {
    Column(Modifier.width(66.dp).clickable { onClick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(user, 62.dp, ring = true, viewed = viewed)
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CardAction(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(30.dp).clickable { onClick() })
        if (label.isNotEmpty()) Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun PostCard(vm: AppVM, pv: PostView) {
    val ctx = LocalContext.current
    val me = vm.me ?: return
    var heart by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(heart) { if (heart) { delay(700); heart = false } }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)

    Box(
        Modifier.fillMaxWidth().aspectRatio(0.86f).clip(shape).pointerInput(pv.post.id) {
            detectTapGestures(onDoubleTap = { if (!pv.liked) vm.like(pv.post.id); heart = true })
        },
    ) {
        PostImage(pv, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xD9000000))))
        val sc by animateFloatAsState(if (heart) 1f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "heart")
        Icon(Icons.Filled.Favorite, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(96.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = sc.coerceIn(0f, 1f) })

        Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            GlassIconButton(Icons.Filled.MoreVert, "المزيد", size = 38.dp) { menu = true }
            DropdownMenu(menu, { menu = false }) {
                if (pv.author.id == me.id) DropdownMenuItem({ Text("حذف المنشور") }, { menu = false; vm.io { vm.repo.deletePost(pv.post.id, me.id) } })
                DropdownMenuItem({ Text("نسخ النص") }, {
                    menu = false
                    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("caption", pv.post.caption))
                })
            }
        }

        Column(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CardAction(if (pv.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "إعجاب", compact(pv.likes), if (pv.liked) Red else Color.White) { vm.like(pv.post.id) }
            CardAction(Icons.Outlined.ChatBubbleOutline, "تعليق", compact(pv.comments)) { vm.commentsFor = pv.post.id }
            CardAction(if (pv.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "حفظ", "") { vm.save(pv.post.id) }
            CardAction(Icons.AutoMirrored.Outlined.Send, "مشاركة", "") {
                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${pv.author.username}: ${pv.post.caption}") }
                ctx.startActivity(Intent.createChooser(i, null))
            }
        }

        Row(Modifier.align(Alignment.BottomStart).padding(16.dp).padding(end = 64.dp), verticalAlignment = Alignment.Bottom) {
            Avatar(pv.author, 46.dp, onClick = { vm.push(Route.Profile(pv.author.id)) })
            Spacer(Modifier.width(10.dp))
            Column {
                Text(pv.author.fullName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White, maxLines = 1)
                Text("@" + pv.author.username, fontSize = 12.sp, color = Color(0xFFD0C6DC), maxLines = 1)
                if (pv.post.caption.isNotEmpty()) Text(pv.post.caption, fontSize = 12.sp, color = Color.White, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun StoryViewer(vm: AppVM, userId: Long) {
    val me = vm.me ?: return
    val list = vmData(vm, userId) { vm.repo.stories(me.id).filter { it.user.id == userId } }.value
    if (list == null) return
    if (list.isEmpty()) { LaunchedEffect(Unit) { vm.pop() }; return }
    var index by remember { mutableIntStateOf(0) }
    val prog = remember(index) { Animatable(0f) }
    val debug = isDebuggable()
    val cur = list[index.coerceIn(0, list.lastIndex)]
    LaunchedEffect(index) {
        vm.viewedStories.add(cur.id)
        prog.snapTo(0f)
        if (debug) { kotlinx.coroutines.awaitCancellation() }
        prog.animateTo(1f, tween(5000, easing = LinearEasing))
        if (index < list.lastIndex) index++ else vm.pop()
    }
    val bmp = rememberBitmap(cur.image)
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(list) {
        detectTapGestures { off ->
            if (off.x < size.width / 2) { if (index > 0) index-- } else { if (index < list.lastIndex) index++ else vm.pop() }
        }
    }) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else GradientArt(cur.seed, Modifier.fillMaxSize(), animated = true)
        Box(Modifier.fillMaxWidth().height(140.dp).background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))))
        Column(Modifier.statusBarsPadding().padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                list.forEachIndexed { i, _ ->
                    LinearProgressIndicator(
                        progress = { when { i < index -> 1f; i == index -> prog.value; else -> 0f } },
                        modifier = Modifier.weight(1f).height(3.dp).clip(CircleShape), color = Color.White, trackColor = Color(0x55FFFFFF),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(cur.user, 34.dp)
                Spacer(Modifier.width(8.dp))
                Text(cur.user.username, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                Text(ago(cur.createdAt), color = Color(0xCCFFFFFF), fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                IconButton({ vm.pop() }) { Icon(Icons.Filled.Close, "إغلاق", tint = Color.White) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(vm: AppVM, postId: Long) {
    val me = vm.me ?: return
    val comments = vmData(vm, postId) { vm.repo.comments(postId) }.value ?: emptyList()
    var text by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = { vm.commentsFor = null }, containerColor = Color(0xFF1B1024), contentColor = Color.White) {
        Text("التعليقات", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        HorizontalDivider(Modifier.padding(top = 10.dp))
        LazyColumn(Modifier.weight(1f, fill = false).heightIn(min = 120.dp, max = 420.dp), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (comments.isEmpty()) item { Text("لا توجد تعليقات بعد. كن أول من يعلق.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(comments, key = { it.id }) { c ->
                Row {
                    Avatar(c.user, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row { Text(c.user.username, fontWeight = FontWeight.Bold, fontSize = 13.sp); Spacer(Modifier.width(8.dp)); Text(ago(c.createdAt), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(c.text, fontSize = 14.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(me, 34.dp)
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("أضف تعليقا...") }, shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), singleLine = true)
            TextButton({ vm.comment(postId, text); text = "" }, enabled = text.isNotBlank()) { Text("نشر", color = if (text.isNotBlank()) Blue else Color.Gray, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun PostDetailScreen(vm: AppVM, postId: Long) {
    val me = vm.me ?: return
    val pv = vmData(vm, postId) { vm.repo.post(postId, me.id) }.value
    Column(Modifier.fillMaxSize()) {
        ScreenBar("المنشور", { vm.pop() })
        LazyColumn { if (pv != null) item { PostCard(vm, pv) } }
    }
}
