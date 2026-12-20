package com.jusoor.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Stat(n: String, label: String, onClick: () -> Unit = {}) {
    Column(Modifier.pressScale(onClick, 0.92f).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(n, 22.sp, 900); T(label, 14.sp, 500, pal.m) }
}

@Composable
fun ProfileScreen(id: String) {
    val a = Store.m()
    val mine = id.isEmpty() || id == "me"
    val ph = if (mine) null else person(id)
    val name = if (mine) a.name else ph!!.short
    val handle = if (mine) a.handle else ph!!.handle
    val bio = if (mine) a.bio.ifEmpty { "أهلاً بك في جسور 👋" } else ph!!.bio
    val av = if (mine) a.avatar else ph!!.av
    val posts = if (mine) a.posts.toList() else POSTS.filter { it.user == id }
    val followers = if (mine) (a.extra["fc"]?.toIntOrNull() ?: 0) else ph!!.followers + if (a.follows[id] == true) 1 else 0
    val following = if (mine) a.follows.size else ph!!.following
    var tab by remember { mutableIntStateOf(0) }
    val shown = when (tab) { 1 -> if (mine) POSTS.filter { a.saves[it.id] == true } else posts.filter { it.ratio >= 1.1f }; 2 -> posts.reversed().take(4); else -> posts }
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        if (mine) Box(Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 12.dp)) {
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                T(handle, 21.sp, 900, maxLines = 1, lh = 1.3f, modifier = Modifier.widthIn(max = 220.dp))
                if (a.verified) Badge()
                Box(Modifier.graphicsLayer { rotationZ = -90f }) { Ic("chevL", 16.dp, pal.t) }
            }
            IconBtn("plus", { UI.createMenu = true }, 30.dp, modifier = Modifier.align(Alignment.CenterStart))
            IconBtn("menu", { Store.go("settings") }, 30.dp, modifier = Modifier.align(Alignment.CenterEnd))
        } else TopBar(handle, right = { IconBtn("more", { menu = true }, 24.dp) })
        Box(Modifier.weight(1f)) {
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item(span = { GridItemSpan(3) }) {
                    var otherBg by remember { mutableStateOf("") }
                    if (!mine) LaunchedEffect(id) { otherBg = (Cloud.get("users/$id/pbg") as? String) ?: "" }
                    val bgB = pbgBrush(if (mine) (a.extra["pbg"] ?: "none") else otherBg)
                    Column(Modifier.fillMaxWidth().then(if (bgB != null) Modifier.background(bgB) else Modifier).padding(horizontal = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            val hasStory = if (mine) myStories().isNotEmpty() else Cloud.stories.containsKey(id)
                            if (hasStory) Box(Modifier.pressScale({ Store.go("story", id) })) { StoryRing(av, 78.dp, seen = mine) }
                            else Box(Modifier.size(90.dp), contentAlignment = Alignment.Center) { Avatar(av, 78.dp) }
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Stat("${posts.size}", "منشور"); Stat(fmtK(followers), "متابع") { Store.go("flist", if (mine) "me" else id, "followers") }; Stat(fmtK(following), "يتابع") { Store.go("flist", if (mine) "me" else id, "following") }
                            }
                        }
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { T(name, 16.sp, 800); if ((mine && a.verified) || ph?.verified == true) Badge() }
                        T(bio, 14.sp, 400, modifier = Modifier.padding(top = 2.dp))
                        if (mine) Box(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0095F6)).pressScale({ Store.go("wallet") }, 0.96f).padding(horizontal = 16.dp, vertical = 7.dp)) { T("المحفظة", 14.sp, 700, Color.White) }
                        if (mine && a.link.isNotBlank()) T(a.link, 13.5.sp, 600, pal.acc, Modifier.padding(top = 2.dp))
                        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (mine) {
                                Btn("تعديل الملف", { Store.go("editprofile") }, Modifier.weight(1f), "s", small = true); Btn("مشاركة الملف", { Store.toast("تم نسخ رابط الملف") }, Modifier.weight(1f), "s", small = true)
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(pal.s2).pressScale({ Store.go("friends") }, 0.9f), contentAlignment = Alignment.Center) { Ic("userplus", 20.dp) }
                            } else {
                                val on = a.follows[id] == true
                                Btn(if (on) "أتابع ▾" else "متابعة", { Store.toggleFollow(id) }, Modifier.weight(1f), if (on) "s" else "b", small = true)
                                Btn("مراسلة", { Store.go("chat", id) }, Modifier.weight(1f), "s", small = true)
                            }
                        }
                        val hls = if (mine) loadHl() else emptyList()
                        if (mine) LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            items(hls, key = { it.id }) { h -> Column(Modifier.width(72.dp).pressScale({ Store.go("story", "hl:${h.id}") }, 0.93f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(68.dp).border(1.5.dp, pal.line, CircleShape).padding(3.dp).clip(CircleShape)) { StoryMedia(h.cover, Modifier.fillMaxSize()) }
                                T(h.name, 12.sp, 500, maxLines = 1, modifier = Modifier.padding(top = 4.dp), lh = 1.3f, align = androidx.compose.ui.text.style.TextAlign.Center) } }
                            item { Column(Modifier.width(72.dp).pressScale({ Store.go("hlnew") }, 0.93f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(68.dp).border(1.5.dp, pal.line, CircleShape), contentAlignment = Alignment.Center) { Ic("plus", 30.dp, pal.t) }
                                T("جديد", 12.sp, 500, modifier = Modifier.padding(top = 4.dp), lh = 1.3f) } }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            listOf("grid", if (mine) "bookmark" else "reel", "tag").forEachIndexed { i, ic ->
                                Box(Modifier.weight(1f).height(46.dp).pressScale({ tab = i }, 0.9f), contentAlignment = Alignment.Center) {
                                    Ic(ic, 25.dp, if (tab == i) pal.t else pal.m); if (tab == i) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(pal.t))
                                }
                            }
                        }
                        Divider()
                    }
                }
                if (shown.isEmpty()) item(span = { GridItemSpan(3) }) { Empty(if (tab == 1) "bookmark" else "camera", if (tab == 1) "لا توجد عناصر محفوظة" else "لا توجد منشورات بعد", if (mine) "شارك أول صورة لك" else "") }
                items(shown, key = { it.id + tab }) { p ->
                    Box(Modifier.aspectRatio(1f).pressScale({ Store.go("post", p.id) }, 0.96f)) { Photo(p.img, Modifier.fillMaxSize(), filter = postFilter(p.filter, p.bright, p.contrast, p.sat)) }
                }
            }
        }
    }
    Sheet(menu, { menu = false }) {
        val bl = a.blocked[id] == true
        SheetRow("user", "تقييد") { menu = false; Store.toast("تم تقييد الحساب") }
        SheetRow("ban", if (bl) "إلغاء الحظر" else "حظر", pal.red) { menu = false; if (bl) a.blocked.remove(id) else { a.blocked[id] = true; a.follows.remove(id) }; Store.save(); Store.toast(if (!bl) "تم الحظر" else "أُلغي الحظر") }
        SheetRow("info", "إبلاغ", pal.red) { menu = false; Store.toast("تم إرسال البلاغ") }
        SheetRow("info", "حول هذا الحساب") { menu = false; Store.toast("@$handle") }
        SheetRow("eye", "عرض النشاط المشترك") { menu = false; Store.toast("لا يوجد نشاط مشترك بعد") }
        SheetRow("eye", "إخفاء قصتك") { menu = false; Store.toast("تم إخفاء قصتك عنه") }
        SheetRow("copy", "نسخ عنوان URL للملف الشخصي") { menu = false; Store.toast("تم نسخ الرابط") }
        SheetRow("link", "مشاركة هذا الملف الشخصي") { menu = false; Store.toast("تم نسخ رابط الملف") }
        SheetRow("grid", "رمز QR") { menu = false; Store.toast("رمز QR قريباً") }
    }
}

@Composable
fun FollowListScreen(id: String, kind: String) {
    val a = Store.m()
    var tab by remember { mutableIntStateOf(if (kind == "following") 1 else 0) }
    var q by remember { mutableStateOf("") }
    val cloudIds by produceState<List<String>?>(null, id, tab) {
        if (Cloud.enabled) {
            val t = if (id == "me") Cloud.uid else id
            val ids = (Cloud.get(if (tab == 1) "follows/$t" else "followers/$t") as? org.json.JSONObject)?.keys()?.asSequence()?.toList() ?: emptyList()
            ids.forEach { Cloud.loadUser(it) }; value = ids
        }
    }
    val base = if (Cloud.enabled) (cloudIds ?: emptyList()).map { person(it) } else if (id == "me") (if (tab == 1) PEOPLE.filter { a.follows[it.id] == true } else PEOPLE.take(6)) else PEOPLE.filter { it.id != id }.let { if (tab == 1) it.take(5) else it.take(7) }
    val list = base.filter { q.isBlank() || it.name.contains(q) || it.handle.contains(q, true) }
    val h = if (id == "me") a.handle else person(id).handle
    Column(Modifier.fillMaxSize()) {
        TopBar(h)
        Row(Modifier.fillMaxWidth()) {
            listOf("المتابعون", "يتابع").forEachIndexed { i, t ->
                Box(Modifier.weight(1f).height(46.dp).pressScale({ tab = i }, 0.95f), contentAlignment = Alignment.Center) {
                    T(t, 15.sp, if (tab == i) 800 else 500, if (tab == i) pal.t else pal.m)
                    if (tab == i) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(pal.t))
                }
            }
        }
        Divider()
        Box(Modifier.padding(14.dp)) { Field(q, { q = it }, "بحث", "search") }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(list, key = { it.id }) { pr -> PersonRow(pr, sub = pr.short, right = {
                if (tab == 0 && id == "me") Btn("إزالة", { Store.toast("تمت إزالة المتابع") }, style = "s", small = true)
                else { val on = a.follows[pr.id] == true; Btn(if (on) "يتابع" else "متابعة", { Store.toggleFollow(pr.id) }, style = if (on) "s" else "b", small = true) } }) }
            if (list.isEmpty()) item { Empty("user", "لا أحد هنا بعد") }
        }
    }
}

@Composable
fun SavedScreen() {
    val a = Store.m()
    val l = POSTS.filter { a.saves[it.id] == true }
    Column(Modifier.fillMaxSize()) {
        TopBar("المحفوظات")
        if (l.isEmpty()) Empty("bookmark", "لا توجد عناصر محفوظة", "اضغط على علامة الحفظ في أي منشور")
        else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(l, key = { it.id }) { p -> Box(Modifier.aspectRatio(1f).pressScale({ Store.go("post", p.id) }, 0.96f)) { Photo(p.img, Modifier.fillMaxSize()) } }
        }
    }
}
