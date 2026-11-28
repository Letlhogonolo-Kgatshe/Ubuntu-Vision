package com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiSearchTest {
    @Test fun sourcesLineKeepsThreeDistinctSites() {
        assertEquals("Sources: checkers.co.za · google.com",
            GeminiSearch.sourcesLine(listOf("www.checkers.co.za", "google.com", "Checkers.co.za", " ")))
        assertEquals("Sources: a.co.za · b.co.za · c.co.za", GeminiSearch.sourcesLine(listOf("a.co.za", "b.co.za", "c.co.za", "d.co.za")))
        assertNull(GeminiSearch.sourcesLine(emptyList()))
    }

    @Test fun recognisesASearchRefusal() {
        assertTrue(GeminiSearch.looksLikeSearchRefusal("Search grounding is not supported for this model"))
        assertTrue(GeminiSearch.looksLikeSearchRefusal("Quota exceeded for google_search"))
        assertTrue(GeminiSearch.looksLikeSearchRefusal("Grounding with Google Search is not available on the free tier"))
        assertFalse(GeminiSearch.looksLikeSearchRefusal("API key not valid"))
        assertFalse(GeminiSearch.looksLikeSearchRefusal(null))
    }

    @Test fun suggestionChipOpensAGoogleSearch() {
        assertEquals("https://www.google.com/search?q=checkers+rosebank+hours", GeminiSearch.searchUrl("checkers rosebank hours"))
    }
}
