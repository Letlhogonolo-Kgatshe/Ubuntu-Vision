package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** The newest camera frame (glasses or phone), for tools that look at what the user sees. */
object CameraFrame {
    @Volatile var provider: (() -> Bitmap?)? = null
    /** A full-resolution photo from the phone camera, when it can take one (not the glasses yet). */
    @Volatile var still: (suspend () -> Bitmap?)? = null
    fun latest(): Bitmap? = provider?.invoke()

    /** The sharpest picture available: a full-resolution still if possible, else the newest frame. Respects "stop looking". */
    suspend fun best(): Bitmap? {
        if (com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.paused.value) return null
        return still?.let { runCatching { it() }.getOrNull() } ?: latest()
    }
}

/**
 * "Look and do" (ideas from CJ and Avenkin): read what's in view and turn it into an action.
 * - business card → a new contact (the phone's contact form opens filled in; you tap Save)
 * - poster / invitation / ticket → a calendar event
 * - Wi-Fi card or QR-style network details → Android's "save this network?" dialog
 * - receipt, label, whiteboard, anything else worth keeping → a note
 *
 * Uses your online AI's vision (Gemini / OpenAI / Claude) on the latest camera frame.
 */
object LookAndDoTool : NativeTool {
    private const val TAG = "LookAndDo"

    override val name = "look_and_do"
    override val description = "Look at what the user is pointing the camera at and act on it: a business card becomes a new contact, a poster/invite/ticket becomes a calendar event, a Wi-Fi card is offered to the phone to join, and a receipt or anything else worth keeping becomes a note. Use when the user says things like 'save this card', 'add this to my calendar', 'connect to this Wi-Fi', 'keep this receipt' or 'do something with this'."
    override val parameters = NativeTools.schema(
        emptyList(),
        "intent" to ("string" to "What the user wants: contact, event, wifi, note, or auto (default: decide from what's in view)"),
    )

    private const val SYSTEM = "You read photos from a smart-glasses camera and extract details exactly as printed. Never invent details that aren't visible; leave a field empty if you can't read it."

    private fun prompt(intent: String): String {
        val now = SimpleDateFormat("EEEE d MMMM yyyy HH:mm", Locale.ENGLISH).format(Date())
        return """The user wants: $intent (auto = decide what this is). Today is $now (use it to fill in a missing year).
Reply with ONLY JSON:
{"kind":"contact|event|wifi|note|none",
 "contact":{"name":"","phone":"","email":"","company":"","job_title":"","address":"","website":""},
 "event":{"title":"","start":"YYYY-MM-DDTHH:MM","end":"YYYY-MM-DDTHH:MM","all_day":false,"location":"","details":""},
 "wifi":{"ssid":"","password":"","security":"WPA|WEP|OPEN"},
 "note":{"text":""},
 "say":"one short sentence describing what you found"}
Fill only the object for "kind". Use "none" if nothing usable is visible or it's too blurry to read."""
    }

    override suspend fun execute(args: JSONObject): String {
        // Second call, after the user said yes: save exactly what was read and described the first time.
        if (NativeTools.isConfirmed(args)) {
            when (val d = NativeTools.confirmGate.confirm(name, null, NativeTools.lastUserText())) {
                is ConfirmGate.Decision.Proceed -> return save(d.payload as JSONObject)
                is ConfirmGate.Decision.Stop -> return d.message
                ConfirmGate.Decision.NotPending -> {} // nothing waiting: read it again and ask
            }
        }
        if (!OnlineText.isAvailable) return "Look and do needs an online AI key (Gemini, OpenAI or Claude) to read the image."
        val frame = CameraFrame.best() ?: return "I can't see anything right now. Start the camera and point it at the card, poster or receipt."
        val intent = args.optString("intent").ifBlank { "auto" }
        val json = try {
            val (reply, _) = OnlineText.complete(SYSTEM, prompt(intent), json = true, image = frame, imageMaxPx = 1600)
            val s = reply.indexOf('{'); val e = reply.lastIndexOf('}')
            if (s !in 0 until e) return "I couldn't make sense of that. Try holding it closer and steadier."
            JSONObject(reply.substring(s, e + 1))
        } catch (e: Exception) {
            return "I couldn't read it: ${e.message}"
        }
        val ctx = NativeTools.context
        val said = json.optString("say").trim()
        Log.d(TAG, "kind=${json.optString("kind")} say=${Redact.text(said)}")
        val kind = json.optString("kind").lowercase()
        // Wi-Fi goes to Android's own "save this network?" dialog, which is the confirmation.
        if (kind == "wifi") return joinWifi(ctx, json.optJSONObject("wifi") ?: JSONObject(), said)
        val what = describe(kind, json) ?: return when (kind) {
            "contact" -> "I can see a card but can't read a name, number or email. Hold it closer."
            "event" -> eventProblem(json.optJSONObject("event") ?: JSONObject())
            "note" -> said.ifBlank { "There's nothing readable to save." }
            else -> said.ifBlank { "I don't see a card, poster, Wi-Fi details or anything to save. Try holding it closer." }
        }
        // The same card or poster saved a moment ago isn't saved twice.
        val key = "look_and_do(" + kind + ":" + (json.optJSONObject(kind)?.toString() ?: "") + ")"
        NativeTools.repeatGuard.repeated(key, 60_000L)?.let { return it }
        json.put("_key", key)
        return NativeTools.confirmGate.ask(name, null, what, NativeTools.lastUserText(), payload = json)
    }

    /** The question to put to the user; what was read is marked as untrusted (it's text from a photo). */
    private fun describe(kind: String, json: JSONObject): String? {
        fun read(details: String) = "Details read from the camera: " + Untrusted.wrap("the camera", details)
        return when (kind) {
            "contact" -> {
                val c = json.optJSONObject("contact") ?: return null
                val name = c.optString("name").trim()
                val phone = c.optString("phone").trim()
                val email = c.optString("email").trim()
                if (name.isEmpty() && phone.isEmpty() && email.isEmpty()) return null
                "Shall I save this as a new contact? " + read(listOf(name, phone, email, c.optString("company").trim()).filter { it.isNotEmpty() }.joinToString(", "))
            }
            "event" -> {
                val ev = json.optJSONObject("event") ?: return null
                val title = ev.optString("title").trim()
                val start = parseTime(ev.optString("start"))
                if (title.isEmpty() || start == null || eventTimeProblem(title, start) != null) return null
                val place = ev.optString("location").trim()
                "Shall I add this to your calendar? " + read("$title, ${NativeTools.friendly(start)}${if (place.isNotEmpty()) ", at $place" else ""}")
            }
            "note" -> {
                val t = json.optJSONObject("note")?.optString("text")?.trim().orEmpty()
                if (t.isEmpty()) return null
                "Shall I save this to your notes? " + read(t.take(160))
            }
            else -> null
        }
    }

    private fun eventProblem(ev: JSONObject): String {
        val title = ev.optString("title").trim().ifBlank { return "I can see an event but can't read its title or date. Hold it closer." }
        val start = parseTime(ev.optString("start")) ?: return "I can read \"$title\" but not its date and time."
        return eventTimeProblem(title, start) ?: "I couldn't read that event. Hold it closer."
    }

    private fun eventTimeProblem(title: String, start: Long): String? {
        // A poster for something already over (or a misread year) shouldn't land in the calendar silently.
        if (start < System.currentTimeMillis() - 86_400_000L) return "\"$title\" looks like it's already happened. Tell me the date if I misread it."
        com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.whenProblem(start)?.let { return "I read the date of \"$title\" as more than two years away. Tell me the date if I misread it." }
        return null
    }

    /** Saves what the first call read, after the user's yes. */
    private suspend fun save(json: JSONObject): String {
        val ctx = NativeTools.context
        val said = json.optString("say").trim()
        val result = when (json.optString("kind").lowercase()) {
            "contact" -> addContact(ctx, json.optJSONObject("contact") ?: JSONObject(), said)
            "event" -> addEvent(ctx, json.optJSONObject("event") ?: JSONObject(), said)
            "note" -> saveNote(json.optJSONObject("note")?.optString("text").orEmpty(), said)
            else -> "There's nothing to save."
        }
        json.optString("_key").takeIf { it.isNotEmpty() }?.let { NativeTools.repeatGuard.record(it, result) }
        return result
    }

    // ---- contact: open the phone's "new contact" form, filled in, so the user confirms with Save ----
    private fun addContact(ctx: Context, c: JSONObject, said: String): String {
        val name = c.optString("name").trim()
        if (name.isEmpty() && c.optString("phone").isBlank() && c.optString("email").isBlank()) {
            return "I can see a card but can't read a name, number or email. Hold it closer."
        }
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.NAME, name)
            // A South African number read off the card is saved as +27…; anything else is kept as printed.
            c.optString("phone").trim().takeIf { it.isNotBlank() }?.let { raw ->
                val check = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.check(raw, allowLandline = true)
                val phone = (check as? com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PhoneCheck.Valid)?.e164 ?: raw
                putExtra(ContactsContract.Intents.Insert.PHONE, phone)
            }
            c.optString("email").takeIf { it.isNotBlank() }?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
            c.optString("company").takeIf { it.isNotBlank() }?.let { putExtra(ContactsContract.Intents.Insert.COMPANY, it) }
            c.optString("job_title").takeIf { it.isNotBlank() }?.let { putExtra(ContactsContract.Intents.Insert.JOB_TITLE, it) }
            c.optString("address").takeIf { it.isNotBlank() }?.let { putExtra(ContactsContract.Intents.Insert.POSTAL, it) }
            val notes = listOfNotNull(c.optString("website").takeIf { it.isNotBlank() }).joinToString("\n")
            if (notes.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.NOTES, notes)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            ctx.startActivity(intent)
            val who = name.ifBlank { c.optString("phone") }
            "${said.ifBlank { "Found a business card." }} I've opened a new contact for $who on the phone; tap Save to keep it."
        } catch (e: Exception) {
            "Found ${name.ifBlank { "a contact" }}, but couldn't open the contacts app."
        }
    }

    // ---- event: add straight to the calendar when allowed, otherwise open the calendar's form ----
    private suspend fun addEvent(ctx: Context, ev: JSONObject, said: String): String = withContext(Dispatchers.IO) {
        val title = ev.optString("title").trim().ifBlank { return@withContext "I can see an event but can't read its title or date. Hold it closer." }
        val allDay = ev.optBoolean("all_day", false)
        val start = parseTime(ev.optString("start")) ?: return@withContext "I can read \"$title\" but not its date and time."
        eventTimeProblem(title, start)?.let { return@withContext it }
        val end = parseTime(ev.optString("end"))?.takeIf { it > start } ?: (start + if (allDay) 86_400_000L else 60 * 60_000L)
        val location = ev.optString("location").trim()
        val details = ev.optString("details").trim()

        if (NativeTools.granted(Manifest.permission.WRITE_CALENDAR)) {
            val calId = ctx.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI, arrayOf(CalendarContract.Calendars._ID),
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR} AND ${CalendarContract.Calendars.VISIBLE} = 1",
                null, "${CalendarContract.Calendars.IS_PRIMARY} DESC",
            )?.use { if (it.moveToFirst()) it.getLong(0) else null }
            if (calId != null) {
                val added = ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, ContentValues().apply {
                    put(CalendarContract.Events.CALENDAR_ID, calId)
                    put(CalendarContract.Events.TITLE, title)
                    put(CalendarContract.Events.DTSTART, start)
                    put(CalendarContract.Events.DTEND, end)
                    put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
                    put(CalendarContract.Events.EVENT_TIMEZONE, if (allDay) "UTC" else TimeZone.getDefault().id)
                    if (location.isNotEmpty()) put(CalendarContract.Events.EVENT_LOCATION, location)
                    if (details.isNotEmpty()) put(CalendarContract.Events.DESCRIPTION, details)
                })
                added?.lastPathSegment?.toLongOrNull()?.let { AppEvents.remember(ctx, it) }
                return@withContext "Added \"$title\" ${NativeTools.friendly(start)}${if (location.isNotEmpty()) " at $location" else ""} to your calendar."
            }
        }
        // No calendar permission: open the calendar app's new-event form, filled in.
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, allDay)
            if (location.isNotEmpty()) putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            if (details.isNotEmpty()) putExtra(CalendarContract.Events.DESCRIPTION, details)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            withContext(Dispatchers.Main) { ctx.startActivity(intent) }
            "I've opened \"$title\" ${NativeTools.friendly(start)} in your calendar; tap Save to add it."
        } catch (e: Exception) {
            "Found \"$title\" ${NativeTools.friendly(start)}, but couldn't open a calendar app."
        }
    }

    private fun parseTime(s: String): Long? {
        val t = s.trim()
        if (t.isEmpty()) return null
        for (p in listOf("yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd")) {
            runCatching { SimpleDateFormat(p, Locale.US).apply { timeZone = TimeZone.getDefault() }.parse(t)?.time }.getOrNull()?.let { return it }
        }
        return null
    }

    // ---- Wi-Fi: Android's own "save this network?" dialog (apps can't silently join networks) ----
    private suspend fun joinWifi(ctx: Context, w: JSONObject, said: String): String {
        val ssid = w.optString("ssid").trim().ifBlank { return "I can see Wi-Fi details but can't read the network name." }
        val password = w.optString("password")
        val security = w.optString("security").uppercase()
        if (Build.VERSION.SDK_INT < 30) return "The network is \"$ssid\"${if (password.isNotBlank()) " and the password is $password" else ""}. Add it in Wi-Fi settings."
        val suggestion = WifiNetworkSuggestion.Builder().setSsid(ssid).apply {
            when {
                password.isBlank() || security == "OPEN" -> {}
                security == "WEP" -> return "\"$ssid\" uses old WEP security, which Android can't add automatically. The password is $password."
                else -> setWpa2Passphrase(password)
            }
        }.build()
        val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).apply {
            putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, arrayListOf(suggestion))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            withContext(Dispatchers.Main) { ctx.startActivity(intent) }
            "Found the Wi-Fi network \"$ssid\". Android is asking whether to save it; tap Save to connect."
        } catch (e: Exception) {
            "The network is \"$ssid\"${if (password.isNotBlank()) " and the password is $password" else ""}, but I couldn't open the Wi-Fi dialog."
        }
    }

    // ---- note ----
    private fun saveNote(text: String, said: String): String {
        val t = text.trim().ifBlank { return said.ifBlank { "There's nothing readable to save." } }
        NoteStore.save(NoteStore.Note(content = t, tags = listOf("look-and-do")))
        return "${said.ifBlank { "Saved." }} I've saved it to your notes."
    }
}
