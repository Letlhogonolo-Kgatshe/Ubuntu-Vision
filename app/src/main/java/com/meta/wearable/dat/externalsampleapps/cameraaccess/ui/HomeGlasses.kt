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
import androidx.compose.material3.OutlinedButton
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Home A · glasses first (owner-approved mockup `docs/mockups/8-new-home/01-HomeGlasses.png`): a greeting, the
 * glasses as the hero with one big "Ask" button, four quick actions, and Today. No calories here: Meals lives in Plan.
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
    var safetyOpen by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Dumela · " + SimpleDateFormat("EEEE d MMM", Locale.getDefault()).format(Date()),
                style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )

            // ---- Glasses hero ----
            Column(
                Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(28.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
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
                                style = MaterialTheme.typography.bodyMedium, color = if (connected) colors.primary else colors.onSurfaceVariant,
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
                            color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                        )
                    }
                }
                Text(
                    "or say “Ok Vision”", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }

            // ---- Quick actions: Collective-style bento (tall Read block, Translate block, pill of round buttons) ----
            val packs by za.openvision.satranslate.TranslationPacks.status.collectAsStateWithLifecycle()
            val offlineLangs = if (packs["nllb-sa"]?.installed == true) 9 else 0
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BentoBlock(
                    label = "Read", color = blockColors().read, onClick = onOpenCamera,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    description = "Read a page: opens the camera",
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = blockColors().content, modifier = Modifier.size(30.dp))
                    Text("Read a page", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = blockColors().content)
                    Text("Letters, menus, SARS forms", style = MaterialTheme.typography.bodyMedium, color = blockColors().content.copy(alpha = 0.8f))
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = blockColors().content)
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoBlock(
                        label = "Translate", color = blockColors().translate, onClick = { onTab(MainTab.LANGUAGES) },
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = true), description = "Translate: opens Languages",
                    ) {
                        Text(if (offlineLangs > 0) "$offlineLangs languages offline" else "11 languages online", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = blockColors().content)
                        Text("isiZulu, Sesotho, Afrikaans and more", style = MaterialTheme.typography.bodySmall, color = blockColors().content.copy(alpha = 0.8f), maxLines = 2)
                    }
                    // Pill of round quick buttons (Collective's QuickActionsPill).
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(blockColors().actions).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RoundAction(Icons.Filled.Payments, "Count money", onTalk)
                        RoundAction(Icons.Filled.HealthAndSafety, "Safety: SOS and share my trip") { safetyOpen = true }
                        RoundAction(Icons.Filled.CalendarMonth, "Open Plan") { onTab(MainTab.PLAN) }
                    }
                }
            }

            // ---- Try saying ----
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Try saying")
                // One row of chips you can swipe sideways; each starts the assistant.
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("“Read this letter to me”", "“How much money is this?”", "“Translate into isiZulu”", "“What's on today?”").forEach { phrase ->
                        Row(
                            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
                                .background(colors.surfaceVariant).clickable(onClickLabel = "Start talking", onClick = onTalk).padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.padding(end = 8.dp).size(16.dp))
                            Text(phrase, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        }
                    }
                }
            }

            // ---- Today ----
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Today")
            ScreenCard(padded = false) {
                val rows = buildList {
                    timer?.let { t ->
                        val s = ((t.atMillis - now) / 1000).coerceAtLeast(0)
                        add(Triple(Icons.Default.Timer, t.title.ifBlank { "Timer" }, com.meta.wearable.dat.externalsampleapps.cameraaccess.util.TimeSpan.short(s) + " left") to { onOpen("timer") })
                    }
                    upcoming.forEach { item ->
                        add(Triple(item.icon, item.title, item.at?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it)) } ?: "On arrival") to { item.open?.let { onOpen(it) } ?: onTab(MainTab.PLAN) })
                    }
                }
                if (rows.isEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { onTab(MainTab.PLAN) }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Nothing else today. Tap to plan something.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                rows.forEachIndexed { i, (r, open) ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 52.dp))
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = open).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(r.first, contentDescription = null, tint = colors.primary, modifier = Modifier.padding(end = 12.dp).size(22.dp))
                        Text(r.second, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(r.third, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
            }
        }
    }

    if (safetyOpen) {
        val sos by Sos.state.collectAsStateWithLifecycle()
        var tripMsg by remember { mutableStateOf<String?>(null) }
        ModalBottomSheet(onDismissRequest = { safetyOpen = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Safety", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    if (Sos.isConfigured) "Emergency contact: ${Sos.contactName.ifBlank { Sos.contactNumber }}"
                    else "Add an emergency contact in More → Safety & privacy first.",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                )
                if (sos.counting) {
                    Surface(onClick = { Sos.cancel() }, shape = RoundedCornerShape(28.dp), color = colors.errorContainer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                            Text("Sending SOS in ${sos.secondsLeft} s · tap to cancel", color = colors.onErrorContainer, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Surface(
                        onClick = { tripMsg = Sos.trigger(context, "from Home") }, enabled = Sos.isConfigured,
                        shape = RoundedCornerShape(28.dp), color = Color(0xFFDE3831), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .semantics { contentDescription = "SOS: texts your location to your emergency contact after a 5 second countdown you can cancel" },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                            Text("SOS · 5 s countdown, cancel any time", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                val tripOn = Trip.active(context)
                OutlinedButton(
                    onClick = { tripMsg = if (tripOn) Trip.end(context) else Trip.start(context, "") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(if (tripOn) "End my trip (tell my contact I arrived)" else "Share my trip (location every 10 min)") }
                tripMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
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
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** Collective's home block colours: pastel on light, deep tones on dark, one readable content colour. */
private data class BlockColors(val read: Color, val translate: Color, val actions: Color, val content: Color, val chip: Color)

@Composable
private fun blockColors(): BlockColors = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
    BlockColors(read = Color(0xFFFFC56B), translate = Color(0xFFA9CCFF), actions = Color(0xFFF2B8E6), content = Color(0xFF1A1625), chip = Color.White.copy(alpha = 0.6f))
} else {
    BlockColors(read = Color(0xFF4A3410), translate = Color(0xFF1B3354), actions = Color(0xFF45213F), content = Color(0xFFF5F3FA), chip = Color.White.copy(alpha = 0.12f))
}

/** A rounded colour block with a pill label on top (Collective's BookingsBlock / TransportBlock). */
@Composable
private fun BentoBlock(label: String, color: Color, onClick: () -> Unit, modifier: Modifier, description: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(color)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(shape = RoundedCornerShape(50), color = blockColors().chip) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = blockColors().content, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
        }
        Spacer(Modifier.height(2.dp))
        content()
    }
}

/** One round button in the actions pill. */
@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick, modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = blockColors().chip, contentColor = blockColors().content),
    ) { Icon(icon, contentDescription = description) }
}
