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
import androidx.compose.material3.Text
import kotlinx.coroutines.launch

@Composable
fun NewPostScreen(initial: String = "") {
    val a = Store.m()
    var img by remember { mutableStateOf(initial) }
    var cap by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) }
    var br by remember { mutableFloatStateOf(1f) }
    var ct by remember { mutableFloatStateOf(1f) }
    var st by remember { mutableFloatStateOf(1f) }
    var tool by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val opts = remember { PubOpts() }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(15)) { us ->
        if (us.isNotEmpty()) { busy = true; Store.scope.launch(kotlinx.coroutines.Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { if (r.isNotEmpty()) img = r.joinToString("|"); busy = false } } }
    }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) saveBitmapImage(b)?.let { img = it } }
    fun publish() {
        val p = Post("m${System.currentTimeMillis()}", "me", img, cap.ifBlank { "منشور جديد" }, place, 0, "الآن", "تصوير", 0, 1.1f, emptyList(), filter, br, ct, st)
        a.posts.add(0, p); a.extra["pm_${p.id}"] = opts.enc(); Store.save(); if (Cloud.enabled) Store.scope.launch { Cloud.publishPost(p, mapOf("pm_${p.id}" to opts.enc())) }; Store.tab("profile"); Store.toast("تم نشر المنشور 🎉")
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("منشور جديد", right = { if (img.isNotEmpty()) Btn("مشاركة", ::publish, style = "b", small = true) })
        if (img.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val pulse by rememberInfiniteTransition(label = "p").animateFloat(1f, 1.08f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "p")
                Box(Modifier.size(110.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.clip(CircleShape).background(pal.s1), contentAlignment = Alignment.Center) { Ic("image", 50.dp, pal.t) }
                Spacer(Modifier.height(18.dp)); T("شارك لحظتك", 22.sp, 800); T("اختر صورة من المعرض أو التقط صورة جديدة", 14.sp, 400, pal.m, Modifier.padding(bottom = 22.dp))
                if (busy) T("جارٍ التحضير...", 14.sp, 600, pal.m)
                Btn("صور وفيديوهات من المعرض", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, Modifier.fillMaxWidth(), "p", "image")
                Spacer(Modifier.height(10.dp))
                Btn("التقاط صورة", { cam.launch(null) }, Modifier.fillMaxWidth(), "s", "camera")
                Spacer(Modifier.height(10.dp))
                T("أو جرّب صورة جاهزة", 13.sp, 400, pal.m, Modifier.padding(top = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) { items(Imgs.scenes.take(8)) { s -> Photo(s, Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).pressScale({ img = s }, 0.9f)) } }
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Photo(img, Modifier.fillMaxWidth().aspectRatio(1f), filter = postFilter(filter, br, ct, st))
                if (mediaList(img).size > 1) LazyRow(contentPadding = PaddingValues(12.dp, 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(mediaList(img)) { k -> Photo(k, Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))) } }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) { listOf("فلاتر", "تعديل").forEachIndexed { i, n -> Chip(n, tool == i) { tool = i } } }
                if (tool == 0) LazyRow(contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(FILTERS.size) { i -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressScale({ filter = i }, 0.92f)) {
                        Photo(img, Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).border(if (filter == i) 2.dp else 0.dp, pal.t, RoundedCornerShape(12.dp)), filter = postFilter(i, 1f, 1f, 1f)); T(FILTERS[i], 12.sp, if (filter == i) 800 else 400, modifier = Modifier.padding(top = 4.dp)) } }
                } else Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                    Sl("السطوع", br, 0.6f..1.4f) { br = it }; Sl("التباين", ct, 0.6f..1.5f) { ct = it }; Sl("التشبع", st, 0f..2f) { st = it }
                }
                Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CaptionBox(cap, { cap = it }, "اكتب وصفاً... استخدم # للهاشتاغات")
                    Divider()
                    Field(place, { place = it }, "إضافة موقع", "pin")
                    OptionsSection(opts, "المنشور")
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

@Composable fun Section(t: String) = T(t, 13.sp, 700, pal.m, Modifier.padding(top = 16.dp, bottom = 4.dp))

@Composable
fun Item(icon: String, text: String, trail: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressScale(onClick, 0.98f).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Ic(icon, 23.dp); T(text, 15.5.sp, 500, modifier = Modifier.weight(1f)); if (trail.isNotEmpty()) T(trail, 13.sp, 400, pal.m); Ic("chevL", 18.dp, pal.m)
    }
}

class Nt(val kind: String, val user: String, val text: String, val time: String, val week: Boolean, val img: String = "")

@Composable
fun NotifsScreen() {
    val a = Store.m()
    val all = if (Cloud.enabled) Cloud.notifs.toList() else listOf(
        Nt("follow", "mustafa", "بدأ بمتابعتك.", "٥ س", true),
        Nt("like", "ahmed", "و٣ آخرين أعجبوا بصورتك.", "٣ س", true, "s1"),
        Nt("comment", "noor", "علّقت: \"التكوين مذهل! 📸🙌\"", "٥ س", true, "s4"),
        Nt("mention", "sara", "ذكرتك بتعليق: @${a.handle} شوف هذا!", "١ ي", true, "s6"),
        Nt("tag", "mohammed", "أشار إليك بصورة.", "٢ ي", true, "s9"),
        Nt("like", "ali", "أعجب بتعليقك.", "٣ أ", false, "s2"),
        Nt("follow", "yasmin", "بدأت بمتابعتك.", "٣ أ", false),
        Nt("like", "zain", "أعجب بمنشورك.", "٤ أ", false, "s7"),
    )
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("chevR", { Store.back() }, 26.dp)
            T("الإشعارات", 22.sp, 800, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            if (!Cloud.enabled) item {
                val left = (a.reqs - a.reqDone.size).coerceAtLeast(0)
                Row(Modifier.fillMaxWidth().pressScale({ Store.go("requests") }, 0.98f).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(54.dp)) { Avatar("a3", 40.dp, Modifier.align(Alignment.TopStart)); Avatar("a2", 40.dp, Modifier.align(Alignment.BottomEnd).border(2.dp, pal.bg, CircleShape)) }
                    Column(Modifier.weight(1f)) { T("طلبات المتابعة", 15.sp, 700, lh = 1.3f); T("${a.reqDone.keys.let { PEOPLE.firstOrNull { p -> p.id !in it }?.handle ?: "" }} و${left - 1} آخرين", 13.sp, 400, pal.m, lh = 1.3f, maxLines = 1) }
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF0095F6)))
                }
            }
            listOf(true to "هذا الأسبوع", false to "هذا الشهر").forEach { (wk, title) ->
                val sec = all.filter { it.week == wk }
                item { T(title, 16.sp, 800, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)) }
                items(sec.size) { i ->
                    val n = sec[i]; val p = person(n.user)
                    Enter(i.coerceAtMost(5)) {
                        Row(Modifier.fillMaxWidth().pressScale({ Store.go("profile", n.user) }, 0.985f).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Avatar(p.av, 46.dp)
                            Text(androidx.compose.ui.text.buildAnnotatedString { pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)); append(p.handle); pop(); append(" "); append(n.text); pushStyle(androidx.compose.ui.text.SpanStyle(color = pal.m)); append("  ${n.time}"); pop() },
                                Modifier.weight(1f), color = pal.t, fontSize = 14.sp, fontFamily = Cairo, lineHeight = 21.sp)
                            if (n.kind == "follow") { val on = a.follows[n.user] == true; Btn(if (on) "تتابعه" else "متابعة", { Store.toggleFollow(n.user) }, style = if (on) "s" else "b", small = true) }
                            else if (n.img.isNotEmpty()) Photo(n.img, Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RequestsScreen() {
    val a = Store.m()
    val ps = if (Cloud.enabled) emptyList() else PEOPLE.filter { a.reqDone[it.id] != true }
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
