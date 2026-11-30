package com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import java.io.ByteArrayOutputStream

class AudioManager {
    companion object {
        private const val TAG = "AudioManager"
        private const val MIN_SEND_BYTES = 3200 // 100ms at 16kHz mono Int16 = 1600 frames * 2 bytes
    }

    var onAudioCaptured: ((ByteArray) -> Unit)? = null

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var captureThread: Thread? = null
    @Volatile
    private var isCapturing = false
    private val accumulatedData = ByteArrayOutputStream()
    private val accumulateLock = Any()

    // Playback on its own thread (count-to-100 test, 1 Dec): writing to the speaker on the WebSocket's thread blocked it
    // for as long as the audio took to play, so on a long answer the keep-alive pong sat unread behind seconds of audio
    // and OkHttp dropped the connection ("sent ping but didn't receive pong"); the tiny buffer also made the voice stutter.
    private val playQueue = java.util.concurrent.LinkedBlockingQueue<ByteArray>()
    private var playThread: Thread? = null
    @Volatile private var framesWritten = 0L

    /** The phone still has Gemini audio to play: queued, or in the speaker buffer and not heard yet. */
    val isPlayingBack: Boolean
        get() {
            if (playQueue.isNotEmpty()) return true
            val t = audioTrack ?: return false
            return framesWritten - t.playbackHeadPosition.toLong() > GeminiConfig.OUTPUT_AUDIO_SAMPLE_RATE / 20
        }

    @SuppressLint("MissingPermission")
    fun startCapture() {
        if (isCapturing) return

        val bufferSize = AudioRecord.getMinBufferSize(
            GeminiConfig.INPUT_AUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            GeminiConfig.INPUT_AUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(GeminiConfig.OUTPUT_AUDIO_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(
                // Half a second of audio, so a network hiccup doesn't become a gap in the voice.
                maxOf(
                    AudioTrack.getMinBufferSize(
                        GeminiConfig.OUTPUT_AUDIO_SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ) * 2,
                    GeminiConfig.OUTPUT_AUDIO_SAMPLE_RATE, // 0.5 s of 16-bit mono
                )
            )
            .build()

        audioRecord?.startRecording()
        audioTrack?.play()
        isCapturing = true
        playQueue.clear()
        framesWritten = 0
        playThread = Thread({
            while (isCapturing) {
                val data = playQueue.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue
                val n = audioTrack?.write(data, 0, data.size) ?: continue
                if (n > 0) framesWritten += n / 2
            }
        }, "audio-playback").also { it.start() }

        synchronized(accumulateLock) {
            accumulatedData.reset()
        }

        captureThread = Thread({
            val buffer = ByteArray(bufferSize)
            var tapCount = 0
            while (isCapturing) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: break
                if (read > 0) {
                    tapCount++
                    synchronized(accumulateLock) {
                        accumulatedData.write(buffer, 0, read)
                        if (accumulatedData.size() >= MIN_SEND_BYTES) {
                            val chunk = accumulatedData.toByteArray()
                            accumulatedData.reset()
                            if (tapCount <= 3) {
                                Log.d(TAG, "Sending chunk: ${chunk.size} bytes (~${chunk.size / 32}ms)")
                            }
                            onAudioCaptured?.invoke(chunk)
                        }
                    }
                }
            }
        }, "audio-capture").also { it.start() }

        Log.d(TAG, "Audio capture started (16kHz mono PCM16)")
    }

    /** Queues Gemini audio for the playback thread; returns at once (never blocks the WebSocket). */
    fun playAudio(data: ByteArray) {
        if (!isCapturing || data.isEmpty()) return
        playQueue.offer(data)
    }

    fun stopPlayback() {
        playQueue.clear()
        audioTrack?.pause()
        audioTrack?.flush()
        framesWritten = 0
        audioTrack?.play()
    }

    fun stopCapture() {
        if (!isCapturing) return
        isCapturing = false

        captureThread?.join(1000)
        captureThread = null
        playQueue.clear()
        audioTrack?.pause()
        audioTrack?.flush()
        playThread?.join(1000)
        playThread = null

        // Flush remaining accumulated audio
        synchronized(accumulateLock) {
            if (accumulatedData.size() > 0) {
                val chunk = accumulatedData.toByteArray()
                accumulatedData.reset()
                onAudioCaptured?.invoke(chunk)
            }
        }

        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null

        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null

        Log.d(TAG, "Audio capture stopped")
    }
}
