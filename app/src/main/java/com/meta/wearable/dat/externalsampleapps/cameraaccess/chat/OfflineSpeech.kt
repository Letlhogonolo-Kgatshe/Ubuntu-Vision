package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState
import java.util.Locale

/**
 * Hearing the user with no signal (offline test, 1 Dec).
 *
 * The phone's default recogniser (Google's speech service) needs its own offline pack and failed with error 12/13 in
 * airplane mode. Android 12+ also has an on-device recogniser (Android System Intelligence). With no internet we use
 * that one, and while the phone is on Wi-Fi we ask Android to fetch its English model so it's ready before it's needed.
 */
object OfflineSpeech {
    private const val TAG = "OfflineSpeech"

    /** The language tag the on-device recogniser has installed for English, once known (e.g. "en-US"). */
    @Volatile var installedEnglish: String? = null
        private set
    private var checked = false

    /** Asked of Android each time (not a cached flag): with no working internet, use the on-device recogniser. */
    private fun useOnDevice(ctx: Context): Boolean =
        !com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.online() &&
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx) }.getOrDefault(false)

    /** A recogniser for right now: on-device with no internet (when the phone has one), else the default. Main thread. */
    fun create(ctx: Context): SpeechRecognizer =
        if (useOnDevice(ctx)) {
            Log.d(TAG, "No internet: using the on-device recogniser (${installedEnglish ?: "model not confirmed"})")
            SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
        } else {
            Log.d(TAG, "Default recogniser (online=${com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.online()})")
            SpeechRecognizer.createSpeechRecognizer(ctx)
        }

    /** The language to ask for: the installed on-device English tag when offline and the phone speaks English. */
    fun languageTag(ctx: Context): String = tagFor(ctx, Locale.getDefault().toLanguageTag())

    /** [tag], or the installed on-device English tag in its place when offline (on-device may have en-US, not en-ZA). */
    fun tagFor(ctx: Context, tag: String): String {
        val installed = installedEnglish
        return if (installed != null && tag.startsWith("en") && useOnDevice(ctx)) installed else tag
    }

    /**
     * Once per app start: see whether the on-device recogniser has English (a local check) and, on Wi-Fi, if it can
     * but doesn't yet, ask Android to download it (Android does the download; nothing goes through the app). Main thread.
     */
    fun prepare(ctx: Context) {
        if (checked || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (!runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx) }.getOrDefault(false)) return
        checked = true
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences("offline_speech", Context.MODE_PRIVATE)
        val rec = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(app) }.getOrNull() ?: return
        val want = Locale.getDefault().toLanguageTag().takeIf { it.startsWith("en") } ?: "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, want)
        runCatching {
            rec.checkRecognitionSupport(intent, app.mainExecutor, object : RecognitionSupportCallback {
                override fun onSupportResult(s: RecognitionSupport) {
                    val installed = s.installedOnDeviceLanguages
                    Log.d(TAG, "On-device: installed=$installed pending=${s.pendingOnDeviceLanguages} supported=${s.supportedOnDeviceLanguages.size}")
                    installedEnglish = installed.firstOrNull { it.equals(want, true) } ?: installed.firstOrNull { it.startsWith("en") }
                    val englishTag = s.supportedOnDeviceLanguages.firstOrNull { it.equals(want, true) }
                        ?: s.supportedOnDeviceLanguages.firstOrNull { it.startsWith("en") }
                    val wifi = NetworkState.online.value && !NetworkState.onMobileData
                    if (wifi && installedEnglish == null && englishTag != null && s.pendingOnDeviceLanguages.none { it.startsWith("en") } &&
                        // Android shows its own download screen: ask once, never on every app start.
                        !prefs.getBoolean("asked_en", false)) {
                        prefs.edit().putBoolean("asked_en", true).apply()
                        Log.d(TAG, "Asking Android to download on-device speech for $englishTag")
                        runCatching { rec.triggerModelDownload(Intent(intent).putExtra(RecognizerIntent.EXTRA_LANGUAGE, englishTag)) }
                            .onFailure { Log.w(TAG, "Model download request failed: ${it.message}") }
                    }
                    app.mainExecutor.execute { rec.destroy() }
                }

                override fun onError(error: Int) {
                    Log.w(TAG, "On-device support check failed: $error")
                    app.mainExecutor.execute { rec.destroy() }
                }
            })
        }.onFailure { Log.w(TAG, "On-device support check threw: ${it.message}"); rec.destroy() }
    }
}
