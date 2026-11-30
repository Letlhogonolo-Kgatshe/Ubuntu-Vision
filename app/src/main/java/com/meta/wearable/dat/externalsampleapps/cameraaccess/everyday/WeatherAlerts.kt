package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertSwitches
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Alerts
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import okhttp3.Request
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Fetches today's forecast from Open-Meteo and, once each morning, shows a "Weather warnings" alert when rain, storms,
 * heat or cold are coming ([WeatherWarnings] decides). Only a rounded location (2 decimals, about 1 km) is sent and
 * kept: the one the daily briefing last used, because Android gives apps no location in the background.
 */
object WeatherAlerts {
    private const val REQUEST_CODE = 73_001
    private const val NOTIFICATION_ID = 73_002
    private const val KEY_LAT = "weatherLat"
    private const val KEY_LON = "weatherLon"

    private val http by lazy { Http.shared.newBuilder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build() }

    data class Forecast(val nowC: Int, val code: Int, val day: WeatherWarnings.Day, val rainPercent: Int)

    /** Today's forecast for a rounded location, or null when offline or the service fails. Blocking: call off the main thread. */
    fun fetch(lat: Double, lon: Double): Forecast? {
        val url = ("https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code" +
            "&hourly=precipitation_probability,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&forecast_days=1&timezone=auto")
            .format(Locale.US, lat, lon)
        return runCatching {
            val body = http.newCall(Request.Builder().url(url).build()).execute().use { it.body?.string().orEmpty() }
            val o = JSONObject(body)
            val cur = o.getJSONObject("current"); val d = o.getJSONObject("daily")
            val hourly = o.optJSONObject("hourly")
            fun series(key: String): List<Pair<Int, Int>> {
                val times = hourly?.optJSONArray("time") ?: return emptyList()
                val values = hourly.optJSONArray(key) ?: return emptyList()
                return (0 until minOf(times.length(), values.length())).mapNotNull { i ->
                    val h = times.optString(i).substringAfter('T').take(2).toIntOrNull() ?: return@mapNotNull null
                    if (values.isNull(i)) null else h to values.optInt(i)
                }
            }
            Forecast(
                nowC = cur.getDouble("temperature_2m").roundToInt(),
                code = cur.getInt("weather_code"),
                day = WeatherWarnings.Day(
                    maxC = d.getJSONArray("temperature_2m_max").getDouble(0),
                    minC = d.getJSONArray("temperature_2m_min").getDouble(0),
                    rainPercentByHour = series("precipitation_probability"),
                    weatherCodeByHour = series("weather_code"),
                ),
                rainPercent = d.getJSONArray("precipitation_probability_max").optInt(0),
            )
        }.onFailure { android.util.Log.w("WeatherAlerts", "Forecast failed: ${Redact.clean(it.message)}") }.getOrNull()
    }

    /** Keeps the rounded location the briefing used, for the morning check, and makes sure that check is armed. */
    /**
     * Saves the rounded last-known location for the morning check, when the app may read it (called as the app opens;
     * the daily summary used to do it). Nothing is requested if Android has no recent location.
     */
    @SuppressLint("MissingPermission")
    fun rememberLastKnown(context: Context) {
        val granted = listOf(android.Manifest.permission.ACCESS_COARSE_LOCATION, android.Manifest.permission.ACCESS_FINE_LOCATION)
            .any { androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
        if (!granted) return
        val lm = context.getSystemService(android.location.LocationManager::class.java) ?: return
        val providers = buildList {
            if (android.os.Build.VERSION.SDK_INT >= 31) add(android.location.LocationManager.FUSED_PROVIDER)
            addAll(listOf(android.location.LocationManager.NETWORK_PROVIDER, android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.PASSIVE_PROVIDER))
        }
        val loc = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time } ?: return
        remember(context, loc.latitude, loc.longitude)
    }

    fun remember(context: Context, lat: Double, lon: Double) {
        prefs(context).edit()
            .putFloat(KEY_LAT, ((lat * 100).roundToInt() / 100.0).toFloat())
            .putFloat(KEY_LON, ((lon * 100).roundToInt() / 100.0).toFloat())
            .apply()
        schedule(context)
    }

    private fun saved(context: Context): Pair<Double, Double>? {
        val p = prefs(context)
        if (!p.contains(KEY_LAT) || !p.contains(KEY_LON)) return null
        return p.getFloat(KEY_LAT, 0f).toDouble() to p.getFloat(KEY_LON, 0f).toDouble()
    }

    /** Forget the saved location and stop the morning check (Delete all my data). */
    fun forget(context: Context) {
        prefs(context).edit().remove(KEY_LAT).remove(KEY_LON).apply()
        pendingIntent(context)?.let { context.getSystemService(AlarmManager::class.java).cancel(it); it.cancel() }
    }

    /**
     * Arms tomorrow's (or this morning's) 06:30 check. Inexact on purpose: a few minutes either way doesn't matter and it
     * needs no exact-alarm permission. Safe to repeat (same request code). Nothing is armed until a location is saved.
     */
    fun schedule(context: Context, now: Long = System.currentTimeMillis()) {
        if (saved(context) == null) return
        val pi = PendingIntent.getBroadcast(context, REQUEST_CODE, Intent(context, WeatherAlertReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, WeatherWarnings.nextCheckAt(now), pi)
    }

    private fun pendingIntent(context: Context): PendingIntent? = PendingIntent.getBroadcast(context, REQUEST_CODE,
        Intent(context, WeatherAlertReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)

    /** The morning check itself: fetch, and notify only when there's something to warn about. */
    @SuppressLint("MissingPermission")
    internal fun check(context: Context) {
        schedule(context, System.currentTimeMillis() + 60_000L) // tomorrow's, first, so a failure never stops the chain
        if (!AlertSwitches.isOn(context, AlertSwitches.WEATHER) || !Alerts.notificationsAllowed(context)) return
        val (lat, lon) = saved(context) ?: return
        val f = fetch(lat, lon) ?: return
        val warnings = WeatherWarnings.warnings(f.day, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        if (warnings.isEmpty()) return
        Alerts.ensureChannel(context)
        val n = NotificationCompat.Builder(context, Alerts.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Weather today")
            .setContentText(warnings.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(warnings.joinToString("\n")))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, n)
    }

    private fun prefs(context: Context) = context.getSharedPreferences(SettingsManager.PREFS_NAME, Context.MODE_PRIVATE)
}

class WeatherAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            try { WeatherAlerts.check(app) } finally { pending.finish() }
        }.start()
    }
}
