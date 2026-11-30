package com.gramly.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Row2(icon: ImageVector?, title: String, sub: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = Accent); Spacer(Modifier.width(16.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            if (sub != null) Text(sub, fontSize = 12.sp, color = Muted)
        }
        trailing()
    }
}

@Composable
private fun Chevron() = Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Muted)

@Composable
private fun ToggleRow(vm: AppVM, key: String, title: String, sub: String? = null, def: Boolean = true, onChange: (Boolean) -> Unit = {}) {
    var on by remember { mutableStateOf(vm.flag(key, def)) }
    Row2(null, title, sub) { Switch(on, { on = it; vm.setFlag(key, it); onChange(it) }) }
}

@Composable
private fun Page(vm: AppVM, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        ScreenBar(title, { vm.pop() })
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SettingsScreen(vm: AppVM) {
    var q by remember { mutableStateOf("") }
    val items = listOf(
        Triple("الحساب", Icons.Outlined.Person, Route.EditProfile as Route), Triple("الخصوصية", Icons.Outlined.Lock, Route.Privacy as Route),
        Triple("الأمان", Icons.Outlined.Shield, Route.Security as Route), Triple("الإشعارات", Icons.Outlined.Notifications, Route.NotifSettings as Route),
        Triple("المحفوظات", Icons.Outlined.BookmarkBorder, Route.Saved as Route), Triple("المظهر", Icons.Outlined.Palette, Route.Appearance as Route),
        Triple("حول التطبيق", Icons.Outlined.Info, Route.About as Route),
    )
    Page(vm, "الإعدادات") {
        SearchBox(q, { q = it }, "ابحث في الإعدادات", Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
        items.filter { q.isBlank() || it.first.contains(q) }.forEach { (t, ic, r) -> Row2(ic, t, onClick = { vm.push(r) }) { Chevron() } }
        Row2(Icons.Outlined.Language, "اللغة", onClick = null) { Text("العربية", color = Muted, fontSize = 13.sp) }
        Row2(Icons.AutoMirrored.Outlined.HelpOutline, "المساعدة", onClick = null) { Text("قريبا", color = Muted, fontSize = 13.sp) }
    }
}

@Composable
fun PrivacyScreen(vm: AppVM) {
    val me = vm.me ?: return
    Page(vm, "الخصوصية") {
        ToggleRow(vm, "private_${me.id}", "حساب خاص", "عندما يكون حسابك خاصا، يرى منشوراتك المتابعون فقط.", def = me.isPrivate) {
            vm.io { vm.repo.setPrivate(me.id, it) }; vm.refreshMe()
        }
        ToggleRow(vm, "activity_status", "إظهار حالة النشاط", "السماح للآخرين برؤية أنك متصل الآن.")
        ToggleRow(vm, "allow_mentions", "السماح بالإشارات", "السماح للآخرين بالإشارة إليك في منشوراتهم.")
        ToggleRow(vm, "allow_messages", "السماح بالرسائل من الجميع", "إن عطلتها فسيراسلك من تتابعهم فقط.")
        Text("هذه الإعدادات محفوظة على هذا الجهاز فقط في النسخة الحالية.", Modifier.padding(16.dp), color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun SecurityScreen(vm: AppVM) {
    val me = vm.me ?: return
    var pwDialog by remember { mutableStateOf(false) }
    var outDialog by remember { mutableStateOf(false) }
    Page(vm, "الأمان") {
        Row2(Icons.Outlined.Key, "تغيير كلمة المرور", onClick = { pwDialog = true }) { Chevron() }
        Row2(Icons.Outlined.PhoneAndroid, "الأجهزة المسجلة", "هذا الجهاز · الآن")
        Row2(Icons.Outlined.VerifiedUser, "المصادقة الثنائية", "تتطلب خادما، وستتوفر لاحقا")
        Row2(Icons.Outlined.Logout, "تسجيل الخروج من هذا الجهاز", onClick = { outDialog = true }) { Chevron() }
    }
    if (pwDialog) ChangePasswordDialog(vm, me.id) { pwDialog = false }
    if (outDialog) LogoutDialog(vm) { outDialog = false }
}

@Composable
fun NotifSettingsScreen(vm: AppVM) {
    Page(vm, "الإشعارات") {
        ToggleRow(vm, "n_likes", "الإعجابات")
        ToggleRow(vm, "n_comments", "التعليقات")
        ToggleRow(vm, "n_follows", "المتابعون الجدد")
        ToggleRow(vm, "n_messages", "الرسائل")
        Text("الإشعارات داخل التطبيق فقط. إشعارات الدفع تحتاج خادما.", Modifier.padding(16.dp), color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun AppearanceScreen(vm: AppVM) {
    var light by remember { mutableStateOf(AppTheme.light) }
    Page(vm, "المظهر") {
        Row2(Icons.Outlined.DarkMode, "الوضع الداكن") { Switch(!light, { light = !it; vm.setLight(!it) }) }
        Row2(Icons.Outlined.LightMode, "الوضع الفاتح") { Switch(light, { light = it; vm.setLight(it) }) }
        Row2(Icons.Outlined.Palette, "لون التمييز", "بنفسجي") {
            Box(Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(accentBrush))
        }
    }
}

@Composable
fun AboutScreen(vm: AppVM) {
    var info by remember { mutableStateOf<Pair<String, String>?>(null) }
    var outDialog by remember { mutableStateOf(false) }
    Page(vm, "حول التطبيق") {
        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LogoMark(84.dp); Spacer(Modifier.height(10.dp)); Wordmark(26)
            Text("الإصدار 1.0.0", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Row2(null, "شروط الاستخدام", onClick = { info = "شروط الاستخدام" to "نص تجريبي: استخدامك للتطبيق يعني موافقتك على احترام الآخرين وعدم نشر محتوى مخالف. يجب استبدال هذا النص بشروط قانونية معتمدة قبل النشر العام." }) { Chevron() }
        Row2(null, "سياسة الخصوصية", onClick = { info = "سياسة الخصوصية" to "نص تجريبي: بيانات هذه النسخة محفوظة على جهازك فقط ولا تُرسل إلى أي خادم. يجب استبدال هذا النص بسياسة معتمدة قبل النشر العام." }) { Chevron() }
        Row2(null, "اتصل بنا", onClick = { info = "اتصل بنا" to "لم تتم إضافة بريد دعم رسمي بعد." }) { Chevron() }
        Box(Modifier.padding(16.dp)) { OutlineButton("تسجيل الخروج", Modifier.fillMaxWidth(), color = Red) { outDialog = true } }
    }
    info?.let { (t, b) -> AlertDialog({ info = null }, title = { Text(t) }, text = { Text(b) }, confirmButton = { TextButton({ info = null }) { Text("إغلاق") } }) }
    if (outDialog) LogoutDialog(vm) { outDialog = false }
}

@Composable
private fun LogoutDialog(vm: AppVM, close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close, title = { Text("تسجيل الخروج") }, text = { Text("هل تريد تسجيل الخروج من حسابك؟") },
        confirmButton = { TextButton({ close(); vm.logout() }) { Text("خروج", color = Red) } },
        dismissButton = { TextButton(close) { Text("إلغاء") } },
    )
}

@Composable
private fun ChangePasswordDialog(vm: AppVM, userId: Long, close: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = close, title = { Text("تغيير كلمة المرور") },
        text = {
            Column {
                AppField(old, { old = it; err = null }, "كلمة المرور الحالية", password = true)
                Spacer(Modifier.height(8.dp))
                AppField(new, { new = it; err = null }, "كلمة المرور الجديدة", password = true)
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton({
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { vm.repo.checkPassword(userId, old) }
                    when {
                        !ok -> err = "كلمة المرور الحالية غير صحيحة"
                        new.length < 6 -> err = "كلمة المرور الجديدة قصيرة"
                        else -> { withContext(Dispatchers.IO) { vm.repo.setPassword(userId, new) }; close() }
                    }
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(close) { Text("إلغاء") } },
    )
}
