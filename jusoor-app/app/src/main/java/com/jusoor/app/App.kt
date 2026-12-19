package com.jusoor.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
fun JusoorApp() {
    val theme = Store.me?.settings?.theme ?: "midnight"
    val p = when (theme) { "navy" -> PalNavy; "light" -> PalLight; else -> PalMidnight }
    CompositionLocalProvider(LocalPal provides p, LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.fillMaxHeight().widthIn(max = 560.dp).fillMaxWidth()) {
                BackHandler(Store.stack.size > 1) { Store.back() }
                val top = Store.stack.lastOrNull()
                AnimatedContent(
                    top, Modifier.fillMaxSize(),
                    transitionSpec = {
                        val d = Store.dir
                        (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it * d / 3 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { it * d / 3 } + fadeOut(tween(200)))
                    }, label = "nav"
                ) { r -> if (r != null) ScreenHost(r) }
                if (Store.me != null) GlobalSheets()
                ToastHost()
            }
        }
    }
}

@Composable
fun ScreenHost(r: Route) {
    when (r.name) {
        "welcome" -> WelcomeScreen()
        "login" -> LoginScreen()
        "signup" -> SignupScreen()
        "reset" -> ResetScreen()
        "interests" -> InterestsScreen()
        "setup" -> SetupScreen()
        "editprofile" -> SetupScreen(true)
        "friends" -> FriendsScreen()
        "custom" -> CustomScreen()
        "home" -> TabShell("home") { HomeScreen() }
        "explore" -> TabShell("explore") { ExploreScreen() }
        "reels" -> TabShell("reels") { ReelsScreen() }
        "profile" -> if (r.a.isEmpty()) TabShell("profile") { ProfileScreen("me") } else ProfileScreen(r.a)
        "newpost" -> NewPostScreen()
        "post" -> PostScreen(r.a)
        "story" -> StoryScreen(r.a)
        "settings" -> SettingsScreen()
        "notifs" -> NotifsScreen()
        "requests" -> RequestsScreen()
        "messages" -> MessagesScreen()
        "chat" -> ChatScreen(r.a)
        "call" -> CallScreen()
        "flist" -> FollowListScreen(r.a, r.b)
        "saved" -> SavedScreen()
        "blocked" -> BlockedScreen()
        "activity" -> ActivityScreen()
        "help" -> HelpScreen()
        else -> Box(Modifier.fillMaxSize())
    }
}
