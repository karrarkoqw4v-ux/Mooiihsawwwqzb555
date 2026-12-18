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
                var forgot by remember { mutableStateOf(false) }
                val view = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = user != null || forgot
                        isAppearanceLightNavigationBars = user != null || forgot
                    }
                }
                val u = user
                val authed = { user = UserStore.current(ctx); forgot = false }
                if (u == null && forgot) ForgotFlow(onBack = { forgot = false }, onAuthed = authed)
                else if (u == null) WelcomeScreen(onAuthed = authed, onForgot = { forgot = true })
                else HomeScreen(u, onLogout = { UserStore.logOut(ctx); user = null })
            }
        }
    }
}
