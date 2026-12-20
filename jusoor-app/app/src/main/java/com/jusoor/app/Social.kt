package com.jusoor.app

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URL

/** Google / Facebook sign-in through Supabase OAuth (browser redirect, tokens come back on jusoor://auth). */
object Social {
    private const val BASE = "https://wlaubtcencsshjdxiukc.supabase.co/auth/v1"

    suspend fun fetchPhoto(url: String): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val f = java.io.File(Store.ctx.filesDir, "social_${System.nanoTime()}.jpg")
            val c = URL(url).openConnection() as java.net.HttpURLConnection; c.connectTimeout = 8000; c.readTimeout = 8000
            c.inputStream.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            "f:" + f.absolutePath
        } catch (_: Throwable) { null }
    }

    var act: androidx.activity.ComponentActivity? = null
    val cm: com.facebook.CallbackManager = com.facebook.CallbackManager.Factory.create()
    const val GOOGLE_CLIENT_ID = "243958943928-o9dogphp7gk83r24lj3sb70inuldo43e.apps.googleusercontent.com"

    fun start(provider: String) {
        val a = act ?: return
        if (provider == "google") googleIn(a) else facebookIn(a)
    }

    private fun googleBrowser() {
        try {
            val url = "$BASE/authorize?provider=google&redirect_to=" + Uri.encode("jusoor://auth")
            Store.ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) { Store.toast("تعذّر فتح المتصفح") }
    }

    private fun googleIn(a: androidx.activity.ComponentActivity) {
        try {
            val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().requestProfile().build()
            val cl = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(a, gso)
            cl.signOut().addOnCompleteListener {
                var l: androidx.activity.result.ActivityResultLauncher<Intent>? = null
                l = a.activityResultRegistry.register("g_${System.nanoTime()}", androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
                    try {
                        val acc = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(r.data).getResult(com.google.android.gms.common.api.ApiException::class.java)
                        val email = acc.email.orEmpty().lowercase()
                        if (email.isEmpty()) Store.toast("الحساب ما رجّع بريد") else Store.socialLogin(email, acc.displayName ?: email.substringBefore("@"), acc.photoUrl?.toString()?.replace("s96-c", "s400-c") ?: "")
                    } catch (e: com.google.android.gms.common.api.ApiException) {
                        if (e.statusCode != 12501) Store.toast(if (e.statusCode == 10 || e.statusCode == 12500) "إعداد Google غير مكتمل (رمز ${e.statusCode}): تأكد من معرّف Android بنفس اسم الحزمة وبصمة SHA-1" else "فشل الدخول بـ Google (رمز ${e.statusCode})")
                    } catch (e: Throwable) { Store.toast("فشل الدخول بـ Google") }
                    l?.unregister()
                }
                l.launch(cl.signInIntent)
            }
        } catch (e: Throwable) { Store.toast("تعذّر بدء الدخول بـ Google") }
    }

    private fun facebookIn(a: androidx.activity.ComponentActivity) {
        val lm = com.facebook.login.LoginManager.getInstance()
        lm.registerCallback(cm, object : com.facebook.FacebookCallback<com.facebook.login.LoginResult> {
            override fun onSuccess(result: com.facebook.login.LoginResult) {
                val r = com.facebook.GraphRequest.newMeRequest(result.accessToken, com.facebook.GraphRequest.GraphJSONObjectCallback { o, _ ->
                    val id = o?.optString("id").orEmpty()
                    val email = o?.optString("email").orEmpty().lowercase().ifEmpty { if (id.isNotEmpty()) "fb$id@facebook.jusoor" else "" }
                    if (email.isEmpty()) Store.toast("تعذّر قراءة بيانات فيسبوك") else Store.socialLogin(email, o?.optString("name").orEmpty().ifEmpty { email.substringBefore("@") }, o?.optJSONObject("picture")?.optJSONObject("data")?.optString("url").orEmpty())
                })
                r.parameters = android.os.Bundle().apply { putString("fields", "id,name,email,picture.type(large)") }; r.executeAsync()
            }
            override fun onCancel() {}
            override fun onError(error: com.facebook.FacebookException) { Store.toast("فشل الدخول بفيسبوك: ${error.message}") }
        })
        lm.logInWithReadPermissions(a, cm, listOf("public_profile", "email"))
    }

    fun onCallback(frag: String) {
        val p = frag.split("&").mapNotNull { it.split("=", limit = 2).takeIf { x -> x.size == 2 } }.associate { it[0] to Uri.decode(it[1]) }
        val tok = p["access_token"]
        if (tok == null) { Store.toast(p["error_description"]?.replace('+', ' ') ?: "فشل الدخول"); return }
        try {
            val body = String(android.util.Base64.decode(tok.split(".")[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP))
            val j = JSONObject(body)
            val email = j.optString("email").lowercase()
            val md = j.optJSONObject("user_metadata")
            val name = md?.optString("full_name").orEmpty().ifEmpty { md?.optString("name").orEmpty() }.ifEmpty { email.substringBefore("@") }
            if (email.isEmpty()) { Store.toast("الحساب ما رجّع بريد إلكتروني"); return }
            Store.socialLogin(email, name)
        } catch (_: Throwable) { Store.toast("تعذّر قراءة بيانات الدخول") }
    }
}
