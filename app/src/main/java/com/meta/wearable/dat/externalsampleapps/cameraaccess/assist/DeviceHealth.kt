package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.util.Locale

/**
 * The "Device health" tile on Home (owner's approved mockup, 28 Nov; it replaced the Photo tile): how warm the phone
 * is (from [HeatGuard]'s thermal level and the battery temperature), what Ubuntu Vision does about it, the battery, and
 * whether the glasses are connected. [describe] is pure and unit-tested; [read] gets the battery figures.
 */
object DeviceHealth {
    data class Reading(val tempC: Float?, val batteryPercent: Int?, val charging: Boolean)

    data class State(val word: String, val headline: String, val doing: String, val details: String, val level: HeatGuard.Level)

    fun describe(level: HeatGuard.Level, reading: Reading, glassesConnected: Boolean): State {
        val word = when (level) { HeatGuard.Level.NORMAL -> "Cool"; HeatGuard.Level.WARM -> "Warm"; HeatGuard.Level.HOT -> "Hot" }
        val temp = reading.tempC?.let { "%.0f°C".format(Locale.US, it) }
        val doing = when (level) {
            HeatGuard.Level.NORMAL -> "All normal."
            HeatGuard.Level.WARM -> "Sending fewer camera frames to cool down."
            HeatGuard.Level.HOT -> "Camera paused; voice only until the phone cools."
        }
        val battery = reading.batteryPercent?.let { "Battery $it%" + if (reading.charging) ", charging" else "" }
        val glasses = if (glassesConnected) "Glasses on" else "Glasses off"
        return State(
            word = word,
            headline = listOfNotNull(word, temp).joinToString(" · "),
            doing = doing,
            details = listOfNotNull(battery, glasses).joinToString(" · "),
            level = level,
        )
    }

    /** The battery's temperature, charge and charging state (Android's last battery broadcast; no receiver kept). */
    fun read(context: Context): Reading {
        val i = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
            ?: return Reading(null, null, false)
        val tenths = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return Reading(
            tempC = if (tenths == Int.MIN_VALUE) null else tenths / 10f,
            batteryPercent = if (level >= 0 && scale > 0) Math.round(level * 100f / scale) else null,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
        )
    }
}
