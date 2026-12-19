package com.tawasol.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val ctx = LocalContext.current
                var user by remember { mutableStateOf(UserStore.current(ctx)) }
                var screen by remember { mutableStateOf("welcome") }
                var homeLight by remember { mutableStateOf(false) }
                val light = if (user != null) homeLight else screen != "welcome"
                val view = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = light
                        isAppearanceLightNavigationBars = light
                    }
                }
                val u = user
                val authed = { user = UserStore.current(ctx); screen = "welcome" }
                if (u != null) HomeScreen(u, onLogout = { UserStore.logOut(ctx); user = null; screen = "welcome" }, onLightBars = { homeLight = it })
                else when (screen) {
                    "forgot" -> ForgotFlow(onBack = { screen = "login" }, onAuthed = authed)
                    "login" -> AuthFlow(AuthStep.LOGIN, onBack = { screen = "welcome" }, onForgot = { screen = "forgot" }, onAuthed = authed)
                    else -> WelcomeScreen(onEmail = { screen = "login" })
                }
            }
        }
    }
}
