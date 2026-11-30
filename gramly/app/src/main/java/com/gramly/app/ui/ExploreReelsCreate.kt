package com.gramly.app.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramly.app.data.PostView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PostTile(vm: AppVM, p: PostView, modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(0.78f).clip(RoundedCornerShape(22.dp)).clickable { vm.push(Route.PostDetail(p.post.id)) }) {
        PostImage(p, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0xB3000000))))
        if (p.post.isReel) Icon(Icons.Filled.Movie, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(18.dp))
        Row(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Favorite, null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(compact(p.likes), color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
fun PostGrid(vm: AppVM, posts: List<PostView>, modifier: Modifier = Modifier, header: (@Composable () -> Unit)? = null) {
    LazyVerticalGrid(
        GridCells.Fixed(2), modifier, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 130.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (header != null) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { header() }
        items(posts, key = { it.post.id }) { PostTile(vm, it) }
    }
}

@Composable
private fun FeaturedCard(vm: AppVM, p: PostView) {
    Box(Modifier.width(170.dp).height(210.dp).clip(RoundedCornerShape(22.dp)).clickable { vm.push(Route.PostDetail(p.post.id)) }) {
        PostImage(p, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xB3000000))))
        val badge = if (p.post.isReel) "ريل" else p.post.location
        if (badge.isNotEmpty()) Text(
            badge, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(12.dp)).background(if (p.post.isReel) Accent else Color(0x99000000)).padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Row(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FavoriteBorder, null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp)); Text(compact(p.likes), color = Color.White, fontSize = 12.sp)
            Spacer(Modifier.width(12.dp))
            Icon(Icons.Outlined.ChatBubbleOutline, null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp)); Text(compact(p.comments), color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
fun ExploreScreen(vm: AppVM) {
    val me = vm.me ?: return
    var q by remember { mutableStateOf("") }
    val posts = vmData(vm) { vm.repo.explore(me.id) }.value ?: emptyList()
    val results = vmData(vm, q) { if (q.isBlank()) emptyList() else vm.repo.searchUsers(q, me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        TabTopBar(vm, "بحث")
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                q, { q = it }, Modifier.weight(1f), placeholder = { Text("بحث عن حسابات") }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, shape = RoundedCornerShape(28.dp),
                trailingIcon = { if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Filled.Close, "مسح") } },
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Glass, focusedContainerColor = Glass, unfocusedBorderColor = GlassStroke, focusedBorderColor = Accent),
            )
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (q.isBlank()) {
                item {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(posts.sortedByDescending { it.likes }.take(8), key = { it.post.id }) { FeaturedCard(vm, it) }
                    }
                }
                item { Text("الرائج", fontSize = 22.sp, fontWeight = FontWeight.Medium) }
                items(posts.drop(2).take(6), key = { "t${it.post.id}" }) { PostCard(vm, it) }
            } else {
                if (results.isEmpty()) item { Text("لا توجد نتائج", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(results, key = { it.id }) { u -> UserRow(vm, u) }
            }
        }
    }
}

@Composable
fun UserRow(vm: AppVM, u: com.gramly.app.data.User, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().clickable { vm.push(Route.Profile(u.id)) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(u, 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(u.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(u.fullName, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        trailing()
    }
}

@Composable
fun ReelsScreen(vm: AppVM) {
    val me = vm.me ?: return
    val reels = vmData(vm) { vm.repo.reels(me.id) }.value ?: emptyList()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (reels.isEmpty()) {
            Text("لا توجد مقاطع ريلز بعد", color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else {
            val state = rememberPagerState(pageCount = { reels.size })
            VerticalPager(state, Modifier.fillMaxSize()) { page ->
                val r = reels[page]
                Box(Modifier.fillMaxSize()) {
                    PostImage(r, Modifier.fillMaxSize(), animated = true)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000)), startY = 900f)))
                    Column(Modifier.align(Alignment.BottomStart).padding(16.dp).padding(end = 80.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(r.author, 36.dp, onClick = { vm.push(Route.Profile(r.author.id)) })
                            Spacer(Modifier.width(8.dp))
                            Text(r.author.username, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(r.post.caption, color = Color.White, fontSize = 14.sp)
                    }
                    Column(Modifier.align(Alignment.BottomEnd).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ReelAction(if (r.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, compact(r.likes), if (r.liked) Red else Color.White) { vm.like(r.post.id) }
                        ReelAction(Icons.Outlined.ChatBubbleOutline, compact(r.comments), Color.White) { vm.commentsFor = r.post.id }
                        ReelAction(if (r.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "", Color.White) { vm.save(r.post.id) }
                    }
                }
            }
        }
        Row(Modifier.statusBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") { vm.pop() }
            Spacer(Modifier.width(12.dp))
            Text("ريلز", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}

@Composable
private fun ReelAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick) { Icon(icon, null, tint = tint, modifier = Modifier.size(30.dp)) }
        if (label.isNotEmpty()) Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
fun CreateScreen(vm: AppVM) {
    val ctx = LocalContext.current
    var kind by remember { mutableIntStateOf(0) }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) uri = it }
    val preview = produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, uri) {
        value = uri?.let { u ->
            withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }
                } catch (e: Exception) { null }
            }
        }
    }.value

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 130.dp)) {
        Text("إنشاء جديد", fontWeight = FontWeight.Medium, fontSize = 22.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("منشور", "ريل", "قصة").forEachIndexed { i, t ->
                FilterChip(kind == i, { kind = i }, { Text(t) })
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().aspectRatio(if (kind == 0) 1f else 0.7f).clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).clickable { picker.launch("image/*") },
            contentAlignment = Alignment.Center,
        ) {
            if (preview != null) Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.AddPhotoAlternate, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("اختر صورة من المعرض", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("وإن لم تختر ستنشأ خلفية فنية تلقائيا", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (kind != 2) {
            Spacer(Modifier.height(12.dp))
            AppField(caption, { caption = it }, "اكتب وصفا...", singleLine = false)
            Spacer(Modifier.height(10.dp))
            AppField(location, { location = it }, "إضافة موقع")
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton("مشاركة", loading = busy) {
            busy = true
            vm.publish(caption, location, uri, kind) { busy = false; uri = null; caption = ""; location = ""; vm.tab = 0 }
        }
    }
}
