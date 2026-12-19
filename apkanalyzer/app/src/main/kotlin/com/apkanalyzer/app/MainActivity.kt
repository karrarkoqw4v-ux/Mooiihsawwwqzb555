package com.apkanalyzer.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apkanalyzer.app.ui.*
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incoming = incomingUri(intent)
        setContent {
            AppTheme {
                val vm: AppModel = viewModel()
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    uri?.let { vm.load(it) }
                }
                remember(incoming) { incoming?.let { vm.load(it) }; true }

                when (vm.screen) {
                    Screen.HOME -> HomeScreen(onPick = { picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")) })
                    Screen.DASHBOARD -> DashboardScreen(
                        vm,
                        onBrowse = { vm.screen = Screen.FILES },
                        onInstall = { signedApk -> installApk(signedApk) },
                    )
                    Screen.FILES -> FileTreeScreen(vm, onBack = { vm.screen = Screen.DASHBOARD })
                    Screen.EDITOR -> EditorScreen(vm, onBack = { vm.screen = Screen.FILES })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun incomingUri(i: Intent?): Uri? {
        if (i == null) return null
        return when (i.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> i.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }
    }

    private fun installApk(apk: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", apk)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
    }
}
