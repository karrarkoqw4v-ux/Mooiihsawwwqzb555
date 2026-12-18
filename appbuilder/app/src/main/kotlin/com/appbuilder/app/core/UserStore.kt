package com.appbuilder.app.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * نظام حسابات حقيقي محلي (ملف JSON في تخزين التطبيق الخاص). التحقق من "الاسم مستخدم أو لا"
 * حقيقي لكن محصور بهذا الجهاز فقط ما لم يُربط بسيرفر حقيقي لاحقاً — هذا حد صريح، وليس وهمياً.
 */
object UserStore {
    private const val FILE = "users.json"
    private const val PREFS = "session"
    private const val KEY_USER = "current_user"

    data class AuthResult(val ok: Boolean, val message: String)

    private fun file(ctx: Context) = ctx.filesDir.resolve(FILE)

    private fun loadAll(ctx: Context): JSONObject {
        val f = file(ctx)
        if (!f.exists()) return JSONObject().put("users", JSONArray())
        return JSONObject(f.readText())
    }

    private fun saveAll(ctx: Context, obj: JSONObject) {
        file(ctx).writeText(obj.toString())
    }

    fun usernameTaken(ctx: Context, username: String): Boolean {
        val users = loadAll(ctx).getJSONArray("users")
        for (i in 0 until users.length()) {
            if (users.getJSONObject(i).getString("username").equals(username.trim(), ignoreCase = true)) return true
        }
        return false
    }

    fun signUp(ctx: Context, username: String, password: String): AuthResult {
        val u = username.trim()
        if (u.length < 3) return AuthResult(false, "اسم المستخدم قصير جداً")
        if (password.length < 4) return AuthResult(false, "كلمة المرور قصيرة جداً")
        if (usernameTaken(ctx, u)) return AuthResult(false, "اسم المستخدم مستخدم من قبل")

        val all = loadAll(ctx)
        val users = all.getJSONArray("users")
        val salt = randomSalt()
        val entry = JSONObject()
            .put("username", u)
            .put("salt", salt)
            .put("hash", hash(password, salt))
        users.put(entry)
        saveAll(ctx, all)
        setSession(ctx, u)
        return AuthResult(true, "تم إنشاء الحساب")
    }

    fun logIn(ctx: Context, username: String, password: String): AuthResult {
        val u = username.trim()
        val users = loadAll(ctx).getJSONArray("users")
        for (i in 0 until users.length()) {
            val entry = users.getJSONObject(i)
            if (entry.getString("username").equals(u, ignoreCase = true)) {
                val salt = entry.getString("salt")
                if (entry.getString("hash") == hash(password, salt)) {
                    setSession(ctx, u)
                    return AuthResult(true, "تم تسجيل الدخول")
                }
                return AuthResult(false, "كلمة المرور غير صحيحة")
            }
        }
        return AuthResult(false, "الحساب غير موجود")
    }

    fun currentUser(ctx: Context): String? =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_USER, null)

    fun logOut(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_USER).apply()
    }

    private fun setSession(ctx: Context, username: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_USER, username).apply()
    }

    private fun randomSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray())
        val h = digest.digest(password.toByteArray())
        return h.joinToString("") { "%02x".format(it) }
    }
}
