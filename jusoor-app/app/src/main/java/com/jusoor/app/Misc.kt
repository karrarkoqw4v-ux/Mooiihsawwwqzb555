package com.jusoor.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NewPostScreen() {
    val a = Store.m()
    var img by remember { mutableStateOf("") }
    var cap by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) }
    var br by remember { mutableFloatStateOf(1f) }
    var ct by remember { mutableFloatStateOf(1f) }
    var st by remember { mutableFloatStateOf(1f) }
    var tool by remember { mutableIntStateOf(0) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) saveUriImage(u)?.let { img = it } }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) saveBitmapImage(b)?.let { img = it } }
    fun publish() {
        val p = Post("m${System.currentTimeMillis()}", "me", img, cap.ifBlank { "منشور جديد" }, place, 0, "الآن", "تصوير", 0, 1.1f, emptyList(), filter, br, ct, st)
        a.posts.add(0, p); Store.save(); Store.tab("profile"); Store.toast("تم نشر المنشور 🎉")
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("منشور جديد", right = { if (img.isNotEmpty()) Btn("نشر", ::publish, style = "p", small = true) })
        if (img.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val pulse by rememberInfiniteTransition(label = "p").animateFloat(1f, 1.08f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "p")
                Box(Modifier.size(110.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.clip(CircleShape).background(pal.s1), contentAlignment = Alignment.Center) { Ic("image", 50.dp, pal.t) }
                Spacer(Modifier.height(18.dp)); T("شارك لحظتك", 22.sp, 800); T("اختر صورة من المعرض أو التقط صورة جديدة", 14.sp, 400, pal.m, Modifier.padding(bottom = 22.dp))
                Btn("اختيار من المعرض", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth(), "p", "image")
                Spacer(Modifier.height(10.dp))
                Btn("التقاط صورة", { cam.launch(null) }, Modifier.fillMaxWidth(), "s", "camera")
                Spacer(Modifier.height(10.dp))
                T("أو جرّب صورة جاهزة", 13.sp, 400, pal.m, Modifier.padding(top = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) { items(Imgs.scenes.take(8)) { s -> Photo(s, Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).pressScale({ img = s }, 0.9f)) } }
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Photo(img, Modifier.fillMaxWidth().aspectRatio(1f), filter = postFilter(filter, br, ct, st))
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) { listOf("فلاتر", "تعديل").forEachIndexed { i, n -> Chip(n, tool == i) { tool = i } } }
                if (tool == 0) LazyRow(contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(FILTERS.size) { i -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressScale({ filter = i }, 0.92f)) {
                        Photo(img, Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).border(if (filter == i) 2.dp else 0.dp, pal.t, RoundedCornerShape(12.dp)), filter = postFilter(i, 1f, 1f, 1f)); T(FILTERS[i], 12.sp, if (filter == i) 800 else 400, modifier = Modifier.padding(top = 4.dp)) } }
                } else Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                    Sl("السطوع", br, 0.6f..1.4f) { br = it }; Sl("التباين", ct, 0.6f..1.5f) { ct = it }; Sl("التشبع", st, 0f..2f) { st = it }
                }
                Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(cap, { cap = it }, "اكتب تعليقاً...", singleLine = false, minLines = 3)
                    Field(place, { place = it }, "إضافة موقع", "pin")
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun Sl(label: String, v: Float, r: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        T(label, 14.sp, 600, modifier = Modifier.width(64.dp))
        Slider(v, onChange, Modifier.weight(1f), valueRange = r, colors = SliderDefaults.colors(thumbColor = pal.t, activeTrackColor = pal.t, inactiveTrackColor = pal.s2))
    }
}

@Composable
fun SettingsScreen() {
    val a = Store.m()
    val s = a.settings
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar("الإعدادات")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(a.avatar, 56.dp); Column { T(a.name, 16.sp, 800); T("@${a.handle}", 13.sp, 400, pal.m) }
            }
            Section("الحساب")
            Item("edit", "تعديل الملف الشخصي") { Store.go("editprofile") }
            Item("bookmark", "المحفوظات") { Store.go("saved") }
            Item("activity", "حالة النشاط") { Store.go("activity") }
            Item("userplus", "طلبات المتابعة", "${a.reqs - a.reqDone.size}") { Store.go("requests") }
            Section("المظهر")
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("midnight" to "داكن", "navy" to "أزرق", "light" to "فاتح").forEach { (k, n) -> Chip(n, s.theme == k) { s.theme = k; Store.save() } }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("بطاقات", s.layout == "cards") { s.layout = "cards"; Store.save() }; Chip("شبكة", s.layout == "grid") { s.layout = "grid"; Store.save() }
            }
            Section("الخصوصية والإشعارات")
            listOf("private" to "حساب خاص", "nLikes" to "إشعارات الإعجابات", "nMsgs" to "إشعارات الرسائل", "nNew" to "منشورات جديدة").forEach { (k, n) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { T(n, 15.sp, 500, modifier = Modifier.weight(1f)); Toggle(s.on(k, k != "private")) { s.flags[k] = it; Store.save() } }
            }
            Item("ban", "الحسابات المحظورة") { Store.go("blocked") }
            Section("الدعم")
            Item("help", "المساعدة") { Store.go("help") }
            Item("info", "عن جسور", "2.0") { Store.toast("جسور — تطبيق تواصل اجتماعي") }
            Spacer(Modifier.height(10.dp))
            Btn("تسجيل الخروج", { confirm = true }, Modifier.fillMaxWidth(), "s", "logout")
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirm) Box(Modifier.fillMaxSize().background(Color(0xAA000000)).tap { confirm = false }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp).clip(RoundedCornerShape(20.dp)).background(pal.s1).tap {}.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("تسجيل الخروج؟", 18.sp, 800); T("تقدر ترجع بأي وقت.", 14.sp, 400, pal.m); Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Btn("إلغاء", { confirm = false }, Modifier.weight(1f), "s", small = true); Btn("خروج", { confirm = false; Store.logout() }, Modifier.weight(1f), "p", small = true) }
        }
    }
}

@Composable fun Section(t: String) = T(t, 13.sp, 700, pal.m, Modifier.padding(top = 16.dp, bottom = 4.dp))

@Composable
fun Item(icon: String, text: String, trail: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressScale(onClick, 0.98f).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Ic(icon, 23.dp); T(text, 15.5.sp, 500, modifier = Modifier.weight(1f)); if (trail.isNotEmpty()) T(trail, 13.sp, 400, pal.m); Ic("chevL", 18.dp, pal.m)
    }
}

@Composable
fun NotifsScreen() {
    val a = Store.m()
    val items = listOf(
        Triple("ahmed", "أعجب بصورتك", "منذ 5 دقائق"), Triple("noor", "علّقت: ما شاء الله إبداع!", "منذ 20 دقيقة"), Triple("sara", "بدأت بمتابعتك", "منذ ساعة"),
        Triple("karar", "ذكرك في تعليق", "منذ ساعتين"), Triple("mohammed", "أعجب بـ 3 من منشوراتك", "أمس"), Triple("yasmin", "شاركت منشورك", "أمس"), Triple("mustafa", "بدأ بمتابعتك", "منذ 3 أيام"),
    )
    Column(Modifier.fillMaxSize()) {
        TopBar("الإشعارات")
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp)) {
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.s1).pressScale({ Store.go("requests") }, 0.98f).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(pal.s2), contentAlignment = Alignment.Center) { Ic("userplus", 24.dp) }
                    Column(Modifier.weight(1f)) { T("طلبات المتابعة", 15.sp, 700); T("${a.reqs - a.reqDone.size} طلب جديد", 13.sp, 400, pal.m) }; Ic("chevL", 18.dp, pal.m)
                }
                T("الأحدث", 16.sp, 800, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
            }
            items(items.size) { i ->
                val (u, t, tm) = items[i]; val p = person(u)
                Enter(i.coerceAtMost(6)) { Row(Modifier.fillMaxWidth().pressScale({ Store.go("profile", u) }, 0.985f).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(p.av, 48.dp)
                    Column(Modifier.weight(1f)) { Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(p.first, 14.5.sp, 800); T(t, 14.5.sp, 400, modifier = Modifier.weight(1f, false)) }; T(tm, 12.sp, 400, pal.m) }
                    if (i % 3 != 2) Photo(POSTS[i].img, Modifier.size(46.dp).clip(RoundedCornerShape(8.dp))) else FollowBtn(u)
                } }
            }
        }
    }
}

@Composable
fun RequestsScreen() {
    val a = Store.m()
    val ps = PEOPLE.filter { a.reqDone[it.id] != true }
    Column(Modifier.fillMaxSize()) {
        TopBar("طلبات المتابعة")
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp)) {
            items(ps, key = { it.id }) { p ->
                Box(Modifier.animateItem()) { PersonRow(p, right = { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Btn("قبول", { a.reqDone[p.id] = true; Store.save(); Store.toast("تم قبول الطلب") }, style = "p", small = true)
                    Btn("حذف", { a.reqDone[p.id] = true; Store.save() }, style = "s", small = true) } }) }
            }
            if (ps.isEmpty()) item { Empty("userplus", "لا توجد طلبات") }
        }
    }
}

@Composable
fun BlockedScreen() {
    val a = Store.m()
    val ps = PEOPLE.filter { a.blocked[it.id] == true }
    Column(Modifier.fillMaxSize()) {
        TopBar("الحسابات المحظورة")
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp)) {
            items(ps, key = { it.id }) { p -> PersonRow(p, right = { Btn("إلغاء الحظر", { a.blocked.remove(p.id); Store.save() }, style = "s", small = true) }) }
            if (ps.isEmpty()) item { Empty("ban", "لا توجد حسابات محظورة") }
        }
    }
}

@Composable
fun ActivityScreen() {
    val s = Store.m().settings
    Column(Modifier.fillMaxSize()) {
        TopBar("حالة النشاط")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { T("إظهار حالة النشاط", 16.sp, 700, modifier = Modifier.weight(1f)); Toggle(s.on("showActive")) { s.flags["showActive"] = it; Store.save() } }
            T("عند التفعيل، يشوف أصدقاءك إذا كنت متصل الحين أو آخر مرة استخدمت فيها التطبيق. إذا أوقفتها ما راح تشوف حالة غيرك.", 13.5.sp, 400, pal.m)
        }
    }
}

@Composable
fun HelpScreen() {
    var open by remember { mutableIntStateOf(-1) }
    val faq = listOf("كيف أغيّر صورتي؟" to "من ملفك الشخصي ← تعديل الملف الشخصي ← اضغط على الصورة.", "كيف أحذف منشور؟" to "اضغط على النقاط الثلاث فوق منشورك ثم حذف.", "كيف أحظر شخص؟" to "افتح ملفه ← النقاط الثلاث ← حظر.", "هل بياناتي محفوظة؟" to "بياناتك محفوظة على جهازك فقط في هذه النسخة.")
    Column(Modifier.fillMaxSize()) {
        TopBar("المساعدة")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            faq.forEachIndexed { i, (q, an) ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(pal.s1).pressScale({ open = if (open == i) -1 else i }, 0.99f).padding(14.dp).animateContentSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) { T(q, 15.sp, 700, modifier = Modifier.weight(1f)); val r by animateFloatAsState(if (open == i) 90f else 0f, label = "r"); Box(Modifier.graphicsLayer { rotationZ = r }) { Ic("chevL", 18.dp, pal.m) } }
                    if (open == i) T(an, 14.sp, 400, pal.m, Modifier.padding(top = 8.dp))
                }
            }
            Spacer(Modifier.height(16.dp)); Btn("الإبلاغ عن مشكلة", { Store.toast("شكراً، تم إرسال ملاحظتك") }, Modifier.fillMaxWidth(), "p", "info")
        }
    }
}
