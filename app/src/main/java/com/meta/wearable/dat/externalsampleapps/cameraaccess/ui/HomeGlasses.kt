package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Timer
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.R
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.Trip
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Sos
import com.meta.wearable.dat.externalsampleapps.cameraaccess.wearables.WearablesViewModel
import androidx.compose.material3.Button
import androidx.compose.ui.text.style.TextOverflow
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.PhotoGallery
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.Speaker
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ConversationStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.MessageRole
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NoteStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.TimeSpan
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.findFragmentActivity
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Home A · glasses first (owner-approved mockup `docs/mockups/8-new-home/01-mockup-home-A-glasses-first.png`): a greeting, the
 * glasses as the hero with one big "Ask" button; then (mockup "Home 6B") your last question and answer, recent
 * notes / photos, and what's next. No calories here: Meals lives in Plan.
 * Battery isn't shown: the glasses SDK doesn't report it, and we never show a made-up number.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeGlasses(
    viewModel: WearablesViewModel,
    onOpen: (String) -> Unit,
    onTab: (MainTab) -> Unit,
    onTalk: () -> Unit,
    onOpenCamera: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val colors = MaterialTheme.colorScheme
    val meals by MealStore.meals.collectAsStateWithLifecycle()
    val alerts by AlertStore.items.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }

    val connected = uiState.hasActiveDevice
    val paired = uiState.isRegistered
    val timer = alerts.filter { it.kind != AlertStore.REMINDER && it.atMillis > now }.minByOrNull { it.atMillis }
    val dayItems = remember(meals, alerts) { planItems(context, MealStore.startOfDay(System.currentTimeMillis())) }
    val upcoming = dayItems.filter { !it.key.startsWith("meal:") && (it.at == null || it.at >= now - 30 * 60_000L) }.take(4)

    // The page fills the screen exactly: the quick-action blocks take whatever height is left (no dead space at the
    // bottom), and on a short screen it scrolls instead.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        Box(
            Modifier.fillMaxWidth().height(460.dp)
                .background(Brush.radialGradient(listOf(colors.primary.copy(alpha = 0.18f), Color.Transparent), center = Offset(800f, 120f), radius = 900f)),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = screenHeight)
                .statusBarsPadding().navigationBarsPadding()
                // 88 dp at the bottom = the floating tab bar (64 dp + 12 dp above and below), so nothing hides under it.
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            // 10 dp gaps and a 2-line answer keep the Next row above the tab bar on a phone like the S21.
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Dumela · " + SimpleDateFormat("EEEE d MMM", Locale.getDefault()).format(Date()),
                style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            // No internet: what still works (offline test, 30 Nov).
            val homeOnline by com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState.online.collectAsStateWithLifecycle()
            if (!homeOnline) Text(
                "Offline \u00b7 reading, voices, timers, notes and your trolley still work",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // ---- Glasses hero ----
            Column(
                Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(28.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !paired, onClickLabel = "Connect glasses") { activity?.let { viewModel.startRegistration(it) } },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(56.dp).background(colors.primaryContainer, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.smart_glasses_icon), contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(32.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Your glasses", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(if (connected) Color(0xFF3DBE6B) else colors.outline, CircleShape))
                            Text(
                                when { connected -> "  Connected"; paired -> "  Paired · not nearby"; else -> "  Not connected · tap to connect" },
                                style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = if (connected) colors.primary else colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (connected) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroChip(Icons.Default.PhotoCamera, "Camera ready", Modifier.weight(1f))
                        HeroChip(Icons.Default.Headphones, "Open-ear audio", Modifier.weight(1f))
                    }
                }
                Surface(
                    onClick = onTalk, shape = RoundedCornerShape(30.dp), color = colors.primary,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 18.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.padding(end = 10.dp).size(20.dp))
                        Text(
                            if (connected) "Ask what you're looking at" else "Ask with the phone camera",
                            color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = TypeScale.BODY,
                        )
                    }
                }
                Text(
                    "or say “Ok Vision”", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }

            // ---- One-time suggestion: turn on app lock (docs/SECURITY.md: a lost phone shouldn't open your history) ----
            var suggestLock by remember {
                mutableStateOf(!SettingsManager.appLock && !SettingsManager.appLockSuggestionDone &&
                    com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.isAvailable(context))
            }
            if (suggestLock) {
                Column(
                    Modifier.fillMaxWidth().background(colors.primaryContainer, RoundedCornerShape(24.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Lock Ubuntu Vision with your fingerprint?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                    Text(
                        "If someone else picks up your phone, your conversations, memories and keys stay private. Face or phone PIN works too.",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        Button(onClick = {
                            val host = context.findFragmentActivity() ?: return@Button
                            com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.prompt(
                                activity = host, title = "Turn on app lock", subtitle = "Check it's you first",
                                onSuccess = { SettingsManager.appLock = true; SettingsManager.appLockSuggestionDone = true; suggestLock = false },
                            )
                        }, modifier = Modifier.heightIn(min = PillHeight)) { Text("Turn on", fontWeight = FontWeight.Bold) }
                        PillButton(
                            onClick = { SettingsManager.appLockSuggestionDone = true; suggestLock = false },
                            modifier = Modifier.heightIn(min = PillHeight),
                        ) { Text("Not now") }
                    }
                }
            }

            // ---- Pick up where you left off (owner-approved mockup "Home 6B", docs/mockups/9-home-v6/02-mockup-home-6B-pick-up-where-you-left-off.png) ----
            SectionLabel("Pick up where you left off")
            val conversations by ConversationStore.conversations.collectAsStateWithLifecycle()
            val last = remember(conversations) {
                conversations.sortedByDescending { it.lastActivityAt }.firstNotNullOfOrNull { c ->
                    val q = c.messages.lastOrNull { it.role == MessageRole.USER && it.text.isNotBlank() }
                    val a = c.messages.lastOrNull { it.role == MessageRole.ASSISTANT && it.text.isNotBlank() }
                    if (q != null && a != null) Triple(q, a, c) else null
                }
            }
            if (last != null) {
                val (q, a, _) = last
                Column(
                    Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(24.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("You asked · " + whenLabel(q.timestamp), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Text("“${q.text.trim()}”", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(a.text.trim(), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        Button(onClick = onTalk, modifier = Modifier.heightIn(min = PillHeight)) { Text("Continue", fontWeight = FontWeight.Bold) }
                        PillButton(onClick = { Speaker.say(a.text) }) { Text("Hear it again") }
                    }
                }
            } else {
                Surface(
                    onClick = onTalk, shape = RoundedCornerShape(24.dp), color = colors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Nothing to pick up yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Ask something and your last question and answer show here.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }

            // Device health first (owner's approved mockup, 28 Nov: it replaced the Photo tile), then recent notes,
            // newest first. Photos stay in More → Photos.
            val recent = remember(conversations) {
                buildList {
                    NoteStore.recent(4).forEach { add(RecentItem("NOTE", it.content.trim().take(40), it.createdAt, "memories", 0)) }
                }.sortedByDescending { it.at }
            }.take(if (screenHeight >= 960.dp) 3 else 1) // one row on a phone like the S21, so Next stays above the tab bar
            val tiles: List<RecentItem?> = listOf<RecentItem?>(null) + recent // null = the Device health tile
            tiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { r ->
                        if (r == null) { DeviceHealthTile(connected, Modifier.weight(1f)); return@forEach }
                        Surface(
                            onClick = { onOpen(r.open) }, shape = RoundedCornerShape(20.dp), color = colors.surfaceVariant,
                            modifier = Modifier.weight(1f).heightIn(min = 76.dp),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                r.photo?.let { PhotoThumb(it) }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(r.kind, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = recentTone(r.tone))
                                    if (r.photo == null) Text(r.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(whenLabel(r.at), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // ---- Next up: the running timer, else the next thing today ----
            val next: Triple<ImageVector, String, String>? = timer?.let { t ->
                val s = ((t.atMillis - now) / 1000).coerceAtLeast(0)
                Triple(Icons.Default.Timer, t.title.ifBlank { "Timer" }, TimeSpan.short(s) + " left")
            } ?: upcoming.firstOrNull { it.at == null || it.at >= now }?.let { item ->
                Triple(
                    Icons.Default.CalendarMonth,
                    item.title + (item.at?.let { " · " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it)) } ?: ""),
                    item.at?.let { "in " + TimeSpan.words(((it - now) / 60_000).coerceAtLeast(1) * 60) } ?: "on arrival",
                )
            }
            Surface(
                onClick = { if (timer != null) onOpen("timer") else onTab(MainTab.PLAN) },
                shape = RoundedCornerShape(26.dp), color = colors.primaryContainer,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(next?.first ?: Icons.Default.CalendarMonth, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.padding(end = 10.dp).size(20.dp))
                    Text(
                        if (next != null) "Next: " + next.second else "Nothing else today. Tap to plan something.",
                        style = MaterialTheme.typography.bodyLarge, color = colors.onPrimaryContainer, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    next?.let { Text(it.third, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer) }
                }
            }
        }
    }
}

@Composable
private fun HeroChip(icon: ImageVector, text: String, modifier: Modifier) {
    Row(
        modifier.heightIn(min = 36.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), RoundedCornerShape(18.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(16.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

/** One saved thing on Home: a note or photo, and which screen it opens. */
private data class RecentItem(val kind: String, val title: String, val at: Long, val open: String, val tone: Int, val photo: java.io.File? = null)

/** A small rounded preview of a saved photo, decoded shrunk in the background (never the full-size picture). */
@Composable
private fun PhotoThumb(file: java.io.File) {
    val thumb by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, file.path, file.lastModified()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 160 && bounds.outHeight / (sample * 2) >= 160) sample *= 2
                android.graphics.BitmapFactory.decodeFile(file.absolutePath, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)) {
        thumb?.let { androidx.compose.foundation.Image(it, contentDescription = "Photo", contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

/** Label colours per kind that keep 4.5:1 on the card in both themes. */
@Composable
private fun recentTone(tone: Int): Color {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return when (tone) {
        0 -> if (light) Color(0xFF8A4B0A) else Color(0xFFF5B66B)
        1 -> if (light) Color(0xFF2F5DA8) else Color(0xFF9DBDF5)
        else -> if (light) Color(0xFF7A3E8E) else Color(0xFFDDA8F0)
    }
}

/** "08:14" today, "Yesterday", a weekday this week, else "3 Nov". */
private fun whenLabel(at: Long): String {
    val day = 24 * 3600_000L
    val today = MealStore.startOfDay(System.currentTimeMillis())
    return when {
        at >= today -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(at))
        at >= today - day -> "Yesterday"
        at >= today - 6 * day -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(at))
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(at))
    }
}

/**
 * Home's Device health tile: how warm the phone is and what Ubuntu Vision does about it, the battery and the glasses.
 * Read every minute; tap for the full sentence.
 */
@Composable
private fun DeviceHealthTile(glassesConnected: Boolean, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val level by com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.level.collectAsStateWithLifecycle()
    var reading by remember { androidx.compose.runtime.mutableStateOf(com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.DeviceHealth.read(context)) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(60_000); reading = com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.DeviceHealth.read(context) }
    }
    val s = com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.DeviceHealth.describe(level, reading, glassesConnected)
    var open by remember { androidx.compose.runtime.mutableStateOf(false) }
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val (bg, ink) = when (s.level) {
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.NORMAL ->
            if (light) Color(0xFFDCFCE7) to Color(0xFF166534) else Color(0xFF14532D) to Color(0xFFBBF7D0)
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.WARM ->
            if (light) Color(0xFFFEF3C7) to Color(0xFF92400E) else Color(0xFF78350F) to Color(0xFFFDE68A)
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.HOT ->
            if (light) Color(0xFFFEE2E2) to Color(0xFF991B1B) else Color(0xFF7F1D1D) to Color(0xFFFECACA)
    }
    Surface(
        onClick = { open = true }, shape = RoundedCornerShape(20.dp), color = bg,
        modifier = modifier.heightIn(min = 76.dp)
            .semantics { contentDescription = "Device health: ${s.headline}. ${s.doing} ${s.details}" },
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("DEVICE HEALTH", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ink)
            Text(s.headline, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
            Text(s.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    if (open) androidx.compose.material3.AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Device health: ${s.headline}") },
        text = { Text(s.doing + "\n\n" + s.details + ". Ubuntu Vision slows the camera when the phone gets warm, and pauses it when it's hot.") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { open = false }) { Text("OK") } },
    )
}
