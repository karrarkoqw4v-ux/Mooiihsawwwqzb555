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

// ===== بحث، متابعة، بحث أخير، خلفية: كلها محلية على الجهاز =====
private fun UserStore.allUsers(ctx: Context): List<JSONObject> {
    val f = File(ctx.filesDir, "users.json")
    val arr = runCatching { JSONArray(f.readText()) }.getOrNull() ?: return emptyList()
    return (0 until arr.length()).map { arr.getJSONObject(it) }
}
fun UserStore.search(ctx: Context, q: String, excludeEmail: String): List<String> {
    val s = q.trim().lowercase(); if (s.isEmpty()) return emptyList()
    return allUsers(ctx).filter { it.getString("email") != excludeEmail && it.getString("username").lowercase().contains(s) }.map { it.getString("username") }
}
private fun p(ctx: Context) = ctx.getSharedPreferences("social", Context.MODE_PRIVATE)
fun UserStore.following(ctx: Context, me: String): Set<String> = p(ctx).getStringSet("follow_" + me.lowercase(), emptySet()) ?: emptySet()
fun UserStore.isFollowing(ctx: Context, me: String, other: String) = following(ctx, me).any { it.equals(other, true) }
fun UserStore.toggleFollow(ctx: Context, me: String, other: String) {
    val s = following(ctx, me).toMutableSet()
    val hit = s.firstOrNull { it.equals(other, true) }
    if (hit != null) s.remove(hit) else s.add(other)
    p(ctx).edit().putStringSet("follow_" + me.lowercase(), s).apply()
}
fun UserStore.followersOf(ctx: Context, username: String): Int =
    allUsers(ctx).count { following(ctx, it.getString("username")).any { f -> f.equals(username, true) } }
fun UserStore.recents(ctx: Context): List<String> = (p(ctx).getString("recents", "") ?: "").split("\n").filter { it.isNotBlank() }
fun UserStore.addRecent(ctx: Context, name: String) {
    val l = (listOf(name) + recents(ctx).filter { !it.equals(name, true) }).take(8)
    p(ctx).edit().putString("recents", l.joinToString("\n")).apply()
}
fun UserStore.clearRecents(ctx: Context) = p(ctx).edit().remove("recents").apply()
fun UserStore.coverIndex(ctx: Context, me: String) = p(ctx).getInt("cover_" + me.lowercase(), 0)
fun UserStore.nextCover(ctx: Context, me: String, n: Int) = p(ctx).edit().putInt("cover_" + me.lowercase(), (coverIndex(ctx, me) + 1) % n).apply()
fun UserStore.recovery(ctx: Context, email: String): String? =
    allUsers(ctx).firstOrNull { it.getString("email") == email }?.let { it.optString("recoveryEmail").ifEmpty { it.optString("recoveryPhone") } }?.takeIf { it.isNotEmpty() }

fun UserStore.bio(ctx: Context, me: String): String = p(ctx).getString("bio_" + me.lowercase(), "") ?: ""
fun UserStore.setBio(ctx: Context, me: String, v: String) = p(ctx).edit().putString("bio_" + me.lowercase(), v.trim().take(120)).apply()
fun UserStore.videos(ctx: Context): List<String> = (p(ctx).getString("videos", "") ?: "").split("\n").filter { it.isNotBlank() }
fun UserStore.addVideo(ctx: Context, uri: String) = p(ctx).edit().putString("videos", (listOf(uri) + videos(ctx).filter { it != uri }).joinToString("\n")).apply()
fun UserStore.removeVideo(ctx: Context, uri: String) = p(ctx).edit().putString("videos", videos(ctx).filter { it != uri }.joinToString("\n")).apply()
fun UserStore.likedVideos(ctx: Context): Set<String> = p(ctx).getStringSet("liked", emptySet()) ?: emptySet()
fun UserStore.toggleLike(ctx: Context, uri: String) {
    val s = likedVideos(ctx).toMutableSet(); if (!s.remove(uri)) s.add(uri)
    p(ctx).edit().putStringSet("liked", s).apply()
}
