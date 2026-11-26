package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceSplitterTest {
    private fun split(vararg deltas: String): List<String> {
        val out = mutableListOf<String>()
        val s = SentenceSplitter { out += it }
        deltas.forEach(s::add)
        s.flush()
        return out
    }

    @Test fun emitsWholeSentencesAcrossDeltas() =
        assertEquals(listOf("Hi there.", "It's sunny in Joburg!", "Want more?"), split("Hi th", "ere. It's sunny ", "in Joburg! Want", " more?"))

    @Test fun keepsDecimalsTogether() =
        assertEquals(listOf("It costs R12.50 today."), split("It costs R12.50 today."))

    @Test fun splitsOnNewlines() =
        assertEquals(listOf("First line", "Second line"), split("First line\nSecond line"))

    @Test fun flushesTrailingText() =
        assertEquals(listOf("No full stop"), split("No full", " stop"))
}
