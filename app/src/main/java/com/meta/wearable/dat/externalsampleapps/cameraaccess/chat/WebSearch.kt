package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.text.Html
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

// Port of the iOS OpenVision app's WebSearchService:
// 1) Tavily when a key is set (live content, built for LLMs)
// 2) DuckDuckGo Instant Answer (facts, definitions; no key)
// 3) DuckDuckGo HTML result snippets (no key; unofficial endpoint, may rate-limit)
object WebSearch {
    private const val TAG = "WebSearch"
    private val client = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String): String = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext ""
        tavily(q)?.takeIf { it.isNotEmpty() }
            ?: instantAnswer(q)?.takeIf { it.isNotEmpty() }
            ?: htmlResults(q)
    }

    private fun tavily(query: String): String? {
        val key = SettingsManager.tavilyAPIKey.trim()
        if (key.isEmpty()) return null
        return try {
            val body = JSONObject()
                .put("api_key", key)
                .put("query", query)
                .put("search_depth", "basic")
                .put("max_results", 5)
                .put("include_answer", true)
                .toString().toRequestBody("application/json".toMediaType())
            client.newCall(Request.Builder().url("https://api.tavily.com/search").post(body).build()).execute().use { resp ->
                if (!resp.isSuccessful) { Log.w(TAG, "Tavily HTTP ${resp.code}"); return null }
                val json = JSONObject(resp.body?.string() ?: return null)
                val parts = mutableListOf<String>()
                json.optString("answer").takeIf { it.isNotBlank() }?.let { parts += it.take(800) }
                val results = json.optJSONArray("results")
                if (results != null) {
                    for (i in 0 until minOf(4, results.length())) {
                        val r = results.optJSONObject(i) ?: continue
                        val content = r.optString("content").trim()
                        if (content.isEmpty()) continue
                        val title = r.optString("title")
                        val snippet = content.take(350)
                        parts += if (title.isEmpty()) snippet else "$title: $snippet"
                    }
                }
                parts.joinToString("\n").take(2600).ifEmpty { null }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Tavily error: ${Redact.clean(e.message)}"); null
        }
    }

    private fun instantAnswer(query: String): String? = try {
        val url = "https://api.duckduckgo.com/?q=${enc(query)}&format=json&no_html=1&skip_disambig=1"
        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JSONObject(resp.body?.string() ?: return null)
            json.optString("Answer").takeIf { it.isNotBlank() }
                ?: json.optString("AbstractText").takeIf { it.isNotBlank() }?.let { abs ->
                    val src = json.optString("AbstractSource")
                    if (src.isEmpty()) abs else "$abs (via $src)"
                }
                ?: json.optJSONArray("RelatedTopics")?.let { topics ->
                    (0 until minOf(3, topics.length()))
                        .mapNotNull { topics.optJSONObject(it)?.optString("Text")?.takeIf { t -> t.isNotBlank() } }
                        .joinToString(". ").ifEmpty { null }
                }
        }
    } catch (e: Exception) { null }

    private fun htmlResults(query: String): String = try {
        val request = Request.Builder()
            .url("https://html.duckduckgo.com/html/?q=${enc(query)}")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
            .header("Accept", "text/html")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return ""
            val html = resp.body?.string() ?: return ""
            Regex("class=\"result__snippet\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html)
                .map { stripHtml(it.groupValues[1]) }
                .filter { it.length > 20 }
                .take(5)
                .mapIndexed { i, s -> "${i + 1}. $s" }
                .joinToString("\n")
        }
    } catch (e: Exception) {
        Log.w(TAG, "DuckDuckGo error: ${Redact.clean(e.message)}"); ""
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    @Suppress("DEPRECATION")
    private fun stripHtml(s: String): String = Html.fromHtml(s).toString().replace(Regex("\\s+"), " ").trim()
}
