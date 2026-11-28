package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import org.json.JSONArray
import org.json.JSONObject

/**
 * One tool the AI is offered, made of several existing tools (feature audit, 28 Nov: fewer tool descriptions with
 * every message, fewer wrong picks). [kinds] maps each `kind` to the tool that does the work; that tool's own
 * parameters are merged in and it runs exactly as before. A missing or unknown kind uses the first one.
 */
class CombinedTool(
    override val name: String,
    private val intro: String,
    private val kinds: List<Pair<String, NativeTool>>,
) : NativeTool {
    init { require(kinds.isNotEmpty()) }

    override val description: String
        get() = intro + " Set kind to " + kinds.joinToString("; ") { (k, t) -> "'$k': ${t.description}" }

    override val parameters: JSONObject by lazy {
        val props = JSONObject().put(
            "kind",
            JSONObject().put("type", "string").put("description", "Which one: " + kinds.joinToString(" or ") { it.first }),
        )
        kinds.forEach { (_, t) ->
            val p = t.parameters.optJSONObject("properties") ?: return@forEach
            p.keys().forEach { key -> if (!props.has(key)) props.put(key, p.get(key)) }
        }
        JSONObject().put("type", "object").put("properties", props).put("required", JSONArray().put("kind"))
    }

    /** The tool for [kind] (case and spaces ignored); the first one when it's missing or unknown. */
    fun toolFor(kind: String?): NativeTool {
        val k = kind?.trim()?.lowercase()?.replace(' ', '_')
        return kinds.firstOrNull { it.first == k }?.second ?: kinds.first().second
    }

    override suspend fun execute(args: JSONObject): String = toolFor(args.optString("kind")).execute(args)
}
