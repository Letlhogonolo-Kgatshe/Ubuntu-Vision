package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaPhoneNumbersTest {
    private fun valid(s: String, landline: Boolean = false) = SaPhoneNumbers.check(s, landline) as PhoneCheck.Valid
    private fun error(s: String, landline: Boolean = false) = (SaPhoneNumbers.check(s, landline) as PhoneCheck.Invalid).reason

    @Test fun acceptsEveryUsualFormat() {
        for (s in listOf("082 123 4567", "0821234567", "+27 82 123 4567", "27821234567", "+27-82-123-4567", "(082) 123 4567")) {
            assertEquals(s, "+27821234567", valid(s).e164)
        }
        assertEquals("082 123 4567", valid("+27821234567").national)
    }

    @Test fun acceptsTrunkZeroAfterCountryCode() {
        assertEquals("+27821234567", valid("+27 082 123 4567").e164)
        assertEquals("+27821234567", valid("270821234567").e164)
    }

    @Test fun networks() {
        assertEquals(listOf(MobileNetwork.VODACOM), valid("082 123 4567").networks)
        assertEquals(listOf(MobileNetwork.MTN), valid("073 123 4567").networks)
        assertEquals(listOf(MobileNetwork.CELL_C), valid("084 123 4567").networks)
        assertEquals(listOf(MobileNetwork.TELKOM), valid("081 123 4567").networks)
        assertEquals(setOf(MobileNetwork.VODACOM, MobileNetwork.MTN), valid("060 123 4567").networks.toSet())
        assertEquals(setOf(MobileNetwork.CELL_C, MobileNetwork.TELKOM), valid("061 123 4567").networks.toSet())
    }

    @Test fun landlinesOnlyWhenAllowed() {
        assertEquals(PhoneError.NOT_A_MOBILE_PREFIX, error("011 123 4567"))
        val home = valid("021 123 4567", landline = true)
        assertEquals("+27211234567", home.e164)
        assertFalse(home.isMobile)
        assertTrue(valid("082 123 4567", landline = true).isMobile)
    }

    @Test fun refusesServiceAndVoipNumbers() {
        for (s in listOf("0800 123 456", "086 123 4567", "087 123 4567", "088 123 4567")) {
            assertFalse(s, SaPhoneNumbers.isValid(s, allowLandline = true))
        }
    }

    @Test fun errors() {
        assertEquals(PhoneError.EMPTY, error("  "))
        assertEquals(PhoneError.WRONG_LENGTH, error("082 123 456"))
        assertEquals(PhoneError.WRONG_LENGTH, error("082 123 45678"))
        assertEquals(PhoneError.NOT_SOUTH_AFRICAN, error("+44 20 7946 0958"))
        assertEquals(PhoneError.PLACEHOLDER_DIGITS, error("082 000 0000"))
        assertEquals(PhoneError.NOT_A_PHONE_PREFIX, error("088 123 4567", landline = true))
    }

    @Test fun sanitizeKeepsDigitsAndLeadingPlus() {
        assertEquals("+27821234567", SaPhoneNumbers.sanitizeInput(" +27 (82) 123-4567 "))
        assertEquals("0821234567", SaPhoneNumbers.sanitizeInput("082abc1234567"))
        assertEquals(12, SaPhoneNumbers.sanitizeInput("1234567890123456").length)
    }
}
