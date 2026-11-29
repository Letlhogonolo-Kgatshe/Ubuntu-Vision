package com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday

import java.util.Locale
import kotlin.math.abs

/**
 * Real market figures for the daily summary (owner, 28 Nov: "actual figures, not just words"): the price now and the
 * change since the last close, for the JSE All Share, the S&P 500, the rand/dollar, gold and Brent oil.
 *
 * Quotes come from Yahoo Finance's public chart feed (no key, nothing about the user is sent; prices can be up to
 * ~15 minutes old). The formatting and parsing are pure and unit-tested; [DailyBriefingTool] does the fetching.
 */
object Markets {
    enum class Kind { INDEX, RAND_PER_DOLLAR, DOLLARS_PER_OUNCE, DOLLARS_PER_BARREL }

    data class Symbol(val code: String, val name: String, val kind: Kind)

    /** In the order they're spoken. */
    val SYMBOLS = listOf(
        Symbol("^J203.JO", "JSE All Share", Kind.INDEX),
        Symbol("^GSPC", "S&P 500", Kind.INDEX),
        Symbol("ZAR=X", "Rand/dollar", Kind.RAND_PER_DOLLAR),
        Symbol("GC=F", "Gold", Kind.DOLLARS_PER_OUNCE),
        Symbol("BZ=F", "Brent oil", Kind.DOLLARS_PER_BARREL),
    )

    data class Quote(val symbol: Symbol, val price: Double, val previousClose: Double?)

    fun url(code: String): String =
        "https://query1.finance.yahoo.com/v8/finance/chart/" + java.net.URLEncoder.encode(code, "UTF-8") + "?range=1d&interval=1d"

    /** Price and previous close from a chart response; null when it isn't one. */
    // The two numbers we need, read straight from the text (plain Kotlin, so it runs in unit tests too).
    private fun number(json: String, key: String): Double? =
        Regex("\"$key\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)").find(json)?.groupValues?.get(1)?.toDoubleOrNull()

    fun parse(symbol: Symbol, json: String): Quote? {
        val price = number(json, "regularMarketPrice")?.takeIf { it > 0 } ?: return null
        val prev = number(json, "chartPreviousClose")?.takeIf { it > 0 } ?: number(json, "previousClose")?.takeIf { it > 0 }
        return Quote(symbol, price, prev)
    }

    /** Percentage change since the last close, or null without one. */
    fun changePercent(q: Quote): Double? = q.previousClose?.let { (q.price - it) / it * 100 }

    /** "up 2.0%", "down 0.4%", "flat" (under 0.05%), or "" with no previous close. */
    fun move(q: Quote): String {
        val c = changePercent(q) ?: return ""
        return when {
            abs(c) < 0.05 -> "flat"
            c > 0 -> "up %.1f%%".format(Locale.US, c)
            else -> "down %.1f%%".format(Locale.US, -c)
        }
    }

    /** One quote as it's spoken: "JSE All Share 108,783, up 2.0%", "Rand/dollar R17.37, rand stronger by 1.0%". */
    fun line(q: Quote): String {
        val s = q.symbol
        val m = move(q)
        return when (s.kind) {
            Kind.INDEX -> "${s.name} ${"%,.0f".format(Locale.US, q.price)}" + if (m.isEmpty()) "" else ", $m"
            Kind.RAND_PER_DOLLAR -> {
                val c = changePercent(q)
                // More rand per dollar means a weaker rand.
                val how = when {
                    c == null -> ""
                    abs(c) < 0.05 -> ", flat"
                    c < 0 -> ", rand stronger by %.1f%%".format(Locale.US, -c)
                    else -> ", rand weaker by %.1f%%".format(Locale.US, c)
                }
                "${s.name} R${"%.2f".format(Locale.US, q.price)}$how"
            }
            Kind.DOLLARS_PER_OUNCE -> "${s.name} \$${"%,.0f".format(Locale.US, q.price)} an ounce" + if (m.isEmpty()) "" else ", $m"
            Kind.DOLLARS_PER_BARREL -> "${s.name} \$${"%,.2f".format(Locale.US, q.price)} a barrel" + if (m.isEmpty()) "" else ", $m"
        }
    }

    /** For the "Your day" card: the figure alone ("108,783", "R17.37", "$3,669", "$90.84"). */
    fun value(q: Quote): String = when (q.symbol.kind) {
        Kind.INDEX -> "%,.0f".format(Locale.US, q.price)
        Kind.RAND_PER_DOLLAR -> "R%.2f".format(Locale.US, q.price)
        Kind.DOLLARS_PER_OUNCE -> "\$%,.0f".format(Locale.US, q.price)
        Kind.DOLLARS_PER_BARREL -> "\$%,.2f".format(Locale.US, q.price)
    }

    /**
     * For the card: "+2.0%", "-0.4%", "0.0%". The rand/dollar is shown from the rand's side ("rand +1.0%" when the rand
     * got stronger). Null without a previous close.
     */
    fun changeLabel(q: Quote): String? {
        val c = changePercent(q) ?: return null
        val shown = if (q.symbol.kind == Kind.RAND_PER_DOLLAR) -c else c
        val text = if (abs(shown) < 0.05) "0.0%" else "%+.1f%%".format(Locale.US, shown)
        return if (q.symbol.kind == Kind.RAND_PER_DOLLAR) "rand $text" else text
    }

    /** Green (true) or red (false) on the card: up is good, except the rand/dollar, where a falling rate is a stronger rand. Null when flat or unknown. */
    fun isGood(q: Quote): Boolean? {
        val c = changePercent(q) ?: return null
        if (abs(c) < 0.05) return null
        return if (q.symbol.kind == Kind.RAND_PER_DOLLAR) c < 0 else c > 0
    }

    /** "Markets (change since the last close): JSE All Share 108,783, up 2.0%; …." or null when there's nothing. */
    fun summary(quotes: List<Quote>): String? {
        if (quotes.isEmpty()) return null
        val order = SYMBOLS.map { it.code }
        return "Markets (change since the last close): " +
            quotes.sortedBy { order.indexOf(it.symbol.code) }.joinToString("; ") { line(it) } + "."
    }
}
