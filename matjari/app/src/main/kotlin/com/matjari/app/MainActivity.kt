package com.matjari.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // extras اختيارية لالتقاط لقطات المعاينة فقط
        val demo = intent.getStringExtra("demo_screen"); val theme = intent.getIntExtra("demo_theme", 0)
        setContent { MatjariApp(demo, theme, intent.getBooleanExtra("demo_admin", false), (intent.getStringExtra("demo_arg") ?: "").let { if (it == "-") "" else it }) }
    }
}
