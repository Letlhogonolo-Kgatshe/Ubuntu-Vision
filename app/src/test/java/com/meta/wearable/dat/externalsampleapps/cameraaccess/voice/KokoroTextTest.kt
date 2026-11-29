package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KokoroTextTest {
    private val kt = KokoroText(mapOf("your" to "jʊɹ", "timer" to "tˈaɪmɚ", "is" to "ɪz", "done" to "dˈʌn", "open" to "ˈoʊpən", "vision" to "vˈɪʒən"))

    @Test fun numbersBecomeWords() {
        assertEquals("twenty four", KokoroText.numberWords(24))
        assertEquals("one thousand two hundred and fifty", KokoroText.numberWords(1250))
        assertEquals("three million and five", KokoroText.numberWords(3_000_005))
        assertEquals("twenty first", KokoroText.ordinal(21))
        assertEquals("twelfth", KokoroText.ordinal(12))
    }

    @Test fun normalizesMoneyTimesAndYears() {
        assertEquals("twenty five rand and fifty cents", kt.normalize("R25.50"))
        assertEquals("ten thirty", kt.normalize("10:30"))
        assertEquals("seven o'clock", kt.normalize("7:00"))
        assertEquals("twenty twenty six", kt.normalize("2026"))
        assertEquals("one thousand two hundred calories", kt.normalize("1,200 calories"))
        assertEquals("fifty percent", kt.normalize("50%"))
        assertEquals("three point five", kt.normalize("3.5"))
    }

    @Test fun usesTheDictionaryAndPunctuation() {
        assertEquals(listOf("jʊɹ tˈaɪmɚ ɪz dˈʌn."), kt.phonemize("Your timer is done."))
    }

    @Test fun splitsJoinedWords() {
        assertEquals(listOf("ˈoʊpən vˈɪʒən."), kt.phonemize("Open Vision."))
        assertTrue(kt.phonemize("UbuntuVision")[0].contains("vˈɪʒən"))
    }

    @Test fun soundsOutUnknownWords() {
        val p = kt.word("letlhogonolo")
        assertTrue(p, p.startsWith("lˈɛtɬ"))
        assertFalse(p.isBlank())
        assertEquals("ɬ", kt.soundOut("hl"))
    }

    @Test fun spellsShortCapitals() {
        assertEquals("ʤˈipˈijˈu", kt.word("GPU"))
    }

    @Test fun dropsEmojiAndMarkdown() {
        assertEquals(listOf("jʊɹ tˈaɪmɚ ɪz dˈʌn!"), kt.phonemize("**Your timer is done!** ⏰"))
    }

    @Test fun cutsVeryLongSentences() {
        val long = List(120) { "timer" }.joinToString(", ") + "."
        assertTrue(kt.phonemize(long).all { it.length <= 400 })
    }
}
