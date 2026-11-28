package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WeatherWarningsTest {
    private val mild = WeatherWarnings.Day(maxC = 24.0, minC = 12.0)

    @Test fun ordinaryDayHasNoWarnings() {
        assertTrue(WeatherWarnings.warnings(mild.copy(rainPercentByHour = (0..23).map { it to 20 }), 6).isEmpty())
        assertNull(WeatherWarnings.briefingLine(mild, 6))
    }

    @Test fun rainFromTheFirstLikelyHourStillToCome() {
        val day = mild.copy(rainPercentByHour = listOf(5 to 80, 9 to 30, 14 to 70, 16 to 90))
        assertEquals(listOf("Rain likely from about 14:00 (70%), so take an umbrella."), WeatherWarnings.warnings(day, 8))
    }

    @Test fun stormsReplaceTheRainWarning() {
        val day = mild.copy(rainPercentByHour = listOf(15 to 90), weatherCodeByHour = listOf(15 to 95))
        val w = WeatherWarnings.warnings(day, 6)
        assertEquals(1, w.size)
        assertTrue(w[0].startsWith("Thunderstorms possible from about 15:00"))
    }

    @Test fun heatAndCold() {
        val w = WeatherWarnings.warnings(WeatherWarnings.Day(maxC = 35.4, minC = 2.0), 6)
        assertEquals(listOf("Very hot today, up to 35°C: drink water and stay out of the midday sun.", "Very cold, down to 2°C: dress warmly."), w)
        assertTrue(WeatherWarnings.briefingLine(WeatherWarnings.Day(35.0, 15.0), 6)!!.startsWith("Weather warning: Very hot"))
    }

    @Test fun nextCheckIsThisMorningOrTomorrow() {
        val c = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 28, 5, 0, 0); set(Calendar.MILLISECOND, 0) }
        val early = c.timeInMillis
        val first = Calendar.getInstance().apply { timeInMillis = WeatherWarnings.nextCheckAt(early) }
        assertEquals(28, first.get(Calendar.DAY_OF_MONTH)); assertEquals(6, first.get(Calendar.HOUR_OF_DAY)); assertEquals(30, first.get(Calendar.MINUTE))
        c.set(Calendar.HOUR_OF_DAY, 7)
        val next = Calendar.getInstance().apply { timeInMillis = WeatherWarnings.nextCheckAt(c.timeInMillis) }
        assertEquals(29, next.get(Calendar.DAY_OF_MONTH))
    }
}
