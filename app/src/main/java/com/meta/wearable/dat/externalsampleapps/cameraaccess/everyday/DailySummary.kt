package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

/**
 * What "give me a summary of the day" includes, and in which order (Settings → Phone tools & alerts →
 * Daily summary). Pure Kotlin so the choices and the assembly are unit-tested; [DailyBriefingTool] fetches.
 */
object DailySummary {
    /** The parts the briefing knows how to fetch. [id] is what is saved, so never rename one. */
    enum class Part(val id: String, val title: String, val subtitle: String, val onByDefault: Boolean) {
        WEATHER("weather", "Weather", "Now, high and low, rain chance", true),
        CALENDAR("calendar", "Calendar", "Today's events", true),
        REMINDERS("reminders", "Reminders and timers", "What's still to come", true),
        MEALS("meals", "Meals", "Calories so far against your goal", true),
        MARKETS("markets", "Markets", "JSE, S&P 500, rand/dollar, gold, oil: real figures", false),
        NEWS("news", "News headlines", "Three top SA stories", false),
    }

    /** One line of the list: a built-in [part], or the user's own item ([text], looked up on the web). */
    data class Item(val id: String, val on: Boolean, val text: String = "") {
        val part: Part? get() = Part.entries.firstOrNull { it.id == id }
        val isCustom: Boolean get() = part == null
    }

    const val MAX_CUSTOM = 8
    const val MAX_TEXT = 80
    private const val CUSTOM_PREFIX = "own-"

    val DEFAULT: List<Item> = Part.entries.map { Item(it.id, it.onByDefault) }

    /** Saved form: one item per line, "id<TAB>1|0<TAB>text". */
    fun encode(items: List<Item>): String =
        items.joinToString("\n") { "${it.id}\t${if (it.on) 1 else 0}\t${clean(it.text)}" }

    /**
     * Reads the saved form. Unknown or broken lines are skipped, duplicates dropped, and built-in parts missing from
     * the saved list (added in a later version) are appended with their default state, so nothing silently vanishes.
     */
    fun decode(saved: String?): List<Item> {
        if (saved.isNullOrBlank()) return DEFAULT
        val seen = HashSet<String>()
        var customs = 0
        val items = saved.lines().mapNotNull { line ->
            val cols = line.split('\t')
            if (cols.size < 2) return@mapNotNull null
            val id = cols[0].trim()
            val item = Item(id, cols[1].trim() == "1", cols.getOrElse(2) { "" }.let(::clean))
            when {
                id.isEmpty() || id in seen -> null
                item.part != null -> item.copy(text = "")
                id.startsWith(CUSTOM_PREFIX) && item.text.isNotEmpty() && customs < MAX_CUSTOM -> item.also { customs++ }
                else -> null
            }?.also { seen += id }
        }
        val missing = Part.entries.filter { p -> items.none { it.id == p.id } }.map { Item(it.id, it.onByDefault) }
        return items + missing
    }

    /** Adds the user's own item (switched on, at the end). Unchanged when the text is blank, a repeat or over the limit. */
    fun add(items: List<Item>, text: String): List<Item> {
        val t = clean(text)
        if (t.isEmpty() || items.count { it.isCustom } >= MAX_CUSTOM) return items
        if (items.any { it.isCustom && it.text.equals(t, ignoreCase = true) }) return items
        var n = 1
        while (items.any { it.id == "$CUSTOM_PREFIX$n" }) n++
        return items + Item("$CUSTOM_PREFIX$n", true, t)
    }

    /** Removes one of the user's own items; built-in parts can only be switched off. */
    fun remove(items: List<Item>, id: String): List<Item> = items.filterNot { it.id == id && it.isCustom }

    fun toggle(items: List<Item>, id: String, on: Boolean): List<Item> = items.map { if (it.id == id) it.copy(on = on) else it }

    /** Moves the item at [from] to [to] (both clamped to the list). */
    fun move(items: List<Item>, from: Int, to: Int): List<Item> {
        if (from !in items.indices) return items
        val target = to.coerceIn(0, items.lastIndex)
        if (target == from) return items
        return items.toMutableList().apply { add(target, removeAt(from)) }
    }

    /**
     * The items to fetch, in order. [marketsAsked] is the assistant's flag: true when the user asked about the markets
     * ("brief me and how are the markets"), so they're added even if switched off; false leaves them out.
     */
    fun plan(items: List<Item>, marketsAsked: Boolean? = null): List<Item> {
        val on = items.filter { it.on && (it.part != Part.MARKETS || marketsAsked != false) }
        return if (marketsAsked == true && on.none { it.part == Part.MARKETS }) on + Item(Part.MARKETS.id, true) else on
    }

    /**
     * Builds the briefing: fetches each planned item in order and joins the answers, one per line. Items with nothing
     * to say (fetch returned null or blank, or threw) are left out; if nothing is left, says so.
     */
    suspend fun assemble(items: List<Item>, marketsAsked: Boolean? = null, fetch: suspend (Item) -> String?): String {
        val planned = plan(items, marketsAsked)
        if (planned.isEmpty()) return "The daily summary has everything switched off. Tell the user they can choose what it includes in Settings, Phone tools and alerts, Daily summary."
        val parts = planned.mapNotNull { item -> runCatching { fetch(item) }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() } }
        return parts.joinToString("\n").ifEmpty { "Nothing to report for today's summary right now." }
    }

    /** The web query for one of the user's own items. */
    fun customQuery(text: String): String = "$text today"

    private fun clean(text: String): String = text.replace(Regex("[\\t\\r\\n]+"), " ").trim().take(MAX_TEXT)
}
