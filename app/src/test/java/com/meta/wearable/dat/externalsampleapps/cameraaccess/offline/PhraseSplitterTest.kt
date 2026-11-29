package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import org.junit.Assert.assertEquals
import org.junit.Test

class PhraseSplitterTest {
    private fun split(vararg deltas: String): List<String> {
        val out = mutableListOf<String>()
        val s = PhraseSplitter { out += it }
        deltas.forEach(s::add)
        s.flush()
        return out
    }

    @Test fun firstPieceEndsAtTheFirstShortPhrase() = assertEquals(
        listOf("Your timer is set for ten minutes,", "and I'll tell you when it ends.", "Enjoy the pasta."),
        split("Your timer is set ", "for ten minutes, and I'll ", "tell you when it ends. Enjoy the pasta."),
    )

    @Test fun aShortFirstSentenceIsKeptWhole() = assertEquals(
        listOf("Yes, it is.", "Pretoria is the capital, among others."),
        split("Yes, it is. Pretoria is the capital, among others."),
    )

    @Test fun tooFewWordsBeforeTheCommaWaits() = assertEquals(
        listOf("Sure, the shops in town close at five,", "so go soon."),
        split("Sure, the shops ", "in town close at five, so go soon."),
    )

    @Test fun longFirstClauseIsCutAfterTenWords() = assertEquals(
        listOf("The weather in Cape Town is usually mild and quite", "windy in the summer months of the year."),
        split("The weather in Cape Town is usually mild and quite windy in the summer months of the year."),
    )

    @Test fun nothingSpokenUntilThereIsAPhrase() {
        val out = mutableListOf<String>()
        val s = PhraseSplitter { out += it }
        s.add("The timer")
        assertEquals(emptyList<String>(), out)
        s.add(" is set; ")
        assertEquals(listOf("The timer is set;"), out)
    }

    @Test fun decimalsAndThousandsDontSplit() = assertEquals(
        listOf("It costs R12.50 for 1,000 grams.", "That's cheap."),
        split("It costs R12.50 for 1,000 grams. That's cheap."),
    )

    @Test fun laterPiecesAreWholeSentences() = assertEquals(
        listOf("Okay, here goes:", "first, rinse the rice, then boil it.", "Second, add salt."),
        split("Okay, here goes: first, rinse the rice, then boil it. Second, add salt."),
    )
}
