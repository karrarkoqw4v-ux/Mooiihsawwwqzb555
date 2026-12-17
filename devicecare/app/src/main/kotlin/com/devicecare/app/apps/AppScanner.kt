package com.devicecare.app.apps

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityManager
import android.accessibilityservice.AccessibilityServiceInfo
import androidx.core.app.NotificationManagerCompat
import com.devicecare.app.engine.AppFacts
import com.devicecare.app.engine.RiskScorer
import com.devicecare.app.engine.Verdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

data class ScannedApp(val facts: AppFacts, val verdict: Verdict, val installedDaysAgo: Long)

/** Reads real package, permission and special-access data for every installed app and scores it. */
object AppScanner {

    @Suppress("DEPRECATION")
    private fun installed(pm: PackageManager): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= 33)
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        else pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)

    @Suppress("DEPRECATION")
    private fun installerOf(pm: PackageManager, pkg: String): String? = try {
        if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName
        else pm.getInstallerPackageName(pkg)
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun launcherPackages(pm: PackageManager): Set<String> {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0).map { it.activityInfo.packageName }.toSet()
    }

    private fun opAllowed(ops: AppOpsManager, op: String, uid: Int, pkg: String): Boolean = try {
        val mode = if (Build.VERSION.SDK_INT >= 29) ops.unsafeCheckOpNoThrow(op, uid, pkg)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(op, uid, pkg)
        mode == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) {
        false
    }

    @SuppressLint("QueryPermissionsNeeded")
    suspend fun scan(ctx: Context, onProgress: (done: Int, total: Int) -> Unit): List<ScannedApp> =
        withContext(Dispatchers.Default) {
            val pm = ctx.packageManager
            val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val a11y = (ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager)
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .map { it.resolveInfo.serviceInfo.packageName }.toSet()
            val admins = (ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager)
                .activeAdmins?.map { it.packageName }?.toSet() ?: emptySet()
            val listeners = NotificationManagerCompat.getEnabledListenerPackages(ctx)
            val launcher = launcherPackages(pm)
            val pkgs = installed(pm).filter { it.packageName != ctx.packageName }
            val now = System.currentTimeMillis()
            val out = ArrayList<ScannedApp>(pkgs.size)
            pkgs.forEachIndexed { i, p ->
                coroutineContext.ensureActive()
                val ai = p.applicationInfo ?: return@forEachIndexed
                val perms = p.requestedPermissions?.toSet() ?: emptySet()
                val system = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val facts = AppFacts(
                    pkg = p.packageName,
                    label = pm.getApplicationLabel(ai).toString(),
                    isSystem = system,
                    installer = installerOf(pm, p.packageName),
                    targetSdk = ai.targetSdkVersion,
                    hasLauncher = p.packageName in launcher,
                    perms = perms,
                    accessibilityEnabled = p.packageName in a11y,
                    deviceAdmin = p.packageName in admins,
                    notificationListener = p.packageName in listeners,
                    overlayGranted = "android.permission.SYSTEM_ALERT_WINDOW" in perms &&
                        opAllowed(ops, "android:system_alert_window", ai.uid, p.packageName),
                    canInstallApps = "android.permission.REQUEST_INSTALL_PACKAGES" in perms &&
                        opAllowed(ops, "android:request_install_packages", ai.uid, p.packageName),
                )
                val days = ((now - p.firstInstallTime) / 86_400_000L).coerceAtLeast(0)
                out.add(ScannedApp(facts, RiskScorer.score(facts), days))
                if (i % 10 == 0) onProgress(i + 1, pkgs.size)
            }
            onProgress(pkgs.size, pkgs.size)
            out.sortedWith(compareBy({ it.verdict.level.ordinal }, { -it.verdict.score }))
        }
}
