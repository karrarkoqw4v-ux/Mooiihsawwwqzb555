package com.jusoor.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(this)
        setContent { JusoorApp() }
        Social.act = this
        handleAuth(intent)
    }

    @Deprecated("fb")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Social.cm.onActivityResult(requestCode, resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuth(intent)
    }

    private fun handleAuth(i: Intent?) {
        val u = i?.data ?: return
        if (u.scheme == "jusoor" && u.host == "auth") { Social.onCallback((u.fragment ?: u.query).orEmpty()); i.data = null }
    }
}
