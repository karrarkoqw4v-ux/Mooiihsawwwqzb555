package com.gramly.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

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
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0),
            bottomBar = { BottomBar(vm) },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize().then(if (vm.tab == 3) Modifier else Modifier.statusBarsPadding())) {
                when (vm.tab) {
                    0 -> HomeScreen(vm)
                    1 -> ExploreScreen(vm)
                    2 -> CreateScreen(vm)
                    3 -> ReelsScreen(vm)
                    else -> ProfileScreen(vm, me.id, isTab = true)
                }
            }
        }
        val top = vm.stack.lastOrNull()
        if (top != null) {
            Surface(Modifier.fillMaxSize(), color = if (top is Route.Story) Color.Black else MaterialTheme.colorScheme.background) {
                Box(Modifier.fillMaxSize().then(if (top is Route.Story) Modifier else Modifier.statusBarsPadding())) {
                    when (top) {
                        is Route.Notifications -> NotificationsScreen(vm)
                        is Route.Inbox -> InboxScreen(vm)
                        is Route.Chat -> ChatScreen(vm, top.userId)
                        is Route.Profile -> ProfileScreen(vm, top.userId, isTab = false)
                        is Route.EditProfile -> EditProfileScreen(vm)
                        is Route.Settings -> SettingsScreen(vm)
                        is Route.Saved -> SavedScreen(vm)
                        is Route.Story -> StoryViewer(vm, top.userId)
                        is Route.PostDetail -> PostDetailScreen(vm, top.postId)
                        is Route.People -> PeopleScreen(vm, top.userId, top.followers)
                    }
                }
            }
        }
        vm.commentsFor?.let { CommentsSheet(vm, it) }
    }
}

@Composable
private fun BottomBar(vm: AppVM) {
    val me = vm.me ?: return
    NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = androidx.compose.ui.unit.Dp(0f)) {
        val items = listOf(
            Triple(0, Icons.Filled.Home, Icons.Outlined.Home),
            Triple(1, Icons.Filled.Search, Icons.Outlined.Search),
            Triple(2, Icons.Filled.AddBox, Icons.Outlined.AddBox),
            Triple(3, Icons.Filled.Movie, Icons.Outlined.Movie),
        )
        val names = listOf("الرئيسية", "استكشاف", "إنشاء", "ريلز")
        items.forEach { (i, on, off) ->
            NavigationBarItem(
                selected = vm.tab == i && vm.stack.isEmpty(),
                onClick = { vm.stack.clear(); vm.tab = i },
                icon = { Icon(if (vm.tab == i) on else off, names[i]) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent, selectedIconColor = MaterialTheme.colorScheme.onBackground, unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
        NavigationBarItem(
            selected = vm.tab == 4 && vm.stack.isEmpty(),
            onClick = { vm.stack.clear(); vm.tab = 4 },
            icon = { Box(Modifier.semantics { contentDescription = "الملف الشخصي" }) { Avatar(me, androidx.compose.ui.unit.Dp(26f), ring = vm.tab == 4) } },
            colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
        )
    }
}

