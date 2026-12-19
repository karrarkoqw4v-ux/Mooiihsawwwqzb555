package com.appbuilder.shell

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var config: JSONObject
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        config = loadConfig()

        webView = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.setGeolocationEnabled(permAllowed("location"))
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest) {
                    val granted = request.resources.filter { res ->
                        when (res) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> permAllowed("camera")
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> permAllowed("microphone")
                            else -> false
                        }
                    }.toTypedArray()
                    if (granted.isNotEmpty()) request.grant(granted) else request.deny()
                }
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String,
                    callback: android.webkit.GeolocationPermissions.Callback
                ) {
                    callback.invoke(origin, permAllowed("location"), false)
                }
            }
        }
        setContentView(webView)

        val entry = config.optString("entryFile", "index.html")
        webView.loadUrl("file:///android_asset/www/$entry")

        val updateUrl = config.optString("updateCheckUrl", "")
        if (updateUrl.isNotBlank()) thread { checkForUpdate(updateUrl) }
    }

    private fun permAllowed(key: String): Boolean {
        val perms = config.optJSONObject("permissions") ?: return false
        return perms.optBoolean(key, false)
    }

    private fun loadConfig(): JSONObject {
        return try {
            val text = assets.open("config.json").bufferedReader().use { it.readText() }
            JSONObject(text)
        } catch (e: Exception) {
            JSONObject()
        }
    }

    private fun checkForUpdate(updateUrl: String) {
        try {
            val conn = URL(updateUrl).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val remote = JSONObject(body)
            val remoteVersion = remote.optInt("versionCode", -1)
            val localVersion = packageManager.getPackageInfo(packageName, 0).let {
                @Suppress("DEPRECATION") it.versionCode
            }
            if (remoteVersion > localVersion) {
                val html = remote.optString("updateMessageHtml", config.optString("updateMessageHtml", ""))
                val apkUrl = remote.optString("apkUrl", "")
                runOnUiThread { showUpdateDialog(html, apkUrl) }
            }
        } catch (e: Exception) {
            // لا يوجد اتصال أو السيرفر غير متاح الآن؛ لا نفعل شيئاً (لا تظاهر بنجاح وهمي)
        }
    }

    private fun showUpdateDialog(html: String, apkUrl: String) {
        if (isFinishing) return
        val dialogWebView = WebView(this)
        dialogWebView.settings.javaScriptEnabled = true
        val content = if (html.isNotBlank()) html else
            "<html><body style='font-family:sans-serif;padding:16px'><h3>تحديث جديد متوفر</h3><p>اضغط التحديث الآن وانتظر...</p></body></html>"
        dialogWebView.loadDataWithBaseURL(null, content, "text/html", "utf-8", null)
        AlertDialog.Builder(this)
            .setView(dialogWebView)
            .setPositiveButton("تحديث الآن") { _, _ ->
                if (apkUrl.isNotBlank()) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                }
            }
            .setNegativeButton("لاحقاً", null)
            .show()
    }
}
