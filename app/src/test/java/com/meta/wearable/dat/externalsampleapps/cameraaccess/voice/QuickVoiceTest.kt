package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickVoiceTest {
    @Test fun speedLabels() {
        assertEquals("1×", QuickVoice.speedLabel(1.0f))
        assertEquals("1.2×", QuickVoice.speedLabel(1.2f))
        assertEquals("0.8×", QuickVoice.speedLabel(0.8f))
    }

    @Test fun geminiLiveShowsItsOwnVoice() {
        assertTrue(QuickVoice.usesGeminiVoices(SettingsManager.BACKEND_GEMINI_LIVE))
        assertTrue(QuickVoice.usesGeminiVoices(SettingsManager.BACKEND_OPENCLAW))
        assertFalse(QuickVoice.usesGeminiVoices(SettingsManager.BACKEND_CLAUDE))
        assertFalse(QuickVoice.usesGeminiVoices(SettingsManager.BACKEND_OPENAI))
        assertEquals("Puck", QuickVoice.chipLabel(SettingsManager.BACKEND_GEMINI_LIVE, SettingsManager.VOICE_NATURAL, "Michael", 1.2f, "Puck"))
    }

    @Test fun chatBackendsShowNaturalOrPhoneWithSpeed() {
        assertEquals("Michael · 1.2×", QuickVoice.chipLabel(SettingsManager.BACKEND_CLAUDE, SettingsManager.VOICE_NATURAL, "Michael", 1.2f, "Puck"))
        // "Gemini" voice mode: Claude still replies in the natural voice.
        assertEquals("Sarah · 1×", QuickVoice.chipLabel(SettingsManager.BACKEND_OPENAI, SettingsManager.VOICE_GEMINI, "Sarah", 1.0f, "Puck"))
        assertEquals("Phone · 1.4×", QuickVoice.chipLabel(SettingsManager.BACKEND_CLAUDE, SettingsManager.VOICE_PHONE, "Sarah", 1.4f, "Puck"))
    }

    @Test fun pickingATile() {
        assertEquals(SettingsManager.VOICE_PHONE, QuickVoice.modeAfterPicking(SettingsManager.VOICE_NATURAL, pickedPhone = true))
        assertEquals(SettingsManager.VOICE_NATURAL, QuickVoice.modeAfterPicking(SettingsManager.VOICE_PHONE, pickedPhone = false))
        assertEquals(SettingsManager.VOICE_GEMINI, QuickVoice.modeAfterPicking(SettingsManager.VOICE_GEMINI, pickedPhone = false))
    }
}
