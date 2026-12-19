package com.devicecare.app.perf

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class MemSnap(val avail: Long, val total: Long, val low: Boolean) {
    val freePct: Int get() = if (total <= 0) 0 else ((avail * 100.0) / total).toInt()
}

data class BoostResult(val signalled: Int, val before: MemSnap, val after: MemSnap) {
    val freed: Long get() = (after.avail - before.avail).coerceAtLeast(0)
}

/** Memory snapshot and background-process clean-up. */
object Boost {
    fun memory(ctx: Context): MemSnap {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return MemSnap(mi.availMem, mi.totalMem, mi.lowMemory)
    }

    /** Packages that must never be stopped: the launcher, keyboard, dialer, SMS app, system core and this app. */
    @Suppress("DEPRECATION")
    fun protectedPackages(ctx: Context): Set<String> {
        val pm = ctx.packageManager
        val out = HashSet<String>()
        out.add(ctx.packageName)
        out.addAll(listOf("android", "com.android.systemui", "com.android.phone", "com.google.android.gms", "com.google.android.gsf", "com.android.providers.telephony"))
        pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.let { out.add(it) }
        Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.let { ComponentName.unflattenFromString(it)?.packageName }?.let { out.add(it) }
        try {
            (ctx.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage?.let { out.add(it) }
        } catch (e: Exception) { }
        try {
            Telephony.Sms.getDefaultSmsPackage(ctx)?.let { out.add(it) }
        } catch (e: Exception) { }
        return out
    }

    /** User-facing apps (they have a launcher icon) other than the protected ones. */
    @Suppress("DEPRECATION")
    fun killCandidates(ctx: Context, keep: Set<String>): List<String> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0).map { it.activityInfo.packageName }.distinct().filter { it !in keep }
    }

    /**
     * Asks Android to stop the background processes of every user-facing app except [keep].
     * Apps are NOT force-stopped, so they come back normally (push messages, alarms) whenever they need to.
     */
    suspend fun killBackground(ctx: Context, extraKeep: Set<String> = emptySet(), strong: Boolean = false): BoostResult = withContext(Dispatchers.Default) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val before = memory(ctx)
        val keep = protectedPackages(ctx) + extraKeep
        val targets = if (strong) allCandidates(ctx, keep) else killCandidates(ctx, keep)
        repeat(if (strong) 2 else 1) {
            targets.forEach { try { am.killBackgroundProcesses(it) } catch (e: Exception) { } }
            delay(if (strong) 900 else 1500)
        }
        BoostResult(targets.size, before, memory(ctx))
    }

    /** Strong mode: every installed package (also ones without a launcher icon, e.g. background services). */
    @Suppress("DEPRECATION")
    fun allCandidates(ctx: Context, keep: Set<String>): List<String> =
        ctx.packageManager.getInstalledApplications(0).map { it.packageName }.distinct().filter { it !in keep }

    /** One-tap cool-down: strong background stop; the temperature then falls over the next minutes. */
    suspend fun coolDown(ctx: Context): Triple<BoostResult, Float, Float> {
        val t0 = QuickScan.batteryTemp(ctx)
        val r = killBackground(ctx, emptySet(), strong = true)
        return Triple(r, t0, QuickScan.batteryTemp(ctx))
    }

    /** Fast pass without waiting: stops every candidate once and returns how many were asked to stop. */
    fun sweep(ctx: Context, keep: Set<String>, strong: Boolean): Int {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val k = protectedPackages(ctx) + keep
        val targets = if (strong) allCandidates(ctx, k) else killCandidates(ctx, k)
        targets.forEach { try { am.killBackgroundProcesses(it) } catch (e: Exception) { } }
        return targets.size
    }

    fun stopOne(ctx: Context, pkg: String) {
        try {
            (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).killBackgroundProcesses(pkg)
        } catch (e: Exception) { }
    }
}
