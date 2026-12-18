package com.tawasol.app

import android.content.Context
import android.util.Patterns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

data class User(val username: String, val email: String)

/** حسابات محلية على هذا الجهاز فقط: لا يوجد سيرفر، فالتحقق من تكرار الاسم/البريد يخص هذا الجهاز. */
object UserStore {
    private fun file(ctx: Context) = File(ctx.filesDir, "users.json")
    private fun load(ctx: Context): JSONArray =
        file(ctx).takeIf { it.exists() }?.let { runCatching { JSONArray(it.readText()) }.getOrNull() } ?: JSONArray()

    private fun hash(password: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + password).toByteArray()).joinToString("") { "%02x".format(it) }

    fun validEmail(e: String) = Patterns.EMAIL_ADDRESS.matcher(e.trim()).matches()

    /** يرجع null عند النجاح أو نص الخطأ. */
    fun signUp(ctx: Context, username: String, email: String, password: String, confirm: String): String? {
        val u = username.trim(); val e = email.trim().lowercase()
        if (u.length < 3) return "اسم المستخدم 3 أحرف على الأقل"
        if (!validEmail(e)) return "البريد الإلكتروني غير صحيح"
        if (password.length < 8) return "كلمة السر 8 أحرف على الأقل"
        if (password != confirm) return "كلمتا السر غير متطابقتين"
        val arr = load(ctx)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.getString("username").equals(u, true)) return "اسم المستخدم مأخوذ"
            if (o.getString("email") == e) return "هذا البريد مسجّل مسبقاً"
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        arr.put(JSONObject().put("username", u).put("email", e).put("salt", salt).put("hash", hash(password, salt)))
        file(ctx).writeText(arr.toString())
        setSession(ctx, e)
        return null
    }

    fun logIn(ctx: Context, email: String, password: String): String? {
        val e = email.trim().lowercase()
        if (e.isEmpty() || password.isEmpty()) return "اكتب البريد وكلمة السر"
        val arr = load(ctx)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.getString("email") == e) {
                if (hash(password, o.getString("salt")) == o.getString("hash")) { setSession(ctx, e); return null }
                return "كلمة السر غير صحيحة"
            }
        }
        return "لا يوجد حساب بهذا البريد"
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("session", Context.MODE_PRIVATE)
    private fun setSession(ctx: Context, email: String) = prefs(ctx).edit().putString("email", email).apply()
    fun logOut(ctx: Context) = prefs(ctx).edit().remove("email").apply()

    fun current(ctx: Context): User? {
        val e = prefs(ctx).getString("email", null) ?: return null
        val arr = load(ctx)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.getString("email") == e) return User(o.getString("username"), e)
        }
        return null
    }
}

/** إرسال رمز التحقق يحتاج خدمة بريد وسيرفر؛ غير موجودة بعد، فلا نتظاهر بالإرسال. */
object CodeSender {
    fun send(email: String): String? =
        "إرسال الرمز عبر البريد يحتاج سيرفر وخدمة بريد، وهي غير مفعّلة في هذه النسخة."
}

fun UserStore.resetPassword(ctx: Context, email: String, newPassword: String, confirm: String): String? {
    if (newPassword.length < 8) return "كلمة السر 8 أحرف على الأقل"
    if (newPassword != confirm) return "كلمتا السر غير متطابقتين"
    val f = java.io.File(ctx.filesDir, "users.json")
    val arr = runCatching { org.json.JSONArray(f.readText()) }.getOrNull() ?: return "لا يوجد حساب بهذا البريد"
    val e = email.trim().lowercase()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        if (o.getString("email") == e) {
            val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            val h = java.security.MessageDigest.getInstance("SHA-256").digest((salt + newPassword).toByteArray()).joinToString("") { "%02x".format(it) }
            o.put("salt", salt).put("hash", h)
            f.writeText(arr.toString())
            return logIn(ctx, e, newPassword)
        }
    }
    return "لا يوجد حساب بهذا البريد"
}

/** بريد أو رقم استرداد اختياري للحساب الحالي. يرجع null عند النجاح أو نص الخطأ. */
fun UserStore.setRecovery(ctx: Context, isEmail: Boolean, value: String): String? {
    val v = value.trim()
    if (isEmail && !validEmail(v)) return "بريد الاسترداد غير صحيح"
    if (!isEmail && v.filter { it.isDigit() }.length < 8) return "رقم الاسترداد غير صحيح"
    val cur = current(ctx) ?: return "سجّل الدخول أولاً"
    val f = java.io.File(ctx.filesDir, "users.json")
    val arr = runCatching { org.json.JSONArray(f.readText()) }.getOrNull() ?: return "تعذّر الحفظ"
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        if (o.getString("email") == cur.email) { o.put(if (isEmail) "recoveryEmail" else "recoveryPhone", v); f.writeText(arr.toString()); return null }
    }
    return "تعذّر الحفظ"
}
