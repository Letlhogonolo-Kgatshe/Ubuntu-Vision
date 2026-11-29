package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.util.Log
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.AppLock
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.LockState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens
import com.meta.wearable.dat.externalsampleapps.cameraaccess.ui.WelcomeTourState
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI implementation check (docs/UI_CHECK.md): one run opens every main screen and Settings page and checks that the
 * key controls the README and CHANGELOG describe are there, by text or content description. Every miss is collected
 * and the test fails once at the end with the whole list (also logged, tag UiCheck).
 *
 * Look, don't touch: it only taps navigation (tabs, menu rows, Back). It never taps Talk, Ask, Start, Scan,
 * Download, Save, Delete, Allow or a voice command, so it sends no texts, starts no assistant or camera, downloads
 * nothing and changes no setting. Private screens are skipped while "Also lock private screens" would ask for a
 * fingerprint; the whole test is skipped while the app lock is showing.
 *
 * Run (phone connected, debug app and test APK installed):
 *   adb shell am instrument -w -e class com.meta.wearable.dat.externalsampleapps.cameraaccess.UiCheckTest \
 *     com.openvision.android.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4::class)
class UiCheckTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val misses = mutableListOf<String>()
    private val skipped = mutableListOf<String>()
    private var screen = "start"

    // ---- Matching ----

    /** Text or content description containing [s], ignoring case (section labels are drawn in capitals). */
    private fun has(s: String): SemanticsMatcher =
        hasText(s, substring = true, ignoreCase = true) or hasContentDescription(s, substring = true, ignoreCase = true)

    private fun exists(m: SemanticsMatcher) = rule.onAllNodes(m, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitFor(s: String, ms: Long = 5000): Boolean =
        runCatching { rule.waitUntil(ms) { exists(has(s)) }; true }.getOrDefault(false)

    /** Records a miss for each label not on the current screen. */
    private fun expect(vararg labels: String) {
        rule.waitForIdle()
        for (l in labels) {
            if (exists(has(l))) Log.i(TAG, "ok   [$screen] $l")
            else { Log.w(TAG, "MISS [$screen] $l"); misses += "[$screen] $l" }
        }
    }

    // ---- Navigation (tabs, rows, Back only) ----

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun tab(label: String) {
        rule.onAllNodes(hasText(label) and isTab).onFirst().performClick()
        rule.waitForIdle()
    }

    /** Taps the clickable row or button whose text (or content description) is exactly [label], scrolling to it first. */
    private fun tap(label: String): Boolean {
        val m = (hasText(label) or hasContentDescription(label)) and hasClickAction()
        if (rule.onAllNodes(m).fetchSemanticsNodes().isEmpty()) { misses += "[$screen] can't open \"$label\""; return false }
        val node = rule.onAllNodes(m).onFirst()
        runCatching { node.performScrollTo() } // not in a scrolling column: already on screen
        node.performClick()
        rule.waitForIdle()
        return true
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /** Opens [row] from a list (More or a Settings page), checks [labels] once [title] shows, then goes back. */
    private fun visit(row: String, title: String, vararg labels: String, private: Boolean = false) {
        screen = row
        if (private && PrivateScreens.mustAsk(rule.activity)) { skipped += "$row (asks for a fingerprint)"; return }
        if (!tap(row)) return
        if (!waitFor(title)) { misses += "[$row] screen title \"$title\" didn't show"; back(); return }
        expect(*labels)
        back()
    }

    // ---- The run ----

    @Test
    fun everyScreenHasItsKeyControls() {
        rule.waitForIdle()
        assumeTrue("App lock is showing: unlock the app first (or turn the lock off) and run again", AppLock.state.value == LockState.UNLOCKED)
        assumeTrue("The welcome tour is open: finish or skip it first", !WelcomeTourState.open.value)
        assertTrue("The tab bar didn't show", waitFor("Talk to Ubuntu Vision", 10_000))

        checkHome()
        checkPlan()
        checkLanguages()
        checkMoreMenu()
        checkSettingsPages()
        checkMoreScreens()
        checkWelcomeTour()

        Log.i(TAG, "Done: ${misses.size} missing, ${skipped.size} skipped")
        skipped.forEach { Log.i(TAG, "skipped: $it") }
        assertTrue("Missing on screen (${misses.size}):\n" + misses.joinToString("\n"), misses.isEmpty())
    }

    private fun checkHome() {
        tab("Home"); screen = "Home"
        expect("Home", "Plan", "Languages", "More", "Talk to Ubuntu Vision", "Your glasses", "Ask ",
            "Pick up where you left off", "Device health")
    }

    private fun checkPlan() {
        tab("Plan"); screen = "Plan"
        expect("Previous month", "Next month", "Add to this day")
        // Timer and Meals open from Plan's add sheet.
        for ((option, title, labels) in listOf(
            Triple("Timer", "One minute more", arrayOf("Timer", "One minute less", "Minutes, type a number", "Start", "Say it out loud")),
            Triple("Meal", "Scan a meal", arrayOf("Meals", "Barcode", "Goal", "This week")),
        )) {
            screen = "Plan > Add"
            if (!tap("Add to this day")) continue
            expect("Calendar event", "Timer", "Meal")
            screen = option
            if (!tap(option)) { back(); continue }
            if (waitFor(title)) expect(*labels) else misses += "[$option] screen didn't open"
            back()
        }
    }

    private fun checkLanguages() {
        tab("Languages"); screen = "Languages"
        expect("Languages", "Translate", "Swap languages", "Live interpreter", "Offline models",
            "Manage downloads in Offline & data", "Language coverage")
        screen = "Interpreter"
        if (tap("Live interpreter") && waitFor("You speak")) {
            expect("Interpreter", "You speak", "They speak", "Take turns", "Listen (captions)")
            back()
        } else misses += "[Interpreter] didn't open"
    }

    private fun checkMoreMenu() {
        tab("More"); screen = "More"
        expect("Settings", "Search settings", "AI & voice", "Accessibility & display", "Phone tools & alerts",
            "Safety & privacy", "Offline & data", "Your things and help", "What can I say?", "Replay the welcome tour",
            "Conversation history", "What Ubuntu Vision did", "Memory", "Meetings", "Grocery trolley", "Photos",
            "Your documents", "Advanced", "Reset all settings", "Ubuntu Vision ")
    }

    private fun checkSettingsPages() {
        tab("More")
        visit("AI & voice", "AI backend",
            "Gemini Live", "OpenAI", "Claude", "OpenClaw", "Offline brain", "Your instructions", "Voice")
        visit("Accessibility & display", "Captions & cues",
            "Live captions", "Tones", "Vibration", "Appearance", "Auto, follow the phone", "Light", "Dark", "Colour",
            "Assistive mode")
        visit("Phone tools & alerts", "Weather warnings",
            "Alerts", "Permissions", "Timers and Pomodoro", "Reminders at a time", "Location reminders", "Weather warnings",
            "Read notifications aloud", "Daily summary")
        visit("Safety & privacy", "Also lock private screens",
            "Emergency contact", "App lock", "Lock Ubuntu Vision", "Also lock private screens", "Known faces", "Camera",
            "Send video to the AI", "Share view to a browser", "Data saver is in Offline & data", "Back up my data",
            "Restore from a backup", "Delete all my data")
        visit("Offline & data", "Offline packs",
            "Data saver", "On mobile data", "Always", "Never", "Offline packs", "Natural voices", "Offline translator", "Offline brain")
        // Daily summary opens from Phone tools & alerts.
        screen = "Phone tools & alerts"
        if (tap("Phone tools & alerts") && waitFor("Weather warnings")) {
            visit("Daily summary", "Add your own", "Daily summary", "Location for the weather")
            back()
        }
    }

    private fun checkMoreScreens() {
        tab("More")
        visit("What can I say?", "Search commands", "What can I say?")
        visit("Grocery trolley", "Add an item",
            "Trolley", "So far", "Scan an item", "Check my change", "Add to trolley")
        visit("Meetings", "Meetings")
        visit("Photos", "Photos")
        visit("Conversation history", "History", "History", private = true)
        visit("What Ubuntu Vision did", "What Ubuntu Vision did", private = true)
        visit("Memory", "Memories", private = true)
        visit("Your documents", "Your documents", private = true)
    }

    /** The tour only shows (in memory) and is closed with Skip tour, which marks it seen: it already was. */
    private fun checkWelcomeTour() {
        screen = "Welcome tour"
        rule.runOnUiThread { WelcomeTourState.replay() }
        if (waitFor("Skip tour")) {
            expect("Step 1 of", "Dumela. I'm Ubuntu Vision.", "Get started")
            tap("Skip tour")
        } else misses += "[Welcome tour] didn't open"
    }

    private companion object { const val TAG = "UiCheck" }
}
