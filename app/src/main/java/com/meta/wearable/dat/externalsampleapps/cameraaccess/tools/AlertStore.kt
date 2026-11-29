package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Timers, Pomodoro blocks and timed reminders that have been scheduled, so the Timer screen can count down and
 * cancel them and Plan can show them on the day's timeline. Kept on this phone (shared preferences).
 */
object AlertStore {
    const val TIMER = "timer"
    const val REMINDER = "reminder"
    const val POMODORO = "pomodoro"

    data class Item(val id: Int, val kind: String, val title: String, val atMillis: Long, val totalSeconds: Int = 0, val body: String = "")

    private const val PREFS = "alerts"
    private const val KEY = "items"
    /** Finished alerts stay a day, so today's timeline still shows them. */
    private const val KEEP_MS = 24 * 3_600_000L

    private var ctx: Context? = null
    private val _items = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = _items.asStateFlow()

    fun init(context: Context) {
        ctx = context.applicationContext
        _items.value = load().filter { it.atMillis > System.currentTimeMillis() - KEEP_MS }
        save()
    }

    fun add(item: Item) {
        _items.value = (_items.value.filterNot { it.id == item.id } + item).sortedBy { it.atMillis }
        save()
    }

    /** Cancels a pending alert (the notification won't come) and forgets it. */
    fun cancel(context: Context, id: Int) {
        val pi = PendingIntent.getBroadcast(
            context, id, Intent(context, AlertReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            context.getSystemService(AlarmManager::class.java).cancel(pi)
            pi.cancel()
        }
        _items.value = _items.value.filterNot { it.id == id }
        save()
    }

    /** The timer still counting down that ends soonest, if any. */
    fun nextTimer(now: Long = System.currentTimeMillis()): Item? =
        _items.value.filter { it.kind != REMINDER && it.atMillis > now }.minByOrNull { it.atMillis }

    private fun load(): List<Item> {
        val raw = ctx?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Item(o.getInt("id"), o.getString("kind"), o.getString("title"), o.getLong("at"), o.optInt("total"), o.optString("body"))
            }
        }.getOrDefault(emptyList())
    }

    private fun save() {
        val arr = JSONArray()
        _items.value.forEach {
            arr.put(JSONObject().put("id", it.id).put("kind", it.kind).put("title", it.title).put("at", it.atMillis).put("total", it.totalSeconds).put("body", it.body))
        }
        ctx?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY, arr.toString())?.apply()
    }
}

/**
 * Calendar events Ubuntu Vision added itself (by voice or Look and do). Only these can be deleted from Plan:
 * events made in the phone's own calendar stay under the calendar app's control.
 */
object AppEvents {
    private const val PREFS = "plan"
    private const val KEY = "appEvents"

    fun remember(context: Context, eventId: Long) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.edit().putStringSet(KEY, (p.getStringSet(KEY, emptySet()) ?: emptySet()) + eventId.toString()).apply()
    }

    fun isOurs(context: Context, eventId: Long): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet())?.contains(eventId.toString()) == true

    /** Deletes one of our events from the calendar. Returns false if it couldn't (or isn't ours). */
    fun delete(context: Context, eventId: Long): Boolean {
        if (!isOurs(context, eventId)) return false
        val rows = runCatching {
            context.contentResolver.delete(
                android.content.ContentUris.withAppendedId(android.provider.CalendarContract.Events.CONTENT_URI, eventId), null, null,
            )
        }.getOrDefault(0)
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.edit().putStringSet(KEY, (p.getStringSet(KEY, emptySet()) ?: emptySet()) - eventId.toString()).apply()
        return rows > 0
    }
}
