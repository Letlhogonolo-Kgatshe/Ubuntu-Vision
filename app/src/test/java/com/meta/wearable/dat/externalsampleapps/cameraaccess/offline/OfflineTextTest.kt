package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineTextTest {
    @Test fun cleanStripsMarkdownAndBullets() {
        assertEquals("Pack a raincoat and boots.", OfflineText.clean("**Pack** a *raincoat* and `boots`."))
        assertEquals("Bread\nMilk", OfflineText.clean("- Bread\n1. Milk"))
        assertEquals("Title", OfflineText.clean("## Title"))
    }

    @Test fun cleanKeepsNormalText() =
        assertEquals("It costs R12.50, about 3-4 days.", OfflineText.clean("It costs R12.50, about 3-4 days."))

    @Test fun promptIsShortAndHasDateAndInstructions() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 28, 9, 5) }.time
        val p = OfflineText.systemPrompt("Call me Thabo.", "Use plain words.", now)
        assertTrue(p.contains("Saturday 28 November 2026, 09:05"))
        assertTrue(p.contains("Call me Thabo."))
        assertTrue(p.contains("Use plain words."))
        // Every prompt token is read before the first word: keep it well under ~250 tokens (≈1000 chars).
        assertTrue("prompt is ${p.length} chars", p.length < 1000)
    }

    @Test fun longCustomInstructionsAreCapped() {
        val p = OfflineText.systemPrompt("x".repeat(5000), "")
        assertTrue(p.length < 1100)
    }

    @Test fun networkAndBusyErrorsFallBack() {
        assertTrue(OfflineText.isCloudUnavailable(UnknownHostException("api.openai.com")))
        assertTrue(OfflineText.isCloudUnavailable(SocketTimeoutException("read")))
        assertTrue(OfflineText.isCloudUnavailable(IOException("HTTP 529: overloaded")))
        assertTrue(OfflineText.isCloudUnavailable(RuntimeException("wrapped", UnknownHostException("x"))))
        assertTrue(OfflineText.isCloudUnavailable(IllegalStateException("429 Too Many Requests")))
    }

    @Test fun realErrorsDontFallBack() {
        assertFalse(OfflineText.isCloudUnavailable(IllegalStateException("401 invalid x-api-key")))
        assertFalse(OfflineText.isCloudUnavailable(IllegalStateException("Claude declined this request.")))
    }

    @Test fun shortQuestions() {
        assertTrue(OfflineText.isShortQuestion("what's the capital of Lesotho"))
        assertFalse(OfflineText.isShortQuestion(""))
        assertFalse(OfflineText.isShortQuestion("word ".repeat(40)))
    }

    @Test fun sizes() {
        assertEquals("2.6 GB", OfflineText.size(OfflineBrain.MODEL_BYTES))
        assertEquals("850 MB", OfflineText.size(850_000_000L))
    }

    @Test fun gpuUnlessFailedSavingOrLowMemory() {
        assertTrue(OfflineText.useGpu(2_500_000_000L, gpuFailedBefore = false, saveMemory = false))
        assertFalse(OfflineText.useGpu(2_500_000_000L, gpuFailedBefore = true, saveMemory = false))
        assertFalse(OfflineText.useGpu(2_500_000_000L, gpuFailedBefore = false, saveMemory = true))
        assertFalse(OfflineText.useGpu(1_500_000_000L, gpuFailedBefore = false, saveMemory = false))
    }

    @Test fun downloadProgressLine() {
        assertEquals(0, OfflineText.percent(0, OfflineBrain.MODEL_BYTES))
        assertEquals(50, OfflineText.percent(OfflineBrain.MODEL_BYTES / 2, OfflineBrain.MODEL_BYTES))
        assertEquals(100, OfflineText.percent(OfflineBrain.MODEL_BYTES, OfflineBrain.MODEL_BYTES))
        assertEquals(0, OfflineText.percent(5, 0))
        assertEquals("1.3 GB of 2.6 GB · 50%", OfflineText.downloadLine(OfflineBrain.MODEL_BYTES / 2, OfflineBrain.MODEL_BYTES))
    }

    @Test fun promptMentionsToolsOnlyWhenOn() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 28, 9, 5) }.time
        val off = OfflineText.systemPrompt("", "", now)
        val on = OfflineText.systemPrompt("Call me Thabo.", "Use plain words.", now, tools = true)
        assertTrue(off.contains("no phone tools"))
        assertTrue(on.contains("timers and reminders"))
        assertFalse(on.contains("no phone tools"))
        assertTrue("prompt is ${on.length} chars", on.length < 1000)
    }

    @Test fun promptMentionsTheCameraOnlyWhenItWorks() {
        assertTrue(OfflineText.systemPrompt("", "").contains("can't see the camera"))
        val p = OfflineText.systemPrompt("", "", camera = true)
        assertTrue(p.contains(OfflineText.CAMERA_LINE))
        assertFalse(p.contains("can't see the camera"))
        assertTrue(OfflineText.systemPrompt("x".repeat(400), "Use plain words.", tools = true, camera = true).length < 1500)
    }

    @Test fun oneFrameFitsIn512Pixels() {
        assertEquals(288 to 512, OfflineText.fitWithin(720, 1280))
        assertEquals(512 to 384, OfflineText.fitWithin(4000, 3000))
        assertEquals(400 to 300, OfflineText.fitWithin(400, 300))
        assertEquals(512 to 1, OfflineText.fitWithin(5000, 2))
        assertEquals(0 to 0, OfflineText.fitWithin(0, 0))
    }

    @Test fun speculativeOnlyOnGpuWhenSupported() {
        assertTrue(OfflineText.useSpeculative(modelSupports = true, gpu = true, failedBefore = false))
        assertFalse(OfflineText.useSpeculative(modelSupports = false, gpu = true, failedBefore = false))
        assertFalse(OfflineText.useSpeculative(modelSupports = true, gpu = false, failedBefore = false))
        assertFalse(OfflineText.useSpeculative(modelSupports = true, gpu = true, failedBefore = true))
    }
}
