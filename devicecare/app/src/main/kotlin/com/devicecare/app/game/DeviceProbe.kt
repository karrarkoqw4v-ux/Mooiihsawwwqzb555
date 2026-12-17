package com.devicecare.app.game

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Build
import android.view.Display
import com.devicecare.app.engine.DeviceProfile
import com.devicecare.app.perf.QuickScan

/** Reads the real specs of this device (RAM, cores, screen modes, GPU, heat). */
object DeviceProbe {
    @Volatile private var gpu: String? = null

    /** GL renderer string via a 1x1 offscreen EGL context. Call from a background thread. */
    fun gpuName(): String {
        gpu?.let { return it }
        var name = ""
        try {
            val d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val v = IntArray(2)
            EGL14.eglInitialize(d, v, 0, v, 1)
            val attr = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE,
            )
            val cfg = arrayOfNulls<EGLConfig>(1)
            val n = IntArray(1)
            EGL14.eglChooseConfig(d, attr, 0, cfg, 0, 1, n, 0)
            val c = EGL14.eglCreateContext(d, cfg[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
            val s = EGL14.eglCreatePbufferSurface(d, cfg[0], intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
            EGL14.eglMakeCurrent(d, s, s, c)
            name = GLES20.glGetString(GLES20.GL_RENDERER) ?: ""
            EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(d, s)
            EGL14.eglDestroyContext(d, c)
            EGL14.eglTerminate(d)
        } catch (e: Throwable) {
            // GPU name stays unknown; the planner copes with that
        }
        gpu = name
        return name
    }

    fun supportedHz(ctx: Context): List<Float> {
        val dm = ctx.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = dm.getDisplay(Display.DEFAULT_DISPLAY) ?: return listOf(60f)
        val cur = display.mode
        val hz = display.supportedModes
            .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
            .map { Math.round(it.refreshRate).toFloat() }
            .distinct().sorted()
        return hz.ifEmpty { listOf(Math.round(cur.refreshRate).toFloat()) }
    }

    fun soc(): String {
        val parts = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            if (Build.SOC_MANUFACTURER.isNotBlank() && Build.SOC_MANUFACTURER != Build.UNKNOWN) parts.add(Build.SOC_MANUFACTURER)
            if (Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != Build.UNKNOWN) parts.add(Build.SOC_MODEL)
        }
        if (parts.isEmpty()) parts.add(Build.HARDWARE)
        return parts.joinToString(" ")
    }

    fun profile(ctx: Context): DeviceProfile {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return DeviceProfile(
            ramMb = mi.totalMem / (1024 * 1024),
            cores = Runtime.getRuntime().availableProcessors(),
            supportedHz = supportedHz(ctx),
            gpuName = gpuName(),
            socName = soc(),
            thermalStatus = QuickScan.thermalStatus(ctx),
            batteryTempC = QuickScan.batteryTemp(ctx),
        )
    }
}
