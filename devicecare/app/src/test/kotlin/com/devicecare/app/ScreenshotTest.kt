package com.devicecare.app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.drawToBitmap
import androidx.lifecycle.ViewModelProvider
import com.devicecare.app.core.Perm
import com.devicecare.app.engine.*
import com.devicecare.app.game.BoostInfo
import com.devicecare.app.game.BoostState
import com.devicecare.app.game.GameApp
import com.devicecare.app.perf.MemSnap
import com.devicecare.app.perf.QuickResult
import com.devicecare.app.perf.Snapshot
import com.devicecare.app.storage.AppSize
import com.devicecare.app.storage.FoundFile
import com.devicecare.app.apps.ScannedApp
import com.devicecare.app.ui.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders every screen with realistic DEMO data into PNGs (docs/screens). These are Robolectric
 * renders of the real Compose UI, not photos of a phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val ctx get() = rule.activity
    private val app get() = rule.activity.application as Application
    private val allPerms = Perm.entries.toSet()
    private val MB = 1024L * 1024

    private fun show(name: String, content: @Composable () -> Unit, prepare: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent { DeviceCareTheme { content() } }
        rule.mainClock.advanceTimeBy(300)
        Thread.sleep(400)
        rule.runOnIdle { prepare() }
        repeat(40) { rule.mainClock.advanceTimeBy(100) }
        var bmp: android.graphics.Bitmap? = null
        rule.runOnUiThread { bmp = rule.activity.window.decorView.drawToBitmap() }
        val out = File("../docs/screens").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun <T : androidx.lifecycle.ViewModel> vm(cls: Class<T>, key: String? = null, factory: ViewModelProvider.Factory? = null): T {
        val p = if (factory != null) ViewModelProvider(rule.activity, factory) else ViewModelProvider(rule.activity)
        return if (key != null) p[key, cls] else p[cls]
    }

    private var composeVm: AppsViewModel? = null
    private val demoSnap = Snapshot(ramFreePct = 31, ramAvail = 2_400 * MB, storageFree = 42L * 1024 * MB, storageTotal = 128L * 1024 * MB, tempC = 36.5f, thermal = 0)
    private val weakSnap = Snapshot(ramFreePct = 9, ramAvail = 700 * MB, storageFree = 9L * 1024 * MB, storageTotal = 128L * 1024 * MB, tempC = 43f, thermal = 2)

    @Test fun home_good() = show("01_home", { HomeScreen(PermState(ctx, allPerms), demoSnap) {} })

    @Test fun home_bad() = show("02_home_needs_care", { HomeScreen(PermState(ctx, setOf(Perm.NOTIFICATIONS)), weakSnap) {} })

    @Test fun permissions() = show("03_permissions", { PermissionsScreen(PermState(ctx, setOf(Perm.ALL_FILES, Perm.NOTIFICATIONS, Perm.MEDIA))) {} })

    @Test fun apps() = show("04_apps", { composeVm = androidx.lifecycle.viewmodel.compose.viewModel(); AppsScreen {} }) {
        fun app(pkg: String, label: String, lvl: Level, score: Int, vararg f: String) = ScannedApp(
            AppFacts(pkg, label, false, null, 30, true, emptySet()),
            Verdict(lvl, score, f.mapIndexed { i, t -> Finding("f$i", 10, t) }), 12,
        )
        composeVm!!.results = listOf(
            app("com.fake.cleaner", "Super Cleaner Pro", Level.HIGH, 85, "يطلب خدمة إمكانية الوصول ويقدر يقرأ شاشتك", "نُصّب من خارج المتجر", "يظهر فوق التطبيقات الثانية"),
            app("com.fake.wallpaper", "Live Wallpapers HD", Level.MEDIUM, 48, "يقرأ إشعاراتك", "يطلب إذن الرسائل SMS"),
            app("com.fake.flash", "Flashlight Free", Level.LOW, 22, "يطلب أكثر من 25 صلاحية"),
            app("com.whatsapp", "WhatsApp", Level.SAFE, 0),
            app("com.google.maps", "Maps", Level.SAFE, 0),
        )
        println("APPSVM same=" + (composeVm === vm(AppsViewModel::class.java)))
    }

    @Test fun clean() = show("05_clean", { CleanScreen(PermState(ctx, allPerms)) {} }) {
        val vm = vm(JunkViewModel::class.java, "clean", JunkViewModel.Factory(app, listOf(JunkType.RISKY, JunkType.APK, JunkType.DUPLICATE, JunkType.LARGE, JunkType.EMPTY_DIR), true))
        vm.storageTotal = 128L * 1024 * MB
        vm.storageFree = 18L * 1024 * MB
        fun f(rel: String, mb: Long, t: JunkType, note: String? = null) = FoundFile("/storage/emulated/0/$rel", rel, mb * MB, t, note)
        val items = listOf(
            f("Download/photo.jpg.exe", 3, JunkType.RISKY, "امتداد مزدوج مشبوه"),
            f("Download/update_v3.apk", 74, JunkType.APK),
            f("Download/old_game.apk", 412, JunkType.APK),
            f("DCIM/Camera/IMG_2231.jpg", 5, JunkType.DUPLICATE, "نسخة مكررة"),
            f("WhatsApp/Media/VID-2024.mp4", 380, JunkType.LARGE),
            f("Movies/trip.mp4", 1210, JunkType.LARGE),
            f("Documents/empty", 0, JunkType.EMPTY_DIR),
        )
        vm.items = items
        vm.selected = items.filter { it.type.preselect }.map { it.path }.toSet()
        vm.phase = Phase.READY
        vm.caches = listOf(AppSize("com.zhiliaoapp", "TikTok", 1_800 * MB, 900 * MB, 200 * MB, false), AppSize("com.instagram", "Instagram", 640 * MB, 400 * MB, 150 * MB, false))
    }

    @Test fun quick() = show("06_quick", { QuickScreen(PermState(ctx, allPerms)) {} }) {
        vm(QuickViewModel::class.java).result = QuickResult(
            MemSnap(900 * MB, 6000 * MB, false), 9L * 1024 * MB, 128L * 1024 * MB, 42.5f, 2,
            listOf(
                Suspect(AppActivity("com.zhiliaoapp", "TikTok", 0, 0, 0, 0), 46, listOf("شغّال بالخلفية 1س 40د من آخر 6س", "سحب 310MB إنترنت بالخلفية", "كاشه 1.8GB"), true),
                Suspect(AppActivity("com.facebook.katana", "Facebook", 0, 0, 0, 0), 28, listOf("سحب 180MB إنترنت بالخلفية"), true),
            ),
            listOf("الرام فاضية قليل: سكّر التطبيقات اللي ما تحتاجها.", "الجهاز حار: خفف الرسوم أو حطه بمكان بارد."),
            emptyList(), 3800,
        )
    }

    @Test fun temp() = show("07_temp", { TempScreen(PermState(ctx, allPerms)) {} }) {
        val vm = vm(JunkViewModel::class.java, "temp", JunkViewModel.Factory(app, listOf(JunkType.TRASH, JunkType.TEMP, JunkType.PARTIAL, JunkType.THUMBS, JunkType.LOG), false))
        vm.storageTotal = 128L * 1024 * MB
        vm.storageFree = 42L * 1024 * MB
        fun f(rel: String, mb: Long, t: JunkType) = FoundFile("/storage/emulated/0/$rel", rel, mb * MB, t)
        val items = listOf(
            f("DCIM/.trashed-1712-IMG_1.jpg", 6, JunkType.TRASH), f("DCIM/.trashed-1712-VID_2.mp4", 220, JunkType.TRASH),
            f("Download/file.tmp", 14, JunkType.TEMP), f("Download/movie.mp4.crdownload", 96, JunkType.PARTIAL),
            f("DCIM/.thumbnails/1.jpg", 40, JunkType.THUMBS), f("Telegram/log.txt", 2, JunkType.LOG),
        )
        vm.items = items
        vm.selected = items.map { it.path }.toSet()
        vm.phase = Phase.READY
    }

    @Test fun game() = show("08_game", { GameScreen(PermState(ctx, allPerms), onBack = {}) }) {
        val vm = vm(GameViewModel::class.java)
        vm.games = listOf(GameApp("com.tencent.ig", "PUBG MOBILE", true), GameApp("com.activision.callofduty.shooter", "Call of Duty: Mobile", true), GameApp("com.supercell.clashofclans", "Clash of Clans", true))
        vm.selected = "com.tencent.ig"
        val p = DeviceProfile(8192, 8, listOf(60f, 90f, 120f), "Adreno (TM) 740", "Snapdragon 8 Gen 2", 0, 36.5f)
        vm.profile = p
        vm.rec = GamePlanner.plan(p)
    }

    @Test fun game_active() = show("09_game_focus_on", { GameScreen(PermState(ctx, allPerms), onBack = {}) }) {
        val vm = vm(GameViewModel::class.java)
        vm.games = listOf(GameApp("com.tencent.ig", "PUBG MOBILE", true))
        vm.selected = "com.tencent.ig"
        BoostState.flow.value = BoostInfo(active = true, pkg = "com.tencent.ig", gameSeen = true, tempC = 38.2f, killedApps = 17, freedBytes = 1_100 * MB, hz = 120f, vpn = true, dnd = true, liveHz = 118f, battery = 76, notes = listOf("تم إيقاف 17 تطبيق بالخلفية"))
    }

    @Test fun focus_settings() = show("10_focus_settings", { FocusSettingsScreen(PermState(ctx, allPerms)) {} })

    @Test fun settings() = show("11_settings", { SettingsScreen({}, {}) })
}
