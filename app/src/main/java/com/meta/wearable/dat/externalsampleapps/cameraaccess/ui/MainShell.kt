package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.core.types.Permission
import com.meta.wearable.dat.core.types.PermissionStatus
import com.meta.wearable.dat.externalsampleapps.cameraaccess.LaunchRequest
import com.meta.wearable.dat.externalsampleapps.cameraaccess.R
import com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges
import com.meta.wearable.dat.externalsampleapps.cameraaccess.wearables.WearablesViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The app's main tabs (when not on the camera screen). */
enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    HISTORY("History", Icons.Outlined.History),
    LANGUAGES("Languages", Icons.Filled.Translate),
    SETTINGS("Settings", Icons.Filled.Settings),
}

/**
 * Home plus bottom tabs (Home, History, Languages, Settings): what used to be hidden inside Settings is one tap away.
 * The camera screen opens over it from "Start talking".
 */
@Composable
fun MainShell(
    viewModel: WearablesViewModel,
    onRequestWearablesPermission: suspend (Permission) -> PermissionStatus,
    tab: MainTab,
    onTab: (MainTab) -> Unit,
) {
    var showMemories by rememberSaveable { mutableStateOf(false) }
    if (showMemories) {
        MemoriesScreen(onBack = { showMemories = false })
        return
    }
    // Back on another tab returns Home first; on Home it leaves the app as usual.
    BackHandler(enabled = tab != MainTab.HOME) { onTab(MainTab.HOME) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(1f)) {
            when (tab) {
                MainTab.HOME -> HomeDashboard(viewModel, onRequestWearablesPermission, onOpenMemories = { showMemories = true }, onOpenTab = onTab)
                MainTab.HISTORY -> HistoryScreen(onBack = { onTab(MainTab.HOME) })
                MainTab.LANGUAGES -> LanguagesScreen(onBack = { onTab(MainTab.HOME) })
                MainTab.SETTINGS -> SettingsScreen(onBack = { onTab(MainTab.HOME) })
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            MainTab.entries.forEach { t ->
                NavigationBarItem(
                    selected = tab == t,
                    onClick = { onTab(t) },
                    icon = { Icon(t.icon, contentDescription = null) },
                    label = { Text(t.label) },
                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HomeDashboard(
    viewModel: WearablesViewModel,
    onRequestWearablesPermission: suspend (Permission) -> PermissionStatus,
    onOpenMemories: () -> Unit,
    onOpenTab: (MainTab) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = LocalActivity.current
    val nudges by LocationNudges.items.collectAsStateWithLifecycle()
    // Glasses camera when they're connected, otherwise the phone's.
    var useGlasses by rememberSaveable { mutableStateOf(true) }
    val glassesReady = uiState.hasActiveDevice
    val glassesChosen = useGlasses && glassesReady
    val events = remember { todaysEvents(context) }

    fun startCamera(talk: Boolean) {
        if (talk) LaunchRequest.request()
        if (glassesChosen) viewModel.navigateToStreaming(onRequestWearablesPermission) else viewModel.navigateToPhoneMode()
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(greeting(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Glasses
        Card {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.size(52.dp).background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.smart_glasses_icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ray-Ban Meta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            glassesReady -> "Connected"
                            uiState.isRegistered -> "Not nearby: open the case or put them on"
                            else -> "Not connected yet"
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!uiState.isRegistered) {
                    OutlinedButton(onClick = { activity?.let { viewModel.startRegistration(it) } }) { Text("Connect") }
                } else {
                    androidx.compose.material3.TextButton(onClick = { activity?.let { viewModel.startUnregistration(it) } }) { Text("Disconnect") }
                }
            }
        }

        // Start
        Button(
            onClick = { startCamera(talk = true) },
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(22.dp),
        ) {
            Icon(Icons.Filled.Mic, contentDescription = null)
            Text("  Start talking", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CameraChoice("Glasses camera", selected = glassesChosen, enabled = glassesReady, modifier = Modifier.weight(1f)) { useGlasses = true }
            CameraChoice("Phone camera", selected = !glassesChosen, enabled = true, modifier = Modifier.weight(1f)) { useGlasses = false }
        }

        // Today
        val today = events + nudges.take(3).map { it.message to "At ${it.place}" }
        Card {
            Text("TODAY", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (today.isEmpty()) {
                Text(
                    "Nothing planned. Say \"remind me to…\" or \"what's on my calendar?\"",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            today.take(5).forEach { (what, whenText) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(what, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(whenText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Quick actions
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAction("Interpreter", Icons.Filled.Translate, Modifier.weight(1f)) { Interpreter.open(context) }
            QuickAction("Read page", Icons.Outlined.Article, Modifier.weight(1f)) { startCamera(talk = true) }
            QuickAction("Look & do", Icons.Filled.DocumentScanner, Modifier.weight(1f)) { startCamera(talk = false) }
            QuickAction("Memories", Icons.Filled.Psychology, Modifier.weight(1f)) { onOpenMemories() }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

@Composable
private fun CameraChoice(label: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .heightIn(min = 48.dp)
            .background(if (selected) colors.primaryContainer else colors.background, RoundedCornerShape(14.dp))
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            (if (selected) "✓ " else "") + label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                selected -> colors.onPrimaryContainer
                enabled -> colors.onBackground
                else -> colors.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .heightIn(min = 84.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

/** The rest of today's calendar events ("Dentist" to "17:30"), when calendar access is allowed. */
private fun todaysEvents(context: Context): List<Pair<String, String>> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val now = System.currentTimeMillis()
    val end = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59) }.timeInMillis
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
        android.content.ContentUris.appendId(it, now)
        android.content.ContentUris.appendId(it, end)
    }.build()
    val time = SimpleDateFormat("HH:mm", Locale.getDefault())
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
            null, null, "${CalendarContract.Instances.BEGIN} ASC",
        )?.use { c ->
            buildList {
                while (c.moveToNext() && size < 3) {
                    add((c.getString(0) ?: "(no title)") to if (c.getInt(2) == 1) "All day" else time.format(Date(c.getLong(1))))
                }
            }
        } ?: emptyList()
    }.getOrDefault(emptyList())
}
