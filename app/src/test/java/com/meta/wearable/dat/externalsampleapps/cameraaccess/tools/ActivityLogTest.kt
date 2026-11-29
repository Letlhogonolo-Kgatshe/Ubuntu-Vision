package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "What Ubuntu Vision did": cap, age limit, ordering, redaction and saving. */
class ActivityLogTest {
    private var now = 1_800_000_000_000L
    private var saved: String? = null
    private fun book() = ActivityLogBook(clock = { now }, persist = { saved = it })

    @Test
    fun newestFirst() {
        val b = book()
        b.record("set_timer", "Gemini Live", ActivityOutcome.DONE, mapOf("seconds" to 600))
        now += 1_000
        b.record("note", "OpenAI", ActivityOutcome.DONE, mapOf("action" to "save"))
        now += 1_000
        b.record("calendar", "Claude", ActivityOutcome.FAILED)
        assertEquals(listOf("calendar", "note", "set_timer"), b.entries.value.map { it.tool })
    }

    @Test
    fun keepsAtMost500() {
        val b = book()
        repeat(ActivityLogBook.MAX_ENTRIES + 25) { i ->
            now += 1
            b.record("set_timer", "Gemini Live", ActivityOutcome.DONE, mapOf("seconds" to i))
        }
        val list = b.entries.value
        assertEquals(ActivityLogBook.MAX_ENTRIES, list.size)
        // The oldest 25 went; the newest stayed.
        assertEquals("seconds: 524", list.first().details)
        assertEquals("seconds: 25", list.last().details)
    }

    @Test
    fun dropsEntriesOlderThan30Days() {
        val b = book()
        b.record("note", "OpenAI", ActivityOutcome.DONE)
        now += ActivityLogBook.MAX_AGE_MS + 1
        b.record("set_timer", "OpenAI", ActivityOutcome.DONE)
        assertEquals(listOf("set_timer"), b.entries.value.map { it.tool })
    }

    @Test
    fun loadAppliesCapsAndSortsAndSurvivesBadJson() {
        val b = book()
        b.record("a", "x", ActivityOutcome.DONE)
        now += 10
        b.record("b", "x", ActivityOutcome.DUPLICATE)
        val json = saved!!

        val again = book()
        again.load(json)
        assertEquals(listOf("b", "a"), again.entries.value.map { it.tool })
        assertEquals(ActivityOutcome.DUPLICATE, again.entries.value.first().outcome)

        now += ActivityLogBook.MAX_AGE_MS + 100
        val later = book()
        later.load(json)
        assertTrue(later.entries.value.isEmpty())

        val broken = book()
        broken.load("{not json")
        assertTrue(broken.entries.value.isEmpty())
        broken.load("""[{"id":"1"}]""") // missing fields
        assertTrue(broken.entries.value.isEmpty())
        broken.load(null)
        assertTrue(broken.entries.value.isEmpty())
    }

    @Test
    fun clearEmptiesAndSaves() {
        val b = book()
        b.record("note", "OpenAI", ActivityOutcome.DONE)
        b.clear()
        assertTrue(b.entries.value.isEmpty())
        assertEquals("[]", saved)
    }

    @Test
    fun neverStoresWhatWasSaidOrWritten() {
        val b = book()
        val e = b.record(
            "note", "Gemini Live", ActivityOutcome.DONE,
            mapOf("action" to "save", "content" to "Buy milk and call Thabo on 082 123 4567", "tags" to "family"),
        )
        assertEquals("action: save · content: 39 chars · tags: 6 chars", e.details)
        val all = saved!!
        assertFalse(all.contains("milk"))
        assertFalse(all.contains("Thabo"))
        assertFalse(all.contains("4567"))
        assertFalse(all.contains("family"))
    }

    @Test
    fun safeKeysWithUnsafeValuesAreHidden() {
        // A long or odd value under a "safe" name is still only a length; so is a phone number.
        val details = ActivityLogBook.redactArgs(
            mapOf(
                "action" to "please text everyone I know right now",
                "to" to "0821234567",
                "mode" to "listen",
                "source" to "<script>",
            ),
        )
        assertEquals("action: 37 chars · mode: listen · source: 8 chars · to: 10 chars", details)
    }

    @Test
    fun notesAreRedactedAndShort() {
        val b = book()
        val e = b.record(
            "share_trip", "OpenAI", ActivityOutcome.FAILED, note = "HTTP 401 for key AIzaSyA1234567890abcdefghijklmnop and +27 82 123 4567. More text here.",
        )
        val note = e.note!!
        assertFalse(note.contains("AIza"))
        assertFalse(note.contains("4567"))
        assertFalse(note.contains("More text"))
        assertTrue(note.length <= 121)

        assertNull(ActivityLogBook.cleanNote("  "))
        assertEquals("a b", ActivityLogBook.cleanNote("a\nb"))
    }

    @Test
    fun plainSummaries() {
        assertEquals("Set a timer", ActivityLogBook.summary("set_timer", "seconds: 600"))
        assertEquals("Notes · save", ActivityLogBook.summary("note", "action: save · content: 3 chars"))
        assertEquals("Calendar", ActivityLogBook.summary("calendar", "action: 40 chars"))
        assertEquals("Some new tool", ActivityLogBook.label("some_new_tool"))
    }

    @Test
    fun toolAndSourceAreCleaned() {
        val e = book().record("execute\nforged line", "OpenClaw", ActivityOutcome.DONE, mapOf("task" to "send R500 to 0821234567"))
        assertFalse(e.tool.contains("\n"))
        assertEquals("task: 23 chars", e.details)
    }
}
