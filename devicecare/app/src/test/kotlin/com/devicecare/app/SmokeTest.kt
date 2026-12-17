package com.devicecare.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Launches the real MainActivity and opens every section, to catch crashes on start-up. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp")
class SmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun back() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun open(entry: String, title: String) {
        rule.onNodeWithText(entry).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(title).assertIsDisplayed()
        back()
        rule.onNodeWithText("حارس الجهاز").assertIsDisplayed()
    }

    @Test
    fun homeAndAllFiveSectionsOpen() {
        rule.onNodeWithText("حارس الجهاز").assertIsDisplayed()
        open("1. فحص التطبيقات غير المرغوبة", "فحص التطبيقات غير المرغوبة")
        open("2. تنظيف وتسريع شامل", "تنظيف وتسريع شامل")
        open("3. فحص التقطيع والحرارة", "فحص التقطيع والحرارة")
        open("4. الملفات المؤقتة والمحذوفة", "الملفات المؤقتة والمحذوفة")
        open("5. وضع التركيز على اللعبة", "وضع التركيز على اللعبة")
    }

    @Test
    fun permissionsScreenOpens() {
        rule.onNodeWithText("اضغط لمنح الصلاحيات وتفعيل كل الميزات").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("الصلاحيات").assertIsDisplayed()
    }
}
