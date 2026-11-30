package com.gramly.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InboxScreen(vm: AppVM, isTab: Boolean = false) {
    val me = vm.me ?: return
    val convs = vmData(vm) { vm.repo.conversations(me.id) }.value ?: emptyList()
    val sugg = vmData(vm) { vm.repo.suggestions(me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        ScreenBar(if (isTab) "الرسائل" else me.username, if (isTab) null else ({ vm.pop() }))
        LazyColumn(contentPadding = PaddingValues(bottom = 130.dp)) {
            item { Text("المحادثات", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            if (convs.isEmpty()) item { Text("لا توجد محادثات بعد. ابدأ محادثة من الاقتراحات أدناه.", Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(convs, key = { it.other.id }) { c ->
                Row(Modifier.fillMaxWidth().clickable { vm.push(Route.Chat(c.other.id)) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c.other, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.other.username, fontWeight = if (c.unread > 0) FontWeight.Bold else FontWeight.Normal)
                        Text((if (c.last.fromId == me.id) "أنت: " else "") + c.last.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp,
                            color = if (c.unread > 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (c.unread > 0) FontWeight.SemiBold else FontWeight.Normal)
                    }
                    Text(ago(c.last.createdAt), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (c.unread > 0) { Spacer(Modifier.width(8.dp)); Box(Modifier.size(9.dp).background(Blue, androidx.compose.foundation.shape.CircleShape)) }
                }
            }
            item { Text("اقتراحات", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            items(sugg, key = { "s${it.id}" }) { u -> UserRow(vm, u) { TextButton({ vm.push(Route.Chat(u.id)) }) { Text("مراسلة", color = Blue) } } }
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
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ vm.pop() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") }
            Avatar(other, 36.dp, onClick = { vm.push(Route.Profile(other.id)) })
            Spacer(Modifier.width(10.dp))
            Column { Text(other.username, fontWeight = FontWeight.Bold, fontSize = 15.sp); Text(other.fullName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        HorizontalDivider()
        val listState = rememberLazyListStateCompat(msgs.size)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (msgs.isEmpty()) item { Text("ابدأ المحادثة مع ${other.fullName}", Modifier.fillMaxWidth().padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(msgs, key = { it.id }) { m ->
                val mine = m.fromId == me.id
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End) {
                    Box(
                        Modifier.widthIn(max = 280.dp).background(if (mine) Blue else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 9.dp),
                    ) { Text(m.text, color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 15.sp) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("رسالة...") }, shape = RoundedCornerShape(26.dp), maxLines = 4)
            IconButton({ if (text.isNotBlank()) { vm.send(other, text); text = "" } }, enabled = text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Filled.Send, "إرسال", tint = if (text.isNotBlank()) Blue else Color.Gray)
            }
        }
    }
}

@Composable
private fun rememberLazyListStateCompat(count: Int): androidx.compose.foundation.lazy.LazyListState {
    val st = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(count) { if (count > 0) st.animateScrollToItem(count - 1) }
    return st
}

@Composable
fun NotificationsScreen(vm: AppVM) {
    val me = vm.me ?: return
    val list = vmData(vm) { vm.repo.notifications(me.id) }.value ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        ScreenBar("الإشعارات", { vm.pop() })
        LazyColumn {
            if (list.isEmpty()) item { Text("لا توجد إشعارات بعد. شارك منشورا وستظهر التفاعلات هنا.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                    Avatar(n.actor, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(buildAnnotated(n.actor.username, msg, ago(n.createdAt)), Modifier.weight(1f), fontSize = 14.sp)
                }
            }
        }
    }
}

private fun buildAnnotated(user: String, msg: String, time: String) = androidx.compose.ui.text.buildAnnotatedString {
    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)) { append(user) }
    append(" $msg ")
    withStyle(androidx.compose.ui.text.SpanStyle(color = Color.Gray, fontSize = 12.sp)) { append(time) }
}
