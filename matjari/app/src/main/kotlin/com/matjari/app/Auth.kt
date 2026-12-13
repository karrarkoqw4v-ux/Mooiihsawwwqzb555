package com.matjari.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom

class AuthException(msg: String) : Exception(msg)

data class User(
    val uid: String, val username: String, val name: String, val email: String,
    val avatar: String, val cover: String, val idToken: String, val refreshToken: String, val provider: String,
)

class AuthConfig(ctx: Context) {
    val webClientId = ctx.getString(R.string.web_client_id).trim()
    val apiKey = ctx.getString(R.string.firebase_api_key).trim()
    val dbUrl = ctx.getString(R.string.firebase_db_url).trim().trimEnd('/')
    val adminUsername = ctx.getString(R.string.admin_username).trim().lowercase()
    /** true = حسابات حقيقية على Firebase. false = حسابات محفوظة على هذا الجهاز فقط */
    val cloud get() = apiKey.isNotEmpty()
    val googleReady get() = cloud && webClientId.isNotEmpty()
}

object Auth {
    private fun arabic(code: String): String = when {
        code.startsWith("EMAIL_EXISTS") -> "اسم المستخدم مستخدم مسبقاً، اختر اسماً آخر"
        code.startsWith("INVALID_LOGIN_CREDENTIALS") || code.startsWith("INVALID_PASSWORD") || code.startsWith("EMAIL_NOT_FOUND") -> "اسم المستخدم أو كلمة المرور غير صحيحة"
        code.startsWith("WEAK_PASSWORD") -> "كلمة المرور ضعيفة (6 أحرف على الأقل)"
        code.startsWith("TOO_MANY_ATTEMPTS") -> "محاولات كثيرة، حاول لاحقاً"
        code.startsWith("OPERATION_NOT_ALLOWED") -> "طريقة الدخول غير مفعّلة في Firebase"
        code.contains("API key", true) || code.startsWith("API_KEY") -> "مفتاح Firebase غير صحيح"
        code.startsWith("USER_DISABLED") -> "الحساب موقوف"
        else -> code
    }

    private suspend fun http(method: String, url: String, body: JSONObject?, form: String? = null): String = withContext(Dispatchers.IO) {
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") c.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            c.connectTimeout = 15000; c.readTimeout = 15000
            if (body != null || form != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", if (form != null) "application/x-www-form-urlencoded" else "application/json")
                c.outputStream.use { it.write((form ?: body.toString()).toByteArray()) }
            }
            val ok = c.responseCode in 200..299
            val text = (if (ok) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            if (!ok) throw AuthException(arabic(runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrDefault("HTTP ${c.responseCode}")))
            text
        } catch (e: AuthException) { throw e } catch (e: Exception) { throw AuthException("تعذّر الاتصال بالإنترنت") }
    }

    private const val IDT = "https://identitytoolkit.googleapis.com/v1/accounts"
    private fun email(username: String) = "${username.lowercase()}@matjari.app"

    fun validUsername(u: String) = Regex("^[A-Za-z0-9_.]{3,20}$").matches(u)

    // ---- حسابات محلية (عند عدم ضبط Firebase) ----
    private fun hash(salt: String, pass: String) = MessageDigest.getInstance("SHA-256").digest((salt + pass).toByteArray()).joinToString("") { "%02x".format(it) }
    private fun accounts(ctx: Context) = ctx.getSharedPreferences("local_accounts", Context.MODE_PRIVATE)

    private fun local(ctx: Context, username: String, name: String = username): User {
        val s = ctx.getSharedPreferences("local_profile_" + username.lowercase(), Context.MODE_PRIVATE)
        return User("local_" + username.lowercase(), username, s.getString("name", name)!!, "", s.getString("avatar", "")!!, s.getString("cover", "")!!, "", "", "local")
    }

    suspend fun signUp(cfg: AuthConfig, ctx: Context, username: String, pass: String): User {
        if (!cfg.cloud) {
            val a = accounts(ctx); val key = username.lowercase()
            if (a.contains(key)) throw AuthException("اسم المستخدم مستخدم مسبقاً، اختر اسماً آخر")
            val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            a.edit().putString(key, "$salt:${hash(salt, pass)}").apply()
            return local(ctx, username)
        }
        val j = JSONObject(http("POST", "$IDT:signUp?key=${cfg.apiKey}", JSONObject().put("email", email(username)).put("password", pass).put("returnSecureToken", true)))
        val u = User(j.getString("localId"), username, username, email(username), "", "", j.getString("idToken"), j.getString("refreshToken"), "password")
        runCatching { saveProfile(cfg, u) }
        return u
    }

    suspend fun signIn(cfg: AuthConfig, ctx: Context, username: String, pass: String): User {
        if (!cfg.cloud) {
            val rec = accounts(ctx).getString(username.lowercase(), null) ?: throw AuthException("اسم المستخدم أو كلمة المرور غير صحيحة")
            val (salt, h) = rec.split(":")
            if (hash(salt, pass) != h) throw AuthException("اسم المستخدم أو كلمة المرور غير صحيحة")
            return local(ctx, username)
        }
        val j = JSONObject(http("POST", "$IDT:signInWithPassword?key=${cfg.apiKey}", JSONObject().put("email", email(username)).put("password", pass).put("returnSecureToken", true)))
        val u = User(j.getString("localId"), username, username, email(username), "", "", j.getString("idToken"), j.getString("refreshToken"), "password")
        return loadProfile(cfg, u)
    }

    suspend fun google(cfg: AuthConfig, ctx: Context): User? {
        val idToken = try {
            val req = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(cfg.webClientId).build()).build()
            val cred = CredentialManager.create(ctx).getCredential(ctx, req).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) GoogleIdTokenCredential.createFrom(cred.data).idToken
            else throw AuthException("نوع حساب غير مدعوم")
        } catch (e: GetCredentialCancellationException) { return null }
        catch (e: GetCredentialException) { throw AuthException("تعذّر تسجيل الدخول بجوجل: ${e.message ?: e.type}") }
        val j = JSONObject(http("POST", "$IDT:signInWithIdp?key=${cfg.apiKey}", JSONObject()
            .put("postBody", "id_token=$idToken&providerId=google.com").put("requestUri", "http://localhost").put("returnIdpResponse", true).put("returnSecureToken", true)))
        val em = j.optString("email")
        val u = User(j.getString("localId"), em.substringBefore("@"), j.optString("fullName").ifEmpty { em.substringBefore("@") }, em, "", "", j.getString("idToken"), j.getString("refreshToken"), "google")
        return loadProfile(cfg, u)
    }

    suspend fun refresh(cfg: AuthConfig, old: User): User {
        val j = JSONObject(http("POST", "https://securetoken.googleapis.com/v1/token?key=${cfg.apiKey}", null, "grant_type=refresh_token&refresh_token=${old.refreshToken}"))
        return old.copy(idToken = j.getString("id_token"), refreshToken = j.getString("refresh_token"))
    }

    private suspend fun loadProfile(cfg: AuthConfig, u: User): User {
        if (cfg.dbUrl.isEmpty()) return u
        val t = runCatching { http("GET", "${cfg.dbUrl}/users/${u.uid}.json?auth=${u.idToken}", null) }.getOrNull() ?: return u
        val o = runCatching { JSONObject(t) }.getOrNull() ?: run { runCatching { saveProfile(cfg, u) }; return u }
        return u.copy(name = o.optString("name").ifEmpty { u.name }, avatar = o.optString("avatar"), cover = o.optString("cover")).also { runCatching { saveProfile(cfg, it, false) } }
    }

    suspend fun saveProfile(cfg: AuthConfig, u: User, withImages: Boolean = true) {
        if (!cfg.cloud || cfg.dbUrl.isEmpty()) return
        val body = JSONObject().put("name", u.name).put("username", u.username).put("provider", u.provider).put("lastLogin", System.currentTimeMillis())
        if (withImages) body.put("avatar", u.avatar).put("cover", u.cover)
        http("PATCH", "${cfg.dbUrl}/users/${u.uid}.json?auth=${u.idToken}", body)
    }

    /** يحفظ الصورة الشخصية والخلفية */
    suspend fun saveImages(cfg: AuthConfig, ctx: Context, u: User) {
        if (u.provider == "local") ctx.getSharedPreferences("local_profile_" + u.username.lowercase(), Context.MODE_PRIVATE).edit().putString("avatar", u.avatar).putString("cover", u.cover).putString("name", u.name).apply()
        else saveProfile(cfg, u)
    }

    suspend fun logAdView(cfg: AuthConfig, u: User) {
        if (!cfg.cloud || cfg.dbUrl.isEmpty() || u.idToken.isEmpty()) return
        http("POST", "${cfg.dbUrl}/adViews.json?auth=${u.idToken}", JSONObject().put("uid", u.uid).put("gross", GROSS_PER_VIEW).put("admin", ADMIN_SHARE).put("user", USER_SHARE).put("ts", System.currentTimeMillis()))
    }

    /** إحصائيات الإعلانات لكل المستخدمين (للمسؤول) */
    suspend fun adStats(cfg: AuthConfig, u: User): Triple<Int, Int, Int>? {
        if (!cfg.cloud || cfg.dbUrl.isEmpty()) return null
        val t = http("GET", "${cfg.dbUrl}/adViews.json?auth=${u.idToken}", null)
        val o = runCatching { JSONObject(t) }.getOrNull() ?: return Triple(0, 0, 0)
        var n = 0; var g = 0; var a = 0
        o.keys().forEach { k -> val v = o.getJSONObject(k); n++; g += v.optInt("gross"); a += v.optInt("admin") }
        return Triple(n, g, a)
    }
}

/** تصغير صورة وتحويلها إلى Base64 */
suspend fun imageToBase64(ctx: Context, uri: Uri, maxSide: Int, square: Boolean): String = withContext(Dispatchers.IO) {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    var s = 1; while (opts.outWidth / s > maxSide * 2 || opts.outHeight / s > maxSide * 2) s *= 2
    var bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: throw AuthException("تعذّر قراءة الصورة")
    if (square) { val d = minOf(bmp.width, bmp.height); bmp = Bitmap.createBitmap(bmp, (bmp.width - d) / 2, (bmp.height - d) / 2, d, d) }
    val k = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
    if (k < 1f) bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true)
    val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

fun base64ToBitmap(s: String) = runCatching { Base64.decode(s, Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size) } }.getOrNull()

class SessionStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("auth", Context.MODE_PRIVATE)
    fun load(): User? {
        val uid = p.getString("uid", null) ?: return null
        return User(uid, p.getString("username", "")!!, p.getString("name", "")!!, p.getString("email", "")!!, p.getString("avatar", "")!!, p.getString("cover", "")!!, p.getString("idToken", "")!!, p.getString("refresh", "")!!, p.getString("provider", "")!!)
    }
    fun save(u: User) = p.edit().putString("uid", u.uid).putString("username", u.username).putString("name", u.name).putString("email", u.email).putString("avatar", u.avatar).putString("cover", u.cover)
        .putString("idToken", u.idToken).putString("refresh", u.refreshToken).putString("provider", u.provider).apply()
    fun clear() = p.edit().clear().apply()
}
