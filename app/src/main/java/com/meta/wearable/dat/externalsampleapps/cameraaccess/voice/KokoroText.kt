package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import java.io.File

/**
 * Turns text into Kokoro phonemes (IPA, the model's own symbols), one string per sentence.
 *
 * sherpa-onnx 2.x only reads words found in its English dictionary and silently skips the rest (numbers,
 * names, "rooibos"). So the app does the reading itself: numbers and money become words, joined words are split
 * ("UbuntuVision"), a few South African words have hand-written sounds, short capitals are spelled out (GPU), and
 * anything still unknown is sounded out letter by letter with simple rules (good for most SA names).
 * Pure Kotlin, so it's unit-tested.
 */
class KokoroText(private val lexicon: Map<String, String>) {

    /** Sentences of phonemes, each short enough for the model (it reads up to 510 symbols at once). */
    fun phonemize(text: String): List<String> {
        val out = mutableListOf<String>()
        for (sentence in sentences(normalize(text))) {
            val ph = sentencePhonemes(sentence).trim()
            if (ph.any { it.isLetter() }) out += splitLong(ph)
        }
        return out
    }

    // ---- text clean-up ----

    internal fun normalize(raw: String): String {
        var s = raw
            .replace(Regex("[*_#`>|~]+"), " ") // markdown
            .replace(Regex("https?://\\S+"), " a link ")
            .replace(Regex("[\\p{So}\\p{Cn}\\x{1F000}-\\x{1FFFF}]"), " ") // emoji and symbols
            .replace("&", " and ").replace("%", " percent").replace("+", " plus ").replace("@", " at ")
            .replace("°C", " degrees").replace("°", " degrees")
            .replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"')
        // Money: R25, R 1 200.50, $3
        s = Regex("\\bR\\s?(\\d[\\d ,]*(?:\\.\\d{1,2})?)\\b").replace(s) { money(it.groupValues[1], "rand", "cents") }
        s = Regex("\\$(\\d[\\d,]*(?:\\.\\d{1,2})?)\\b").replace(s) { money(it.groupValues[1], "dollars", "cents") }
        // Times: 10:30, 07:05
        s = Regex("\\b(\\d{1,2}):(\\d{2})\\b").replace(s) {
            val h = it.groupValues[1].toInt(); val m = it.groupValues[2].toInt()
            when {
                m == 0 -> "${numberWords(h.toLong())} o'clock"
                m < 10 -> "${numberWords(h.toLong())} oh ${numberWords(m.toLong())}"
                else -> "${numberWords(h.toLong())} ${numberWords(m.toLong())}"
            }
        }
        // Ordinals: 1st, 22nd
        s = Regex("\\b(\\d+)(st|nd|rd|th)\\b").replace(s) { ordinal(it.groupValues[1].toLong()) }
        // Decimals and plain numbers (thousands separators allowed)
        s = Regex("\\b\\d{1,3}(,\\d{3})+(\\.\\d+)?\\b|\\b\\d+(\\.\\d+)?\\b").replace(s) { spokenNumber(it.value.replace(",", "")) }
        return s.replace(Regex("\\s+"), " ").trim()
    }

    private fun money(amount: String, unit: String, cents: String): String {
        val clean = amount.replace(" ", "").replace(",", "")
        val whole = clean.substringBefore('.').toLongOrNull() ?: return amount
        val c = clean.substringAfter('.', "").padEnd(2, '0').take(2).toIntOrNull() ?: 0
        return numberWords(whole) + " $unit" + if (c > 0) " and ${numberWords(c.toLong())} $cents" else ""
    }

    private fun spokenNumber(n: String): String {
        if (n.contains('.')) {
            val (a, b) = n.split('.', limit = 2)
            return numberWords(a.toLongOrNull() ?: 0) + " point " + b.map { DIGITS[it - '0'] }.joinToString(" ")
        }
        val v = n.toLongOrNull() ?: return n.map { DIGITS[it - '0'] }.joinToString(" ")
        // Years read as "twenty twenty-six"
        if (n.length == 4 && v in 1100..2099 && v % 100 != 0L && v / 100 != 20L) return numberWords(v / 100) + " " + numberWords(v % 100)
        if (n.length == 4 && v in 2001..2009) return "two thousand " + numberWords(v % 100)
        if (n.length == 4 && v / 100 == 20L && v % 100 >= 10) return "twenty " + numberWords(v % 100)
        if (n.length > 12) return n.map { DIGITS[it - '0'] }.joinToString(" ") // phone numbers, IDs
        return numberWords(v)
    }

    // ---- sentences and words ----

    private fun sentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?…])\\s+|\\n+")).map { it.trim() }.filter { it.isNotEmpty() }

    private val tokenRegex = Regex("[A-Za-zÀ-ÿ']+|[.,!?;:…—\\-\"()]")

    internal fun sentencePhonemes(sentence: String): String {
        val sb = StringBuilder()
        for (m in tokenRegex.findAll(sentence)) {
            val tok = m.value
            if (tok.length == 1 && !tok[0].isLetter() && tok != "'") {
                val p = when (tok) { "." , "…" -> "."; "!" -> "!"; "?" -> "?"; ",", ";", ":", "—", "(", ")" -> ","; else -> "" }
                if (p.isNotEmpty()) { while (sb.endsWith(" ")) sb.setLength(sb.length - 1); sb.append(p).append(' ') }
                continue
            }
            val w = tok.trim('\'')
            if (w.isEmpty()) continue
            for (part in splitJoined(w)) sb.append(word(part)).append(' ')
        }
        return sb.toString().replace(Regex(" +"), " ")
    }

    /** "UbuntuVision" → Ubuntu Vision; "iPhone" stays one word. */
    private fun splitJoined(w: String): List<String> =
        if (w.length > 3 && w.drop(1).any { it.isUpperCase() } && w.any { it.isLowerCase() } && w[0].isUpperCase())
            w.split(Regex("(?<=[a-z])(?=[A-Z])")) else listOf(w)

    internal fun word(w: String): String {
        val lower = w.lowercase()
        OVERRIDES[lower]?.let { return it }
        lexicon[lower]?.let { return it }
        if (lower.endsWith("'s")) lexicon[lower.dropLast(2)]?.let { return it + "z" }
        // Short all-capitals: spell (GPU, SA, SMS)
        if (w.length in 2..5 && w.all { it.isUpperCase() }) return lower.map { LETTERS[it] ?: "" }.joinToString("")
        return soundOut(lower)
    }

    /** Letter rules for words not in the dictionary: vowels as in most African languages, common English pairs. */
    internal fun soundOut(w: String): String {
        val sb = StringBuilder()
        var i = 0
        var stressed = false
        fun vowel(p: String) { if (!stressed) { sb.append('ˈ'); stressed = true }; sb.append(p) }
        while (i < w.length) {
            val rest = w.substring(i)
            val rule = RULES.firstOrNull { rest.startsWith(it.first) }
            if (rule != null) {
                if (rule.third) vowel(rule.second) else sb.append(rule.second)
                i += rule.first.length
                continue
            }
            val c = w[i]
            when (c) {
                'a' -> vowel("ɑ"); 'e' -> vowel(if (i == w.length - 1 && w.length > 3) "" else "ɛ")
                'i' -> vowel("i"); 'o' -> vowel("ɔ"); 'u' -> vowel("u")
                'y' -> if (i == w.length - 1) vowel("i") else sb.append("j")
                'c' -> sb.append(if (i + 1 < w.length && w[i + 1] in "eiy") "s" else "k")
                'g' -> sb.append("ɡ"); 'j' -> sb.append("ʤ"); 'r' -> sb.append("ɹ"); 'x' -> sb.append("ks"); 'q' -> sb.append("k")
                in "bdfhklmnpstvwz" -> sb.append(c)
                'é', 'è', 'ê' -> vowel("ɛ"); 'á', 'à', 'â' -> vowel("ɑ"); 'ó', 'ô' -> vowel("ɔ"); 'ü', 'ú' -> vowel("u"); 'í', 'ï' -> vowel("i")
                else -> {}
            }
            i++
        }
        return sb.toString()
    }

    /** Very long sentences are cut at commas, then at spaces, to stay under the model's limit. */
    private fun splitLong(ph: String, max: Int = 400): List<String> {
        if (ph.length <= max) return listOf(ph)
        val parts = mutableListOf<String>()
        var cur = StringBuilder()
        for (chunk in ph.split(Regex("(?<=,) "))) {
            if (cur.length + chunk.length > max && cur.isNotEmpty()) { parts += cur.toString().trim(); cur = StringBuilder() }
            if (chunk.length > max) chunk.split(' ').forEach { w ->
                if (cur.length + w.length + 1 > max) { parts += cur.toString().trim(); cur = StringBuilder() }
                cur.append(w).append(' ')
            } else cur.append(chunk).append(' ')
        }
        if (cur.isNotBlank()) parts += cur.toString().trim()
        return parts
    }

    companion object {
        /** Reads sherpa-onnx's lexicon file: "word || p h o n e s" per line. */
        fun loadLexicon(file: File): Map<String, String> {
            val map = HashMap<String, String>(200_000)
            file.forEachLine(Charsets.UTF_8) { line ->
                if (line.startsWith("#")) return@forEachLine
                val i = line.indexOf("||")
                if (i <= 0) return@forEachLine
                val w = line.substring(0, i).trim()
                if (!map.containsKey(w)) map[w] = line.substring(i + 2).replace(" ", "").trim()
            }
            return map
        }

        private val DIGITS = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")
        private val TEENS = listOf("ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
        private val TENS = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

        fun numberWords(n: Long): String {
            if (n < 0) return "minus " + numberWords(-n)
            if (n < 10) return DIGITS[n.toInt()]
            if (n < 20) return TEENS[(n - 10).toInt()]
            if (n < 100) return TENS[(n / 10).toInt()] + if (n % 10 != 0L) " " + DIGITS[(n % 10).toInt()] else ""
            if (n < 1000) return DIGITS[(n / 100).toInt()] + " hundred" + if (n % 100 != 0L) " and " + numberWords(n % 100) else ""
            for ((size, name) in listOf(1_000_000_000_000L to "trillion", 1_000_000_000L to "billion", 1_000_000L to "million", 1000L to "thousand")) {
                if (n >= size) {
                    val rest = n % size
                    return numberWords(n / size) + " " + name + when {
                        rest == 0L -> ""
                        rest < 100 -> " and " + numberWords(rest)
                        else -> " " + numberWords(rest)
                    }
                }
            }
            return n.toString()
        }

        fun ordinal(n: Long): String {
            val w = numberWords(n)
            val last = w.substringAfterLast(' ')
            val ord = when (last) {
                "one" -> "first"; "two" -> "second"; "three" -> "third"; "five" -> "fifth"; "eight" -> "eighth"
                "nine" -> "ninth"; "twelve" -> "twelfth"
                else -> if (last.endsWith("y")) last.dropLast(1) + "ieth" else last + "th"
            }
            return w.dropLast(last.length) + ord
        }

        /** Letter names, for spelling out capitals. */
        private val LETTERS = mapOf(
            'a' to "ˈeɪ", 'b' to "bˈi", 'c' to "sˈi", 'd' to "dˈi", 'e' to "ˈi", 'f' to "ˈɛf", 'g' to "ʤˈi", 'h' to "ˈeɪʧ",
            'i' to "ˈaɪ", 'j' to "ʤˈeɪ", 'k' to "kˈeɪ", 'l' to "ˈɛl", 'm' to "ˈɛm", 'n' to "ˈɛn", 'o' to "ˈoʊ", 'p' to "pˈi",
            'q' to "kjˈu", 'r' to "ˈɑɹ", 's' to "ˈɛs", 't' to "tˈi", 'u' to "jˈu", 'v' to "vˈi", 'w' to "dˈʌbəlju",
            'x' to "ˈɛks", 'y' to "wˈaɪ", 'z' to "zˈi",
        )

        /** Words the dictionary gets wrong for us, or doesn't have. */
        private val OVERRIDES = mapOf(
            "a" to "ə", // the dictionary gives the letter name
            "rooibos" to "ɹˈɔɪbɔs", "braai" to "bɹˈaɪ", "mzansi" to "əmzˈɑnzi", "eish" to "ˈeɪʃ", "lekker" to "lˈɛkəɹ",
            "joburg" to "ʤˈoʊbɜɹɡ", "jozi" to "ʤˈoʊzi", "sawubona" to "sˌɑwubˈɔnɑ", "dumela" to "dumˈɛlɑ", "molo" to "mˈɔlɔ",
            "ngiyabonga" to "ŋɡijɑbˈɔŋɡɑ", "ke" to "kɛ", "kea" to "kɛˈɑ", "leboha" to "lɛbˈɔhɑ", "baie" to "bˈɑjə", "dankie" to "dˈɑŋki",
            "howzit" to "hˈaʊzɪt", "robot" to "ɹˈoʊbɑt", "bakkie" to "bˈɑki", "biltong" to "bˈɪltɔŋ", "boerewors" to "bˈʊɹəvɔɹs",
            "openvision" to "ˈoʊpən vˈɪʒən", "ubuntu" to "ʊbˈʊntu", "gemma" to "ʤˈɛmə", "whatsapp" to "wˈɑtsˌæp", "gemini" to "ʤˈɛmᵻnˌaɪ", "eskom" to "ˈɛskɑm",
            "sars" to "sˈɑɹz", "sassa" to "sˈæsə", "gauteng" to "xaʊtˈɛŋ", "tshwane" to "ʧwˈɑnɛ",
        )

        /** Letter groups for sounding out unknown words: (letters, phonemes, is it a vowel sound). Longest first. */
        private val RULES = listOf(
            Triple("tion", "ʃən", false), Triple("tlh", "tɬ", false), Triple("tsh", "ʧ", false),
            Triple("sh", "ʃ", false), Triple("ch", "ʧ", false), Triple("th", "θ", false), Triple("ph", "f", false),
            Triple("ng", "ŋ", false), Triple("ck", "k", false), Triple("qu", "kw", false), Triple("hl", "ɬ", false),
            Triple("dl", "ɮ", false), Triple("xh", "k", false), Triple("gc", "ɡ", false), Triple("kg", "x", false),
            Triple("ny", "ɲ", false), Triple("ee", "i", true), Triple("oo", "u", true), Triple("ea", "i", true),
            Triple("ai", "aɪ", true), Triple("ay", "eɪ", true), Triple("ei", "eɪ", true), Triple("ou", "oʊ", true),
            Triple("oi", "ɔɪ", true), Triple("oy", "ɔɪ", true), Triple("au", "aʊ", true), Triple("aa", "ɑ", true),
        )
    }
}
