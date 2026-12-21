package com.jusoor.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** نوع النتائج: all | people | posts | reels | tags */
private val TYPES = listOf("all" to "الكل", "people" to "حسابات", "posts" to "منشورات", "reels" to "فيديو", "tags" to "وسوم")
private val SORTS = listOf("new" to "الأحدث", "top" to "الأكثر تفاعلاً")

/** منطق البحث فقط (بدون واجهة) — يسهل اختباره واستبدال مصدر البيانات */
object SearchEngine {
    private fun norm(s: String) = s.lowercase().replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ى", "ي").replace("ة", "ه").replace("ـ", "").trim()
    fun match(text: String, q: String) = norm(text).contains(norm(q))
    fun isVideo(p: Post) = p.img.split("|").any { it.startsWith("v:") || it.startsWith("v64:") }
    fun people(q: String): List<Person> {
        val me = Store.m()
        return PEOPLE.filter { me.blocked[it.id] != true && (q.isBlank() || match(it.name, q) || match(it.handle, q.removePrefix("@")) || match(it.bio, q)) }
            .sortedWith(compareByDescending<Person> { norm(it.handle).startsWith(norm(q.removePrefix("@"))) }.thenByDescending { it.followers })
    }
    fun posts(q: String, sort: String, videoOnly: Boolean): List<Post> {
        val l = visiblePosts().filter { (q.isBlank() || match(it.caption, q) || match(it.place, q) || match(Store.handleOf(it.user), q)) && (!videoOnly || isVideo(it)) }
        return if (sort == "top") l.sortedByDescending { it.likes * 3 + it.views + Store.commentsOf(it).size * 5 } else l
    }
    fun tags(q: String): List<Pair<String, Int>> {
        val m = HashMap<String, Int>()
        visiblePosts().forEach { p -> Regex("#[\\p{L}\\p{N}_]+").findAll(p.caption).forEach { m[it.value] = (m[it.value] ?: 0) + 1 } }
        val qq = q.removePrefix("#")
        return m.entries.filter { qq.isBlank() || match(it.key, qq) }.sortedByDescending { it.value }.map { it.key to it.value }
    }
}

@Composable
private fun Skeleton() {
    val t = rememberInfiniteTransition(label = "sk")
    val a by t.animateFloat(0.35f, 0.75f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "a")
    Column(Modifier.fillMaxWidth().alpha(a), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(5) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(pal.s2))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(150.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(pal.s2))
                    Box(Modifier.width(100.dp).height(10.dp).clip(RoundedCornerShape(6.dp)).background(pal.s2))
                }
            }
        }
    }
}

@Composable
fun SearchPanel(onClose: () -> Unit) {
    val a = Store.m()
    var q by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf("") }   // القيمة بعد الـdebounce
    var type by remember { mutableStateOf("all") }
    var sort by remember { mutableStateOf("new") }
    var loading by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }
    androidx.activity.compose.BackHandler { onClose() }
    LaunchedEffect(Unit) { try { fr.requestFocus() } catch (_: Throwable) {} }
    LaunchedEffect(q) {
        if (q.isBlank()) { applied = ""; loading = false; return@LaunchedEffect }
        loading = true; delay(320); applied = q.trim()
        if (Cloud.enabled && applied.length >= 2) try { Cloud.searchUsers(applied.removePrefix("@")) } catch (_: Throwable) {}
        loading = false
    }
    val hist = (a.extra["qhist"] ?: "").split("\n").filter { it.isNotBlank() }
    val recent = (a.extra["recent"] ?: "").split(",").filter { it.isNotBlank() }
    fun saveHist(l: List<String>) { a.extra["qhist"] = l.joinToString("\n"); Store.save() }
    fun commit(s: String) { val t = s.trim(); if (t.length >= 2) saveHist((listOf(t) + hist.filter { it != t }).take(10)) }
    fun openPerson(id: String) { commit(q); a.extra["recent"] = (listOf(id) + recent.filter { it != id }).take(8).joinToString(","); Store.save(); Store.go("profile", id) }
    fun openPost(id: String) { commit(q); Store.go("post", id) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("arrowL", onClose, 26.dp)
            Row(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).background(pal.s1).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ic("search", 20.dp, pal.m)
                Box(Modifier.weight(1f)) {
                    if (q.isEmpty()) T("ابحث عن حسابات، منشورات، وسوم", 15.sp, 400, pal.m, maxLines = 1)
                    androidx.compose.foundation.text.BasicTextField(q, { q = it }, Modifier.fillMaxWidth().focusRequester(fr), singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { commit(q) }),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 16.sp, color = pal.t), cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.t))
                }
                if (q.isNotEmpty()) Box(Modifier.size(28.dp).pressScale({ q = "" }, 0.85f), contentAlignment = Alignment.Center) { Ic("x", 16.dp, pal.m) }
            }
            Spacer(Modifier.width(6.dp))
        }
        if (q.isNotBlank()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(TYPES) { (k, l) -> Chip(l, type == k) { type = k } } }
            Spacer(Modifier.height(8.dp))
            if (type == "posts" || type == "reels" || type == "all") LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                item { T("ترتيب:", 13.sp, 600, pal.m) }
                items(SORTS) { (k, l) -> Chip(l, sort == k, check = true) { sort = k } }
            }
            Spacer(Modifier.height(6.dp))
        }
        Divider()
        if (q.isBlank()) {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                if (hist.isNotEmpty()) {
                    item { Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { T("عمليات البحث الأخيرة", 17.sp, 800, modifier = Modifier.weight(1f)); T("مسح الكل", 14.sp, 700, Color(0xFF6AB6F5), Modifier.tap { saveHist(emptyList()) }.padding(6.dp)) } }
                    items(hist, key = { "h$it" }) { h ->
                        Row(Modifier.fillMaxWidth().pressScale({ q = h }, 0.985f).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Ic("refresh", 20.dp, pal.m); T(h, 15.5.sp, 500, modifier = Modifier.weight(1f), maxLines = 1, tr = false)
                            Box(Modifier.size(32.dp).pressScale({ saveHist(hist - h) }, 0.85f), contentAlignment = Alignment.Center) { Ic("x", 18.dp, pal.m) }
                        }
                    }
                }
                val tg = SearchEngine.tags("").take(8)
                if (tg.isNotEmpty()) {
                    item { T("رائج الآن", 17.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) }
                    items(tg, key = { "t${it.first}" }) { (t, n) -> SrTag(t, n) { q = t } }
                }
                if (recent.isNotEmpty()) {
                    item { T("حسابات زرتها", 17.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) }
                    items(recent, key = { "r$it" }) { id -> SrPerson(person(id)) { openPerson(id) } }
                }
                item { T("اقتراحات لك", 17.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) }
                items(PEOPLE.filter { it.id !in recent && a.blocked[it.id] != true }.take(8), key = { "s${it.id}" }) { p -> SrPerson(p) { openPerson(p.id) } }
            }
        } else if (loading && applied.isBlank()) {
            Box(Modifier.padding(16.dp)) { Skeleton() }
        } else {
            val people = if (type == "all" || type == "people") SearchEngine.people(applied) else emptyList()
            val posts = if (type == "all" || type == "posts") SearchEngine.posts(applied, sort, false) else if (type == "reels") SearchEngine.posts(applied, sort, true) else emptyList()
            val tags = if (type == "all" || type == "tags") SearchEngine.tags(applied) else emptyList()
            val shownPeople = if (type == "all") people.take(5) else people
            val shownPosts = if (type == "all") posts.take(6) else posts
            val shownTags = if (type == "all") tags.take(4) else tags
            val empty = shownPeople.isEmpty() && shownPosts.isEmpty() && shownTags.isEmpty()
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                if (loading) item { Box(Modifier.padding(vertical = 10.dp)) { Skeleton() } }
                else if (empty) item { Box(Modifier.fillMaxWidth().padding(top = 60.dp)) { Empty("search", "لا توجد نتائج لـ «$applied»", "جرّب كلمة أخرى أو غيّر النوع") } }
                if (!loading) {
                    if (shownPeople.isNotEmpty()) { item { T("حسابات", 17.sp, 800, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) }; items(shownPeople, key = { "p${it.id}" }) { p -> SrPerson(p) { openPerson(p.id) } } }
                    if (shownTags.isNotEmpty()) { item { T("وسوم", 17.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }; items(shownTags, key = { "g${it.first}" }) { (t, n) -> SrTag(t, n) { q = t } } }
                    if (shownPosts.isNotEmpty()) { item { T(if (type == "reels") "فيديو" else "منشورات", 17.sp, 800, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                        items(shownPosts, key = { "q${it.id}" }) { p ->
                            Row(Modifier.fillMaxWidth().pressScale({ openPost(p.id) }, 0.98f).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box { Photo(p.img, Modifier.size(62.dp).clip(RoundedCornerShape(10.dp))); if (SearchEngine.isVideo(p)) Ic("reel", 16.dp, Color.White, modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    T(p.caption.ifBlank { "بدون وصف" }, 15.sp, 600, maxLines = 2, lh = 1.35f)
                                    T(Store.handleOf(p.user) + " · " + arNum(fmtN(p.likes)) + " إعجاب", 12.5.sp, 400, pal.m, maxLines = 1, tr = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SrPerson(p: Person, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressScale(onClick, 0.985f).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Avatar(p.av, 54.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { T(p.name, 16.sp, 700, maxLines = 1, lh = 1.3f, modifier = Modifier.weight(1f, false)); if (p.verified) Badge() }
            T(p.handle, 14.sp, 400, pal.m, maxLines = 1, lh = 1.3f, tr = false)
        }
    }
}

@Composable
private fun SrTag(tag: String, n: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressScale(onClick, 0.985f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(pal.s2), contentAlignment = Alignment.Center) { T("#", 22.sp, 800, tr = false) }
        Column(Modifier.weight(1f)) { T(tag, 16.sp, 700, maxLines = 1, tr = false); T(arNum(n.toString()) + " منشور", 13.sp, 400, pal.m) }
    }
}
