package com.meta.wearable.dat.externalsampleapps.cameraaccess.memory

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ChatMessage
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.MessageRole
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Long-term memory shared by every AI backend (ideas from smart-glasses-ai-agent, CJ and Avenkin):
 * - "Remember that…" saves a fact; facts are also picked up from conversations (can be turned off).
 * - Each fact has a stable key ("parking_spot", "person:thandi"); a newer fact with the same key
 *   replaces the old one ("the newest is the truth").
 * - Plans and reminders can expire, and are dropped once their day has passed.
 * - Stored only on the phone; the most relevant facts are added to the assistant's instructions.
 */
object Memory {
    private const val TAG = "Memory"
    private const val MAX_ITEMS = 500
    private const val PROMPT_CHARS = 2500

    enum class Category(val label: String) { PERSON("People"), PLACE("Places"), PLAN("Plans"), PREFERENCE("Preferences"), FACT("Facts") }

    data class Item(
        val id: String = UUID.randomUUID().toString(),
        val key: String,
        val text: String,
        val category: Category = Category.FACT,
        val createdAt: Long = System.currentTimeMillis(),
        val updatedAt: Long = System.currentTimeMillis(),
        val expiresAt: Long? = null,
        val learned: Boolean = false, // true = picked up automatically, false = the user asked
    )

    private val gson = Gson()
    private val lock = Any()
    private var file: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _items = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = _items.asStateFlow()

    fun init(context: Context) {
        val f = File(context.filesDir, "memory.json")
        file = f
        if (f.exists()) {
            runCatching { gson.fromJson<List<Item>>(f.readText(), object : TypeToken<List<Item>>() {}.type) }
                .getOrNull()?.let { _items.value = it }
        }
        dropExpired()
    }

    // ---------------- store ----------------

    fun normalizeKey(key: String) = key.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9:_]+"), "_").trim('_').take(60)

    /** Saves or replaces (same key) a fact. */
    fun upsert(key: String, text: String, category: Category, expiresAt: Long? = null, learned: Boolean = false): Item = synchronized(lock) {
        val k = normalizeKey(key.ifBlank { text.take(40) })
        val now = System.currentTimeMillis()
        val list = _items.value.toMutableList()
        val i = list.indexOfFirst { it.key == k }
        val item = if (i >= 0) {
            list[i].copy(text = text.trim(), category = category, updatedAt = now, expiresAt = expiresAt, learned = learned && list[i].learned)
                .also { list[i] = it }
        } else {
            Item(key = k, text = text.trim(), category = category, expiresAt = expiresAt, learned = learned).also { list += it }
        }
        save(list.sortedByDescending { it.updatedAt }.take(MAX_ITEMS))
        item
    }

    fun edit(id: String, text: String) = synchronized(lock) {
        save(_items.value.map { if (it.id == id) it.copy(text = text.trim(), updatedAt = System.currentTimeMillis(), learned = false) else it })
    }

    fun delete(id: String) = synchronized(lock) { save(_items.value.filterNot { it.id == id }) }
    fun forgetKey(key: String) = synchronized(lock) { save(_items.value.filterNot { it.key == normalizeKey(key) }) }
    fun deleteAll() = synchronized(lock) { save(emptyList()) }

    fun search(query: String): List<Item> {
        val words = query.lowercase().split(Regex("\\W+")).filter { it.length > 2 }
        if (words.isEmpty()) return emptyList()
        return active().map { it to words.count { w -> it.text.lowercase().contains(w) || it.key.contains(w) } }
            .filter { it.second > 0 }.sortedWith(compareByDescending<Pair<Item, Int>> { it.second }.thenByDescending { it.first.updatedAt })
            .map { it.first }
    }

    private fun active(): List<Item> { dropExpired(); return _items.value }

    private fun dropExpired() = synchronized(lock) {
        val now = System.currentTimeMillis()
        val kept = _items.value.filter { it.expiresAt == null || it.expiresAt > now }
        if (kept.size != _items.value.size) save(kept)
    }

    private fun save(list: List<Item>) {
        _items.value = list
        runCatching { file?.writeText(gson.toJson(list)) }
    }

    // ---------------- prompt ----------------

    /** What the assistant should know about the user, newest first, within a size budget. */
    fun promptBlock(): String {
        if (!SettingsManager.memoryEnabled) return ""
        val items = active()
        if (items.isEmpty()) return ""
        val sb = StringBuilder("What you know about the user (from earlier conversations; newest is most reliable). Use it naturally when relevant; don't recite it:\n")
        for (it in items.sortedByDescending { it.updatedAt }) {
            val line = "- ${it.text}\n"
            if (sb.length + line.length > PROMPT_CHARS) break
            sb.append(line)
        }
        return sb.toString().trim()
    }

    // ---------------- learning from conversations ----------------

    /**
     * Picks durable facts out of a finished conversation with the online AI and stores them.
     * Runs in the background after a session ends; does nothing if auto-learning is off.
     */
    fun learnFrom(messages: List<ChatMessage>) {
        if (!SettingsManager.memoryEnabled || !SettingsManager.memoryAutoLearn) return
        val userLines = messages.filter { it.role == MessageRole.USER }
        if (userLines.sumOf { it.text.length } < 20 || !OnlineText.isAvailable) return
        val transcript = messages.filter { it.role != MessageRole.TOOL }
            .joinToString("\n") { (if (it.role == MessageRole.USER) "User: " else "Assistant: ") + it.text }
            .takeLast(6000)
        val known = _items.value.take(80).joinToString("\n") { "${it.key}: ${it.text}" }
        scope.launch {
            try {
                val (reply, _) = OnlineText.complete(LEARN_SYSTEM, learnPrompt(transcript, known), json = true)
                apply(reply)
            } catch (e: Exception) {
                Log.w(TAG, "Learning skipped: ${Redact.clean(e.message)}")
            }
        }
    }

    private fun learnPrompt(transcript: String, known: String): String {
        val today = SimpleDateFormat("EEEE d MMMM yyyy", Locale.ENGLISH).format(Date())
        return """Today is $today.

Already remembered (key: fact):
${known.ifBlank { "(nothing yet)" }}

Conversation:
$transcript

Reply with ONLY JSON: {"remember":[{"key":"","text":"","category":"person|place|plan|preference|fact","expires_in_days":null}],"forget":["key"]}"""
    }

    private const val LEARN_SYSTEM = """You maintain a personal memory for a smart-glasses assistant. From the conversation, pick out durable facts about the USER's life worth remembering later: people they mention (names, relationships), places (where they parked, home area, favourite spots), plans and appointments, preferences (food, language, routines) and other personal facts they state.
Rules:
- Only facts the user said or confirmed about themselves or their life. Not general knowledge, not what the assistant said, not questions.
- Write each fact as a short sentence in third person ("The user's sister is Thandi.").
- Reuse an existing key when a fact updates it (e.g. a new parking spot replaces "parking_spot"); put keys of facts that are no longer true in "forget".
- Plans and one-off reminders get expires_in_days (1 for today, the number of days until the event plus 1 otherwise); lasting facts use null.
- Never store passwords, PINs, ID or bank numbers, or health details unless the user explicitly asked you to remember them.
- If there is nothing worth remembering, return {"remember":[],"forget":[]}."""

    private fun apply(reply: String) {
        val start = reply.indexOf('{'); val end = reply.lastIndexOf('}')
        if (start !in 0 until end) return
        val json = JSONObject(reply.substring(start, end + 1))
        json.optJSONArray("forget")?.let { arr -> for (i in 0 until arr.length()) forgetKey(arr.optString(i)) }
        val arr = json.optJSONArray("remember") ?: return
        var n = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val text = o.optString("text").trim()
            if (text.isEmpty()) continue
            val days = if (o.isNull("expires_in_days")) null else o.optInt("expires_in_days", 0).takeIf { it > 0 }
            upsert(
                key = o.optString("key"),
                text = text,
                category = parseCategory(o.optString("category")),
                expiresAt = days?.let { System.currentTimeMillis() + it * 86_400_000L },
                learned = true,
            )
            n++
        }
        Log.d(TAG, "Learned $n fact(s)")
    }

    fun parseCategory(s: String) = when (s.trim().lowercase()) {
        "person", "people" -> Category.PERSON
        "place", "places", "location" -> Category.PLACE
        "plan", "plans", "event", "reminder" -> Category.PLAN
        "preference", "preferences" -> Category.PREFERENCE
        else -> Category.FACT
    }
}

/** "Remember that my sister is Thandi", "What do you know about my car?", "Forget where I parked". */
object MemoryTool : NativeTool {
    override val name = "memory"
    override val description = "The user's long-term memory, kept on the phone. Actions: 'remember' (save a fact the user asked you to remember; give a short stable key like 'parking_spot' or 'person:thandi' so newer facts replace older ones), 'recall' (search memories by query), 'list' (recent memories), 'forget' (delete by key or query). Use 'remember' whenever the user says 'remember…'."
    override val parameters = NativeTools.schema(
        listOf("action"),
        "action" to ("string" to "remember, recall, list, or forget"),
        "text" to ("string" to "The fact, as a short sentence (for remember)"),
        "key" to ("string" to "Stable key for the fact, e.g. parking_spot, person:thandi (for remember / forget)"),
        "category" to ("string" to "person, place, plan, preference or fact (for remember)"),
        "expires_in_days" to ("integer" to "Only for plans/one-off things: days until it no longer matters"),
        "query" to ("string" to "Words to search for (for recall / forget)"),
    )

    override suspend fun execute(args: JSONObject): String {
        if (!SettingsManager.memoryEnabled) return "Memory is turned off in Settings."
        return when (args.optString("action", "list").lowercase()) {
            "remember", "save", "add" -> {
                val text = args.optString("text").trim()
                if (text.isEmpty()) return "What should I remember?"
                val days = NativeTools.int(args, "expires_in_days")?.takeIf { it > 0 }
                val item = Memory.upsert(
                    key = args.optString("key"),
                    text = text,
                    category = Memory.parseCategory(args.optString("category")),
                    expiresAt = days?.let { System.currentTimeMillis() + it * 86_400_000L },
                )
                "Remembered: ${item.text}"
            }
            "recall", "search", "find" -> {
                val hits = Memory.search(args.optString("query").ifBlank { args.optString("text") })
                if (hits.isEmpty()) "Nothing remembered about that." else hits.take(8).joinToString("\n") { "- ${it.text}" }
            }
            "forget", "delete", "remove" -> {
                val key = args.optString("key")
                if (key.isNotBlank() && Memory.items.value.any { it.key == Memory.normalizeKey(key) }) {
                    Memory.forgetKey(key); "Forgotten."
                } else {
                    val hits = Memory.search(args.optString("query").ifBlank { key })
                    if (hits.isEmpty()) "I don't have anything like that remembered."
                    else { hits.take(3).forEach { Memory.delete(it.id) }; "Forgotten: ${hits.take(3).joinToString("; ") { it.text }}" }
                }
            }
            else -> {
                val all = Memory.items.value
                if (all.isEmpty()) "Nothing remembered yet." else "${all.size} memories. Recent: " + all.take(8).joinToString("; ") { it.text }
            }
        }
    }
}
