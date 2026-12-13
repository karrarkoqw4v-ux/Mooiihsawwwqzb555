package com.matjari.app

import java.text.NumberFormat
import java.util.Locale

const val CUR = "د.ع"
fun money(n: Int): String = NumberFormat.getInstance(Locale.US).format(n) + " " + CUR

data class Ad(val logo: String, val title: String, val sub: String, val price: Int)
data class Prod(val logo: String, val name: String, val sub: String, val price: Int, val rating: String)
data class CartLine(val logo: String, val name: String, val period: String, val price: Int, val qty: Int)
data class Order(val logo: String, val name: String, val id: String, val status: String, val kind: Int)

// الترتيب من اليمين لليسار كما في التصميم
val ADS = listOf(
    Ad("pubg", "حساب ببجي", "مستوى عالي", 25000),
    Ad("insta", "حساب Instagram", "موثق", 15000),
    Ad("netflix", "حساب Netflix", "مشترك + PIN مضمون", 10000),
    Ad("discord", "خدمة إعداد", "سيرفر ديسكورد", 20000),
    Ad("win", "تفعيل ويندوز 11", "رسمي", 8000),
    Ad("ps", "اشتراك Photoshop", "رسمي", 12000),
)
val PRODS = listOf(
    Prod("gplay", "Google Play بطاقة", "\$10 - \$100", 12000, "4.9 (231)"),
    Prod("gpt", "اشتراك ChatGPT Plus", "رسمي - شهر", 45000, "4.9 (128)"),
    Prod("win", "تفعيل ويندوز 11", "رسمي مدى الحياة", 8000, "4.8 (97)"),
    Prod("canva", "اشتراك Canva Pro", "سنة كاملة", 20000, "4.9 (301)"),
)
val DURATIONS = listOf("شهر" to 10000, "3 أشهر" to 28000, "6 أشهر" to 55000, "سنة" to 100000)
val ORDERS = listOf(
    Order("netflix", "حساب Netflix مشترك", "#ORD-7843", "قيد التنفيذ", 1),
    Order("gpt", "اشتراك ChatGPT Plus", "#ORD-7841", "تم التسليم", 2),
    Order("win", "تفعيل ويندوز 11", "#ORD-7839", "مكتمل", 3),
)
