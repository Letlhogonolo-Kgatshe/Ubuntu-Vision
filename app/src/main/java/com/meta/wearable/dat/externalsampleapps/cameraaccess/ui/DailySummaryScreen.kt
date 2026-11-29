package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.DailySummary
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/** Settings → Phone tools & alerts → Daily summary: what "give me a summary of the day" includes, in order (mockup 7/03). */
@Composable
fun DailySummaryScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var items by remember { mutableStateOf(DailySummary.decode(SettingsManager.dailySummaryItems)) }
    fun update(new: List<DailySummary.Item>) { items = new; SettingsManager.dailySummaryItems = DailySummary.encode(new) }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    var newText by remember { mutableStateOf("") }
    val customCount = items.count { it.isCustom }
    val full = customCount >= DailySummary.MAX_CUSTOM
    fun addNew() {
        val before = items
        update(DailySummary.add(items, newText))
        if (items != before) newText = ""
    }

    Column(Modifier.fillMaxSize()) {
        SubHeader("Daily summary", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "What \"give me a summary of the day\" includes, in this order. Hold a row's handle to reorder.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (items.any { it.on && it.part == DailySummary.Part.WEATHER }) WeatherLocationRow()
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))) {
                items.forEachIndexed { index, item ->
                    key(item.id) {
                        if (index > 0) HorizontalDivider()
                        val dragging = draggingId == item.id
                        val title = item.part?.title ?: item.text
                        Row(
                            Modifier.fillMaxWidth()
                                .onSizeChanged { heights[item.id] = it.height }
                                .zIndex(if (dragging) 1f else 0f)
                                .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                                .background(
                                    if (dragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(if (dragging) 12.dp else 0.dp),
                                )
                                .heightIn(min = 64.dp)
                                .semantics {
                                    customActions = listOfNotNull(
                                        if (index > 0) CustomAccessibilityAction("Move up") { update(DailySummary.move(items, index, index - 1)); true } else null,
                                        if (index < items.lastIndex) CustomAccessibilityAction("Move down") { update(DailySummary.move(items, index, index + 1)); true } else null,
                                    )
                                }
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Drag handle: hold, then drag up or down. Neighbours swap once the row passes their middle.
                            Box(
                                Modifier.size(48.dp).pointerInput(item.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { draggingId = item.id; dragOffset = 0f },
                                        onDragEnd = { draggingId = null; dragOffset = 0f; update(items) },
                                        onDragCancel = { draggingId = null; dragOffset = 0f; update(items) },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            val at = items.indexOfFirst { it.id == item.id }
                                            val next = items.getOrNull(at + 1)
                                            val prev = items.getOrNull(at - 1)
                                            if (next != null && dragOffset > (heights[next.id] ?: 0) / 2f) {
                                                items = DailySummary.move(items, at, at + 1); dragOffset -= heights[next.id] ?: 0
                                            } else if (prev != null && dragOffset < -(heights[prev.id] ?: 0) / 2f) {
                                                items = DailySummary.move(items, at, at - 1); dragOffset += heights[prev.id] ?: 0
                                            }
                                        },
                                    )
                                },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Default.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Icon(iconFor(item), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Row(
                                Modifier.weight(1f).toggleable(value = item.on, role = Role.Switch) { update(DailySummary.toggle(items, item.id, it)) }
                                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        item.part?.subtitle ?: "Your own item, looked up on the web",
                                        style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = item.on, onCheckedChange = null)
                            }
                            if (item.isCustom) {
                                IconButton(onClick = { update(DailySummary.remove(items, item.id)) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove $title")
                                }
                            }
                        }
                    }
                }
            }

            SectionLabel("Add your own")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = newText,
                    onValueChange = { newText = it.take(DailySummary.MAX_TEXT) },
                    placeholder = { Text("Load-shedding for my area") },
                    singleLine = true,
                    enabled = !full,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addNew() }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { addNew() }, enabled = !full && newText.isNotBlank(), modifier = Modifier.heightIn(min = 56.dp)) { Text("Add") }
            }
            Text(
                if (full) "That's the most (${DailySummary.MAX_CUSTOM}) of your own. Remove one to add another."
                else "e.g. \"Kaizer Chiefs score\", \"Eskom load-shedding for Soweto\", \"my water bill due date\"",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Markets, news and your own items are looked up on the web each time you ask; the rest stays on this phone.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 24.dp),
            )
        }
    }
}

private fun iconFor(item: DailySummary.Item): ImageVector = when (item.part) {
    DailySummary.Part.WEATHER -> Icons.Default.WbSunny
    DailySummary.Part.CALENDAR -> Icons.Default.Event
    DailySummary.Part.REMINDERS -> Icons.Default.Alarm
    DailySummary.Part.MEALS -> Icons.Default.Restaurant
    DailySummary.Part.MARKETS -> Icons.Default.BarChart
    DailySummary.Part.NEWS -> Icons.Default.Newspaper
    null -> Icons.Default.Search
}

/**
 * Location for the weather part (owner, 28 Nov: change location permission from the Daily summary page). Allow asks
 * Android; when Android won't ask again ("don't ask again" or turned off in Android Settings), it opens Ubuntu Vision's
 * page in Android Settings. Once allowed, Change opens that page too, to switch it off or to approximate.
 */
@Composable
private fun WeatherLocationRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    fun granted() = listOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION).any {
        androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    var allowed by remember { mutableStateOf(granted()) }
    var blocked by remember { mutableStateOf(false) }
    var askedAt by remember { mutableStateOf(0L) }
    // Back from Android Settings: read the permission again.
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) allowed = granted() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    fun openSettings() = runCatching {
        context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { r ->
        allowed = r.values.any { it } || granted()
        val activity = context as? android.app.Activity
        if (!allowed && System.currentTimeMillis() - askedAt < 500 && activity != null &&
            !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, android.Manifest.permission.ACCESS_FINE_LOCATION)
        ) { blocked = true; openSettings() }
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Location for the weather", style = MaterialTheme.typography.titleSmall)
            Text(
                if (allowed) "Allowed. Only your area (about 1 km) is sent to Open-Meteo."
                else "Weather needs your location. Without it, the summary leaves the weather out.",
                style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        androidx.compose.material3.OutlinedButton(
            onClick = {
                when {
                    allowed || blocked -> openSettings()
                    else -> {
                        askedAt = System.currentTimeMillis()
                        launcher.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
            },
            modifier = Modifier.padding(start = 12.dp),
        ) { Text(if (allowed) "Change" else if (blocked) "Open settings" else "Allow") }
    }
}
