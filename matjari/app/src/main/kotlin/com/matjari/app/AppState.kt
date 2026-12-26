package com.matjari.app

import android.content.Context
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class AppState(val ctx: Context) {
    val cfg = AuthConfig(ctx)
    val store = SessionStore(ctx)
    val prefs = ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    init { Db.init(ctx, cfg) }

    // ---- التنقل ----
    var screen by mutableStateOf("welcome")
    var arg by mutableStateOf("")
    private val stack = mutableListOf<Pair<String, String>>()
    val canBack get() = stack.isNotEmpty()
    fun go(s: String, a: String = "") { if (s != screen || a != arg) { stack.add(screen to arg); screen = s; arg = a } }
    fun reset(s: String, a: String = "") { stack.clear(); screen = s; arg = a }
    fun back(): Boolean { if (stack.isEmpty()) return false; val p = stack.removeAt(stack.lastIndex); screen = p.first; arg = p.second; return true }

    // ---- المستخدم ----
    var user by mutableStateOf<User?>(null)
    var role by mutableStateOf("user")
    var balance by mutableIntStateOf(0)
    var points by mutableIntStateOf(0)
    var cardId by mutableStateOf("")
    var cardExp by mutableStateOf("")
    var adsToday by mutableIntStateOf(0)
    var totalViews by mutableIntStateOf(0)
    var createdAt by mutableLongStateOf(0L)
    var lastDevice by mutableStateOf<JSONObject?>(null)
    var cardLocked by mutableStateOf(false)
    var hideCard by mutableStateOf(false)
    val isAdmin get() = role == "admin"

    // ---- بيانات ----
    var config by mutableStateOf(JSONObject(DEFAULT_CONFIG.toString()))
    val products = mutableStateListOf<Product>()
    var campaigns by mutableStateOf(listOf<Pair<String, JSONObject>>())
    var gifts by mutableStateOf(listOf<Pair<String, JSONObject>>())
    var broadcasts by mutableStateOf(listOf<Pair<String, JSONObject>>())
    var claims by mutableStateOf(setOf<String>())
    var inbox by mutableStateOf(listOf<Pair<String, JSONObject>>())
    var adminUid by mutableStateOf("")
    val cart = mutableStateListOf<CartLine>()
    val orders = mutableStateListOf<Order>()
    val favs = mutableStateListOf<String>()
    val ledger = mutableStateListOf<Entry>()
    val messages = mutableStateListOf<Pair<String, JSONObject>>()
    val reqStatus = mutableStateMapOf<String, String>()
    val reqInfo = mutableStateMapOf<String, JSONObject>()
    var receiver by mutableStateOf("")

    // ---- حالة الواجهة ----
    var sel by mutableStateOf("netflix")
    var dur by mutableIntStateOf(0)
    var qty by mutableIntStateOf(1)
    var method by mutableIntStateOf(0)
    var phone by mutableStateOf("")
    var cat by mutableStateOf("")
    var sort by mutableIntStateOf(0)
    var query by mutableStateOf("")
    var otab by mutableIntStateOf(0)
    var otype by mutableIntStateOf(0)
    var pTitle by mutableStateOf(""); var pDesc by mutableStateOf(""); var pPrice by mutableStateOf(""); var pImg by mutableStateOf("")
    var watchId by mutableStateOf("")
    var authMode by mutableStateOf("login")
    var busy by mutableStateOf(false)
    var error by mutableStateOf("")
    var lastOrder by mutableStateOf("")
    var editImages by mutableStateOf(false)
    var toast by mutableStateOf("")
    var flipCard by mutableStateOf(false)
    fun say(s: String) { toast = s; scope.launch { delay(2600); if (toast == s) toast = "" } }
    fun run(block: suspend () -> Unit) = scope.launch { try { block() } catch (e: Exception) { say(e.message ?: "خطأ") } }

    // ---- الإعدادات (تفضيلات حقيقية محفوظة) ----
    private var tick by mutableIntStateOf(0)
    fun pb(k: String, d: Boolean = true): Boolean { tick; return prefs.getBoolean(k, d) }
    fun setPb(k: String, v: Boolean) { prefs.edit().putBoolean(k, v).apply(); tick++ }
    fun pi(k: String, d: Int = 0): Int { tick; return prefs.getInt(k, d) }
    fun setPi(k: String, v: Int) { prefs.edit().putInt(k, v).apply(); tick++ }
    private val migGlass = run { if (!prefs.getBoolean("glass_v1", false)) prefs.edit().putInt("look_nav", 7).putInt("look_card", 9).putInt("look_btn", 6).putInt("look_bg", 6).putInt("look_head", 0).putInt("look_fam", 0).putInt("look_prod", 0).putInt("theme", IOS_DARK).putBoolean("glass_v1", true).apply() }
    private val migGlass2 = run { if (!prefs.getBoolean("glass_v2", false)) prefs.edit().putInt("look_prod", 1).putBoolean("glass_v2", true).apply() }
    var themeIdx by mutableIntStateOf(prefs.getInt("theme", 0).coerceIn(0, PALS2.lastIndex))
    init { C.pal = PALS2[themeIdx]; D.load(prefs) }
    fun setLook(k: String, v: Int) { D.set(k, v); prefs.edit().putInt("look_$k", v).apply() }
    fun setTheme(i0: Int) { val i = i0.coerceIn(0, PALS2.lastIndex); themeIdx = i; C.pal = PALS2[i]; prefs.edit().putInt("theme", i).apply() }
    val fontScale get() = listOf(0.88f, 1.0f, 1.12f, 1.26f)[pi("font", 1).coerceIn(0, 3)]

    // ---- الإعدادات العامة من لوحة المسؤول ----
    var remote by mutableStateOf(JSONObject())          // تعديلات عن بعد من المطوّر (remote.json)
    var updateAvail by mutableStateOf<JSONObject?>(null)
    var admCat by mutableStateOf("")
    private fun rc(k: String): JSONObject? = remote.optJSONObject("config")?.takeIf { it.has(k) }
    fun hasCfg(k: String) = rc(k) != null || config.has(k)
    fun ci(k: String): Int = rc(k)?.optInt(k) ?: config.optInt(k)
    fun cs(k: String): String = rc(k)?.optString(k) ?: config.optString(k)
    fun cb(k: String): Boolean = rc(k)?.optBoolean(k) ?: config.optBoolean(k)
    fun cbd(k: String, d: Boolean): Boolean = rc(k)?.optBoolean(k) ?: config.optBoolean(k, d)
    val usdRate get() = ci("usdRate").coerceAtLeast(1)
    fun today(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    val unread get() = inbox.sumOf { it.second.optInt("unread") }
    fun product(id: String) = products.firstOrNull { it.id == id } ?: products.firstOrNull()
        ?: Product("none", "c:؟", "—", "", "", "", "", "", listOf("—"), listOf("—" to 0))
    var couponCode by mutableStateOf(""); var couponPct by mutableIntStateOf(0); var couponId by mutableStateOf("")
    val subtotal get() = cart.sumOf { it.price * it.qty }
    val total get() = subtotal * (100 - couponPct) / 100
    fun applyCoupon(code: String, done: (String?) -> Unit) = run {
        val c = Db.list("coupons").firstOrNull { it.second.optString("code").equals(code.trim(), true) && it.second.optBoolean("active", true) }
        if (c == null) { done("كود الخصم غير صحيح"); return@run }
        val mx = c.second.optInt("maxUses"); if (mx > 0 && c.second.optInt("used") >= mx) { done("انتهى عدد استخدامات الكود"); return@run }
        couponPct = c.second.optInt("percent").coerceIn(0, 100); couponId = c.first; couponCode = code.trim(); done(null)
    }
    fun clearCoupon() { couponCode = ""; couponPct = 0; couponId = "" }
    val totalPts get() = cart.sumOf { it.pts * it.qty }
    fun pair(a: String, b: String) = listOf(a, b).sorted().joinToString("_")

    // ---- الدخول والخروج ----
    fun login(u: User) {
        receiver = prefs.getString("receiver", "") ?: ""
        user = u; store.save(u); Db.token = u.idToken
        Db.refresher = { val c = user; if (c == null || c.provider == "local") false else runCatching { val n = Auth.refresh(cfg, c); user = n; store.save(n); Db.token = n.idToken }.isSuccess }
        favs.clear(); favs.addAll(prefs.getStringSet("favs_" + u.uid, emptySet())!!)
        phone = prefs.getString("phone", "") ?: ""; method = pi("pay", 0)
        cart.clear()
        run { refreshAll(); if (!u.isNew && !isAdminUser(u)) Auth.logEvent("login", u.uid, u.name, u.username) }
    }
    private fun isAdminUser(u: User) = Auth.isAdminName(u.username)
    fun updateUser(u: User) { user = u; store.save(u) }
    fun logout() { store.clear(); user = null; Db.token = ""; role = "user"; balance = 0; points = 0; cart.clear(); orders.clear(); ledger.clear(); inbox = emptyList(); reset("welcome") }

    suspend fun loadProfile() {
        val u = user ?: return
        val o = Db.obj("users/${u.uid}") ?: return
        if (o.optBoolean("banned")) { say("تم إيقاف حسابك من قبل الإدارة"); logout(); return }
        balance = o.optInt("balance"); points = o.optInt("points"); cardId = o.optString("cardId"); cardExp = o.optString("cardExp")
        cardLocked = o.optBoolean("cardLocked"); role = o.optString("role", "user"); totalViews = o.optInt("totalViews"); createdAt = o.optLong("createdAt")
        adsToday = if (o.optString("adsDay") == today()) o.optInt("adsCount") else 0
        run { DeviceTrust.save(ctx, user ?: u, o.optInt("balance")) }
        val nu = u.copy(name = o.optString("name", u.name), email = o.optString("email"), avatar = o.optString("avatar"), cover = o.optString("cover"))
        if (nu != u) updateUser(nu)
    }

    suspend fun refreshAll() {
        val u = user ?: return
        runCatching { loadProfile() }
        runCatching { Db.obj("config")?.let { c -> val m = JSONObject(DEFAULT_CONFIG.toString()); c.keys().forEach { m.put(it, c.get(it)) }; config = m } }
        runCatching { val l = Db.list("products").map { it.second.toProduct(it.first) }.filter { it.active }.sortedByDescending { it.ts }; products.clear(); products.addAll(l) }
        runCatching { campaigns = Db.list("campaigns").filter { it.second.optBoolean("active", true) } }
        runCatching { gifts = Db.list("gifts").filter { it.second.optBoolean("active", true) } }
        runCatching { broadcasts = Db.list("broadcasts").filter { it.second.optBoolean("active", true) }.sortedByDescending { it.second.optLong("ts") } }
        runCatching { claims = Db.obj("claims/${u.uid}/${today()}")?.keys()?.asSequence()?.toSet() ?: emptySet() }
        runCatching { val l = Db.list("userOrders/${u.uid}").map { it.second.toOrder(it.first) }.sortedByDescending { it.ts }; orders.clear(); orders.addAll(l) }
        runCatching { val l = Db.list("ledger/${u.uid}").map { it.second.toEntry(it.first) }.sortedByDescending { it.ts }; ledger.clear(); ledger.addAll(l) }
        runCatching { inbox = Db.list("inbox/${u.uid}").sortedByDescending { it.second.optLong("ts") } }
        runCatching { adminUid = Db.str("meta/adminUid") ?: "" }
    }

    // ---- المفضلة والسلة ----
    fun toggleFav(id: String) { if (id in favs) favs.remove(id) else favs.add(id); prefs.edit().putStringSet("favs_" + user?.uid, favs.toSet()).apply() }
    fun addToCart(p: Product, period: Pair<String, Int>, q: Int) {
        val i = cart.indexOfFirst { it.pid == p.id && it.period == period.first }
        if (i >= 0) cart[i] = cart[i].copy(qty = cart[i].qty + q) else cart.add(CartLine(p.id, p.logo, p.name, period.first, period.second, p.opts.getOrNull(p.prices.indexOf(period))?.pts?.takeIf { it > 0 } ?: p.pts, q, p.sellerUid))
    }

    var boostIdx by mutableIntStateOf(0)
    var lastReceipt by mutableStateOf<JSONObject?>(null)
    /** خدمة رشق: السعر يُحسب حسب الكمية والرابط يُحفظ مع الطلب */
    fun addBoost(p: Product, o: Opt, qty: Int, link: String) {
        val price = (o.price.toLong() * qty / o.unit.coerceAtLeast(1)).coerceIn(1L, 2_000_000_000L).toInt()
        val pts = if (o.pts > 0) (o.pts.toLong() * qty / o.unit.coerceAtLeast(1)).coerceAtMost(2_000_000_000L).toInt() else 0
        cart.add(CartLine(p.id, p.logo, p.name, o.name + " × " + num(qty), price, pts, 1, p.sellerUid, link))
    }

    // ---- قفل البطاقة ----
    fun lockCard() = run { val u = user ?: return@run; Db.put("users/${u.uid}/cardLocked", true); cardLocked = true; flipCard = false; say("تم قفل البطاقة، لا يمكن إجراء أي عملية مالية") }
    fun unlockCard(activity: androidx.fragment.app.FragmentActivity) {
        val bm = androidx.biometric.BiometricManager.from(activity)
        val auth = if (android.os.Build.VERSION.SDK_INT >= 30) androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL else androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
        if (bm.canAuthenticate(auth) != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) { say("فعّل بصمة الإصبع أو الوجه أو قفل الشاشة في إعدادات الجهاز أولاً"); return }
        val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder().setTitle("فتح بطاقة المحفظة").setSubtitle("أكّد هويتك بالبصمة أو الوجه").setAllowedAuthenticators(auth).apply { if (android.os.Build.VERSION.SDK_INT < 30) setNegativeButtonText("إلغاء") }.build()
        androidx.biometric.BiometricPrompt(activity, androidx.core.content.ContextCompat.getMainExecutor(activity), object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(r: androidx.biometric.BiometricPrompt.AuthenticationResult) { this@AppState.run { val u = user ?: return@run; Db.put("users/${u.uid}/cardLocked", false); cardLocked = false; say("تم فتح البطاقة") } }
            override fun onAuthenticationError(code: Int, msg: CharSequence) { if (code != androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED && code != androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON) say(msg.toString()) }
        }).authenticate(info)
    }

    // ---- المحفظة ----
    suspend fun addLedger(uid: String, kind: String, amount: Int, unit: String, note: String) {
        Db.push("ledger/$uid", JSONObject().put("kind", kind).put("amount", amount).put("unit", unit).put("ts", System.currentTimeMillis()).put("note", note))
    }
    /** إضافة (أو خصم) من رصيد مستخدم مع تسجيل العملية */
    suspend fun credit(uid: String, amount: Int, unit: String, note: String) {
        Db.inc("users/$uid/" + if (unit == "pts") "points" else "balance", amount.toLong())
        addLedger(uid, if (amount >= 0) "in" else "out", amount, unit, note)
        if (uid == user?.uid) { loadProfile(); runCatching { val l = Db.list("ledger/$uid").map { it.second.toEntry(it.first) }.sortedByDescending { it.ts }; ledger.clear(); ledger.addAll(l) } }
    }

    fun submitFund(amount: Int, unit: String, stay: Boolean = false, via: String = "support", receipt: android.net.Uri? = null, done: (String?) -> Unit) = run {
        val me = user ?: return@run
        if (amount <= 0) { done("أدخل مبلغاً صحيحاً"); return@run }
        if (adminUid.isEmpty()) adminUid = Db.str("meta/adminUid") ?: ""
        if (adminUid.isEmpty()) { done("حساب المسؤول غير مفعّل بعد، حاول لاحقاً"); return@run }
        val iqd = if (unit == "usd") amount * usdRate else amount
        val id = Db.push("requests", JSONObject().put("uid", me.uid).put("username", me.username).put("name", me.name).put("type", "fund").put("amount", amount).put("unit", unit).put("iqd", iqd).put("via", via).put("status", "waiting").put("ts", System.currentTimeMillis()))
        sendMsg(adminUid, "المسؤول", (if (via == "masterkey") "شحن عبر الماستر كي — " else "شحن عبر الدعم — ") + "طلب إضافة رصيد: " + (if (unit == "usd") "$$amount" else money(amount)) + (if (unit == "usd") " (≈ ${money(iqd)})" else ""), id, notify = false)
        Auth.logEvent("fund", me.uid, me.name, me.username, "طلب شحن جديد", "${me.name} يطلب إضافة " + (if (unit == "usd") "$$amount" else money(amount)) + (if (via == "masterkey") " (ماستر كي)" else " (عبر الدعم)"))
        if (receipt != null) runCatching { val b64 = imageToBase64(ctx, receipt, 900, false); val mid = Db.newKey(); Db.put("media/$mid", JSONObject().put("t", "image").put("d", b64)); sendMsg(adminUid, "المسؤول", "وصل التحويل", mid = mid, mt = "image", notify = false) }
        done(null); if (!stay) go("chat", adminUid) else say("تم إرسال طلبك إلى المسؤول")
    }

    fun decideRequest(id: String, status: String) = run {
        val r = Db.obj("requests/$id") ?: return@run
        val old = r.optString("status")
        if (old == "approved") { say("تمت الموافقة مسبقاً"); return@run }
        Db.put("requests/$id/status", status); reqStatus[id] = status; reqInfo[id] = r.put("status", status)
        val uid = r.optString("uid"); val nm = r.optString("name", r.optString("username"))
        if (status == "approved" && r.optString("type") == "fund") credit(uid, r.optInt("iqd"), "iqd", "إضافة رصيد (موافقة المسؤول)")
        val msg = when (status) { "approved" -> "تمت الموافقة على طلبك وأُضيف ${money(r.optInt("iqd"))} إلى محفظتك"; "rejected" -> "تم رفض طلبك"; else -> "طلبك قيد الانتظار، سنراجعه قريباً" }
        sendMsg(uid, nm, msg)
        say(when (status) { "approved" -> "تمت الموافقة"; "rejected" -> "تم الرفض"; else -> "وُضع في الانتظار" })
    }

    fun transfer(cardNo: String, amount: Int, done: (String?) -> Unit) = run {
        val me = user ?: return@run
        if (!cb("allowTransfers") && !isAdmin) { done("التحويل متوقف حالياً من الإدارة"); return@run }
        val id = cardNo.filter(Char::isDigit)
        if (id.length != 16) { done("رقم البطاقة 16 رقماً"); return@run }
        if (amount <= 0) { done("أدخل مبلغاً صحيحاً"); return@run }
        val to = Db.str("cards/$id"); if (to == null) { done("رقم البطاقة غير موجود"); return@run }
        if (to == me.uid) { done("لا يمكن التحويل لنفسك"); return@run }
        loadProfile()
        if (cardLocked) { done("بطاقتك مقفلة، افتحها بالبصمة أولاً"); return@run }
        if (Db.obj("users/$to")?.optBoolean("cardLocked") == true) { done("بطاقة المستلم مقفلة، لا يمكن التحويل إليها"); return@run }
        if (balance < amount) { done("رصيدك ${money(balance)} لا يكفي"); return@run }
        val toName = Db.str("users/$to/name") ?: "مستخدم"
        credit(me.uid, -amount, "iqd", "تحويل إلى $toName")
        credit(to, amount, "iqd", "تحويل من ${me.name}")
        done(null)
    }

    // ---- الشراء ----
    fun checkout(done: (String?) -> Unit) = run {
        val me = user ?: return@run
        if (cart.isEmpty()) { done("السلة فارغة"); return@run }
        if (cb("maintenance") && !isAdmin) { done("المتجر في وضع الصيانة حالياً"); return@run }
        if (phone.filter(Char::isDigit).length < 8) { done("أدخل رقم تواصل صحيح"); return@run }
        if (receiver.trim().length < 2) { done("أدخل اسم المستلم"); return@run }
        loadProfile()
        if (cardLocked && method != 2) { done("بطاقتك مقفلة، افتحها بالبصمة أو اختر دفعاً خارجياً"); return@run }
        val t = total; val tp = totalPts
        if (method == 0 && balance < t) { done("رصيد محفظتك ${money(balance)} فقط. أضف رصيداً أو اختر طريقة أخرى"); return@run }
        if (method == 1) {
            if (cart.any { it.pts <= 0 }) { done("بعض المنتجات لا تدعم الشراء بالنقاط"); return@run }
            if (points < tp) { done("نقاطك $points فقط والمطلوب $tp"); return@run }
        }
        // فحص المخزون
        val fresh = cart.map { c -> c to Db.obj("products/${c.pid}") }
        fresh.forEach { (c, p) ->
            if (p == null) { done("المنتج «${c.name}» لم يعد متوفراً"); return@run }
            val pr = p.toProduct(c.pid)
            if (pr.stock in 0 until c.qty) { done(if (pr.stock == 0) "«${c.name}» نفدت كميته" else "المتوفر من «${c.name}» ${pr.stock} فقط"); return@run }
        }
        prefs.edit().putString("phone", phone).putString("receiver", receiver.trim()).putInt("pay", method).apply()
        val now = System.currentTimeMillis(); var last = ""
        var adminNote = ""
        fresh.forEach { (c, p) ->
            val pr = p!!.toProduct(c.pid)
            val key = Db.newKey(); last = "#ORD-" + (10000 + Random().nextInt(89999))
            var status = if (method == 2) ORDER_STATUS[0] else ORDER_STATUS[1]; var delivered = ""
            if (pr.delivery == "instant" && method != 2) {
                val lines = p.optString("items").lines().filter { it.isNotBlank() }
                delivered = lines.take(c.qty).joinToString("\n"); status = ORDER_STATUS[2]
                if (pr.file.isNotEmpty()) delivered = (if (delivered.isNotEmpty()) delivered + "\n" else "") + "FILE:" + pr.file
                Db.put("products/${c.pid}/items", lines.drop(c.qty).joinToString("\n"))
            } else if (pr.stock >= 0) Db.put("products/${c.pid}/stock", pr.stock - c.qty)
            if (pr.delivery == "admin") adminNote += "• ${c.name} × ${c.qty}\n"
            val o = JSONObject().put("uid", me.uid).put("userName", me.name).put("phone", phone).put("receiver", receiver.trim()).put("pid", c.pid).put("logo", c.logo).put("name", c.name).put("period", c.period).put("qty", c.qty)
                .put("total", c.price * c.qty * (100 - couponPct) / 100).put("pts", c.pts * c.qty).put("method", method).put("status", status).put("ts", now).put("code", last).put("delivery", pr.delivery).put("delivered", delivered).put("link", c.link)
            Db.put("orders/$key", o); Db.put("userOrders/${me.uid}/$key", o)
        }
        if (method == 0) credit(me.uid, -t, "iqd", "شراء من المتجر")
        if (method == 1) credit(me.uid, -tp, "pts", "شراء بالنقاط")
        if (adminNote.isNotEmpty()) { if (adminUid.isEmpty()) adminUid = Db.str("meta/adminUid") ?: ""; if (adminUid.isNotEmpty() && adminUid != me.uid) runCatching { sendMsg(adminUid, "المسؤول", "طلب استلام عبر المسؤول ($last)\nالمستلم: ${receiver.trim()}\n$adminNote".trim(), notify = false) } }
        Auth.logEvent("order", me.uid, me.name, me.username, "طلب جديد $last", "${me.name} طلب: " + cart.joinToString("، ") { it.name + " (" + it.period + ") ×" + it.qty } + " — " + (if (method == 1) "${num(tp)} نقطة" else money(t)))
        if (couponId.isNotEmpty()) Db.inc("coupons/$couponId/used", 1)
        lastReceipt = JSONObject().put("code", last).put("ts", now).put("total", t).put("pts", tp).put("method", method).put("receiver", receiver.trim()).put("name", me.name)
            .put("lines", org.json.JSONArray().also { a -> cart.forEach { c -> a.put(JSONObject().put("name", c.name).put("period", c.period).put("qty", c.qty).put("link", c.link)) } })
        clearCoupon(); cart.clear(); lastOrder = last; refreshAll(); done(null)
    }

    fun cancelOrder(o: Order) = run {
        if (o.status != ORDER_STATUS[0]) return@run
        Db.put("orders/${o.id}/status", ORDER_STATUS[3]); Db.put("userOrders/${o.uid}/${o.id}/status", ORDER_STATUS[3]); refreshAll()
    }
    fun setOrderStatus(o: Order, s: String) = run { Db.put("orders/${o.id}/status", s); Db.put("userOrders/${o.uid}/${o.id}/status", s); say("تم تحديث الطلب") }

    fun publish(): String? {
        val price = pPrice.toIntOrNull() ?: return "أدخل سعراً صحيحاً"
        if (pTitle.trim().length < 3) return "أدخل عنواناً للإعلان"
        val u = user ?: return "سجّل الدخول أولاً"
        if (!cb("allowUserAds") && !isAdmin) return "نشر إعلانات المستخدمين متوقف حالياً"
        val cats = listOf("حسابات", "باقات", "منتجات", "ألعاب", "منتجات")
        val o = JSONObject().put("logo", "c:" + pTitle.trim().take(1)).put("name", pTitle.trim()).put("cat", cats[otype]).put("sub", pDesc.trim().take(40).ifEmpty { "إعلان جديد" })
            .put("rating", "جديد").put("seller", u.name).put("sellerUid", u.uid).put("bullets", pDesc.trim().ifEmpty { pTitle.trim() }).put("prices", "نسخة واحدة|$price").put("img", pImg)
            .put("ts", System.currentTimeMillis()).put("official", false).put("active", true).put("pts", 0)
        pTitle = ""; pDesc = ""; pPrice = ""; pImg = ""
        run { Db.push("products", o); refreshAll() }
        return null
    }

    // ---- الإعلانات والهدايا ----
    fun canWatch() = adsToday < ci("dailyAdLimit")
    fun creditAd() = run {
        val me = user ?: return@run
        val gross = ci("adGross"); val adm = gross * ci("adminSharePct") / 100; val usr = gross - adm
        val day = today()
        val cnt = if (Db.str("users/${me.uid}/adsDay") == day) Db.int("users/${me.uid}/adsCount") else 0
        Db.patch("users/${me.uid}", JSONObject().put("adsDay", day).put("adsCount", cnt + 1))
        Db.inc("users/${me.uid}/totalViews", 1)
        Db.inc("meta/adminEarn", adm.toLong())
        Db.push("adViews", JSONObject().put("uid", me.uid).put("gross", gross).put("admin", adm).put("user", usr).put("ts", System.currentTimeMillis()))
        credit(me.uid, usr, "iqd", "مشاهدة إعلان")
    }
    /** هدية نقدية: يومية أو أسبوعية (المبالغ يحددها المسؤول، افتراضياً 10 و15) */
    fun claimCash(kind: String) = run {
        val me = user ?: return@run
        val weekly = kind == "weekly"; val key = if (weekly) "lastWeekly" else "lastDaily"
        val last = Db.obj("users/${me.uid}")?.optLong(key) ?: 0L
        val gap = if (weekly) 7L * 86400000 else 86400000L
        val now = System.currentTimeMillis()
        if (now - last < gap) { say(if (weekly) "استلمت هديتك الأسبوعية، عد لاحقاً" else "استلمت هديتك اليوم، عد غداً"); return@run }
        val amt = (if (weekly) (if (hasCfg("weeklyGift")) ci("weeklyGift") else 15) else (if (hasCfg("dailyGift")) ci("dailyGift") else 10))
        Db.put("users/${me.uid}/$key", now)
        credit(me.uid, amt, "iqd", if (weekly) "الهدية الأسبوعية" else "الهدية اليومية")
        loadProfile(); tick++; say("تم إضافة ${num(amt)} $CUR إلى محفظتك"); Notifier.show(ctx, now.toInt(), if (weekly) "تم حصولك على الهدية الأسبوعية" else "تم حصولك على الهدية اليومية", "أُضيف ${num(amt)} $CUR إلى رصيد محفظتك")
    }
    suspend fun cashReady(kind: String): Boolean {
        val me = user ?: return false
        val last = Db.obj("users/${me.uid}")?.optLong(if (kind == "weekly") "lastWeekly" else "lastDaily") ?: 0L
        return System.currentTimeMillis() - last >= (if (kind == "weekly") 7L * 86400000 else 86400000L)
    }
    /** إكمال حساب جوجل الجديد: الاسم واسم المستخدم والصورة */
    suspend fun finishGoogle(name: String, username: String, avatar: String) {
        val u = user ?: return
        if (!Auth.validUsername(username)) throw AuthException("اسم المستخدم 3-20 حرفاً إنجليزياً أو أرقاماً أو _ .")
        if (!username.equals(u.username, true)) {
            if (!Auth.usernameFree(username)) throw AuthException("اسم المستخدم مستخدم مسبقاً")
            Db.delete("usernames/${u.username.lowercase()}"); Db.put("usernames/${username.lowercase()}", u.uid)
        }
        Db.patch("users/${u.uid}", JSONObject().put("name", name.ifBlank { username }).put("username", username).put("avatar", avatar))
        updateUser(u.copy(name = name.ifBlank { username }, username = username, avatar = avatar, isNew = false))
    }
    fun claimGift(id: String, g: JSONObject) = run {
        val me = user ?: return@run
        if (id in claims) { say("استلمتها اليوم"); return@run }
        if (adsToday < g.optInt("adsRequired")) { say("شاهد ${g.optInt("adsRequired") - adsToday} إعلانات إضافية"); return@run }
        Db.put("claims/${me.uid}/${today()}/$id", true)
        credit(me.uid, g.optInt("points"), "pts", "هدية: " + g.optString("title"))
        claims = claims + id; say("تم استلام ${g.optInt("points")} نقطة"); Notifier.show(ctx, id.hashCode(), "تم حصولك على هدية: " + g.optString("title"), "أُضيف ${g.optInt("points")} نقطة إلى حسابك")
    }

    // ---- الرسائل ----
    suspend fun sendMsg(peer: String, peerName: String, text: String, req: String = "", mid: String = "", mt: String = "", notify: Boolean = true) {
        val me = user ?: return; val now = System.currentTimeMillis()
        if (peer != adminUid && !isAdmin && Db.obj("users/$peer")?.optBoolean("allowMsgs", true) == false) throw AuthException("هذا المستخدم أوقف استقبال الرسائل")
        if (notify && peer == adminUid && !isAdmin) Auth.logEvent("msg", me.uid, me.name, me.username, "رسالة جديدة من ${me.name}", text.ifEmpty { if (mt == "video") "أرسل فيديو" else "أرسل صورة" }.take(90))
        Db.push("chats/${pair(me.uid, peer)}", JSONObject().put("from", me.uid).put("text", text).put("ts", now).put("req", req).put("mid", mid).put("mt", mt))
        val prev = Db.int("inbox/$peer/${me.uid}/unread")
        Db.put("inbox/${me.uid}/$peer", JSONObject().put("name", peerName).put("last", text.ifEmpty { if (mt == "video") "فيديو" else "صورة" }.take(60)).put("ts", now).put("unread", 0))
        Db.put("inbox/$peer/${me.uid}", JSONObject().put("name", me.name).put("username", me.username).put("last", text.ifEmpty { if (mt == "video") "فيديو" else "صورة" }.take(60)).put("ts", now).put("unread", prev + 1))
    }
    fun sendMedia(peer: String, peerName: String, uri: android.net.Uri) = run {
        val video = (ctx.contentResolver.getType(uri) ?: "").startsWith("video")
        val b64 = if (video) withContext(Dispatchers.IO) {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw AuthException("تعذّر قراءة الفيديو")
            if (bytes.size > 3_000_000) throw AuthException("الفيديو كبير، الحد الأقصى 3 ميغابايت")
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        } else imageToBase64(ctx, uri, 900, false)
        val mid = Db.newKey(); val mt = if (video) "video" else "image"
        Db.put("media/$mid", JSONObject().put("t", mt).put("d", b64))
        sendMsg(peer, peerName, "", mid = mid, mt = mt); loadMessages(peer)
    }
    private var msgSig = ""
    suspend fun loadMessages(peer: String) {
        val me = user ?: return
        val l = Db.list("chats/${pair(me.uid, peer)}").sortedBy { it.second.optLong("ts") }
        val sig = l.joinToString { it.first + it.second.optString("text").hashCode() }
        if (l.size != messages.size || sig != msgSig) { msgSig = sig; messages.clear(); messages.addAll(l) }
        l.mapNotNull { it.second.optString("req").takeIf { r -> r.isNotEmpty() } }.distinct().forEach { r -> Db.obj("requests/$r")?.let { reqStatus[r] = it.optString("status"); reqInfo[r] = it } }
        if (Db.int("inbox/${me.uid}/$peer/unread") > 0) { Db.put("inbox/${me.uid}/$peer/unread", 0); runCatching { inbox = Db.list("inbox/${me.uid}").sortedByDescending { it.second.optLong("ts") } } }
    }

    // ---- الحساب ----
    fun saveProfile(name: String, email: String, avatar: String? = null, cover: String? = null) = run {
        val u = user ?: return@run
        val o = JSONObject().put("name", name).put("email", email)
        if (avatar != null) o.put("avatar", avatar); if (cover != null) o.put("cover", cover)
        Db.patch("users/${u.uid}", o)
        updateUser(u.copy(name = name, email = email, avatar = avatar ?: u.avatar, cover = cover ?: u.cover)); say("تم الحفظ")
    }
    /** طلب تحديث البطاقة: يُرسل للمسؤول مع السبب */
    fun requestCardUpdate(reason: String, details: String, done: () -> Unit) = run {
        val u = user ?: return@run
        Db.put("meta/cardreqs/" + Db.newKey(), JSONObject().put("uid", u.uid).put("name", u.name).put("username", u.username).put("card", cardId).put("reason", reason).put("details", details).put("status", "pending").put("ts", System.currentTimeMillis()))
        say("تم إرسال الطلب للمسؤول"); done()
    }
    /** يوافق المسؤول: تُصدَر بطاقة جديدة وتتحدّث مباشرة داخل التطبيق */
    fun approveCardUpdate(key: String, r: JSONObject) = run {
        val uid = r.optString("uid"); val old = r.optString("card")
        var card: String; var n = 0
        do { card = "9" + (1..15).map { java.security.SecureRandom().nextInt(10) }.joinToString("") } while (Db.str("cards/$card") != null && n++ < 20)
        Db.put("cards/$card", uid); Db.patch("users/$uid", JSONObject().put("cardId", card))
        if (old.isNotEmpty()) Db.delete("cards/$old")
        Db.patch("meta/cardreqs/$key", JSONObject().put("status", "approved").put("newCard", card))
        say("تم تحديث البطاقة"); loadCardReqs()
    }
    fun rejectCardUpdate(key: String) = run { Db.patch("meta/cardreqs/$key", JSONObject().put("status", "rejected")); say("تم الرفض"); loadCardReqs() }
    var cardReqs by mutableStateOf<List<Pair<String, JSONObject>>>(emptyList())
    fun loadCardReqs() = run { cardReqs = Db.list("meta/cardreqs").sortedByDescending { it.second.optLong("ts") } }
    fun deleteBroadcastLocal(id: String) { prefs.edit().putStringSet("dismissed", (prefs.getStringSet("dismissed", emptySet())!! + id)).apply(); tick++ }
    fun visibleBroadcast(): Pair<String, JSONObject>? {
        tick; if (!pb("showBroadcast")) return null
        val d = prefs.getStringSet("dismissed", emptySet())!!
        return broadcasts.firstOrNull { it.first !in d }
    }

    // ---- وضع المعاينة (لالتقاط الصور فقط) ----
    fun seedDemo(screenName: String, theme: Int, admin: Boolean, arg: String = "") = scope.launch {
        setTheme(theme)
        Auth.seedStore()
        val a = Auth.localAdmin()
        if (Db.list("products").isEmpty()) { DEMO_PRODUCTS.forEach { (id, o) -> Db.put("products/$id", o.put("ts", System.currentTimeMillis())) }; DEMO_CAMPAIGNS.forEachIndexed { i, o -> Db.put("campaigns/c$i", o) }; DEMO_GIFTS.forEachIndexed { i, o -> Db.put("gifts/g$i", o) } }
        val d = Auth.ensureProfile(User("local_rayan", "rayan", "ريان", "", "", "", "", "", "local"))
        if (Db.get("meta/demo") == null) {
            val now = System.currentTimeMillis(); val ms = Calendar.getInstance().also { it.set(Calendar.DAY_OF_MONTH, 1); it.set(Calendar.HOUR_OF_DAY, 0) }.timeInMillis
            val mid = ms + (now - ms) / 2
            val others = listOf("sara" to "سارة", "ali" to "علي", "mustafa" to "مصطفى", "zainab" to "زينب")
            others.forEachIndexed { i, (un, nm) -> Auth.ensureProfile(User("local_$un", un, nm, "", "", "", "", "", "local")); Db.put("users/local_$un/balance", 5000 * (i + 1)); Db.put("users/local_$un/points", 40 * i) }
            Db.put("users/${d.uid}/balance", 112500); Db.put("users/${d.uid}/points", 340); Db.put("users/${d.uid}/adsDay", today()); Db.put("users/${d.uid}/adsCount", 7); Db.put("users/${d.uid}/totalViews", 41)
            suspend fun e(k: String, kind: String, amt: Int, unit: String, ts: Long, note: String) = Db.put("ledger/${d.uid}/$k", JSONObject().put("kind", kind).put("amount", amt).put("unit", unit).put("ts", ts).put("note", note))
            e("l1", "in", 150000, "iqd", mid, "إضافة رصيد (موافقة المسؤول)"); e("l2", "out", -45000, "iqd", mid + 3600000, "شراء من المتجر"); e("l3", "in", 75, "iqd", now - 7200000, "مشاهدة إعلان")
            e("l4", "out", -10000, "iqd", now - 3600000, "شراء من المتجر"); e("l5", "in", 25, "pts", now - 5400000, "هدية: هدية المتابع"); e("l6", "in", 75, "iqd", now - 1800000, "مشاهدة إعلان")
            e("l7", "out", -8000, "iqd", now - 900000, "تحويل إلى سارة"); e("l8", "in", 2500, "iqd", mid + 7200000, "تحويل من علي")
            suspend fun o(k: String, logo: String, nm: String, per: String, t: Int, st: String, m: Int, ts: Long, uid: String = d.uid, un: String = "ريان") { val j = JSONObject().put("uid", uid).put("userName", un).put("logo", logo).put("name", nm).put("period", per).put("qty", 1).put("total", t).put("pts", 0).put("method", m).put("status", st).put("ts", ts).put("code", "#ORD-" + (78000 + k.hashCode() % 900).toString().takeLast(5)); Db.put("orders/$k", j); Db.put("userOrders/$uid/$k", j) }
            o("o1", "netflix", "حساب Netflix مشترك", "شهر", 10000, ORDER_STATUS[2], 0, now - 3600000); Db.patch("orders/o1", JSONObject().put("pid", "netflix").put("receiver", "ريان أحمد").put("delivery", "instant").put("delivered", "user1@mail.com : pass-123")); Db.patch("userOrders/${d.uid}/o1", JSONObject().put("pid", "netflix").put("receiver", "ريان أحمد").put("delivery", "instant").put("delivered", "user1@mail.com : pass-123")); o("o2", "gpt", "اشتراك ChatGPT Plus", "شهر", 45000, ORDER_STATUS[2], 0, now - 86400000)
            o("o3", "win", "تفعيل ويندوز 11", "نسخة واحدة", 8000, ORDER_STATUS[0], 2, now - 172800000); o("o4", "canva", "اشتراك Canva Pro", "نسخة واحدة", 20000, ORDER_STATUS[1], 0, now - 7200000, "local_sara", "سارة"); Db.patch("orders/o4", JSONObject().put("pid", "canva").put("receiver", "سارة محمد").put("delivery", "manual"))
            o("o5", "pubg", "حساب ببجي مستوى عالي", "نسخة واحدة", 25000, ORDER_STATUS[0], 2, now - 1800000, "local_ali", "علي")
            suspend fun r(k: String, uid: String, un: String, nm: String, amt: Int, unit: String, st: String, ts: Long) {
                Db.put("requests/$k", JSONObject().put("uid", uid).put("username", un).put("name", nm).put("type", "fund").put("amount", amt).put("unit", unit).put("iqd", if (unit == "usd") amt * 1500 else amt).put("status", st).put("ts", ts))
                val txt = "طلب إضافة رصيد: " + (if (unit == "usd") "$$amt" else money(amt))
                Db.push("chats/${pair(uid, a.uid)}", JSONObject().put("from", uid).put("text", txt).put("ts", ts).put("req", k))
                Db.put("inbox/${a.uid}/$uid", JSONObject().put("name", nm).put("username", un).put("last", txt).put("ts", ts).put("unread", if (st == "waiting") 1 else 0))
                Db.put("inbox/$uid/${a.uid}", JSONObject().put("name", "المسؤول").put("last", txt).put("ts", ts).put("unread", 0))
            }
            r("q1", d.uid, "rayan", "ريان", 50, "usd", "waiting", now - 600000); r("q2", "local_sara", "sara", "سارة", 75000, "iqd", "waiting", now - 1500000)
            r("q3", "local_ali", "ali", "علي", 25, "usd", "approved", now - 86400000); r("q4", "local_mustafa", "mustafa", "مصطفى", 30000, "iqd", "rejected", now - 90000000)
            Db.put("chats/${pair(d.uid, a.uid)}/z1", JSONObject().put("from", a.uid).put("text", "أهلاً ريان، استلمنا طلبك وسنراجعه خلال دقائق").put("ts", now - 300000).put("req", ""))
            fun bmp(w: Int, h: Int, c1: Int, c2: Int, label: String): String {
                val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(b)
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); p.shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, android.graphics.Shader.TileMode.CLAMP); cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
                p.shader = null; p.color = 0x33FFFFFF; cv.drawCircle(w * .8f, h * .2f, h * .35f, p); cv.drawCircle(w * .15f, h * .85f, h * .3f, p)
                p.color = android.graphics.Color.WHITE; p.textSize = h * .16f; p.isFakeBoldText = true; p.textAlign = android.graphics.Paint.Align.CENTER; cv.drawText(label, w / 2f, h * .55f, p)
                val o = java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, o); return android.util.Base64.encodeToString(o.toByteArray(), android.util.Base64.NO_WRAP)
            }
            Db.put("broadcasts/b1", JSONObject().put("title", "عرض اليوم: خصم 20% على الاشتراكات").put("text", "العرض ساري حتى نهاية الأسبوع، اطلب الآن من المتجر.").put("img", bmp(720, 1280, 0xFF3A1FA8.toInt(), 0xFFE11D74.toInt(), "SALE")).put("active", true).put("ts", now))
            Db.put("products/netflix/img", bmp(480, 360, 0xFFB91C1C.toInt(), 0xFF111827.toInt(), "NETFLIX")); Db.put("products/netflix/delivery", "instant"); Db.put("products/netflix/items", "user1@mail.com : pass-123\nuser2@mail.com : pass-456\nuser3@mail.com : pass-789")
            Db.put("products/canva/img", bmp(480, 360, 0xFF06B6D4.toInt(), 0xFF7C3AED.toInt(), "CANVA PRO")); Db.put("products/canva/delivery", "manual"); Db.put("products/canva/stock", "5")
            Db.put("products/gpt/img", bmp(480, 360, 0xFF10B981.toInt(), 0xFF065F46.toInt(), "ChatGPT")); Db.put("products/gpt/delivery", "admin")
            Db.put("media/m1", JSONObject().put("t", "image").put("d", bmp(640, 480, 0xFF0EA5E9.toInt(), 0xFF6D28D9.toInt(), "Transfer receipt")))
            Db.put("chats/${pair(d.uid, a.uid)}/z2", JSONObject().put("from", d.uid).put("text", "").put("ts", now - 200000).put("req", "").put("mid", "m1").put("mt", "image"))
            Db.put("chats/${pair(d.uid, a.uid)}/z3", JSONObject().put("from", d.uid).put("text", "هذا وصل التحويل").put("ts", now - 190000).put("req", ""))
            Db.put("meta/adminEarn", 18750)
            for (i in 1..12) Db.put("adViews/v$i", JSONObject().put("uid", d.uid).put("gross", 100).put("admin", 25).put("user", 75).put("ts", now - i * 100000L))
            Db.put("meta/demo", true)
        }
        login(if (admin) a else d)
        if (screenName == "home" && arg == "ad") prefs.edit().remove("dismissed").apply() else prefs.edit().putStringSet("dismissed", setOf("b1")).apply(); tick++
        refreshAll()
        flipCard = arg == "flip"
        if (screenName == "checkout" || screenName == "cart") { products.firstOrNull()?.let { pr -> val o = pr.opts.firstOrNull(); cart.clear(); cart.add(CartLine(pr.id, pr.logo, pr.name, o?.name ?: "نسخة واحدة", o?.price ?: pr.from, 0, 2)) } }
        reset(screenName, if (arg == "flip" || arg == "ad") "" else arg)
    }
}
