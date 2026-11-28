package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import android.content.Context
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.Speaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Heat guard (TODO_NEXT §7): continuous camera use plus the AI makes the phone hot. Android reports a thermal status;
 *  - below "moderate": normal;
 *  - "moderate": warm, video to the AI drops to Data saver's pace (one smaller frame every 3 s);
 *  - "severe" and above: hot, continuous video stops; Gemini Live gets one snapshot when you start speaking instead,
 *    the app says so once, and a chip shows it on the camera screen. Back to normal once it cools below "moderate".
 */
object HeatGuard {
    enum class Level { NORMAL, WARM, HOT }

    private val _level = MutableStateFlow(Level.NORMAL)
    val level: StateFlow<Level> = _level.asStateFlow()

    /** Android's thermal status → what the camera does. Pure, unit-tested. */
    fun levelFor(status: Int): Level = when {
        status >= PowerManager.THERMAL_STATUS_SEVERE -> Level.HOT
        status >= PowerManager.THERMAL_STATUS_MODERATE -> Level.WARM
        else -> Level.NORMAL
    }

    /** What to say when the level changes, or null to stay quiet (only entering HOT is spoken). */
    fun announcement(from: Level, to: Level): String? =
        if (to == Level.HOT && from != Level.HOT)
            "Your phone is getting hot, so I've stopped watching all the time. Ask me about something and I'll take one look."
        else null

    fun init(context: Context) {
        val pm = context.getSystemService(PowerManager::class.java) ?: return
        update(pm.currentThermalStatus)
        runCatching { pm.addThermalStatusListener(ContextCompat.getMainExecutor(context)) { update(it) } }
    }

    private fun update(status: Int) {
        val from = _level.value
        val to = levelFor(status)
        if (to == from) return
        _level.value = to
        announcement(from, to)?.let { Speaker.say(it) }
    }
}
