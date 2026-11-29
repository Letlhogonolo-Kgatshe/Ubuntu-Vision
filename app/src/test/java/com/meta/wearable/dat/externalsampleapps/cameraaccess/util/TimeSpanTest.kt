package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeSpanTest {
    @Test fun ownerExample99999Minutes() {
        // 99999 min = 69 days 10 h 39 min = 2 months (60 d) + 1 week + 2 days + 10 h + 39 min.
        assertEquals("2 months, 1 week, 2 days, 10 hours and 39 minutes", TimeSpan.words(99_999 * 60L))
        assertEquals("2mo 1w", TimeSpan.short(99_999 * 60L))
    }

    @Test fun everyUnitIncludingYearsAndSeconds() {
        val s = 365 * 86400L + 30 * 86400L + 7 * 86400L + 86400L + 3600L + 60L + 1L
        assertEquals("1 year, 1 month, 1 week, 1 day, 1 hour, 1 minute and 1 second", TimeSpan.words(s))
        assertEquals("1y 1mo", TimeSpan.short(s))
    }

    @Test fun shortTimesAsAClock() {
        assertEquals("05:00", TimeSpan.short(300))
        assertEquals("00:59", TimeSpan.short(59))
        assertEquals("1:30:00", TimeSpan.short(5400))
        assertEquals("23:59:59", TimeSpan.short(86399))
        assertEquals("1d", TimeSpan.short(86400))
        assertEquals("2d 10h", TimeSpan.short(2 * 86400L + 10 * 3600L + 5))
    }

    @Test fun wordsForSmallAndEmpty() {
        assertEquals("0 seconds", TimeSpan.words(0))
        assertEquals("0 seconds", TimeSpan.words(-5))
        assertEquals("25 minutes", TimeSpan.words(1500))
        assertEquals("1 hour and 30 minutes", TimeSpan.words(5400))
        assertEquals("1 minute and 30 seconds", TimeSpan.words(90))
    }

    // Each unit on its own and with its neighbour: (seconds, words, timer display). The table is printed by
    // printEveryUnit so you can see how each one reads (testDebugUnitTest output / the test report).
    private val S = 1L; private val M = 60L; private val H = 3600L; private val D = 86400L
    private val W = 7 * D; private val MO = 30 * D; private val Y = 365 * D
    private val cases = listOf(
        // seconds
        Triple(1 * S, "1 second", "00:01"),
        Triple(45 * S, "45 seconds", "00:45"),
        // minutes
        Triple(1 * M, "1 minute", "01:00"),
        Triple(25 * M, "25 minutes", "25:00"),
        Triple(59 * M + 59 * S, "59 minutes and 59 seconds", "59:59"),
        // hours
        Triple(1 * H, "1 hour", "1:00:00"),
        Triple(5 * H, "5 hours", "5:00:00"),
        Triple(2 * H + 15 * M + 30 * S, "2 hours, 15 minutes and 30 seconds", "2:15:30"),
        // days
        Triple(1 * D, "1 day", "1d"),
        Triple(3 * D, "3 days", "3d"),
        Triple(6 * D + 23 * H, "6 days and 23 hours", "6d 23h"),
        // weeks
        Triple(1 * W, "1 week", "1w"),
        Triple(3 * W, "3 weeks", "3w"),
        Triple(4 * W + 1 * D, "4 weeks and 1 day", "4w 1d"),
        // months (30 days)
        Triple(1 * MO, "1 month", "1mo"),
        Triple(6 * MO, "6 months", "6mo"),
        Triple(2 * MO + 2 * W, "2 months and 2 weeks", "2mo 2w"),
        // years (365 days); 364 days is still "12 months and 4 days" because a month counts as 30 days
        Triple(364 * D, "12 months and 4 days", "12mo 4d"),
        Triple(1 * Y, "1 year", "1y"),
        Triple(2 * Y, "2 years", "2y"),
        Triple(2 * Y + 3 * MO, "2 years and 3 months", "2y 3mo"),
        // gaps: the display shows the two largest units that aren't zero
        Triple(1 * Y + 5 * M, "1 year and 5 minutes", "1y 5m"),
        Triple(1 * D + 1 * S, "1 day and 1 second", "1d 1s"),
    )

    @Test fun everyUnitOnItsOwnAndWithItsNeighbour() {
        cases.forEach { (secs, words, short) ->
            assertEquals("words for $secs s", words, TimeSpan.words(secs))
            assertEquals("display for $secs s", short, TimeSpan.short(secs))
        }
    }

    @Test fun printEveryUnit() {
        println("%-12s  %-10s  %s".format("seconds", "display", "words"))
        cases.forEach { (secs, _, _) -> println("%-12d  %-10s  %s".format(secs, TimeSpan.short(secs), TimeSpan.words(secs))) }
    }

    @Test fun maximumFitsInAnInt() {
        assert(TimeSpan.MAX_SECONDS > 0)
        assertEquals("19 years, 1 week, 2 days, 10 hours and 39 minutes", TimeSpan.words(TimeSpan.MAX_SECONDS.toLong()))
    }
}
