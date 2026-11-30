package com.gramly.app

import android.util.Log
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ShotsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val dev = UiDevice.getInstance(inst)
    private fun sh(cmd: String) {
        val pfd = inst.uiAutomation.executeShellCommand(cmd)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
    }
    private var n = 0

    private fun settle(ms: Long = 1200) {
        Thread.sleep(ms)
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        settle()
        sh("screencap -p /data/local/tmp/shots/%02d_%s.png".format(++n, name))
    }

    private fun step(name: String, block: () -> Unit) {
        try { block() } catch (e: Throwable) {
            Log.e("SHOTS", "$name failed: $e")
            try { rule.onRoot().printToLog("SHOTS_TREE_$name") } catch (_: Throwable) {}
        }
        shot(name)
    }

    private fun waitText(t: String, ms: Long = 20_000) =
        rule.waitUntil(ms) { rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty() }

    private fun tapText(t: String) {
        val n = rule.onAllNodesWithText(t)[0]
        try { n.performScrollTo() } catch (_: Throwable) {}
        n.performClick()
    }
    private fun tapDesc(d: String) { rule.onAllNodesWithContentDescription(d)[0].performClick() }
    private fun input(label: String, v: String) { rule.onNodeWithText(label).performTextInput(v) }
    private fun kbVisible(): Boolean = try {
        rule.activity.window.decorView.rootWindowInsets?.isVisible(android.view.WindowInsets.Type.ime()) == true
    } catch (e: Throwable) { false }
    private fun hideKb() { if (kbVisible()) { dev.pressBack(); settle(500) } }
    private fun overlayOpen() = rule.onAllNodesWithContentDescription("الرئيسية").fetchSemanticsNodes().isEmpty()
    private fun back() { hideKb(); if (overlayOpen()) { dev.pressBack(); settle(600) } }

    @Test
    fun capture() {
        sh("rm -rf /data/local/tmp/shots"); sh("mkdir -p /data/local/tmp/shots")
        step("login") { waitText("تسجيل الدخول") }
        step("forgot_password") {
            tapText("هل نسيت كلمة السر؟"); waitText("استعادة الحساب")
            input("اسم المستخدم", "nour.art"); input("البريد الإلكتروني", "name@example.com")
        }
        step("signup") {
            tapText("العودة إلى تسجيل الدخول"); waitText("إنشاء حساب جديد"); tapText("إنشاء حساب جديد")
            waitText("التسجيل")
            input("البريد الإلكتروني", "karrar.ahmed@example.com")
            input("رقم الهاتف (اختياري)", "07701234567")
            input("الاسم الكامل", "كرار أحمد")
            input("اسم المستخدم", "karrar.ahmed")
            input("كلمة السر (6 أحرف على الأقل)", "Gramly#2026")
        }
        step("home") {
            tapText("التسجيل"); waitText("أضف قصة", 30_000)
            Thread.sleep(2500)
        }
        step("comments") { tapDesc("تعليق"); waitText("التعليقات", 8000) }
        if (rule.onAllNodesWithText("التعليقات").fetchSemanticsNodes().isNotEmpty()) { dev.pressBack(); settle(700) }
        step("home_scrolled") { rule.onRoot().performTouchInput { swipeUp() } }
        step("home_top") { rule.onRoot().performTouchInput { swipeDown() } }
        step("menu") { tapDesc("القائمة"); waitText("المحفوظات", 5000) }
        if (rule.onAllNodesWithText("المحفوظات").fetchSemanticsNodes().isNotEmpty()) { dev.pressBack(); settle(500) }
        step("story") { dev.click(742, 302); Thread.sleep(1500) }
        back()
        step("search") { tapDesc("بحث") }
        step("search_results") { rule.onNode(hasSetTextAction()).performTextInput("nour"); Thread.sleep(800); hideKb() }
        step("other_profile") { tapText("nour.art"); Thread.sleep(1200) }
        step("reels") { tapDesc("الرئيسية"); tapDesc("القائمة"); tapText("ريلز") }
        back()
        step("create") {
            tapDesc("إنشاء")
            input("اكتب وصفا...", "أول منشور لي على التطبيق، يوم جميل في بغداد")
            input("إضافة موقع", "بغداد")
            hideKb()
        }
        step("home_after_post") { tapText("مشاركة"); waitText("@karrar.ahmed"); Thread.sleep(1500) }
        step("profile") { tapDesc("الملف الشخصي") }
        step("profile_reels") { tapText("ريلز") }
        step("edit_profile") { tapText("تعديل الملف الشخصي") }
        back()
        step("settings") { tapDesc("الإعدادات") }
        back()
        step("messages") { tapDesc("الرسائل") }
        step("chat") {
            tapText("مراسلة"); Thread.sleep(800)
            rule.onNode(hasSetTextAction()).performTextInput("مرحبا، هل أنت متاح غدا؟")
            tapDesc("إرسال"); Thread.sleep(3500); hideKb()
        }
        back()
        step("notifications") { tapDesc("الرئيسية"); tapDesc("الإشعارات") }
    }
}
