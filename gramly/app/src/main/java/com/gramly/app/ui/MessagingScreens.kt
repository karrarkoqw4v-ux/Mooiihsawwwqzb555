package com.gramly.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InboxScreen(vm: AppVM) {
    val me = vm.me ?: return
    var q by remember { mutableStateOf("") }
    val all = vmData(vm) { vm.repo.conversations(me.id) }.value ?: emptyList()
    val convs = all.filter { q.isBlank() || it.other.username.contains(q, true) || it.other.fullName.contains(q, true) }
    val sugg = vmData(vm) { vm.repo.suggestions(me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        ScreenBar("الرسائل", { vm.pop() })
        SearchBox(q, { q = it }, "بحث في الرسائل", Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (convs.isEmpty()) item { Text("لا توجد محادثات بعد. ابدأ محادثة من الاقتراحات أدناه.", Modifier.padding(16.dp), color = Muted) }
            items(convs, key = { it.other.id }) { c ->
                Row(Modifier.fillMaxWidth().clickable { vm.push(Route.Chat(c.other.id)) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c.other, 54.dp, ring = c.unread > 0)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.other.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text((if (c.last.fromId == me.id) "أنت: " else "") + c.last.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp,
                            color = if (c.unread > 0) MaterialTheme.colorScheme.onBackground else Muted,
                            fontWeight = if (c.unread > 0) FontWeight.SemiBold else FontWeight.Normal)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(ago(c.last.createdAt), fontSize = 11.sp, color = Muted)
                        if (c.unread > 0) Box(Modifier.padding(top = 6.dp).size(10.dp).background(Accent, CircleShape))
                    }
                }
            }
            item { Text("اقتراحات", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            items(sugg, key = { "s${it.id}" }) { u -> UserRow(vm, u) { SmallButton("مراسلة", true) { vm.push(Route.Chat(u.id)) } } }
        }
    }
}

@Composable
fun ChatScreen(vm: AppVM, otherId: Long) {
    val me = vm.me ?: return
    val other = vmData(vm, otherId) { vm.repo.user(otherId) }.value
    val msgs = vmData(vm, otherId) { vm.repo.messages(me.id, otherId) }.value ?: emptyList()
    var text by remember { mutableStateOf("") }
    if (other == null) return
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(other, 40.dp, onClick = { vm.push(Route.Profile(other.id)) })
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(other.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                Text("@" + other.username, fontSize = 12.sp, color = Muted)
            }
            TopIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "رجوع") { vm.pop() }
        }
        HorizontalDivider(color = FieldStroke)
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size - 1) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (msgs.isEmpty()) item { Text("ابدأ المحادثة مع ${other.fullName}", Modifier.fillMaxWidth().padding(24.dp), color = Muted) }
            items(msgs, key = { it.id }) { m ->
                val mine = m.fromId == me.id
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End) {
                    Box(
                        Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(18.dp)).then(if (mine) Modifier.background(accentBrush) else Modifier.background(FieldBg).border(1.dp, FieldStroke, RoundedCornerShape(18.dp)))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) { Text(m.text, color = if (mine) Color.White else MaterialTheme.colorScheme.onBackground, fontSize = 15.sp) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it }, Modifier.weight(1f), placeholder = { Text("اكتب رسالة...", color = Muted) }, shape = RoundedCornerShape(26.dp), maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = FieldBg, focusedContainerColor = FieldBg, unfocusedBorderColor = FieldStroke, focusedBorderColor = Accent),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (text.isNotBlank()) accentBrush else androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(FieldBg, FieldBg)))
                    .clickable(enabled = text.isNotBlank()) { vm.send(other, text); text = "" }.semantics { contentDescription = "إرسال" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = if (text.isNotBlank()) Color.White else Muted) }
        }
    }
}

@Composable
fun NotificationsScreen(vm: AppVM) {
    val me = vm.me ?: return
    var filter by remember { mutableIntStateOf(0) }
    val all = vmData(vm) { vm.repo.notifications(me.id) }.value ?: emptyList()
    val kinds = listOf("الكل" to null, "المتابعات" to "follow", "الإعجابات" to "like", "التعليقات" to "comment")
    val list = all.filter { kinds[filter].second == null || it.type == kinds[filter].second }
    Column(Modifier.fillMaxSize()) {
        ScreenBar("الإشعارات", { vm.pop() })
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEachIndexed { i, (t, _) ->
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp)).then(if (filter == i) Modifier.background(accentBrush) else Modifier.border(1.dp, FieldStroke, RoundedCornerShape(20.dp)))
                        .clickable { filter = i }.padding(horizontal = 14.dp, vertical = 7.dp),
                ) { Text(t, fontSize = 13.sp, color = if (filter == i) Color.White else MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium) }
            }
        }
        LazyColumn {
            if (list.isEmpty()) item { Text("لا توجد إشعارات هنا. شارك منشورا وستظهر التفاعلات.", Modifier.padding(24.dp), color = Muted) }
            items(list, key = { it.id }) { n ->
                val msg = when (n.type) {
                    "follow" -> "بدأ بمتابعتك."
                    "like" -> "أعجبه منشورك."
                    else -> "علّق: ${n.text}"
                }
                Row(
                    Modifier.fillMaxWidth().clickable { if (n.postId != null) vm.push(Route.PostDetail(n.postId)) else vm.push(Route.Profile(n.actor.id)) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(n.actor, 46.dp, ring = true)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(n.actor.username) }
                            append(" $msg ")
                            withStyle(SpanStyle(color = Muted, fontSize = 12.sp)) { append(ago(n.createdAt)) }
                        }, Modifier.weight(1f), fontSize = 14.sp,
                    )
                    if (n.type == "follow") {
                        val st = vmData(vm, n.actor.id) { vm.repo.stats(n.actor.id, me.id) }.value
                        if (st != null) SmallButton(if (st.iFollow) "تتابعه" else "متابعة", !st.iFollow) { vm.toggleFollow(n.actor.id, st.iFollow) }
                    } else if (n.postId != null) {
                        val pv = vmData(vm, n.postId) { vm.repo.post(n.postId, me.id) }.value
                        if (pv != null) PostImage(pv, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                    }
                }
            }
        }
    }
}
