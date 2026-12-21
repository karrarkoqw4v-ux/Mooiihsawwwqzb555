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
    val fl = Store.me?.settings?.flags
    val fs = if (fl?.get("fs_l") == true) 1.12f else if (fl?.get("fs_s") == true) 0.92f else 1.0f
    val d = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(LocalPal provides p, LocalLayoutDirection provides (if (Lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr), androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale.coerceAtMost(1.1f) * fs)) {
        Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.fillMaxHeight().widthIn(max = 560.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
                BackHandler(Store.stack.size > 1) { Store.back() }
                val top = Store.stack.lastOrNull()
                val showBanner = Store.call != null && top?.name != "call" && Store.me != null
                if (Store.me != null) CallHost()
                Column(Modifier.fillMaxSize()) {
                if (showBanner) CallBanner()
                Box(Modifier.weight(1f).fillMaxWidth().then(if (showBanner) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) {
                AnimatedContent(
                    top, Modifier.fillMaxSize(),
                    transitionSpec = {
                        val d = Store.dir
                        (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it * d / 3 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { it * d / 3 } + fadeOut(tween(200)))
                    }, label = "nav"
                ) { r -> if (r != null) ScreenHost(r) }
                }
                }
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
        "verify" -> VerifyScreen()
        "hello" -> HelloScreen()
        "socialsetup" -> SocialSetupScreen()
        "wallettransfer" -> TransferScreen()
        "wallet" -> TabShell("wallet") { WalletScreen() }
        "setmore" -> MoreSettingsScreen(r.a)
        "editname" -> EditNameScreen()
        "langs" -> LangScreen()
        "chpass" -> ChangePasswordScreen()
        "chemail" -> ChangeEmailScreen()
        "walletqr" -> WalletQrScreen()
        "walletscan" -> WalletScanScreen()
        "interests" -> InterestsScreen()
        "setup" -> SetupScreen()
        "editprofile" -> EditProfileScreen()
        "pro" -> ProScreen()
        "hlnew" -> HighlightEditScreen(r.a)
        "friends" -> FriendsScreen()
        "custom" -> CustomScreen()
        "home" -> TabShell("home") { HomeScreen() }
        "explore" -> TabShell("explore") { ExploreScreen() }
        "reels" -> TabShell("reels") { ReelsScreen() }
        "profile" -> if (r.a.isEmpty()) TabShell("profile") { ProfileScreen("me") } else ProfileScreen(r.a)
        "newpost" -> NewPostScreen(r.a)
        "create" -> CreateScreen(r.a.ifEmpty { "post" })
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
        "viewer" -> ViewerScreen(r.a, r.b.substringBefore("#").toIntOrNull() ?: 0, r.b.substringAfter("#", ""))
        "setgroup" -> SettingsGroupScreen(r.a)
        else -> Box(Modifier.fillMaxSize())
    }
}
