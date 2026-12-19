package com.devicecare.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private fun app(
        pkg: String = "x.y",
        system: Boolean = false,
        installer: String? = "com.android.vending",
        perms: Set<String> = emptySet(),
        launcher: Boolean = true,
        a11y: Boolean = false,
        admin: Boolean = false,
        notif: Boolean = false,
        target: Int = 34,
    ) = AppFacts(pkg, pkg, system, installer, target, launcher, perms, a11y, admin, notif)

    @Test fun systemAppsAreNeverFlagged() {
        val v = RiskScorer.score(app(system = true, a11y = true, admin = true))
        assertEquals(Level.SAFE, v.level)
    }

    @Test fun plainStoreAppIsSafe() {
        assertEquals(Level.SAFE, RiskScorer.score(app()).level)
    }

    @Test fun sideloadedAccessibilitySmsAppIsHigh() {
        val v = RiskScorer.score(
            app(installer = null, a11y = true, perms = setOf("android.permission.READ_SMS"))
        )
        assertEquals(Level.HIGH, v.level)
        assertTrue(v.findings.any { it.code == "sms_combo" })
    }

    @Test fun hiddenAppWithSensitivePermissionIsFlagged() {
        val v = RiskScorer.score(app(launcher = false, perms = setOf("android.permission.CAMERA")))
        assertTrue(v.findings.any { it.code == "hidden" })
        assertTrue(v.level != Level.SAFE)
    }

    @Test fun legacyTargetSdkIsReported() {
        val v = RiskScorer.score(app(target = 19, installer = null))
        assertTrue(v.findings.any { it.code == "legacy" })
    }

    @Test fun doubleExtensionIsRisky() {
        assertNotNull(JunkClassifier.reasonRisky("invoice.pdf.apk"))
        assertEquals(JunkType.RISKY, JunkClassifier.classifyFile("Download/photo.jpg.exe", 10))
        assertNull(JunkClassifier.reasonRisky("holiday.jpg"))
    }

    @Test fun classifiesTempTrashAndThumbs() {
        assertEquals(JunkType.TEMP, JunkClassifier.classifyFile("Download/a.tmp", 5))
        assertEquals(JunkType.PARTIAL, JunkClassifier.classifyFile("Download/a.crdownload", 5))
        assertEquals(JunkType.TRASH, JunkClassifier.classifyFile("Pictures/.trashed-1700000000-IMG_1.jpg", 5))
        assertEquals(JunkType.TRASH, JunkClassifier.classifyFile("LOST.DIR/f1", 5))
        assertEquals(JunkType.THUMBS, JunkClassifier.classifyFile("DCIM/.thumbnails/1234", 5))
        assertEquals(JunkType.APK, JunkClassifier.classifyFile("Download/app.apk", 5))
        assertEquals(JunkType.LOG, JunkClassifier.classifyFile("Documents/x.log", 5))
        assertEquals(JunkType.LARGE, JunkClassifier.classifyFile("Movies/big.mkv", 200L * 1024 * 1024))
    }

    @Test fun leavesNormalFilesAndAndroidFolderAlone() {
        assertNull(JunkClassifier.classifyFile("DCIM/Camera/IMG_1.jpg", 3_000_000))
        assertNull(JunkClassifier.classifyFile("Android/data/com.foo/cache/a.tmp", 5))
        assertTrue(JunkClassifier.isProtected("Android/obb/com.game"))
        assertTrue(JunkClassifier.isProtected(""))
    }

    @Test fun formatsBytes() {
        assertEquals("512 B", Fmt.rawBytes(512))
        assertEquals("1.0 KB", Fmt.rawBytes(1024))
        assertEquals("1.5 MB", Fmt.rawBytes(1_572_864))
        assertEquals(50, Fmt.percent(50, 100))
        assertEquals(0, Fmt.percent(1, 0))
    }

    private fun dev(ram: Long = 8192, hz: List<Float> = listOf(60f, 120f), gpu: String = "Adreno (TM) 740", temp: Float = 33f, thermal: Int = 0) =
        DeviceProfile(ram, 8, hz, gpu, "SoC", thermal, temp)

    @Test fun gpuTiers() {
        assertEquals(4, GamePlanner.gpuTier("Adreno (TM) 740"))
        assertEquals(2, GamePlanner.gpuTier("Adreno (TM) 618"))
        assertEquals(0, GamePlanner.gpuTier("Adreno (TM) 506"))
        assertEquals(3, GamePlanner.gpuTier("Mali-G78 MC14"))
        assertEquals(-1, GamePlanner.gpuTier("Unknown"))
    }

    @Test fun flagshipGetsHighRefresh() {
        val r = GamePlanner.plan(dev())
        assertEquals(120f, r.refreshHz)
        assertTrue(r.targetFps >= 90)
    }

    @Test fun weakDeviceGetsSmoothPresetAnd30Fps() {
        val r = GamePlanner.plan(dev(ram = 2048, hz = listOf(60f), gpu = "Adreno (TM) 506").copy(cores = 4))
        assertEquals(30, r.targetFps)
        assertEquals("سلس", r.preset)
    }

    @Test fun hotDeviceLowersFrameRate() {
        val cool = GamePlanner.plan(dev())
        val hot = GamePlanner.plan(dev(temp = 44f, thermal = 3))
        assertTrue(hot.targetFps < cool.targetFps)
        assertTrue(hot.refreshHz <= 90f)
    }

    @Test fun quickScoringRanksBackgroundHogsFirst() {
        val min = 60_000L
        val hog = AppActivity("hog", "Hog", 0, 120 * min, 500L * 1024 * 1024, 0)
        val calm = AppActivity("calm", "Calm", 10 * min, 0, 1024, 0)
        val r = QuickScoring.rank(listOf(calm, hog), 360 * min)
        assertEquals(1, r.size)
        assertEquals("hog", r[0].activity.pkg)
        assertTrue(r[0].canStop)
    }

    @Test fun healthScoreIsHighWhenEverythingIsFine() {
        val h = HealthScore.compute(45, 50, 33f, 0)
        assertEquals(100, h.score)
        assertTrue(h.tips.isEmpty())
    }

    @Test fun healthScoreDropsAndExplainsProblems() {
        val h = HealthScore.compute(6, 4, 46f, 3)
        assertTrue(h.score <= 15)
        assertEquals(3, h.tips.size)
        val mid = HealthScore.compute(20, 15, 39f, 0)
        assertEquals(100 - 10 - 10 - 8, mid.score)
    }

    @Test fun heatUsesTheWorseOfTempAndThermalStatus() {
        assertEquals(75, HealthScore.compute(50, 50, 30f, 3).score)
        assertEquals(80, HealthScore.compute(50, 50, 41.5f, 1).score)
    }
}
