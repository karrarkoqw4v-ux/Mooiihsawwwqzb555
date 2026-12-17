package com.devicecare.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.devicecare.app.game.GameBoostService
import com.devicecare.app.ui.AppsScreen
import com.devicecare.app.ui.CleanScreen
import com.devicecare.app.ui.DeviceCareTheme
import com.devicecare.app.ui.GameScreen
import com.devicecare.app.ui.HomeScreen
import com.devicecare.app.ui.PermissionsScreen
import com.devicecare.app.ui.QuickScreen
import com.devicecare.app.ui.Screen
import com.devicecare.app.ui.TempScreen
import com.devicecare.app.ui.rememberPermState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the system bars (transparent) and let the UI add safe-area padding itself.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        // If a previous focus session was cut short (crash / force-stop), undo what it changed.
        GameBoostService.restoreIfStale(this)
        setContent {
            DeviceCareTheme {
                val perms = rememberPermState()
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val snap = androidx.compose.runtime.remember(perms.version) { com.devicecare.app.perf.Snapshot.read(ctx) }
                var screen by rememberSaveable { mutableStateOf(Screen.HOME.name) }
                val back = { screen = Screen.HOME.name }
                when (Screen.valueOf(screen)) {
                    Screen.HOME -> HomeScreen(perms, snap) { screen = it.name }
                    Screen.APPS -> AppsScreen(back)
                    Screen.CLEAN -> CleanScreen(perms, back)
                    Screen.QUICK -> QuickScreen(perms, back)
                    Screen.TEMP -> TempScreen(perms, back)
                    Screen.GAME -> GameScreen(perms, back) { screen = Screen.FOCUS.name }
                    Screen.FOCUS -> com.devicecare.app.ui.FocusSettingsScreen(perms) { screen = Screen.GAME.name }
                    Screen.SETTINGS -> com.devicecare.app.ui.SettingsScreen(back) { screen = Screen.FOCUS.name }
                    Screen.FILES -> com.devicecare.app.ui.FilesScreen(perms, back)
                    Screen.PERMS -> PermissionsScreen(perms, back)
                }
            }
        }
    }
}
