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
import com.gramly.app.data.PostView
import com.gramly.app.data.StoryItem
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(vm: AppVM) {
    val me = vm.me ?: return
    val feed = vmData(vm) { vm.repo.feed(me.id) }.value
    val stories = vmData(vm) { vm.repo.stories(me.id) }.value ?: emptyList()
    val unread = vmData(vm) { vm.repo.unreadMessages(me.id) }.value ?: 0
    val notifCount = vmData(vm) { vm.repo.notifications(me.id).count { it.createdAt > System.currentTimeMillis() - 86_400_000 } }.value ?: 0

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Wordmark(32, Modifier.weight(1f))
            IconButton({ vm.push(Route.Notifications) }) {
                BadgedBox({ if (notifCount > 0) Badge(containerColor = Red) }) { Icon(Icons.Outlined.FavoriteBorder, "الإشعارات") }
            }
            IconButton({ vm.push(Route.Inbox) }) {
                BadgedBox({ if (unread > 0) Badge(containerColor = Red) { Text("$unread") } }) { Icon(Icons.AutoMirrored.Outlined.Send, "الرسائل") }
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item { StoriesBar(vm, stories) }
            item { HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)) }
            if (feed != null && feed.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("لا توجد منشورات بعد", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("تابع حسابات من صفحة الاستكشاف أو شارك أول منشور لك.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val others = byUser.filterKeys { it != me.id }.values.map { it.first().user to it }
    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            val mine = byUser[me.id]
            StoryCell(vm, me.username.take(10), me, hasStory = mine != null, viewed = mine?.all { it.id in vm.viewedStories } == true, plus = mine == null) {
                if (mine != null) vm.push(Route.Story(me.id)) else vm.tab = 2
            }
        }
        items(others, key = { it.first.id }) { (u, list) ->
            StoryCell(vm, u.username.take(10), u, hasStory = true, viewed = list.all { it.id in vm.viewedStories }, plus = false) { vm.push(Route.Story(u.id)) }
        }
    }
}

@Composable
private fun StoryCell(vm: AppVM, label: String, user: com.gramly.app.data.User, hasStory: Boolean, viewed: Boolean, plus: Boolean, onClick: () -> Unit) {
    Column(Modifier.width(72.dp).clickable { onClick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Avatar(user, 66.dp, ring = hasStory, viewed = viewed)
            if (plus) Box(
                Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(Blue).border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(if (plus) "قصتك" else label, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
fun PostCard(vm: AppVM, pv: PostView) {
    val ctx = LocalContext.current
    val me = vm.me ?: return
    var heart by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(heart) { if (heart) { delay(700); heart = false } }
    val open = { vm.push(Route.Profile(pv.author.id)) }

    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(pv.author, 36.dp, onClick = open)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable { open() }) {
                Text(pv.author.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (pv.post.location.isNotEmpty()) Text(pv.post.location, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, "المزيد") }
                DropdownMenu(menu, { menu = false }) {
                    if (pv.author.id == me.id) DropdownMenuItem({ Text("حذف المنشور") }, { menu = false; vm.io { vm.repo.deletePost(pv.post.id, me.id) } })
                    DropdownMenuItem({ Text("نسخ النص") }, {
                        menu = false
                        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("caption", pv.post.caption))
                    })
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.85f).pointerInput(pv.post.id) {
                detectTapGestures(onDoubleTap = { if (!pv.liked) vm.like(pv.post.id); heart = true })
            },
            contentAlignment = Alignment.Center,
        ) {
            PostImage(pv, Modifier.fillMaxSize())
            val sc by animateFloatAsState(if (heart) 1f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "heart")
            Icon(Icons.Filled.Favorite, null, tint = Color.White, modifier = Modifier.size(96.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = sc.coerceIn(0f, 1f) })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ vm.like(pv.post.id) }) {
                Icon(if (pv.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "إعجاب", tint = if (pv.liked) Red else MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(26.dp))
            }
            IconButton({ vm.commentsFor = pv.post.id }) { Icon(Icons.Outlined.ChatBubbleOutline, "تعليق", modifier = Modifier.size(24.dp)) }
            IconButton({
                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${pv.author.username}: ${pv.post.caption}") }
                ctx.startActivity(Intent.createChooser(i, null))
            }) { Icon(Icons.AutoMirrored.Outlined.Send, "مشاركة", modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.weight(1f))
            IconButton({ vm.save(pv.post.id) }) { Icon(if (pv.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "حفظ", modifier = Modifier.size(26.dp)) }
        }
        Column(Modifier.padding(horizontal = 14.dp)) {
            if (pv.likes > 0) Text("${compact(pv.likes)} إعجاب", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (pv.post.caption.isNotEmpty()) Text(
                buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(pv.author.username) }; append("  "); append(pv.post.caption) },
                fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp),
            )
            if (pv.comments > 0) Text("عرض كل ${pv.comments} تعليق", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp).clickable { vm.commentsFor = pv.post.id })
            Text(ago(pv.post.createdAt), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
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
    ModalBottomSheet(onDismissRequest = { vm.commentsFor = null }, containerColor = MaterialTheme.colorScheme.background) {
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
