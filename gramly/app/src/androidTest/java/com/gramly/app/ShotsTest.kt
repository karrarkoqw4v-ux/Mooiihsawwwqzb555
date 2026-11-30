package com.gramly.app

import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.gramly.app.ui.AppVM
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShotsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val dev = UiDevice.getInstance(inst)
    private var n = 0
    private val vm get() = ViewModelProvider(rule.activity)[AppVM::class.java]

    private fun sh(cmd: String) {
        val pfd = inst.uiAutomation.executeShellCommand(cmd)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
    }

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
    private fun tapLast(t: String) {
        val n = rule.onAllNodesWithText(t).onLast()
        try { n.performScrollTo() } catch (_: Throwable) {}
        n.performClick()
    }
    private fun tapDesc(d: String) { rule.onAllNodesWithContentDescription(d)[0].performClick() }
    private fun type(i: Int, v: String) { rule.onAllNodes(hasSetTextAction())[i].performTextInput(v) }

    private fun kbVisible(): Boolean = try {
        rule.activity.window.decorView.rootWindowInsets?.isVisible(android.view.WindowInsets.Type.ime()) == true
    } catch (e: Throwable) { false }
    private fun hideKb() { if (kbVisible()) { dev.pressBack(); settle(500) } }
    private fun overlayOpen() = vm.stack.isNotEmpty() || vm.commentsFor != null || vm.createMenu
    private fun back() { hideKb(); if (overlayOpen()) { dev.pressBack(); settle(600) } }

    @Test
    fun capture() {
        sh("rm -rf /data/local/tmp/shots"); sh("mkdir -p /data/local/tmp/shots")
        sh("screencap -p /data/local/tmp/shots/%02d_splash.png".format(++n))
        step("welcome") { waitText("ابدأ الآن") }
        step("onboarding_1") { tapText("ابدأ الآن"); waitText("اكتشف") }
        step("onboarding_2") { tapDesc("التالي") }
        step("onboarding_3") { tapDesc("التالي") }
        step("login") { tapDesc("التالي"); waitText("تسجيل الدخول") }
        step("forgot") { tapText("هل نسيت كلمة المرور؟"); waitText("استعادة الحساب") }
        step("signup") {
            tapDesc("رجوع"); waitText("إنشاء حساب"); tapText("إنشاء حساب"); settle(600)
            type(0, "كرار أحمد"); type(1, "karrar.ahmed"); type(2, "karrar.ahmed@example.com"); type(3, "07701234567"); type(4, "Karii#2026")
            hideKb()
        }
        step("verify") {
            tapLast("إنشاء حساب"); waitText("تحقق من حسابك")
            val t = rule.onNodeWithTag("demo_code").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
            val code = Regex("\\d{6}").find(t)!!.value
            type(0, code); hideKb()
        }
        step("setup_profile") {
            tapLast("تحقق"); waitText("إعداد الملف الشخصي")
            type(1, "مصور ومسافر، أحب الأماكن الهادئة"); hideKb()
        }
        step("home") { tapLast("متابعة"); waitText("قصتك", 30_000); Thread.sleep(2500) }
        step("comments") { tapDesc("تعليق"); waitText("التعليقات", 8000) }
        if (rule.onAllNodesWithText("التعليقات").fetchSemanticsNodes().isNotEmpty()) { dev.pressBack(); settle(700) }
        step("story") { dev.findObject(By.text("nour.art"))?.click(); Thread.sleep(1500) }
        back()
        step("home_scrolled") { rule.onRoot().performTouchInput { swipeUp() } }
        step("search") { tapDesc("بحث") }
        step("search_results") { type(0, "nour"); Thread.sleep(800); hideKb() }
        step("other_profile") { tapText("nour.art"); Thread.sleep(1200) }
        back()
        step("reels") { tapDesc("ريلز") }
        step("create_menu") { tapDesc("إنشاء"); waitText("مقطع ريلز", 8000) }
        step("create_post") {
            tapText("منشور"); waitText("نشر منشور")
            type(0, "أول منشور لي على التطبيق، يوم جميل في بغداد"); type(1, "بغداد"); hideKb()
        }
        step("home_after_post") { tapText("مشاركة"); waitText("@karrar.ahmed"); Thread.sleep(1500) }
        step("profile") { tapDesc("الملف الشخصي") }
        step("edit_profile") { tapText("تعديل الملف") }
        back()
        step("following") { tapText("يتابع") }
        back()
        step("settings") { tapDesc("الإعدادات") }
        step("privacy") { tapText("الخصوصية") }
        back()
        step("security") { tapText("الأمان") }
        back()
        step("notif_settings") { tapText("الإشعارات") }
        back()
        step("appearance") { tapText("المظهر") }
        back()
        step("about") { tapText("حول التطبيق") }
        back(); back()
        step("messages") { tapDesc("الرئيسية"); tapDesc("الرسائل") }
        step("chat") {
            tapText("مراسلة"); Thread.sleep(800)
            type(0, "مرحبا، هل أنت متاح غدا؟")
            tapDesc("إرسال"); Thread.sleep(3500); hideKb()
        }
        back(); back()
        step("notifications") { tapDesc("الإشعارات") }
        back()
        step("light_mode") {
            tapDesc("الملف الشخصي"); tapDesc("الإعدادات"); tapText("المظهر")
            rule.onAllNodes(isToggleable())[1].performClick()
        }
        step("light_settings") { back() }
        back()
        step("light_home") { tapDesc("الرئيسية") }
        step("light_profile") { tapDesc("الملف الشخصي") }
    }
}
