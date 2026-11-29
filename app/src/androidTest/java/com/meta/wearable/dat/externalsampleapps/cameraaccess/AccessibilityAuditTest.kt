package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.Parameters
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage
import java.io.File
import java.util.Locale
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UX audit (not a pass/fail test): walks the main screens and runs Google's Accessibility Test Framework
 * (the engine behind Accessibility Scanner) on each, with a screenshot for contrast checks. Results go to
 * <app external files>/atf_results.tsv: screen, check, result type, element class, text, bounds, message.
 *
 *   adb shell am instrument -w -e class com.meta.wearable.dat.externalsampleapps.cameraaccess.AccessibilityAuditTest com.openvision.android.test/androidx.test.runner.AndroidJUnitRunner
 *
 * Navigation follows the 0.12 tabs (Home, Plan, Languages, More); the camera screen isn't opened (it would start
 * the camera). For pass/fail checks of each screen's controls see UiCheckTest.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityAuditTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(inst)
    private val ctx = inst.targetContext
    private val out = StringBuilder()

    private fun scan(screen: String) {
        device.waitForIdle(); Thread.sleep(1200)
        val ua = inst.uiAutomation
        val root = ua.rootInActiveWindow ?: return
        val shot = ua.takeScreenshot() ?: return
        val hierarchy = AccessibilityHierarchyAndroid.newBuilder(root, ctx).build()
        val params = Parameters().apply { putScreenCapture(BitmapImage(shot)) }
        for (check in AccessibilityCheckPreset.getAccessibilityHierarchyChecksForPreset(AccessibilityCheckPreset.LATEST)) {
            for (r in check.runCheckOnHierarchy(hierarchy, null, params)) {
                val e = r.element
                val text = (e?.text?.toString() ?: e?.contentDescription?.toString() ?: "").replace(Regex("\\s+"), " ").take(60)
                out.append(listOf(screen, check.javaClass.simpleName, r.type.name, e?.className ?: "", text,
                    e?.boundsInScreen?.toString() ?: "", r.getMessage(Locale.ENGLISH).toString().replace(Regex("\\s+"), " ").take(240)).joinToString("\t")).append('\n')
            }
        }
    }

    private fun tapText(t: String, contains: Boolean = false): Boolean {
        val sel = if (contains) By.textContains(t) else By.text(t)
        val o = device.wait(Until.findObject(sel), 4000) ?: return false
        o.click(); return true
    }

    private fun back() { device.pressBack(); device.waitForIdle(); Thread.sleep(600) }

    private fun scrollDown() { device.swipe(540, 1900, 540, 600, 30); Thread.sleep(700) }

    /** Fresh start on Home, so one screen's state can't break the next. */
    private fun relaunch() {
        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        device.wait(Until.hasObject(By.desc("Talk to Ubuntu Vision")), 8000)
    }

    /** Relaunches and opens a tab of the floating bar. */
    private fun openTab(label: String): Boolean { relaunch(); return tapText(label) }

    private fun openSettings(): Boolean =
        openTab("More") && device.wait(Until.hasObject(By.text("AI & voice")), 4000)

    @Test
    fun auditMainScreens() {
        relaunch(); scan("home")
        if (openTab("Plan")) scan("plan")
        if (openTab("Languages")) { scan("languages"); scrollDown(); scan("languages_2") }
        if (openTab("Languages") && tapText("Live interpreter")) scan("interpreter")
        if (openSettings()) { scan("settings_menu"); scrollDown(); scan("settings_menu_bottom") }
        for ((title, name) in listOf("AI & voice" to "page_ai", "Accessibility & display" to "page_access",
                "Phone tools & alerts" to "page_tools", "Safety & privacy" to "page_privacy", "Offline & data" to "page_data")) {
            if (openSettings() && tapText(title)) { scan(name); scrollDown(); scan("${name}_2") }
        }
        // Private screens (history, memory) are left out: with "Also lock private screens" they ask for a fingerprint.
        for ((title, name) in listOf("Meetings" to "meetings", "Grocery trolley" to "trolley", "What can I say?" to "commands")) {
            if (openSettings()) { scrollDown(); if (tapText(title)) scan(name) }
        }
        File(ctx.getExternalFilesDir(null), "atf_results.tsv").writeText(out.toString())
    }
}
