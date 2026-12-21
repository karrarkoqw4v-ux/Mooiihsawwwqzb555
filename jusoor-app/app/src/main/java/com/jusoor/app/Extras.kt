package com.jusoor.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- stories: archive + highlights ----------
fun parseEntry(l: String): SEntry {
    val p = l.split("\u0001")
    return SEntry(p.getOrElse(0) { "none" }, p.getOrElse(1) { "0" }.toIntOrNull() ?: 0, decOv(p.getOrElse(2) { "" }), l, p.getOrNull(3)?.toLongOrNull() ?: System.currentTimeMillis())
}

fun allStories(): List<SEntry> = (Store.m().extra["story"] ?: "").split("\n").filter { it.isNotBlank() }.map { parseEntry(it) }
fun activeStories(): List<SEntry> = allStories().filter { System.currentTimeMillis() - it.ts < 24L * 3600_000L }

class Hl(val id: String, val name: String, val cover: String, val entries: List<String>)

fun loadHl(): List<Hl> = (Store.m().extra["hl"] ?: "").split("\u0006").filter { it.isNotBlank() }.map { r ->
    val f = r.split("\u0004", limit = 4)
    Hl(f[0], f.getOrElse(1) { "" }, f.getOrElse(2) { "" }, f.getOrElse(3) { "" }.split("\n").filter { it.isNotBlank() })
}

fun saveHl(l: List<Hl>) {
    Store.m().extra["hl"] = l.joinToString("\u0006") { "${it.id}\u0004${it.name}\u0004${it.cover}\u0004${it.entries.joinToString("\n")}" }
    Store.save()
}

@Composable
fun HighlightEditScreen(id: String) {
    val existing = remember { loadHl().firstOrNull { it.id == id } }
    val cands = remember { (allStories().map { it.raw } + (existing?.entries ?: emptyList())).distinct() }
    val sel = remember { mutableStateListOf<String>().apply { existing?.entries?.let { addAll(it) } } }
    var step by remember { mutableIntStateOf(if (existing != null) 1 else 0) }
    var cover by remember { mutableStateOf(existing?.cover ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) saveUriImage(u, 800)?.let { cover = it } }
    if (cover.isEmpty() && sel.isNotEmpty()) cover = parseEntry(sel.first()).media
    fun save() {
        if (name.isBlank()) { Store.toast("اكتب اسماً للأبرز"); return }
        val l = loadHl().toMutableList()
        val h = Hl(existing?.id ?: "h${System.currentTimeMillis()}", name.trim(), cover, sel.toList())
        val i = l.indexOfFirst { it.id == h.id }; if (i >= 0) l[i] = h else l.add(h)
        saveHl(l); Store.back(); Store.toast("تم حفظ أبرز القصص")
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(if (step == 0) "x" else "arrowL", { if (step == 1 && existing == null) step = 0 else Store.back() }, 28.dp)
            T(if (step == 0) "أبرز القصص" else "تعديل الأبرز", 20.sp, 800, modifier = Modifier.weight(1f).padding(horizontal = 6.dp), lh = 1.3f)
            Box(Modifier.tap { if (step == 0) { if (sel.isEmpty()) Store.toast("اختر قصة واحدة على الأقل") else step = 1 } else save() }.padding(12.dp)) { T(if (step == 0) "التالي" else "تم", 18.sp, 800, Color(0xFF7C8CFF), lh = 1.2f) }
        }
        Divider()
        if (step == 0) {
            if (cands.isEmpty()) Empty("camera", "ما عندك قصص بعد", "انشر قصة أولاً وبعدها تقدر تضيفها للأبرز")
            else {
                T("الأرشيف — كل قصصك السابقة", 14.sp, 500, pal.m, Modifier.padding(14.dp))
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(cands) { raw ->
                        val e = parseEntry(raw); val on = raw in sel
                        Box(Modifier.aspectRatio(0.62f).pressScale({ if (on) sel.remove(raw) else sel.add(raw) }, 0.97f)) {
                            StoryMedia(e.media, Modifier.fillMaxSize(), e.filter); OvLayer(e.ovs, false)
                            T(java.text.SimpleDateFormat("d MMM", java.util.Locale("ar")).format(java.util.Date(e.ts)), 11.sp, 700, Color.White, Modifier.align(Alignment.BottomStart).padding(6.dp), lh = 1.2f)
                            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(if (on) Color(0xFF0095F6) else Color(0x55000000)).border(1.5.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) { if (on) Ic("check", 14.dp, Color.White, sw = 3f) }
                        }
                    }
                }
            }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 10.dp).size(130.dp).clip(CircleShape).border(2.dp, pal.line, CircleShape).padding(5.dp).clip(CircleShape)) { if (cover.isNotEmpty()) StoryMedia(cover, Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize().background(pal.s2)) }
            T("تعديل الغلاف", 17.sp, 700, Color(0xFF7C8CFF), Modifier.padding(top = 10.dp, bottom = 10.dp).tap { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, lh = 1.3f)
            T("أو اختر غلافاً من قصصك:", 13.sp, 400, pal.m)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                items(sel.toList()) { raw -> val e = parseEntry(raw)
                    StoryMedia(e.media, Modifier.size(60.dp).clip(CircleShape).border(if (cover == e.media) 3.dp else 0.dp, pal.t, CircleShape).pressScale({ cover = e.media }, 0.9f)) }
            }
            Field(name, { if (it.length <= 15) name = it }, "اسم الأبرز", modifier = Modifier.padding(top = 10.dp))
            T("${name.length}/15", 12.sp, 400, pal.m, Modifier.align(Alignment.End).padding(top = 4.dp))
            T("تعديل القصص المختارة (${sel.size})", 16.sp, 700, Color(0xFF7C8CFF), Modifier.padding(top = 16.dp).tap { step = 0 }, lh = 1.3f)
            if (existing != null) T("حذف الأبرز", 17.sp, 700, pal.red, Modifier.padding(top = 22.dp).tap {
                UI.confirm = Triple("حذف الأبرز؟", "راح يتحذف هذا الأبرز بكل قصصه. القصص تبقى بالأرشيف.") { saveHl(loadHl().filter { it.id != existing.id }); Store.back(); Store.back(); Store.toast("تم حذف الأبرز") }
            }, lh = 1.3f)
        }
    }
}

// ---------- caption with blue hashtags + suggestions ----------
private val HashVT = VisualTransformation { t ->
    val b = buildAnnotatedString {
        append(t.text)
        Regex("#[\\p{L}\\p{N}_]+").findAll(t.text).forEach { addStyle(SpanStyle(color = Color(0xFF3897F0)), it.range.first, it.range.last + 1) }
    }
    TransformedText(b, OffsetMapping.Identity)
}

class Tg(val tag: String, val posts: Int, val views: Int, val users: Int)

fun tagStats(): List<Tg> {
    val m = HashMap<String, Triple<Int, Int, MutableSet<String>>>()
    val posts = Store.allPosts()
    posts.forEach { p ->
        Regex("#([\\p{L}\\p{N}_]+)").findAll(p.caption).map { it.groupValues[1] }.distinct().forEach { t ->
            val c = m[t]; if (c == null) m[t] = Triple(1, p.views, mutableSetOf(p.user)) else { c.third.add(p.user); m[t] = Triple(c.first + 1, c.second + p.views, c.third) }
        }
    }
    return m.map { Tg(it.key, it.value.first, it.value.second, it.value.third.size) }.sortedWith(compareByDescending<Tg> { it.posts }.thenByDescending { it.views })
}

@Composable
fun CaptionBox(cap: String, setCap: (String) -> Unit, hint: String, minH: Dp = 110.dp) {
    val stats = remember { tagStats() }
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().heightIn(min = minH)) {
            if (cap.isEmpty()) T(hint, 16.sp, 400, pal.m)
            BasicTextField(cap, { if (it.length <= 2200) setCap(it) }, Modifier.fillMaxWidth(), visualTransformation = HashVT,
                textStyle = TextStyle(fontFamily = Cairo, fontSize = 16.sp, color = pal.t, lineHeight = 24.sp), cursorBrush = SolidColor(pal.t))
        }
        T("${cap.length} / 2200", 12.sp, 400, pal.m, Modifier.align(Alignment.End), lh = 1.2f)
        val m = Regex("#([\\p{L}\\p{N}_]*)$").find(cap)
        if (m != null) {
            val pre = m.groupValues[1]
            val sug = stats.filter { it.tag.startsWith(pre, true) && it.tag != pre }.take(6)
            Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(pal.s1)) {
                if (pre.isNotEmpty() && stats.none { it.tag.equals(pre, true) }) TagRow("#$pre", "هاشتاغ جديد") { setCap(cap.dropLast(pre.length + 1) + "#$pre ") }
                sug.forEach { s -> TagRow("#${s.tag}", "${arNum(s.posts.toString())} منشور · ${arK(s.views)} مشاهدة · ${arNum(s.users.toString())} مستخدم") { setCap(cap.dropLast(pre.length + 1) + "#${s.tag} ") } }
                if (sug.isEmpty() && pre.isEmpty()) T("اكتب اسم الهاشتاغ لتظهر الاقتراحات", 13.sp, 400, pal.m, Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun TagRow(tag: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressScale(onClick, 0.98f).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(pal.s2), contentAlignment = Alignment.Center) { T("#", 18.sp, 800, lh = 1f) }
        Column { T(tag, 16.sp, 700, lh = 1.3f); T(sub, 12.5.sp, 400, pal.m, lh = 1.3f) }
    }
}

// ---------- publish options ----------
class PubOpts {
    var aud by mutableStateOf("all"); var age by mutableStateOf("all"); var ai by mutableStateOf(false); var noCm by mutableStateOf(false)
    fun enc() = "$aud|$age|${if (ai) 1 else 0}|${if (noCm) 1 else 0}"
}

@Composable
private fun SelRow(title: String, opts: List<Pair<String, String>>, cur: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().tap { open = !open }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T(title, 17.sp, 600, modifier = Modifier.weight(1f), lh = 1.3f)
            T(opts.firstOrNull { it.first == cur }?.second ?: "", 15.sp, 400, pal.m, lh = 1.3f)
            Ic(if (open) "chevL" else "chevL", 18.dp, pal.m, modifier = Modifier.padding(start = 6.dp))
        }
        if (open) Column(Modifier.clip(RoundedCornerShape(14.dp)).background(pal.s1)) {
            opts.forEach { (k, n) -> Row(Modifier.fillMaxWidth().tap { onPick(k); open = false }.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                T(n, 16.sp, if (k == cur) 800 else 500, modifier = Modifier.weight(1f), lh = 1.3f); if (k == cur) Ic("check", 20.dp, pal.t) } }
        }
        Divider()
    }
}

@Composable
fun OptionsSection(o: PubOpts, what: String) {
    Column(Modifier.fillMaxWidth()) {
        SelRow("الجمهور", listOf("all" to "الجميع", "community" to "المجتمع", "followers" to "المتابعون فقط", "friends" to "الأصدقاء المقربون", "me" to "أنا فقط (إخفاء)"), o.aud) { o.aud = it }
        SelRow("الفئة العمرية", listOf("all" to "جميع الأعمار", "u18" to "أقل من ١٨ سنة", "o18" to "١٨ سنة فما فوق"), o.age) { o.age = it }
        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ToggleRow("$what مصنوع بالذكاء الاصطناعي", o.ai) { o.ai = it }
            ToggleRow("إيقاف التعليقات", o.noCm) { o.noCm = it }
        }
    }
}

fun optsLabel(code: String): String {
    val p = code.split("|"); val l = mutableListOf<String>()
    if (p.getOrNull(2) == "1") l.add("ذكاء اصطناعي")
    when (p.getOrNull(1)) { "o18" -> l.add("١٨+"); "u18" -> l.add("أقل من ١٨") }
    when (p.getOrNull(0)) { "me" -> l.add("🔒 أنا فقط"); "friends" -> l.add("الأصدقاء المقربون"); "followers" -> l.add("المتابعون"); "community" -> l.add("المجتمع") }
    return l.joinToString(" • ")
}
