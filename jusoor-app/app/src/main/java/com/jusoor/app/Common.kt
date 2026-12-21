package com.jusoor.app

import kotlinx.coroutines.launch
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val FILTERS = listOf("أصلي", "دافئ", "بارد", "أبيض وأسود", "سيبيا", "حيوي")

fun postFilter(f: Int, bright: Float, contrast: Float, sat: Float): ColorFilter? {
    if (f == 0 && bright == 1f && contrast == 1f && sat == 1f) return null
    val m = ColorMatrix()
    val s = when (f) { 3 -> 0f; 5 -> 1.45f; 4 -> 0.4f; else -> 1f } * sat
    m.setToSaturation(s)
    val c = contrast
    val t = (1f - c) * 128f + (bright - 1f) * 255f
    val adj = ColorMatrix(floatArrayOf(
        c * bright, 0f, 0f, 0f, t, 0f, c * bright, 0f, 0f, t, 0f, 0f, c * bright, 0f, t, 0f, 0f, 0f, 1f, 0f))
    m.timesAssign(adj)
    val tint = when (f) {
        1 -> floatArrayOf(1.1f, 0f, 0f, 0f, 8f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0.88f, 0f, -6f, 0f, 0f, 0f, 1f, 0f)
        2 -> floatArrayOf(0.9f, 0f, 0f, 0f, -4f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1.12f, 0f, 10f, 0f, 0f, 0f, 1f, 0f)
        4 -> floatArrayOf(1.12f, 0f, 0f, 0f, 14f, 0f, 1f, 0f, 0f, 4f, 0f, 0f, 0.8f, 0f, -10f, 0f, 0f, 0f, 1f, 0f)
        else -> null
    }
    if (tint != null) m.timesAssign(ColorMatrix(tint))
    return ColorFilter.colorMatrix(m)
}

object UI {
    var commentPost by mutableStateOf<Post?>(null)
    var optPost by mutableStateOf<Post?>(null)
    var sharePost by mutableStateOf<Post?>(null)
    var createMenu by mutableStateOf(false)
    var editPost by mutableStateOf<Post?>(null)
    var confirm by mutableStateOf<Triple<String, String, () -> Unit>?>(null)
}

@Composable
fun FollowBtn(id: String, small: Boolean = true) {
    val a = Store.m()
    val on = a.follows[id] == true
    Btn(if (on) "تتابعه" else "متابعة", { Store.toggleFollow(id) }, style = if (on) "s" else "b", small = small)
}

@Composable
fun PersonRow(p: Person, sub: String = "@${p.handle}", onClick: () -> Unit = { Store.go("profile", p.id) }, right: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().pressScale(onClick, 0.985f).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Avatar(p.av, 50.dp, online = p.online)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                T(p.short, 15.sp, 700, maxLines = 1, modifier = Modifier.weight(1f, false)); if (p.verified) Badge()
            }
            T(sub, 13.sp, 400, pal.m, maxLines = 1)
        }
        right?.invoke()
    }
}

@Composable
fun TabBar(cur: String) {
    val a = Store.m()
    Column(Modifier.fillMaxWidth().background(pal.bg)) {
        Divider()
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) { Row(Modifier.fillMaxWidth().navigationBarsPadding().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("home" to "ig_home", "reels" to "ig_reel", "messages" to "ig_send", "wallet" to "wallet", "explore" to "search", "me" to "user").forEach { (r, ic) ->
                val on = cur == r || (cur == "profile" && r == "me")
                val sc by animateFloatAsState(if (on) 1.12f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "tab")
                Box(Modifier.weight(1f).fillMaxHeight().pressScale({
                    when (r) { "messages" -> Store.go("messages"); "wallet" -> Store.go("wallet"); "me" -> Store.tab("profile"); else -> if (!on) Store.tab(r) }
                }, 0.82f), contentAlignment = Alignment.Center) {
                    Box(Modifier.graphicsLayer { scaleX = sc; scaleY = sc }) {
                        when (r) {
                            "messages" -> Box { Ic("ig_send", 30.dp, pal.t, sw = 2.5f); val un = a.meta.values.sumOf { it.unread }; if (un > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp).size(17.dp).clip(CircleShape).background(pal.red), contentAlignment = Alignment.Center) { T("$un", 10.sp, 800, Color.White, lh = 1f) } }
                            "wallet" -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Ic("wallet", 26.dp, pal.t, sw = 2.3f); T("المحفظة", 10.sp, 600, pal.t, lh = 1.1f) }
                            "me" -> Box(Modifier.size(34.dp).border(if (on) 2.dp else 0.dp, pal.t, CircleShape).padding(if (on) 3.dp else 0.dp)) { Avatar(a.avatar, if (on) 28.dp else 34.dp) }
                            else -> Ic(ic, 30.dp, pal.t, filled = on && (r == "home"), sw = 2.5f)
                        }
                    }
                }
            }
        } }
    }
}

@Composable
fun TabShell(cur: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { content() }
        TabBar(cur)
    }
}

@Composable
fun GlobalSheets() {
    val a = Store.m()
    val op = UI.optPost
    var lastOpt by remember { mutableStateOf<Post?>(null) }
    if (op != null) lastOpt = op
    val sp = UI.sharePost
    var lastShare by remember { mutableStateOf<Post?>(null) }
    if (sp != null) lastShare = sp
    Sheet(UI.createMenu, { UI.createMenu = false }) {
        T("إنشاء", 18.sp, 800, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        SheetRow("image", "منشور") { UI.createMenu = false; Store.go("create", "post") }
        SheetRow("reel", "ريلز") { UI.createMenu = false; Store.go("create", "reel") }
        SheetRow("camera", "قصة") { UI.createMenu = false; Store.go("create", "story") }
        SheetRow("edit", "قصة نصية") { UI.createMenu = false; Store.go("create", "storytext") }
        SheetRow("star", "أبرز القصص") { UI.createMenu = false; Store.go("hlnew") }
        Spacer(Modifier.height(8.dp))
    }
    Sheet(op != null, { UI.optPost = null }) {
        val p = lastOpt
        if (p != null) {
            val mine = p.user == "me"
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                OptTile(if (a.saves[p.id] == true) "bookmark" else "bookmark", if (a.saves[p.id] == true) "إزالة الحفظ" else "حفظ", a.saves[p.id] == true) { Store.toggleSave(p); UI.optPost = null }
                OptTile("send", "مشاركة") { UI.optPost = null; UI.sharePost = p }
                OptTile("link", "نسخ الرابط") { UI.optPost = null; Store.toast("تم نسخ الرابط") }
                OptTile("download", "حفظ الصورة") { UI.optPost = null; saveToGallery(p.img.substringBefore("|")) }
            }
            Column(Modifier.padding(horizontal = 10.dp).clip(RoundedCornerShape(16.dp)).background(pal.s2)) {
                if (mine) {
                    OptRow("edit", "تعديل") { UI.optPost = null; UI.editPost = p }
                    OptRow("eye", "إخفاء عدد الإعجابات") { UI.optPost = null; Store.toast("تم إخفاء عدد الإعجابات") }
                    OptRow("comment", "إيقاف التعليقات") { UI.optPost = null; Store.toast("تم إيقاف التعليقات") }
                    Divider(); OptRow("trash", "حذف", pal.red) { UI.optPost = null; UI.confirm = Triple("حذف المنشور؟", "ما تقدر ترجع المنشور بعد الحذف.") { a.posts.remove(p); Store.save(); if (Cloud.enabled) Store.scope.launch { Cloud.deletePost(p.id) }; Store.toast("تم حذف المنشور") } }
                } else {
                    OptRow("star", if (a.settings.on("fav_${p.user}", false)) "إزالة من المفضلة" else "إضافة إلى المفضلة") { a.settings.flags["fav_${p.user}"] = !a.settings.on("fav_${p.user}", false); Store.save(); UI.optPost = null; Store.toast("تم التحديث") }
                    OptRow("userplus", if (a.follows[p.user] == true) "إلغاء المتابعة" else "متابعة") { Store.toggleFollow(p.user); UI.optPost = null }
                    OptRow("info", "حول هذا الحساب") { UI.optPost = null; Store.go("profile", p.user) }
                    OptRow("x", "إخفاء") { a.hidden[p.id] = true; UI.optPost = null; Store.save(); Store.toast("لن تظهر لك منشورات مماثلة") }
                    Divider(); OptRow("info", "إبلاغ", pal.red) { UI.optPost = null; Store.toast("شكراً، راح نراجع المنشور") }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
    Sheet(sp != null, { UI.sharePost = null }) {
        val p = lastShare
        if (p != null) {
            T("مشاركة المنشور", 18.sp, 800, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                PEOPLE.filter { a.blocked[it.id] != true }.forEach { pr ->
                    var sent by remember(p.id) { mutableStateOf(false) }
                    Box(Modifier.padding(horizontal = 14.dp)) {
                        PersonRow(pr, onClick = {}, right = { Btn(if (sent) "تم الإرسال" else "إرسال", { if (!sent) { sent = true; Store.send(pr.id, "منشور من @${Store.handleOf(p.user)}" + if (p.caption.isNotBlank()) "\n${p.caption}" else "", img = p.img.substringBefore("|")) } }, style = if (sent) "s" else "p", small = true) })
                    }
                }
            }
        }
    }
    val cp = UI.commentPost
    var lastC by remember { mutableStateOf<Post?>(null) }
    if (cp != null) lastC = cp
    Sheet(cp != null, { UI.commentPost = null }) {
        val p = lastC
        if (p != null) {
            var txt by remember(p.id) { mutableStateOf("") }
            T("التعليقات", 17.sp, 800, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
            Divider()
            Column(Modifier.heightIn(min = 160.dp, max = 360.dp).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp)) {
                val cs = Store.commentsOf(p)
                if (cs.isEmpty()) Empty("comment", "لا توجد تعليقات بعد", "كن أول من يعلّق")
                cs.forEach { c -> Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatar(Store.avatarOf(c.user), 34.dp)
                    Column(Modifier.weight(1f)) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { T(Store.handleOf(c.user), 13.5.sp, 700); T("الآن", 12.sp, 400, pal.m) }; T(c.text, 14.sp, 400) }
                } }
            }
            Row(Modifier.fillMaxWidth().imePadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Avatar(a.avatar, 36.dp)
                Box(Modifier.weight(1f)) { Field(txt, { txt = it }, "أضف تعليقاً...") }
                val ok = txt.isNotBlank()
                Box(Modifier.size(44.dp).clip(CircleShape).background(if (ok) pal.t else pal.s2).pressScale({ if (ok) { a.cmts[p.id] = (a.cmts[p.id] ?: emptyList()) + Cmt("me", txt.trim()); if (Cloud.enabled) Cloud.comment(p.id, txt.trim(), p.user); txt = ""; Store.save() } }, 0.88f), contentAlignment = Alignment.Center) { Ic("send", 20.dp, if (ok) pal.onBtn else pal.m) }
            }
        }
    }
    val ep = UI.editPost
    if (ep != null) {
        var txt by remember(ep) { mutableStateOf(ep.caption) }
        Sheet(true, { UI.editPost = null }) {
            T("تعديل التعليق", 18.sp, 800, modifier = Modifier.padding(14.dp))
            Box(Modifier.padding(horizontal = 14.dp).imePadding()) { Field(txt, { txt = it }, "اكتب تعليقاً...", singleLine = false, minLines = 3) }
            Box(Modifier.padding(14.dp)) { Btn("حفظ", { ep.caption = txt; Store.save(); UI.editPost = null; Store.toast("تم الحفظ") }, Modifier.fillMaxWidth()) }
        }
    }
    val cf = UI.confirm
    if (cf != null) {
        Box(Modifier.fillMaxSize().background(Color(0xAA000000)).tap { UI.confirm = null }, contentAlignment = Alignment.Center) {
            Column(Modifier.padding(32.dp).clip(RoundedCornerShape(20.dp)).background(pal.s1).tap {}.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T(cf.first, 18.sp, 800); T(cf.second, 14.sp, 400, pal.m, align = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("إلغاء", { UI.confirm = null }, Modifier.weight(1f), "s", small = true)
                    Btn("تأكيد", { cf.third(); UI.confirm = null }, Modifier.weight(1f), "p", small = true)
                }
            }
        }
    }
}

@Composable
fun OptTile(icon: String, label: String, on: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.width(84.dp).pressScale(onClick, 0.9f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(pal.s2), contentAlignment = Alignment.Center) { Ic(icon, 26.dp, pal.t, filled = on) }
        T(label, 12.sp, 500, align = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, lh = 1.2f)
    }
}

@Composable
fun OptRow(icon: String, text: String, color: Color = pal.t, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressScale(onClick, 0.99f).padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Ic(icon, 22.dp, color); T(text, 15.5.sp, 600, color, Modifier.weight(1f), lh = 1.25f)
    }
}
