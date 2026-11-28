package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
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

/**
 * The app's main tabs (Option A, 28 Nov): Home, Plan, Tools (replaced Languages) and You (replaced More). Settings
 * opens from You and isn't in the bar ([inBar] false); while it's open the You tab stays highlighted.
 */
enum class MainTab(val label: String, val icon: ImageVector, val inBar: Boolean = true) {
    HOME("Home", Icons.Filled.Home),
    PLAN("Plan", Icons.Filled.CalendarMonth),
    TOOLS("Tools", Icons.Filled.Apps),
    YOU("You", Icons.Filled.Person),
    SETTINGS("Settings", Icons.Filled.Settings, inBar = false),
}

/** Overlays that are private screens, with the line shown in the fingerprint prompt. */
private val PRIVATE_OVERLAYS = mapOf(
    "memories" to "To see what the assistant remembers",
    "history" to "To see your conversation history",
    "activity" to "To see what OpenVision did",
    "documents" to "To see your documents",
)

/**
 * Home, Plan, Tools and You in a floating pill, with a round ✦ button beside it to start talking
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
    // The Settings page to open on (Tools > SOS opens Safety & privacy); null = the Settings menu.
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    // Memories and history are private screens: the fingerprint check first when "Also lock private screens" is on.
    fun open(target: String) {
        val what = PRIVATE_OVERLAYS[target]
        if (what == null) overlay = target
        else com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, what) { overlay = target }
    }
    // Restored after the app was closed in the background: ask again rather than show it.
    LaunchedEffect(Unit) {
        if (overlay in PRIVATE_OVERLAYS && com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.mustAsk(context)) overlay = null
    }
    fun talk() {
        LaunchRequest.request()
        if (uiState.hasActiveDevice) viewModel.navigateToStreaming(onRequestWearablesPermission) else viewModel.navigateToPhoneMode()
    }
    /** The camera screen without starting the assistant (Read: tap Read there). */
    fun openCamera() {
        if (uiState.hasActiveDevice) viewModel.navigateToStreaming(onRequestWearablesPermission) else viewModel.navigateToPhoneMode()
    }

    when {
        overlay == "meals" -> { MealsScreen(onBack = { overlay = null }, onOpenMeal = { overlay = "meal:$it" }); return }
        overlay?.startsWith("meal:") == true -> { MealDetailScreen(overlay!!.removePrefix("meal:"), onBack = { overlay = "meals" }); return }
        overlay == "memories" -> { MemoriesScreen(onBack = { overlay = null }); return }
        // Opened from Home's recent items.
        overlay == "history" -> { HistoryScreen(onBack = { overlay = null }); return }
        overlay == "meetings" -> { MeetingsScreen(onBack = { overlay = null }); return }
        overlay == "photos" -> { GalleryScreen(onBack = { overlay = null }); return }
        overlay == "documents" -> { DocumentsScreen(onBack = { overlay = null }); return }
        overlay == "languages" -> { LanguagesScreen(onBack = { overlay = null }); return }
        overlay == "commands" -> { WhatCanISayScreen(onBack = { overlay = null }, onTalk = { overlay = null; talk() }); return }
        overlay == "activity" -> { ActivityLogScreen(onBack = { overlay = null }); return }
        overlay == "trolley" -> { TrolleyScreen(onBack = { overlay = null }, onOpenCamera = ::openCamera); return }
        overlay == "timer" -> {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                TimerScreen(onBack = { overlay = null })
                FloatingBar(tab, onTab = { overlay = null; onTab(it) }, onTalk = ::talk, Modifier.align(Alignment.BottomCenter))
            }
            return
        }
    }
    // Back on another tab returns Home first; on Home it leaves the app as usual.
    BackHandler(enabled = tab != MainTab.HOME) { onTab(if (tab == MainTab.SETTINGS) MainTab.YOU else MainTab.HOME) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().then(if (tab == MainTab.HOME || tab == MainTab.PLAN) Modifier else Modifier.navigationBarsPadding().padding(bottom = 80.dp))) {
            when (tab) {
                MainTab.HOME -> HomeGlasses(viewModel, onOpen = ::open, onTab = onTab, onTalk = ::talk, onOpenCamera = ::openCamera)
                MainTab.PLAN -> PlanScreen(onOpen = { o -> if (o == "meals" || o == "timer" || o.startsWith("meal:")) open(o) })
                MainTab.TOOLS -> ToolsScreen(
                    onTalk = ::talk, onOpenCamera = ::openCamera, onOpen = ::open,
                    onInterpreter = { com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter.open(context) },
                    onSafety = { settingsPage = "privacy"; onTab(MainTab.SETTINGS) },
                )
                MainTab.YOU -> YouScreen(
                    onOpen = ::open, onSettings = { settingsPage = null; onTab(MainTab.SETTINGS) },
                    onReplayTour = { WelcomeTourState.replay() },
                )
                MainTab.SETTINGS -> androidx.compose.runtime.key(settingsPage) {
                    SettingsScreen(onBack = { onTab(MainTab.YOU) }, onTalk = ::talk, startPage = settingsPage)
                }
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
            // Tab labels grow with the text size only up to 120%: above that "Languages" was cut off (125%+) and the
            // pill can't get taller. The labels are short and the icons carry the meaning; screen readers read the label.
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val labelSize = (10f * minOf(fontScale, 1.2f) / fontScale).sp
            MainTab.entries.filter { it.inBar }.forEach { t ->
                val selected = t == tab || (t == MainTab.YOU && tab == MainTab.SETTINGS)
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onTab(t) }),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, contentDescription = null, tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Text(
                        t.label, fontSize = labelSize, letterSpacing = (-0.2).sp, maxLines = 1, softWrap = false,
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
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.size(30.dp)) }
        }
    }
}
