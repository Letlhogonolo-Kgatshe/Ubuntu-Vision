package com.meta.wearable.dat.externalsampleapps.cameraaccess.food

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.CameraFrame
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/** One logged meal. Calories and macros are estimates (from a photo, a description or a barcode). */
data class Meal(
    val id: String = UUID.randomUUID().toString(),
    val at: Long = System.currentTimeMillis(),
    val name: String,
    val kcal: Int,
    val carbs: Int,
    val fat: Int,
    val protein: Int,
    val ingredients: List<Ingredient> = emptyList(),
    val photo: String? = null,
    val source: String = "photo",
    val comment: String = "",
    /** 1 = the user said the estimate was right, -1 = wrong, 0 = not rated. */
    val rating: Int = 0,
) {
    data class Ingredient(val name: String, val kcal: Int)

    /** Breakfast / Lunch / Dinner / Snack from the time it was eaten. */
    val label: String
        get() = when (Calendar.getInstance().apply { timeInMillis = at }.get(Calendar.HOUR_OF_DAY)) {
            in 5..10 -> "Breakfast"; in 11..14 -> "Lunch"; in 17..21 -> "Dinner"; else -> "Snack"
        }
}

/** Meals kept on this phone (meals.json, photos in meals/). */
object MealStore {
    private const val TAG = "MealStore"
    private val gson = Gson()
    private lateinit var file: File
    private lateinit var photos: File
    private val _meals = MutableStateFlow<List<Meal>>(emptyList())
    val meals: StateFlow<List<Meal>> = _meals.asStateFlow()

    fun init(context: Context) {
        file = File(context.filesDir, "meals.json")
        photos = File(context.filesDir, "meals").apply { mkdirs() }
        _meals.value = runCatching {
            if (file.exists()) gson.fromJson<List<Meal>>(file.readText(), object : TypeToken<List<Meal>>() {}.type) ?: emptyList()
            else emptyList()
        }.getOrElse { Log.w(TAG, "Couldn't read meals: ${it.message}"); emptyList() }
    }

    fun add(meal: Meal, photo: Bitmap? = null): Meal {
        val saved = if (photo != null) meal.copy(photo = savePhoto(meal.id, photo)) else meal
        _meals.value = (_meals.value + saved).sortedBy { it.at }
        save()
        return saved
    }

    fun update(meal: Meal) {
        _meals.value = _meals.value.map { if (it.id == meal.id) meal else it }
        save()
    }

    fun delete(id: String) {
        _meals.value.firstOrNull { it.id == id }?.photo?.let { File(it).delete() }
        _meals.value = _meals.value.filterNot { it.id == id }
        save()
    }

    fun onDay(dayStart: Long): List<Meal> = _meals.value.filter { it.at in dayStart until dayStart + 86_400_000L }

    fun today(): List<Meal> = onDay(startOfDay(System.currentTimeMillis()))

    fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun savePhoto(id: String, bitmap: Bitmap): String? = runCatching {
        val max = 768f
        val s = minOf(1f, max / maxOf(bitmap.width, bitmap.height))
        val small = if (s < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * s).toInt(), (bitmap.height * s).toInt(), true) else bitmap
        val f = File(photos, "$id.jpg")
        FileOutputStream(f).use { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        f.absolutePath
    }.getOrNull()

    private fun save() {
        runCatching { file.writeText(gson.toJson(_meals.value)) }.onFailure { Log.w(TAG, "Couldn't save meals: ${it.message}") }
    }
}

/** Turns a photo, a description or a barcode into a [Meal] estimate. */
object MealScanner {
    private const val SYSTEM = "You estimate the food in a meal for a calorie diary. Be realistic about portion sizes you can see. " +
        "Use common South African foods and names where they fit (pap, chakalaka, boerewors, vetkoek, bunny chow, samp and beans, biltong). " +
        "Never invent food that isn't visible or described."
    private val PROMPT = """Reply with ONLY JSON:
{"food": true,
 "name": "short meal name",
 "kcal": 0, "carbs_g": 0, "fat_g": 0, "protein_g": 0,
 "ingredients": [{"name": "item and amount, e.g. Maize pap, 1 cup", "kcal": 0}],
 "comment": "one short friendly sentence about the meal"}
Use "food": false (and zeros) if there's no food or drink in view."""

    /** From a photo (or [description] when there's no photo). Null with a reason when it can't. */
    suspend fun estimate(photo: Bitmap?, description: String? = null): Result<Meal> = runCatching {
        if (!OnlineText.isAvailable) error("Scanning meals needs your online AI key (Gemini, OpenAI or Claude).")
        val ask = if (description.isNullOrBlank()) PROMPT else "The user ate: ${description.take(300)}\n$PROMPT"
        val (reply, _) = OnlineText.complete(SYSTEM, ask, json = true, image = photo, imageMaxPx = 1024)
        val s = reply.indexOf('{'); val e = reply.lastIndexOf('}')
        if (s !in 0 until e) error("I couldn't read that meal. Try again with the whole plate in view.")
        val o = JSONObject(reply.substring(s, e + 1))
        if (!o.optBoolean("food", true)) error("I don't see any food. Point the camera at the plate.")
        fun n(key: String, max: Int) = o.optDouble(key, 0.0).toInt().coerceIn(0, max)
        val ingredients = o.optJSONArray("ingredients")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { Meal.Ingredient(it.optString("name").take(60), it.optDouble("kcal", 0.0).toInt().coerceIn(0, 5000)) }
            }.filter { it.name.isNotBlank() }.take(12)
        } ?: emptyList()
        Meal(
            name = o.optString("name").trim().take(60).ifBlank { "Meal" },
            kcal = n("kcal", 6000), carbs = n("carbs_g", 800), fat = n("fat_g", 500), protein = n("protein_g", 500),
            ingredients = ingredients,
            source = if (photo != null) "photo" else "description",
            comment = o.optString("comment").take(120),
        )
    }

    /** The first product barcode in a photo (EAN / UPC), read on the phone with ML Kit. */
    suspend fun findBarcode(photo: Bitmap): String? = suspendCancellableCoroutine { cont ->
        val scanner = BarcodeScanning.getClient()
        scanner.process(InputImage.fromBitmap(photo, 0))
            .addOnSuccessListener { codes ->
                val code = codes.firstOrNull {
                    it.format in setOf(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                }?.rawValue
                if (cont.isActive) cont.resume(code)
            }
            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            .addOnCompleteListener { scanner.close() }
    }

    private val http by lazy { com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build() }

    /**
     * A packaged product from Open Food Facts (free, ODbL; https://world.openfoodfacts.org). Uses the serving
     * size when the label gives one, otherwise 100 g.
     */
    suspend fun fromBarcode(code: String): Result<Meal> = withContext(Dispatchers.IO) {
        runCatching {
            require(code.all { it.isDigit() } && code.length in 8..14) { "That barcode doesn't look right." }
            val req = Request.Builder()
                .url("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=product_name,brands,nutriments,serving_size")
                .header("User-Agent", "UbuntuVision-Android/0.11 (open-source assistant)")
                .build()
            val body = http.newCall(req).execute().use { r ->
                if (!r.isSuccessful) error("Open Food Facts didn't answer (${r.code}).")
                r.body?.string().orEmpty()
            }
            val root = JSONObject(body)
            val p = root.optJSONObject("product")
            if (root.optInt("status") != 1 || p == null) error("This product isn't in Open Food Facts yet. Try a photo of the food instead.")
            val nut = p.optJSONObject("nutriments") ?: JSONObject()
            val perServing = nut.has("energy-kcal_serving")
            fun v(key: String) = nut.optDouble(if (perServing) "${key}_serving" else "${key}_100g", 0.0).toInt().coerceAtLeast(0)
            val name = listOf(p.optString("brands").substringBefore(','), p.optString("product_name")).filter { it.isNotBlank() }.joinToString(" ").take(60)
            Meal(
                name = name.ifBlank { "Product $code" },
                kcal = v("energy-kcal"), carbs = v("carbohydrates"), fat = v("fat"), protein = v("proteins"),
                ingredients = listOf(Meal.Ingredient(if (perServing) "1 serving (${p.optString("serving_size")})" else "100 g", v("energy-kcal"))),
                source = "barcode",
                comment = "From Open Food Facts, " + (if (perServing) "per serving." else "per 100 g: edit if you had more or less."),
            )
        }
    }
}

/** "Log my lunch" / "I had two vetkoek": estimates the meal and adds it to today's diary. */
object LogMealTool : NativeTool {
    override val name = "log_meal"
    override val description = "Log a meal or snack in the user's food diary with estimated calories, carbs, fat and protein. " +
        "Use when they say things like 'log my lunch', 'track this meal', 'how many calories is this' or 'I had two slices of toast'. " +
        "Without a description it uses what the camera sees."
    override val parameters = NativeTools.schema(
        emptyList(),
        "description" to ("string" to "What they ate, if they said it (e.g. 'two vetkoek with mince'). Leave empty to use the camera."),
    )

    override suspend fun execute(args: JSONObject): String {
        val description = args.optString("description").trim().ifBlank { null }
        val photo = if (description == null) CameraFrame.best()
            ?: return "I can't see anything right now. Point the camera at the food, or tell me what you ate." else null
        return MealScanner.estimate(photo, description).fold(
            onSuccess = { m ->
                MealStore.add(m, photo)
                val total = MealStore.today().sumOf { it.kcal }
                "Logged ${m.name}: about ${m.kcal} kcal (${m.carbs} g carbs, ${m.fat} g fat, ${m.protein} g protein). Today so far: $total kcal."
            },
            onFailure = { it.message ?: "I couldn't log that meal." },
        )
    }
}
