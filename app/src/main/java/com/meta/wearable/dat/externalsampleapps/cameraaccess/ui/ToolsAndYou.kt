package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.PhotoGallery
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.Grocery
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.SaFirst

/**
 * Option A (full colour, owner said go 28 Nov): the Tools tab (replaces Languages) and the You tab (replaces More).
 * Each group has its own colour: blue see and read, green shopping and food, purple languages, red safety, teal your
 * saved things. Mockups: app tour canvas, "Option A: Full colour".
 */
internal enum class Hue(
    val tileLight: Long, val dotLight: Long, val labelLight: Long,
    val tileDark: Long, val dotDark: Long, val labelDark: Long,
) {
    BLUE(0xFFDBEAFE, 0xFF2563EB, 0xFF1D4ED8, 0xFF1E3A5F, 0xFF60A5FA, 0xFF93C5FD),
    GREEN(0xFFDCFCE7, 0xFF15803D, 0xFF15803D, 0xFF14532D, 0xFF4ADE80, 0xFF86EFAC),
    PURPLE(0xFFEDE9FE, 0xFF7C3AED, 0xFF6D28D9, 0xFF3B2A6B, 0xFFA78BFA, 0xFFC4B5FD),
    RED(0xFFFEE2E2, 0xFFDC2626, 0xFFB91C1C, 0xFF5B1A1A, 0xFFF87171, 0xFFFCA5A5),
    TEAL(0xFFCCFBF1, 0xFF0F766E, 0xFF0F766E, 0xFF134E4A, 0xFF2DD4BF, 0xFF5EEAD4),
}

/** Dark theme or not, from the background actually drawn (the app can force light or dark). */
@Composable
private fun isDark() = MaterialTheme.colorScheme.background.luminance() < 0.4f

@Composable private fun Hue.tile() = Color(if (isDark()) tileDark else tileLight)
@Composable private fun Hue.dot() = Color(if (isDark()) dotDark else dotLight)
@Composable private fun Hue.label() = Color(if (isDark()) labelDark else labelLight)
@Composable private fun onTile() = if (isDark()) Color(0xFFF3F4F6) else Color(0xFF111827)

@Composable
private fun GroupTitle(text: String, hue: Hue) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = hue.label(),
        modifier = Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
    )
}

/** A square-ish tile: a coloured circle with an icon, the name, and an optional figure (R239.00, 1 240 kcal). */
@Composable
private fun ToolTile(icon: ImageVector, label: String, hue: Hue, modifier: Modifier, value: String? = null, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 104.dp).background(hue.tile(), RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(40.dp).background(hue.dot(), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = onTile(), textAlign = TextAlign.Center)
        value?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = onTile(), textAlign = TextAlign.Center) }
    }
}

/** Tiles in rows of [perRow], each an equal share. */
@Composable
private fun TileGrid(perRow: Int, tiles: List<@Composable (Modifier) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { it(Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Tools: everything OpenVision does, grouped by what you're doing. Camera tools start the assistant (say what you
 * want); Read text opens the camera with its Read button. SOS and Share my trip open their settings: nothing is sent
 * from here (SOS is still "help" by voice, with its countdown).
 */
@Composable
fun ToolsScreen(onTalk: () -> Unit, onOpenCamera: () -> Unit, onOpen: (String) -> Unit, onInterpreter: () -> Unit, onSafety: () -> Unit) {
    val context = LocalContext.current
    val trolley = remember { Grocery.items(context).sumOf { it.cents } }
    val meals by MealStore.meals.collectAsStateWithLifecycle()
    val kcal = remember(meals) { MealStore.today().sumOf { it.kcal } }
    Column(Modifier.fillMaxSize()) {
        TabHeader("Tools")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GroupTitle("See and read", Hue.BLUE)
            TileGrid(3, listOf(
                { m -> ToolTile(Icons.Default.AutoAwesome, "Ask", Hue.BLUE, m, onClick = onTalk) },
                { m -> ToolTile(Icons.Default.DocumentScanner, "Read text", Hue.BLUE, m, onClick = onOpenCamera) },
                { m -> ToolTile(Icons.Default.Payments, "Count money", Hue.BLUE, m, onClick = onTalk) },
                { m -> ToolTile(Icons.Default.Description, "Documents", Hue.BLUE, m) { onOpen("documents") } },
                { m -> ToolTile(Icons.Default.ImageSearch, "Find things", Hue.BLUE, m, onClick = onTalk) },
                { m -> ToolTile(Icons.Default.Shield, "Scam check", Hue.BLUE, m, onClick = onTalk) },
            ))
            GroupTitle("Shopping and food", Hue.GREEN)
            TileGrid(3, listOf(
                { m -> ToolTile(Icons.Default.ShoppingCart, "Trolley", Hue.GREEN, m, value = if (trolley > 0) SaFirst.rand(trolley) else null) { onOpen("trolley") } },
                { m -> ToolTile(Icons.Default.Restaurant, "Meals", Hue.GREEN, m, value = if (kcal > 0) "%,d kcal".format(kcal).replace(',', ' ') else null) { onOpen("meals") } },
                { m -> ToolTile(Icons.Default.QrCodeScanner, "Barcode", Hue.GREEN, m) { onOpen("meals") } },
            ))
            GroupTitle("Languages", Hue.PURPLE)
            TileGrid(2, listOf(
                { m -> ToolTile(Icons.Default.Translate, "Translate", Hue.PURPLE, m) { onOpen("languages") } },
                { m -> ToolTile(Icons.Default.RecordVoiceOver, "Interpreter", Hue.PURPLE, m, onClick = onInterpreter) },
            ))
            GroupTitle("Safety", Hue.RED)
            TileGrid(2, listOf(
                { m -> ToolTile(Icons.Default.HealthAndSafety, "SOS", Hue.RED, m, value = "Say “help”", onClick = onSafety) },
                { m -> ToolTile(Icons.Default.Share, "Share my trip", Hue.RED, m, onClick = onSafety) },
            ))
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun YouRow(icon: ImageVector, title: String, subtitle: String?, hue: Hue?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(36.dp).background(hue?.dot() ?: MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** You: your saved things, help, Settings and the log. Search opens Settings, whose search box finds every setting. */
@Composable
fun YouScreen(onOpen: (String) -> Unit, onSettings: () -> Unit, onReplayTour: () -> Unit) {
    val photos by PhotoGallery.photos.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        TabHeader("You")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(26.dp))
                    .clickable(role = Role.Button, onClick = onSettings).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Search settings", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            GroupTitle("Saved", Hue.TEAL)
            ScreenCard(padded = false) {
                YouRow(Icons.Default.EditNote, "Notes and memories", "What you asked OpenVision to remember", Hue.TEAL) { onOpen("memories") }
                YouRow(Icons.Default.PhotoLibrary, "Photos", if (photos.isEmpty()) "None yet" else "${photos.size} photo${if (photos.size == 1) "" else "s"}", Hue.TEAL) { onOpen("photos") }
                YouRow(Icons.Default.EventNote, "Meetings", "Summaries and action items", Hue.TEAL) { onOpen("meetings") }
                YouRow(Icons.Default.Chat, "Conversations", "Your history with OpenVision", Hue.TEAL) { onOpen("history") }
            }
            Text(
                "HELP AND SETTINGS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
            )
            ScreenCard(padded = false) {
                YouRow(Icons.Default.Help, "What can I say?", "Every voice command", null) { onOpen("commands") }
                YouRow(Icons.Default.Replay, "Replay the welcome tour", null, null, onReplayTour)
                YouRow(Icons.Default.Settings, "Settings", "AI, accessibility, alerts, privacy", null, onSettings)
                YouRow(Icons.AutoMirrored.Filled.ListAlt, "What OpenVision did", "Every action, with the time", null) { onOpen("activity") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
