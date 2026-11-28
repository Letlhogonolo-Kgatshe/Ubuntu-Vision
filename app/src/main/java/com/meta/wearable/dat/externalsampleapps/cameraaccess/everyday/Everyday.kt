package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.NoiseSuppressor
import androidx.core.content.ContextCompat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.WebSearch
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.CalendarTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationReaderService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Hearing boost: the phone's microphone, cleaned up and turned up, played into headphones or the glasses
 * (never the loudspeaker: that would howl). Pauses while the assistant is listening.
 */
object HearingBoost {
    @Volatile private var running = false
    @Volatile var gain = 3.0f
        private set

    val isOn get() = running

    fun hasPrivateOutput(c: Context): Boolean {
        val types = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLE_HEADSET,
        )
        return c.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in types }
    }

    @SuppressLint("MissingPermission")
    fun start(c: Context, level: Int): String {
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return "I need the microphone permission for hearing boost."
        if (!hasPrivateOutput(c)) return "Connect headphones or the glasses first: on the loudspeaker, hearing boost would squeal."
        gain = (1f + level.coerceIn(1, 5) * 0.8f)
        if (running) return "Hearing boost set to level ${level.coerceIn(1, 5)}."
        running = true
        thread(name = "hearing-boost", isDaemon = true) {
            val rate = 16_000
            val inSize = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(1024)
            val rec = runCatching { AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, inSize * 2) }.getOrNull()
            if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) { running = false; return@thread }
            if (NoiseSuppressor.isAvailable()) runCatching { NoiseSuppressor.create(rec.audioSessionId)?.enabled = true }
            val track = AudioTrack.Builder()
                .setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(inSize * 2).setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).build()
            val buf = ShortArray(inSize / 2)
            rec.startRecording(); track.play()
            while (running) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) continue
                val g = gain
                for (i in 0 until n) buf[i] = (buf[i] * g).roundToInt().coerceIn(-32768, 32767).toShort()
                track.write(buf, 0, n)
            }
            runCatching { rec.stop() }; rec.release(); runCatching { track.stop() }; track.release()
        }
        return "Hearing boost is on at level ${level.coerceIn(1, 5)}. Say 'stop hearing boost' to turn it off."
    }

    fun stop(): String { if (!running) return "Hearing boost is already off."; running = false; return "Hearing boost is off." }
}

object HearingBoostTool : NativeTool {
    override val name = "hearing_boost"
    override val description = "Conversation focus / hearing boost: plays the voices in front of the user louder and cleaner into their headphones or glasses. action 'on' (optional level 1-5) or 'off'."
    override val parameters = NativeTools.schema(listOf("action"), "action" to ("string" to "on or off"), "level" to ("integer" to "Loudness 1 (a little) to 5 (a lot), default 3"))
    override suspend fun execute(args: JSONObject): String =
        if (args.optString("action").lowercase() == "off") HearingBoost.stop() else HearingBoost.start(NativeTools.context, args.optInt("level", 3))
}

/** Answer, decline or end a ringing / ongoing call (WhatsApp or the phone) through its notification buttons. */
object CallControlTool : NativeTool {
    override val name = "call_control"
    override val description = "Hands-free calls: answer, decline or hang up the current incoming or ongoing call (WhatsApp, phone and most calling apps), using the call's notification. action 'answer', 'decline' or 'end'."
    override val parameters = NativeTools.schema(listOf("action"), "action" to ("string" to "answer, decline or end"))

    private val WORDS = mapOf(
        "answer" to listOf("answer", "accept", "pick up"),
        "decline" to listOf("decline", "reject", "dismiss"),
        "end" to listOf("hang up", "end call", "end", "leave"),
    )

    override suspend fun execute(args: JSONObject): String {
        val want = args.optString("action").lowercase().let { if (it == "hangup" || it == "hang up") "end" else it }
        val words = WORDS[want] ?: return "Say answer, decline or hang up."
        val service = NotificationReaderService.instance ?: return "Allow notification access for Ubuntu Vision (Settings, Phone tools) so I can control calls."
        val calls = runCatching { service.activeNotifications.toList() }.getOrDefault(emptyList())
            .filter { it.notification.category == Notification.CATEGORY_CALL || it.packageName == "com.whatsapp" }
        for (sbn in calls) {
            val action = sbn.notification.actions?.firstOrNull { a -> words.any { w -> a.title?.toString()?.lowercase()?.contains(w) == true } } ?: continue
            return runCatching { action.actionIntent.send(); "Done: ${action.title}." }.getOrElse { "That call button didn't respond." }
        }
        return if (calls.isEmpty()) "There's no call right now." else "I can't find a ${want} button on this call."
    }
}

/**
 * "Where did I leave my keys?": while the camera runs (and only if the user turned it on), a small picture every
 * 30 seconds is kept in the phone's memory (never saved to storage or uploaded until asked), last 20 only.
 */
object ObjectMemory {
    private data class Shot(val at: Long, val image: Bitmap)
    private val shots = ArrayDeque<Shot>()
    private var lastAt = 0L

    fun offer(frame: Bitmap) {
        if (!SettingsManager.rememberWhereThingsAre || CameraPrivacy.paused.value) return
        val now = System.currentTimeMillis()
        if (now - lastAt < 30_000) return
        lastAt = now
        val s = 320f / maxOf(frame.width, frame.height)
        val small = Bitmap.createScaledBitmap(frame, (frame.width * s).toInt().coerceAtLeast(1), (frame.height * s).toInt().coerceAtLeast(1), true)
        synchronized(shots) { shots.addLast(Shot(now, small)); while (shots.size > 20) shots.removeFirst() }
    }

    fun clear() = synchronized(shots) { shots.clear() }

    /** The kept pictures as one numbered contact sheet, oldest first. */
    fun sheet(): Pair<Bitmap, List<Long>>? = synchronized(shots) {
        if (shots.isEmpty()) return null
        val cols = 4; val w = 320; val h = 240
        val rows = (shots.size + cols - 1) / cols
        val out = Bitmap.createBitmap(cols * w, rows * h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint().apply { color = android.graphics.Color.YELLOW; textSize = 36f; isFakeBoldText = true }
        shots.forEachIndexed { i, s ->
            val x = (i % cols) * w; val y = (i / cols) * h
            canvas.drawBitmap(Bitmap.createScaledBitmap(s.image, w, h, true), x.toFloat(), y.toFloat(), null)
            canvas.drawText("${i + 1}", x + 10f, y + 40f, paint)
        }
        out to shots.map { it.at }
    }
}

object FindObjectTool : NativeTool {
    override val name = "find_object"
    override val description = "Where did I leave my keys / phone / glasses / wallet: looks through the last ~10 minutes of what the camera saw (only if the user turned on 'Remember where things are') and says where the thing was last seen."
    override val parameters = NativeTools.schema(listOf("thing"), "thing" to ("string" to "What they're looking for, e.g. car keys"))

    override suspend fun execute(args: JSONObject): String {
        val thing = args.optString("thing").trim().take(60).ifBlank { return "What are you looking for?" }
        if (!SettingsManager.rememberWhereThingsAre) return "Turn on 'Remember where things are' in Settings, Safety and privacy. Then I'll keep the last few minutes of what the camera sees, on this phone only."
        val (sheet, times) = ObjectMemory.sheet() ?: return "I haven't kept any pictures yet. Leave the camera on for a minute first."
        if (!OnlineText.isAvailable) return "Finding things needs your online AI key."
        val reply = runCatching {
            OnlineText.complete(
                "You look through numbered snapshots from a wearer's camera (oldest = 1) to find a lost object. Be honest when it isn't visible.",
                "Find: $thing. Reply with ONLY JSON: {\"found\":true,\"picture\":3,\"where\":\"on the kitchen counter next to the kettle\"}",
                json = true, image = sheet, imageMaxPx = 1600,
            ).first
        }.getOrElse { return "I couldn't look right now: ${it.message}" }
        val s = reply.indexOf('{'); val e = reply.lastIndexOf('}')
        val o = if (s in 0 until e) runCatching { JSONObject(reply.substring(s, e + 1)) }.getOrNull() else null
        if (o == null || !o.optBoolean("found")) return "I didn't see your $thing in the last few minutes."
        val idx = (o.optInt("picture", 0) - 1).coerceIn(0, times.lastIndex)
        val mins = ((System.currentTimeMillis() - times[idx]) / 60_000).toInt()
        return "Your $thing was ${o.optString("where")}, ${if (mins <= 0) "just now" else "about $mins minute${if (mins == 1) "" else "s"} ago"}."
    }
}

/**
 * "Give me a summary of the day": the parts the user chose in Settings → Phone tools & alerts → Daily summary
 * (weather, calendar, reminders, meals, markets, news, their own items), in their order.
 */
object DailyBriefingTool : NativeTool {
    override val name = "daily_briefing"
    override val description = "The user's daily summary, with the parts they chose in Settings and in their order (weather, today's calendar, reminders and timers, calories so far, markets, news headlines, and items of their own). Say the parts in the order given. Use for 'give me a summary of the day', 'brief me', 'what's my day like', 'morning update', 'how are the markets'."
    override val parameters = NativeTools.schema(emptyList(), "markets" to ("boolean" to "true only when the user asks about the markets or stocks; leave out otherwise"))

    private val http by lazy { com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build() }

    override suspend fun execute(args: JSONObject): String = withContext(Dispatchers.IO) {
        val items = DailySummary.decode(SettingsManager.dailySummaryItems)
        val marketsAsked = if (args.has("markets")) args.optBoolean("markets") else null
        // The figures for the "Your day" card, gathered in the spoken order while each part is fetched.
        val rows = java.util.Collections.synchronizedList(mutableListOf<ToolCards.Row>())
        DailySummary.assemble(items, marketsAsked) { fetch(it, rows) }
            .also { ToolCards.rowsFor(name, rows.toList()) }
    }

    private suspend fun fetch(item: DailySummary.Item, rows: MutableList<ToolCards.Row>): String? {
        val c = NativeTools.context
        val now = System.currentTimeMillis()
        return when (item.part) {
            DailySummary.Part.WEATHER -> weather(c, rows)
            DailySummary.Part.CALENDAR -> "Calendar: " + CalendarTool.execute(JSONObject().put("action", "today"))
            DailySummary.Part.REMINDERS -> {
                val hm = SimpleDateFormat("HH:mm", Locale.getDefault())
                val coming = AlertStore.items.value.filter { it.atMillis > now && it.atMillis < MealStore.startOfDay(now) + 86_400_000L }
                coming.firstOrNull()?.let { first ->
                    rows += ToolCards.Row("time", "Still to come", "${first.title} ${hm.format(Date(first.atMillis))}" + if (coming.size > 1) " +${coming.size - 1} more" else "")
                }
                listOfNotNull(
                    coming.takeIf { it.isNotEmpty() }?.let { list -> "Still to come: " + list.joinToString("; ") { "${it.title} at ${hm.format(Date(it.atMillis))}" } + "." },
                    LocationNudges.items.value.takeIf { it.isNotEmpty() }?.let { "Place reminders: " + it.joinToString("; ") { n -> "${n.message} at ${n.place}" } + "." },
                ).joinToString("\n").ifEmpty { "Reminders and timers: nothing else today." }
            }
            DailySummary.Part.MEALS -> MealStore.today().let { meals ->
                val kcal = meals.sumOf { m -> m.kcal }
                rows += ToolCards.Row("food", "Food", "%,d / %,d kcal".format(Locale.US, kcal, SettingsManager.calorieGoal))
                "Food today: $kcal of ${SettingsManager.calorieGoal} kcal."
            }
            // Real quotes with the change since the last close; web search only if none of them came back.
            DailySummary.Part.MARKETS -> marketQuotes().takeIf { it.isNotEmpty() }?.let { quotes ->
                quotes.forEachIndexed { i, q ->
                    rows += ToolCards.Row(
                        "", q.symbol.name, Markets.value(q), Markets.changeLabel(q).orEmpty(),
                        when (Markets.isGood(q)) { true -> ToolCards.Tone.GOOD; false -> ToolCards.Tone.BAD; null -> ToolCards.Tone.NEUTRAL },
                        section = if (i == 0) "Markets · since last close" else null,
                    )
                }
                Markets.summary(quotes)?.let { "$it Say every figure as given." }
            }
                ?: WebSearch.search("JSE All Share index today and USD ZAR rand exchange rate today").take(1500).takeIf { it.isNotBlank() }
                    ?.let { "Market search results (give the JSE All Share level and the rand/dollar rate as numbers, with the change if the results have it; if they have no figures, say you couldn't get today's numbers): " + com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.wrap("web search", it) }
            DailySummary.Part.NEWS -> WebSearch.search("top South Africa news headlines today").take(2000).takeIf { it.isNotBlank() }
                ?.let { "News search results (give the three top South African stories, one short sentence each, with the actual figures in them: amounts, percentages, scores, numbers of people, dates; never just say that something was reported): " + com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.wrap("web search", it) }
            null -> WebSearch.search(DailySummary.customQuery(item.text)).take(1200).takeIf { it.isNotBlank() }
                ?.let { "About \"${item.text}\" (the user's own summary item; search results. Say what happened in one or two sentences with the actual figures: prices, scores, percentages, results. Never just say there were updates): " + com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.wrap("web search", it) }
        }
    }

    /** All market quotes at once (each up to the client's timeouts), in the spoken order; the ones that fail are left out. */
    private suspend fun marketQuotes(): List<Markets.Quote> = kotlinx.coroutines.coroutineScope {
        Markets.SYMBOLS.map { s ->
            async {
                runCatching {
                    val req = okhttp3.Request.Builder().url(Markets.url(s.code)).header("User-Agent", "Mozilla/5.0").build()
                    http.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string()?.let { Markets.parse(s, it) } else null }
                }.getOrNull()
            }
        }.awaitAll().filterNotNull()
    }

    @SuppressLint("MissingPermission")
    private fun weather(c: Context, rows: MutableList<ToolCards.Row>): String? {
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = c.getSystemService(LocationManager::class.java)
        val providers = buildList { if (android.os.Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER); addAll(listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)) }
        val loc = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
            ?: freshLocation(lm)
            ?: return null.also { android.util.Log.w("DailyBriefing", "No location") }
        // Open-Meteo: free, no key, only the rounded location is sent. The rounded location is kept for the morning
        // weather-warning check (Android gives no location in the background).
        WeatherAlerts.remember(c, loc.latitude, loc.longitude)
        val f = WeatherAlerts.fetch(loc.latitude, loc.longitude) ?: return null
        val hourNow = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        rows += ToolCards.Row("weather", "Weather", "${f.nowC}° · ${f.day.maxC.roundToInt()}°/${f.day.minC.roundToInt()}° · ${f.rainPercent}% rain")
        return "Weather: ${f.nowC}°C now, ${describe(f.code)}; high ${f.day.maxC.roundToInt()}°, low ${f.day.minC.roundToInt()}°, " +
            "${f.rainPercent}% chance of rain." + (WeatherWarnings.briefingLine(f.day, hourNow)?.let { " $it" } ?: "")
    }

    /** A quick network-based fix (up to 8 s) when Android has no recent location for the app. */
    @SuppressLint("MissingPermission")
    private fun freshLocation(lm: LocationManager): android.location.Location? {
        if (android.os.Build.VERSION.SDK_INT < 30) return null
        val provider = if (android.os.Build.VERSION.SDK_INT >= 31 && lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)) LocationManager.FUSED_PROVIDER
            else LocationManager.NETWORK_PROVIDER
        val latch = java.util.concurrent.CountDownLatch(1)
        var result: android.location.Location? = null
        runCatching {
            lm.getCurrentLocation(provider, null, java.util.concurrent.Executors.newSingleThreadExecutor()) { result = it; latch.countDown() }
        }.onFailure { return null }
        latch.await(8, TimeUnit.SECONDS)
        return result
    }

    private fun describe(code: Int) = when (code) {
        0 -> "clear"; 1, 2 -> "partly cloudy"; 3 -> "cloudy"; 45, 48 -> "foggy"; in 51..57 -> "drizzle"; in 61..67 -> "rain"
        in 71..77 -> "snow"; in 80..82 -> "showers"; in 95..99 -> "thunderstorms"; else -> "mixed"
    }
}
