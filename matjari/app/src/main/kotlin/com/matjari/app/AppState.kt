package com.matjari.app

import android.content.Context
import androidx.compose.runtime.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppState(val ctx: Context) {
    val cfg = AuthConfig(ctx)
    val store = SessionStore(ctx)
    private val settings = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var screen by mutableStateOf("welcome")
    val stack = mutableListOf<String>()
    var user by mutableStateOf<User?>(null)
    private var repo: Repo? = null

    val myAds = mutableStateListOf<Product>()
    val cart = mutableStateListOf<CartLine>()
    val orders = mutableStateListOf<Order>()
    val favs = mutableStateListOf<String>()
    val ledger = mutableStateListOf<Entry>()
    var balance by mutableIntStateOf(0)
    var adsToday by mutableIntStateOf(0)
    var totalViews by mutableIntStateOf(0)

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
    var watchIdx by mutableIntStateOf(0)
    var authMode by mutableStateOf("login")
    var busy by mutableStateOf(false)
    var error by mutableStateOf("")
    var lastOrder by mutableStateOf("")
    var editImages by mutableStateOf(false)

    var themeIdx by mutableIntStateOf(settings.getInt("theme", 0).coerceIn(0, PALS.lastIndex))
    init { C.pal = PALS[themeIdx] }
    fun setTheme(i: Int) { themeIdx = i; C.pal = PALS[i]; settings.edit().putInt("theme", i).apply() }

    val all: List<Product> get() = myAds.toList() + CATALOG
    fun product(id: String) = all.firstOrNull { it.id == id } ?: CATALOG[0]
    val isAdmin get() = user?.username?.lowercase() == cfg.adminUsername && cfg.adminUsername.isNotEmpty()
    val total get() = cart.sumOf { it.price * it.qty }
    private fun today() = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    fun go(s: String) { if (s != screen) { stack.add(screen); screen = s } }
    fun reset(s: String) { stack.clear(); screen = s }
    fun back(): Boolean { if (stack.isEmpty()) return false; screen = stack.removeAt(stack.lastIndex); return true }

    fun login(u: User) {
        user = u; store.save(u)
        val r = Repo(ctx, u.uid); repo = r
        myAds.clear(); myAds.addAll(r.ads()); orders.clear(); orders.addAll(r.orders())
        favs.clear(); favs.addAll(r.favs()); ledger.clear(); ledger.addAll(r.ledger())
        balance = r.balance; totalViews = r.totalViews
        if (r.adsDay != today()) { r.adsDay = today(); r.adsCount = 0 }
        adsToday = r.adsCount; cart.clear()
    }

    fun updateUser(u: User) { user = u; store.save(u) }

    fun logout() { store.clear(); user = null; repo = null; cart.clear(); orders.clear(); myAds.clear(); reset("welcome") }

    fun toggleFav(id: String) { if (id in favs) favs.remove(id) else favs.add(id); repo?.saveFavs(favs.toSet()) }

    fun addToCart(p: Product, period: Pair<String, Int>, q: Int) {
        val i = cart.indexOfFirst { it.pid == p.id && it.period == period.first }
        if (i >= 0) cart[i] = cart[i].copy(qty = cart[i].qty + q) else cart.add(CartLine(p.id, p.logo, p.name, period.first, period.second, q))
    }

    /** يُرجع رسالة خطأ أو null عند النجاح */
    fun checkout(): String? {
        if (cart.isEmpty()) return "السلة فارغة"
        if (phone.filter(Char::isDigit).length < 8) return "أدخل رقم تواصل صحيح"
        val t = total
        if (method == 0 && balance < t) return "رصيدك ${money(balance)} فقط، اربح المزيد من الإعلانات أو اختر طريقة دفع أخرى"
        val now = System.currentTimeMillis()
        val status = if (method == 0) "قيد التنفيذ" else "بانتظار الدفع"
        var last = ""
        cart.forEach { c ->
            last = "#ORD-" + (10000 + (Math.random() * 89999).toInt())
            orders.add(0, Order(last, c.logo, c.name, c.period, c.qty, c.price * c.qty, status, 1, now))
        }
        if (method == 0) { balance -= t; ledger.add(Entry("buy", -t, now, "شراء من المتجر")) }
        cart.clear(); lastOrder = last; persist(); return null
    }

    fun cancelOrder(o: Order) {
        val i = orders.indexOf(o); if (i < 0 || o.status != "بانتظار الدفع") return
        orders[i] = o.copy(status = "ملغي", kind = 0); persist()
    }

    fun publish(): String? {
        val price = pPrice.toIntOrNull() ?: return "أدخل سعراً صحيحاً"
        if (pTitle.trim().length < 3) return "أدخل عنواناً للإعلان"
        val u = user ?: return "سجّل الدخول أولاً"
        val cats = listOf("حسابات", "باقات", "منتجات", "ألعاب", "منتجات")
        val now = System.currentTimeMillis()
        myAds.add(0, Product("my_$now", "c:" + pTitle.trim().take(1), pTitle.trim(), cats[otype], pDesc.trim().take(40).ifEmpty { "إعلان جديد" }, "جديد", u.name, listOf(pDesc.trim().ifEmpty { pTitle.trim() }), listOf("نسخة واحدة" to price), true, pDesc.trim(), pImg, now))
        pTitle = ""; pDesc = ""; pPrice = ""; pImg = ""; persist(); return null
    }

    fun canWatch() = adsToday < DAILY_LIMIT

    fun creditAd() {
        val now = System.currentTimeMillis()
        balance += USER_SHARE; adsToday++; totalViews++
        ledger.add(Entry("ad", USER_SHARE, now, "مشاهدة إعلان"))
        persist()
    }

    fun withdraw(): String? {
        if (balance < MIN_WITHDRAW) return "الحد الأدنى للسحب ${money(MIN_WITHDRAW)}"
        ledger.add(Entry("withdraw", -balance, System.currentTimeMillis(), "طلب سحب قيد المراجعة")); balance = 0; persist(); return null
    }

    fun persist() {
        val r = repo ?: return
        r.saveAds(myAds.toList()); r.saveOrders(orders.toList()); r.saveLedger(ledger.toList())
        r.balance = balance; r.adsCount = adsToday; r.adsDay = today(); r.totalViews = totalViews
    }

    /** وضع المعاينة: يُفعَّل فقط عبر intent extra للتقاط الصور */
    fun seedDemo(screenName: String, theme: Int) {
        setTheme(theme)
        login(User("demo", "rayan", "ريان", "", "", "", "", "", "local"))
        balance = 1275; adsToday = 7; totalViews = 17
        val t = System.currentTimeMillis()
        ledger.clear(); ledger.addAll(listOf(Entry("ad", 75, t - 9000000, "مشاهدة إعلان"), Entry("ad", 75, t - 5000000, "مشاهدة إعلان"), Entry("buy", -10000, t - 3000000, "شراء من المتجر"), Entry("ad", 75, t - 1000000, "مشاهدة إعلان")))
        orders.clear(); orders.addAll(listOf(Order("#ORD-78432", "netflix", "حساب Netflix مشترك", "شهر", 1, 10000, "قيد التنفيذ", 1, t), Order("#ORD-78410", "gpt", "اشتراك ChatGPT Plus", "شهر", 1, 45000, "مكتمل", 3, t - 86400000), Order("#ORD-78377", "win", "تفعيل ويندوز 11", "نسخة واحدة", 1, 8000, "بانتظار الدفع", 1, t - 172800000)))
        cart.clear(); cart.add(CartLine("netflix", "netflix", "حساب Netflix مشترك", "شهر", 10000, 1)); cart.add(CartLine("gpt", "gpt", "اشتراك ChatGPT Plus", "شهر", 45000, 1))
        favs.clear(); favs.add("netflix"); phone = "07701234567"
        reset(screenName)
    }
}
