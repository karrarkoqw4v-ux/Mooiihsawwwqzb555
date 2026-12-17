package com.devicecare.app.engine

enum class Level { HIGH, MEDIUM, LOW, SAFE }

/** Everything the scorer needs to know about one installed app. */
data class AppFacts(
    val pkg: String,
    val label: String,
    val isSystem: Boolean,
    val installer: String?,
    val targetSdk: Int,
    val hasLauncher: Boolean,
    val perms: Set<String>,
    val accessibilityEnabled: Boolean = false,
    val deviceAdmin: Boolean = false,
    val notificationListener: Boolean = false,
    val overlayGranted: Boolean = false,
    val canInstallApps: Boolean = false,
)

data class Finding(val code: String, val points: Int, val text: String)

data class Verdict(val level: Level, val score: Int, val findings: List<Finding>)

/**
 * Heuristic risk scoring. This is NOT a virus-signature scanner: it looks at what an app is
 * allowed to do and how it got onto the device, and flags the combinations that malware and
 * stalkerware typically rely on. Preinstalled system apps are not scored.
 */
object RiskScorer {
    val TRUSTED_INSTALLERS = setOf(
        "com.android.vending",
        "com.sec.android.app.samsungapps",
        "com.huawei.appmarket",
        "com.xiaomi.mipicks",
        "com.xiaomi.market",
        "com.heytap.market",
        "com.oppo.market",
        "com.bbk.appstore",
        "com.vivo.appstore",
        "com.amazon.venezia",
        "com.google.android.feedback",
    )

    private val SMS = setOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_MMS",
    )
    private val SENSITIVE = setOf(
        "android.permission.READ_CONTACTS",
        "android.permission.READ_CALL_LOG",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_SMS",
        "android.permission.READ_PHONE_STATE",
        "android.permission.PROCESS_OUTGOING_CALLS",
    )

    fun score(f: AppFacts): Verdict {
        if (f.isSystem) return Verdict(Level.SAFE, 0, emptyList())
        val out = ArrayList<Finding>()
        fun add(code: String, pts: Int, text: String) = out.add(Finding(code, pts, text))

        if (f.accessibilityEnabled)
            add("a11y", 40, "خدمة إمكانية الوصول شغّالة: تكدر تقرا الشاشة وتضغط بدالك")
        if (f.deviceAdmin)
            add("admin", 35, "مسؤول جهاز: يصعّب حذفه ويكدر يقفل الجهاز")
        if (f.notificationListener)
            add("notif", 20, "يقرا كل إشعاراتك (يشمل رموز التحقق)")
        if (f.overlayGranted)
            add("overlay", 15, "يرسم فوق التطبيقات الثانية")
        if (f.canInstallApps)
            add("install", 15, "يكدر يثبّت تطبيقات ثانية")

        val sms = f.perms.intersect(SMS)
        if (sms.isNotEmpty())
            add("sms", 20, "صلاحيات رسائل SMS")
        if (sms.isNotEmpty() && (f.accessibilityEnabled || f.notificationListener))
            add("sms_combo", 15, "رسائل + قراءة إشعارات/شاشة: نمط معروف لسرقة رموز البنوك")

        val sensitive = f.perms.count { it in SENSITIVE }
        if (sensitive >= 5)
            add("many", 10, "يطلب $sensitive صلاحيات حساسة")

        if (!f.hasLauncher && sensitive >= 1)
            add("hidden", 25, "ماكو له أيقونة بالقائمة وياخذ صلاحيات حساسة")
        if (f.installer == null || f.installer !in TRUSTED_INSTALLERS)
            add("sideload", 10, "مثبّت من خارج متجر موثوق")
        if (f.targetSdk in 1..22)
            add("legacy", 10, "تطبيق قديم جداً يتجاوز نظام الصلاحيات الحديث")

        val total = out.sumOf { it.points }
        val level = when {
            total >= 60 -> Level.HIGH
            total >= 35 -> Level.MEDIUM
            total >= 15 -> Level.LOW
            else -> Level.SAFE
        }
        return Verdict(level, total, out.sortedByDescending { it.points })
    }
}
