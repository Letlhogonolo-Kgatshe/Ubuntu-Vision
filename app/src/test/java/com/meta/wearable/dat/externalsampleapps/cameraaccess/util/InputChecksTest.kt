package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.KeyKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InputChecksTest {
    private val gemini = "AIza" + "B".repeat(35)

    @Test fun keysAreCleanedOfSpacesAndNewLines() {
        assertEquals(gemini, InputChecks.cleanKey("  ${gemini.take(10)}\n${gemini.drop(10)} ​"))
    }

    @Test fun geminiKeys() {
        assertNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, gemini))
        assertNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, " $gemini\n"))
        assertNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, "")) // not set yet
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, gemini.dropLast(1)))
        assertNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, "AQ." + "Ab8RN6".repeat(8) + "x2")) // newer format, 53 chars
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, "AIza short"))
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.GEMINI, "AQ.has!bang" + "x".repeat(30)))
    }

    @Test fun otherProviders() {
        assertNull(InputChecks.apiKeyProblem(KeyKind.OPENAI, "sk-proj-" + "a".repeat(40)))
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.OPENAI, "pk-" + "a".repeat(40)))
        assertNull(InputChecks.apiKeyProblem(KeyKind.OPENAI, "local-" + "a".repeat(30), strictPrefix = false))
        assertNull(InputChecks.apiKeyProblem(KeyKind.ANTHROPIC, "sk-ant-api03-" + "x".repeat(80)))
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.ANTHROPIC, "sk-" + "x".repeat(80)))
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.ANTHROPIC, "sk-ant-short"))
        assertNotNull(InputChecks.apiKeyProblem(KeyKind.TAVILY, "tvly-bad\$chars%in#it-xxxxxxxxxxxx"))
        assertNull(InputChecks.apiKeyProblem(KeyKind.TAVILY, "tvly-pasted with spaces-xxxxxxxxxxxx")) // spaces are cleaned
    }

    @Test fun hostsAndPorts() {
        listOf("my-pc.local", "http://my-pc.local", "https://gateway.example.com", "https://192.168.1.20", "http://localhost", "http://nas.home.arpa").forEach {
            assertNull(it, InputChecks.hostProblem(it))
        }
        listOf("my pc", "ftp://x.com", "http://my-pc.local:18789", "http://x.com/path", "http://",
            // Plain http to anything but this phone / .local / home-network names is blocked by the network config.
            "192.168.1.20", "http://10.0.0.5/", "http://gateway.example.com", "http://evil.local.example.com").forEach {
            assertNotNull(it, InputChecks.hostProblem(it))
        }
        assertNull(InputChecks.portProblem("18789"))
        assertNotNull(InputChecks.portProblem("0"))
        assertNotNull(InputChecks.portProblem("70000"))
        assertNotNull(InputChecks.portProblem("abc"))
        assertNotNull(InputChecks.portProblem(""))
    }

    @Test fun urlsModelsWakeWordsNames() {
        assertNull(InputChecks.baseUrlProblem("https://api.openai.com/v1"))
        assertNull(InputChecks.baseUrlProblem(""))
        assertNotNull(InputChecks.baseUrlProblem("api.openai.com/v1"))
        assertNotNull(InputChecks.baseUrlProblem("http://api.example.com/v1"))
        assertNull(InputChecks.baseUrlProblem("http://my-pc.local:1234/v1"))
        assertNull(InputChecks.modelProblem("gpt-4o-mini"))
        assertNull(InputChecks.modelProblem("meta-llama/Llama-3.1-8B:free"))
        assertNotNull(InputChecks.modelProblem("gpt 4o"))
        assertNotNull(InputChecks.modelProblem(" "))
        assertNull(InputChecks.wakeWordProblem("Ok Vision"))
        assertNotNull(InputChecks.wakeWordProblem("1"))
        assertNotNull(InputChecks.wakeWordProblem("123"))
        assertNotNull(InputChecks.wakeWordProblem("hey there my lovely little vision"))
        assertNull(InputChecks.nameProblem("Thandi"))
        assertNotNull(InputChecks.nameProblem("   "))
        assertNotNull(InputChecks.nameProblem("!!!"))
        assertNotNull(InputChecks.nameProblem("x".repeat(41)))
        assertEquals("Mama Thandi", InputChecks.cleanName("  Mama   Thandi "))
    }

    @Test fun timeArgumentsFromTheAi() {
        assertNull(InputChecks.timeArgsProblem(18, 30, 1, null))
        assertNull(InputChecks.timeArgsProblem(null, null, null, 10))
        assertNotNull(InputChecks.timeArgsProblem(25, null, null, null))
        assertNotNull(InputChecks.timeArgsProblem(9, 75, null, null))
        assertNotNull(InputChecks.timeArgsProblem(9, 0, -1, null))
        assertNotNull(InputChecks.timeArgsProblem(null, null, null, 0))
        val now = 1_800_000_000_000L
        assertNull(InputChecks.whenProblem(now + 3_600_000L, now))
        assertNotNull(InputChecks.whenProblem(now - 3_600_000L, now))
        assertNotNull(InputChecks.whenProblem(now + 3L * 365 * 86_400_000L, now))
        assertNull(InputChecks.durationMinutesProblem(null))
        assertNotNull(InputChecks.durationMinutesProblem(0))
        assertNotNull(InputChecks.durationMinutesProblem(3000))
    }
}
