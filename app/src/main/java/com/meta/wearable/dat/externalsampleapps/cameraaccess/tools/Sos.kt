package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.SmsManager
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.Speaker
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * SOS (idea from CJ): "Ok Vision, help" → 5-second countdown you can cancel → a text message with your
 * location to your emergency contact (Settings → Emergency contact).
 *
 * The contact is set in Settings for now; later the assistant can learn it from messages / connected apps.
 */
object Sos {
    private const val TAG = "Sos"
    const val COUNTDOWN_SECONDS = 5

    data class State(val secondsLeft: Int? = null, val result: String? = null) {
        val counting get() = secondsLeft != null
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private val main = Handler(Looper.getMainLooper())
    private var ctx: Context? = null

    val contactName get() = SettingsManager.emergencyContactName
    val contactNumber get() = SettingsManager.emergencyContactNumber
    /** Set and a real SA cellphone number (SOS sends an SMS). */
    val isConfigured get() = (com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.check(contactNumber) as? com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PhoneCheck.Valid)?.isMobile == true

    /** Starts the countdown. Returns what to tell the user. */
    fun trigger(context: Context, reason: String = ""): String {
        if (!isConfigured) return "No emergency contact is set. Add one in Settings → Emergency contact."
        ctx = context.applicationContext
        if (_state.value.counting) return "SOS is already counting down."
        val who = contactName.ifBlank { contactNumber }
        Speaker.say("Sending an SOS to $who in $COUNTDOWN_SECONDS seconds. Tap cancel to stop.")
        tick(COUNTDOWN_SECONDS, reason)
        return "SOS countdown started: a message with your location goes to $who in $COUNTDOWN_SECONDS seconds unless you cancel."
    }

    fun cancel() {
        main.removeCallbacksAndMessages(null)
        if (_state.value.counting) Speaker.say("SOS cancelled.")
        _state.value = State(result = "Cancelled")
    }

    fun dismiss() { _state.value = State() }

    private fun tick(left: Int, reason: String) {
        _state.value = State(secondsLeft = left)
        if (left <= 0) { send(reason); return }
        main.postDelayed({ if (_state.value.counting) tick(left - 1, reason) }, 1000)
    }

    @SuppressLint("MissingPermission")
    private fun send(reason: String) {
        val c = ctx ?: return
        if (!NativeTools.granted(Manifest.permission.SEND_SMS)) {
            _state.value = State(result = "Couldn't send: SMS permission is off. Allow it in Settings → Emergency contact.")
            Speaker.say("I couldn't send the SOS because SMS permission is off.")
            return
        }
        val text = buildString {
            append("SOS from Ubuntu Vision: I need help.")
            if (reason.isNotBlank()) append(" ").append(reason.take(100))
            lastLocation(c)?.let { (lat, lon) -> append(" My location: https://maps.google.com/?q=%.5f,%.5f".format(lat, lon)) }
                ?: append(" (Location unavailable.)")
        }
        try {
            val sms = if (Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java) else @Suppress("DEPRECATION") SmsManager.getDefault()
            sms.sendMultipartTextMessage(contactNumber, null, sms.divideMessage(text), null, null)
            val who = contactName.ifBlank { contactNumber }
            _state.value = State(result = "SOS sent to $who.")
            com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Privacy.recordSosClip(c)
            Speaker.say("SOS sent to $who.")
        } catch (e: Exception) {
            Log.e(TAG, "SOS send failed", e)
            _state.value = State(result = "Couldn't send the SOS: ${e.message}")
            Speaker.say("I couldn't send the SOS.")
        }
    }

    @SuppressLint("MissingPermission")
    private fun lastLocation(c: Context): Pair<Double, Double>? {
        if (!NativeTools.granted(Manifest.permission.ACCESS_COARSE_LOCATION) && !NativeTools.granted(Manifest.permission.ACCESS_FINE_LOCATION)) return null
        return runCatching {
            val lm = c.getSystemService(LocationManager::class.java)
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }?.let { it.latitude to it.longitude }
        }.getOrNull()
    }
}

object SosTool : NativeTool {
    override val name = "sos"
    override val description = "Emergency: send an SOS text with the user's location to their emergency contact after a 5-second countdown they can cancel. Use ONLY when the user clearly asks for help in an emergency (\"help\", \"SOS\", \"call for help\", \"I've been hurt\"). Also 'status' to say who the emergency contact is."
    override val parameters = NativeTools.schema(
        emptyList(),
        "action" to ("string" to "send (default) or status"),
        "reason" to ("string" to "Optional short reason to include, e.g. 'I fell'"),
    )

    override suspend fun execute(args: JSONObject): String {
        if (args.optString("action").lowercase() == "status") {
            return if (Sos.isConfigured) "Your emergency contact is ${Sos.contactName.ifBlank { Sos.contactNumber }}." else "No emergency contact is set yet."
        }
        val ctx = NativeTools.context
        var reply = ""
        Handler(Looper.getMainLooper()).post { reply = Sos.trigger(ctx, args.optString("reason")) }
        kotlinx.coroutines.delay(150)
        return reply.ifBlank { "SOS countdown started." }
    }
}
