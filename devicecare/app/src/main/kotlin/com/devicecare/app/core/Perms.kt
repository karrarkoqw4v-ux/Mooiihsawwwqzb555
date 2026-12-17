package com.devicecare.app.core

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Every permission the app can use, with a real status check for each. */
enum class Perm(val title: String, val why: String) {
    ALL_FILES("الوصول لكل الملفات", "حتى يفحص التخزين ويحذف الملفات اللي توافق عليها"),
    USAGE("الوصول لبيانات الاستخدام", "يعرف شنو التطبيقات تشتغل بالخلفية وتستهلك إنترنت ويحسب أحجام التطبيقات"),
    WRITE_SETTINGS("تعديل إعدادات النظام", "يرفع معدل التحديث (Hz) للشاشة وقت اللعب ويرجعه بعدين"),
    NOTIFICATIONS("الإشعارات", "إشعار وضع التركيز وزر الإيقاف"),
    DND("عدم الإزعاج", "يسكّت الإشعارات وقت اللعب ويرجعها بعدين"),
    MEDIA("الوصول للوسائط", "يقرا الصور والفيديو والصوت مع الملفات"),
    VPN("حجب الإنترنت عن التطبيقات", "يقطع إنترنت باقي التطبيقات وقت اللعب (اللعبة تبقى شغالة)"),
    OVERLAY("الظهور فوق التطبيقات", "نافذة شفافة 1 بكسل تساعد على تثبيت معدل التحديث (120/144Hz) فوق اللعبة"),
    LISTENER("الوصول للإشعارات", "يرفض مكالمات واتساب وتيك توك وانستغرام تلقائياً ويخفي إشعاراتها وقت اللعب"),
    BATTERY("استثناء من توفير البطارية", "حتى النظام ما يوقف حارس وضع التركيز أثناء اللعب"),
}

object Perms {
    /** Never throws: a status that cannot be read counts as "not granted". */
    fun granted(ctx: Context, p: Perm): Boolean = try {
        check(ctx, p)
    } catch (e: Exception) {
        false
    }

    private fun check(ctx: Context, p: Perm): Boolean = when (p) {
        Perm.ALL_FILES ->
            if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
            else has(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) && has(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        Perm.USAGE -> usageGranted(ctx)
        Perm.WRITE_SETTINGS -> Settings.System.canWrite(ctx)
        Perm.NOTIFICATIONS -> Build.VERSION.SDK_INT < 33 || has(ctx, Manifest.permission.POST_NOTIFICATIONS)
        Perm.DND -> (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted
        Perm.MEDIA ->
            if (Build.VERSION.SDK_INT >= 33)
                has(ctx, Manifest.permission.READ_MEDIA_IMAGES) && has(ctx, Manifest.permission.READ_MEDIA_VIDEO) && has(ctx, Manifest.permission.READ_MEDIA_AUDIO)
            else true
        Perm.VPN -> VpnService.prepare(ctx) == null
        Perm.OVERLAY -> Settings.canDrawOverlays(ctx)
        Perm.LISTENER -> androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        Perm.BATTERY -> (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)
    }

    private fun has(ctx: Context, perm: String) =
        ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

    fun usageGranted(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29)
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        else
            @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Runtime permissions that can be requested with the standard dialog (null = special screen). */
    fun runtimePermissions(p: Perm): Array<String>? = when (p) {
        Perm.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else null
        Perm.MEDIA -> if (Build.VERSION.SDK_INT >= 33)
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO) else null
        Perm.ALL_FILES -> if (Build.VERSION.SDK_INT < 30)
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE) else null
        else -> null
    }

    /** Settings screen where the user turns the permission on (null for VPN: it has its own consent dialog). */
    fun settingsIntent(ctx: Context, p: Perm): Intent? {
        val uri = Uri.parse("package:${ctx.packageName}")
        return when (p) {
            Perm.ALL_FILES ->
                if (Build.VERSION.SDK_INT >= 30) Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri) else null
            Perm.USAGE -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, uri)
            Perm.WRITE_SETTINGS -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, uri)
            Perm.DND -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            Perm.NOTIFICATIONS, Perm.MEDIA -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
            Perm.VPN -> null
            Perm.LISTENER -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            Perm.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri)
            Perm.BATTERY -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, uri)
        }
    }

    fun appDetailsIntent(pkg: String) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
