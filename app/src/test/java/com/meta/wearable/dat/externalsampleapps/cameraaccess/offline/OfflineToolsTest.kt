package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineToolsTest {
    @Test fun onlyTheSimplePhoneTools() =
        assertEquals(listOf("timer_or_reminder", "notes", "calendar"), OfflineTools.NAMES)

    @Test fun timersAndRemindersAllowed() {
        assertNull(OfflineTools.blockReason("timer_or_reminder", "timer", null))
        assertNull(OfflineTools.blockReason("timer_or_reminder", "Pomodoro", null))
        assertNull(OfflineTools.blockReason("timer_or_reminder", "reminder", null))
        assertNull(OfflineTools.blockReason("timer_or_reminder", null, null))
        assertNotNull(OfflineTools.blockReason("timer_or_reminder", "place", null))
    }

    @Test fun calendarIsReadOnly() {
        assertNull(OfflineTools.blockReason("calendar", null, "today"))
        assertNull(OfflineTools.blockReason("calendar", null, "Upcoming"))
        assertNotNull(OfflineTools.blockReason("calendar", null, "add"))
        assertNotNull(OfflineTools.blockReason("calendar", null, null))
    }

    @Test fun notesNeverDeleteOrForget() {
        assertNull(OfflineTools.blockReason("notes", "note", "save"))
        assertNull(OfflineTools.blockReason("notes", "note", "search"))
        assertNull(OfflineTools.blockReason("notes", "memory", "remember"))
        assertNull(OfflineTools.blockReason("notes", "memory", "recall"))
        assertNotNull(OfflineTools.blockReason("notes", "note", "delete"))
        assertNotNull(OfflineTools.blockReason("notes", "memory", "forget"))
    }

    @Test fun otherToolsRefused() {
        assertNotNull(OfflineTools.blockReason("sos", null, null))
        assertNotNull(OfflineTools.blockReason("share_trip", null, "start"))
    }

    @Test fun descriptionsAreSmallAndWellFormed() {
        assertEquals(OfflineTools.NAMES, OfflineTools.DESCRIPTIONS.keys.toList())
        OfflineTools.DESCRIPTIONS.forEach { (name, json) ->
            assertTrue(json.startsWith("{\"name\":\"$name\""))
            assertEquals("braces in $name", json.count { it == '{' }, json.count { it == '}' })
            assertEquals("brackets in $name", json.count { it == '[' }, json.count { it == ']' })
            assertEquals("quotes in $name", 0, json.count { it == '"' } % 2)
            assertFalse(json.contains("place"))
        }
        // Read before every first word and inside a 2,048-token context: keep all three under about 550 tokens.
        val total = OfflineTools.DESCRIPTIONS.values.sumOf { it.length } + OfflineTools.PROMPT_LINE.length
        assertTrue("tool text is $total chars", total < 2200)
    }

    @Test fun statusLines() {
        assertEquals("Reading your calendar", OfflineTools.status("calendar"))
        assertEquals("Checking your notes", OfflineTools.status("notes"))
    }
}
