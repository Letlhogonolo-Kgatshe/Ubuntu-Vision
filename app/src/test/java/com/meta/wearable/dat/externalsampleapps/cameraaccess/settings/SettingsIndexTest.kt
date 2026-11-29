package com.meta.wearable.dat.externalsampleapps.cameraaccess.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsIndexTest {
    private fun titles(q: String) = SettingsIndex.search(q).map { it.title }

    @Test fun findsByTitleAndByEverydayWords() {
        assertEquals("App lock", titles("app lock").first())
        assertTrue("fingerprint", "App lock" in titles("fingerprint"))
        assertTrue("dark mode", "Theme and colours" in titles("dark mode"))
        assertTrue("bigger font", "Text size" in titles("bigger"))
        assertTrue("puck", "Gemini's voice" in titles("puck"))
        assertTrue("sarah", "Assistant voice" in titles("sarah"))
        assertTrue("backup", "Back up or restore my data" in titles("backup"))
        assertTrue("sos", "Emergency contact" in titles("sos"))
    }

    @Test fun everyWordMustMatchAndTitleMatchesComeFirst() {
        assertTrue(titles("gemini zzz").isEmpty())
        assertEquals("Delete all my data", titles("delete").first())
        assertTrue(titles("   ").isEmpty())
        // Word starts only: "lock" must not find Assistive mode through "clock directions".
        assertEquals(listOf("App lock"), titles("lock"))
    }

    @Test fun everyEntryPointsSomewhereReal() {
        // Settings is split into one file per page (28 Nov): read them all.
        val screen = File("src/main/java/com/meta/wearable/dat/externalsampleapps/cameraaccess/ui").listFiles()!!
            .filter { it.name.startsWith("Settings") && it.extension == "kt" }.joinToString(" ") { it.readText() }
        val pages = setOf("ai", "voice", "access", "tools", "privacy", "data")
        val screens = setOf("history", "activity", "memory", "meetings", "photos", "documents", "commands", "dailySummary", "welcomeTour", "trolley")
        SettingsIndex.entries.forEach { e ->
            assertTrue("${e.title}: page or screen", (e.page in pages) xor (e.opens in screens))
            e.section?.let { assertTrue("${e.title}: section \"$it\" exists", screen.contains("Section(\"$it\"")) }
        }
    }
}
