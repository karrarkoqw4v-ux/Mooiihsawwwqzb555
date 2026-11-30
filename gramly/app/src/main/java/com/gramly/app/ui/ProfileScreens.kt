package com.gramly.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import com.gramly.app.data.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(vm: AppVM, userId: Long, isTab: Boolean) {
    val me = vm.me ?: return
    val user = vmData(vm, userId) { vm.repo.user(userId) }.value
    val stats = vmData(vm, userId) { vm.repo.stats(userId, me.id) }.value
    val photos = vmData(vm, userId) { vm.repo.userPosts(userId, me.id, false) }.value ?: emptyList()
    val reels = vmData(vm, userId) { vm.repo.userPosts(userId, me.id, true) }.value ?: emptyList()
    val isMe = userId == me.id
    val saved = vmData(vm, userId) { if (isMe) vm.repo.saved(me.id) else emptyList() }.value ?: emptyList()
    var sel by remember { mutableIntStateOf(0) }
    if (user == null) return
    val locked = user.isPrivate && !isMe && stats?.iFollow != true
    val tabs = if (isMe) listOf("المنشورات", "ريلز", "المحفوظ") else listOf("المنشورات", "ريلز")
    val list = if (locked) emptyList() else when (sel) { 0 -> photos; 1 -> reels; else -> saved }

    PostGrid(vm, list, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth()) {
            if (isTab) ScreenBar("الملف الشخصي", null) {
                GlassIconButton(Icons.Outlined.Edit, "تعديل") { vm.push(Route.EditProfile) }
            } else ScreenBar(user.username, { vm.pop() })
            if (isTab) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Start) {
                GlassIconButton(Icons.Outlined.Settings, "الإعدادات") { vm.push(Route.Settings) }
            }
            Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 48.dp).clip(RoundedCornerShape(28.dp)).background(Glass).border(1.dp, GlassStroke, RoundedCornerShape(28.dp)).padding(start = 16.dp, end = 16.dp, top = 56.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(user.fullName, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    if (user.bio.isNotEmpty()) Text(user.bio.replace("\n", " "), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                    if (user.website.isNotEmpty()) Text(user.website, color = Color(0xFFD28BFF), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Stat(stats?.followers ?: 0, "متابع") { vm.push(Route.People(userId, true)) }
                        Stat(stats?.following ?: 0, "يتابع") { vm.push(Route.People(userId, false)) }
                        Stat(stats?.likes ?: 0, "إعجاب") {}
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isMe) {
                            PillButton("تعديل الملف الشخصي", true, Modifier.weight(1f)) { vm.push(Route.EditProfile) }
                            PillButton("المحفوظات", false, Modifier.weight(1f)) { vm.push(Route.Saved) }
                        } else {
                            val f = stats?.iFollow == true
                            PillButton(if (f) "تتابعه" else "متابعة", !f, Modifier.weight(1f)) { vm.toggleFollow(userId, f) }
                            PillButton("مراسلة", false, Modifier.weight(1f)) { vm.push(Route.Chat(userId)) }
                        }
                    }
                }
                Avatar(user, 96.dp, Modifier.align(Alignment.TopCenter).border(3.dp, Color.White, CircleShape))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { i, t ->
                    Column(Modifier.weight(1f).clickable { sel = i }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(t, color = if (sel == i) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (sel == i) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(vertical = 10.dp))
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if (sel == i) Color.White else Color.Transparent))
                    }
                }
            }
            if (locked) Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(40.dp)); Spacer(Modifier.height(8.dp))
                Text("هذا الحساب خاص", fontWeight = FontWeight.Bold); Text("تابع هذا الحساب لمشاهدة صوره.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (list.isEmpty()) Text("لا يوجد محتوى هنا بعد.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Stat(n: Int, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(compact(n), fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SavedScreen(vm: AppVM) {
    val me = vm.me ?: return
    val posts = vmData(vm) { vm.repo.saved(me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        ScreenBar("المحفوظات", { vm.pop() })
        if (posts.isEmpty()) Text("لم تحفظ أي منشور بعد.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        PostGrid(vm, posts, Modifier.fillMaxSize())
    }
}

@Composable
fun PeopleScreen(vm: AppVM, userId: Long, followers: Boolean) {
    val me = vm.me ?: return
    val list = vmData(vm, userId, followers) { if (followers) vm.repo.followers(userId) else vm.repo.following(userId) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        ScreenBar(if (followers) "المتابعون" else "يتابع", { vm.pop() })
        LazyColumn {
            if (list.isEmpty()) item { Text("القائمة فارغة.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(list, key = { it.id }) { u ->
                val st = vmData(vm, u.id) { vm.repo.stats(u.id, me.id) }.value
                UserRow(vm, u) { if (u.id != me.id && st != null) FollowButton(st.iFollow, { vm.toggleFollow(u.id, st.iFollow) }) }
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
    val preview = me.copy(avatar = avatar ?: me.avatar)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenBar("تعديل الملف الشخصي", { vm.pop() })
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(preview, 96.dp, onClick = { pick.launch("image/*") })
            TextButton({ pick.launch("image/*") }) { Text("تغيير الصورة", color = Blue, fontWeight = FontWeight.SemiBold) }
            AppField(name, { name = it }, "الاسم")
            Spacer(Modifier.height(10.dp)); AppField(user, { user = it.lowercase() }, "اسم المستخدم")
            Spacer(Modifier.height(10.dp)); AppField(bio, { bio = it }, "السيرة الذاتية", singleLine = false)
            Spacer(Modifier.height(10.dp)); AppField(site, { site = it }, "الموقع الإلكتروني")
            Spacer(Modifier.height(10.dp)); AppField(phone, { phone = it }, "الهاتف", keyboard = androidx.compose.ui.text.input.KeyboardType.Phone)
            err?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(16.dp))
            PrimaryButton("حفظ", enabled = name.isNotBlank() && user.length >= 3) {
                scope.launch {
                    val e = withContext(Dispatchers.IO) { vm.repo.updateProfile(me.id, name, user, bio, site, phone, avatar) }
                    err = e
                    if (e == null) { vm.refreshMe(); vm.pop() }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: AppVM) {
    val me = vm.me ?: return
    var confirm by remember { mutableStateOf(false) }
    var pwDialog by remember { mutableStateOf(false) }
    var priv by remember(me.id, me.isPrivate) { mutableStateOf(me.isPrivate) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenBar("الإعدادات", { vm.pop() })
        SettingRow("حساب خاص", Icons.Outlined.Lock) { Switch(priv, { priv = it; vm.io { vm.repo.setPrivate(me.id, it) }; vm.refreshMe() }) }
        SettingRow("تغيير كلمة السر", Icons.Outlined.Key, onClick = { pwDialog = true }) {}
        SettingRow("المحفوظات", Icons.Outlined.BookmarkBorder, onClick = { vm.push(Route.Saved) }) {}
        SettingRow("حول التطبيق", Icons.Outlined.Info) { Text("1.0.0", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.height(16.dp))
        TextButton({ confirm = true }, Modifier.padding(horizontal = 8.dp)) { Text("تسجيل الخروج", color = Red, fontWeight = FontWeight.Bold) }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, title = { Text("تسجيل الخروج") }, text = { Text("هل تريد تسجيل الخروج من حساب ${me.username}؟") },
        confirmButton = { TextButton({ confirm = false; vm.logout() }) { Text("خروج", color = Red) } },
        dismissButton = { TextButton({ confirm = false }) { Text("إلغاء") } },
    )
    if (pwDialog) ChangePasswordDialog(vm) { pwDialog = false }
}

@Composable
private fun ChangePasswordDialog(vm: AppVM, close: () -> Unit) {
    val me = vm.me ?: return
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = close, title = { Text("تغيير كلمة السر") },
        text = {
            Column {
                AppField(old, { old = it; err = null }, "كلمة السر الحالية", password = true)
                Spacer(Modifier.height(8.dp))
                AppField(new, { new = it; err = null }, "كلمة السر الجديدة", password = true)
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton({
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { vm.repo.checkPassword(me.id, old) }
                    when {
                        !ok -> err = "كلمة السر الحالية غير صحيحة"
                        new.length < 6 -> err = "كلمة السر الجديدة قصيرة"
                        else -> { withContext(Dispatchers.IO) { vm.repo.setPassword(me.id, new) }; close() }
                    }
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(close) { Text("إلغاء") } },
    )
}

@Composable
private fun SettingRow(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null); Spacer(Modifier.width(16.dp)); Text(title, Modifier.weight(1f), fontSize = 15.sp); trailing()
    }
}
