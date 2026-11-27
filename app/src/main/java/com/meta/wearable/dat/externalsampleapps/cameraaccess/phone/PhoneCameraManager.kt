package com.meta.wearable.dat.externalsampleapps.cameraaccess.phone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * The phone's back camera, three ways at once:
 * - **Preview**: the camera's full live picture on screen (when a [Preview.SurfaceProvider] is given)
 * - **Analysis**: ~1280×960 frames, converted once from RGBA (no JPEG round-trip), 4 a second, for the AI
 *   and on-phone features ([onFrameCaptured])
 * - **Stills**: full-resolution photos ([takeStill]) for reading pages, Look and do and the Photo button
 */
class PhoneCameraManager(private val context: Context) {
    companion object {
        private const val TAG = "PhoneCameraManager"
        /**
         * Analysis frames we keep: 4 a second (was 10). The AI gets at most 1 a second and on-phone features look at
         * the latest one, so more only burns battery and heat. Resolution stays at 1280×960 so text in frames stays readable.
         */
        private const val FRAME_INTERVAL_MS = 250L
        /** Stills are scaled to at most this long side: plenty for text, without 12 MP bitmaps in memory. */
        private const val STILL_MAX_PX = 2048
    }

    var onFrameCaptured: ((Bitmap) -> Unit)? = null

    private var cameraProvider: ProcessCameraProvider? = null
    @Volatile private var imageCapture: ImageCapture? = null
    private val executor = Executors.newSingleThreadExecutor()
    private var lastFrameAt = 0L

    fun start(lifecycleOwner: LifecycleOwner, previewSurface: Preview.SurfaceProvider? = null) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(Size(1280, 960), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
                            )
                            .build(),
                    )
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { proxy ->
                    val now = System.currentTimeMillis()
                    if (now - lastFrameAt >= FRAME_INTERVAL_MS) {
                        lastFrameAt = now
                        toUprightBitmap(proxy)?.let { onFrameCaptured?.invoke(it) }
                    }
                    proxy.close()
                }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val preview = previewSurface?.let { Preview.Builder().build().also { p -> p.surfaceProvider = it } }
                val withoutStills = listOfNotNull(preview, analysis)
                provider.unbindAll()
                imageCapture = try {
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, *(withoutStills + capture).toTypedArray())
                    capture
                } catch (e: IllegalArgumentException) {
                    // Some phones can't run three use cases together: drop stills (the newest frame is used instead).
                    Log.w(TAG, "Preview + analysis + stills not supported together: ${e.message}")
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, *withoutStills.toTypedArray())
                    null
                }
                Log.d(TAG, "Phone camera started (preview=${preview != null}, stills=${imageCapture != null})")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start camera: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    /** A full-resolution photo, upright and at most [STILL_MAX_PX] on its long side; null if stills aren't available. */
    suspend fun takeStill(): Bitmap? {
        val capture = imageCapture ?: return null
        return suspendCancellableCoroutine { cont ->
            capture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = toUprightBitmap(image, STILL_MAX_PX)
                    image.close()
                    if (cont.isActive) cont.resume(bitmap)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.w(TAG, "Still capture failed: ${exception.message}")
                    if (cont.isActive) cont.resume(null)
                }
            })
        }
    }

    fun stop() {
        cameraProvider?.unbindAll()
        cameraProvider = null
        imageCapture = null
        Log.d(TAG, "Phone camera stopped")
    }

    /** CameraX's own conversion (handles row stride, RGBA and JPEG stills), then turned upright and optionally shrunk. */
    private fun toUprightBitmap(proxy: ImageProxy, maxPx: Int = 0): Bitmap? = try {
        val raw = proxy.toBitmap()
        val rotation = proxy.imageInfo.rotationDegrees
        val longSide = maxOf(raw.width, raw.height)
        val scale = if (maxPx in 1 until longSide) maxPx.toFloat() / longSide else 1f
        if (rotation == 0 && scale == 1f) {
            raw
        } else {
            val m = Matrix().apply {
                if (scale != 1f) postScale(scale, scale)
                if (rotation != 0) postRotate(rotation.toFloat())
            }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also { if (it !== raw) raw.recycle() }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to convert image: ${e.message}")
        null
    }
}
