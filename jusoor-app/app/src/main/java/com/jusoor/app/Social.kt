package com.jusoor.app

import android.content.Intent
import android.net.Uri
import org.json.JSONObject

/** Google / Facebook sign-in through Supabase OAuth (browser redirect, tokens come back on jusoor://auth). */
object Social {
    private const val BASE = "https://wlaubtcencsshjdxiukc.supabase.co/auth/v1"

    fun start(provider: String) {
        try {
            val url = "$BASE/authorize?provider=$provider&redirect_to=" + Uri.encode("jusoor://auth")
            Store.ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) { Store.toast("تعذّر فتح المتصفح") }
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
