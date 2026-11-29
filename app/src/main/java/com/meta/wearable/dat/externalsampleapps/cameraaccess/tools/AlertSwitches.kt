package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import android.content.Context
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/**
 * One switch per kind of alert (Settings > Phone tools & alerts > Alerts). Off means that kind neither shows a
 * notification nor speaks; timers still count down on the Timer screen. Read straight from the preferences,
 * because alerts fire from broadcast receivers when the app may not be running.
 *
 * Notifications read aloud keep their existing switch (`readNotifications`) and "say it out loud" keeps
 * `alertsSpeak`, so nothing is duplicated. Trip check-ins are a safety feature and always show.
 */
object AlertSwitches {
    const val KEY_TIMERS = "alertTimers"
    const val KEY_REMINDERS = "alertReminders"
    const val KEY_PLACES = "alertPlaces"
    const val KEY_WEATHER = "alertWeather"

    /** Location reminders aren't in [AlertStore]; this is their kind here. */
    const val PLACE = "place"
    /** The morning weather warning (everyday/WeatherAlerts). */
    const val WEATHER = "weather"

    /** Which switch an alert kind belongs to. Pomodoro blocks are timers; anything unknown counts as a reminder. */
    fun keyFor(kind: String?): String = when (kind) {
        AlertStore.TIMER, AlertStore.POMODORO -> KEY_TIMERS
        PLACE -> KEY_PLACES
        WEATHER -> KEY_WEATHER
        else -> KEY_REMINDERS
    }

    /** Every kind is on unless switched off. */
    fun isOn(context: Context, kind: String?): Boolean =
        context.getSharedPreferences(SettingsManager.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(keyFor(kind), true)

    fun set(context: Context, key: String, on: Boolean) {
        context.getSharedPreferences(SettingsManager.PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(key, on).apply()
    }

    /** Added to what the assistant says when it sets an alert whose kind is switched off, so it never promises a ring. */
    fun offNote(kind: String?): String = when (keyFor(kind)) {
        KEY_TIMERS -> " Timer alerts are off in Settings, so it will count down on the Timer screen but won't ring or speak."
        KEY_PLACES -> " Location reminder alerts are off in Settings, so it won't notify you until you turn them on."
        KEY_WEATHER -> " Weather warnings are off in Settings."
        else -> " Reminder alerts are off in Settings, so it won't notify you until you turn them on."
    }
}
