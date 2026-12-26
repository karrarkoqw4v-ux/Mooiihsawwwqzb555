package com.matjari.app

import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

const val CUR = "د.ع"
fun money(n: Int): String = NumberFormat.getInstance(Locale.US).format(n) + " " + CUR
fun num(n: Int): String = NumberFormat.getInstance(Locale.US).format(n)

val CATS = listOf("حسابات" to "user", "ألعاب" to "game", "برامج" to "grid", "باقات" to "layers", "منتجات" to "cube")

data class Product(
    val id: String, val logo: String, val name: String, val cat: String, val sub: String, val rating: String,
    val seller: String, val sellerUid: String, val bullets: List<String>, val prices: List<Pair<String, Int>>,
    val pts: Int = 0, val img: String = "", val ts: Long = 0, val official: Boolean = false, val active: Boolean = true,
    val delivery: String = "admin", val stock: Int = -1, val opts: List<Opt> = emptyList(), val file: String = "", val shape: String = "sq",
) { val from get() = prices.minOfOrNull { it.second } ?: 0 }

/** خدمة: الاسم|السعر|النقاط|الكمية|الحد الأدنى|الحد الأقصى|نوع الرابط */
data class Opt(val name: String, val price: Int, val pts: Int = 0, val unit: Int = 0, val min: Int = 0, val max: Int = 0, val hint: String = "") { val boost get() = min > 0 || max > 0 }
fun parseOptions(s: String): List<Opt> = s.lines().mapNotNull { l ->
    val p = l.split('|').map { it.trim() }
    when { p.size >= 2 -> p[1].toIntOrNull()?.let { Opt(p[0], it, p.getOrNull(2)?.toIntOrNull() ?: 0, p.getOrNull(3)?.toIntOrNull() ?: 0, p.getOrNull(4)?.toIntOrNull() ?: 0, p.getOrNull(5)?.toIntOrNull() ?: 0, p.getOrNull(6).orEmpty()) }
        p.size == 1 -> p[0].toIntOrNull()?.let { Opt("نسخة واحدة", it) }; else -> null }
}
fun parsePrices(s: String): List<Pair<String, Int>> = parseOptions(s).map { it.name to it.price }

val PCATS = listOf("منتجات الشحن" to "bolt", "منتجات رقمية" to "cube", "تمويل قنوات وجروبات" to "users", "رشق منصات" to "megaphone", "منتجات تطبيقات" to "game")

fun JSONObject.toProduct(id: String): Product {
    val opts = parseOptions(optString("prices")); val prices = opts.map { it.name to it.price }.ifEmpty { listOf("نسخة واحدة" to optInt("price", 0)) }
    val nm = optString("name")
    return Product(id, optString("logo").ifEmpty { "c:" + nm.take(1) }, nm, optString("cat", "منتجات"), optString("sub"), optString("rating", "جديد"),
        optString("seller", "المتجر"), optString("sellerUid"), optString("bullets").lines().filter { it.isNotBlank() }.ifEmpty { listOf(nm) }, prices,
        optInt("pts"), optString("img"), optLong("ts"), optBoolean("official"), optBoolean("active", true),
        optString("delivery", "admin"), if (optString("delivery") == "instant") optString("items").lines().count { it.isNotBlank() } else (optString("stock").toIntOrNull() ?: -1), opts, optString("file"), optString("shape", "sq"))
}

data class CartLine(val pid: String, val logo: String, val name: String, val period: String, val price: Int, val pts: Int, val qty: Int, val sellerUid: String = "", val link: String = "")
data class Order(val id: String, val uid: String, val userName: String, val logo: String, val name: String, val period: String, val qty: Int, val total: Int, val pts: Int, val method: Int, val status: String, val ts: Long,
    val pid: String = "", val receiver: String = "", val delivered: String = "", val delivery: String = "", val code: String = "", val link: String = "")
data class Entry(val key: String, val kind: String, val amount: Int, val unit: String, val ts: Long, val note: String)

fun JSONObject.toOrder(id: String) = Order(id, optString("uid"), optString("userName"), optString("logo"), optString("name"), optString("period"), optInt("qty", 1), optInt("total"), optInt("pts"), optInt("method"), optString("status"), optLong("ts"), optString("pid"), optString("receiver"), optString("delivered"), optString("delivery"), optString("code"), optString("link"))
fun JSONObject.toEntry(id: String) = Entry(id, optString("kind"), optInt("amount"), optString("unit", "iqd"), optLong("ts"), optString("note"))

val METHODS = listOf("محفظتي (دينار)", "النقاط", "دفع خارجي عبر المسؤول")
val ORDER_STATUS = listOf("بانتظار الدفع", "قيد التنفيذ", "مكتمل", "ملغي")

/** بيانات أولية تُزرع عند أول تشغيل */
private fun p(id: String, logo: String, name: String, cat: String, sub: String, rating: String, bullets: String, prices: String, pts: Int = 0) =
    id to JSONObject().put("logo", logo).put("name", name).put("cat", cat).put("sub", sub).put("rating", rating).put("bullets", bullets).put("prices", prices).put("pts", pts).put("official", true).put("active", true).put("seller", "المتجر الرسمي")

val DEMO_PRODUCTS = listOf(
    p("netflix", "netflix", "حساب Netflix مشترك", "حسابات", "رسمي - كامل المزايا", "4.9 (356)", "حساب مشترك Netflix رسمي.\nمدة الاشتراك حسب الباقة المختارة.\nمشاهدة بجودة عالية (4K).\nيعمل على جميع الأجهزة.", "شهر|10000\n3 أشهر|28000\n6 أشهر|55000\nسنة|100000", 120),
    p("insta", "insta", "حساب Instagram موثق", "حسابات", "حساب موثق بشارة زرقاء", "4.8 (112)", "حساب موثق جاهز للاستخدام.\nتسليم البيانات كاملة.\nضمان الاسترجاع خلال 24 ساعة.", "نسخة واحدة|15000", 180),
    p("pubg", "pubg", "حساب ببجي مستوى عالي", "ألعاب", "مستوى 70+ وعتاد نادر", "4.7 (89)", "حساب مستوى عالٍ بعتاد نادر.\nربط آمن بالبريد.\nتسليم فوري بعد الدفع.", "نسخة واحدة|25000", 300),
    p("discord", "discord", "خدمة إعداد سيرفر ديسكورد", "باقات", "تصميم وإعداد كامل", "4.9 (64)", "تصميم الرتب والقنوات.\nإعداد البوتات الأساسية.\nتسليم خلال 48 ساعة.", "نسخة واحدة|20000", 240),
    p("win", "win", "تفعيل ويندوز 11", "برامج", "رسمي مدى الحياة", "4.8 (97)", "مفتاح تفعيل رسمي.\nيعمل مدى الحياة.\nدعم فني بعد الشراء.", "نسخة واحدة|8000", 100),
    p("ps", "ps", "اشتراك Photoshop", "برامج", "رسمي - اشتراك شهري", "4.9 (203)", "اشتراك رسمي من Adobe.\nكامل المزايا والتحديثات.\nيعمل على جهازين.", "شهر|12000\n3 أشهر|33000\nسنة|110000", 150),
    p("gplay", "gplay", "بطاقة Google Play", "منتجات", "\$10 - \$100", "4.9 (231)", "بطاقة رصيد رسمية.\nكود يصلك فور الدفع.\nصالحة للمتاجر العالمية.", "\$10|12000\n\$25|30000\n\$50|60000\n\$100|118000"),
    p("gpt", "gpt", "اشتراك ChatGPT Plus", "باقات", "رسمي - شهر", "4.9 (128)", "حساب خاص بك.\nوصول كامل للنماذج المتقدمة.\nضمان العمل طوال المدة.", "شهر|45000\n3 أشهر|125000", 500),
    p("canva", "canva", "اشتراك Canva Pro", "باقات", "سنة كاملة", "4.9 (301)", "جميع القوالب والعناصر.\nإزالة الخلفية بنقرة.\nاشتراك سنة كاملة.", "نسخة واحدة|20000", 260),
)

val DEMO_CAMPAIGNS = listOf(
    JSONObject().put("brand", "Netflix").put("title", "شاهد أحدث المسلسلات").put("text", "اشتراك بجودة 4K على جميع أجهزتك.").put("logo", "netflix").put("active", true),
    JSONObject().put("brand", "Canva").put("title", "صمّم مثل المحترفين").put("text", "آلاف القوالب الجاهزة بنقرة واحدة.").put("logo", "canva").put("active", true),
    JSONObject().put("brand", "Discord").put("title", "مجتمعك في مكان واحد").put("text", "أنشئ سيرفرك الخاص وتواصل مع أصدقائك.").put("logo", "discord").put("active", true),
    JSONObject().put("brand", "Photoshop").put("title", "إبداع بلا حدود").put("text", "أقوى أدوات التصميم والتعديل.").put("logo", "ps").put("active", true),
)
val DEMO_GIFTS = listOf(
    JSONObject().put("title", "هدية المشاهد").put("adsRequired", 3).put("points", 10).put("active", true),
    JSONObject().put("title", "هدية المتابع").put("adsRequired", 6).put("points", 25).put("active", true),
    JSONObject().put("title", "هدية المحترف").put("adsRequired", 10).put("points", 60).put("active", true),
)
val DEFAULT_CONFIG = JSONObject()
    .put("adGross", 100).put("adminSharePct", 25).put("dailyAdLimit", 20).put("adSeconds", 10).put("minWithdraw", 5000)
    .put("usdRate", 1500).put("maintenance", false).put("notice", "").put("payInfo", "للدفع الخارجي تواصل مع المسؤول عبر المحادثة وسيزودك بطرق التحويل المتاحة.")
    .put("pointsPerDollar", 100).put("allowUserAds", false).put("allowTransfers", true).put("masterKey", "").put("dailyGift", 10).put("weeklyGift", 15).put("contestOn", true).put("adminNotify", true)

val DELIVERY = listOf("instant" to "استلام فوري (تسليم تلقائي بعد الدفع)", "manual" to "استلام عادي (يسلّمه البائع)", "admin" to "استلام عبر المسؤول")
fun deliveryLabel(k: String) = DELIVERY.firstOrNull { it.first == k }?.second ?: "استلام عبر المسؤول"

/** أشكال عرض صورة المنتج: المفتاح، الاسم، النسبة (عرض/ارتفاع) */
val SHAPES = listOf(Triple("sq", "مربّع 1:1", 1f), Triple("wide", "عريض 16:9", 16f / 9f), Triple("tall", "عمودي 3:4", .75f), Triple("banner", "بانر 21:9", 21f / 9f), Triple("circle", "دائري", 1f), Triple("fill", "ملء البطاقة", 1.35f))
fun shapeRatio(k: String) = SHAPES.firstOrNull { it.first == k }?.third ?: 1f
