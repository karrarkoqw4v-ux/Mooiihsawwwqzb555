package com.gramly.app.ui

import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    val notifCount = vmData(vm) { vm.repo.notifications(me.id).count { it.createdAt > System.currentTimeMillis() - 86_400_000 } }.value ?: 0
    val unread = vmData(vm) { vm.repo.unreadMessages(me.id) }.value ?: 0

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                TopIcon(Icons.AutoMirrored.Outlined.Send, "الرسائل") { vm.push(Route.Inbox) }
                if (unread > 0) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(9.dp).background(Accent, CircleShape))
            }
            Box {
                TopIcon(Icons.Outlined.FavoriteBorder, "الإشعارات") { vm.push(Route.Notifications) }
                if (notifCount > 0) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(9.dp).background(Red, CircleShape))
            }
            Spacer(Modifier.weight(1f))
            Wordmark(26)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { StoriesBar(vm, stories) }
            item { HorizontalDivider(color = FieldStroke) }
            if (feed != null && feed.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("لا توجد منشورات بعد", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("تابع حسابات من صفحة البحث أو شارك أول منشور لك.", color = Muted)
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
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.width(68.dp).clickable { if (mine != null) vm.push(Route.Story(me.id)) else vm.push(Route.Create(2)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Avatar(me, 64.dp, ring = mine != null, viewed = mine?.all { it.id in vm.viewedStories } == true)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(accentBrush).border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                }
                Spacer(Modifier.height(6.dp))
                Text("قصتك", fontSize = 12.sp, maxLines = 1, color = Muted)
            }
        }
        items(others, key = { it.first.id }) { (u, list) ->
            Column(Modifier.width(68.dp).clickable { vm.push(Route.Story(u.id)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(u, 64.dp, ring = true, viewed = list.all { it.id in vm.viewedStories })
                Spacer(Modifier.height(6.dp))
                Text(u.username.take(10), fontSize = 12.sp, maxLines = 1, color = Muted)
            }
        }
    }
}

@Composable
fun PostCard(vm: AppVM, pv: PostView) {
    val ctx = LocalContext.current
    val me = vm.me ?: return
    var heart by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(heart) { if (heart) { delay(700); heart = false } }

    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(pv.author, 38.dp, ring = true, onClick = { vm.push(Route.Profile(pv.author.id)) })
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable { vm.push(Route.Profile(pv.author.id)) }) {
                Text(pv.author.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                Text("@" + pv.author.username + if (pv.post.location.isNotEmpty()) "  ·  " + pv.post.location else "", fontSize = 12.sp, color = Muted, maxLines = 1)
            }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Filled.MoreHoriz, "المزيد") }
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
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).pointerInput(pv.post.id) {
                detectTapGestures(onDoubleTap = { if (!pv.liked) vm.like(pv.post.id); heart = true })
            },
            contentAlignment = Alignment.Center,
        ) {
            PostImage(pv, Modifier.fillMaxSize())
            val sc by animateFloatAsState(if (heart) 1f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "heart")
            Icon(Icons.Filled.Favorite, null, tint = Color.White, modifier = Modifier.size(96.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = sc.coerceIn(0f, 1f) })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (pv.likes > 0) Text("${compact(pv.likes)} إعجاب", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (pv.post.caption.isNotEmpty()) Text(
                buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(pv.author.username) }; append("  "); append(pv.post.caption) },
                fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp),
            )
            if (pv.comments > 0) Text("عرض كل ${pv.comments} تعليق", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp).clickable { vm.commentsFor = pv.post.id })
            Text(ago(pv.post.createdAt), color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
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
    var reply by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    val cur = list[index.coerceIn(0, list.lastIndex)]
    LaunchedEffect(index) {
        vm.viewedStories.add(cur.id)
        prog.snapTo(0f)
        if (debug) { kotlinx.coroutines.awaitCancellation() }
        prog.animateTo(1f, tween(5000, easing = LinearEasing))
        if (index < list.lastIndex) index++ else vm.pop()
    }
    val bmp = rememberBitmap(cur.image)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().pointerInput(list) {
            detectTapGestures { off ->
                if (off.x < size.width / 2) { if (index > 0) index-- } else { if (index < list.lastIndex) index++ else vm.pop() }
            }
        }) {
            if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else GradientArt(cur.seed, Modifier.fillMaxSize(), animated = true)
        }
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
        if (cur.user.id != me.id) Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                reply, { reply = it; sent = false }, Modifier.weight(1f), placeholder = { Text(if (sent) "تم إرسال ردك" else "أرسل رسالة...", color = Color(0xCCFFFFFF)) },
                singleLine = true, shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, unfocusedBorderColor = Color(0x99FFFFFF), focusedBorderColor = Color.White, cursorColor = Color.White),
            )
            IconButton({ if (reply.isNotBlank()) { vm.send(cur.user, reply); reply = ""; sent = true } }) {
                Icon(Icons.AutoMirrored.Outlined.Send, "إرسال", tint = Color.White)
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
    ModalBottomSheet(onDismissRequest = { vm.commentsFor = null }, containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        Text("التعليقات", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        HorizontalDivider(Modifier.padding(top = 10.dp), color = FieldStroke)
        LazyColumn(Modifier.weight(1f, fill = false).heightIn(min = 120.dp, max = 420.dp), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (comments.isEmpty()) item { Text("لا توجد تعليقات بعد. كن أول من يعلق.", color = Muted) }
            items(comments, key = { it.id }) { c ->
                Row {
                    Avatar(c.user, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row { Text(c.user.username, fontWeight = FontWeight.Bold, fontSize = 13.sp); Spacer(Modifier.width(8.dp)); Text(ago(c.createdAt), fontSize = 12.sp, color = Muted) }
                        Text(c.text, fontSize = 14.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(me, 34.dp)
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("أضف تعليقا...", color = Muted) }, shape = RoundedCornerShape(24.dp), singleLine = true)
            TextButton({ vm.comment(postId, text); text = "" }, enabled = text.isNotBlank()) { Text("نشر", color = if (text.isNotBlank()) Accent else Muted, fontWeight = FontWeight.Bold) }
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
