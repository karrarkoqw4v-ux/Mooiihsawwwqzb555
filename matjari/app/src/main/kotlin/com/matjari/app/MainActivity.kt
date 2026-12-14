package com.matjari.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // واجهة كاملة الشاشة: شريطا الحالة والتنقل شفافان بنفس لون التطبيق
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        // extras اختيارية لالتقاط لقطات المعاينة فقط
        val demo = intent.getStringExtra("demo_screen"); Demo.on = demo != null; val theme = intent.getIntExtra("demo_theme", 0)
        setContent { MatjariApp(demo, theme, intent.getBooleanExtra("demo_admin", false), (intent.getStringExtra("demo_arg") ?: "").let { if (it == "-") "" else it }) }
    }
}
