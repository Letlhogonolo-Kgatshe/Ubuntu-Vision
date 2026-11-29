package com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini

import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.WebSearch
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Google Search in Gemini Live (owner, 28 Nov; approved mockup): the Live API's built-in `googleSearch` tool, using
 * only the Gemini key. When Gemini searched, its sources show as a small line under the answer, with Google's search
 * suggestion as a chip. If Google search isn't available on the key (the free tier, a quota), the session reconnects
 * without it and Gemini gets [WebSearchTool] instead (DuckDuckGo, or Tavily with a key).
 */
object GeminiSearch {
    /** Google refused search on this key during this run of the app; tried again after the switch is turned on again. */
    @Volatile var unavailable = false

    /** Whether the next Gemini Live session asks for Google Search. */
    fun useGoogle(): Boolean = runCatching { SettingsManager.geminiWebSearch }.getOrDefault(true) && !unavailable

    /** What Gemini searched for one answer: the sites it used and its search words (for Google's suggestion chip). */
    data class Sources(val line: String, val query: String?, val at: Long = System.currentTimeMillis())

    private val _latest = MutableStateFlow<Sources?>(null)
    val latest: StateFlow<Sources?> = _latest.asStateFlow()

    fun post(titles: List<String>, query: String?) {
        val line = sourcesLine(titles) ?: return
        _latest.value = Sources(line, query?.trim()?.takeIf { it.isNotEmpty() })
    }

    fun dismiss() { _latest.value = null }

    /** "Sources: checkers.co.za · google.com" (three at most, repeats dropped); null when there are none. */
    fun sourcesLine(titles: List<String>): String? {
        val sites = titles.map { it.trim().removePrefix("www.") }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(3)
        return if (sites.isEmpty()) null else "Sources: " + sites.joinToString(" · ")
    }

    /** Whether a closed connection's reason says Google refused the search tool (so: reconnect without it). */
    fun looksLikeSearchRefusal(reason: String?): Boolean {
        val r = reason?.lowercase() ?: return false
        return "search" in r || "grounding" in r
    }

    /** The Google results page for the suggestion chip. */
    fun searchUrl(query: String): String = "https://www.google.com/search?q=" + java.net.URLEncoder.encode(query, "UTF-8")
}

/** Free web search for Gemini when Google Search is off or not available on the key (Gemini Live only). */
object WebSearchTool : NativeTool {
    override val name = "web_search"
    override val description = "Search the web for anything current or local: news, prices, opening hours, sports results, " +
        "weather elsewhere, facts you're unsure of. Returns short search results; answer from them with the actual figures."
    override val parameters = NativeTools.schema(listOf("query"), "query" to ("string" to "What to search for, in a few words"))

    override suspend fun execute(args: JSONObject): String {
        val q = args.optString("query").trim()
        if (q.isEmpty()) return "What should I search for?"
        val results = runCatching { WebSearch.search(q) }.getOrDefault("").take(2000)
        return if (results.isBlank()) "The web search found nothing for \"$q\"." else Untrusted.wrap("web search", results)
    }
}
