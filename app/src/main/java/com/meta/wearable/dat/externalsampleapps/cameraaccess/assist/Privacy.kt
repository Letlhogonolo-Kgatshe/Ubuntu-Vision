package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Visible consent and privacy helpers: blurred faces in shared photos, notices, the SOS audio clip. */
object Privacy {
    private val detector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE).setMinFaceSize(0.05f).build(),
        )
    }

    /**
     * A copy of [photo] with every face pixelated, so bystanders aren't identifiable when it's shared.
     * Runs on the phone (ML Kit); call off the main thread. Returns the photo unchanged if no face is found.
     */
    fun blurFaces(photo: Bitmap): Bitmap {
        val faces = runCatching { Tasks.await(detector.process(InputImage.fromBitmap(photo, 0)), 10, TimeUnit.SECONDS) }.getOrNull()
        if (faces.isNullOrEmpty()) return photo
        val out = photo.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint().apply { isFilterBitmap = false }
        faces.forEach { f ->
            // A little margin around the face box, clamped to the photo.
            val b = f.boundingBox
            val m = b.width() / 5
            val r = Rect((b.left - m).coerceAtLeast(0), (b.top - m).coerceAtLeast(0), (b.right + m).coerceAtMost(out.width), (b.bottom + m).coerceAtMost(out.height))
            if (r.width() < 4 || r.height() < 4) return@forEach
            val block = maxOf(8, r.width() / 10)
            val small = Bitmap.createScaledBitmap(Bitmap.createBitmap(out, r.left, r.top, r.width(), r.height()), maxOf(1, r.width() / block), maxOf(1, r.height() / block), false)
            canvas.drawBitmap(Bitmap.createScaledBitmap(small, r.width(), r.height(), false), null, r, paint)
        }
        return out
    }

    /** A short on-screen note (from any thread). */
    fun notice(context: Context, text: String) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(context.applicationContext, text, Toast.LENGTH_LONG).show() }
    }

    /**
     * Records [seconds] of audio to the phone during an SOS (sos/ in the app's private storage), so there's a
     * record of what happened. Silently skipped if the microphone is busy or not allowed.
     */
    fun recordSosClip(context: Context, seconds: Int = 60) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        runCatching {
            val dir = File(context.filesDir, "sos").apply { mkdirs() }
            val file = File(dir, "sos_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".m4a")
            val rec = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            Handler(Looper.getMainLooper()).postDelayed({ runCatching { rec.stop() }; rec.release() }, seconds * 1000L)
        }
    }
}
