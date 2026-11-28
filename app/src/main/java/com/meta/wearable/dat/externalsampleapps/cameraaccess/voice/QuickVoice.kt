package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/**
 * The rules behind the quick voice button on the camera screen (chip "Michael · 1.2×" and its sheet).
 * Kept free of Android so it can be unit-tested.
 */
object QuickVoice {
    /** Gemini Live (and OpenClaw, which talks through Gemini Live) speaks in Gemini's own voices (Puck…). */
    fun usesGeminiVoices(backend: String): Boolean =
        backend != SettingsManager.BACKEND_OPENAI && backend != SettingsManager.BACKEND_CLAUDE

    /** 1.0 → "1×", 1.2 → "1.2×". */
    fun speedLabel(speed: Float): String =
        (if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString()) + "×"

    /** What the chip says: the Gemini voice for Gemini Live, else the natural voice (or "Phone") and the speed. */
    fun chipLabel(backend: String, voiceMode: String, naturalVoiceName: String, speed: Float, geminiVoice: String): String = when {
        usesGeminiVoices(backend) -> geminiVoice
        voiceMode == SettingsManager.VOICE_PHONE -> "Phone · ${speedLabel(speed)}"
        else -> "$naturalVoiceName · ${speedLabel(speed)}"
    }

    /**
     * The voice mode after tapping a tile: "Phone" picks the phone's voice; a natural voice switches away from the
     * phone's voice but leaves the Gemini setting alone (Claude and OpenAI already reply in the natural voice then).
     */
    fun modeAfterPicking(current: String, pickedPhone: Boolean): String = when {
        pickedPhone -> SettingsManager.VOICE_PHONE
        current == SettingsManager.VOICE_PHONE -> SettingsManager.VOICE_NATURAL
        else -> current
    }
}
