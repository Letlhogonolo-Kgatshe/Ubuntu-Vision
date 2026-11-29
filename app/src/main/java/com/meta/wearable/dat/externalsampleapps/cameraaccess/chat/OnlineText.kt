package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.graphics.Bitmap
import android.util.Base64
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * One-off text generation with the user's online AI (meeting summaries, online translation):
 * OpenAI or Claude when selected, otherwise Gemini, falling back to whichever key is set.
 * OpenClaw is an agent, so it isn't used for this.
 */
object OnlineText {
    // 45 s per attempt: long enough for a meeting summary, short enough that a stuck request is retried.
    private val http = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(45, TimeUnit.SECONDS).build()

    val isAvailable: Boolean
        get() = SettingsManager.geminiAPIKey.isNotBlank() ||
            CloudChat.endpointFor(SettingsManager.BACKEND_OPENAI) != null ||
            SettingsManager.claudeAPIKey.isNotBlank()

    /** Returns the reply and the name of the model family that wrote it. */
    /** [image]: an optional photo (the camera frame) sent with the prompt. */
    suspend fun complete(system: String, prompt: String, json: Boolean = false, image: Bitmap? = null, imageMaxPx: Int = 1024): Pair<String, String> = withContext(Dispatchers.IO) {
        val imageB64 = image?.let { jpegBase64(it, imageMaxPx) }
        val order = when (SettingsManager.aiBackend) {
            SettingsManager.BACKEND_OPENAI -> listOf("openai", "gemini", "claude")
            SettingsManager.BACKEND_CLAUDE -> listOf("claude", "gemini", "openai")
            else -> listOf("gemini", "openai", "claude")
        }
        var lastError: Exception? = null
        for (which in order) {
            try {
                when (which) {
                    "gemini" -> if (SettingsManager.geminiAPIKey.isNotBlank()) return@withContext gemini(system, prompt, json, imageB64) to "Gemini"
                    "openai" -> CloudChat.endpointFor(SettingsManager.BACKEND_OPENAI)?.let { return@withContext CloudChat.completeText(it, system, prompt, imageB64) to "OpenAI" }
                    "claude" -> if (SettingsManager.claudeAPIKey.isNotBlank()) return@withContext ClaudeText.complete(system, prompt, imageB64) to "Claude"
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("No online AI key is set. Add a Gemini, OpenAI or Claude key in Settings.")
    }

    /** Gemini text model. Google retires models; on "no longer available" we switch to the one it names. */
    @Volatile private var geminiModel = "gemini-3.8-flash"

    /** Retries Google's temporary "high demand" / rate-limit errors (503, 429) with short back-off. */
    private fun gemini(system: String, prompt: String, json: Boolean, imageB64: String?): String {
        var wait = 1500L
        repeat(3) { attempt ->
            try {
                return geminiOnce(system, prompt, json, imageB64)
            } catch (e: GeminiBusy) {
                if (attempt == 2) {
                    // Still busy: try once with another Flash model this key can use (lighter ones are busier less).
                    val other = otherFlashModel()
                    if (other != null) {
                        val previous = geminiModel
                        geminiModel = other
                        try { return geminiOnce(system, prompt, json, imageB64) } catch (_: Exception) { geminiModel = previous }
                    }
                    throw IllegalStateException("Gemini is busy right now (high demand). Try again in a minute.")
                }
                Thread.sleep(wait); wait *= 2
            }
        }
        error("unreachable")
    }

    /** Another Flash model that supports generateContent for this key, "lite" first (asked from Google's model list). */
    private fun otherFlashModel(): String? = runCatching {
        val req = Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200")
            .header("x-goog-api-key", SettingsManager.geminiAPIKey).build()
        val models = http.newCall(req).execute().use { JSONObject(it.body?.string().orEmpty()).optJSONArray("models") } ?: return null
        (0 until models.length()).map { models.getJSONObject(it) }
            .filter { m ->
                val name = m.optString("name").removePrefix("models/")
                val methods = m.optJSONArray("supportedGenerationMethods")
                name != geminiModel && name.contains("flash") && !name.contains("image") && !name.contains("tts") && !name.contains("live") &&
                    !name.contains("audio") && methods != null && (0 until methods.length()).any { methods.optString(it) == "generateContent" }
            }
            .map { it.optString("name").removePrefix("models/") }
            .sortedWith(compareByDescending<String> { it.contains("lite") }.thenByDescending { it })
            .firstOrNull()
    }.getOrNull()

    private class GeminiBusy : Exception()

    private fun geminiOnce(system: String, prompt: String, json: Boolean, imageB64: String?, retried: Boolean = false): String {
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        imageB64?.let { parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", it))) }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
        if (json) body.put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$geminiModel:generateContent")
            .header("x-goog-api-key", SettingsManager.geminiAPIKey)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message") }.getOrNull()
                val suggested = msg?.let { Regex("use models/([\\w.\\-]+)").find(it)?.groupValues?.get(1) }
                if (!retried && suggested != null && suggested != geminiModel) {
                    geminiModel = suggested
                    return geminiOnce(system, prompt, json, imageB64, retried = true)
                }
                if (resp.code == 503 || resp.code == 429 || msg?.contains("high demand", ignoreCase = true) == true) throw GeminiBusy()
                throw IllegalStateException("Gemini: ${msg ?: "HTTP ${resp.code}"}")
            }
            val parts = JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?: throw IllegalStateException("Gemini returned no text.")
            return (0 until parts.length()).joinToString("") { parts.optJSONObject(it)?.optString("text").orEmpty() }
        }
    }
}

/**
 * Camera frame → base64 JPEG, at most [maxPx] on the long side. 1024 (~1k image tokens) keeps replies fast;
 * reading whole pages and cards asks for 1600, where small print needs it.
 */
internal fun jpegBase64(bitmap: Bitmap, maxPx: Int = 1024): String {
    val max = maxPx.toFloat()
    val scaled = if (bitmap.width > max || bitmap.height > max) {
        val s = max / maxOf(bitmap.width, bitmap.height)
        Bitmap.createScaledBitmap(bitmap, (bitmap.width * s).toInt(), (bitmap.height * s).toInt(), true)
    } else bitmap
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
