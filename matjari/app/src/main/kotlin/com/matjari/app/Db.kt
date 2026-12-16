package com.matjari.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

/**
 * طبقة بيانات واحدة بأسلوب مسارات (مثل Firebase Realtime Database).
 * - إذا ضُبط Firebase: تعمل على السحابة (حسابات وبيانات مشتركة بين كل الأجهزة).
 * - إذا لم يُضبط: تعمل على هذا الجهاز فقط بنفس الواجهة.
 */
object Db {
    private var prefs: android.content.SharedPreferences? = null
    private var root = JSONObject()
    var cloud = false; private set
    private var base = ""
    var token = ""
    var refresher: (suspend () -> Boolean)? = null
    private val lock = Any()

    fun init(ctx: Context, cfg: AuthConfig) {
        prefs = ctx.getSharedPreferences("localdb", Context.MODE_PRIVATE)
        cloud = cfg.cloud && cfg.dbUrl.isNotEmpty(); base = cfg.dbUrl
        if (!cloud) root = runCatching { JSONObject(prefs!!.getString("root", "{}")!!) }.getOrDefault(JSONObject())
    }

    fun newKey(): String = "k" + System.currentTimeMillis().toString(36) + (1000..9999).random().toString(36)

    private fun segs(p: String) = p.trim('/').split('/').filter { it.isNotEmpty() }
    private fun save() { prefs?.edit()?.putString("root", root.toString())?.apply() }
    private fun copy(v: Any?): Any? = when (v) { is JSONObject -> JSONObject(v.toString()); is JSONArray -> JSONArray(v.toString()); JSONObject.NULL -> null; else -> v }
    private fun nav(create: Boolean, s: List<String>): JSONObject? {
        var n = root
        for (k in s) { n = n.optJSONObject(k) ?: if (create) JSONObject().also { n.put(k, it) } else return null }
        return n
    }
    private fun text(v: Any?): String = when (v) { null -> "null"; is JSONObject -> v.toString(); is String -> JSONObject.quote(v); else -> v.toString() }

    private suspend fun http(method: String, path: String, body: String?, retry: Boolean = true): String = withContext(Dispatchers.IO) {
        try {
            val auth = if (token.isNotEmpty()) "?auth=$token" else ""
            val c = URL("$base/${path.trim('/')}.json$auth").openConnection() as HttpURLConnection
            c.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") c.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            c.connectTimeout = 15000; c.readTimeout = 15000
            if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(body.toByteArray()) } }
            val code = c.responseCode
            val t = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            if (code == 401 && retry && refresher != null && refresher!!.invoke()) return@withContext http(method, path, body, false)
            if (code == 401 || code == 403) throw AuthException("رُفضت العملية من قاعدة البيانات (صلاحيات). سجّل الخروج ثم الدخول من جديد، وتأكد من نشر القواعد المحدّثة")
            if (code !in 200..299) throw AuthException("خطأ في قاعدة البيانات ($code)")
            t
        } catch (e: AuthException) { throw e } catch (e: Exception) { throw AuthException("تعذّر الاتصال بالإنترنت") }
    }

    /** قراءة آمنة: عند فشل الاتصال أو الصلاحيات تعيد null بدل إسقاط التطبيق */
    suspend fun get(path: String): Any? = try { getStrict(path) } catch (e: AuthException) { null }

    suspend fun getStrict(path: String): Any? {
        if (cloud) {
            val t = http("GET", path, null).trim()
            if (t.isEmpty() || t == "null") return null
            return JSONTokener(t).nextValue().let { if (it == JSONObject.NULL) null else it }
        }
        return withContext(Dispatchers.IO) {
            synchronized(lock) {
                val s = segs(path)
                if (s.isEmpty()) copy(root) else nav(false, s.dropLast(1))?.let { copy(it.opt(s.last())) }
            }
        }
    }
    suspend fun obj(path: String): JSONObject? = get(path) as? JSONObject
    suspend fun str(path: String): String? = get(path)?.toString()
    suspend fun int(path: String): Int = (get(path) as? Number)?.toInt() ?: 0
    suspend fun list(path: String): List<Pair<String, JSONObject>> {
        val o = obj(path) ?: return emptyList()
        return o.keys().asSequence().sorted().mapNotNull { k -> o.optJSONObject(k)?.let { k to it } }.toList()
    }

    suspend fun put(path: String, v: Any?) {
        if (cloud) { http("PUT", path, text(v)); return }
        withContext(Dispatchers.IO) { synchronized(lock) {
            val s = segs(path); val p = nav(true, s.dropLast(1))!!
            if (v == null) p.remove(s.last()) else p.put(s.last(), copy(v)); save()
        } }
    }
    suspend fun patch(path: String, o: JSONObject) {
        if (cloud) { http("PATCH", path, o.toString()); return }
        withContext(Dispatchers.IO) { synchronized(lock) {
            val p = nav(true, segs(path))!!
            o.keys().forEach { k -> val v = o.get(k); if (v == JSONObject.NULL) p.remove(k) else p.put(k, copy(v)) }; save()
        } }
    }
    suspend fun push(path: String, o: JSONObject): String { val k = newKey(); put("$path/$k", o); return k }
    suspend fun delete(path: String) = put(path, null)
    suspend fun inc(path: String, n: Long) {
        if (cloud) { http("PUT", path, """{".sv":{"increment":$n}}"""); return }
        withContext(Dispatchers.IO) { synchronized(lock) {
            val s = segs(path); val p = nav(true, s.dropLast(1))!!
            p.put(s.last(), p.optLong(s.last(), 0) + n); save()
        } }
    }
}
