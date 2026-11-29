package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Rain, storm, heat and cold warnings from Open-Meteo's forecast (the same free, keyless source the daily briefing
 * uses). Spoken in the briefing and, once each morning, as a "Weather warnings" alert (Settings > Phone tools &
 * alerts > Alerts). Pure Kotlin, unit-tested; fetching lives in [WeatherAlerts].
 */
object WeatherWarnings {
    /** Rain this likely (percent) in an hour counts as "rain likely". */
    const val RAIN_PERCENT = 60
    /** Highs at or above this are "very hot" (°C). */
    const val HOT_C = 32.0
    /** Lows at or below this are "very cold" (°C): frost is close. */
    const val COLD_C = 3.0

    /** Today's forecast: hourly values are (hour of day 0-23, value). */
    data class Day(
        val maxC: Double,
        val minC: Double,
        val rainPercentByHour: List<Pair<Int, Int>> = emptyList(),
        val weatherCodeByHour: List<Pair<Int, Int>> = emptyList(),
    )

    /** Warnings for the rest of today from [fromHour], most urgent first; empty when the weather is ordinary. */
    fun warnings(day: Day, fromHour: Int): List<String> = buildList {
        val storm = day.weatherCodeByHour.firstOrNull { (h, code) -> h >= fromHour && code in 95..99 }
        if (storm != null) add("Thunderstorms possible from about ${hour(storm.first)}: stay indoors and away from water if you can.")
        val rain = day.rainPercentByHour.firstOrNull { (h, p) -> h >= fromHour && p >= RAIN_PERCENT }
        if (rain != null && storm == null) add("Rain likely from about ${hour(rain.first)} (${rain.second}%), so take an umbrella.")
        if (day.maxC >= HOT_C) add("Very hot today, up to ${day.maxC.roundToInt()}°C: drink water and stay out of the midday sun.")
        if (day.minC <= COLD_C) add("Very cold, down to ${day.minC.roundToInt()}°C: dress warmly.")
    }

    /** "14:00" style, as the phone shows times in South Africa. */
    fun hour(h: Int) = "%02d:00".format(h)

    /** "Weather warning" sentence for the briefing, or null when there's nothing to warn about. */
    fun briefingLine(day: Day, fromHour: Int): String? =
        warnings(day, fromHour).takeIf { it.isNotEmpty() }?.joinToString(" ", prefix = "Weather warning: ")

    /** The next morning check at [hour]:[minute] after [now] (today if it's still to come, otherwise tomorrow). */
    fun nextCheckAt(now: Long, hour: Int = 6, minute: Int = 30): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= now) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }
}
