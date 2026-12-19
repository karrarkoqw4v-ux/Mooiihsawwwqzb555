package com.jusoor.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun finishOnboard() { Store.m().onboarded = true; Store.save(); Store.replace("home") }
fun skipOnboard(cur: String) = when (cur) { "interests" -> Store.go("setup"); "setup" -> Store.go("friends"); "friends" -> Store.go("custom"); else -> finishOnboard() }

@Composable
fun OnbHeader(step: Int, cur: String, inline: Boolean = true) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(pal.s1).pressScale({ Store.back() }, 0.88f), contentAlignment = Alignment.Center) { Ic("chevR", 22.dp) }
        if (inline) Box(Modifier.weight(1f)) { Dots(4, step) } else Spacer(Modifier.weight(1f))
        T("تخطي", 14.sp, 600, pal.m, Modifier.tap { skipOnboard(cur) }.padding(10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterestsScreen() {
    val a = Store.m()
    Column(Modifier.fillMaxSize()) {
        OnbHeader(0, "interests")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp)) {
            Enter(0) { T("شنو يلهمك؟", 28.sp, 900) }
            Enter(1) { T("اختر ٣ مواضيع أو أكثر حتى نخصص لك الصفحة الرئيسية. تقدر تغيّرها بأي وقت.", 14.5.sp, 400, pal.m, Modifier.padding(bottom = 18.dp)) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                TOPICS.forEachIndexed { i, (e, n) ->
                    val on = a.topics.contains(i)
                    val bg by animateColorAsState(if (on) pal.t else pal.s1, label = "t")
                    val fg by animateColorAsState(if (on) pal.onBtn else pal.t, label = "t2")
                    Enter(i / 2 + 2) {
                        Row(
                            Modifier.clip(CircleShape).background(bg).border(1.dp, if (on) pal.t else pal.line, CircleShape)
                                .pressScale({ if (on) a.topics.remove(i) else a.topics.add(i); Store.save() }, 0.92f).padding(horizontal = 15.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically
                        ) { T(e, 16.sp); T(n, 14.5.sp, if (on) 700 else 500, fg); if (on) Box(Modifier.size(20.dp).clip(CircleShape).background(pal.onBtn), contentAlignment = Alignment.Center) { Ic("check", 12.dp, pal.t, sw = 3f) } }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(22.dp)).background(pal.s1).border(1.dp, pal.line, RoundedCornerShape(22.dp)).padding(14.dp), horizontalAlignment = Alignment.Start) {
            Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row { listOf("a1", "a2", "a3").forEachIndexed { i, k -> Box(Modifier.offset(x = (i * 10).dp).border(1.5.dp, pal.s1, CircleShape)) { Avatar(k, 24.dp) } } }
                Spacer(Modifier.width(10.dp)); T("${a.topics.size} مواضيع مختارة", 13.sp, 400, pal.m)
            }
            Btn("متابعة (${a.topics.size})", { Store.go("setup") }, Modifier.fillMaxWidth(), "p", "arrowL", enabled = a.topics.size >= 3)
        }
        Spacer(Modifier.navigationBarsPadding().height(8.dp))
    }
}

@Composable
fun SetupScreen(edit: Boolean = false) {
    val a = Store.m()
    var name by remember { mutableStateOf(a.name) }
    var bio by remember { mutableStateOf(a.bio) }
    var link by remember { mutableStateOf(a.link) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) saveUriImage(u, 600)?.let { a.avatar = it; a.extra["avset"] = "1"; Store.save() } }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) saveBitmapImage(b, 600)?.let { a.avatar = it; a.extra["avset"] = "1"; Store.save() } }
    fun done() { a.name = name.ifBlank { a.name }; a.bio = bio; a.link = link; Store.save(); if (edit) { Store.back(); Store.toast("تم حفظ التغييرات") } else Store.go("friends") }
    Column(Modifier.fillMaxSize().imePadding()) {
        if (edit) TopBar("تعديل الملف الشخصي") else { OnbHeader(1, "setup", false); Box(Modifier.padding(horizontal = 20.dp)) { Dots(4, 2) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!edit) { Enter(0) { T("جهّز ملفك الشخصي", 28.sp, 900) }; Enter(1) { T("أضف صورة ونبذة حتى يتعرف عليك أصدقاؤك", 14.5.sp, 400, pal.m, Modifier.padding(bottom = 10.dp)) } }
            Spacer(Modifier.height(12.dp))
            Enter(2) {
                Box(Modifier.size(148.dp).pressScale({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, 0.96f), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().border(3.dp, Brush.sweepGradient(listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFD946EF), Color(0xFF6366F1), Color(0xFFF59E0B))), CircleShape))
                    if (a.extra["avset"] == "1" || edit) Avatar(a.avatar, 130.dp) else Box(Modifier.size(130.dp).clip(CircleShape).background(pal.s1).border(1.dp, pal.line, CircleShape), contentAlignment = Alignment.Center) { Ic("user", 72.dp, pal.m, sw = 1.4f) }
                    Box(Modifier.align(Alignment.BottomEnd).size(38.dp).clip(CircleShape).background(pal.t), contentAlignment = Alignment.Center) { Ic("plus2", 20.dp, pal.onBtn, sw = 2.6f) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("التقط صورة", { cam.launch(null) }, Modifier.weight(1f), "s", "camera", small = true)
                Btn("من المعرض", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), "s", "image", small = true)
            }
            Spacer(Modifier.height(14.dp))
            Field(name, { name = it }, "الاسم", trailing = { Ic("edit", 20.dp, pal.m) }, label = "الاسم المعروض")
            Spacer(Modifier.height(10.dp))
            Field(bio, { if (it.length <= 150) bio = it }, "اكتب نبذة عنك...", singleLine = false, minLines = 3, label = "النبذة")
            T("${bio.length}/150", 12.sp, 400, pal.m, Modifier.align(Alignment.End).padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            Field(link, { link = it }, "yoursite.com أو رابط حساب", "link", ltr = true, label = "إضافة رابط / موقع")
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp, 10.dp)) { Btn(if (edit) "حفظ" else "إكمال الإعداد", ::done, Modifier.fillMaxWidth(), "p", if (edit) null else "arrowL", pill = true) }
    }
}

@Composable
fun FriendsScreen() {
    val a = Store.m()
    Column(Modifier.fillMaxSize()) {
        OnbHeader(2, "friends", false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp)) {
            Enter(0) { T("لاقي أصدقاءك", 28.sp, 900) }
            Enter(1) { T("تواصل وياهم حتى تشوف صورهم", 14.5.sp, 400, pal.m, Modifier.padding(bottom = 14.dp)) }
            listOf(Triple("contacts", "مزامنة جهات الاتصال", "لاقي أصدقاءك من دفتر الهاتف"), Triple("facebook", "الربط مع فيسبوك", "شوف من أصدقاءك فيسبوك موجود")).forEachIndexed { i, (k, t, s) ->
                val on = a.settings.on("c_$k", false)
                Enter(i + 2) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(14.dp)).background(pal.s1).border(1.dp, pal.line, RoundedCornerShape(14.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(if (k == "facebook") Color(0xFF1877F2) else pal.s2), contentAlignment = Alignment.Center) {
                            if (k == "facebook") FacebookLogo(44.dp) else Ic("book", 22.dp)
                        }
                        Column(Modifier.weight(1f)) { T(t, 15.sp, 700); T(s, 12.5.sp, 400, pal.m) }
                        Btn(if (on) "تم الربط" else "ربط", { a.settings.flags["c_$k"] = !on; Store.save(); Store.toast(if (!on) "تم الربط (تجريبي)" else "أُلغي الربط") }, style = if (on) "s" else "p", small = true)
                    }
                }
            }
            T("مقترحات إلك", 17.sp, 800, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            PEOPLE.take(6).forEachIndexed { i, p -> Enter(i + 4) { PersonRow(p, sub = "${fmtK(p.followers)} متابع", right = { FollowBtn(p.id) }) } }
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp, 10.dp)) { Btn("المتابعة إلى الصفحة الرئيسية", { Store.go("custom") }, Modifier.fillMaxWidth(), "p", "arrowL") }
    }
}

@Composable
fun CustomScreen() {
    val s = Store.m().settings
    Column(Modifier.fillMaxSize()) {
        OnbHeader(3, "custom", false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Enter(0) { T("خصّص واجهتك", 28.sp, 900) }
            Enter(1) { T("اختر الطريقة اللي تحب تشوف فيها صفحتك", 14.5.sp, 400, pal.m) }
            Enter(2) {
                Card2("شكل الصفحة الرئيسية", "الشكل المفضل لعرض المنشورات") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OptBox("بطاقات كاملة", s.layout == "cards", { s.layout = "cards"; Store.save() }, Modifier.weight(1f)) { Photo("s1", Modifier.width(54.dp).height(68.dp).clip(RoundedCornerShape(6.dp))) }
                        OptBox("شبكة مدمجة", s.layout == "grid", { s.layout = "grid"; Store.save() }, Modifier.weight(1f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { repeat(2) { r -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(2) { c -> Photo("s${r * 2 + c + 3}", Modifier.size(32.dp).clip(RoundedCornerShape(4.dp))) } } } }
                        }
                    }
                }
            }
            Enter(3) {
                Card2("الوضع", "مظهر التطبيق") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("midnight" to "منتصف الليل (داكن)", "navy" to "أزرق", "light" to "فاتح").forEach { (k, n) -> Chip(n, s.theme == k, check = true) { s.theme = k; Store.save() } }
                    }
                }
            }
            Enter(4) {
                Card2("تفضيلات الإشعارات", "ابقَ مطلعاً") {
                    ToggleRow("منشورات جديدة ممن تتابعهم", s.on("nNew")) { s.flags["nNew"] = it; Store.save() }
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("ملخص أسبوعي وأبرز المواضيع", s.on("nWeekly")) { s.flags["nWeekly"] = it; Store.save() }
                }
            }
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp, 10.dp)) { Btn("حفظ وفتح الصفحة الرئيسية", { finishOnboard() }, Modifier.fillMaxWidth(), "p", "arrowL") }
    }
}

@Composable
fun Card2(title: String, sub: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.s1).border(1.dp, pal.line, RoundedCornerShape(16.dp)).padding(14.dp)) {
        T(title, 16.sp, 800); T(sub, 13.sp, 400, pal.m, Modifier.padding(bottom = 12.dp)); content()
    }
}

@Composable
fun OptBox(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val bc by animateColorAsState(if (on) pal.t else pal.line, label = "o")
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(pal.s2).border(if (on) 2.dp else 1.dp, bc, RoundedCornerShape(14.dp)).pressScale(onClick, 0.96f).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box { content(); if (on) Box(Modifier.align(Alignment.TopEnd).offset(x = 22.dp, y = (-4).dp).size(24.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Ic("check", 14.dp, Color.Black, sw = 3f) } }
        T(label, 13.5.sp, if (on) 800 else 500)
    }
}

@Composable
fun ToggleRow(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { T(text, 14.5.sp, 500, modifier = Modifier.weight(1f)); Toggle(on, onChange) }
}

fun fmtK(n: Int): String = if (n >= 1000) { val v = n / 1000.0; (if (v >= 10) "%.1f".format(v) else "%.1f".format(v)).removeSuffix(".0") + "K" } else n.toString()
