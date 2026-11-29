package com.meta.wearable.dat.externalsampleapps.cameraaccess.faces

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.Embedding
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imageembedder.ImageEmbedder
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * On-device face recognition, ported from the iOS OpenVision app's FaceRecognitionService.
 *
 * ML Kit finds faces in the current camera frame; each face is cropped (with some padding) and
 * turned into an embedding by MediaPipe's image embedder (MobileNetV3, bundled in assets), much like
 * the iOS OpenVision app's Vision feature print. Names are matched by cosine similarity. Everything stays on
 * the phone (filesDir/known_faces.json).
 *
 * Note: this is a general image embedding, not a face-identity model, so lighting and angle matter.
 * Enrolling a person a few times ("remember this person as Sara" again) adds samples and helps.
 */
object FaceRecognition {
    private const val TAG = "FaceRecognition"
    private const val MODEL = "mobilenet_v3_small.tflite"
    private const val MAX_SAMPLES_PER_PERSON = 5

    /** Minimum cosine similarity for a match, and how much the best must beat the runner-up. */
    private const val MATCH_THRESHOLD = 0.80f
    private const val MATCH_MARGIN = 0.03f

    data class KnownFace(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val samples: List<List<Float>>,
        val lastSeen: Long = System.currentTimeMillis(),
    )

    private val _known = MutableStateFlow<List<KnownFace>>(emptyList())
    val known: StateFlow<List<KnownFace>> = _known.asStateFlow()

    /** Supplies the latest camera frame (glasses or phone). Set by the session view model. */
    @Volatile var frameProvider: (() -> Bitmap?)? = null

    private lateinit var appContext: Context
    private var embedder: ImageEmbedder? = null
    private val gson = Gson()
    private val file get() = File(appContext.filesDir, "known_faces.json")

    private val detector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setMinFaceSize(0.12f)
                .build()
        )
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        if (file.exists()) {
            runCatching { gson.fromJson<List<KnownFace>>(file.readText(), object : TypeToken<List<KnownFace>>() {}.type) }
                .getOrNull()?.let { _known.value = it }
        }
    }

    private fun embedder(): ImageEmbedder = embedder ?: ImageEmbedder.createFromOptions(
        appContext,
        ImageEmbedder.ImageEmbedderOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL).build())
            .setRunningMode(RunningMode.IMAGE)
            .setL2Normalize(true)
            .build(),
    ).also { embedder = it }

    // ---------------- actions ----------------

    suspend fun remember(name: String): String = withContext(Dispatchers.Default) {
        val clean = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.cleanName(name).replaceFirstChar { it.titlecase(Locale.getDefault()) }
        if (clean.isEmpty()) return@withContext "What name should I save them under?"
        com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.nameProblem(clean)?.let { return@withContext "$it Ask what name to save them under." }
        val frame = frameProvider?.invoke() ?: return@withContext "I can't see anything right now. Start the camera and try again."
        val faces = faceEmbeddings(frame)
        when {
            faces.isEmpty() -> return@withContext "I don't see a face clearly. Have them look toward you and try again."
            faces.size > 1 -> return@withContext "I see ${faces.size} faces. Make sure only the person you mean is in view."
        }
        val vector = faces.first()
        val list = _known.value.toMutableList()
        val i = list.indexOfFirst { it.name.equals(clean, ignoreCase = true) }
        if (i >= 0) {
            val samples = (list[i].samples + listOf(vector)).takeLast(MAX_SAMPLES_PER_PERSON)
            list[i] = list[i].copy(samples = samples, lastSeen = System.currentTimeMillis())
        } else {
            list += KnownFace(name = clean, samples = listOf(vector))
        }
        save(list)
        val n = list.first { it.name.equals(clean, ignoreCase = true) }.samples.size
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Privacy.notice(appContext, "Face saved on this phone: $clean. Only add people who agreed; forget them in Settings.")
        if (n == 1) "Got it, I'll remember $clean." else "Got it, I've added another look at $clean ($n so far)."
    }

    suspend fun identify(): String = withContext(Dispatchers.Default) {
        if (_known.value.isEmpty()) return@withContext "I don't know anyone yet. Say \"remember this person as …\" to teach me a face."
        val frame = frameProvider?.invoke() ?: return@withContext "I can't see anything right now. Start the camera and try again."
        val faces = faceEmbeddings(frame)
        if (faces.isEmpty()) return@withContext "I don't see anyone right now."
        val names = faces.mapNotNull { bestMatch(it) }.distinct()
        if (names.isNotEmpty()) {
            save(_known.value.map { if (it.name in names) it.copy(lastSeen = System.currentTimeMillis()) else it })
        }
        when (names.size) {
            0 -> if (faces.size == 1) "I see a face, but I don't recognise them." else "I see ${faces.size} people, but I don't recognise them."
            1 -> "That's ${names[0]}."
            else -> "I recognise ${names.joinToString(", ")}."
        }
    }

    fun forget(name: String): String {
        val target = name.trim()
        val before = _known.value
        val after = before.filterNot { it.name.equals(target, ignoreCase = true) }
        save(after)
        return if (after.size < before.size) "Okay, I've forgotten $target." else "I don't have anyone named $target."
    }

    fun forgetId(id: String) = save(_known.value.filterNot { it.id == id })

    fun list(): String {
        val names = _known.value.map { it.name }
        return when (names.size) {
            0 -> "I don't know anyone yet."
            1 -> "I know ${names[0]}."
            else -> "I know ${names.size} people: ${names.joinToString(", ")}."
        }
    }

    // ---------------- vision ----------------

    /** Embeddings for up to 5 faces in [frame], largest first. */
    private fun faceEmbeddings(frame: Bitmap): List<List<Float>> {
        val bitmap = if (frame.config == Bitmap.Config.ARGB_8888) frame else frame.copy(Bitmap.Config.ARGB_8888, false)
        val faces = try {
            Tasks.await(detector.process(InputImage.fromBitmap(bitmap, 0)), 10, TimeUnit.SECONDS)
        } catch (e: Exception) {
            Log.e(TAG, "Face detection failed: ${e.message}"); return emptyList()
        }
        return faces.sortedByDescending { it.boundingBox.width() * it.boundingBox.height() }.take(5).mapNotNull { face ->
            val crop = cropFace(bitmap, face.boundingBox) ?: return@mapNotNull null
            try {
                val result = embedder().embed(BitmapImageBuilder(crop).build())
                result.embeddingResult().embeddings().firstOrNull()?.floatEmbedding()?.toList()
            } catch (e: Exception) {
                Log.e(TAG, "Embedding failed: ${e.message}"); null
            }
        }
    }

    private fun cropFace(bitmap: Bitmap, box: Rect): Bitmap? {
        val pad = (0.15f * maxOf(box.width(), box.height())).toInt()
        val left = (box.left - pad).coerceAtLeast(0)
        val top = (box.top - pad).coerceAtLeast(0)
        val right = (box.right + pad).coerceAtMost(bitmap.width)
        val bottom = (box.bottom + pad).coerceAtMost(bitmap.height)
        if (right - left < 24 || bottom - top < 24) return null
        val crop = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
        return Bitmap.createScaledBitmap(crop, 224, 224, true)
    }

    private fun bestMatch(query: List<Float>): String? {
        val scored = _known.value.map { person -> person.name to person.samples.maxOf { cosine(query, it) } }
            .sortedByDescending { it.second }
        // Scores only: names of the people in the photo stay out of the log.
        Log.d(TAG, "similarity scores: " + scored.joinToString { (_, s) -> "%.3f".format(s) })
        val best = scored.firstOrNull() ?: return null
        val runnerUp = scored.getOrNull(1)?.second ?: 0f
        return if (best.second >= MATCH_THRESHOLD && best.second - runnerUp >= MATCH_MARGIN) best.first else null
    }

    private fun cosine(a: List<Float>, b: List<Float>): Float {
        if (a.size != b.size) return 0f
        var dot = 0f; var na = 0f; var nb = 0f
        for (i in a.indices) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i] }
        return if (na == 0f || nb == 0f) 0f else dot / (kotlin.math.sqrt(na) * kotlin.math.sqrt(nb))
    }

    private fun save(list: List<KnownFace>) {
        _known.value = list
        runCatching { file.writeText(gson.toJson(list)) }
    }
}

/** "Remember this person as Sara", "Who is this?", "Forget Sara", "Who do you know?" */
object FacesTool : NativeTool {
    override val name = "faces"
    override val description = "On-device face recognition using the camera. Actions: 'remember' (needs name: enrol the person in view; ONLY when the user says the person agreed), 'identify' (who is in view), 'forget' (needs name), 'list' (everyone known). Faces stay on the phone."
    override val parameters = NativeTools.schema(
        listOf("action"),
        "action" to ("string" to "remember, identify, forget, or list"),
        "name" to ("string" to "The person's name (for remember / forget)"),
    )

    override suspend fun execute(args: JSONObject): String = when (args.optString("action", "identify").lowercase()) {
        "remember", "enroll", "enrol", "save" -> FaceRecognition.remember(args.optString("name"))
        "forget", "delete", "remove" -> FaceRecognition.forget(args.optString("name"))
        "list", "known" -> FaceRecognition.list()
        else -> FaceRecognition.identify()
    }
}
