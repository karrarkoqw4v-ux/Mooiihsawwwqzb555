package com.devicecare.app.storage

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.os.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

data class AppSize(val pkg: String, val label: String, val cache: Long, val data: Long, val app: Long, val system: Boolean)

/** Real per-app storage numbers (needs Usage access). */
object AppStorage {
    suspend fun sizes(ctx: Context, includeSystem: Boolean = false): List<AppSize> = withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val ssm = ctx.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val me = Process.myUserHandle()
        @Suppress("DEPRECATION")
        val apps = pm.getInstalledApplications(0)
        val out = ArrayList<AppSize>()
        for (ai in apps) {
            coroutineContext.ensureActive()
            val sys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 && (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            if (sys && !includeSystem) continue
            try {
                val s = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, ai.packageName, me)
                out.add(AppSize(ai.packageName, pm.getApplicationLabel(ai).toString(), s.cacheBytes, s.dataBytes, s.appBytes, sys))
            } catch (e: SecurityException) {
                return@withContext out
            } catch (e: PackageManager.NameNotFoundException) {
                // app vanished meanwhile
            } catch (e: Exception) {
                // some profile/work apps refuse: skip
            }
        }
        out
    }
}
