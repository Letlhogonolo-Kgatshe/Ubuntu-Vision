package com.meta.wearable.dat.externalsampleapps.cameraaccess.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MealWeekTest {
    private fun dayStart(back: Int): Long = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, 28, 0, 0, 0); set(Calendar.MILLISECOND, 0); add(Calendar.DAY_OF_YEAR, -back)
    }.timeInMillis

    @Test fun sevenDaysTodayLast() {
        val meals = listOf(dayStart(0) + 3_600_000L to 420, dayStart(0) + 7_200_000L to 610, dayStart(1) + 1L to 1900, dayStart(7) to 999)
        val days = MealWeek.days(meals, dayStart(0), { it.first }, { it.second })
        assertEquals(7, days.size)
        assertTrue(days.last().isToday)
        assertEquals(1030, days.last().kcal)
        assertEquals(2, days.last().meals)
        assertEquals(1900, days[5].kcal)
        assertEquals(0, days[0].kcal) // eight days ago isn't on the chart
        assertEquals(1465, MealWeek.average(days))
    }

    @Test fun nothingLoggedHasNoAverage() {
        assertNull(MealWeek.average(MealWeek.days(emptyList<Pair<Long, Int>>(), dayStart(0), { it.first }, { it.second })))
    }
}
