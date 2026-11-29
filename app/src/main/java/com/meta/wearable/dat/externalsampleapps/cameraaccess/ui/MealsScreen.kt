package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbDown
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.Meal
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealScanner
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val CarbsColor = Color(0xFFF5B83D)
val FatColor = Color(0xFF4A8CF0)
val ProteinColor = Color(0xFF3DBE6B)

/** Today's meals: totals against your goal, scan a meal or a barcode, and the list. */
@Composable
fun MealsScreen(onBack: () -> Unit, onOpenMeal: (String) -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val all by MealStore.meals.collectAsStateWithLifecycle()
    val today = remember(all) { MealStore.today() }
    var goal by remember { mutableStateOf(SettingsManager.calorieGoal) }
    var editGoal by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var barcodeMode by remember { mutableStateOf(false) }

    val captureFile = remember { File(context.cacheDir, "images").apply { mkdirs() }.let { File(it, "meal_capture.jpg") } }
    val captureUri = remember { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", captureFile) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (!ok) return@rememberLauncherForActivityResult
        val barcode = barcodeMode
        busy = if (barcode) "Reading the barcode…" else "Looking at your meal…"; error = null
        scope.launch {
            val photo = withContext(Dispatchers.IO) { loadPhoto(captureFile, 1600) }
            if (photo == null) { busy = null; error = "Couldn't open the photo. Try again."; return@launch }
            val result = if (barcode) {
                val code = MealScanner.findBarcode(photo)
                if (code == null) Result.failure(IllegalStateException("I couldn't find a barcode. Hold it flat and closer, in good light."))
                else MealScanner.fromBarcode(code)
            } else MealScanner.estimate(photo)
            busy = null
            result.fold(
                onSuccess = { m -> onOpenMeal(MealStore.add(m, if (barcode) null else photo).id) },
                onFailure = { error = it.message ?: "Something went wrong." },
            )
        }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) takePicture.launch(captureUri) else error = "Allow the camera to scan meals."
    }
    fun scan(barcode: Boolean) {
        barcodeMode = barcode
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) takePicture.launch(captureUri)
        else cameraPermission.launch(Manifest.permission.CAMERA)
    }

    val kcal = today.sumOf { it.kcal }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader("Meals", onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ScreenCard {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("%,d".format(kcal).replace(',', ' '), fontSize = 38.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "  / ${"%,d".format(goal).replace(',', ' ')} kcal", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp).weight(1f),
                    )
                    TextButton(onClick = { editGoal = true }) { Text("Goal") }
                }
                MacroBar(today.sumOf { it.carbs }, today.sumOf { it.fat }, today.sumOf { it.protein })
                MacroNumbers(today.sumOf { it.carbs }, today.sumOf { it.fat }, today.sumOf { it.protein })
            }

            MealWeekCard(all, goal)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { scan(false) }, enabled = busy == null,
                    modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(28.dp),
                ) { Text("Scan a meal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { scan(true) }, enabled = busy == null, modifier = Modifier.height(56.dp), shape = RoundedCornerShape(28.dp)) { Text("Barcode") }
            }
            busy?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { contentDescription = it }) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            Text(
                "Or say “log my lunch” while it's in view.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            if (today.isEmpty()) {
                ScreenCard {
                    Text("Nothing logged today", style = MaterialTheme.typography.titleMedium)
                    Text("Tap Scan a meal and take a photo of your plate.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                ScreenCard(padded = false) {
                    today.reversed().forEachIndexed { i, m ->
                        MealRow(m) { onOpenMeal(m.id) }
                        if (i < today.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.background)
                    }
                }
            }
            Text(
                "Estimates from a photo, not medical advice. Barcodes use Open Food Facts.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(110.dp))
        }
    }

    if (editGoal) {
        var text by remember { mutableStateOf(goal.toString()) }
        val value = text.toIntOrNull()
        val ok = value != null && value in 800..6000
        AlertDialog(
            onDismissRequest = { editGoal = false },
            title = { Text("Daily calorie goal") },
            text = {
                OutlinedTextField(
                    value = text, onValueChange = { text = it.filter(Char::isDigit).take(4) }, singleLine = true,
                    label = { Text("kcal per day") }, isError = !ok,
                    supportingText = { Text(if (ok) "Around 2 000 for most adults." else "Between 800 and 6 000.") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = { TextButton(enabled = ok, onClick = { SettingsManager.calorieGoal = value!!; goal = value; editGoal = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editGoal = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MealRow(m: Meal, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MealThumb(m, 48)
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("${m.label} · ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(m.at))}", style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("${m.kcal}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MealThumb(m: Meal, sizeDp: Int) {
    val bmp = remember(m.photo) { m.photo?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() } }
    Box(
        Modifier.size(sizeDp.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(if (m.source == "barcode") Icons.Default.QrCode2 else Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size((sizeDp / 2.2).dp))
    }
}

/** Carbs / fats / protein as one bar split by calories (4 / 9 / 4 kcal per gram). */
@Composable
fun MacroBar(carbs: Int, fat: Int, protein: Int, height: Int = 10) {
    val c = carbs * 4f; val f = fat * 9f; val p = protein * 4f
    val total = c + f + p
    Row(
        Modifier.fillMaxWidth().height(height.dp).semantics { contentDescription = "Carbs $carbs grams, fats $fat grams, protein $protein grams" },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (total <= 0f) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background, RoundedCornerShape(height.dp)))
        else {
            BarPart(c / total, CarbsColor, height); BarPart(f / total, FatColor, height); BarPart(p / total, ProteinColor, height)
        }
    }
}

@Composable
private fun RowScope.BarPart(share: Float, color: Color, height: Int) {
    if (share > 0f) Box(Modifier.weight(share).fillMaxSize().background(color, RoundedCornerShape(height.dp)))
}

@Composable
fun MacroNumbers(carbs: Int, fat: Int, protein: Int) {
    Row(Modifier.fillMaxWidth()) {
        listOf(Triple("Carbs", carbs, CarbsColor), Triple("Fats", fat, FatColor), Triple("Protein", protein, ProteinColor)).forEach { (name, g, color) ->
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(color, CircleShape))
                    Text("  $name", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("$g g", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A scanned meal: photo, Ubuntu Vision's comment, calories and macros (editable), ingredients. */
@Composable
fun MealDetailScreen(mealId: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val all by MealStore.meals.collectAsStateWithLifecycle()
    val meal = all.firstOrNull { it.id == mealId } ?: run { onBack(); return }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SubHeader(meal.name, onBack = onBack)
            Text(
                "${meal.label} · ${SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault()).format(Date(meal.at))}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 72.dp),
            )
            // Photo with Ubuntu Vision's comment
            Box(Modifier.fillMaxWidth().height(270.dp).padding(top = 12.dp), contentAlignment = Alignment.TopCenter) {
                MealThumb(meal, 230)
                if (meal.comment.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp), color = MaterialTheme.colorScheme.inverseSurface,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).fillMaxWidth(0.5f),
                    ) {
                        Text(meal.comment, color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
                    }
                }
                Box(
                    Modifier.align(Alignment.BottomStart).padding(start = 24.dp).size(48.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp)) }
            }

            Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Calories & macros", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { editing = true }) { Text("Edit") }
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${meal.kcal}", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
                        Text(" kcal", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    MacroBar(meal.carbs, meal.fat, meal.protein, height = 12)
                    MacroNumbers(meal.carbs, meal.fat, meal.protein)
                    HorizontalDivider(color = MaterialTheme.colorScheme.background)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Is this estimate right?", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        RateButton(Icons.Default.ThumbUp, "Good estimate", meal.rating == 1) { MealStore.update(meal.copy(rating = if (meal.rating == 1) 0 else 1)) }
                        RateButton(Icons.Default.ThumbDown, "Wrong estimate", meal.rating == -1) { MealStore.update(meal.copy(rating = if (meal.rating == -1) 0 else -1)); editing = true }
                    }
                }
                if (meal.ingredients.isNotEmpty()) {
                    ScreenCard {
                        Text("Ingredients", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        meal.ingredients.forEach { ing ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(ing.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text("${ing.kcal} kcal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                TextButton(onClick = { confirmDelete = true }) { Text("Delete this meal", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(80.dp))
            }
        }
        Button(
            onClick = onBack,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp).height(52.dp),
            shape = RoundedCornerShape(26.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface),
        ) { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.padding(end = 8.dp)); Text("Done", fontWeight = FontWeight.Bold) }
    }

    if (editing) EditMealDialog(meal, onDismiss = { editing = false }) { MealStore.update(it); editing = false }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this meal?") },
            text = { Text("${meal.name} (${meal.kcal} kcal) and its photo are removed from this phone.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; MealStore.delete(meal.id); onBack() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RateButton(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape)
            .clickable(onClickLabel = label, onClick = onClick).semantics { contentDescription = label + if (on) ", chosen" else "" },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun EditMealDialog(meal: Meal, onDismiss: () -> Unit, onSave: (Meal) -> Unit) {
    var name by remember { mutableStateOf(meal.name) }
    var kcal by remember { mutableStateOf(meal.kcal.toString()) }
    var carbs by remember { mutableStateOf(meal.carbs.toString()) }
    var fat by remember { mutableStateOf(meal.fat.toString()) }
    var protein by remember { mutableStateOf(meal.protein.toString()) }
    fun num(s: String, max: Int) = s.toIntOrNull()?.takeIf { it in 0..max }
    val ok = name.isNotBlank() && num(kcal, 6000) != null && num(carbs, 800) != null && num(fat, 500) != null && num(protein, 500) != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit meal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text("Name") }, singleLine = true)
                listOf(Triple("Calories (kcal)", kcal) { v: String -> kcal = v }, Triple("Carbs (g)", carbs) { v: String -> carbs = v },
                    Triple("Fats (g)", fat) { v: String -> fat = v }, Triple("Protein (g)", protein) { v: String -> protein = v }).forEach { (label, value, set) ->
                    OutlinedTextField(
                        value, { set(it.filter(Char::isDigit).take(4)) }, label = { Text(label) }, singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ok, onClick = {
                onSave(meal.copy(name = name.trim(), kcal = kcal.toInt(), carbs = carbs.toInt(), fat = fat.toInt(), protein = protein.toInt()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Reads a camera photo at most [maxPx] on its long side, turned upright from its EXIF orientation. */
private fun loadPhoto(file: File, maxPx: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
    val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    val rotation = when (android.media.ExifInterface(file.absolutePath).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (rotation == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rotation) }, true)
}.getOrNull()


/**
 * This week (owner's approved mockup, 28 Nov): a bar per day for the last seven days against the calorie goal line;
 * days over the goal in amber. Tap a bar to hear and read that day's total.
 */
@Composable
private fun MealWeekCard(all: List<com.meta.wearable.dat.externalsampleapps.cameraaccess.food.Meal>, goal: Int) {
    val days = remember(all) {
        com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealWeek.days(all, MealStore.startOfDay(System.currentTimeMillis()), { it.at }, { it.kcal })
    }
    var picked by remember(days) { mutableStateOf(days.lastIndex) }
    val avg = com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealWeek.average(days)
    val top = maxOf(goal * 1.2f, days.maxOf { it.kcal }.toFloat(), 1f)
    val dayName = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
    val longName = java.text.SimpleDateFormat("EEEE", java.util.Locale.getDefault())
    val primary = MaterialTheme.colorScheme.primary
    val soft = primary.copy(alpha = 0.45f)
    val over = Color(0xFFB45309)
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    ScreenCard {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("This week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(avg?.let { "Average ${"%,d".format(it).replace(',', ' ')} kcal a day" } ?: "Nothing logged yet",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp)) {
            // The goal line
            val goalFrac = goal / top
            Box(Modifier.fillMaxWidth().fillMaxHeight(1f - goalFrac).align(Alignment.TopStart)) {
                Box(Modifier.fillMaxWidth().height(2.dp).background(lineColor.copy(alpha = 0.6f)).align(Alignment.BottomStart))
                Text("Goal ${"%,d".format(goal).replace(',', ' ')}", style = MaterialTheme.typography.labelSmall, color = lineColor,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp))
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { i, d ->
                    val frac = (d.kcal / top).coerceIn(0.02f, 1f)
                    val color = when { i == picked -> primary; d.kcal > goal -> over; else -> soft }
                    Box(
                        Modifier.weight(1f).fillMaxHeight(frac)
                            .background(color, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                            .clickable { picked = i }
                            .semantics { contentDescription = "${longName.format(java.util.Date(d.start))}, ${d.kcal} kilocalories" },
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { d ->
                Text(if (d.isToday) "Today" else dayName.format(java.util.Date(d.start)), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1)
            }
        }
        val d = days[picked]
        Text(
            (if (d.isToday) "Today" else longName.format(java.util.Date(d.start))) + ": " +
                if (d.meals == 0) "nothing logged" else "${"%,d".format(d.kcal).replace(',', ' ')} kcal from ${d.meals} meal${if (d.meals == 1) "" else "s"}",
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
        )
    }
}
