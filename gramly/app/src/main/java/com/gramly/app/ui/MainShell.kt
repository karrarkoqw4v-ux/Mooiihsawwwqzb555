package com.gramly.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun MainShell(vm: AppVM) {
    val me = vm.me ?: return
    BackHandler(enabled = vm.stack.isNotEmpty() || vm.tab != 0 || vm.commentsFor != null) {
        when {
            vm.commentsFor != null -> vm.commentsFor = null
            vm.stack.isNotEmpty() -> vm.pop()
            else -> vm.tab = 0
        }
    }
    val top = vm.stack.lastOrNull()
    val full = top is Route.Story || top is Route.Reels
    val hideBar = full || top is Route.Chat || top is Route.EditProfile
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            when (vm.tab) {
                0 -> HomeScreen(vm)
                1 -> ExploreScreen(vm)
                2 -> CreateScreen(vm)
                3 -> InboxScreen(vm, isTab = true)
                else -> ProfileScreen(vm, me.id, isTab = true)
            }
        }
        if (top != null) {
            Box(
                Modifier.fillMaxSize().background(if (full) Brush.verticalGradient(listOf(Color.Black, Color.Black)) else appBrush)
                    .then(if (full) Modifier else Modifier.statusBarsPadding())
                    .then(if (hideBar || full) Modifier else Modifier.padding(bottom = 96.dp)),
            ) {
                when (top) {
                    is Route.Notifications -> NotificationsScreen(vm)
                    is Route.Inbox -> InboxScreen(vm)
                    is Route.Chat -> ChatScreen(vm, top.userId)
                    is Route.Profile -> ProfileScreen(vm, top.userId, isTab = false)
                    is Route.EditProfile -> EditProfileScreen(vm)
                    is Route.Settings -> SettingsScreen(vm)
                    is Route.Saved -> SavedScreen(vm)
                    is Route.Story -> StoryViewer(vm, top.userId)
                    is Route.Reels -> ReelsScreen(vm)
                    is Route.PostDetail -> PostDetailScreen(vm, top.postId)
                    is Route.People -> PeopleScreen(vm, top.userId, top.followers)
                }
            }
        }
        if (!hideBar) FloatingBar(vm, Modifier.align(Alignment.BottomCenter))
        vm.commentsFor?.let { CommentsSheet(vm, it) }
    }
}

@Composable
private fun NavIcon(selected: Boolean, on: ImageVector, off: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable { onClick() }.semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
        Icon(if (selected) on else off, null, tint = if (selected) Color.White else Color(0x99FFFFFF), modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun FloatingBar(vm: AppVM, modifier: Modifier) {
    val go = { i: Int -> vm.stack.clear(); vm.tab = i }
    val sel = { i: Int -> vm.tab == i && vm.stack.isEmpty() }
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp).fillMaxWidth().height(66.dp)
            .clip(RoundedCornerShape(33.dp)).background(Color(0xE63B3338)),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
    ) {
        NavIcon(sel(0), Icons.Filled.Home, Icons.Outlined.Home, "الرئيسية") { go(0) }
        NavIcon(sel(1), Icons.Filled.Search, Icons.Outlined.Search, "بحث") { go(1) }
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFC857FF), Color(0xFF8E22DA))))
                .clickable { go(2) }.semantics { contentDescription = "إنشاء" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        NavIcon(sel(3), Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "الرسائل") { go(3) }
        NavIcon(sel(4), Icons.Filled.Person, Icons.Outlined.Person, "الملف الشخصي") { go(4) }
    }
}
