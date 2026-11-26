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
 *   .\gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...AccessibilityAuditTest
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

    /** Fresh start on the welcome screen, so one screen's state can't break the next. */
    private fun relaunch() {
        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        device.wait(Until.hasObject(By.text("Start on Phone")), 8000)
    }

    private fun openSettings(): Boolean {
        relaunch()
        val gear = device.wait(Until.findObject(By.desc("Settings")), 4000) ?: return false
        gear.click(); return device.wait(Until.hasObject(By.text("AI & voice")), 4000)
    }

    @Test
    fun auditMainScreens() {
        relaunch(); scan("home")
        if (openSettings()) { scan("settings_menu"); scrollDown(); scan("settings_menu_bottom") }
        for ((title, name) in listOf("AI & voice" to "page_ai", "Accessibility & display" to "page_access",
                "Phone tools & alerts" to "page_tools", "Safety & privacy" to "page_privacy")) {
            if (openSettings() && tapText(title)) { scan(name); scrollDown(); scan("${name}_2") }
        }
        if (openSettings() && tapText("Languages & interpreter")) { scan("languages"); scrollDown(); scan("languages_2") }
        if (openSettings() && tapText("Languages & interpreter") && tapText("Live interpreter", contains = true)) scan("interpreter")
        for ((title, name) in listOf("Memory" to "memory", "Meetings" to "meetings", "Conversation history" to "history")) {
            if (openSettings() && tapText(title)) scan(name)
        }
        relaunch()
        if (tapText("Start on Phone")) { Thread.sleep(3000); scan("stream"); back() }
        File(ctx.getExternalFilesDir(null), "atf_results.tsv").writeText(out.toString())
    }
}
