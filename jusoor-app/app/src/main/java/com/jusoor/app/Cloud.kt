package com.jusoor.app

import android.content.Context
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Firebase (Auth REST + Realtime Database REST) client. Active only when an API key is configured. */
object Cloud {
    const val DB = "https://karrrrrrrrrr-c8328-default-rtdb.firebaseio.com"
    private lateinit var sp: android.content.SharedPreferences
    lateinit var ctx: Context

    var apiKey by mutableStateOf("")
    var uid by mutableStateOf<String?>(null)
    private var idToken = ""
    private var refresh = ""
    private var exp = 0L
    val enabled get() = true

    val FAIL = Any()
    @Volatile var lastCode = 0
    fun netErr() = if (lastCode == 401 || lastCode == 403) "القاعدة رفضت الطلب (٤٠١): الصق ملف القواعد الجديد وانشره" else if (lastCode == 404) "رابط القاعدة غير صحيح (٤٠٤)" else "ما في اتصال بالإنترنت ($lastCode)"
    val stories = mutableStateMapOf<String, List<SEntry>>()
    val notifs = mutableStateListOf<Nt>()
    var feedLoading by mutableStateOf(false)
    private var loop: Job? = null
    private var callLoop: Job? = null
    private val syncTs = HashMap<String, Long>()
    private val commentTs = HashMap<String, Long>()

    /** Firebase Web API key; fill in to connect without the hidden dialog. */
    const val DEFAULT_KEY = ""

    fun init(c: Context) {
        ctx = c.applicationContext
        sp = ctx.getSharedPreferences("jusoor_cloud", Context.MODE_PRIVATE)
        uid = sp.getString("uid", null); idToken = sp.getString("tok", "") ?: ""; refresh = sp.getString("ref", "") ?: ""; exp = sp.getLong("exp", 0L)
    }

    fun setKey(k: String) { apiKey = k.trim(); sp.edit().putString("key", apiKey).apply() }
    private fun saveSession() { sp.edit().putString("uid", uid).putString("tok", "").apply() }
    fun clearSession() { uid = null; idToken = ""; refresh = ""; exp = 0; saveSession(); loop?.cancel(); callLoop?.cancel(); stories.clear(); notifs.clear(); syncTs.clear() }

    // ---------- http ----------
    private suspend fun http(method: String, url: String, body: String? = null, form: Boolean = false): Pair<Int, String> = withContext(Dispatchers.IO) {
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 30000
            if (method == "PATCH") { c.requestMethod = "POST"; c.setRequestProperty("X-HTTP-Method-Override", "PATCH") } else c.requestMethod = method
            if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", if (form) "application/x-www-form-urlencoded" else "application/json"); c.outputStream.use { it.write(body.toByteArray()) } }
            val code = c.responseCode
            val s = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            lastCode = code; code to s
        } catch (e: Exception) { lastCode = -1; -1 to (e.message ?: "") }
    }

    private fun arabicError(raw: String): String {
        val m = try { JSONObject(raw).getJSONObject("error").getString("message") } catch (_: Exception) { raw }
        return when {
            m.startsWith("EMAIL_EXISTS") -> "هذا البريد مسجّل من قبل"
            m.startsWith("INVALID_LOGIN") || m.startsWith("INVALID_PASSWORD") || m.startsWith("EMAIL_NOT_FOUND") -> "البريد أو كلمة المرور غير صحيحة"
            m.startsWith("WEAK_PASSWORD") -> "كلمة المرور ضعيفة (٦ أحرف على الأقل)"
            m.startsWith("INVALID_EMAIL") -> "البريد غير صالح"
            m.startsWith("TOO_MANY") -> "محاولات كثيرة، حاول بعد قليل"
            m.startsWith("USER_DISABLED") -> "الحساب موقوف"
            m.contains("OPERATION_NOT_ALLOWED") -> "فعّل تسجيل البريد وكلمة المرور من Firebase Authentication"
            m.contains("API key") || m.contains("API_KEY") -> "مفتاح API غير صحيح"
            m.isBlank() || m.startsWith("Unable") || m.contains("resolve") -> "ما في اتصال بالإنترنت"
            else -> "تعذّر الاتصال: $m"
        }
    }

    // ---------- auth (accounts live in the database itself) ----------
    private fun sha(s: String): String = java.security.MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    fun ekey(email: String) = email.trim().lowercase().replace(".", ",").replace("#", "_").replace("$", "_").replace("[", "_").replace("]", "_").replace("/", "_")
    fun rid(): String { val cs = "abcdefghijklmnopqrstuvwxyz0123456789"; val r = java.security.SecureRandom(); return (1..20).map { cs[r.nextInt(cs.length)] }.joinToString("") }
    fun takeUid(id: String) { uid = id; saveSession() }

    private const val AUTH_URL = "https://wlaubtcencsshjdxiukc.supabase.co/functions/v1/auth"
    private const val AUTH_KEY = "sb_publishable_13tWaCt5If6zV4yhdYh07Q_OF0vVPsF"

    /** returns null on success, else server error code ("network" if unreachable) */
    private suspend fun authCall(body: JSONObject): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val c = java.net.URL(AUTH_URL).openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 30000; c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("apikey", AUTH_KEY)
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val t = (if (c.responseCode in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val j = try { JSONObject(t) } catch (_: Exception) { JSONObject() }
            if (j.optBoolean("ok")) null else j.optString("error", "network")
        } catch (_: Exception) { "network" }
    }
    private fun authText(c: String) = when (c) {
        "network" -> "تعذّر الاتصال بالإنترنت"
        "locked" -> "محاولات كثيرة، جرّب بعد ٥ دقائق"
        "weak" -> "كلمة المرور ضعيفة (٦ أحرف على الأقل)"
        "exists" -> "الحساب موجود من قبل"
        "wrong", "none" -> "كلمة المرور غير صحيحة"
        "no_code", "expired" -> "انتهت صلاحية الرمز، اطلب رمزاً جديداً"
        "too_many" -> "محاولات كثيرة، اطلب رمزاً جديداً"
        "no_account" -> "الحساب غير موجود"
        else -> "حدث خطأ، حاول مرة أخرى"
    }
    private fun ab(action: String, id: String, pw: String = "") = JSONObject().put("action", action).put("uid", id).put("pw", pw)

    /** returns error text or null on success */
    suspend fun signUp(email: String, pw: String): String? {
        val e = email.trim().lowercase()
        if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(e)) return "البريد غير صالح"
        if (pw.length < 6) return "كلمة المرور ضعيفة (٦ أحرف على الأقل)"
        val ex = get("emailIndex/${ekey(e)}")
        if (ex === FAIL) return netErr()
        if (ex != null) return "هذا البريد مسجّل من قبل"
        val id = rid()
        authCall(ab("signup", id, pw))?.let { return authText(it) }
        val acc = JSONObject().put("email", e).put("ts", System.currentTimeMillis())
        if (!put("accounts/$id", acc)) return "تعذّر إنشاء الحساب، تأكد من نشر القواعد"
        if (!put("emailIndex/${ekey(e)}", id)) { del("accounts/$id"); return "تعذّر إنشاء الحساب" }
        takeUid(id); return null
    }

    /** id may be an email or a username */
    suspend fun signIn(id: String, pw: String): String? {
        val k = id.trim().lowercase().removePrefix("@")
        val u = get(if (k.contains("@")) "emailIndex/${ekey(k)}" else "handles/$k")
        if (u === FAIL) return netErr()
        val uidv = u as? String ?: return "البريد أو كلمة المرور غير صحيحة"
        val r = authCall(ab("login", uidv, pw))
        if (r != null) return if (r == "wrong" || r == "none") "البريد أو كلمة المرور غير صحيحة" else authText(r)
        takeUid(uidv); return null
    }

    suspend fun checkPw(pw: String): Boolean {
        val id = uid ?: return false
        return authCall(ab("check", id, pw)) == null
    }

    suspend fun changePassword(old: String, new: String): String? {
        val id = uid ?: return "غير مسجّل"
        if (new.length < 6) return "كلمة المرور الجديدة قصيرة (٦ أحرف على الأقل)"
        val r = authCall(ab("change", id, old).put("new", new)) ?: return null
        return if (r == "wrong" || r == "none") "كلمة السر الحالية غير صحيحة" else authText(r)
    }

    suspend fun changeEmail(pw: String, email: String): String? {
        val id = uid ?: return "غير مسجّل"
        val e = email.trim().lowercase()
        if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(e)) return "البريد غير صالح"
        if (!checkPw(pw)) return "كلمة السر غير صحيحة"
        val ex = get("emailIndex/${ekey(e)}")
        if (ex === FAIL) return netErr()
        if (ex != null && ex != id) return "هذا البريد مسجّل من قبل"
        val old = (get("accounts/$id") as? JSONObject)?.optString("email").orEmpty()
        if (!put("emailIndex/${ekey(e)}", id)) return netErr()
        patch("accounts/$id", JSONObject().put("email", e)); put("userPrivate/$id/email", e)
        if (old.isNotEmpty() && old != e) del("emailIndex/${ekey(old)}")
        return null
    }

    suspend fun resetPassword(email: String): String? = "تغيير كلمة المرور غير متاح حالياً"

    suspend fun emailExists(email: String): Boolean? { val r = get("emailIndex/${ekey(email)}"); return if (r === FAIL) null else r is String }

    /** يتحقق الخادم من رمز البريد بنفسه ثم يغيّر كلمة المرور */
    suspend fun resetWithCode(email: String, code: String, new: String): String? {
        if (new.length < 6) return "كلمة المرور قصيرة (٦ أحرف على الأقل)"
        val e = email.trim().lowercase()
        val id = get("emailIndex/${ekey(e)}") as? String ?: return "الحساب غير موجود"
        val r = authCall(ab("reset", id).put("email", e).put("code", code).put("new", new)) ?: return null
        return if (r == "wrong") "الرمز غير صحيح" else authText(r)
    }

    suspend fun deleteAccount(pw: String = ""): Boolean {
        val id = uid ?: return false
        if (pw.isNotEmpty() && authCall(ab("delete", id, pw)) != null) return false
        val acc = get("accounts/$id") as? JSONObject
        acc?.optString("email")?.takeIf { it.isNotBlank() }?.let { del("emailIndex/${ekey(it)}") }
        val me = get("users/$id") as? JSONObject
        me?.optString("handle")?.takeIf { it.isNotBlank() }?.let { del("handles/$it") }
        del("users/$id"); del("userPrivate/$id")
        return del("accounts/$id")
    }

    private suspend fun token(): String? = null

    // ---------- database ----------
    private fun enc(v: Any?): String = when (v) { null -> "null"; is JSONObject -> v.toString(); is JSONArray -> v.toString(); is String -> JSONObject.quote(v); else -> v.toString() }
    private fun url(path: String, q: String, t: String?) = "$DB/$path.json?" + (if (t != null) "auth=$t&" else "") + q
    private fun qs(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun get(path: String, q: String = "", anon: Boolean = false): Any? {
        val (c, b) = http("GET", url(path, q, if (anon) null else token()))
        if (c != 200) return FAIL
        return try { val v = JSONTokener(b).nextValue(); if (v == JSONObject.NULL) null else v } catch (_: Exception) { FAIL }
    }
    suspend fun put(path: String, v: Any?): Boolean = http("PUT", url(path, "", token()), enc(v)).first == 200
    suspend fun patch(path: String, v: JSONObject): Boolean = http("PATCH", url(path, "", token()), v.toString()).first == 200
    suspend fun del(path: String): Boolean = http("DELETE", url(path, "", token())).first == 200
    private fun inc(n: Int) = JSONObject().put(".sv", JSONObject().put("increment", n))

    // ---------- helpers ----------
    fun ago(ts: Long): String {
        val s = (System.currentTimeMillis() - ts) / 1000
        return when { s < 60 -> "الآن"; s < 3600 -> "منذ ${arNum((s / 60).toString())} د"; s < 86400 -> "منذ ${arNum((s / 3600).toString())} س"; s < 86400 * 30 -> "منذ ${arNum((s / 86400).toString())} يوم"; else -> "منذ مدة" }
    }

    private fun cacheFile(name: String): File { val d = File(ctx.filesDir, "cloud"); d.mkdirs(); return File(d, name) }

    private const val SB = "https://wlaubtcencsshjdxiukc.supabase.co"
    private const val SB_KEY = "sb_publishable_13tWaCt5If6zV4yhdYh07Q_OF0vVPsF"

    /** يرفع بايتات إلى Supabase Storage ويرجع الرابط العام، أو null إذا فشل */
    private fun sbUpload(bytes: ByteArray, ext: String, mime: String): String? {
        val owner = uid ?: return null
        return try {
            val path = "$owner/${rid()}.$ext"
            val c = java.net.URL("$SB/storage/v1/object/media/$path").openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 60000; c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("apikey", SB_KEY); c.setRequestProperty("Authorization", "Bearer $SB_KEY"); c.setRequestProperty("Content-Type", mime)
            c.setFixedLengthStreamingMode(bytes.size); c.outputStream.use { it.write(bytes) }
            if (c.responseCode in 200..299) "$SB/storage/v1/object/public/media/$path" else null
        } catch (_: Throwable) { null }
    }
    private fun b64(bytes: ByteArray) = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    /** يخزَّن "<prefix>@<url>" عند نجاح الرفع (نفس البادئات القديمة، فتبقى كل الفحوص تعمل)، وإلا base64 كاحتياط */
    private fun store(prefix: String, bytes: ByteArray, ext: String, mime: String, inline: Boolean): String {
        if (!inline) sbUpload(bytes, ext, mime)?.let { return "$prefix@$it" }
        return prefix + b64(bytes)
    }

    /** local media key -> string stored in the cloud (storage url or base64 fallback or a built-in key) */
    suspend fun packMedia(key: String, inline: Boolean = false): String? = withContext(Dispatchers.IO) {
        try {
            when {
                key.startsWith("f:") -> {
                    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(key.removePrefix("f:"), o)
                    var ss = 1; while (o.outWidth / ss > 2200) ss *= 2
                    val b = android.graphics.BitmapFactory.decodeFile(key.removePrefix("f:"), android.graphics.BitmapFactory.Options().apply { inSampleSize = ss }) ?: return@withContext null
                    val sc = minOf(1f, 1280f / maxOf(b.width, b.height))
                    val r = if (sc < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * sc).toInt(), (b.height * sc).toInt(), true) else b
                    val out = java.io.ByteArrayOutputStream(); r.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                    store("i64:", out.toByteArray(), "jpg", "image/jpeg", inline)
                }
                key.startsWith("v:") -> { val f = File(key.removePrefix("v:")); val by = f.readBytes()
                    val u = if (!inline) sbUpload(by, "mp4", "video/mp4") else null
                    if (u != null) "v64:@$u" else if (f.length() > 6_500_000) null else "v64:" + b64(by) }
                key.startsWith("a:") -> { val f = File(key.removePrefix("a:")); val by = f.readBytes()
                    val u = if (!inline) sbUpload(by, "m4a", "audio/mp4") else null
                    if (u != null) "a64:@$u" else if (f.length() > 3_000_000) null else "a64:" + b64(by) }
                else -> key
            }
        } catch (_: Throwable) { null }
    }

    private fun fetchTo(f: File, payload: String) {
        if (f.exists() && f.length() > 0) return
        if (payload.startsWith("@")) {
            val c = java.net.URL(payload.removePrefix("@")).openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 60000
            val tmp = File(f.path + ".part"); c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }; tmp.renameTo(f)
        } else f.writeBytes(android.util.Base64.decode(payload, android.util.Base64.DEFAULT))
    }

    suspend fun unpackMedia(name: String, raw: String): String = withContext(Dispatchers.IO) {
        try {
            when {
                raw.startsWith("i64:") -> { val f = cacheFile("$name.jpg"); fetchTo(f, raw.removePrefix("i64:")); "f:" + f.absolutePath }
                raw.startsWith("v64:") -> { val f = cacheFile("$name.mp4"); fetchTo(f, raw.removePrefix("v64:")); "v:" + f.absolutePath }
                raw.startsWith("a64:") -> { val f = cacheFile("$name.m4a"); fetchTo(f, raw.removePrefix("a64:")); "a:" + f.absolutePath }
                else -> raw
            }
        } catch (_: Throwable) { "none" }
    }

    private fun cachedKey(name: String): String? {
        val j = cacheFile("$name.jpg"); if (j.exists()) return "f:" + j.absolutePath
        val v = cacheFile("$name.mp4"); if (v.exists()) return "v:" + v.absolutePath
        return null
    }

    private fun defaultAvatar(id: String) = "none"

    // ---------- users ----------
    private fun addPerson(p: Person) {
        if (p.id == uid) return
        val i = PEOPLE.indexOfFirst { it.id == p.id }
        if (i >= 0) PEOPLE[i] = p else PEOPLE.add(p)
    }

    private fun presenceOnline(ls: Long) = ls > 0 && System.currentTimeMillis() - ls < 70_000
    private fun presenceText(ls: Long): String {
        if (ls <= 0) return "غير متصل"
        if (presenceOnline(ls)) return "متصل الآن"
        val c = java.util.Calendar.getInstance().apply { timeInMillis = ls }
        val now = java.util.Calendar.getInstance()
        val h = c.get(java.util.Calendar.HOUR); val hh = if (h == 0) 12 else h
        val t = arNum("%d:%02d".format(hh, c.get(java.util.Calendar.MINUTE))) + " " + (if (c.get(java.util.Calendar.AM_PM) == 0) "ص" else "م")
        val sameDay = c.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR) && c.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)
        return "آخر ظهور " + (if (sameDay) "" else "قبل " + arNum(((now.timeInMillis - ls) / 86400000L + 1).toString()) + " يوم · ") + t
    }
    /** re-read presence of the given users */
    suspend fun refreshPresence(ids: Collection<String>) {
        for (id in ids.distinct().take(30)) {
            if (id == uid) continue
            val j = get("users/$id/lastSeen") as? Number ?: continue
            val ls = j.toLong()
            withContext(Dispatchers.Main) {
                val i = PEOPLE.indexOfFirst { it.id == id }
                if (i >= 0) { val o = PEOPLE[i]; PEOPLE[i] = Person(o.id, o.name, o.handle, o.av, o.verified, o.bio, presenceOnline(ls), presenceText(ls), o.followers, o.following, o.posts) }
            }
        }
    }
    // ---------- calls (signaling through the database, media over WebRTC) ----------
    private var lastCallTs = 0L
    private val pendingOffers = HashMap<String, String>()
    @Volatile private var answerApplied = false
    private fun rkey() = java.lang.Long.toString(System.nanoTime(), 36) + (0..999).random()

    fun setCallState(callee: String, st: String) { if (callee.isBlank()) return; Store.scope.launch { patch("calls/$callee", JSONObject().put("state", st)) } }

    private fun wireIce(callee: String, side: String) {
        val publish: (String) -> Unit = { j -> Store.scope.launch { put("calls/$callee/ice/$side/${rkey()}", j) } }
        Rtc.onIce = publish
        val buf = synchronized(Rtc.outIce) { val l = ArrayList(Rtc.outIce); Rtc.outIce.clear(); l }
        buf.forEach(publish)
    }

    /** caller side, once microphone/camera permission is granted */
    fun beginOutgoing(c: CallState) {
        Store.scope.launch {
            answerApplied = false
            val offer = Rtc.createOffer(ctx, c.video)
            if (offer == null) { withContext(Dispatchers.Main) { Store.toast("تعذّر تشغيل الصوت/الكاميرا"); Store.endCall(); if (Store.stack.lastOrNull()?.name == "call") Store.back() }; return@launch }
            put("calls/${c.id}", JSONObject().put("from", uid ?: "").put("video", c.video).put("ts", System.currentTimeMillis()).put("state", "ring").put("offer", offer))
            wireIce(c.id, "c")
        }
    }

    /** callee side, once permission is granted */
    fun acceptCall(c: CallState) {
        val me = uid ?: return
        Store.scope.launch {
            val offer = pendingOffers[c.id] ?: (get("calls/$me/offer") as? String) ?: ""
            val ans = if (offer.isNotBlank()) Rtc.createAnswer(ctx, offer, c.video) else null
            if (ans == null) { withContext(Dispatchers.Main) { Store.toast("تعذّر الاتصال"); Store.endCall(); if (Store.stack.lastOrNull()?.name == "call") Store.back() }; return@launch }
            patch("calls/$me", JSONObject().put("answer", ans).put("state", "accepted"))
            withContext(Dispatchers.Main) { c.state = "on" }
            wireIce(me, "e")
        }
    }

    private suspend fun pollCalls() {
        val me = uid ?: return
        val c = Store.call
        if (c == null) {
            val j = get("calls/$me") as? JSONObject ?: return
            val ts = j.optLong("ts"); val from = j.optString("from")
            if (j.optString("state") == "ring" && from.isNotBlank() && ts != lastCallTs && System.currentTimeMillis() - ts < 40_000) {
                lastCallTs = ts; loadUser(from); pendingOffers[from] = j.optString("offer")
                withContext(Dispatchers.Main) { if (Store.call == null) { Store.call = CallState(from, j.optBoolean("video"), "in", incoming = true); Store.go("call"); if (!Store.fg) Notifier.call(person(from).first, Store.avatarOf(from), j.optBoolean("video")) } }
            }
        } else {
            val callee = if (c.incoming) me else c.id
            val g = get("calls/$callee"); if (g === FAIL) return
            val j = g as? JSONObject; val st = j?.optString("state") ?: "none"
            if (j != null && !c.incoming && !answerApplied && j.optString("answer").isNotBlank() && Rtc.active) { answerApplied = true; Rtc.applyAnswer(j.optString("answer")) }
            // remote ICE candidates
            val side = if (c.incoming) "c" else "e"
            j?.optJSONObject("ice")?.optJSONObject(side)?.let { o -> o.keys().forEach { key -> Rtc.addRemoteIce("$side$key", o.optString(key)) } }
            withContext(Dispatchers.Main) {
                if (Store.call !== c) return@withContext
                val young = System.currentTimeMillis() - c.startedAt < 9000
                when {
                    st == "accepted" && c.state == "ring" -> c.state = "on"
                    c.state == "in" && st != "ring" -> { Store.endCall(); if (Store.stack.lastOrNull()?.name == "call") Store.back(); Store.toast("مكالمة فائتة") }
                    st == "ended" || st == "declined" || (st == "none" && !young) -> if (c.state != "in") { Store.endCall(); if (Store.stack.lastOrNull()?.name == "call") Store.back() }
                }
            }
        }
    }
    suspend fun touch() { val id = uid ?: return; put("users/$id/lastSeen", System.currentTimeMillis()) }

    private suspend fun personFrom(id: String, j: JSONObject): Person {
        val av = j.optString("avatar")
        val key = if (av.startsWith("i64:")) unpackMedia("av_${id}_${av.length}_${av.hashCode()}", av) else defaultAvatar(id)
        return Person(id, j.optString("name", "مستخدم"), j.optString("handle", "user"), key, j.optBoolean("verified"), j.optString("bio"),
            presenceOnline(j.optLong("lastSeen")), presenceText(j.optLong("lastSeen")), j.optInt("followerCount"), j.optInt("followingCount"), j.optInt("postCount"))
    }

    suspend fun loadUser(id: String): Person? {
        if (id == uid) return null
        PEOPLE.firstOrNull { it.id == id }?.let { return it }
        val j = get("users/$id") as? JSONObject ?: return null
        val p = personFrom(id, j); withContext(Dispatchers.Main) { addPerson(p) }; return p
    }

    suspend fun myProfile(): JSONObject? { val id = uid ?: return null; return get("users/$id") as? JSONObject }

    suspend fun handleOwner(h: String): Any? = get("handles/$h", anon = true)

    suspend fun createProfile(name: String, handle: String, email: String): Boolean {
        val id = uid ?: return false
        val u = JSONObject().put("name", name).put("handle", handle).put("bio", "").put("link", "").put("avatar", "")
            .put("createdAt", System.currentTimeMillis()).put("followerCount", 0).put("followingCount", 0).put("postCount", 0).put("verified", false)
        if (!put("handles/$handle", id)) return false
        if (!put("users/$id", u)) { del("handles/$handle"); return false }
        put("userPrivate/$id", JSONObject().put("email", email).put("createdAt", System.currentTimeMillis()))
        return true
    }

    suspend fun setPbg(k: String) { val id = uid ?: return; patch("users/$id", JSONObject().put("pbg", k)) }

    suspend fun saveProfile(a: Acc) {
        val id = uid ?: return
        val j = JSONObject().put("name", a.name).put("bio", a.bio).put("link", a.link).put("onboarded", a.onboarded)
        if (a.avatar.startsWith("f:")) packMedia(a.avatar, inline = true)?.let { j.put("avatar", it) }
        patch("users/$id", j)
    }

    suspend fun searchUsers(q: String) {
        if (q.length < 2) return
        val ql = q.lowercase()
        val r = get("users", "orderBy=${qs("\"handle\"")}&startAt=${qs("\"$ql\"")}&endAt=${qs("\"$ql\uf8ff\"")}&limitToFirst=20") as? JSONObject ?: return
        r.keys().forEach { k -> val j = r.optJSONObject(k) ?: return@forEach; val p = personFrom(k, j); withContext(Dispatchers.Main) { addPerson(p) } }
    }

    suspend fun loadSuggestions() {
        val r = get("users", "orderBy=${qs("\"createdAt\"")}&limitToLast=30") as? JSONObject ?: return
        r.keys().forEach { k -> val j = r.optJSONObject(k) ?: return@forEach; val p = personFrom(k, j); withContext(Dispatchers.Main) { addPerson(p) } }
    }

    // ---------- posts ----------
    suspend fun publishPost(p: Post, extra: Map<String, String>): Boolean {
        val id = uid ?: return false
        val ml = mediaList(p.img)
        val kinds = StringBuilder()
        ml.forEachIndexed { i, k ->
            val packed = packMedia(k)
            if (packed == null) { Store.toast("تعذّر رفع أحد الملفات (حجمه كبير)"); return false }
            kinds.append(if (packed.startsWith("v64:")) 'v' else if (packed.startsWith("i64:")) 'i' else 'b')
            if (!put("postMedia/${p.id}/$i", packed)) { Store.toast("فشل رفع الوسائط، تحقق من قواعد قاعدة البيانات"); return false }
        }
        val ex = JSONObject(); extra.forEach { (k, v) -> ex.put(k, v) }
        val meta = JSONObject().put("uid", id).put("caption", p.caption).put("place", p.place).put("ts", System.currentTimeMillis()).put("cat", p.cat)
            .put("ratio", p.ratio.toDouble()).put("filter", p.filter).put("bright", p.bright.toDouble()).put("contrast", p.contrast.toDouble()).put("sat", p.sat.toDouble())
            .put("n", ml.size).put("mk", kinds.toString()).put("likeCount", 0).put("commentCount", 0).put("views", 0).put("ex", ex)
            .put("raw", ml.mapIndexed { i, k -> if (kinds[i] == 'b') k else "" }.joinToString("|"))
        if (!put("posts/${p.id}", meta)) { Store.toast("فشل النشر، تحقق من قواعد قاعدة البيانات"); return false }
        patch("users/$id", JSONObject().put("postCount", inc(1)))
        return true
    }

    suspend fun deletePost(pid: String) {
        val id = uid ?: return
        if (del("posts/$pid")) { del("postMedia/$pid"); del("comments/$pid"); del("likes/$pid"); patch("users/$id", JSONObject().put("postCount", inc(-1))) }
    }

    suspend fun refreshFeed() {
        val me = uid ?: return
        withContext(Dispatchers.Main) { feedLoading = true }
        try {
            val a = Store.m()
            val r = get("posts", "orderBy=${qs("\"ts\"")}&limitToLast=40") as? JSONObject
            if (r != null) {
                val items = r.keys().asSequence().mapNotNull { k -> r.optJSONObject(k)?.let { k to it } }.sortedByDescending { it.second.optLong("ts") }.toList()
                val others = ArrayList<Post>(); val mine = ArrayList<Post>()
                for ((pid, j) in items) {
                    val owner = j.optString("uid")
                    if (owner != me && PEOPLE.none { it.id == owner }) loadUser(owner)
                    val n = j.optInt("n"); val mk = j.optString("mk"); val raw = j.optString("raw").split("|")
                    val keys = ArrayList<String>()
                    for (i in 0 until n) {
                        val k = cachedKey("pm_${pid}_$i") ?: when (mk.getOrNull(i)) {
                            'b' -> raw.getOrElse(i) { "none" }
                            else -> { val m = get("postMedia/$pid/$i") as? String; if (m == null) "none" else unpackMedia("pm_${pid}_$i", m) }
                        }
                        keys.add(k)
                    }
                    val post = Post(pid, if (owner == me) "me" else owner, keys.joinToString("|"), j.optString("caption"), j.optString("place"), j.optInt("likeCount"), ago(j.optLong("ts")), j.optString("cat", "تصوير"),
                        j.optInt("views"), j.optDouble("ratio", 1.0).toFloat(), emptyList(), j.optInt("filter"), j.optDouble("bright", 1.0).toFloat(), j.optDouble("contrast", 1.0).toFloat(), j.optDouble("sat", 1.0).toFloat())
                    j.optJSONObject("ex")?.let { ex -> withContext(Dispatchers.Main) { ex.keys().forEach { k -> a.extra[k] = ex.getString(k) } } }
                    if (owner == me) mine.add(post) else others.add(post)
                }
                withContext(Dispatchers.Main) {
                    POSTS.clear(); POSTS.addAll(others)
                    mine.forEach { mp -> val i = a.posts.indexOfFirst { it.id == mp.id }; if (i >= 0) a.posts[i].likes = mp.likes else a.posts.add(mp) }
                    a.posts.sortByDescending { it.id }
                }
            }
            (get("userLikes/$me") as? JSONObject)?.let { o -> withContext(Dispatchers.Main) { a.likes.clear(); o.keys().forEach { a.likes[it] = true } } }
            (get("follows/$me") as? JSONObject)?.let { o -> withContext(Dispatchers.Main) { a.follows.clear(); o.keys().forEach { a.follows[it] = true; } }; o.keys().forEach { loadUser(it) } }
            (get("saves/$me") as? JSONObject)?.let { o -> withContext(Dispatchers.Main) { a.saves.clear(); o.keys().forEach { a.saves[it] = true } } }
            withContext(Dispatchers.Main) { Store.save() }
        } finally { withContext(Dispatchers.Main) { feedLoading = false } }
    }

    private val viewed = HashSet<String>()
    fun viewPost(pid: String) { if (!viewed.add(pid)) return; Store.scope.launch { patch("", JSONObject().put("posts/$pid/views", inc(1))) } }

    fun like(pid: String, on: Boolean, owner: String) = Store.scope.launch {
        val me = uid ?: return@launch
        val u = JSONObject().put("likes/$pid/$me", if (on) true else JSONObject.NULL).put("userLikes/$me/$pid", if (on) true else JSONObject.NULL).put("posts/$pid/likeCount", inc(if (on) 1 else -1))
        patch("", u)
        if (on && owner != "me" && owner != me) notify(owner, "like", "أعجب بمنشورك.", pid)
    }

    fun save(pid: String, on: Boolean) = Store.scope.launch { val me = uid ?: return@launch; if (on) put("saves/$me/$pid", true) else del("saves/$me/$pid") }

    fun follow(target: String, on: Boolean) = Store.scope.launch {
        val me = uid ?: return@launch
        val u = JSONObject().put("follows/$me/$target", if (on) true else JSONObject.NULL).put("followers/$target/$me", if (on) true else JSONObject.NULL)
            .put("users/$target/followerCount", inc(if (on) 1 else -1)).put("users/$me/followingCount", inc(if (on) 1 else -1))
        patch("", u)
        if (on) notify(target, "follow", "بدأ بمتابعتك.", "")
    }

    fun comment(pid: String, text: String, owner: String) = Store.scope.launch {
        val me = uid ?: return@launch
        val cid = "c${System.currentTimeMillis()}"
        put("comments/$pid/$cid", JSONObject().put("uid", me).put("text", text).put("ts", System.currentTimeMillis()))
        patch("posts/$pid", JSONObject().put("commentCount", inc(1)))
        if (owner != "me" && owner != me) notify(owner, "comment", "علّق: \"${text.take(60)}\"", pid)
    }

    fun loadComments(pid: String) = Store.scope.launch {
        val now = System.currentTimeMillis(); if (now - (commentTs[pid] ?: 0L) < 4000) return@launch; commentTs[pid] = now
        val me = uid ?: return@launch
        val o = get("comments/$pid") as? JSONObject ?: return@launch
        val list = o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k) }.sortedBy { it.optLong("ts") }.toList()
        list.forEach { j -> if (j.optString("uid") != me) loadUser(j.optString("uid")) }
        Store.m().cmts[pid] = list.map { Cmt(if (it.optString("uid") == me) "me" else it.optString("uid"), it.optString("text")) }
    }

    fun notify(to: String, kind: String, text: String, ref: String) = Store.scope.launch {
        val me = uid ?: return@launch
        put("notifications/$to/n${System.currentTimeMillis()}_${me.take(4)}", JSONObject().put("from", me).put("kind", kind).put("text", text).put("ref", ref).put("ts", System.currentTimeMillis()))
    }

    private var lastNotifTs = 0L
    private var lastTyping = 0L
    fun sendTyping(other: String) { val me = uid ?: return; val n = System.currentTimeMillis(); if (n - lastTyping < 2500) return; lastTyping = n; Store.scope.launch { put("typing/${cid(other)}/$me", n) } }
    private suspend fun pollTyping() { val cur = Store.curChat; val me = uid ?: return; if (cur.isEmpty()) return; val t = (get("typing/${cid(cur)}/$cur") as? Number)?.toLong() ?: 0L; withContext(Dispatchers.Main) { Store.typing[cur] = System.currentTimeMillis() - t < 4500 } }

    private suspend fun loadNotifs() {
        val me = uid ?: return
        val o = get("notifications/$me", "orderBy=${qs("\"ts\"")}&limitToLast=40") as? JSONObject ?: return
        val l = o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.sortedByDescending { it.optLong("ts") }.toList()
        l.forEach { loadUser(it.optString("from")) }
        val out = l.map { j -> val ts = j.optLong("ts"); Nt(j.optString("kind"), j.optString("from"), j.optString("text"), ago(ts), System.currentTimeMillis() - ts < 7 * 86400_000L, "") }
        val newest = l.maxOfOrNull { it.optLong("ts") } ?: 0L
        if (lastNotifTs == 0L) lastNotifTs = System.currentTimeMillis()
        if (!Store.fg) l.filter { it.optLong("ts") > lastNotifTs && it.optString("from") != me && Store.notifAllowed(it.optString("kind")) }.forEach { j ->
            val from = j.optString("from"); val nm = person(from).first; val kind = j.optString("kind")
            val postImg = (POSTS + Store.m().posts).firstOrNull { it.id == j.optString("ref") }?.img?.substringBefore("|") ?: ""
            Notifier.post(j.optString("ts").hashCode(), nm, when (kind) { "like" -> "أعجب بمنشورك"; "follow" -> "بدأ بمتابعتك"; "comment" -> "علّق: ${j.optString("text")}"; "story" -> "أعجب بقصتك"; else -> j.optString("text").ifEmpty { "إشعار جديد" } },
                Store.avatarOf(from), postImg, if (kind == "follow") "profile" else if (kind == "like" || kind == "comment") "post" else "notifs", if (kind == "like" || kind == "comment") j.optString("ref") else from)
        }
        if (newest > lastNotifTs) lastNotifTs = newest
        withContext(Dispatchers.Main) { notifs.clear(); notifs.addAll(out) }
    }

    // ---------- stories ----------
    suspend fun publishStory(media: String, filter: Int, ov: String): Boolean {
        val id = uid ?: return false
        val sid = "s${System.currentTimeMillis()}"
        val packed = if (media.startsWith("bg:")) media else packMedia(media) ?: return false
        val kind = if (packed.startsWith("i64:")) "i" else if (packed.startsWith("v64:")) "v" else "b"
        if (kind != "b" && !put("storyMedia/$sid", packed)) return false
        return put("storyFeed/$sid", JSONObject().put("uid", id).put("ts", System.currentTimeMillis()).put("filter", filter).put("ov", ov).put("mk", kind).put("raw", if (kind == "b") packed else ""))
    }

    private suspend fun refreshStories() {
        val me = uid ?: return
        val since = System.currentTimeMillis() - 24L * 3600_000L
        val o = get("storyFeed", "orderBy=${qs("\"ts\"")}&startAt=$since") as? JSONObject ?: return
        val by = HashMap<String, MutableList<SEntry>>()
        val items = o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.let { k to it } }.sortedBy { it.second.optLong("ts") }.toList()
        for ((sid, j) in items) {
            val owner = j.optString("uid"); if (owner == me) continue
            if (PEOPLE.none { it.id == owner }) loadUser(owner)
            val mk = j.optString("mk")
            val key = if (mk == "b") j.optString("raw") else cachedKey("sm_$sid") ?: ((get("storyMedia/$sid") as? String)?.let { unpackMedia("sm_$sid", it) } ?: continue)
            by.getOrPut(owner) { ArrayList() }.add(SEntry(key, j.optInt("filter"), decOv(j.optString("ov")), "", j.optLong("ts")))
        }
        withContext(Dispatchers.Main) { stories.clear(); by.forEach { (k, v) -> stories[k] = v } }
    }

    // ---------- chat ----------
    fun cid(other: String): String { val me = uid ?: ""; return if (me < other) "${me}_$other" else "${other}_$me" }

    fun sendMessage(other: String, m: Msg) = Store.scope.launch {
        val me = uid ?: return@launch
        val packed = if (m.img.isNotEmpty()) packMedia(m.img.substringBefore("|")) ?: "" else ""
        val ok = put("chats/${cid(other)}/m/${m.id}", JSONObject().put("from", me).put("text", m.text).put("ts", m.ts).put("img", packed).put("re", m.replyTo).put("fw", m.fwd))
        if (ok) {
            val now = System.currentTimeMillis()
            patch("", JSONObject().put("userChats/$me/$other", JSONObject().put("ts", now).put("last", if (m.text.startsWith("\u0001REQ|")) "💰 طلب أموال" else m.text.take(60)))
                .put("userChats/$other/$me", JSONObject().put("ts", now).put("last", if (m.text.startsWith("\u0001REQ|")) "💰 طلب أموال" else m.text.take(60))))
            m.status = 1
        } else m.status = 3
    }

    private suspend fun pollChats() {
        val me = uid ?: return
        val uc = get("userChats/$me") as? JSONObject ?: return
        for (other in uc.keys()) {
            val ts = uc.optJSONObject(other)?.optLong("ts") ?: continue
            if (ts <= (syncTs[other] ?: 0L)) continue
            loadUser(other)
            val q = "orderBy=${qs("\"ts\"")}&startAt=${(syncTs[other] ?: 0L) + 1}"
            val ms = get("chats/${cid(other)}/m", q) as? JSONObject ?: continue
            val list = ms.keys().asSequence().mapNotNull { k -> ms.optJSONObject(k)?.let { k to it } }.sortedBy { it.second.optLong("ts") }.toList()
            withContext(Dispatchers.Main) {
                val conv = Store.conv(other); val mt = Store.meta(other)
                var changed = false
                for ((mid, j) in list) {
                    if (conv.any { it.id == mid }) continue
                    val mineMsg = j.optString("from") == me
                    val img = j.optString("img").let { if (it.isEmpty()) "" else it }
                    conv.add(Msg(mid, mineMsg, j.optString("text"), j.optLong("ts"), 2, "", j.optString("re"), j.optBoolean("fw")))
                    if (img.isNotEmpty()) Store.scope.launch { val k = unpackMedia("cm_$mid", img); val i = conv.indexOfFirst { it.id == mid }; if (i >= 0) { val old = conv[i]; conv[i] = Msg(old.id, old.me, old.text, old.ts, old.status, k, old.replyTo, old.fwd) } }
                    if (!mineMsg) { changed = true; if (Store.curChat != other) { mt.unread++; if (!mt.muted && Store.notifAllowed("msg")) { if (Store.fg) Store.toast("رسالة جديدة من ${person(other).first}") else Notifier.post(other.hashCode(), person(other).first, j.optString("text").let { t -> if (t.startsWith("\u0001REQ|")) "💰 طلب أموال" else t }.ifEmpty { j.optString("img").let { im -> if (im.startsWith("v64:")) "🎥 فيديو" else if (im.startsWith("a64:")) "🎤 رسالة صوتية" else if (im.isNotEmpty()) "📷 صورة" else "📎" } }, Store.avatarOf(other), "", "chat", other) } } }
                }
                conv.sortBy { it.ts }
                if (changed) Store.chatTick++
                Store.save()
            }
            syncTs[other] = ts
        }
    }

    // ---------- background sync ----------
    fun startSync() {
        loop?.cancel()
        if (uid == null) return
        callLoop?.cancel()
        callLoop = Store.scope.launch { while (isActive && uid != null) { try { pollCalls() } catch (_: Throwable) {}; delay(if (Store.call != null) 700L else 1500L) } }
        loop = Store.scope.launch {
            var n = 0
            while (isActive && uid != null) {
                try {
                    if (n % 3 == 0) { touch(); refreshPresence(PEOPLE.filter { Store.lastMsg(it.id) != null || Store.curChat == it.id }.map { it.id }) }
                    if (n % 4 == 0) { refreshFeed(); refreshStories(); loadNotifs(); if (n == 0) loadSuggestions() }
                    pollChats(); pollTyping()
                } catch (_: Throwable) { }
                n++; delay(2000)
            }
        }
    }
}
