package com.appbuilder.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import com.appbuilder.app.ui.AppModel
import com.appbuilder.app.ui.AuthScreen
import com.appbuilder.app.ui.HomeScreen
import com.appbuilder.app.ui.Screen

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val screen by model.screen.collectAsState()
                    when (screen) {
                        Screen.AUTH -> AuthScreen(model)
                        Screen.HOME -> HomeScreen(model)
                    }
                }
            }
        }
    }
}
