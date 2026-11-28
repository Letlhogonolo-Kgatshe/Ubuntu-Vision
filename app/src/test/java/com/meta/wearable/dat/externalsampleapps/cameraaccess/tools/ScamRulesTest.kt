package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ScamRules.Kind
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ScamRules.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamRulesTest {
    private fun ids(text: String) = ScamRules.check(text).flags.map { it.id }.toSet()

    // ---- Scams (realistic South African messages) ----

    @Test fun fakeSarsRefund() {
        val f = ScamRules.check("SARS: You have a pending tax refund of R4,850.00. Claim before 30 Nov or it will be forfeited: https://sars-efiling-refund.com/claim")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue("fake_link" in f.flags.map { it.id })
        assertTrue("refund" in f.flags.map { it.id })
        assertTrue(Kind.SARS in f.kinds)
        assertTrue(f.advice.any { "phishing@sars.gov.za" in it })
    }

    @Test fun bankAccountBlockedOtp() {
        val f = ScamRules.check("FNB: Your account has been blocked due to suspicious activity. Call 071 234 5678 immediately and confirm the OTP sent to you to unblock.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue(f.flags.map { it.id }.containsAll(listOf("otp", "threat", "urgency", "mobile")))
        assertTrue(Kind.BANK in f.kinds)
        assertTrue(f.advice.any { "back of your card" in it })
    }

    @Test fun capitecLookalikeDomain() {
        val f = ScamRules.check("Dear client, verify your banking details at capitec-secure-login.xyz to avoid suspension of your account.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue("fake_link" in f.flags.map { it.id })
        assertTrue("odd_link" in f.flags.map { it.id })
    }

    @Test fun postnetCustomsFeeShortLink() {
        val f = ScamRules.check("PostNet: Your parcel is on hold. Pay R25.50 customs clearance fee within 24 hours: http://bit.ly/3xYz12")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue(f.flags.map { it.id }.containsAll(listOf("short_link", "payment", "urgency")))
        assertTrue(Kind.COURIER in f.kinds)
    }

    @Test fun courierGuyRedeliveryFee() {
        val f = ScamRules.check("The Courier Guy: we could not deliver your package. Update your address and pay a R14,99 redelivery fee at thecourierguy-za.top")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue("fake_link" in f.flags.map { it.id })
    }

    @Test fun dhlBareDomain() {
        val f = ScamRules.check("DHL Express: your shipment is waiting. Confirm delivery and pay the handling fee at dhl-parcels.online/za")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
    }

    @Test fun fakeJobWithFee() {
        val f = ScamRules.check("Hi! We are hiring. Earn R1500 per day working from home liking videos. No experience. Pay R200 registration fee to start.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue("job_fee" in f.flags.map { it.id })
        assertTrue(Kind.JOB in f.kinds)
    }

    @Test fun hiMumNewNumber() {
        val f = ScamRules.check("Hi Mum, this is my new number, my phone broke. Can you send me R2000 urgently, I'll pay you back tomorrow. Don't call, the mic isn't working.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue(f.flags.map { it.id }.containsAll(listOf("family_money", "secrecy")))
        assertTrue(Kind.FAMILY in f.kinds)
    }

    @Test fun hiMaInAfrikaans() {
        val f = ScamRules.check("Hallo Ma, dis my nuwe nommer. Kan jy asseblief R1500 vir my EFT, dis dringend.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
    }

    @Test fun cryptoGuaranteedReturns() {
        val f = ScamRules.check("Join our crypto trading group. Guaranteed returns of 30% per week. Double your money in 7 days. Invest from R500.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue(Kind.INVESTMENT in f.kinds)
    }

    @Test fun prizeWithAdminFee() {
        val f = ScamRules.check("Congratulations! Your number has won R50 000 in the Vodacom lucky draw. To claim, send your ID number and pay R300 admin fee.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue(f.flags.map { it.id }.containsAll(listOf("prize", "personal")))
        assertTrue(Kind.PRIZE in f.kinds)
    }

    @Test fun simSwapRica() {
        val f = ScamRules.check("Vodacom: your SIM card will be deactivated today. Reply with your ID number and the PIN we send to keep your number.")
        assertEquals(Verdict.LIKELY_SCAM, f.verdict)
        assertTrue(f.flags.map { it.id }.containsAll(listOf("sim", "otp")))
        assertTrue(Kind.SIM_SWAP in f.kinds)
    }

    @Test fun callForwardingDialCode() {
        val f = ScamRules.check("Telkom: to stop the R99 monthly charge dial *21*0821234567# from your phone.")
        assertTrue(f.verdict != Verdict.LOOKS_FINE)
        assertTrue("dial_code" in f.flags.map { it.id })
    }

    @Test fun linkHidingOfficialNameInFront() {
        // "fnb.co.za.verify-login.com" is NOT FNB: the real site is the end of the address.
        assertFalse(ScamRules.isOfficial("fnb.co.za.verify-login.com"))
        assertTrue("fake_link" in ids("FNB alert: log in at https://fnb.co.za.verify-login.com/secure to keep your card active."))
    }

    // ---- Real messages that must not be flagged ----

    @Test fun realOtpThatSaysNeverShare() {
        val f = ScamRules.check("Capitec: Your OTP is 482913 for a purchase of R349.00 at Takealot. Never share this OTP with anyone, Capitec will never ask for it.")
        assertEquals(Verdict.LOOKS_FINE, f.verdict)
    }

    @Test fun friendlyMessage() {
        assertEquals(Verdict.LOOKS_FINE, ScamRules.check("Hey, are we still on for the braai at 6? Bring the boerewors and some ice.").verdict)
    }

    @Test fun realSarsLink() {
        val f = ScamRules.check("Your eFiling return has been processed. Log in at https://www.sars.gov.za to view your notice of assessment.")
        assertEquals(Verdict.LOOKS_FINE, f.verdict)
        assertTrue(f.flags.none { it.id == "fake_link" })
    }

    @Test fun paymentReceiptIsNotADemand() {
        assertEquals(Verdict.LOOKS_FINE, ScamRules.check("Thank you, your payment of R500.00 to Vodacom was received on 27/11.").verdict)
    }

    @Test fun realTakealotDelivery() {
        assertEquals(Verdict.LOOKS_FINE, ScamRules.check("Takealot: Your order is out for delivery today. Track it at https://www.takealot.com/account/orders").verdict)
    }

    @Test fun ocrRunOnWordsAreNotLinks() {
        // Text recognition often drops the space after a full stop.
        assertTrue(ScamRules.hosts("See you at 6.Bring it.To me later.Me too").isEmpty())
        assertEquals(listOf("bit.ly"), ScamRules.hosts("tap bit.ly/abc now"))
    }

    @Test fun officialDomains() {
        assertTrue(ScamRules.isOfficial("secure.fnb.co.za"))
        assertTrue(ScamRules.isOfficial("www.sars.gov.za"))
        assertTrue(ScamRules.isOfficial("capitecbank.co.za"))
        assertFalse(ScamRules.isOfficial("capitec-bank.co.za"))
        assertFalse(ScamRules.isOfficial("sars-gov.za.com"))
    }

    // ---- What it says ----

    @Test fun spokenAnswerHasVerdictFlagsAndOtpAdvice() {
        val s = ScamRules.check("SARS: claim your refund now at sars-refunds.click").spoken()
        assertTrue(s.startsWith("Likely scam."))
        assertTrue("Red flags:" in s)
        assertTrue("Never share an OTP" in s)
    }

    @Test fun findingsForAiListFlags() {
        val ai = ScamRules.check("FNB: your account is blocked, reply with your PIN").forAi()
        assertTrue(ai.startsWith("Local check verdict: Likely scam"))
        assertTrue("[strong]" in ai)
    }

    @Test fun recentNotificationsKeepsNewestAndExpires() {
        RecentNotifications.clear()
        RecentNotifications.add("Messages", "+27 71 000 0000", "Your parcel is waiting", now = 1_000L)
        RecentNotifications.add("WhatsApp", "Unknown", "Hi mum", now = 2_000L)
        assertEquals("WhatsApp", RecentNotifications.latest(now = 3_000L)?.app)
        assertEquals("Messages", RecentNotifications.latest("messages", now = 3_000L)?.app)
        assertEquals(null, RecentNotifications.latest(now = 2_000L + 31 * 60_000L))
    }
}
