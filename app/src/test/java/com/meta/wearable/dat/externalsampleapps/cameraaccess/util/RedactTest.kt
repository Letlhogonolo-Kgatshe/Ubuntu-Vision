package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedactTest {
    private val gemini = "AIza" + "B".repeat(35)

    @Test fun textShowsOnlyTheLength() {
        assertEquals("<5 chars>", Redact.text("hello"))
        assertEquals("<0 chars>", Redact.text(null))
    }

    @Test fun secretShowsOnlyWhetherItIsSet() {
        assertEquals("<set>", Redact.secret(gemini))
        assertEquals("<not set>", Redact.secret(""))
        assertEquals("<not set>", Redact.secret(null))
    }

    @Test fun cleanMasksKeysAndTokens() {
        val cases = listOf(
            "Expected HTTP 101 but was 403 for wss://host/ws?key=$gemini&alt=json",
            "failed with $gemini",
            "Authorization: Bearer abc.def-123",
            "OpenAI said: invalid key sk-proj-ABCDEFGHIJ1234567890",
            "Anthropic: sk-ant-api03-ABCDEFGHIJKLMNOP",
            "tavily tvly-ABCDEFGHIJKLMNOP rejected",
            "{\"api_key\": \"hunter2-secret\"}",
            "sessionKey=abcdef123456",
        )
        val secrets = listOf(gemini, "abc.def-123", "sk-proj-ABCDEFGHIJ", "sk-ant-api03", "tvly-ABCDEFGHIJ", "hunter2-secret", "abcdef123456")
        cases.forEach { raw ->
            val out = Redact.clean(raw)
            secrets.forEach { s -> assertFalse("$out still has $s", out.contains(s)) }
        }
        assertTrue(Redact.clean("x?key=$gemini&alt=json").contains("alt=json"))
    }

    @Test fun cleanMasksPhoneNumbers() {
        listOf("+27 82 123 4567", "082-123-4567", "0821234567", "+27821234567").forEach {
            val out = Redact.clean("Sending SMS to $it now")
            assertEquals("Sending SMS to <number> now", out)
        }
        // Short numbers (HTTP codes, ports, sizes) stay.
        assertEquals("HTTP 404 on port 18789 after 1500 ms", Redact.clean("HTTP 404 on port 18789 after 1500 ms"))
    }

    @Test fun cleanPutsEverythingOnOneLineAndKeepsItShort() {
        assertEquals("a b c", Redact.clean("a\nb\r\nc"))
        assertFalse(Redact.clean("fake\nE/Other: forged line").contains("\n"))
        assertEquals(201, Redact.clean("x".repeat(500)).length)
        assertEquals("null", Redact.clean(null))
    }
}
