package com.meta.wearable.dat.externalsampleapps.cameraaccess

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Only Ubuntu Vision's own tile and shortcut (which carry the token) may start the assistant. */
class LaunchRequestTest {
    private val token = "3f1c9a2e-7b44-4d0a-9e61-2c5b8f0d1a77"

    @Test fun matchingTokenIsTrusted() = assertTrue(LaunchRequest.tokensMatch(token, token))

    @Test fun missingOrWrongTokenIsNot() {
        assertFalse(LaunchRequest.tokensMatch(token, null))
        assertFalse(LaunchRequest.tokensMatch(token, ""))
        assertFalse(LaunchRequest.tokensMatch(token, token.dropLast(1)))
        assertFalse(LaunchRequest.tokensMatch(token, token.uppercase()))
    }
}
