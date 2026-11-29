package com.meta.wearable.dat.externalsampleapps.cameraaccess.food

import java.util.Calendar

/** The Meals week chart (owner's approved mockup, 28 Nov): calories for the last seven days, today last. Pure, unit-tested. */
object MealWeek {
    data class Day(val start: Long, val kcal: Int, val meals: Int, val isToday: Boolean)

    /** Seven days ending with the day that starts at [todayStart]; [at] and [kcal] read each meal. */
    fun <T> days(items: List<T>, todayStart: Long, at: (T) -> Long, kcal: (T) -> Int): List<Day> {
        val starts = (6 downTo 0).map { back -> Calendar.getInstance().apply { timeInMillis = todayStart; add(Calendar.DAY_OF_YEAR, -back) }.timeInMillis }
        return starts.mapIndexed { i, s ->
            val end = if (i == starts.lastIndex) Long.MAX_VALUE else starts[i + 1]
            val mine = items.filter { at(it) in s until end }
            Day(s, mine.sumOf(kcal), mine.size, i == starts.lastIndex)
        }
    }

    /** Whole days with something logged, and their average (today counts only when something was logged). */
    fun average(days: List<Day>): Int? = days.filter { it.meals > 0 }.takeIf { it.isNotEmpty() }?.let { d -> d.sumOf { it.kcal } / d.size }
}
