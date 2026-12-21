package com.jusoor.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class SetEntry(val kind: String, val icon: String, val label: String, val key: String = "", val desc: String = "", val def: Boolean = true)
private fun sw(key: String, label: String, desc: String = "", def: Boolean = true) = SetEntry("sw", "", label, key, desc, def)
private fun nav(icon: String, label: String, route: String, arg: String = "") = SetEntry("nav", icon, label, route, arg)
private fun sec(label: String) = SetEntry("sec", "", label)
private fun act(icon: String, label: String, id: String) = SetEntry("act", icon, label, id)

private val GROUPS: Map<String, Pair<String, List<SetEntry>>> = mapOf(
    "archive" to ("الأرشيف" to listOf(nav("bookmark", "المحفوظات", "saved"), sw("archStories", "أرشفة القصص تلقائياً", "تنحفظ قصصك بعد 24 ساعة"), sw("archLive", "أرشفة البث المباشر", "", false))),
    "time" to ("إدارة الوقت" to listOf(sec("حد الاستخدام اليومي"), sw("limit30", "تذكير بعد 30 دقيقة", "", false), sw("limit60", "تذكير بعد ساعة", "", false), sw("limit120", "تذكير بعد ساعتين", "", false), sec("الراحة"), sw("quietMode", "وضع الهدوء", "إيقاف الإشعارات ليلاً", false), sw("breakRemind", "تذكير بأخذ استراحة", "", false))),
    "tablet" to ("جسور للأجهزة اللوحية" to listOf(sw("tabletLayout", "واجهة مخصصة للشاشات الكبيرة"), sw("tabletRotate", "السماح بتدوير الشاشة", "", false))),
    "msgreplies" to ("الرسائل والردود على القصص" to listOf(sw("msgFollowing", "السماح بالرسائل من حسابات تتابعها"), sw("msgOthers", "السماح بالرسائل من الآخرين", "", false), sw("storyReplies", "السماح بالرد على قصتي"), sw("storyReplyAll", "من الجميع", "", false))),
    "mentions" to ("الإشارات وعمليات الذكر" to listOf(sw("tagging", "السماح بالإشارة إلي"), sw("mention", "السماح بالمنشن"), sw("tagApprove", "الموافقة على الإشارات يدوياً", "", false))),
    "comments" to ("التعليقات" to listOf(sw("commentsOn", "السماح بالتعليقات"), sw("commentFilter", "إخفاء التعليقات المسيئة"), sw("commentFollowers", "التعليق للمتابعين فقط", "", false))),
    "sharing" to ("المشاركة وإعادة الاستخدام" to listOf(sw("shareStory", "السماح بمشاركة قصتي"), sw("sharePosts", "السماح بمشاركة منشوراتي"), sw("shareReels", "السماح بإعادة استخدام الريلز"))),
    "restricted" to ("الحسابات المقيّدة" to listOf(nav("ban", "الحسابات المحظورة", "blocked"), sw("restrictNew", "تقييد الحسابات الجديدة تلقائياً", "", false))),
    "limitint" to ("تقييد التفاعلات" to listOf(sw("limitInt", "تقييد التفاعلات المؤقت", "للحسابات الجديدة وغير المتابَعة", false), sw("limitMsgs", "تقييد الرسائل", "", false))),
    "hidden" to ("الكلمات المخفية" to listOf(sw("hideWords", "إخفاء التعليقات والرسائل المسيئة"), sw("hideAdv", "إخفاء رسائل الإعلانات", "", false))),
    "favs" to ("المفضلة" to listOf(nav("star", "الأصدقاء المقربون", "friends"), sw("favFirst", "إظهار المفضلة أولاً بالخلاصة", "", false))),
    "muted" to ("الحسابات المخفية" to listOf(sw("muteStories", "إخفاء القصص من الحسابات المكتومة"), sw("mutePosts", "إخفاء المنشورات من الحسابات المكتومة"))),
    "contentpref" to ("تفضيلات المحتوى" to listOf(sw("sensitive", "السماح بمحتوى حساس", "", false), sw("suggested", "إظهار المحتوى المقترح"), sw("reelsAuto", "تشغيل الريلز تلقائياً"))),
    "likecounts" to ("إعدادات الإعجاب والمشاركات" to listOf(sw("showLikes", "إظهار عدد الإعجابات"), sw("showShares", "إظهار عدد المشاركات"))),
    "perms" to ("أذونات الجهاز" to listOf(act("camera", "الكاميرا والميكروفون", "appsettings"), act("image", "الصور والفيديوهات", "appsettings"), act("bell", "الإشعارات", "appsettings"), act("user", "جهات الاتصال", "appsettings"))),
    "download" to ("أرشفة وتنزيل" to listOf(sw("saveOrig", "حفظ الصور الأصلية", "", false), sw("saveStories", "حفظ القصص بالمعرض", "", false))),
    "access" to ("إمكانية الوصول" to listOf(sw("fs_l", "نص كبير", "", false), sw("fs_s", "نص صغير", "", false), sw("reduceMotion", "تقليل الحركة", "", false), sw("captionsOn", "عرض الترجمة النصية دائماً", "", false))),
    "datause" to ("استخدام البيانات وجودة الوسائط" to listOf(sw("dataSaver", "موفّر البيانات", "", false), sw("hqUpload", "رفع بجودة عالية", "", false), sw("autoplayWifi", "التشغيل التلقائي على Wi‑Fi فقط", "", false))),
    "family" to ("مركز العائلة" to listOf(sw("teenProtect", "حماية المراهقين", "", false), sw("parentView", "السماح بإشراف الأهل", "", false))),
    "insights" to ("لوحة المعلومات" to listOf(sw("insightsOn", "إظهار إحصائيات حسابي"), nav("activity", "نشاطك", "activity"))),
    "acctype" to ("نوع الملف الشخصي والأدوات" to listOf(sw("creatorAcc", "حساب صانع محتوى", "", false), sw("businessAcc", "حساب تجاري", "", false), nav("bookmark", "المحفظة الرقمية", "wallet"))),
    "orders" to ("الطلبات والمدفوعات" to listOf(nav("bookmark", "المحفظة الرقمية", "wallet"), nav("camera", "الماسح", "walletscan"))),
    "privsec" to ("الأمان والخصوصية" to listOf(nav("lock", "تغيير كلمة السر", "chpass"), nav("user", "تغيير البريد الإلكتروني", "chemail"), nav("user", "تعديل الاسم والتفاصيل", "editname"), nav("shield", "الأمان وكلمة السر", "setgroup", "security"), nav("lock", "الخصوصية", "setgroup", "privacy"))),
)

@Composable
fun MoreSettingsScreen(g: String) {
    val def = GROUPS[g]
    val s = Store.m().settings
    Column(Modifier.fillMaxSize()) {
        TopBar(def?.first ?: "الإعدادات")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
            def?.second?.forEach { e ->
                when (e.kind) {
                    "sec" -> Section(e.label)
                    "sw" -> Sw(e.key, e.label, e.desc, e.def)
                    "nav" -> Item(e.icon, e.label) { Store.go(e.key, e.desc) }
                    "act" -> Item(e.icon, e.label) { try { Store.ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${Store.ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {} }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
