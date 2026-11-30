package com.gramly.app.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.gramly.app.data.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PostTile(vm: AppVM, p: PostView, modifier: Modifier = Modifier, square: Boolean = true) {
    Box(modifier.aspectRatio(if (square) 1f else 0.78f).clickable { vm.push(Route.PostDetail(p.post.id)) }) {
        PostImage(p, Modifier.fillMaxSize())
        if (p.post.isReel) Icon(Icons.Filled.Movie, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp))
    }
}

@Composable
fun PostGrid(
    vm: AppVM, posts: List<PostView>, modifier: Modifier = Modifier, columns: Int = 3, square: Boolean = true,
    header: (@Composable () -> Unit)? = null,
) {
    val gap = if (columns == 3) 2.dp else 10.dp
    LazyVerticalGrid(
        GridCells.Fixed(columns), modifier,
        contentPadding = PaddingValues(horizontal = if (columns == 3) 0.dp else 14.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (header != null) item(span = { GridItemSpan(maxLineSpan) }) { header() }
        items(posts, key = { it.post.id }) { p ->
            PostTile(vm, p, if (columns == 3) Modifier else Modifier.clip(RoundedCornerShape(14.dp)), square)
        }
    }
}

@Composable
fun UserRow(vm: AppVM, u: User, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().clickable { vm.push(Route.Profile(u.id)) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(u, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(u.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(u.username, color = Muted, fontSize = 13.sp)
        }
        trailing()
    }
}

@Composable
fun SearchBox(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(), placeholder = { Text(hint, color = Muted, fontSize = 14.sp) }, singleLine = true,
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted) }, shape = RoundedCornerShape(14.dp),
        trailingIcon = { if (value.isNotEmpty()) IconButton({ onChange("") }) { Icon(Icons.Filled.Close, "مسح", tint = Muted) } },
        colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = FieldBg, focusedContainerColor = FieldBg, unfocusedBorderColor = FieldStroke, focusedBorderColor = Accent),
    )
}

@Composable
fun ExploreScreen(vm: AppVM) {
    val me = vm.me ?: return
    var q by remember { mutableStateOf("") }
    val posts = vmData(vm) { vm.repo.explore(me.id) }.value ?: emptyList()
    val results = vmData(vm, q) { if (q.isBlank()) emptyList() else vm.repo.searchUsers(q, me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        Text("بحث", Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        SearchBox(q, { q = it }, "بحث عن حسابات", Modifier.padding(14.dp))
        if (q.isBlank()) PostGrid(vm, posts, Modifier.fillMaxSize())
        else LazyColumn(Modifier.fillMaxSize()) {
            if (results.isEmpty()) item { Text("لا توجد نتائج", Modifier.padding(24.dp), color = Muted) }
            items(results, key = { it.id }) { u -> UserRow(vm, u) }
        }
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
                            Avatar(r.author, 38.dp, ring = true, onClick = { vm.push(Route.Profile(r.author.id)) })
                            Spacer(Modifier.width(8.dp))
                            Text(r.author.username, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(r.post.caption, color = Color.White, fontSize = 14.sp)
                    }
                    Column(Modifier.align(Alignment.BottomEnd).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ReelAction(if (r.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "إعجاب", compact(r.likes), if (r.liked) Red else Color.White) { vm.like(r.post.id) }
                        ReelAction(Icons.Outlined.ChatBubbleOutline, "تعليق", compact(r.comments), Color.White) { vm.commentsFor = r.post.id }
                        ReelAction(if (r.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "حفظ", "", Color.White) { vm.save(r.post.id) }
                    }
                }
            }
        }
        Text("ريلز", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.statusBarsPadding().padding(16.dp))
    }
}

@Composable
private fun ReelAction(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, label: String, tint: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick) { Icon(icon, desc, tint = tint, modifier = Modifier.size(30.dp)) }
        if (label.isNotEmpty()) Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMenuSheet(vm: AppVM) {
    ModalBottomSheet(onDismissRequest = { vm.createMenu = false }, containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        Text("إنشاء", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
        listOf(
            Triple("منشور", Icons.Outlined.GridOn, 0), Triple("قصة", Icons.Outlined.AddCircleOutline, 2),
            Triple("مقطع ريلز", Icons.Outlined.Movie, 1), Triple("بث مباشر (قريبا)", Icons.Outlined.Sensors, -1),
        ).forEach { (t, ic, kind) ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).clip(RoundedCornerShape(14.dp)).background(FieldBg)
                    .clickable(enabled = kind >= 0) { vm.createMenu = false; vm.push(Route.Create(kind)) }.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ic, null, tint = if (kind >= 0) Accent else Muted)
                Spacer(Modifier.width(14.dp))
                Text(t, Modifier.weight(1f), fontSize = 16.sp, color = if (kind >= 0) MaterialTheme.colorScheme.onSurface else Muted)
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(16.dp))
    }
}

@Composable
fun CreateScreen(vm: AppVM, kind: Int) {
    val ctx = LocalContext.current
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
    val title = when (kind) { 2 -> "قصة جديدة"; 1 -> "ريل جديد"; else -> "نشر منشور" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()) {
        ScreenBar(title, { vm.pop() })
        Column(Modifier.padding(horizontal = 16.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(if (kind == 0) 1f else 0.75f).clip(RoundedCornerShape(16.dp))
                    .background(FieldBg).border(1.dp, FieldStroke, RoundedCornerShape(16.dp)).clickable { picker.launch("image/*") },
                contentAlignment = Alignment.Center,
            ) {
                if (preview != null) Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.AddPhotoAlternate, null, modifier = Modifier.size(48.dp), tint = Accent)
                    Spacer(Modifier.height(8.dp))
                    Text("اختر صورة من المعرض", fontWeight = FontWeight.SemiBold)
                    Text("وإن لم تختر ستنشأ خلفية فنية تلقائيا", fontSize = 12.sp, color = Muted)
                }
            }
            if (kind != 2) {
                Spacer(Modifier.height(14.dp))
                AppField(caption, { caption = it }, "اكتب وصفا...", singleLine = false, minLines = 3)
                Spacer(Modifier.height(10.dp))
                AppField(location, { location = it }, "إضافة موقع", icon = Icons.Outlined.LocationOn)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton("مشاركة", loading = busy) {
                busy = true
                vm.publish(caption, location, uri, kind) { busy = false; vm.pop(); vm.tab = 0 }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
