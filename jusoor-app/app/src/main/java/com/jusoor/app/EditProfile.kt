package com.jusoor.app

import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val IGBLUE = Color(0xFF7C8CFF)

@Composable
private fun IgBox(label: String, value: String, onChange: ((String) -> Unit)?, multi: Boolean = false, ltr: Boolean = false, trail: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.dp, pal.line, RoundedCornerShape(18.dp)).then(if (onClick != null) Modifier.tap(onClick) else Modifier).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).heightIn(min = 42.dp), verticalArrangement = Arrangement.Center) {
            T(label, 12.sp, 400, pal.m, lh = 1.3f)
            if (onChange != null) BasicTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = !multi, minLines = if (multi) 2 else 1,
                textStyle = TextStyle(fontFamily = Cairo, fontSize = 15.sp, color = pal.t, textDirection = if (ltr) androidx.compose.ui.text.style.TextDirection.Ltr else androidx.compose.ui.text.style.TextDirection.Content), cursorBrush = SolidColor(pal.t))
            else T(value.ifEmpty { " " }, 15.sp, 500, lh = 1.4f)
        }
        trail?.invoke()
    }
}

@Composable
private fun LinkRow(title: String, sub: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().tap(onClick).padding(vertical = 14.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) { T(title, 19.sp, 700, lh = 1.3f); if (sub.isNotEmpty()) T(sub, 16.sp, 400, pal.m, lh = 1.5f) }
        T(action, 17.sp, 400, pal.m, lh = 1.3f)
    }
}

@Composable
fun EditProfileScreen() {
    val a = Store.m()
    var name by remember { mutableStateOf(a.name) }
    var bio by remember { mutableStateOf(a.bio) }
    var link by remember { mutableStateOf(a.link) }
    var pron by remember { mutableStateOf(a.extra["pron"] ?: "") }
    var gender by remember { mutableStateOf(a.extra["gender"] ?: "أفضّل عدم الرد") }
    var ai by remember { mutableStateOf(a.extra["ailabel"] == "1") }
    var gmenu by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) saveUriImage(u, 600)?.let { a.avatar = it; a.extra["avset"] = "1"; Store.save() } }
    var hnd by remember { mutableStateOf(a.handle) }
    fun save() { val nm = name; val h = hnd; Store.changeHandle(h) { err -> if (err != null) Store.toast(err) else { a.name = nm.ifBlank { a.name }; a.bio = bio; a.link = link; a.extra["pron"] = pron; a.extra["gender"] = gender; a.extra["ailabel"] = if (ai) "1" else "0"; Store.save(); if (Cloud.enabled) Store.scope.launch { Cloud.saveProfile(a) }; Store.back(); Store.toast("تم حفظ التغييرات") } } }
    fun saveOld() { a.name = name.ifBlank { a.name }; a.bio = bio; a.link = link; a.extra["pron"] = pron; a.extra["gender"] = gender; a.extra["ailabel"] = if (ai) "1" else "0"; Store.save(); if (Cloud.enabled) Store.scope.launch { Cloud.saveProfile(a) }; Store.back(); Store.toast("تم حفظ التغييرات") }
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("arrowL", { Store.back() }, 28.dp)
            T("تعديل الملف الشخصي", 18.sp, 800, modifier = Modifier.weight(1f).padding(horizontal = 6.dp), lh = 1.3f)
            Box(Modifier.tap(::save).padding(12.dp)) { T("تم", 16.sp, 800, IGBLUE, lh = 1.2f) }
        }
        Divider()
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(a.avatar, 72.dp, Modifier.tap { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                    Box(Modifier.size(72.dp).clip(CircleShape).background(Color(0xFF0B0B3B)).tap { Store.toast("صانع الأفاتار قريباً") }, contentAlignment = Alignment.Center) { Ic("smile", 32.dp, Color(0xFF3B3BFF)) }
                }
                T("تعديل الصورة أو الأفاتار", 15.sp, 800, IGBLUE, Modifier.padding(top = 14.dp).tap { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, lh = 1.3f)
            }
            IgBox("الاسم", name, { name = it })
            IgBox("اسم المستخدم", hnd, { hnd = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(20) }, ltr = true)
            IgBox("الضمائر", pron, { pron = it })
            IgBox("السيرة الذاتية", bio, { if (it.length <= 150) bio = it }, multi = true)
            LinkRow("الروابط", "", if (link.isEmpty()) "إضافة رابط" else link) { Store.toast("اكتب الرابط بالحقل أدناه") }
            if (link.isNotEmpty() || true) IgBox("رابط / موقع", link, { link = it }, ltr = true)
            LinkRow("البانرات", "إضافة موسيقى وملفات شخصية وغيرها.", "إضافة بانرات") { Store.toast("البانرات قريباً") }
            Box {
                IgBox("الجنس", gender, null, trail = { Ic("chevL", 20.dp, pal.m, modifier = Modifier.padding(start = 4.dp)) }, onClick = { gmenu = !gmenu })
            }
            if (gmenu) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.s1)) {
                listOf("ذكر", "أنثى", "مخصص", "أفضّل عدم الرد").forEach { g -> Box(Modifier.fillMaxWidth().tap { gender = g; gmenu = false }.padding(16.dp)) { T(g, 15.sp, if (g == gender) 800 else 500) } }
            }
            LinkRow("إعادة ترتيب الشبكة", "", "") { Store.toast("اسحب المنشورات لترتيبها قريباً") }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    T("ملف شخصي تم إنشاؤه بواسطة الذكاء الاصطناعي", 15.sp, 700, lh = 1.4f)
                    T("أضف هذه التسمية إذا كان ملفك الشخصي يعرض شخصًا تم إنشاؤه بواسطة الذكاء الاصطناعي.", 12.sp, 400, pal.m, lh = 1.5f)
                }
                Toggle(ai) { ai = it }
            }
            Divider()
            T(if (a.extra["pro"] == "1") "حسابك احترافي ✓" else "تبديل إلى حساب احترافي", 15.sp, 600, IGBLUE, Modifier.fillMaxWidth().tap { if (a.extra["pro"] != "1") Store.go("pro") }.padding(vertical = 12.dp), lh = 1.3f)
            Divider()
            PbgPicker()
            T("إعدادات المعلومات الشخصية", 15.sp, 600, IGBLUE, Modifier.fillMaxWidth().tap { Store.go("setgroup", "account") }.padding(vertical = 12.dp), lh = 1.3f)
            Spacer(Modifier.height(30.dp).navigationBarsPadding())
        }
    }
}

@Composable
fun ProScreen() {
    val a = Store.m()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            T("تبديل إلى الحساب الاحترافي", 19.sp, 600, modifier = Modifier.weight(1f).padding(horizontal = 14.dp), lh = 1.3f)
            IconBtn("x", { Store.back() }, 30.dp)
        }
        Divider()
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
            Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) { Avatar(a.avatar, 130.dp) }
            T("الحصول على المزيد من الأدوات والتبديل مجانًا", 29.sp, 800, lh = 1.45f, modifier = Modifier.padding(bottom = 22.dp))
            listOf(
                Triple("activity", "رؤى الوصول", "تعرف على المحتوى الأكثر جذبًا للانتباه وأفضل الأوقات للنشر."),
                Triple("star", "تشغيل الإعلانات", "يمكنك عرض المحتوى الذي تقدمه على المزيد من الأشخاص وجذبهم إلى ملفك الشخصي أو موقعك على الويب لتعزيز الوعي بالعلامة التجارية وزيادة المبيعات."),
                Triple("tag", "الحصول على العوائد", "يمكنك ربح أموال عندما تصبح مؤهلاً للاشتراكات والهدايا وغيرها."),
            ).forEach { (ic, t, s) -> Row(Modifier.padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Ic(ic, 32.dp, pal.t); Column { T(t, 21.sp, 700, lh = 1.3f); T(s, 17.sp, 400, pal.m, lh = 1.55f) } } }
        }
        Divider()
        Box(Modifier.navigationBarsPadding().padding(14.dp)) { Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xFF4F5BFF)).pressScale({ a.extra["pro"] = "1"; Store.save(); Store.back(); Store.toast("تم التبديل إلى حساب احترافي ✓") }, 0.97f), contentAlignment = Alignment.Center) { T("التالي", 20.sp, 800, Color.White, lh = 1.2f) } }
    }
}
