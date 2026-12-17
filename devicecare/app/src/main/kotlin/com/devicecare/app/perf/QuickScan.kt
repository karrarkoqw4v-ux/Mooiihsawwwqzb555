package com.devicecare.app.perf

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Perms
import com.devicecare.app.engine.AppActivity
import com.devicecare.app.engine.QuickScoring
import com.devicecare.app.engine.Suspect
import com.devicecare.app.storage.AppStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class QuickResult(
    val mem: MemSnap,
    val storageFree: Long,
    val storageTotal: Long,
    val tempC: Float,
    val thermal: Int,
    val suspects: List<Suspect>,
    val notes: List<String>,
    val missing: List<Perm>,
    val tookMs: Long,
) {
    val storageFreePct: Int get() = if (storageTotal <= 0) 0 else ((storageFree * 100.0) / storageTotal).toInt()
}

/** The 3–5 second health check. Every number comes from a real system query. */
object QuickScan {
    const val WINDOW_MS = 6L * 60 * 60 * 1000

    fun batteryTemp(ctx: Context): Float {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val t = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        return if (t < 0) 0f else t / 10f
    }

    fun batteryPercent(ctx: Context): Int {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return -1
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        return if (l < 0 || plugged) -1 else l * 100 / sc
    }

    fun thermalStatus(ctx: Context): Int =
        if (Build.VERSION.SDK_INT >= 29)
            (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).currentThermalStatus
        else 0

    suspend fun run(ctx: Context, onStep: (Int, String) -> Unit): QuickResult = withContext(Dispatchers.Default) {
        val t0 = System.currentTimeMillis()
        val notes = ArrayList<String>()
        val missing = ArrayList<Perm>()

        onStep(1, "قراءة الذاكرة والتخزين")
        val mem = Boost.memory(ctx)
        val st = StatFs(Environment.getDataDirectory().path)
        val free = st.availableBytes
        val total = st.totalBytes

        onStep(2, "قياس الحرارة")
        val temp = batteryTemp(ctx)
        val thermal = thermalStatus(ctx)

        var suspects = emptyList<Suspect>()
        if (Perms.usageGranted(ctx)) {
            val now = System.currentTimeMillis()
            val from = now - WINDOW_MS
            val pm = ctx.packageManager

            onStep(3, "تحليل نشاط التطبيقات بالخلفية")
            val (fg, svc) = usageTimes(ctx, from, now)

            onStep(4, "فحص استهلاك الإنترنت بالخلفية")
            val net = backgroundNet(ctx, from, now)

            onStep(5, "قياس أحجام الكاش")
            val sizes = AppStorage.sizes(ctx).associateBy { it.pkg }

            val pkgs = (fg.keys + svc.keys + net.keys + sizes.filter { it.value.cache >= 1L shl 30 }.keys).toSet()
            val acts = pkgs.mapNotNull { p ->
                if (p == ctx.packageName) return@mapNotNull null
                val ai = try { pm.getApplicationInfo(p, 0) } catch (e: Exception) { return@mapNotNull null }
                val pureSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 && (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                if (pureSystem) return@mapNotNull null
                val f = fg[p] ?: 0L
                AppActivity(p, pm.getApplicationLabel(ai).toString(), f, ((svc[p] ?: 0L) - f).coerceAtLeast(0), net[p] ?: 0L, sizes[p]?.cache ?: 0L)
            }
            suspects = QuickScoring.rank(acts, WINDOW_MS)
        } else {
            missing.add(Perm.USAGE)
            notes.add("فعّل «الوصول لبيانات الاستخدام» حتى أحدد التطبيقات المتسببة بالتقطيع")
        }

        onStep(6, "تجميع النتيجة")
        if (mem.freePct < 12 || mem.low) notes.add("الرام شبه ممتلية (${mem.freePct}% فاضية): أوقف تطبيقات الخلفية")
        val stPct = if (total > 0) (free * 100.0 / total).toInt() else 100
        if (stPct < 10) notes.add("التخزين شبه ممتلي ($stPct% فاضي): يبطّئ الجهاز، نظّف الملفات")
        if (thermal >= 2 || temp >= 41f) notes.add("الجهاز حار (${"%.1f".format(temp)}°م): سبب محتمل للتقطيع")
        QuickResult(mem, free, total, temp, thermal, suspects, notes, missing, System.currentTimeMillis() - t0)
    }

    /** Foreground time and "foreground service running" time per package inside [from, to]. */
    private fun usageTimes(ctx: Context, from: Long, to: Long): Pair<Map<String, Long>, Map<String, Long>> {
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val fg = HashMap<String, Long>()
        val svc = HashMap<String, Long>()
        val fgCount = HashMap<String, Int>()
        val fgStart = HashMap<String, Long>()
        val svcCount = HashMap<String, Int>()
        val svcStart = HashMap<String, Long>()
        val ev = usm.queryEvents(from, to)
        val e = UsageEvents.Event()
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e)
            val p = e.packageName ?: continue
            when (e.eventType) {
                1 -> { // ACTIVITY_RESUMED
                    val c = fgCount.getOrDefault(p, 0)
                    if (c == 0) fgStart[p] = e.timeStamp
                    fgCount[p] = c + 1
                }
                2 -> { // ACTIVITY_PAUSED
                    val c = fgCount.getOrDefault(p, 0) - 1
                    if (c <= 0) {
                        fgStart.remove(p)?.let { fg[p] = (fg[p] ?: 0L) + (e.timeStamp - it) }
                        fgCount[p] = 0
                    } else fgCount[p] = c
                }
                19 -> { // FOREGROUND_SERVICE_START
                    val c = svcCount.getOrDefault(p, 0)
                    if (c == 0) svcStart[p] = e.timeStamp
                    svcCount[p] = c + 1
                }
                20 -> { // FOREGROUND_SERVICE_STOP
                    val c = svcCount.getOrDefault(p, 0) - 1
                    if (c <= 0) {
                        svcStart.remove(p)?.let { svc[p] = (svc[p] ?: 0L) + (e.timeStamp - it) }
                        svcCount[p] = 0
                    } else svcCount[p] = c
                }
            }
        }
        fgStart.forEach { (p, s) -> fg[p] = (fg[p] ?: 0L) + (to - s) }
        svcStart.forEach { (p, s) -> svc[p] = (svc[p] ?: 0L) + (to - s) }
        return fg to svc
    }

    /** Bytes moved while the app was NOT in the foreground, per package (Wi-Fi + mobile when readable). */
    private fun backgroundNet(ctx: Context, from: Long, to: Long): Map<String, Long> {
        val nsm = ctx.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
        val pm = ctx.packageManager
        val byUid = HashMap<Int, Long>()
        for (type in intArrayOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE)) {
            try {
                val stats = nsm.querySummary(type, null, from, to)
                val b = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(b)
                    if (b.state == NetworkStats.Bucket.STATE_DEFAULT)
                        byUid[b.uid] = (byUid[b.uid] ?: 0L) + b.rxBytes + b.txBytes
                }
                stats.close()
            } catch (e: Exception) {
                // this network type is not readable on this device: skip it
            }
        }
        val out = HashMap<String, Long>()
        byUid.forEach { (uid, bytes) ->
            pm.getPackagesForUid(uid)?.firstOrNull()?.let { out[it] = (out[it] ?: 0L) + bytes }
        }
        return out
    }
}
