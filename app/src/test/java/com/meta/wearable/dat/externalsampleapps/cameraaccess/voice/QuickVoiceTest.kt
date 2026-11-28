package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickVoiceTest {
    private val live = SettingsManager.BACKEND_GEMINI_LIVE

    @Test fun speedLabels() {
        assertEquals("1×", QuickVoice.speedLabel(1.0f))
        assertEquals("1.2×", QuickVoice.speedLabel(1.2f))
        assertEquals("0.8×", QuickVoice.speedLabel(0.8f))
    }

    @Test fun geminiLiveUsesTheNaturalVoiceWhenPickedAndDownloaded() {
        assertFalse(QuickVoice.geminiSpeaksItself(live, SettingsManager.VOICE_NATURAL, naturalReady = true))
        assertFalse(QuickVoice.geminiSpeaksItself(SettingsManager.BACKEND_OPENCLAW, SettingsManager.VOICE_NATURAL, naturalReady = true))
        assertEquals("Michael · 1.2×", QuickVoice.chipLabel(live, SettingsManager.VOICE_NATURAL, "Michael", 1.2f, "Puck"))
    }

    @Test fun geminiLiveFallsBackToItsOwnVoice() {
        // Picked "Gemini", or the pack isn't there yet.
        assertTrue(QuickVoice.geminiSpeaksItself(live, SettingsManager.VOICE_GEMINI, naturalReady = true))
        assertTrue(QuickVoice.geminiSpeaksItself(live, SettingsManager.VOICE_NATURAL, naturalReady = false))
        assertEquals("Puck", QuickVoice.chipLabel(live, SettingsManager.VOICE_GEMINI, "Michael", 1.2f, "Puck"))
        assertEquals("Puck", QuickVoice.chipLabel(live, SettingsManager.VOICE_NATURAL, "Michael", 1.2f, "Puck", naturalReady = false))
    }

    @Test fun chatBackendsNeverUseGeminiVoices() {
        assertFalse(QuickVoice.geminiSpeaksItself(SettingsManager.BACKEND_CLAUDE, SettingsManager.VOICE_GEMINI, naturalReady = false))
        assertEquals("Michael · 1.2×", QuickVoice.chipLabel(SettingsManager.BACKEND_CLAUDE, SettingsManager.VOICE_NATURAL, "Michael", 1.2f, "Puck"))
        assertEquals("Sarah · 1×", QuickVoice.chipLabel(SettingsManager.BACKEND_OPENAI, SettingsManager.VOICE_GEMINI, "Sarah", 1.0f, "Puck"))
        assertEquals("Phone · 1.4×", QuickVoice.chipLabel(SettingsManager.BACKEND_CLAUDE, SettingsManager.VOICE_PHONE, "Sarah", 1.4f, "Puck"))
    }

    @Test fun pickingATile() {
        assertEquals(SettingsManager.VOICE_NATURAL, QuickVoice.modeAfterPicking(live, pickedFourth = false))
        assertEquals(SettingsManager.VOICE_NATURAL, QuickVoice.modeAfterPicking(SettingsManager.BACKEND_CLAUDE, pickedFourth = false))
        assertEquals(SettingsManager.VOICE_GEMINI, QuickVoice.modeAfterPicking(live, pickedFourth = true))
        assertEquals(SettingsManager.VOICE_PHONE, QuickVoice.modeAfterPicking(SettingsManager.BACKEND_OPENAI, pickedFourth = true))
    }
}
