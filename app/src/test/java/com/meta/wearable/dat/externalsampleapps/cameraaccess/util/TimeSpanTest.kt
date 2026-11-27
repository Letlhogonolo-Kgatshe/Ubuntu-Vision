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

    @Test fun maximumFitsInAnInt() {
        assert(TimeSpan.MAX_SECONDS > 0)
        assertEquals("19 years, 1 week, 2 days, 10 hours and 39 minutes", TimeSpan.words(TimeSpan.MAX_SECONDS.toLong()))
    }
}
