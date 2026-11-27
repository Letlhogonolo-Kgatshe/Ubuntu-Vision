package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

/**
 * Turns a number of seconds into something people read at a glance: "25:00", "3:20:00", "2mo 1w", or in words
 * "2 months, 1 week, 2 days, 10 hours and 39 minutes". A month counts as 30 days and a year as 365 days.
 */
object TimeSpan {
    /** The longest timer: 9,999,999 minutes, about 19 years (fits the 7-digit minutes box, and an Int of seconds). */
    const val MAX_MINUTES = 9_999_999
    const val MAX_SECONDS = MAX_MINUTES * 60

    private const val MINUTE = 60L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    private data class Unit(val seconds: Long, val word: String, val short: String)

    private val UNITS = listOf(
        Unit(365 * DAY, "year", "y"),
        Unit(30 * DAY, "month", "mo"),
        Unit(7 * DAY, "week", "w"),
        Unit(DAY, "day", "d"),
        Unit(HOUR, "hour", "h"),
        Unit(MINUTE, "minute", "m"),
        Unit(1, "second", "s"),
    )

    /** Each non-zero unit, largest first, e.g. 99999 minutes → 2 months, 1 week, 2 days, 10 hours, 39 minutes. */
    private fun parts(seconds: Long): List<Pair<Long, Unit>> {
        var left = seconds.coerceAtLeast(0)
        return UNITS.mapNotNull { u ->
            val n = left / u.seconds
            left %= u.seconds
            if (n > 0) n to u else null
        }
    }

    /** "2 months, 1 week, 2 days, 10 hours and 39 minutes"; "0 seconds" for nothing. */
    fun words(seconds: Long): String {
        val p = parts(seconds).map { (n, u) -> "$n ${u.word}${if (n == 1L) "" else "s"}" }
        return when (p.size) {
            0 -> "0 seconds"
            1 -> p[0]
            else -> p.dropLast(1).joinToString(", ") + " and " + p.last()
        }
    }

    /**
     * For a timer display: a clock under a day ("04:00", "1:30:00"), otherwise the two largest units ("2mo 1w",
     * "1y 3mo", "2d 10h").
     */
    fun short(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return when {
            s < HOUR -> "%02d:%02d".format(s / MINUTE, s % MINUTE)
            s < DAY -> "%d:%02d:%02d".format(s / HOUR, (s % HOUR) / MINUTE, s % MINUTE)
            else -> parts(s).take(2).joinToString(" ") { (n, u) -> "$n${u.short}" }
        }
    }
}
