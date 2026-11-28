package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

// Local red-flag check for "is this a scam?" (scam_check). Plain Kotlin (no Android types) so the rules are
// unit-tested on the computer with real South African scam messages. It runs first, on the phone, and its
// findings go to the AI with the message; with no AI key it answers on its own.

object ScamRules {
    enum class Verdict(val spoken: String) { LIKELY_SCAM("Likely scam"), SUSPICIOUS("Suspicious"), LOOKS_FINE("Looks fine") }

    /** What kind of scam it looks like, for the advice. */
    enum class Kind { SARS, BANK, COURIER, JOB, FAMILY, INVESTMENT, PRIZE, SIM_SWAP }

    enum class Weight(val points: Int) { STRONG(5), MEDIUM(2), WEAK(1) }

    data class Flag(val id: String, val spoken: String, val weight: Weight)

    data class Findings(val verdict: Verdict, val flags: List<Flag>, val kinds: Set<Kind>, val advice: List<String>) {
        val score: Int get() = flags.sumOf { it.weight.points }

        /** Spoken answer when there is no AI to ask (or it failed). */
        fun spoken(): String = buildString {
            if (verdict == Verdict.LOOKS_FINE) {
                append("Looks fine: I found none of the usual scam signs. ")
                append("Still, never share an OTP, PIN or password, and if you're unsure, contact the company on its official number.")
                return@buildString
            }
            append(verdict.spoken).append(". Red flags: ")
            append(flags.sortedByDescending { it.weight.points }.take(4).joinToString("; ") { it.spoken })
            append(". What to do: ")
            append((advice.dropLast(1).take(2) + advice.takeLast(1)).joinToString(" "))
        }

        /** The findings in a few lines for the AI. */
        fun forAi(): String = buildString {
            append("Local check verdict: ").append(verdict.spoken).append(" (score ").append(score).append(").\n")
            append("Red flags found: ").append(if (flags.isEmpty()) "none" else flags.joinToString("; ") { "${it.spoken} [${it.weight.name.lowercase()}]" }).append(".\n")
            append("Looks like: ").append(if (kinds.isEmpty()) "no particular scam type" else kinds.joinToString(", ") { it.name.lowercase().replace('_', ' ') }).append('.')
        }
    }

    // ---- Official sites. A link is fine only on one of these (or a subdomain of one). ----
    private val OFFICIAL = mapOf(
        "SARS" to listOf("sars.gov.za"),
        "FNB" to listOf("fnb.co.za", "fnb.com"),
        "Absa" to listOf("absa.co.za", "absa.africa"),
        "Capitec" to listOf("capitecbank.co.za"),
        "Standard Bank" to listOf("standardbank.co.za", "standardbank.com"),
        "Nedbank" to listOf("nedbank.co.za"),
        "TymeBank" to listOf("tymebank.co.za"),
        "Discovery" to listOf("discovery.co.za"),
        "African Bank" to listOf("africanbank.co.za"),
        "PostNet" to listOf("postnet.co.za"),
        "The Courier Guy" to listOf("thecourierguy.co.za"),
        "DHL" to listOf("dhl.com", "dhl.co.za"),
        "the Post Office" to listOf("postoffice.co.za"),
        "SASSA" to listOf("sassa.gov.za"),
        "Vodacom" to listOf("vodacom.co.za"),
        "MTN" to listOf("mtn.co.za", "mtn.com"),
        "Telkom" to listOf("telkom.co.za"),
        "Cell C" to listOf("cellc.co.za"),
        "Takealot" to listOf("takealot.com"),
    )
    private val OTHER_OFFICIAL = listOf("gov.za", "sabric.co.za", "fsca.co.za", "saps.gov.za")

    /** Brand names as they appear in messages (word match). */
    private val BRAND_IN_TEXT = mapOf(
        "SARS" to listOf("sars", "efiling", "e-filing"),
        "FNB" to listOf("fnb", "first national bank"),
        "Absa" to listOf("absa"),
        "Capitec" to listOf("capitec"),
        "Standard Bank" to listOf("standard bank", "standardbank"),
        "Nedbank" to listOf("nedbank"),
        "TymeBank" to listOf("tymebank", "tyme bank"),
        "Discovery" to listOf("discovery bank", "discovery"),
        "African Bank" to listOf("african bank"),
        "PostNet" to listOf("postnet"),
        "The Courier Guy" to listOf("courier guy", "courierguy"),
        "DHL" to listOf("dhl"),
        "the Post Office" to listOf("post office", "sapo"),
        "SASSA" to listOf("sassa"),
        "Vodacom" to listOf("vodacom"),
        "MTN" to listOf("mtn"),
        "Telkom" to listOf("telkom"),
        "Cell C" to listOf("cell c", "cellc"),
        "Takealot" to listOf("takealot"),
    )

    /** Brand pieces that, inside a web address, show the link is pretending to be that brand. */
    private val BRAND_IN_HOST = mapOf(
        "SARS" to listOf("sars", "efiling"), "FNB" to listOf("fnb"), "Absa" to listOf("absa"), "Capitec" to listOf("capitec"),
        "Standard Bank" to listOf("standardbank", "standard-bank"), "Nedbank" to listOf("nedbank"), "TymeBank" to listOf("tymebank"),
        "PostNet" to listOf("postnet"), "The Courier Guy" to listOf("courierguy", "courier-guy"), "DHL" to listOf("dhl"),
        "the Post Office" to listOf("postoffice", "sapo"), "SASSA" to listOf("sassa"), "Vodacom" to listOf("vodacom"),
        "Telkom" to listOf("telkom"), "Takealot" to listOf("takealot"),
    )

    private val BANKS = setOf("FNB", "Absa", "Capitec", "Standard Bank", "Nedbank", "TymeBank", "Discovery", "African Bank")
    private val COURIERS = setOf("PostNet", "The Courier Guy", "DHL", "the Post Office")
    private val NETWORKS = setOf("Vodacom", "MTN", "Telkom", "Cell C")

    private val SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "is.gd", "rb.gy", "tiny.cc", "shorturl.at", "ow.ly", "goo.gl",
        "s.id", "rebrand.ly", "t.ly", "bit.do", "shorturl.gg", "u.to", "v.gd",
    )
    private val RISKY_TLDS = setOf(
        "xyz", "top", "click", "online", "site", "live", "icu", "buzz", "shop", "vip", "cc", "tk", "ml", "ga", "cf", "gq",
        "work", "rest", "cfd", "sbs", "lol", "monster", "info", "support",
    )
    private val TLDS = "com|net|org|info|biz|za|co|io|me|ly|gd|at|ws|cc|tk|ml|ga|cf|gq|xyz|top|click|online|site|live|icu|buzz|shop|vip|link|app|store|work|rest|cfd|sbs|lol|monster|support|africa|gg|to|id|gl"

    private val URL = Regex("""(?:https?://|www\.)[^\s<>"')]+|\b(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\.)+(?:$TLDS)\b(?:/[^\s<>"')]*)?""")
    private val AMBIGUOUS_TLDS = setOf("me", "to", "at", "id", "co", "gl", "gg", "ly", "gd", "ws", "io", "cc")
    private val IP_HOST = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")

    /** Host names of the links in [text], lower case, without "www.". */
    fun hosts(text: String): List<String> = URL.findAll(text.lowercase()).mapNotNull { m ->
        val v = m.value
        val explicit = v.startsWith("http") || v.startsWith("www.")
        val host = v.removePrefix("https://").removePrefix("http://").removePrefix("www.")
            .substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
            .trimEnd('.', ',', ';', '!')
        // Bare "word.to" / "now.me" is usually two words with a missing space (OCR), unless it's a known shortener or has a path.
        val ambiguous = host.substringAfterLast('.') in AMBIGUOUS_TLDS && host !in SHORTENERS && !v.contains('/')
        host.takeIf { it.contains('.') && (explicit || !ambiguous) }
    }.distinct().toList()

    fun isOfficial(host: String): Boolean {
        val h = host.lowercase().removePrefix("www.")
        return (OFFICIAL.values.flatten() + OTHER_OFFICIAL).any { h == it || h.endsWith(".$it") }
    }

    private fun officialFor(brand: String, host: String) = OFFICIAL[brand].orEmpty().any { host == it || host.endsWith(".$it") }

    // ---- Wording patterns ----
    private fun rx(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    private val OTP_ASK = rx("""\b(send|share|give|reply|provide|confirm|tell|forward|read|enter|sms|whatsapp)\b[^.!?\n]{0,60}\b(otps?|one[- ]time[- ]pin|pins?|passwords?|cvv|verification code|login details|security code)\b""")
    private val OTP_ASK_AFTER = rx("""\b(otps?|one[- ]time[- ]pin|pins?|cvv|verification code)\b[^.!?\n]{0,40}\b(to (us|this number|the agent|our agent|unblock|verify|confirm|reactivate)|back to)\b""")
    private val OTP_SAFE = rx("""\b(never|do not|don'?t|dont)\s+(share|give|disclose|tell)\b|\bwill never ask\b""")

    private val URGENCY = rx("""\burgent(ly)?\b|\bimmediately\b|\basap\b|\bwithin \d+ ?(hours?|hrs?|minutes?|mins?|days?)\b|\btoday only\b|\bfinal (notice|warning|reminder)\b|\blast (chance|warning|reminder)\b|\bact now\b|\bright now\b|\bexpires? (today|soon|tonight|in)\b|\bforfeit(ed)?\b|\bbefore it'?s too late\b|\bor (it|your account|your parcel|your number) will be\b""")
    private val THREAT = rx("""\b(account|card|profile|access)\b[^.!?\n]{0,25}\b(has been|is|was|will be|being)\s+(temporarily\s+)?(blocked|suspended|locked|frozen|closed|deactivated|compromised|restricted|disabled)\b|\bsuspicious (activity|transaction|login)\b|\bunauthori[sz]ed (transaction|access|login|payment)\b""")
    private val PAYMENT = rx("""\bpay\b(?! (you|u) back)|\bdeposit\b|\beft\b|\bsend (me |us )?money\b|\bgift ?cards?\b|\bbuy (airtime|vouchers?)\b|\b(admin|registration|processing|release|clearance|customs|redelivery|re-delivery|delivery|activation|handling|training|uniform|application|joining|courier) fees?\b""")
    private val REFUND = rx("""\b(tax )?refunds?\b|\byou are owed\b|\bunclaimed (funds|money)\b|\bcash ?back\b""")
    private val PRIZE = rx("""\byou('ve| have)? won\b|\bwinner\b|\blucky draw\b|\blotto\b|\blottery\b|\bprize\b|\bhas been selected\b""")
    private val CLAIM = rx("""\b(claim|collect|redeem|release)\b|\bfees?\b""")
    private val JOB = rx("""\bjob offer\b|\bwe are hiring\b|\bhiring now\b|\bwork(ing)? from home\b|\bearn (up to )?r ?\d[\d ,.]*(k\b)?[^.!?\n]{0,15}\b(per|a|each) (day|hour|week)\b|\blik(e|ing) (videos|posts)\b|\bno experience\b|\bpart[- ]time (job|work)\b|\bjob opportunity\b|\bvacancy\b""")
    private val JOB_FEE = rx("""\b(registration|training|admin|uniform|application|joining|starter) (fee|kit)\b|\bpay\b|\bdeposit\b""")
    private val FAMILY = rx("""\b(hi|hey|hello|hallo|howzit)\s+(mum|mom|mommy|mummy|mama|ma|dad|daddy|papa|pa|mamma)\b|\b(this is|it'?s) my new number\b|\bnew number\b|\bnuwe nommer\b|\blost my phone\b|\bphone (broke|is broken|fell|got stolen|was stolen)\b""")
    private val MONEY_ASK = rx("""\b(send|pay|transfer|eft|lend|borrow)\b|\br ?\d{2,}""")
    private val DONT_CALL = rx("""\bdon'?t (call|phone)\b|\bcan'?t (talk|call)\b|\bdon'?t tell anyone\b|\bkeep this (between us|secret|confidential)\b""")
    private val INVEST_STRONG = rx("""\bguaranteed (returns?|profits?|income|payouts?)\b|\bdouble your (money|investment)\b|\b\d{1,3} ?% (profit |returns? )?(per|a|every|each) (day|week|month)\b|\brisk[- ]free (investment|profits?|returns?|trading)\b""")
    private val INVEST_WORDS = rx("""\b(crypto|bitcoin|btc|usdt|forex|trading|binary options)\b""")
    private val INVEST = rx("""\binvest(ment|ing)?\b|\bprofits?\b|\bearn\b""")
    private val SIM = rx("""\bsim ?swap\b|\brica\b|\bupgrade your sim\b|\bnew sim\b|\b(sim|sim card|number)\b[^.!?\n]{0,20}\b(will be|has been|is being)\s+(deactivated|blocked|suspended|cancelled|disconnected|swapped)\b""")
    private val DIAL_CODE = rx("""\bdial\s*\*|\*\d{2,3}\*[\d*]*#""")
    private val PERSONAL = rx("""\b(id number|identity number|banking details|bank details|card number|card details|account number|login details|account details)\b|\b(verify|update|confirm) your (account|details|identity|information|banking)\b""")
    private val GENERIC = rx("""\bdear (customer|client|taxpayer|user|sir|madam|valued)\b|\bvalued customer\b""")
    private val MOBILE = Regex("""(?:\+27|\b0)[6-8]\d[\s-]?\d{3}[\s-]?\d{4}\b""")
    private val LOGIN_LINK = rx("""\b(click|tap|visit|follow|open)\b[^.!?\n]{0,30}\b(link|here|below)\b""")

    private val SARS_WORDS = rx("""\bsars\b|\be-?filing\b|\btaxpayer\b|\btax refund\b""")
    private val COURIER_WORDS = rx("""\bcourier\b|\bparcel\b|\bpackage\b|\bcustoms\b|\bdelivery\b|\bwaybill\b|\baramex\b|\bfastway\b|\bpargo\b|\bpaxi\b""")
    private val BANK_WORDS = rx("""\bbank\b|\botp\b|\bone[- ]time[- ]pin\b|\bcard\b""")

    private fun brandsIn(lower: String): Set<String> = BRAND_IN_TEXT.filter { (_, words) ->
        words.any { w -> Regex("""(?<![a-z0-9])${Regex.escape(w)}(?![a-z0-9])""").containsMatchIn(lower) }
    }.keys

    fun check(text: String): Findings {
        val t = text.replace('’', '\'').replace(Regex("\\s+"), " ").trim()
        val lower = t.lowercase()
        val flags = mutableListOf<Flag>()
        fun add(id: String, spoken: String, w: Weight) { if (flags.none { it.id == id }) flags += Flag(id, spoken, w) }

        val brands = brandsIn(lower)

        // Links
        for (host in hosts(t)) {
            val pretends = BRAND_IN_HOST.entries.firstOrNull { (_, parts) -> parts.any { host.contains(it) } }?.key
            when {
                pretends != null && !officialFor(pretends, host) ->
                    add("fake_link", "the link pretends to be $pretends but isn't $pretends's real website", Weight.STRONG)
                isOfficial(host) -> Unit
                brands.isNotEmpty() && !isOfficial(host) -> {
                    val b = brands.first()
                    add("fake_link", "the link isn't $b's real website", Weight.STRONG)
                }
            }
            if (host in SHORTENERS) add("short_link", "a shortened link hides where it really goes", Weight.MEDIUM)
            if (IP_HOST.matches(host)) add("ip_link", "the link is a bare number address, not a real website", Weight.MEDIUM)
            if (!isOfficial(host) && host.substringAfterLast('.') in RISKY_TLDS) add("odd_link", "the link ends in .${host.substringAfterLast('.')}, which scammers use a lot", Weight.MEDIUM)
        }
        if (hosts(t).isEmpty() && LOGIN_LINK.containsMatchIn(t) && brands.isNotEmpty()) add("click_link", "it asks you to click a link", Weight.WEAK)

        // OTP / PIN / password requests (a real OTP that says "never share it" is fine)
        if ((OTP_ASK.containsMatchIn(t) || OTP_ASK_AFTER.containsMatchIn(t)) && !OTP_SAFE.containsMatchIn(t))
            add("otp", "it asks for an OTP, PIN or password, which no bank, SARS or network ever asks for", Weight.STRONG)

        if (THREAT.containsMatchIn(t)) add("threat", "it says your account is blocked or at risk, to scare you", Weight.MEDIUM)
        if (URGENCY.containsMatchIn(t)) add("urgency", "it rushes you to act fast", Weight.MEDIUM)
        if (PERSONAL.containsMatchIn(t)) add("personal", "it asks for your ID, card or banking details", Weight.MEDIUM)
        if (REFUND.containsMatchIn(t)) add("refund", "it offers a refund or money you're owed", Weight.MEDIUM)

        val isJob = JOB.containsMatchIn(t)
        if (isJob) {
            if (JOB_FEE.containsMatchIn(t)) add("job_fee", "it's a job that wants you to pay first; real employers never charge you", Weight.STRONG)
            else add("job", "an easy-money job offer out of nowhere", Weight.MEDIUM)
        }

        val isFamily = FAMILY.containsMatchIn(t)
        if (isFamily) {
            if (MONEY_ASK.containsMatchIn(t)) add("family_money", "someone on a new number says they're family and asks for money", Weight.STRONG)
            else add("family", "someone says it's their new number", Weight.MEDIUM)
        }
        if (DONT_CALL.containsMatchIn(t)) add("secrecy", "it tries to stop you calling or telling anyone to check", Weight.MEDIUM)

        val prize = PRIZE.containsMatchIn(t)
        if (prize) {
            if (CLAIM.containsMatchIn(t)) add("prize", "it says you won a prize and must claim it or pay a fee", Weight.STRONG)
            else add("prize_lure", "it says you won something", Weight.MEDIUM)
        }

        val investStrong = INVEST_STRONG.containsMatchIn(t)
        val investWords = INVEST_WORDS.containsMatchIn(t) && INVEST.containsMatchIn(t)
        if (investStrong) add("invest", "it promises guaranteed or very high returns", Weight.STRONG)
        else if (investWords) add("crypto", "a crypto or trading investment offer", Weight.MEDIUM)

        val sim = SIM.containsMatchIn(t)
        if (sim) add("sim", "it's about your SIM or RICA, a common SIM swap trick", Weight.MEDIUM)
        if (DIAL_CODE.containsMatchIn(t)) add("dial_code", "it asks you to dial a code, which can forward your calls and messages to someone else", Weight.MEDIUM)

        val pays = PAYMENT.containsMatchIn(t)
        if (pays && !isFamily && !(isJob && flags.any { it.id == "job_fee" })) add("payment", "it asks you to pay a fee or send money", Weight.MEDIUM)

        val orgs = brands + (if (SARS_WORDS.containsMatchIn(t)) setOf("SARS") else emptySet())
        if (MOBILE.containsMatchIn(t) && orgs.any { it == "SARS" || it in BANKS || it in COURIERS || it in NETWORKS || it == "SASSA" })
            add("mobile", "it gives a cellphone number to contact; real companies use their official numbers", Weight.MEDIUM)

        if (GENERIC.containsMatchIn(t)) add("generic", "it doesn't use your name", Weight.WEAK)

        val score = flags.sumOf { it.weight.points }
        val verdict = when {
            score >= 5 -> Verdict.LIKELY_SCAM
            score >= 2 -> Verdict.SUSPICIOUS
            else -> Verdict.LOOKS_FINE
        }

        val kinds = linkedSetOf<Kind>()
        if ("SARS" in brands || SARS_WORDS.containsMatchIn(t)) kinds += Kind.SARS
        if (brands.any { it in BANKS } || (BANK_WORDS.containsMatchIn(t) && flags.any { it.id == "otp" || it.id == "threat" })) kinds += Kind.BANK
        if (brands.any { it in COURIERS } || COURIER_WORDS.containsMatchIn(t)) kinds += Kind.COURIER
        if (isJob) kinds += Kind.JOB
        if (isFamily) kinds += Kind.FAMILY
        if (investStrong || investWords) kinds += Kind.INVESTMENT
        if (prize) kinds += Kind.PRIZE
        if (sim || (brands.any { it in NETWORKS } && flags.any { it.id == "otp" || it.id == "dial_code" })) kinds += Kind.SIM_SWAP

        return Findings(verdict, flags, kinds, advice(verdict, kinds, flags))
    }

    private fun advice(verdict: Verdict, kinds: Set<Kind>, flags: List<Flag>): List<String> {
        if (verdict == Verdict.LOOKS_FINE) return listOf("Never share an OTP, PIN or password.")
        val a = mutableListOf<String>()
        val hasLink = flags.any { it.id in setOf("fake_link", "short_link", "ip_link", "odd_link", "click_link") }
        a += if (hasLink) "Don't click the link or reply." else "Don't reply, pay or call any number in the message."
        for (k in kinds) a += when (k) {
            Kind.SARS -> "SARS never sends refund links: log in yourself on sars.gov.za or the SARS MobiApp, and forward the message to phishing@sars.gov.za."
            Kind.BANK -> "Call your bank on the number on the back of your card, not a number in the message, and report it to the bank's fraud line."
            Kind.COURIER -> "Track the parcel yourself on the courier's own website or app; couriers don't ask for fees through SMS links."
            Kind.JOB -> "Real employers never ask you to pay for a job, training or a uniform."
            Kind.FAMILY -> "Call them on the number you already have, or ask something only they would know, before you send anything."
            Kind.INVESTMENT -> "Guaranteed high returns are a scam sign; check the company is registered with the FSCA before investing."
            Kind.PRIZE -> "You can't win a competition you didn't enter, and real prizes never cost a fee."
            Kind.SIM_SWAP -> "Never give your ID number or PINs to someone about your SIM; if your phone suddenly loses signal, call your network and bank at once."
        }
        a += "Never share an OTP, PIN or password. If you lost money, tell your bank straight away, and report it to SABRIC or the police."
        return a.distinct()
    }
}
