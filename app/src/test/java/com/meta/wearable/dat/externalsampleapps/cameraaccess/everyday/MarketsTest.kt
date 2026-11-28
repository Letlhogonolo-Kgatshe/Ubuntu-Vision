package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarketsTest {
    private fun sym(code: String) = Markets.SYMBOLS.first { it.code == code }
    private fun q(code: String, price: Double, prev: Double?) = Markets.Quote(sym(code), price, prev)

    @Test fun parsesAChartResponse() {
        // Shape of Yahoo's chart feed (28 Nov 2026), trimmed.
        val json = """{"chart":{"result":[{"meta":{"symbol":"^J203.JO","regularMarketPrice":108783.31,"chartPreviousClose":106632.0}}],"error":null}}"""
        val quote = Markets.parse(sym("^J203.JO"), json)!!
        assertEquals(108783.31, quote.price, 0.001)
        assertEquals(106632.0, quote.previousClose!!, 0.001)
    }

    @Test fun badResponsesGiveNothing() {
        assertNull(Markets.parse(sym("^GSPC"), "not json"))
        assertNull(Markets.parse(sym("^GSPC"), """{"chart":{"result":null,"error":{"code":"Not Found"}}}"""))
        val noPrev = Markets.parse(sym("^GSPC"), """{"chart":{"result":[{"meta":{"regularMarketPrice":7297.49}}]}}""")!!
        assertNull(noPrev.previousClose)
        assertEquals("S&P 500 7,297", Markets.line(noPrev))
    }

    @Test fun eachKindReadsWithFigures() {
        assertEquals("JSE All Share 108,783, up 2.0%", Markets.line(q("^J203.JO", 108783.31, 106632.0)))
        assertEquals("S&P 500 7,175, down 1.7%", Markets.line(q("^GSPC", 7175.0, 7297.49)))
        assertEquals("Rand/dollar R17.37, rand stronger by 1.0%", Markets.line(q("ZAR=X", 17.3695, 17.5476)))
        assertEquals("Rand/dollar R17.55, rand weaker by 1.0%", Markets.line(q("ZAR=X", 17.5476, 17.3695)))
        assertEquals("Gold \$3,669 an ounce, up 0.5%", Markets.line(q("GC=F", 3668.5, 3651.4)))
        assertEquals("Brent oil \$90.84 a barrel, up 1.6%", Markets.line(q("BZ=F", 90.84, 89.37)))
        assertEquals("JSE All Share 100,010, flat", Markets.line(q("^J203.JO", 100_010.0, 100_000.0)))
        assertEquals("Rand/dollar R17.00, flat", Markets.line(q("ZAR=X", 17.0, 17.0)))
    }

    @Test fun cardFiguresAndColours() {
        val jse = q("^J203.JO", 108783.31, 106632.0)
        assertEquals("108,783", Markets.value(jse)); assertEquals("+2.0%", Markets.changeLabel(jse)); assertEquals(true, Markets.isGood(jse))
        val spx = q("^GSPC", 7175.0, 7297.49)
        assertEquals("-1.7%", Markets.changeLabel(spx)); assertEquals(false, Markets.isGood(spx))
        val zar = q("ZAR=X", 17.3695, 17.5476) // fewer rand per dollar: the rand got stronger
        assertEquals("R17.37", Markets.value(zar)); assertEquals("rand +1.0%", Markets.changeLabel(zar)); assertEquals(true, Markets.isGood(zar))
        val weakRand = q("ZAR=X", 17.5476, 17.3695)
        assertEquals("rand -1.0%", Markets.changeLabel(weakRand)); assertEquals(false, Markets.isGood(weakRand))
        assertEquals("\$3,669", Markets.value(q("GC=F", 3668.5, 3651.4)))
        assertEquals("\$90.84", Markets.value(q("BZ=F", 90.84, 89.37)))
        val flat = q("^J203.JO", 100_010.0, 100_000.0)
        assertEquals("0.0%", Markets.changeLabel(flat)); assertNull(Markets.isGood(flat))
        val noPrev = q("^GSPC", 7297.49, null)
        assertNull(Markets.changeLabel(noPrev)); assertNull(Markets.isGood(noPrev))
    }

    @Test fun summaryKeepsTheSpokenOrder() {
        val s = Markets.summary(listOf(q("BZ=F", 90.84, 89.37), q("^J203.JO", 108783.31, 106632.0)))
        assertEquals("Markets (change since the last close): JSE All Share 108,783, up 2.0%; Brent oil \$90.84 a barrel, up 1.6%.", s)
        assertNull(Markets.summary(emptyList()))
    }
}
