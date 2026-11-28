package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.DailySummary.Item
import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.DailySummary.Part
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySummaryTest {
    private fun ids(items: List<Item>) = items.map { it.id }

    @Test fun defaultsMatchTheMockup() {
        val d = DailySummary.decode(null)
        assertEquals(listOf("weather", "calendar", "reminders", "meals", "markets", "news"), ids(d))
        assertEquals(listOf("weather", "calendar", "reminders", "meals"), ids(d.filter { it.on }))
        assertEquals(d, DailySummary.decode(""))
    }

    @Test fun saveAndLoadKeepsOrderStateAndOwnItems() {
        var items = DailySummary.move(DailySummary.DEFAULT, 4, 0) // markets first
        items = DailySummary.toggle(items, "markets", true)
        items = DailySummary.toggle(items, "weather", false)
        items = DailySummary.add(items, "Kaizer Chiefs score")
        val back = DailySummary.decode(DailySummary.encode(items))
        assertEquals(items, back)
        assertEquals("markets", back.first().id)
        assertTrue(back.last().isCustom)
        assertEquals("Kaizer Chiefs score", back.last().text)
    }

    @Test fun loadingSkipsJunkAndAddsNewParts() {
        val saved = "news\t1\t\nbogus\t1\tx\nweather\t0\nweather\t1\nown-1\t1\t\nown-2\t1\tLoad-shedding\nnot a line"
        val items = DailySummary.decode(saved)
        // news and weather in the saved order, the empty own item and unknown ids dropped, then missing parts.
        assertEquals(listOf("news", "weather", "own-2", "calendar", "reminders", "meals", "markets"), ids(items))
        assertFalse(items[1].on) // the first weather line wins
        assertTrue(items.first { it.id == "calendar" }.on) // missing parts come back with their default
    }

    @Test fun addingOwnItems() {
        val one = DailySummary.add(DailySummary.DEFAULT, "  Eskom\tload-shedding\nfor Soweto ")
        assertEquals("Eskom load-shedding for Soweto", one.last().text)
        assertTrue(one.last().on)
        assertSame(one, DailySummary.add(one, "   ")) // blank
        assertSame(one, DailySummary.add(one, "eskom LOAD-SHEDDING for soweto")) // repeat
        assertEquals(DailySummary.MAX_TEXT, DailySummary.add(one, "x".repeat(200)).last().text.length)

        var full = DailySummary.DEFAULT
        repeat(DailySummary.MAX_CUSTOM + 3) { full = DailySummary.add(full, "item $it") }
        assertEquals(DailySummary.MAX_CUSTOM, full.count { it.isCustom })
        assertEquals(full.map { it.id }.distinct().size, full.size)
    }

    @Test fun removingOnlyRemovesOwnItems() {
        val items = DailySummary.add(DailySummary.DEFAULT, "Water bill")
        val ownId = items.last().id
        assertEquals(DailySummary.DEFAULT, DailySummary.remove(items, ownId))
        assertEquals(items, DailySummary.remove(items, "weather"))
        // A freed id is reused without clashing.
        val again = DailySummary.add(DailySummary.add(DailySummary.remove(items, ownId), "A"), "B")
        assertEquals(again.map { it.id }.distinct().size, again.size)
    }

    @Test fun moving() {
        val d = DailySummary.DEFAULT
        assertEquals(listOf("calendar", "weather"), ids(DailySummary.move(d, 0, 1)).take(2))
        assertEquals("weather", DailySummary.move(d, 0, 99).last().id)
        assertSame(d, DailySummary.move(d, 7, 0))
        assertSame(d, DailySummary.move(d, 2, 2))
    }

    @Test fun planFollowsChoicesAndMarketsFlag() {
        val d = DailySummary.DEFAULT
        assertEquals(listOf("weather", "calendar", "reminders", "meals"), ids(DailySummary.plan(d)))
        assertEquals(listOf("weather", "calendar", "reminders", "meals", "markets"), ids(DailySummary.plan(d, marketsAsked = true)))
        val withMarkets = DailySummary.toggle(d, "markets", true)
        assertEquals(5, DailySummary.plan(withMarkets).size)
        assertFalse(DailySummary.plan(withMarkets, marketsAsked = false).any { it.part == Part.MARKETS })
        // Asked for markets when they're already on and early in the list: they stay where the user put them.
        val first = DailySummary.move(withMarkets, 4, 0)
        assertEquals("markets", DailySummary.plan(first, marketsAsked = true).first().id)
        assertEquals(1, DailySummary.plan(first, marketsAsked = true).count { it.part == Part.MARKETS })
    }

    @Test fun assembleFetchesInOrderAndSkipsEmpty() = runBlocking {
        var items = DailySummary.move(DailySummary.DEFAULT, 3, 0) // meals first
        items = DailySummary.toggle(items, "calendar", false)
        items = DailySummary.add(items, "Chiefs score")
        val asked = mutableListOf<String>()
        val text = DailySummary.assemble(items) { item ->
            asked += item.id
            when (item.part) {
                Part.MEALS -> "Food: 900 of 2000 kcal."
                Part.WEATHER -> null // no location
                Part.REMINDERS -> throw IllegalStateException("store broke")
                null -> "Chiefs won 2-0 about ${item.text}"
                else -> "  "
            }
        }
        assertEquals(listOf("meals", "weather", "reminders", "own-1"), asked)
        assertEquals("Food: 900 of 2000 kcal.\nChiefs won 2-0 about Chiefs score", text)
    }

    @Test fun assembleWithEverythingOffOrEmpty() = runBlocking {
        val off = DailySummary.DEFAULT.map { it.copy(on = false) }
        var called = false
        val text = DailySummary.assemble(off) { called = true; "x" }
        assertFalse(called)
        assertTrue(text.contains("Settings"))
        assertTrue(DailySummary.assemble(DailySummary.DEFAULT) { null }.startsWith("Nothing to report"))
    }
}
