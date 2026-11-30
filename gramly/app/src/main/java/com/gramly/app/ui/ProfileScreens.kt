package com.gramly.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramly.app.data.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(vm: AppVM, userId: Long, isTab: Boolean) {
    val me = vm.me ?: return
    val ctx = LocalContext.current
    val user = vmData(vm, userId) { vm.repo.user(userId) }.value
    val stats = vmData(vm, userId) { vm.repo.stats(userId, me.id) }.value
    val photos = vmData(vm, userId) { vm.repo.userPosts(userId, me.id, false) }.value ?: emptyList()
    val reels = vmData(vm, userId) { vm.repo.userPosts(userId, me.id, true) }.value ?: emptyList()
    val isMe = userId == me.id
    val saved = vmData(vm, userId) { if (isMe) vm.repo.saved(me.id) else emptyList() }.value ?: emptyList()
    var sel by remember { mutableIntStateOf(0) }
    if (user == null) return
    val locked = user.isPrivate && !isMe && stats?.iFollow != true
    val list = if (locked) emptyList() else when (sel) { 0 -> photos; 1 -> reels; else -> saved }
    val tabIcons = if (isMe) listOf(Icons.Outlined.GridOn, Icons.Outlined.Movie, Icons.Outlined.BookmarkBorder) else listOf(Icons.Outlined.GridOn, Icons.Outlined.Movie)

    PostGrid(vm, list, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth()) {
            ScreenBar(user.username, if (isTab) null else ({ vm.pop() })) {
                if (isMe) TopIcon(Icons.Outlined.Settings, "الإعدادات") { vm.push(Route.Settings) }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Avatar(user, 92.dp, ring = true)
                    if (isMe) Box(
                        Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape).background(accentBrush).border(2.dp, MaterialTheme.colorScheme.background, CircleShape).clickable { vm.push(Route.EditProfile) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                }
                Spacer(Modifier.height(10.dp))
                Text(user.fullName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (user.bio.isNotEmpty()) Text(user.bio.replace("\n", " · "), fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                if (user.website.isNotEmpty()) Text(user.website, color = Accent, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Stat(stats?.posts ?: 0, "منشور") {}
                    Stat(stats?.followers ?: 0, "متابع") { vm.push(Route.People(userId, true)) }
                    Stat(stats?.following ?: 0, "يتابع") { vm.push(Route.People(userId, false)) }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isMe) {
                        Box(Modifier.weight(1f)) { PrimaryButtonSmall("تعديل الملف") { vm.push(Route.EditProfile) } }
                        OutlineButton("مشاركة الملف", Modifier.weight(1f)) {
                            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "@${user.username} على karii Voi") }
                            ctx.startActivity(Intent.createChooser(i, null))
                        }
                    } else {
                        val f = stats?.iFollow == true
                        if (f) OutlineButton("تتابعه", Modifier.weight(1f)) { vm.toggleFollow(userId, true) }
                        else Box(Modifier.weight(1f)) { PrimaryButtonSmall("متابعة") { vm.toggleFollow(userId, false) } }
                        OutlineButton("مراسلة", Modifier.weight(1f)) { vm.push(Route.Chat(userId)) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                tabIcons.forEachIndexed { i, ic ->
                    Column(Modifier.weight(1f).clickable { sel = i }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(ic, null, tint = if (sel == i) MaterialTheme.colorScheme.onBackground else Muted, modifier = Modifier.padding(vertical = 10.dp))
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if (sel == i) Accent else Color.Transparent))
                    }
                }
            }
            if (locked) Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(40.dp)); Spacer(Modifier.height(8.dp))
                Text("هذا الحساب خاص", fontWeight = FontWeight.Bold); Text("تابع هذا الحساب لمشاهدة صوره.", color = Muted)
            } else if (list.isEmpty()) Text("لا يوجد محتوى هنا بعد.", Modifier.padding(24.dp), color = Muted)
        }
    }
}

@Composable
private fun PrimaryButtonSmall(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(accentBrush).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun Stat(n: Int, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(compact(n), fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text(label, fontSize = 13.sp, color = Muted)
    }
}

@Composable
fun SavedScreen(vm: AppVM) {
    val me = vm.me ?: return
    val posts = vmData(vm) { vm.repo.saved(me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        ScreenBar("المحفوظات", { vm.pop() })
        if (posts.isEmpty()) Text("لم تحفظ أي منشور بعد.", Modifier.padding(24.dp), color = Muted)
        PostGrid(vm, posts, Modifier.fillMaxSize(), columns = 2, square = false)
    }
}

@Composable
fun PeopleScreen(vm: AppVM, userId: Long, followers: Boolean) {
    val me = vm.me ?: return
    var q by remember { mutableStateOf("") }
    val all = vmData(vm, userId, followers) { if (followers) vm.repo.followers(userId) else vm.repo.following(userId) }.value ?: emptyList()
    val list = all.filter { q.isBlank() || it.username.contains(q, true) || it.fullName.contains(q, true) }
    Column(Modifier.fillMaxSize()) {
        ScreenBar(if (followers) "المتابعون" else "يتابع", { vm.pop() })
        SearchBox(q, { q = it }, "بحث", Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
        Text("${compact(all.size)} ${if (followers) "متابع" else "حساب"}", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold)
        LazyColumn {
            if (list.isEmpty()) item { Text("القائمة فارغة.", Modifier.padding(24.dp), color = Muted) }
            items(list, key = { it.id }) { u ->
                val st = vmData(vm, u.id) { vm.repo.stats(u.id, me.id) }.value
                UserRow(vm, u) { if (u.id != me.id && st != null) SmallButton(if (st.iFollow) "إلغاء المتابعة" else "متابعة", !st.iFollow) { vm.toggleFollow(u.id, st.iFollow) } }
            }
        }
    }
}

@Composable
fun EditProfileScreen(vm: AppVM) {
    val me = vm.me ?: return
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(me.fullName) }
    var user by remember { mutableStateOf(me.username) }
    var bio by remember { mutableStateOf(me.bio) }
    var site by remember { mutableStateOf(me.website) }
    var phone by remember { mutableStateOf(me.phone) }
    var avatar by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch { avatar = withContext(Dispatchers.IO) { Media.import(ctx, uri) } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()) {
        ScreenBar("تعديل الملف الشخصي", { vm.pop() })
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Avatar(me.copy(avatar = avatar ?: me.avatar), 100.dp, ring = true, onClick = { pick.launch("image/*") })
                Box(Modifier.size(30.dp).clip(CircleShape).background(accentBrush).border(2.dp, MaterialTheme.colorScheme.background, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            TextButton({ pick.launch("image/*") }) { Text("تغيير الصورة", color = Accent, fontWeight = FontWeight.SemiBold) }
            AppField(name, { name = it }, "الاسم", icon = Icons.Outlined.Person)
            Spacer(Modifier.height(10.dp)); AppField(user, { user = it.lowercase() }, "اسم المستخدم", icon = Icons.Outlined.AlternateEmail)
            Spacer(Modifier.height(10.dp)); AppField(bio, { bio = it }, "النبذة", singleLine = false, minLines = 3)
            Spacer(Modifier.height(10.dp)); AppField(site, { site = it }, "الموقع الإلكتروني", icon = Icons.Outlined.Link)
            Spacer(Modifier.height(10.dp)); AppField(phone, { phone = it }, "الهاتف", icon = Icons.Outlined.Phone, keyboard = androidx.compose.ui.text.input.KeyboardType.Phone)
            err?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(18.dp))
            PrimaryButton("حفظ التغييرات", enabled = name.isNotBlank() && user.length >= 3) {
                scope.launch {
                    val e = withContext(Dispatchers.IO) { vm.repo.updateProfile(me.id, name, user, bio, site, phone, avatar) }
                    err = e
                    if (e == null) { vm.refreshMe(); vm.pop() }
                }
            }
        }
    }
}
