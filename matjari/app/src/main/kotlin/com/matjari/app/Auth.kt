package com.matjari.app

import android.content.Context
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AuthException(msg: String) : Exception(msg)

data class User(
    val uid: String, val name: String, val email: String, val photo: String,
    val idToken: String, val refreshToken: String, val provider: String,
)

/** إعدادات Firebase من res/values/auth_config.xml */
class AuthConfig(ctx: Context) {
    val webClientId = ctx.getString(R.string.web_client_id).trim()
    val apiKey = ctx.getString(R.string.firebase_api_key).trim()
    val dbUrl = ctx.getString(R.string.firebase_db_url).trim().trimEnd('/')
    val ready get() = apiKey.isNotEmpty()
    val googleReady get() = ready && webClientId.isNotEmpty()
}

object Auth {
    private fun arabic(code: String): String = when {
        code.startsWith("EMAIL_EXISTS") -> "هذا البريد مسجّل مسبقاً، سجّل الدخول بدلاً من ذلك"
        code.startsWith("INVALID_LOGIN_CREDENTIALS") || code.startsWith("INVALID_PASSWORD") || code.startsWith("EMAIL_NOT_FOUND") -> "البريد أو كلمة المرور غير صحيحة"
        code.startsWith("WEAK_PASSWORD") -> "كلمة المرور ضعيفة (6 أحرف على الأقل)"
        code.startsWith("INVALID_EMAIL") -> "صيغة البريد غير صحيحة"
        code.startsWith("TOO_MANY_ATTEMPTS") -> "محاولات كثيرة، حاول لاحقاً"
        code.startsWith("OPERATION_NOT_ALLOWED") -> "طريقة الدخول غير مفعّلة في Firebase"
        code.startsWith("API_KEY") || code.contains("API key") -> "مفتاح Firebase غير صحيح"
        code.startsWith("USER_DISABLED") -> "الحساب موقوف"
        else -> code
    }

    private suspend fun http(method: String, url: String, body: JSONObject?, form: String? = null): String = withContext(Dispatchers.IO) {
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = method; c.connectTimeout = 15000; c.readTimeout = 15000
            if (body != null || form != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", if (form != null) "application/x-www-form-urlencoded" else "application/json")
                c.outputStream.use { it.write((form ?: body.toString()).toByteArray()) }
            }
            val ok = c.responseCode in 200..299
            val text = (if (ok) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            if (!ok) {
                val msg = runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrDefault("HTTP ${c.responseCode}")
                throw AuthException(arabic(msg))
            }
            text
        } catch (e: AuthException) { throw e } catch (e: Exception) { throw AuthException("تعذّر الاتصال بالإنترنت") }
    }

    private fun userFrom(j: JSONObject, provider: String, fallbackName: String = ""): User {
        val email = j.optString("email")
        return User(
            uid = j.getString("localId"),
            name = j.optString("displayName").ifEmpty { fallbackName }.ifEmpty { email.substringBefore("@") },
            email = email, photo = j.optString("photoUrl"),
            idToken = j.getString("idToken"), refreshToken = j.getString("refreshToken"), provider = provider,
        )
    }

    private const val IDT = "https://identitytoolkit.googleapis.com/v1/accounts"

    suspend fun google(cfg: AuthConfig, ctx: Context): User? {
        val idToken = try {
            val req = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(cfg.webClientId).build()).build()
            val cred = CredentialManager.create(ctx).getCredential(ctx, req).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
                GoogleIdTokenCredential.createFrom(cred.data).idToken
            else throw AuthException("نوع حساب غير مدعوم")
        } catch (e: GetCredentialCancellationException) { return null }
        catch (e: GetCredentialException) { throw AuthException("تعذّر تسجيل الدخول بجوجل: ${e.message ?: e.type}") }
        val j = JSONObject(http("POST", "$IDT:signInWithIdp?key=${cfg.apiKey}", JSONObject()
            .put("postBody", "id_token=$idToken&providerId=google.com").put("requestUri", "http://localhost")
            .put("returnIdpResponse", true).put("returnSecureToken", true)))
        return userFrom(j, "google").let { it.copy(name = j.optString("fullName").ifEmpty { it.name }, photo = j.optString("photoUrl").ifEmpty { it.photo }) }
    }

    suspend fun signUp(cfg: AuthConfig, name: String, email: String, pass: String): User {
        val j = JSONObject(http("POST", "$IDT:signUp?key=${cfg.apiKey}", JSONObject().put("email", email).put("password", pass).put("returnSecureToken", true)))
        val u = userFrom(j, "password", name)
        runCatching { http("POST", "$IDT:update?key=${cfg.apiKey}", JSONObject().put("idToken", u.idToken).put("displayName", name).put("returnSecureToken", false)) }
        return u.copy(name = name.ifEmpty { u.name })
    }

    suspend fun signIn(cfg: AuthConfig, email: String, pass: String): User {
        val j = JSONObject(http("POST", "$IDT:signInWithPassword?key=${cfg.apiKey}", JSONObject().put("email", email).put("password", pass).put("returnSecureToken", true)))
        return userFrom(j, "password")
    }

    suspend fun refresh(cfg: AuthConfig, old: User): User {
        val j = JSONObject(http("POST", "https://securetoken.googleapis.com/v1/token?key=${cfg.apiKey}", null, "grant_type=refresh_token&refresh_token=${old.refreshToken}"))
        return old.copy(idToken = j.getString("id_token"), refreshToken = j.getString("refresh_token"))
    }

    /** يحفظ/يحدّث ملف المستخدم في قاعدة البيانات: users/{uid} */
    suspend fun saveProfile(cfg: AuthConfig, u: User) {
        if (cfg.dbUrl.isEmpty()) return
        val now = System.currentTimeMillis()
        val body = JSONObject().put("name", u.name).put("email", u.email).put("photo", u.photo).put("provider", u.provider).put("lastLogin", now)
        // createdAt يُكتب مرة واحدة فقط
        val exists = runCatching { http("GET", "${cfg.dbUrl}/users/${u.uid}/createdAt.json?auth=${u.idToken}", null) }.getOrDefault("null")
        if (exists.trim() == "null") body.put("createdAt", now)
        http("PATCH", "${cfg.dbUrl}/users/${u.uid}.json?auth=${u.idToken}", body)
    }
}

/** تخزين الجلسة على الجهاز */
class SessionStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("auth", Context.MODE_PRIVATE)
    fun load(): User? {
        val uid = p.getString("uid", null) ?: return null
        return User(uid, p.getString("name", "")!!, p.getString("email", "")!!, p.getString("photo", "")!!, p.getString("idToken", "")!!, p.getString("refresh", "")!!, p.getString("provider", "")!!)
    }
    fun save(u: User) = p.edit().putString("uid", u.uid).putString("name", u.name).putString("email", u.email).putString("photo", u.photo)
        .putString("idToken", u.idToken).putString("refresh", u.refreshToken).putString("provider", u.provider).apply()
    fun clear() = p.edit().clear().apply()
}
