package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.VibratorManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/**
 * Small, eyes-free cues: an earcon (short tone, heard in the glasses) and a phone vibration when the
 * assistant starts, stops, or hears the wake word. Each can be turned off in Settings > Voice.
 */
object Feedback {
    enum class Cue { START, STOP, HEARD }

    private var tones: ToneGenerator? = null

    fun cue(context: Context, cue: Cue) {
        if (SettingsManager.earconsEnabled) runCatching {
            val g = tones ?: ToneGenerator(AudioManager.STREAM_MUSIC, 35).also { tones = it }
            when (cue) {
                Cue.START -> g.startTone(ToneGenerator.TONE_PROP_ACK, 150)
                Cue.STOP -> g.startTone(ToneGenerator.TONE_PROP_NACK, 150)
                Cue.HEARD -> g.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
            }
        }
        if (SettingsManager.hapticsEnabled) runCatching {
            val v = context.getSystemService(VibratorManager::class.java).defaultVibrator
            val effect = when (cue) {
                Cue.START -> VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), -1)
                Cue.STOP -> VibrationEffect.createOneShot(90, VibrationEffect.DEFAULT_AMPLITUDE)
                Cue.HEARD -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            }
            v.vibrate(effect)
        }
    }
}
