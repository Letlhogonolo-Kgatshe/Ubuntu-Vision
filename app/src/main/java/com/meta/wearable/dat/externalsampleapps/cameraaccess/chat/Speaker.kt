package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale

/** One-off spoken messages outside a conversation (meeting recaps, errors). */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = mutableListOf<String>()

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            tts?.language = Locale.getDefault()
            if (ready) synchronized(pending) { pending.forEach { say(it) }; pending.clear() }
        }
    }

    fun say(text: String) {
        val engine = tts
        if (engine == null || !ready) { synchronized(pending) { pending += text }; return }
        engine.speak(text, TextToSpeech.QUEUE_ADD, null, "say-${System.nanoTime()}")
    }
}
