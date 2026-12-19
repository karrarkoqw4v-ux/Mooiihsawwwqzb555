package com.devicecare.app.perf

import android.content.Context
import android.os.Environment
import android.os.StatFs

/** Current RAM / storage / heat in one object (also what the home screen's health score is built from). */
data class Snapshot(
    val ramFreePct: Int,
    val ramAvail: Long,
    val storageFree: Long,
    val storageTotal: Long,
    val tempC: Float,
    val thermal: Int,
) {
    val storageFreePct: Int get() = if (storageTotal <= 0) 0 else ((storageFree * 100.0) / storageTotal).toInt()

    companion object {
        fun read(ctx: Context): Snapshot {
            val m = Boost.memory(ctx)
            val st = StatFs(Environment.getDataDirectory().path)
            return Snapshot(m.freePct, m.avail, st.availableBytes, st.totalBytes, QuickScan.batteryTemp(ctx), QuickScan.thermalStatus(ctx))
        }
    }
}
