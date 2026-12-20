package com.jusoor.app

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Google / Facebook sign-in through Supabase OAuth (browser redirect, tokens come back on jusoor://auth). */
object Social {
    private const val BASE = "https://wlaubtcencsshjdxiukc.supabase.co/auth/v1"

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

    private fun googleIn(a: android.app.Activity) {
        Store.scope.launch {
            try {
                val opt = com.google.android.libraries.identity.googleid.GetGoogleIdOption.Builder()
                    .setServerClientId(GOOGLE_CLIENT_ID).setFilterByAuthorizedAccounts(false).build()
                val req = androidx.credentials.GetCredentialRequest.Builder().addCredentialOption(opt).build()
                val res = androidx.credentials.CredentialManager.create(a).getCredential(a, req)
                val c = res.credential
                if (c is androidx.credentials.CustomCredential && c.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val g = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(c.data)
                    val j = JSONObject(String(android.util.Base64.decode(g.idToken.split(".")[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)))
                    val email = j.optString("email").lowercase()
                    if (email.isEmpty()) Store.toast("الحساب ما رجّع بريد") else Store.socialLogin(email, g.displayName ?: email.substringBefore("@"))
                } else Store.toast("نوع الدخول غير مدعوم")
            } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
            } catch (e: Throwable) { Store.toast("فشل الدخول بـ Google: ${e.javaClass.simpleName} ${e.message?.take(80) ?: ""}") }
        }
    }

    private fun facebookIn(a: androidx.activity.ComponentActivity) {
        val lm = com.facebook.login.LoginManager.getInstance()
        lm.registerCallback(cm, object : com.facebook.FacebookCallback<com.facebook.login.LoginResult> {
            override fun onSuccess(result: com.facebook.login.LoginResult) {
                val r = com.facebook.GraphRequest.newMeRequest(result.accessToken, com.facebook.GraphRequest.GraphJSONObjectCallback { o, _ ->
                    val id = o?.optString("id").orEmpty()
                    val email = o?.optString("email").orEmpty().lowercase().ifEmpty { if (id.isNotEmpty()) "fb$id@facebook.jusoor" else "" }
                    if (email.isEmpty()) Store.toast("تعذّر قراءة بيانات فيسبوك") else Store.socialLogin(email, o?.optString("name").orEmpty().ifEmpty { email.substringBefore("@") })
                })
                r.parameters = android.os.Bundle().apply { putString("fields", "id,name,email") }; r.executeAsync()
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
