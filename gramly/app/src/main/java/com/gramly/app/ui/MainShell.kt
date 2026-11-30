package com.gramly.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text

@Composable
fun MainShell(vm: AppVM) {
    val me = vm.me ?: return
    BackHandler(enabled = vm.stack.isNotEmpty() || vm.tab != 0 || vm.commentsFor != null || vm.createMenu) {
        when {
            vm.commentsFor != null -> vm.commentsFor = null
            vm.createMenu -> vm.createMenu = false
            vm.stack.isNotEmpty() -> vm.pop()
            else -> vm.tab = 0
        }
    }
    val top = vm.stack.lastOrNull()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).statusBarsPadding()) {
                when (vm.tab) {
                    0 -> HomeScreen(vm)
                    1 -> ExploreScreen(vm)
                    3 -> ReelsScreen(vm)
                    else -> ProfileScreen(vm, me.id, isTab = true)
                }
            }
            BottomBar(vm)
        }
        if (top != null) {
            val dark = top is Route.Story
            Box(
                Modifier.fillMaxSize().background(if (dark) androidx.compose.ui.graphics.SolidColor(Color.Black) else appBrush)
                    .then(if (dark) Modifier else Modifier.statusBarsPadding()),
            ) {
                when (top) {
                    is Route.Notifications -> NotificationsScreen(vm)
                    is Route.Inbox -> InboxScreen(vm)
                    is Route.Chat -> ChatScreen(vm, top.userId)
                    is Route.Profile -> ProfileScreen(vm, top.userId, isTab = false)
                    is Route.EditProfile -> EditProfileScreen(vm)
                    is Route.Saved -> SavedScreen(vm)
                    is Route.Story -> StoryViewer(vm, top.userId)
                    is Route.PostDetail -> PostDetailScreen(vm, top.postId)
                    is Route.People -> PeopleScreen(vm, top.userId, top.followers)
                    is Route.Create -> CreateScreen(vm, top.kind)
                    is Route.Settings -> SettingsScreen(vm)
                    is Route.Privacy -> PrivacyScreen(vm)
                    is Route.Security -> SecurityScreen(vm)
                    is Route.NotifSettings -> NotifSettingsScreen(vm)
                    is Route.Appearance -> AppearanceScreen(vm)
                    is Route.About -> AboutScreen(vm)
                }
            }
        }
        if (vm.createMenu) CreateMenuSheet(vm)
        vm.commentsFor?.let { CommentsSheet(vm, it) }
    }
}

@Composable
private fun BottomBar(vm: AppVM) {
    val me = vm.me ?: return
    val fg = if (vm.tab == 3) Color.White else MaterialTheme.colorScheme.onBackground
    Column(Modifier.fillMaxWidth().background(if (vm.tab == 3) Color.Black else MaterialTheme.colorScheme.background)) {
        HorizontalDivider(color = FieldStroke)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(66.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Tab(vm.tab == 0, Icons.Filled.Home, Icons.Outlined.Home, "الرئيسية", fg) { vm.stack.clear(); vm.tab = 0 }
            Tab(vm.tab == 1, Icons.Filled.Search, Icons.Outlined.Search, "بحث", fg) { vm.stack.clear(); vm.tab = 1 }
            Box(
                Modifier.size(50.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).background(accentBrush)
                    .clickable { vm.createMenu = true }.semantics { contentDescription = "إنشاء" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            Tab(vm.tab == 3, Icons.Filled.Movie, Icons.Outlined.Movie, "ريلز", fg) { vm.stack.clear(); vm.tab = 3 }
            Column(
                Modifier.width(64.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).clickable { vm.stack.clear(); vm.tab = 4 }.padding(vertical = 4.dp).semantics { contentDescription = "الملف الشخصي" },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Avatar(me, 28.dp, ring = vm.tab == 4)
                Text("حسابي", fontSize = 10.sp, color = if (vm.tab == 4) fg else Muted, fontWeight = if (vm.tab == 4) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun Tab(selected: Boolean, on: ImageVector, off: ImageVector, desc: String, fg: Color, onClick: () -> Unit) {
    val tint = if (selected) fg else Muted
    Column(
        Modifier.width(64.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 4.dp).semantics { contentDescription = desc },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(if (selected) on else off, null, tint = tint, modifier = Modifier.size(27.dp))
        Text(desc, fontSize = 10.sp, color = tint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}
