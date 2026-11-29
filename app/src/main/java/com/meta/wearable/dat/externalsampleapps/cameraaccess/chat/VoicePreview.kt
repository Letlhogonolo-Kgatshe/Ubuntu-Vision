package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** "▶ Test" in Settings: hear a voice before choosing it. */
object VoicePreview {
    private val http = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(40, TimeUnit.SECONDS).build()
    @Volatile private var ttsModel = "gemini-2.5-flash-preview-tts"

    /** Speaks a sample with one of Gemini's voices (same voices as Gemini Live). Returns an error message or null. */
    suspend fun gemini(voice: String): String? = withContext(Dispatchers.IO) {
        val key = SettingsManager.geminiAPIKey
        if (key.isBlank()) return@withContext "Add your Gemini key first."
        val pcm = try { requestAudio(key, voice, "Hi, I'm $voice. This is how I sound in Ubuntu Vision.", retried = false) }
            catch (e: Exception) { return@withContext e.message ?: "Couldn't play the sample." }
        play(pcm)
        null
    }

    /** Speaks a sample with the phone's own text-to-speech (OpenAI and Claude replies). */
    fun phone() {
        // About 4 s of speech; its end isn't reported here, so block the mic for that long.
        com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.sampleFor(4_500)
        Speaker.say("Hi, this is how Ubuntu Vision sounds when it reads replies aloud.")
    }

    private fun requestAudio(key: String, voice: String, text: String, retried: Boolean): ByteArray {
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Say cheerfully: $text")))))
            .put("generationConfig", JSONObject()
                .put("responseModalities", JSONArray().put("AUDIO"))
                .put("speechConfig", JSONObject().put("voiceConfig", JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice)))))
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$ttsModel:generateContent")
            .header("x-goog-api-key", key)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message") }.getOrNull()
                val suggested = msg?.let { Regex("use models/([\\w.\\-]+)").find(it)?.groupValues?.get(1) }
                if (!retried && suggested != null) { ttsModel = suggested; return requestAudio(key, voice, text, true) }
                throw IllegalStateException("Voice sample unavailable: ${msg ?: "HTTP ${resp.code}"}")
            }
            val data = JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
                ?.optJSONArray("parts")?.optJSONObject(0)?.optJSONObject("inlineData")?.optString("data")
                ?: throw IllegalStateException("No audio in the reply.")
            return Base64.decode(data, Base64.DEFAULT)
        }
    }

    /** Gemini returns 24 kHz mono 16-bit PCM. */
    private fun play(pcm: ByteArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(24000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size)
            .build()
        com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.sampleStarted()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size / 48L) + 300) // 24 kHz × 2 bytes = 48 bytes per ms
        } finally {
            track.release()
            com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.sampleFinished()
        }
    }
}
