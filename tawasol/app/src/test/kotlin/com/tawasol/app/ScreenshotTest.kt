package com.tawasol.app

import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [34])
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File(System.getProperty("shotdir") ?: "/tmp/tawasol-shots").also { it.mkdirs() }

    private fun shot(name: String) {
        val v = rule.activity.window.decorView
        val w = v.width.takeIf { it > 0 } ?: 1170
        val h = v.height.takeIf { it > 0 } ?: 2532
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(out, "$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun welcome() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { WelcomeScreen({ }) } }
        rule.mainClock.advanceTimeBy(1500)
        shot("1_welcome")
    }

    private fun auth(name: String, st: AuthStep) {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { AuthFlow(st, {}, {}, {}) } }
        rule.mainClock.advanceTimeBy(600)
        shot(name)
    }
    @Test fun login() = auth("2_login", AuthStep.LOGIN)
    @Test fun signup() = auth("2_signup", AuthStep.SIGNUP)
    @Test fun recovery() = auth("2_recovery", AuthStep.RECOVERY)

    @Test fun forgot1() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { ForgotFlow({}, {}, startAt = 0, startEmail = "sara@example.com") } }
        rule.mainClock.advanceTimeBy(600)
        shot("3_forgot1")
    }

    @Test fun forgot2() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { ForgotFlow({}, {}, startAt = 1, startEmail = "sara@example.com") } }
        rule.mainClock.advanceTimeBy(600)
        shot("3_forgot2")
    }

    @Test fun forgot3() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { ForgotFlow({}, {}, startAt = 2, startEmail = "sara@example.com") } }
        rule.mainClock.advanceTimeBy(600)
        shot("3_forgot3")
    }

    @Test fun home() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { HomeScreen(User("سارة", "sara@example.com"), {}) } }
        rule.mainClock.advanceTimeBy(800)
        shot("4_home")
        for ((i, name) in listOf("بحث" to "5_search", "الرسائل" to "6_messages", "حسابي" to "7_profile").withIndex()) {
            rule.onNodeWithContentDescription(name.first).performClick()
            rule.mainClock.advanceTimeBy(1200)
            shot(name.second)
        }
    }
}
