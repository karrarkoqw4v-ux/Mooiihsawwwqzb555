package com.matjari.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

const val CUR = "د.ع"
fun money(n: Int): String = NumberFormat.getInstance(Locale.US).format(n) + " " + CUR

/** نظام أرباح الإعلانات */
const val GROSS_PER_VIEW = 100      // إيراد المشاهدة الواحدة (د.ع)
const val ADMIN_SHARE_PCT = 25      // حصة مسؤول التطبيق (الربع)
const val USER_SHARE = GROSS_PER_VIEW * (100 - ADMIN_SHARE_PCT) / 100
const val ADMIN_SHARE = GROSS_PER_VIEW - USER_SHARE
const val DAILY_LIMIT = 20
const val MIN_WITHDRAW = 5000

val CATS = listOf("حسابات" to "user", "ألعاب" to "game", "برامج" to "grid", "باقات" to "layers", "منتجات" to "cube")

data class Product(
    val id: String, val logo: String, val name: String, val cat: String, val sub: String, val rating: String,
    val seller: String, val bullets: List<String>, val prices: List<Pair<String, Int>>, val mine: Boolean = false,
    val desc: String = "", val img: String = "", val ts: Long = 0,
) { val from get() = prices.minOf { it.second } }

data class CartLine(val pid: String, val logo: String, val name: String, val period: String, val price: Int, val qty: Int)
data class Order(val id: String, val logo: String, val name: String, val period: String, val qty: Int, val total: Int, val status: String, val kind: Int, val ts: Long)
data class Entry(val kind: String, val amount: Int, val ts: Long, val note: String)
data class Campaign(val brand: String, val title: String, val text: String, val logo: String)

val DURATIONS = listOf("شهر" to 10000, "3 أشهر" to 28000, "6 أشهر" to 55000, "سنة" to 100000)
private fun one(p: Int) = listOf("نسخة واحدة" to p)

val CATALOG = listOf(
    Product("netflix", "netflix", "حساب Netflix مشترك", "حسابات", "رسمي - كامل المزايا", "4.9 (356)", "متجر ريان", listOf("حساب مشترك Netflix رسمي.", "مدة الاشتراك حسب الباقة المختارة.", "مشاهدة بجودة عالية (4K).", "يعمل على جميع الأجهزة."), DURATIONS),
    Product("insta", "insta", "حساب Instagram موثق", "حسابات", "حساب موثق بشارة زرقاء", "4.8 (112)", "علي للحسابات", listOf("حساب موثق جاهز للاستخدام.", "تسليم البيانات كاملة.", "ضمان الاسترجاع خلال 24 ساعة."), one(15000)),
    Product("pubg", "pubg", "حساب ببجي مستوى عالي", "ألعاب", "مستوى 70+ وعتاد نادر", "4.7 (89)", "ستور الألعاب", listOf("حساب مستوى عالٍ بعتاد نادر.", "ربط آمن بالبريد.", "تسليم فوري بعد الدفع."), one(25000)),
    Product("discord", "discord", "خدمة إعداد سيرفر ديسكورد", "باقات", "تصميم وإعداد كامل", "4.9 (64)", "مصمم السيرفرات", listOf("تصميم الرتب والقنوات.", "إعداد البوتات الأساسية.", "تسليم خلال 48 ساعة."), one(20000)),
    Product("win", "win", "تفعيل ويندوز 11", "برامج", "رسمي مدى الحياة", "4.8 (97)", "سوفت ستور", listOf("مفتاح تفعيل رسمي.", "يعمل مدى الحياة.", "دعم فني بعد الشراء."), one(8000)),
    Product("ps", "ps", "اشتراك Photoshop", "برامج", "رسمي - اشتراك شهري", "4.9 (203)", "سوفت ستور", listOf("اشتراك رسمي من Adobe.", "كامل المزايا والتحديثات.", "يعمل على جهازين."), listOf("شهر" to 12000, "3 أشهر" to 33000, "سنة" to 110000)),
    Product("gplay", "gplay", "بطاقة Google Play", "منتجات", "\$10 - \$100", "4.9 (231)", "كروت العراق", listOf("بطاقة رصيد رسمية.", "كود يصلك فور الدفع.", "صالحة للمتاجر العالمية."), listOf("\$10" to 12000, "\$25" to 30000, "\$50" to 60000, "\$100" to 118000)),
    Product("gpt", "gpt", "اشتراك ChatGPT Plus", "باقات", "رسمي - شهر", "4.9 (128)", "عالم الذكاء", listOf("حساب خاص بك.", "وصول كامل للنماذج المتقدمة.", "ضمان العمل طوال المدة."), listOf("شهر" to 45000, "3 أشهر" to 125000)),
    Product("canva", "canva", "اشتراك Canva Pro", "باقات", "سنة كاملة", "4.9 (301)", "ديزاين هب", listOf("جميع القوالب والعناصر.", "إزالة الخلفية بنقرة.", "اشتراك سنة كاملة."), one(20000)),
)

val CAMPAIGNS = listOf(
    Campaign("Netflix", "شاهد أحدث المسلسلات", "اشتراك بجودة 4K على جميع أجهزتك.", "netflix"),
    Campaign("Canva", "صمّم مثل المحترفين", "آلاف القوالب الجاهزة بنقرة واحدة.", "canva"),
    Campaign("Discord", "مجتمعك في مكان واحد", "أنشئ سيرفرك الخاص وتواصل مع أصدقائك.", "discord"),
    Campaign("Photoshop", "إبداع بلا حدود", "أقوى أدوات التصميم والتعديل.", "ps"),
    Campaign("Google Play", "ألعاب وتطبيقات", "اشحن رصيدك وتمتع بأفضل المحتوى.", "gplay"),
)

/** تخزين بيانات كل مستخدم محلياً على الجهاز */
class Repo(ctx: Context, uid: String) {
    private val p = ctx.getSharedPreferences("data_" + uid.take(40), Context.MODE_PRIVATE)

    fun ads(): List<Product> = runCatching {
        val a = JSONArray(p.getString("ads", "[]")); (0 until a.length()).map { val o = a.getJSONObject(it)
            val pr = o.getJSONArray("prices")
            Product(o.getString("id"), o.getString("logo"), o.getString("name"), o.getString("cat"), o.getString("sub"), "جديد", o.getString("seller"),
                listOf(o.optString("desc").ifEmpty { o.getString("name") }), (0 until pr.length()).map { i -> pr.getJSONArray(i).let { x -> x.getString(0) to x.getInt(1) } },
                true, o.optString("desc"), o.optString("img"), o.optLong("ts")) }
    }.getOrDefault(emptyList())
    fun saveAds(l: List<Product>) = p.edit().putString("ads", JSONArray().apply { l.forEach { x -> put(JSONObject().put("id", x.id).put("logo", x.logo).put("name", x.name).put("cat", x.cat).put("sub", x.sub).put("seller", x.seller).put("desc", x.desc).put("img", x.img).put("ts", x.ts).put("prices", JSONArray().apply { x.prices.forEach { pr -> put(JSONArray().put(pr.first).put(pr.second)) } })) } }.toString()).apply()

    fun orders(): List<Order> = runCatching {
        val a = JSONArray(p.getString("orders", "[]")); (0 until a.length()).map { val o = a.getJSONObject(it)
            Order(o.getString("id"), o.getString("logo"), o.getString("name"), o.getString("period"), o.getInt("qty"), o.getInt("total"), o.getString("status"), o.getInt("kind"), o.getLong("ts")) }
    }.getOrDefault(emptyList())
    fun saveOrders(l: List<Order>) = p.edit().putString("orders", JSONArray().apply { l.forEach { o -> put(JSONObject().put("id", o.id).put("logo", o.logo).put("name", o.name).put("period", o.period).put("qty", o.qty).put("total", o.total).put("status", o.status).put("kind", o.kind).put("ts", o.ts)) } }.toString()).apply()

    fun favs(): Set<String> = p.getStringSet("favs", emptySet()) ?: emptySet()
    fun saveFavs(s: Set<String>) = p.edit().putStringSet("favs", s.toSet()).apply()

    var balance: Int get() = p.getInt("balance", 0); set(v) { p.edit().putInt("balance", v).apply() }
    var adsDay: String get() = p.getString("adsDay", "") ?: ""; set(v) { p.edit().putString("adsDay", v).apply() }
    var adsCount: Int get() = p.getInt("adsCount", 0); set(v) { p.edit().putInt("adsCount", v).apply() }
    var totalViews: Int get() = p.getInt("totalViews", 0); set(v) { p.edit().putInt("totalViews", v).apply() }

    fun ledger(): List<Entry> = runCatching {
        val a = JSONArray(p.getString("ledger", "[]")); (0 until a.length()).map { val o = a.getJSONObject(it); Entry(o.getString("k"), o.getInt("a"), o.getLong("t"), o.getString("n")) }
    }.getOrDefault(emptyList())
    fun saveLedger(l: List<Entry>) = p.edit().putString("ledger", JSONArray().apply { l.takeLast(200).forEach { e -> put(JSONObject().put("k", e.kind).put("a", e.amount).put("t", e.ts).put("n", e.note)) } }.toString()).apply()
}
