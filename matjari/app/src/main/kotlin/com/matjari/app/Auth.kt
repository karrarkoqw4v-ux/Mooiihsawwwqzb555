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
import java.util.Calendar

class AuthException(msg: String) : Exception(msg)

data class User(
    val uid: String, val username: String, val name: String, val email: String,
    val avatar: String, val cover: String, val idToken: String, val refreshToken: String, val provider: String, val isNew: Boolean = false,
)

/** وضع المعاينة (لقطات الشاشة): يعمل محلياً دون اتصال بالسحابة */
object Demo { @Volatile var on = false }

class AuthConfig(ctx: Context) {
    val webClientId = ctx.getString(R.string.web_client_id).trim()
    val apiKey = ctx.getString(R.string.firebase_api_key).trim()
    val dbUrl = ctx.getString(R.string.firebase_db_url).trim().trimEnd('/')
    /** true = حسابات حقيقية على Firebase. false = حسابات محفوظة على هذا الجهاز فقط */
    val cloud get() = !Demo.on && apiKey.isNotEmpty() && dbUrl.isNotEmpty()
    val googleReady get() = webClientId.isNotEmpty()
}

const val ADMIN_NAME = "nnnnyl"
/** بصمة كلمة سر المسؤول (SHA-256 مملّحة). لا تُخزَّن كلمة السر نفسها. */
private const val ADMIN_HASH = "59ab72c362124e1e9471e977e0b96eb33b8b500d1d324b249ac159cca8bbb035"

object Auth {
    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    fun isAdminName(u: String) = u.trim().lowercase() == ADMIN_NAME
    fun isAdminPass(p: String) = sha("mtj_v1:" + p) == ADMIN_HASH
    /** كلمة المرور المرسلة إلى Firebase (لتجاوز حد الـ6 أحرف الأدنى) */
    private fun fb(p: String) = p + ".mj"

    private fun arabic(code: String): String = when {
        code.startsWith("EMAIL_EXISTS") -> "اسم المستخدم مستخدم مسبقاً، اختر اسماً آخر"
        code.startsWith("INVALID_LOGIN_CREDENTIALS") || code.startsWith("INVALID_PASSWORD") || code.startsWith("EMAIL_NOT_FOUND") -> "اسم المستخدم أو كلمة المرور غير صحيحة"
        code.startsWith("WEAK_PASSWORD") -> "كلمة المرور ضعيفة"
        code.startsWith("TOO_MANY_ATTEMPTS") -> "محاولات كثيرة، حاول لاحقاً"
        code.startsWith("OPERATION_NOT_ALLOWED") -> "طريقة الدخول غير مفعّلة في Firebase"
        code.contains("API key", true) || code.startsWith("API_KEY") -> "مفتاح Firebase غير صحيح"
        code.startsWith("CONFIGURATION_NOT_FOUND") -> "خدمة تسجيل الدخول غير مفعّلة بعد في Firebase.\nفعّل Authentication ثم Email/Password من لوحة Firebase"
        code.startsWith("USER_DISABLED") -> "الحساب موقوف"
        else -> code
    }

    private suspend fun http(url: String, body: JSONObject?, form: String? = null): String = withContext(Dispatchers.IO) {
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.connectTimeout = 15000; c.readTimeout = 15000
            c.doOutput = true
            c.setRequestProperty("Content-Type", if (form != null) "application/x-www-form-urlencoded" else "application/json")
            c.outputStream.use { it.write((form ?: body.toString()).toByteArray()) }
            val ok = c.responseCode in 200..299
            val text = (if (ok) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            if (!ok) throw AuthException(arabic(runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrDefault("HTTP ${c.responseCode}")))
            text
        } catch (e: AuthException) { throw e } catch (e: Exception) { throw AuthException("تعذّر الاتصال بالإنترنت") }
    }

    private const val IDT = "https://identitytoolkit.googleapis.com/v1/accounts"
    private fun email(username: String) = "${username.lowercase()}@matjari.app"
    fun validUsername(u: String) = Regex("^[A-Za-z0-9_.]{3,20}$").matches(u)
    fun validEmail(e: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(e.trim())

    /** هل اسم المستخدم متاح؟ */
    suspend fun usernameFree(name: String): Boolean {
        if (isAdminName(name)) return false
        return Db.str("usernames/${name.lowercase()}") == null
    }

    // ---- حسابات محلية (عند عدم ضبط Firebase) ----
    private fun hash(salt: String, pass: String) = sha(salt + pass)
    private fun accounts(ctx: Context) = ctx.getSharedPreferences("local_accounts", Context.MODE_PRIVATE)

    private fun newCard(): String = "9" + (1..15).map { SecureRandom().nextInt(10) }.joinToString("")
    private fun cardExp(): String { val c = Calendar.getInstance(); c.add(Calendar.YEAR, 5); return "%02d/%02d".format(c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR) % 100) }

    /** ينشئ ملف المستخدم في قاعدة البيانات إن لم يكن موجوداً ويعيد بياناته */
    suspend fun ensureProfile(u: User, admin: Boolean = false): User {
        var o = Db.obj("users/${u.uid}")
        if (o == null) {
            var card = newCard(); var n = 0
            while (Db.str("cards/$card") != null && n++ < 20) card = newCard()
            o = JSONObject().put("username", u.username).put("name", u.name).put("email", u.email).put("avatar", u.avatar).put("cover", u.cover)
                .put("cardId", card).put("cardExp", cardExp()).put("balance", 0).put("points", 0).put("role", if (admin) "admin" else "user").put("banned", false)
                .put("createdAt", System.currentTimeMillis()).put("adsDay", "").put("adsCount", 0).put("totalViews", 0).put("provider", u.provider).put("allowMsgs", true)
            Db.put("users/${u.uid}", o)
            Db.put("cards/$card", u.uid)
            Db.put("usernames/${u.username.lowercase()}", u.uid)
            if (!admin) logEvent("signup", u.uid, u.name, u.username)
        } else if (admin && o.optString("role") != "admin") { Db.put("users/${u.uid}/role", "admin"); o.put("role", "admin") }
        if (admin) Db.put("meta/adminUid", u.uid)
        return u.copy(name = o.optString("name").ifEmpty { u.name }, email = o.optString("email"), avatar = o.optString("avatar"), cover = o.optString("cover"))
    }

    /** إعدادات المتجر الافتراضية فقط (بدون أي منتجات أو إعلانات تجريبية) */
    suspend fun seedStore() { if (Db.getStrict("config") == null) Db.put("config", DEFAULT_CONFIG) }

    /** يحذف أي بيانات تجريبية زُرعت في نسخ سابقة (مرة واحدة) */
    suspend fun purgeSeed() {
        if (Db.str("meta/seedPurged") != null) return
        listOf("netflix", "insta", "pubg", "discord", "win", "ps", "gplay", "gpt", "canva").forEach { Db.delete("products/$it") }
        (0..3).forEach { Db.delete("campaigns/c$it") }; (0..2).forEach { Db.delete("gifts/g$it") }
        Db.put("meta/seedPurged", true)
    }

    private fun localUser(username: String, name: String = username) = User("local_" + username.lowercase(), username, name, "", "", "", "", "", "local")

    /** حساب المسؤول المحلي (يُنشأ تلقائياً في وضع الجهاز) */
    suspend fun localAdmin(): User = ensureProfile(localUser(ADMIN_NAME, "المسؤول"), true).also { seedStore(); purgeSeed() }

    suspend fun signUp(cfg: AuthConfig, ctx: Context, username: String, pass: String): User {
        if (isAdminName(username) || !usernameFree(username)) throw AuthException("اسم المستخدم مستخدم مسبقاً، اختر اسماً آخر")
        if (!cfg.cloud) {
            val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            accounts(ctx).edit().putString(username.lowercase(), "$salt:${hash(salt, pass)}").apply()
            return ensureProfile(localUser(username))
        }
        val j = JSONObject(http("$IDT:signUp?key=${cfg.apiKey}", JSONObject().put("email", email(username)).put("password", fb(pass)).put("returnSecureToken", true)))
        Db.token = j.getString("idToken")
        return ensureProfile(User(j.getString("localId"), username, username, "", "", "", j.getString("idToken"), j.getString("refreshToken"), "password"))
    }

    suspend fun signIn(cfg: AuthConfig, ctx: Context, username: String, pass: String): User {
        val admin = isAdminName(username)
        if (admin && !isAdminPass(pass)) throw AuthException("اسم المستخدم أو كلمة المرور غير صحيحة")
        if (!cfg.cloud) {
            if (admin) return localAdmin()
            val rec = accounts(ctx).getString(username.lowercase(), null) ?: throw AuthException("اسم المستخدم أو كلمة المرور غير صحيحة")
            val (salt, h) = rec.split(":")
            if (hash(salt, pass) != h) throw AuthException("اسم المستخدم أو كلمة المرور غير صحيحة")
            return ensureProfile(localUser(username))
        }
        val body = JSONObject().put("email", email(username)).put("password", fb(pass)).put("returnSecureToken", true)
        val j = try { JSONObject(http("$IDT:signInWithPassword?key=${cfg.apiKey}", body)) }
        catch (e: AuthException) {
            if (admin) JSONObject(http("$IDT:signUp?key=${cfg.apiKey}", body)) else throw e   // أول دخول للمسؤول ينشئ حسابه
        }
        Db.token = j.getString("idToken")
        val u = ensureProfile(User(j.getString("localId"), username, if (admin) "المسؤول" else username, "", "", "", j.getString("idToken"), j.getString("refreshToken"), "password"), admin)
        if (admin) { seedStore(); runCatching { purgeSeed() } }
        return u
    }

    suspend fun google(cfg: AuthConfig, ctx: Context): User? {
        var gEmail = ""; var gName = ""; var gPic = ""
        val idToken = try {
            val req = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(cfg.webClientId).build()).build()
            val cred = CredentialManager.create(ctx).getCredential(ctx, req).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) GoogleIdTokenCredential.createFrom(cred.data).also { gEmail = it.id; gName = it.displayName.orEmpty(); gPic = it.profilePictureUri?.toString().orEmpty() }.idToken
            else throw AuthException("نوع حساب غير مدعوم")
        } catch (e: GetCredentialCancellationException) { return null }
        catch (e: GetCredentialException) {
            val m = e.message ?: e.type
            throw AuthException(if (m.contains("28444") || m.contains("Developer console", true)) "معرّف جوجل (Web client ID) غير مضبوط بشكل صحيح في Google Cloud / Firebase" else "تعذّر تسجيل الدخول بجوجل: $m")
        }
        if (!cfg.cloud) {   // بدون Firebase: حساب محلي مرتبط ببريد جوجل
            val uid = "g_" + java.security.MessageDigest.getInstance("SHA-256").digest(gEmail.lowercase().toByteArray()).joinToString("") { "%02x".format(it) }.take(24)
            val ex = Db.obj("users/$uid")
            var un = ex?.optString("username").orEmpty()
            if (un.isEmpty()) { un = gEmail.substringBefore("@").filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(16).ifEmpty { "user" }
                var n = 0; while (!usernameFree(un) && n++ < 30) un = un.take(14) + (10..99).random() }
            seedStore()
            val av = if (ex == null) fetchPhoto(gPic) else ""
            return ensureProfile(User(uid, un, gName.ifEmpty { un }, gEmail, av, "", "", "", "google")).copy(isNew = ex == null)
        }
        val j = JSONObject(http("$IDT:signInWithIdp?key=${cfg.apiKey}", JSONObject()
            .put("postBody", "id_token=$idToken&providerId=google.com").put("requestUri", "http://localhost").put("returnIdpResponse", true).put("returnSecureToken", true)))
        Db.token = j.getString("idToken")
        val em = j.optString("email")
        val existing = Db.obj("users/${j.getString("localId")}")
        var uname = existing?.optString("username").orEmpty()
        if (uname.isEmpty()) {
            uname = em.substringBefore("@").filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(16).ifEmpty { "user" }
            var n = 0; while (!usernameFree(uname) && n++ < 30) uname = uname.take(14) + (10..99).random()
        }
        val av = if (existing == null) fetchPhoto(gPic) else ""
        return ensureProfile(User(j.getString("localId"), uname, gName.ifEmpty { j.optString("fullName").ifEmpty { uname } }, em, av, "", j.getString("idToken"), j.getString("refreshToken"), "google")).copy(isNew = existing == null)
    }

    /** صورة حساب جوجل كنص Base64 (فارغ عند الفشل) */
    suspend fun fetchPhoto(url: String): String = withContext(Dispatchers.IO) {
        if (url.isEmpty()) return@withContext ""
        runCatching {
            val c = java.net.URL(url.replace(Regex("=s\\d+-c"), "=s400-c")).openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 8000
            val bmp = c.inputStream.use { BitmapFactory.decodeStream(it) } ?: return@runCatching ""
            val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrDefault("")
    }

    /** إشعار للمسؤول: type = signup | login | install */
    suspend fun logEvent(type: String, uid: String = "", name: String = "", username: String = "", title: String = "", text: String = "") {
        runCatching { Db.push("adminEvents", JSONObject().put("type", type).put("uid", uid).put("name", name).put("username", username).put("title", title).put("text", text).put("ts", System.currentTimeMillis())) }
    }

    /** استرجاع الحساب بعد التحقق: رمز الجهاز المحفوظ يدخل ثم تُحدَّث كلمة السر */
    suspend fun recover(cfg: AuthConfig, username: String, rt: String, newPass: String): User {
        if (rt.isEmpty()) throw AuthException("تعذّر قراءة بيانات الجهاز، سجّل الدخول بكلمة السر")
        val j = try { JSONObject(http("https://securetoken.googleapis.com/v1/token?key=${cfg.apiKey}", null, "grant_type=refresh_token&refresh_token=$rt")) } catch (e: AuthException) { throw AuthException("انتهت صلاحية الاسترجاع على هذا الجهاز. تواصل مع الدعم") }
        val u = JSONObject(http("$IDT:update?key=${cfg.apiKey}", JSONObject().put("idToken", j.getString("id_token")).put("password", fb(newPass)).put("returnSecureToken", true)))
        Db.token = u.getString("idToken")
        return ensureProfile(User(j.getString("user_id"), username, username, "", "", "", u.getString("idToken"), u.getString("refreshToken"), "password"))
    }

    suspend fun refresh(cfg: AuthConfig, old: User): User {
        val j = JSONObject(http("https://securetoken.googleapis.com/v1/token?key=${cfg.apiKey}", null, "grant_type=refresh_token&refresh_token=${old.refreshToken}"))
        return old.copy(idToken = j.getString("id_token"), refreshToken = j.getString("refresh_token"))
    }

    /** تغيير كلمة المرور */
    suspend fun changePassword(cfg: AuthConfig, ctx: Context, u: User, old: String, new: String) {
        if (isAdminName(u.username)) throw AuthException("كلمة مرور المسؤول ثابتة داخل التطبيق ولا تُغيَّر من هنا")
        if (u.provider == "google") throw AuthException("حسابك عبر Google، كلمة المرور تُدار من جوجل")
        if (!cfg.cloud) {
            val a = accounts(ctx); val rec = a.getString(u.username.lowercase(), null) ?: throw AuthException("الحساب غير موجود")
            val (salt, h) = rec.split(":"); if (hash(salt, old) != h) throw AuthException("كلمة المرور الحالية غير صحيحة")
            val ns = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            a.edit().putString(u.username.lowercase(), "$ns:${hash(ns, new)}").apply(); return
        }
        http("$IDT:signInWithPassword?key=${cfg.apiKey}", JSONObject().put("email", email(u.username)).put("password", fb(old)).put("returnSecureToken", true))
        http("$IDT:update?key=${cfg.apiKey}", JSONObject().put("idToken", Db.token).put("password", fb(new)).put("returnSecureToken", false))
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
