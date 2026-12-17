package com.devicecare.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText

import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onAllNodesWithText
import com.devicecare.app.ui.Sec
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

    private fun open(sec: Sec) {
        rule.onNode(hasScrollAction(), useUnmergedTree = false).performScrollToNode(hasText(sec.title))
        rule.onNodeWithText(sec.title).performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText(sec.title)[0].assertIsDisplayed()
        back()
        rule.onNodeWithText("حارس الجهاز").assertIsDisplayed()
    }

    @Test
    fun homeAndAllFiveSectionsOpen() {
        rule.onNodeWithText("حارس الجهاز").assertIsDisplayed()
        Sec.entries.forEach { open(it) }
    }

    @Test
    fun permissionsScreenOpens() {
        rule.onNodeWithText("اضغط لمنح الصلاحيات وتفعيل كل الميزات").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("الصلاحيات").assertIsDisplayed()
    }
}
