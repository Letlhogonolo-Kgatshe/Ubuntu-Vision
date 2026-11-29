package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.LocationManager
import androidx.core.app.NotificationCompat
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Location nudges: "remind me to buy milk when I get to Pick n Pay", "when I get home, remind me to...".
 *
 * Where the data lives (shown in Settings):
 *  - Each nudge (message, place name, latitude/longitude, radius) is saved only in this app's private
 *    storage on the phone (files/nudges.json). It's never uploaded, and uninstalling the app deletes it.
 *  - Android's own location service watches for arrival (a "proximity alert"); Ubuntu Vision doesn't keep a
 *    location history or track where you go.
 *  - Turning a place name into coordinates uses Android's Geocoder, which sends the place name (not your
 *    location) to the phone's geocoding provider (usually Google). "Here" uses the phone's last known fix.
 */
object LocationNudges {
    data class Nudge(
        val id: String,
        val message: String,
        val place: String,
        val lat: Double,
        val lng: Double,
        val radiusM: Float,
        val repeat: Boolean,
    )

    private lateinit var file: File
    private val _items = MutableStateFlow<List<Nudge>>(emptyList())
    val items: StateFlow<List<Nudge>> = _items.asStateFlow()

    fun init(context: Context) {
        file = File(context.filesDir, "nudges.json")
        _items.value = load()
        // Proximity alerts don't survive a reboot or app update: re-register what's saved.
        _items.value.forEach { register(context, it) }
    }

    fun hasForegroundLocation(c: Context) = granted(c, Manifest.permission.ACCESS_FINE_LOCATION)
    fun hasBackgroundLocation(c: Context) = granted(c, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    private fun granted(c: Context, p: String) =
        androidx.core.content.ContextCompat.checkSelfPermission(c, p) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun add(context: Context, nudge: Nudge) {
        _items.value = _items.value + nudge
        save()
        register(context, nudge)
    }

    fun remove(context: Context, id: String) {
        _items.value.firstOrNull { it.id == id }?.let { unregister(context, it) }
        _items.value = _items.value.filterNot { it.id == id }
        save()
    }

    @SuppressLint("MissingPermission")
    private fun register(context: Context, n: Nudge) {
        if (!hasForegroundLocation(context)) return
        runCatching {
            context.getSystemService(LocationManager::class.java)
                .addProximityAlert(n.lat, n.lng, n.radiusM, -1, pendingIntent(context, n))
        }
    }

    @SuppressLint("MissingPermission")
    private fun unregister(context: Context, n: Nudge) {
        runCatching { context.getSystemService(LocationManager::class.java).removeProximityAlert(pendingIntent(context, n)) }
    }

    private fun pendingIntent(context: Context, n: Nudge): PendingIntent =
        PendingIntent.getBroadcast(
            context, n.id.hashCode(),
            Intent(context, NudgeReceiver::class.java).putExtra("id", n.id),
            // Mutable: the system adds KEY_PROXIMITY_ENTERING to the intent.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )

    internal fun fired(context: Context, id: String) {
        if (!::file.isInitialized) init(context)
        val n = _items.value.firstOrNull { it.id == id } ?: return
        Alerts.ensureChannel(context)
        // Location reminder alerts can be switched off (Settings > Phone tools & alerts).
        if (Alerts.notificationsAllowed(context) && AlertSwitches.isOn(context, AlertSwitches.PLACE)) {
            val notification = NotificationCompat.Builder(context, Alerts.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_map)
                .setContentTitle("At ${n.place}")
                .setContentText(n.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(n.message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .build()
            context.getSystemService(NotificationManager::class.java).notify(n.id.hashCode(), notification)
        }
        if (!n.repeat) remove(context, n.id)
    }

    private fun load(): List<Nudge> = runCatching {
        val arr = JSONArray(file.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Nudge(o.getString("id"), o.getString("message"), o.getString("place"), o.getDouble("lat"), o.getDouble("lng"),
                o.optDouble("radius", 150.0).toFloat(), o.optBoolean("repeat", false))
        }
    }.getOrDefault(emptyList())

    private fun save() {
        val arr = JSONArray()
        _items.value.forEach { n ->
            arr.put(JSONObject().put("id", n.id).put("message", n.message).put("place", n.place)
                .put("lat", n.lat).put("lng", n.lng).put("radius", n.radiusM.toDouble()).put("repeat", n.repeat))
        }
        file.writeText(arr.toString())
    }

    /** Coordinates for "here" (last known fix) or a place name (Geocoder). */
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    suspend fun resolve(context: Context, place: String): Triple<String, Double, Double>? = withContext(Dispatchers.IO) {
        val p = place.trim()
        if (p.isEmpty() || p.lowercase() in setOf("here", "this place", "current location", "where i am")) {
            val lm = context.getSystemService(LocationManager::class.java)
            val loc = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time } ?: return@withContext null
            return@withContext Triple("here", loc.latitude, loc.longitude)
        }
        if (!Geocoder.isPresent()) return@withContext null
        val a = runCatching { Geocoder(context, Locale.getDefault()).getFromLocationName(p, 1)?.firstOrNull() }.getOrNull()
            ?: return@withContext null
        Triple(p, a.latitude, a.longitude)
    }
}

class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!intent.getBooleanExtra(LocationManager.KEY_PROXIMITY_ENTERING, false)) return
        LocationNudges.fired(context, intent.getStringExtra("id") ?: return)
    }
}

/** Voice tool: "remind me to buy bread when I get to Checkers in Sandton". */
object LocationNudgeTool : NativeTool {
    override val name = "location_reminder"
    override val description = "Remind the user of something when they arrive at a place ('remind me to buy milk when I get to Pick n Pay Rosebank', 'when I'm back here, remind me...'). action 'add' (default), 'list', or 'remove'. Saved only on the phone."
    override val parameters = NativeTools.schema(
        listOf("action"),
        "action" to ("string" to "add, list, or remove"),
        "message" to ("string" to "What to remind them of (for add)"),
        "place" to ("string" to "Place name or address, or 'here' for the current location (for add)"),
        "radius_m" to ("integer" to "How close counts as arrived, in metres (default 150)"),
        "every_time" to ("boolean" to "Remind on every arrival instead of once"),
        "query" to ("string" to "For remove: words from the reminder or place"),
    )

    override suspend fun execute(args: JSONObject): String {
        val ctx = NativeTools.context
        return when (args.optString("action", "add").lowercase()) {
            "list" -> LocationNudges.items.value.takeIf { it.isNotEmpty() }
                ?.joinToString("; ") { "${it.message} at ${it.place}" }?.let { "Location reminders: $it." }
                ?: "You have no location reminders."
            "remove" -> {
                val q = args.optString("query").lowercase()
                val hit = LocationNudges.items.value.firstOrNull { q.isNotBlank() && (q in it.message.lowercase() || q in it.place.lowercase()) }
                    ?: return "I couldn't find that location reminder."
                LocationNudges.remove(ctx, hit.id)
                "Removed the reminder at ${hit.place}."
            }
            else -> {
                val message = args.optString("message").trim().ifEmpty { return "What should I remind you about?" }
                if (!LocationNudges.hasForegroundLocation(ctx)) return "I need precise location for that. Open Ubuntu Vision Settings > Location reminders and allow location."
                val (place, lat, lng) = LocationNudges.resolve(ctx, args.optString("place"))
                    ?: return "I couldn't find that place. Try a fuller name or address."
                val nudge = LocationNudges.Nudge(UUID.randomUUID().toString(), message, place, lat, lng,
                    args.optInt("radius_m", 150).coerceIn(80, 2000).toFloat(), args.optBoolean("every_time", false))
                LocationNudges.add(ctx, nudge)
                val bg = if (LocationNudges.hasBackgroundLocation(ctx)) "" else
                    " It only works while Ubuntu Vision is open until you allow location 'All the time' in Settings > Location reminders."
                val off = if (AlertSwitches.isOn(ctx, AlertSwitches.PLACE)) "" else AlertSwitches.offNote(AlertSwitches.PLACE)
                "Okay, I'll remind you to $message when you get to $place.$bg$off"
            }
        }
    }
}
