package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.core.types.Permission
import com.meta.wearable.dat.core.types.PermissionStatus
import com.meta.wearable.dat.externalsampleapps.cameraaccess.LaunchRequest
import com.meta.wearable.dat.externalsampleapps.cameraaccess.R
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.wearables.WearablesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import za.openvision.satranslate.TranslationPacks

/** The app's main tabs (when not on the camera screen). History lives under More. */
enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    PLAN("Plan", Icons.Filled.CalendarMonth),
    LANGUAGES("Languages", Icons.Filled.Translate),
    SETTINGS("More", Icons.Filled.Menu),
}

/**
 * Home, Plan, Languages and More in a floating pill, with a round ✦ button beside it to start talking
 * (Oura / WHOOP style). Meals, a meal, Timer and Memories open over the tabs.
 */
@Composable
fun MainShell(
    viewModel: WearablesViewModel,
    onRequestWearablesPermission: suspend (Permission) -> PermissionStatus,
    tab: MainTab,
    onTab: (MainTab) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var overlay by rememberSaveable { mutableStateOf<String?>(null) }
    fun open(target: String) { overlay = target }
    fun talk() {
        LaunchRequest.request()
        if (uiState.hasActiveDevice) viewModel.navigateToStreaming(onRequestWearablesPermission) else viewModel.navigateToPhoneMode()
    }

    when {
        overlay == "meals" -> { MealsScreen(onBack = { overlay = null }, onOpenMeal = { overlay = "meal:$it" }); return }
        overlay?.startsWith("meal:") == true -> { MealDetailScreen(overlay!!.removePrefix("meal:"), onBack = { overlay = "meals" }); return }
        overlay == "memories" -> { MemoriesScreen(onBack = { overlay = null }); return }
        overlay == "timer" -> {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                TimerScreen(onBack = { overlay = null })
                FloatingBar(tab, onTab = { overlay = null; onTab(it) }, onTalk = ::talk, Modifier.align(Alignment.BottomCenter))
            }
            return
        }
    }
    // Back on another tab returns Home first; on Home it leaves the app as usual.
    BackHandler(enabled = tab != MainTab.HOME) { onTab(MainTab.HOME) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().padding(bottom = if (tab == MainTab.HOME || tab == MainTab.PLAN) 0.dp else 112.dp)) {
            when (tab) {
                MainTab.HOME -> HomeV2(viewModel, onOpen = ::open, onTab = onTab, onTalk = ::talk)
                MainTab.PLAN -> PlanScreen(onOpen = { o -> if (o == "meals" || o == "timer" || o.startsWith("meal:")) open(o) })
                MainTab.LANGUAGES -> LanguagesScreen(onBack = { onTab(MainTab.HOME) })
                MainTab.SETTINGS -> SettingsScreen(onBack = { onTab(MainTab.HOME) })
            }
        }
        FloatingBar(tab, onTab, onTalk = ::talk, Modifier.align(Alignment.BottomCenter))
    }
}

/** The floating pill of tabs plus the round talk button. */
@Composable
private fun FloatingBar(tab: MainTab, onTab: (MainTab) -> Unit, onTalk: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.weight(1f).height(64.dp)
                .shadow(8.dp, RoundedCornerShape(32.dp))
                .background(colors.surface, RoundedCornerShape(32.dp))
                .border(1.dp, colors.outline.copy(alpha = 0.25f), RoundedCornerShape(32.dp))
                .padding(4.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Each tab takes an equal share of the pill, so the highlight always sits exactly on its tab
            // (the fixed 68 dp boxes overflowed for "Languages" and drifted off-centre).
            MainTab.entries.forEach { t ->
                val selected = t == tab
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onTab(t) }),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, contentDescription = null, tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Text(
                        t.label, fontSize = 10.sp, letterSpacing = (-0.2).sp, maxLines = 1, softWrap = false,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    )
                }
            }
        }
        Surface(
            onClick = onTalk, shape = CircleShape, color = colors.surface, shadowElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.primary),
            modifier = Modifier.size(64.dp).semantics { contentDescription = "Talk to OpenVision" },
        ) {
            Box(contentAlignment = Alignment.Center) { Text("✦", color = colors.primary, fontSize = 26.sp) }
        }
    }
}

private val TIPS = listOf(
    "Hold a letter in view and say “read this page”: you'll hear all of it, top to bottom.",
    "Point at your plate and say “log my lunch” to add it to Meals.",
    "Say “stop looking” any time to pause the camera completely.",
    "Say “remind me to buy bread when I get to Checkers” for a reminder at a place.",
)

/** WHOOP + Oura Home: stat chips, the calories arc, glasses and timer cards, a tip, My Day. */
@Composable
private fun HomeV2(viewModel: WearablesViewModel, onOpen: (String) -> Unit, onTab: (MainTab) -> Unit, onTalk: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val colors = MaterialTheme.colorScheme
    val meals by MealStore.meals.collectAsStateWithLifecycle()
    val alerts by AlertStore.items.collectAsStateWithLifecycle()
    val packs by TranslationPacks.status.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }

    val today = remember(meals) { MealStore.today() }
    val kcal = today.sumOf { it.kcal }
    val goal = SettingsManager.calorieGoal
    val timer = alerts.filter { it.kind != AlertStore.REMINDER && it.atMillis > now }.minByOrNull { it.atMillis }
    val timerText = timer?.let { val s = ((it.atMillis - now) / 1000).coerceAtLeast(0); "%d:%02d".format(s / 60, s % 60) }
    val dayItems = remember(meals, alerts) { planItems(context, MealStore.startOfDay(System.currentTimeMillis())) }
    val reminders = dayItems.count { it.key.startsWith("alert:") && !it.detail.startsWith("Timer") || it.key.startsWith("place:") }
    val offline = (if (packs["nllb-sa"]?.installed == true) 9 else 0) + (if (packs["opus-ve-en"]?.installed == true) 1 else 0)
    val tipPrefs = remember { context.getSharedPreferences("home", android.content.Context.MODE_PRIVATE) }
    val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    var tipHidden by remember { mutableStateOf(tipPrefs.getString("tipHidden", "") == dayKey) }

    Box(Modifier.fillMaxSize()) {
        // Soft glow of the accent behind the top (Oura).
        Box(
            Modifier.fillMaxWidth().height(520.dp)
                .background(Brush.radialGradient(listOf(colors.primary.copy(alpha = 0.22f), Color.Transparent), center = Offset(540f, 300f), radius = 900f)),
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar (WHOOP): date, glasses
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.background(colors.surfaceVariant, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("TODAY · " + SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date()).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.heightIn(min = 44.dp).clickable(onClickLabel = if (uiState.isRegistered) null else "Connect glasses") {
                        if (!uiState.isRegistered) activity?.let { viewModel.startRegistration(it) }
                    }.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.smart_glasses_icon), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(
                        when { uiState.hasActiveDevice -> "  On"; uiState.isRegistered -> "  Not nearby"; else -> "  Connect" },
                        style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant,
                    )
                }
            }

            // Stat chips (Oura)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatChip("${today.size}", "Meals") { onOpen("meals") }
                StatChip("$reminders", "Reminders") { onTab(MainTab.PLAN) }
                StatChip(timerText ?: "Set", "Timer") { onOpen("timer") }
                StatChip("$offline", "Offline langs") { onTab(MainTab.LANGUAGES) }
            }

            // Calories arc (Oura)
            CaloriesArc(kcal, goal) { onOpen("meals") }

            // Two cards (WHOOP)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallCard("GLASSES", Modifier.weight(1f), onClick = { if (!uiState.isRegistered) activity?.let { viewModel.startRegistration(it) } }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(if (uiState.hasActiveDevice) Color(0xFF3DBE6B) else colors.outline, CircleShape))
                        Text(
                            if (uiState.hasActiveDevice) "  Connected" else if (uiState.isRegistered) "  Not nearby" else "  Tap to connect",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                SmallCard("TIMER", Modifier.weight(1f), onClick = { onOpen("timer") }) {
                    Text(if (timer != null) "$timerText · ${timer.title}" else "Set a timer", style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
            }

            // Tip (WHOOP insight), one a day, dismissible
            if (!tipHidden) {
                Row(
                    Modifier.fillMaxWidth().background(colors.primaryContainer, RoundedCornerShape(16.dp)).padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("TRY THIS", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = colors.onPrimaryContainer)
                        Text(TIPS[(dayKey.toInt() % TIPS.size)], style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                    }
                    IconButton(onClick = { tipHidden = true; tipPrefs.edit().putString("tipHidden", dayKey).apply() }) {
                        Text("✕", color = colors.onPrimaryContainer)
                    }
                }
            }

            // My Day
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("My Day", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })
                Surface(onClick = { onTab(MainTab.PLAN) }, shape = RoundedCornerShape(12.dp), color = colors.onBackground, modifier = Modifier.size(44.dp).semantics { contentDescription = "Open Plan" }) {
                    Box(contentAlignment = Alignment.Center) { Text("+", color = colors.background, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
            Surface(onClick = onTalk, shape = RoundedCornerShape(14.dp), color = colors.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✦  ", color = colors.primary)
                    Text("Ask a question, get help…", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("›", color = colors.onSurfaceVariant)
                }
            }
            val upcoming = dayItems.filter { it.at == null || it.at >= now - 30 * 60_000L }.take(3)
            if (upcoming.isNotEmpty()) {
                ScreenCard(padded = false) {
                    upcoming.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { item.open?.let { onOpen(it) } ?: onTab(MainTab.PLAN) }.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.icon + "  ", fontSize = 16.sp)
                            Text(item.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1)
                            Text(item.at?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it)) } ?: "📍", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(110.dp))
        }
    }
}

@Composable
private fun StatChip(value: String, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(80.dp).clickable(onClickLabel = "Open $label", onClick = onClick).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(60.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SmallCard(title: String, modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    Column(
        modifier.heightIn(min = 84.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("$title ›", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        content()
    }
}

/** Oura-style half-ring: calories eaten today against the goal. */
@Composable
private fun CaloriesArc(kcal: Int, goal: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val left = goal - kcal
    Box(
        Modifier.fillMaxWidth().height(230.dp).clickable(onClickLabel = "Open meals", onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "Calories today: $kcal of $goal" },
        contentAlignment = Alignment.TopCenter,
    ) {
        val track = colors.onBackground.copy(alpha = 0.14f)
        val accent = colors.primary
        Canvas(Modifier.fillMaxWidth().height(210.dp).padding(horizontal = 12.dp, vertical = 12.dp)) {
            val stroke = 5.dp.toPx()
            val d = size.width
            val top = 6.dp.toPx()
            drawArc(track, 180f, 180f, false, topLeft = Offset(0f, top), size = Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            val sweep = 180f * (kcal.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
            if (sweep > 0f) drawArc(accent, 180f, sweep, false, topLeft = Offset(0f, top), size = Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(Modifier.padding(top = 66.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CALORIES TODAY", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp, color = colors.onSurfaceVariant)
            Text("%,d".format(kcal).replace(',', ' '), fontSize = 44.sp, fontWeight = FontWeight.Light)
            Text(
                when { kcal == 0 -> "Log your first meal"; left > 0 -> "%,d to go".format(left).replace(',', ' '); else -> "Goal reached" },
                fontFamily = FontFamily.Serif, fontSize = if (kcal == 0) 22.sp else 28.sp,
            )
            Text("of your %,d kcal goal".format(goal).replace(',', ' '), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
