package com.jusoor.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        Store.init(this)
        if (intent.getBooleanExtra("demo_chat", false)) Store.demoChat()
        intent.getStringExtra("demo_route")?.let { Store.demoChat(it.substringBefore(":"), it.substringAfter(":", "")) }
        intent.getStringExtra("demo_video")?.let { Store.demoReel(it) }
        setContent { JusoorApp() }
        Social.act = this
        if (android.os.Build.VERSION.SDK_INT >= 33) registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        handleAuth(intent)
    }

    @Deprecated("fb")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Social.cm.onActivityResult(requestCode, resultCode, data)
    }

    override fun onStart() { super.onStart(); Store.fg = true; Store.startUsageTimer() }
    override fun onStop() { super.onStop(); Store.fg = false }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuth(intent)
    }

    private fun handleAuth(i: Intent?) {
        val nr = i?.getStringExtra("nr")
        if (!nr.isNullOrEmpty() && Store.me != null) {
            val x = i.getStringExtra("nx").orEmpty()
            if (nr == "call") { Notifier.cancel(9001); if (x == "decline") Store.endCall() }
            else Store.go(nr, i.getStringExtra("na").orEmpty(), i.getStringExtra("nb").orEmpty())
            i.removeExtra("nr")
        }
        val u = i?.data ?: return
        if (u.scheme == "jusoor" && u.host == "auth") { Social.onCallback((u.fragment ?: u.query).orEmpty()); i.data = null }
    }
}
