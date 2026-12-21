package com.jusoor.app

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class Route(val name: String, val a: String = "", val b: String = "") 

class CallState(val id: String, video: Boolean, state: String, val incoming: Boolean = false) {
    var video by mutableStateOf(video)
    var state by mutableStateOf(state)      // ring | in | on
    var sec by mutableIntStateOf(0)
    var mute by mutableStateOf(false)
    var spk by mutableStateOf(false)
    var camOff by mutableStateOf(false)
    var min by mutableStateOf(false)
    val startedAt = System.currentTimeMillis()
}

object Store {
    lateinit var ctx: Context
    var fg = true
    private lateinit var prefs: android.content.SharedPreferences
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val accounts = mutableStateMapOf<String, Acc>()
    var cur by mutableStateOf<String?>(null)
    val stack: SnapshotStateList<Route> = mutableStateListOf()
    var dir by mutableIntStateOf(1)               // 1 forward, -1 back (for transitions)
    var toastMsg by mutableStateOf<String?>(null)
    val typing = mutableStateMapOf<String, Boolean>()
    var call by mutableStateOf<CallState?>(null)
    var curChat by mutableStateOf("")
    var chatTick by mutableIntStateOf(0)

    val me: Acc? get() = cur?.let { accounts[it] }
    private var lastMe: Acc? = null
    fun m(): Acc { me?.let { lastMe = it; return it }; return lastMe ?: Acc("guest", "", "", "") }

    // ---------- init / persistence ----------
    fun init(c: Context) {
        ctx = c.applicationContext
        prefs = ctx.getSharedPreferences("jusoor_v2", Context.MODE_PRIVATE)
        Cloud.init(c)
        Lang.init()
        load()
        accounts.remove("user_iraq")
        if (!Cloud.enabled) { accounts.clear(); cur = null } else if (Cloud.uid == null) cur = null
        stack.clear()
        val a = me
        stack.add(Route(if (a == null) "welcome" else "home"))
        if (Cloud.enabled && a != null && Cloud.uid != null) Cloud.startSync()
    }

    private fun seedDemo() {
        val a = Acc("user_iraq", "مصمم محتوى", "demo@jusoor.app", "12345678")
        a.bio = "مصمم وصانع محتوى | بغداد 📍\nشغوف بالتصوير والتقنية 📸✨"
        a.avatar = "a5"; a.onboarded = true
        listOf("ahmed", "noor", "sara").forEach { a.follows[it] = true }
        (0 until 6).forEach { i ->
            a.posts.add(Post("m$i", "me", "s${(i * 2) % 12 + 1}", CAPS[(i + 2) % 8], PLACES[i], 120 + i * 34, "منذ ${i + 1} أيام", "تصوير", 800, 1f))
        }
        accounts[a.handle] = a
        save()
    }

    fun save() {
        val root = JSONObject()
        root.put("cur", cur ?: "")
        val arr = JSONArray()
        accounts.values.forEach { arr.put(accToJson(it)) }
        root.put("accounts", arr)
        prefs.edit().putString("db", root.toString()).apply()
    }

    private fun accToJson(a: Acc): JSONObject = JSONObject().apply {
        put("handle", a.handle); put("name", a.name); put("email", a.email); put("pw", a.pw)
        put("x", JSONObject().also { o -> a.extra.forEach { (k, v) -> o.put(k, v) } }); put("bio", a.bio); put("link", a.link); put("avatar", a.avatar); put("onboarded", a.onboarded); put("reqs", a.reqs)
        put("topics", JSONArray(a.topics.toList()))
        fun mapB(m: Map<String, Boolean>) = JSONArray(m.filterValues { it }.keys.toList())
        put("follows", mapB(a.follows)); put("likes", mapB(a.likes)); put("saves", mapB(a.saves))
        put("hidden", mapB(a.hidden)); put("blocked", mapB(a.blocked)); put("reqDone", mapB(a.reqDone))
        put("posts", JSONArray().also { ar -> a.posts.forEach { p -> ar.put(postToJson(p)) } })
        put("cmts", JSONObject().also { o -> a.cmts.forEach { (k, v) -> o.put(k, JSONArray().also { ar -> v.forEach { c -> ar.put(JSONObject().put("u", c.user).put("t", c.text)) } }) } })
        put("chats", JSONObject().also { o -> a.chats.forEach { (k, v) -> o.put(k, JSONArray().also { ar -> v.forEach { m -> ar.put(msgToJson(m)) } }) } })
        put("meta", JSONObject().also { o -> a.meta.forEach { (k, v) -> o.put(k, JSONObject().put("u", v.unread).put("m", v.muted).put("f", v.fav).put("b", v.bg).put("o", v.older)) } })
        put("set", JSONObject().put("theme", a.settings.theme).put("layout", a.settings.layout)
            .put("flags", JSONObject().also { o -> a.settings.flags.forEach { (k, v) -> o.put(k, v) } }))
    }

    private fun postToJson(p: Post) = JSONObject().put("id", p.id).put("u", p.user).put("img", p.img).put("c", p.caption)
        .put("pl", p.place).put("l", p.likes).put("t", p.time).put("cat", p.cat).put("v", p.views).put("r", p.ratio.toDouble())
        .put("f", p.filter).put("b", p.bright.toDouble()).put("ct", p.contrast.toDouble()).put("s", p.sat.toDouble())

    private fun msgToJson(m: Msg) = JSONObject().put("id", m.id).put("me", m.me).put("t", m.text).put("ts", m.ts).put("st", m.status)
        .put("img", m.img).put("re", m.replyTo).put("fw", m.fwd).put("ck", m.callKind).put("cd", m.callDur)
        .put("ed", m.edited).put("dl", m.deleted).put("rx", m.reaction)

    private fun load() {
        val s = prefs.getString("db", null) ?: return
        try {
            val root = JSONObject(s)
            val arr = root.getJSONArray("accounts")
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                val a = Acc(j.getString("handle"), j.getString("name"), j.getString("email"), j.getString("pw"))
                j.optJSONObject("x")?.let { o -> o.keys().forEach { k -> a.extra[k] = o.getString(k) } }; a.bio = j.optString("bio"); a.link = j.optString("link"); a.avatar = j.optString("avatar", "a5")
                a.onboarded = j.optBoolean("onboarded"); a.reqs = j.optInt("reqs", 25)
                j.optJSONArray("topics")?.let { for (k in 0 until it.length()) a.topics.add(it.getInt(k)) }
                fun readB(key: String, m: MutableMap<String, Boolean>) { j.optJSONArray(key)?.let { for (k in 0 until it.length()) m[it.getString(k)] = true } }
                readB("follows", a.follows); readB("likes", a.likes); readB("saves", a.saves)
                readB("hidden", a.hidden); readB("blocked", a.blocked); readB("reqDone", a.reqDone)
                j.optJSONArray("posts")?.let { for (k in 0 until it.length()) a.posts.add(jsonToPost(it.getJSONObject(k))) }
                j.optJSONObject("cmts")?.let { o -> o.keys().forEach { k -> val ar = o.getJSONArray(k); a.cmts[k] = (0 until ar.length()).map { n -> val c = ar.getJSONObject(n); Cmt(c.getString("u"), c.getString("t")) } } }
                j.optJSONObject("chats")?.let { o -> o.keys().forEach { k -> val ar = o.getJSONArray(k); val l = mutableStateListOf<Msg>(); for (n in 0 until ar.length()) l.add(jsonToMsg(ar.getJSONObject(n))); a.chats[k] = l } }
                j.optJSONObject("meta")?.let { o -> o.keys().forEach { k -> val m = o.getJSONObject(k); a.meta[k] = Meta().also { x -> x.unread = m.optInt("u"); x.muted = m.optBoolean("m"); x.fav = m.optBoolean("f"); x.bg = m.optString("b", "dark"); x.older = m.optBoolean("o") } } }
                j.optJSONObject("set")?.let { o -> a.settings.theme = o.optString("theme", "midnight"); a.settings.layout = o.optString("layout", "cards"); o.optJSONObject("flags")?.let { f -> f.keys().forEach { k -> a.settings.flags[k] = f.getBoolean(k) } } }
                accounts[a.handle] = a
            }
            val c = root.optString("cur"); cur = if (c.isNotEmpty() && accounts.containsKey(c)) c else null
        } catch (_: Exception) { accounts.clear() }
    }

    private fun jsonToPost(j: JSONObject) = Post(j.getString("id"), j.getString("u"), j.getString("img"), j.getString("c"), j.optString("pl"),
        j.optInt("l"), j.optString("t"), j.optString("cat", "تصوير"), j.optInt("v"), j.optDouble("r", 1.0).toFloat(), emptyList(),
        j.optInt("f"), j.optDouble("b", 1.0).toFloat(), j.optDouble("ct", 1.0).toFloat(), j.optDouble("s", 1.0).toFloat())

    private fun jsonToMsg(j: JSONObject) = Msg(j.getString("id"), j.getBoolean("me"), j.optString("t"), j.optLong("ts"), j.optInt("st", 2),
        j.optString("img"), j.optString("re"), j.optBoolean("fw"), j.optString("ck"), j.optInt("cd")).also {
        it.edited = j.optBoolean("ed"); it.deleted = j.optBoolean("dl"); it.reaction = j.optString("rx")
    }

    // ---------- navigation ----------
    fun go(name: String, a: String = "", b: String = "") { dir = 1; stack.add(Route(name, a, b)) }
    fun replace(name: String, a: String = "", b: String = "") { dir = 1; stack.clear(); stack.add(Route(name, a, b)) }
    fun back(): Boolean { if (stack.size > 1) { dir = -1; stack.removeAt(stack.lastIndex); return true }; return false }
    fun tab(name: String) { dir = 1; stack.clear(); stack.add(Route(name)) }
    fun toast(t: String) { toastMsg = t; scope.launch { delay(2200); if (toastMsg == t) toastMsg = null } }

    // ---------- auth ----------
    fun login(u: String, p: String): String? {
        if (!Cloud.enabled) return "السيرفر غير مربوط بعد"
        val k = accounts.values.firstOrNull { it.handle.equals(u.trim(), true) || it.email.equals(u.trim(), true) }
            ?: return "ما لقينا حساب بهذا الاسم"
        if (k.pw != p) return "كلمة المرور غير صحيحة"
        cur = k.handle; save(); replace("home"); return null
    }
    fun signup(name: String, handle: String, email: String, pw: String): String? {
        if (!Cloud.enabled) return "السيرفر غير مربوط بعد"
        val h = handle.trim().lowercase()
        if (name.isBlank()) return "اكتب اسمك"
        if (!Regex("^[a-z0-9_.]{3,20}$").matches(h)) return "اسم المستخدم غير صالح"
        if (accounts.containsKey(h) || PEOPLE.any { it.handle == h }) return "اسم المستخدم مستخدم"
        if (Cloud.enabled) return "cloud"
        if (!Regex("^\\S+@\\S+\\.\\S+$").matches(email.trim())) return "البريد غير صالح"
        if (pw.length < 8) return "كلمة المرور قصيرة (٨ أحرف على الأقل)"
        val a = Acc(h, name.trim(), email.trim(), pw)
        a.avatar = "a${(accounts.size % 8) + 1}"
        accounts[h] = a; cur = h; save(); replace("home"); return null
    }
    private fun adopt(j: JSONObject, email: String) {
        val h = j.optString("handle", "user")
        val a = accounts[h] ?: Acc(h, j.optString("name", h), email, "").also { accounts[h] = it }
        a.name = j.optString("name", a.name); a.bio = j.optString("bio"); a.link = j.optString("link")
        a.onboarded = j.optBoolean("onboarded", false)
        a.extra["fc"] = j.optInt("followerCount").toString(); a.extra["uid"] = Cloud.uid ?: ""
        val av = j.optString("avatar")
        if (av.startsWith("i64:")) try { val f = java.io.File(ctx.filesDir, "myavatar_${av.length}.jpg"); if (!f.exists()) f.writeBytes(android.util.Base64.decode(av.removePrefix("i64:"), android.util.Base64.DEFAULT)); a.avatar = "f:" + f.absolutePath; a.extra["avset"] = "1" } catch (_: Exception) {}
        cur = h; save()
    }

    fun cloudLogin(email: String, pw: String, done: (String?) -> Unit) = scope.launch {
        val e = email.trim()
        val err = Cloud.signIn(e, pw)
        if (err != null) { done(err); return@launch }
        val j = Cloud.myProfile()
        if (j == null) { Cloud.clearSession(); done("ما لقينا ملف هذا الحساب على السيرفر"); return@launch }
        adopt(j, e); Cloud.startSync(); done(null)
        m().onboarded = true; replace("home")
    }

    fun cloudSignup(name: String, handle: String, email: String, pw: String, done: (String?) -> Unit) = scope.launch {
        val h = handle.trim().lowercase()
        if (Cloud.handleOwner(h).let { it != null && it != Cloud.FAIL }) { done("اسم المستخدم مستخدم"); return@launch }
        val err = Cloud.signUp(email.trim(), pw)
        if (err != null) { done(err); return@launch }
        if (!Cloud.createProfile(name.trim(), h, email.trim())) { Cloud.deleteAccount(); Cloud.clearSession(); done("تعذّر إنشاء الملف (تحقق من قواعد قاعدة البيانات أو اسم المستخدم)"); return@launch }
        val a = Acc(h, name.trim(), email.trim(), ""); a.avatar = "none"; a.extra["uid"] = Cloud.uid ?: ""
        accounts[h] = a; cur = h; save(); Cloud.startSync(); done(null); m().onboarded = true; replace("home")
    }

    var pendingVerify by mutableStateOf<PendingVerify?>(null)

    var pendingSocial by mutableStateOf<Triple<String, String, String>?>(null)   // email, name, photo key

    fun socialLogin(email: String, name: String, photo: String = "") = scope.launch {
        toast("جارٍ تسجيل الدخول...")
        val e = email.trim().lowercase()
        val ex = Cloud.get("emailIndex/${Cloud.ekey(e)}")
        if (ex === Cloud.FAIL) { toast(Cloud.netErr()); return@launch }
        if (ex is String) {
            Cloud.takeUid(ex)
            val j = Cloud.myProfile()
            if (j != null) { adopt(j, e); Cloud.startSync(); m().onboarded = true; replace("home"); return@launch }
            Cloud.clearSession()
        }
        val key = if (photo.isNotEmpty()) Social.fetchPhoto(photo) ?: "" else ""
        pendingSocial = Triple(e, name, key); go("socialsetup")
    }

    fun socialFinish(name: String, handle: String, done: (String?) -> Unit) = scope.launch {
        val p = pendingSocial ?: run { done("انتهت الجلسة"); return@launch }
        val h = handle.trim().lowercase()
        if (!Regex("^[a-z0-9_.]{3,20}$").matches(h)) { done("اسم المستخدم: 3-20 حرف إنجليزي أو رقم أو _ أو ."); return@launch }
        if (Cloud.handleOwner(h).let { it != null }) { done("اسم المستخدم مستخدم"); return@launch }
        val err = Cloud.signUp(p.first, Cloud.rid() + Cloud.rid())
        if (err != null) { done(err); return@launch }
        if (!Cloud.createProfile(name.trim(), h, p.first)) { Cloud.clearSession(); done("تعذّر إنشاء الملف"); return@launch }
        val a = Acc(h, name.trim(), p.first, ""); a.avatar = p.third.ifEmpty { "none" }; a.extra["uid"] = Cloud.uid ?: ""
        accounts[h] = a; cur = h; save()
        if (p.third.isNotEmpty()) Cloud.saveProfile(a)
        pendingSocial = null; Cloud.startSync(); done(null); m().onboarded = true; replace("home")
    }

    fun onCloudEnabled() { PEOPLE.clear(); POSTS.clear(); accounts.remove("user_iraq"); cur = null; save() }

    fun logout() { cur = null; save(); if (Cloud.enabled) Cloud.clearSession(); replace("welcome") }

    // ---------- helpers ----------
    fun avatarOf(id: String): String = if (id == "me") m().avatar else person(id).av
    fun nameOf(id: String): String = if (id == "me") m().name else person(id).short

    fun changeHandle(raw: String, done: (String?) -> Unit) {
        val a = m(); val h = raw.trim().lowercase().removePrefix("@")
        if (h == a.handle) { done(null); return }
        if (!Regex("^[a-z0-9_.]{3,20}$").matches(h)) { done("اسم المستخدم: 3–20 حرف إنكليزي أو رقم أو _ أو ."); return }
        if (accounts.containsKey(h) || PEOPLE.any { it.handle == h && it.id != "me" }) { done("اسم المستخدم مستخدم"); return }
        val old = a.handle
        if (!Cloud.enabled) { accounts.remove(old); a.handle = h; accounts[h] = a; cur = h; save(); done(null); return }
        scope.launch {
            val own = Cloud.handleOwner(h)
            if (own != null && own != Cloud.FAIL && own != Cloud.uid) { done("اسم المستخدم مستخدم"); return@launch }
            val id = Cloud.uid ?: run { done("سجّل الدخول أولاً"); return@launch }
            val ok = Cloud.put("handles/$h", id) && Cloud.patch("users/$id", org.json.JSONObject().put("handle", h))
            if (!ok) { done("تعذّر تغيير الاسم، جرّب مرة ثانية"); return@launch }
            Cloud.del("handles/$old")
            accounts.remove(old); a.handle = h; accounts[h] = a; cur = h; save(); done(null)
        }
    }
    fun handleOf(id: String): String = if (id == "me") m().handle else person(id).handle
    fun postById(id: String): Post? = m().posts.firstOrNull { it.id == id } ?: POSTS.firstOrNull { it.id == id }
    fun allPosts(): List<Post> = m().posts.toList() + POSTS
    fun toggleFollow(id: String) { val a = m(); if (a.follows[id] == true) a.follows.remove(id) else a.follows[id] = true; save(); if (Cloud.enabled) Cloud.follow(id, a.follows[id] == true) }
    fun toggleLike(p: Post) { val a = m(); if (a.likes[p.id] == true) a.likes.remove(p.id) else a.likes[p.id] = true; save(); if (Cloud.enabled) Cloud.like(p.id, a.likes[p.id] == true, p.user) }
    fun toggleSave(p: Post) { val a = m(); if (a.saves[p.id] == true) a.saves.remove(p.id) else a.saves[p.id] = true; save(); toast(if (a.saves[p.id] == true) "تم الحفظ" else "أُزيل من المحفوظات"); if (Cloud.enabled) Cloud.save(p.id, a.saves[p.id] == true) }
    private val BAD = listOf("حقير", "قذر", "كلب", "حمار", "غبي", "تافه", "زبالة", "اخرس", "خرا", "عرص", "شرموط", "قحبة", "fuck", "shit", "bitch", "idiot", "stupid")
    fun isAbusive(t: String): Boolean { val x = t.lowercase(); return BAD.any { x.contains(it) } }
    fun commentsOf(p: Post): List<Cmt> {
        val s = m().settings
        if (p.user == "me" && !s.on("commentsOn")) return emptyList()
        val all = p.cm + (m().cmts[p.id] ?: emptyList())
        return if (s.on("hideWords") || s.on("commentFilter")) all.filter { it.user == "me" || !isAbusive(it.text) } else all
    }
    /** هل يُسمح بإشعار من هذا النوع (حسب إعدادات الإشعارات ووضع الهدوء) */
    private var usageMin = 0
    private var usageJob: kotlinx.coroutines.Job? = null
    /** تذكيرات إدارة الوقت: تعدّ دقائق الاستخدام وهو بالواجهة */
    fun startUsageTimer() {
        if (usageJob?.isActive == true) return
        usageJob = scope.launch {
            while (true) {
                kotlinx.coroutines.delay(60_000); if (!fg) continue
                usageMin++
                val s = m().settings
                val hit = (usageMin == 30 && s.on("limit30", false)) || (usageMin == 60 && s.on("limit60", false)) || (usageMin == 120 && s.on("limit120", false))
                if (hit) toast("استخدمت جسور ${usageMin} دقيقة اليوم ⏱️")
                else if (s.on("breakRemind", false) && usageMin % 45 == 0) toast("خذ استراحة قصيرة ☕")
            }
        }
    }
    fun notifAllowed(kind: String): Boolean {
        val s = m().settings
        if (s.on("quietMode", false)) { val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY); if (h >= 22 || h < 7) return false }
        return when (kind) { "like" -> s.on("nLikes"); "comment" -> s.on("nCmts"); "follow" -> s.on("nFol"); "story" -> s.on("nStory"); "msg" -> s.on("nMsgs"); else -> true }
    }

    // ---------- chat ----------
    private val HIST: Map<String, List<List<Any>>> = mapOf(
        "ahmed" to listOf(listOf(0, "هلا كرار، شلونك؟", 1500), listOf(1, "هلا أحمد، تمام الحمد لله 🙏 وانت؟", 1495), listOf(0, "شفت صورة شارع المتنبي؟ تحفة 🔥", 1490), listOf(1, "شكراً! صورتها الصبح بدري 📸", 1486), listOf(0, "أهلاً كرار، تم إرسال الصور...", 300), listOf("call", "in", "voice", 0, 120)),
        "noor" to listOf(listOf(1, "شكراً على التعليق الحلو 🌷", 900), listOf(0, "شكراً جزيلاً على المساعدة!", 640), listOf("call", "out", "voice", 184, 600)),
        "mustafa" to listOf(listOf(0, "الصورة الأخيرة ممتازة جداً 🔥", 420), listOf(1, "تسلم! إن شاء الله نطلع تصوير نهاية الأسبوع", 400)),
        "sara" to listOf(listOf(0, "أرسل لك منشوراً", 230), listOf(1, "وصل، شكراً سارة 🌸", 220), listOf("call", "in", "video", 312, 200)),
        "mohammed" to listOf(listOf(1, "نلتقي غداً إن شاء الله", 1700), listOf(0, "تمام، شكراً لك", 1690)),
        "ali" to listOf(listOf(0, "تلتقي غداً إن شاء الله", 2900), listOf(1, "أكيد، موعدنا الساعة ٥", 2880)),
    )

    fun uid() = UUID.randomUUID().toString().take(8)

    /** وضع المعاينة: يفتح شاشة محادثة بدون حساب (للقطات الشاشة في CI) */
    fun demoChat(route: String = "chat", arg: String = "ahmed") {
        PEOPLE.clear(); PEOPLE.addAll(DEMO_PEOPLE)
        val a = Acc("demo", "Demo", "demo@x.y", ""); lastMe = a
        val now = System.currentTimeMillis()
        a.chats["ahmed"] = mutableStateListOf(Msg("d1", false, "تمام، دزيتلك الملف", now - 3 * 60000L, 2), Msg("d2", true, "شكراً حبيبي، وصل", now - 60000L, 2))
        a.meta["ahmed"] = Meta()
        pendingVerify = PendingVerify("signup", "name@example.com", "Demo", "demo", "pw")
        stack.clear(); stack.add(Route(route, arg, ""))
    }

    /** معاينة فقط: يضيف ريلز فيديو محلي للاختبار في CI */
    fun demoReel(path: String) {
        m().posts.add(0, Post("demo_reel", "ahmed", "v:$path", "ريلز تجريبي للمعاينة #جسور", "", 1240, "الآن", "ريلز", 5000, 0.56f))
    }

    fun conv(id: String): SnapshotStateList<Msg> {
        val a = m()
        val ex = a.chats[id]
        if (ex != null && ex.isNotEmpty()) { a.meta.getOrPut(id) { Meta() }; return ex }
        if (Cloud.enabled) { val e = mutableStateListOf<Msg>(); a.chats[id] = e; a.meta.getOrPut(id) { Meta() }; return e }
        val now = System.currentTimeMillis()
        val h = HIST[id] ?: listOf(listOf(0, "هلا بيك، شلونك؟", 600), listOf(1, "هلا، تمام الحمد لله", 590))
        val l = mutableStateListOf<Msg>()
        h.forEach { x ->
            if (x[0] == "call") l.add(Msg(uid(), x[1] == "out", ts = now - (x[4] as Int) * 60000L, callKind = x[2] as String, callDur = x[3] as Int))
            else l.add(Msg(uid(), x[0] == 1, x[1] as String, now - (x[2] as Int) * 60000L, 2))
        }
        a.chats[id] = l
        a.meta[id] = Meta().also { it.unread = if (id == "ahmed") 2 else if (id == "mustafa") 1 else 0 }
        save()
        return l
    }
    fun meta(id: String): Meta = m().meta.getOrPut(id) { Meta() }

    private val REPLIES = listOf("تمام 👍", "شكراً لك!", "ما شاء الله", "إن شاء الله", "هههه حلو 😂", "أكيد 🙌", "ابعثلي الصورة", "وين الصورة؟ 📸", "الله يسلمك ❤️", "ماشي، نحكي بعدين")

    fun send(id: String, text: String, img: String = "", replyTo: String = "", fwd: Boolean = false, online: Boolean = true) {
        val c = conv(id)
        val m = Msg(uid(), true, text, System.currentTimeMillis(), if (online) 0 else 3, img, replyTo, fwd)
        c.add(m); save(); chatTick++
        if (Cloud.enabled) Cloud.sendMessage(id, m) else if (online) deliver(id, m)
    }

    fun deliver(id: String, m: Msg) {
        scope.launch {
            delay(500); if (m.status != 3) m.status = 1
            delay(800); m.status = 2; typing[id] = true
            delay(1700); typing[id] = false
            val c = conv(id)
            c.add(Msg(uid(), false, REPLIES.random(), System.currentTimeMillis(), 2))
            val mt = meta(id)
            if (Store.curChat != id) { mt.unread++; if (!mt.muted) toast("رسالة جديدة من ${person(id).first}") }
            save(); chatTick++
        }
    }

    fun startCall(id: String, video: Boolean) {
        if (call != null) { go("call"); return }
        call = CallState(id, video, "ring"); go("call")
    }
    fun endCall() {
        val c = call ?: return
        Rtc.stop()
        if (Cloud.enabled) Cloud.setCallState(if (c.incoming) (Cloud.uid ?: "") else c.id, if (c.state == "in") "declined" else "ended")
        val dur = if (c.state == "on") c.sec else 0
        conv(c.id).add(Msg(uid(), !c.incoming, "", System.currentTimeMillis(), 2, callKind = if (c.video) "video" else "voice", callDur = dur))
        call = null; save(); chatTick++
    }

    fun lastMsg(id: String): Msg? = conv(id).lastOrNull()
    fun preview(m: Msg?): String = when {
        m == null -> ""
        m.deleted -> "🚫 تم حذف الرسالة"
        m.isCall -> if (m.callDur > 0) "📞 مكالمة ${if (m.callKind == "video") "فيديو" else "صوتية"} • ${mmss(m.callDur)}" else if (m.me) "📞 لم يتم الرد" else "📞 مكالمة فائتة"
        m.img.isNotEmpty() && m.text.isEmpty() -> if (m.img.contains("|")) "📷 ${m.img.split("|").size} وسائط" else if (m.img.startsWith("v:")) "🎥 فيديو" else "📷 صورة"
        else -> m.text
    }
}

fun mmss(s: Int) = "%02d:%02d".format(s / 60, s % 60)

// ---------- image saving ----------
fun saveUriImage(uri: android.net.Uri, max: Int = 2048): String? = try {
    val ctx = Store.ctx
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
    var ss = 1
    while (bounds.outWidth / ss > max * 2) ss *= 2
    val bmp = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss }) }
    bmp?.let { saveBitmapImage(it, max) }
} catch (_: Throwable) { null }

fun saveBitmapImage(b: android.graphics.Bitmap, max: Int = 2048): String? = try {
    val sc = minOf(1f, max.toFloat() / maxOf(b.width, b.height))
    val out = if (sc < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * sc).toInt(), (b.height * sc).toInt(), true) else b
    val f = java.io.File(Store.ctx.filesDir, "img_${System.currentTimeMillis()}.jpg")
    f.outputStream().use { out.compress(android.graphics.Bitmap.CompressFormat.JPEG, 93, it) }
    "f:" + f.absolutePath
} catch (_: Throwable) { null }

fun saveUriMedia(uri: android.net.Uri): String? = try {
    val ctx = Store.ctx
    val mime = ctx.contentResolver.getType(uri) ?: ""
    if (mime.startsWith("video")) {
        val f = java.io.File(ctx.filesDir, "vid_${System.nanoTime()}.mp4")
        ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        "v:" + f.absolutePath
    } else saveUriImage(uri)
} catch (_: Throwable) { null }
