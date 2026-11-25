package com.meta.wearable.dat.externalsampleapps.cameraaccess.translate

import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.File
import java.io.InputStreamReader
import java.text.Normalizer

/**
 * Minimal readers for Hugging Face `tokenizer.json` files used by the translation models:
 * - NLLB-200: SentencePiece-style **BPE** (Metaspace "▁", merges by rank)
 * - OPUS-MT (Marian): SentencePiece **Unigram** (Viterbi over piece scores)
 * Both normalise to NFKC and collapse whitespace (approximating the "Precompiled" normaliser).
 */
interface SubwordTokenizer {
    /** Ids for [text] (no special tokens). */
    fun encode(text: String): IntArray
    /** Text for [ids], skipping special tokens. */
    fun decode(ids: IntArray): String
    /** Id of a token string (e.g. a language code like "zul_Latn"), or null. */
    fun tokenId(token: String): Int?
}

private const val SPACE = '▁'

private fun normalize(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC).replace(Regex("\\s+"), " ").trim()

/** "Hello world" → ["▁Hello", "▁world"] (Metaspace with add_prefix_space). */
private fun metaspaceWords(text: String): List<String> =
    normalize(text).split(' ').filter { it.isNotEmpty() }.map { "$SPACE$it" }

private fun metaspaceDecode(pieces: List<String>): String =
    pieces.joinToString("").replace(SPACE, ' ').trim()

/** Shared parse of the tokenizer.json sections we need. */
private class ParsedTokenizer(
    val type: String,
    val bpeVocab: HashMap<String, Int>,
    val merges: HashMap<String, Int>,
    val unigram: ArrayList<Pair<String, Double>>,
    val unkId: Int?,
    val unkToken: String?,
    val added: HashMap<String, Int>,
    val specialIds: HashSet<Int>,
)

private fun parse(file: File): ParsedTokenizer {
    var type = ""
    val bpeVocab = HashMap<String, Int>(300_000)
    val merges = HashMap<String, Int>(520_000)
    val unigram = ArrayList<Pair<String, Double>>()
    var unkId: Int? = null
    var unkToken: String? = null
    val added = HashMap<String, Int>()
    val special = HashSet<Int>()

    JsonReader(InputStreamReader(file.inputStream().buffered(1 shl 16), Charsets.UTF_8)).use { r ->
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "added_tokens" -> {
                    r.beginArray()
                    while (r.hasNext()) {
                        var id = -1; var content = ""; var isSpecial = false
                        r.beginObject()
                        while (r.hasNext()) when (r.nextName()) {
                            "id" -> id = r.nextInt()
                            "content" -> content = r.nextString()
                            "special" -> isSpecial = r.nextBoolean()
                            else -> r.skipValue()
                        }
                        r.endObject()
                        added[content] = id
                        if (isSpecial) special += id
                    }
                    r.endArray()
                }
                "model" -> {
                    r.beginObject()
                    while (r.hasNext()) when (r.nextName()) {
                        "type" -> type = r.nextString()
                        "unk_token" -> if (r.peek() == JsonToken.NULL) r.nextNull() else unkToken = r.nextString()
                        "unk_id" -> if (r.peek() == JsonToken.NULL) r.nextNull() else unkId = r.nextInt()
                        "vocab" -> if (r.peek() == JsonToken.BEGIN_OBJECT) {
                            r.beginObject()
                            while (r.hasNext()) { val k = r.nextName(); bpeVocab[k] = r.nextInt() }
                            r.endObject()
                        } else {
                            r.beginArray()
                            while (r.hasNext()) {
                                r.beginArray(); val p = r.nextString(); val s = r.nextDouble(); r.endArray()
                                unigram += p to s
                            }
                            r.endArray()
                        }
                        "merges" -> {
                            r.beginArray()
                            var rank = 0
                            while (r.hasNext()) {
                                val key = if (r.peek() == JsonToken.BEGIN_ARRAY) {
                                    r.beginArray(); val a = r.nextString(); val b = r.nextString(); r.endArray(); "$a $b"
                                } else r.nextString()
                                merges[key] = rank++
                            }
                            r.endArray()
                        }
                        else -> r.skipValue()
                    }
                    r.endObject()
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
    }
    return ParsedTokenizer(type, bpeVocab, merges, unigram, unkId, unkToken, added, special)
}

fun loadTokenizer(file: File): SubwordTokenizer {
    val p = parse(file)
    return when (p.type) {
        "BPE" -> BpeTokenizer(p)
        "Unigram" -> UnigramTokenizer(p)
        else -> throw IllegalArgumentException("Unsupported tokenizer type ${p.type}")
    }
}

private class BpeTokenizer(private val p: ParsedTokenizer) : SubwordTokenizer {
    private val idToToken: Array<String?> = arrayOfNulls<String>(
        maxOf(p.bpeVocab.values.maxOrNull() ?: 0, p.added.values.maxOrNull() ?: 0) + 1
    ).also { arr -> p.bpeVocab.forEach { (k, v) -> arr[v] = k }; p.added.forEach { (k, v) -> arr[v] = k } }
    private val unk = p.unkToken?.let { p.added[it] ?: p.bpeVocab[it] } ?: 3
    private val cache = HashMap<String, IntArray>()

    override fun tokenId(token: String) = p.added[token] ?: p.bpeVocab[token]

    override fun encode(text: String): IntArray {
        val out = ArrayList<Int>()
        for (word in metaspaceWords(text)) out += cache.getOrPut(word) { bpe(word) }.toList()
        return out.toIntArray()
    }

    private fun bpe(word: String): IntArray {
        // Start from single code points, then apply the lowest-rank merge until none apply.
        val parts = ArrayList<String>()
        var i = 0
        while (i < word.length) {
            val cp = word.codePointAt(i); val n = Character.charCount(cp)
            parts += word.substring(i, i + n); i += n
        }
        while (parts.size > 1) {
            var best = -1; var bestRank = Int.MAX_VALUE
            for (j in 0 until parts.size - 1) {
                val r = p.merges["${parts[j]} ${parts[j + 1]}"] ?: continue
                if (r < bestRank) { bestRank = r; best = j }
            }
            if (best < 0) break
            parts[best] = parts[best] + parts[best + 1]
            parts.removeAt(best + 1)
        }
        return parts.map { p.bpeVocab[it] ?: unk }.toIntArray()
    }

    override fun decode(ids: IntArray): String =
        metaspaceDecode(ids.filter { it !in p.specialIds }.mapNotNull { idToToken.getOrNull(it) })
}

private class UnigramTokenizer(private val p: ParsedTokenizer) : SubwordTokenizer {
    private val pieces = HashMap<String, Int>(p.unigram.size * 2).also { m -> p.unigram.forEachIndexed { i, (s, _) -> m[s] = i } }
    private val maxLen = p.unigram.maxOf { it.first.length }
    private val unk = p.unkId ?: 1
    private val unkScore = (p.unigram.minOf { it.second }) - 10.0

    override fun tokenId(token: String) = p.added[token] ?: pieces[token]

    override fun encode(text: String): IntArray {
        val out = ArrayList<Int>()
        for (word in metaspaceWords(text)) out += viterbi(word)
        return out.toIntArray()
    }

    private fun viterbi(s: String): List<Int> {
        val n = s.length
        val best = DoubleArray(n + 1) { Double.NEGATIVE_INFINITY }.also { it[0] = 0.0 }
        val from = IntArray(n + 1); val pieceAt = IntArray(n + 1)
        for (end in 1..n) {
            for (start in maxOf(0, end - maxLen) until end) {
                if (best[start] == Double.NEGATIVE_INFINITY) continue
                val id = pieces[s.substring(start, end)]
                val score = when {
                    id != null -> p.unigram[id].second
                    end - start == 1 -> unkScore
                    else -> continue
                }
                if (best[start] + score > best[end]) {
                    best[end] = best[start] + score; from[end] = start; pieceAt[end] = id ?: unk
                }
            }
        }
        val ids = ArrayList<Int>()
        var e = n
        while (e > 0) { ids += pieceAt[e]; e = from[e] }
        ids.reverse()
        // Merge consecutive unknowns like SentencePiece does.
        return ids.filterIndexed { i, id -> !(id == unk && i > 0 && ids[i - 1] == unk) }
    }

    override fun decode(ids: IntArray): String =
        metaspaceDecode(ids.filter { it !in p.specialIds }.mapNotNull { p.unigram.getOrNull(it)?.first })
}
