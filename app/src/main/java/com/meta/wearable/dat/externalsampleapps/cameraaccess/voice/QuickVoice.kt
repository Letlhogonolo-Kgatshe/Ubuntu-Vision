package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/**
 * The rules behind the quick voice button on the camera screen (chip "Michael · 1.2×" and its sheet).
 * Kept free of Android so it can be unit-tested.
 *
 * Owner, 28 Nov: the button offers Sarah, Adam and Michael for every AI. Gemini Live (and OpenClaw, which talks
 * through Gemini Live) only sends finished audio, so with a natural voice picked the app plays the natural voice
 * reading Gemini's live transcript instead of Gemini's own audio. The fourth tile is Gemini's own voice there, and
 * the phone's voice for Claude and OpenAI.
 */
object QuickVoice {
    /** Gemini Live and OpenClaw run through a Gemini Live session. */
    fun isGeminiLive(backend: String): Boolean =
        backend == SettingsManager.BACKEND_GEMINI_LIVE || backend == SettingsManager.BACKEND_OPENCLAW

    /**
     * True when Gemini Live should play its own voice (Puck…): the owner picked "Gemini", or the natural voice pack
     * isn't downloaded yet. Otherwise the natural voice reads Gemini's answers.
     */
    fun geminiSpeaksItself(backend: String, voiceMode: String, naturalReady: Boolean): Boolean =
        isGeminiLive(backend) && (voiceMode != SettingsManager.VOICE_NATURAL || !naturalReady)

    /** The slider stop nearest [speed] (a saved 0.8 from an older version or a profile shows on 1x). */
    fun nearestStop(speed: Float, stops: List<Float>): Int = stops.indices.minByOrNull { kotlin.math.abs(stops[it] - speed) } ?: 0

    /** 1.0 → "1×", 1.2 → "1.2×". */
    fun speedLabel(speed: Float): String =
        (if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString()) + "×"

    /** What the chip says: the natural voice (or "Phone") and the speed; Gemini's voice when Gemini speaks itself. */
    fun chipLabel(backend: String, voiceMode: String, naturalVoiceName: String, speed: Float, geminiVoice: String, naturalReady: Boolean = true): String = when {
        geminiSpeaksItself(backend, voiceMode, naturalReady) -> geminiVoice
        voiceMode == SettingsManager.VOICE_PHONE -> "Phone · ${speedLabel(speed)}"
        else -> "$naturalVoiceName · ${speedLabel(speed)}"
    }

    /**
     * The voice mode after tapping a tile. A natural voice always means natural mode (so Gemini Live uses it too);
     * the fourth tile is Gemini's own voice on Gemini Live, the phone's voice otherwise.
     */
    fun modeAfterPicking(backend: String, pickedFourth: Boolean): String = when {
        !pickedFourth -> SettingsManager.VOICE_NATURAL
        isGeminiLive(backend) -> SettingsManager.VOICE_GEMINI
        else -> SettingsManager.VOICE_PHONE
    }
}
