package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

/**
 * Splits a streamed offline answer into pieces to speak, so the voice starts sooner (TODO_NEXT §5, "speak sooner").
 *
 * The natural voice (Kokoro) takes about 2.8 s for a short first sentence on the S21, and it can't start until that
 * sentence is complete. So the first piece ends at the first short phrase: a comma, semicolon, colon or dash once
 * there are [minWords] words, or after [maxWords] words at a word break if no punctuation comes. After that, whole
 * sentences, like the cloud AIs' splitter. Plain Kotlin, unit-tested.
 */
class PhraseSplitter(
    private val minWords: Int = 3,
    private val maxWords: Int = 10,
    private val emit: (String) -> Unit,
) {
    private val buf = StringBuilder()
    private var first = true

    fun add(delta: String) {
        buf.append(delta)
        while (true) {
            val cut = (if (first) firstCut() else sentenceEnd()) ?: break
            val piece = buf.substring(0, cut).trim()
            buf.delete(0, cut)
            if (piece.isNotEmpty()) { first = false; emit(piece) }
        }
    }

    fun flush() {
        buf.toString().trim().takeIf { it.isNotEmpty() }?.let { first = false; emit(it) }
        buf.setLength(0)
    }

    /** End index (exclusive) of the first sentence in the buffer, or null. */
    private fun sentenceEnd(): Int? = SENTENCE.find(buf)?.let { it.range.last + 1 }

    /** End index of the first short phrase (or short sentence, whichever ends first), or null while more is needed. */
    private fun firstCut(): Int? {
        val sentence = sentenceEnd()?.takeIf { words(buf.substring(0, it)) <= maxWords }
        val phrase = PHRASE.findAll(buf).map { it.range.last + 1 }
            .firstOrNull { end -> words(buf.substring(0, end)).let { it in minWords..maxWords } }
        listOfNotNull(sentence, phrase).minOrNull()?.let { return it }
        // No break in the first maxWords words: cut after them, once the next word has started (so the word is whole).
        val spaces = WORD_BREAK.findAll(buf).toList()
        if (spaces.size >= maxWords) return spaces[maxWords - 1].range.first
        return null
    }

    private fun words(s: String) = s.trim().split(WS).count { it.isNotEmpty() }

    private companion object {
        val SENTENCE = Regex("""[.!?](?=\s)|\n+""")
        val PHRASE = Regex("""[,;:](?=\s)|\s[-–—](?=\s)""")
        val WORD_BREAK = Regex("""(?<=\S)\s+(?=\S)""")
        val WS = Regex("""\s+""")
    }
}
