package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertSwitches
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PermissionOff
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageHistory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.findFragmentActivity
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.BuildConfig
import com.meta.wearable.dat.externalsampleapps.cameraaccess.MainActivity
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.CloudChat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.VoicePreview
import com.meta.wearable.dat.externalsampleapps.cameraaccess.faces.FaceRecognition
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationPrefs
import kotlinx.coroutines.launch

/** The Settings menu: search, the page list, the screens under More, developer switch and Reset. Split out of SettingsScreen.kt (28 Nov); the state is [SettingsUi]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsUi.SettingsMenuPage(onBack: () -> Unit, onTalk: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
        // ---- Search (owner, 28 Nov): type a word, tap a result to go straight to that setting ----
        val PS = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens
        fun openEntry(e: com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsIndex.Entry) {
            save(); settingsQuery = ""
            when (e.opens) {
                "history" -> PS.open(context, "To see your conversation history") { showHistory = true }
                "activity" -> PS.open(context, "To see what Ubuntu Vision did") { showActivityLog = true }
                "memory" -> PS.open(context, "To see what the assistant remembers") { showMemory = true }
                "documents" -> PS.open(context, "To see your documents") { showDocuments = true }
                "meetings" -> showMeetings = true
                "trolley" -> showTrolley = true
                "photos" -> showPhotos = true
                "commands" -> showCommands = true
                "welcomeTour" -> WelcomeTourState.replay()
                "dailySummary" -> showDailySummary = true
                else -> { e.section?.let { SettingsManager.setSectionOpen(it, true) }; page = e.page }
            }
        }
        androidx.compose.material3.OutlinedTextField(
            value = settingsQuery, onValueChange = { settingsQuery = it.take(40) },
            placeholder = { Text("Search settings") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (settingsQuery.isNotEmpty()) IconButton(onClick = { settingsQuery = "" }) { Icon(Icons.Default.Clear, contentDescription = "Clear search") }
            },
            singleLine = true, shape = RoundedCornerShape(28.dp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search settings" },
        )
        if (settingsQuery.isNotBlank()) {
            val results = remember(settingsQuery) { com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsIndex.search(settingsQuery) }
            if (results.isEmpty()) {
                Hint("Nothing found for \"${settingsQuery.trim()}\". Try another word, like voice, lock, text or SOS.")
            } else Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
            ) {
                results.forEachIndexed { i, e ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 16.dp))
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .clickable(role = Role.Button, onClickLabel = "Open") { openEntry(e) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.bodyLarge)
                            Hint(e.where, beside = true)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (settingsQuery.isBlank()) {
        // ---- Setting categories ----
        val backendName = when (aiBackend) {
            SettingsManager.BACKEND_OPENCLAW -> "OpenClaw"; SettingsManager.BACKEND_OPENAI -> "OpenAI"
            SettingsManager.BACKEND_CLAUDE -> "Claude"; SettingsManager.BACKEND_OFFLINE -> "Offline brain"; else -> "Gemini Live"
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsLabel("Settings")
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
        ) {
            NavRow(Icons.Default.RecordVoiceOver, "AI & voice", "$backendName · keys, voice, wake word, web search", RowHue.BLUE) { page = "ai" }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.Accessibility, "Accessibility & display", "Captions, tones, theme, assistive mode", RowHue.PURPLE) { page = "access" }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.Notifications, "Phone tools & alerts", "Read notifications, timers, calendar, location reminders", RowHue.AMBER) { page = "tools" }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.Security, "Safety & privacy", "Emergency contact, known faces, camera, back up or delete my data", RowHue.RED) { page = "privacy" }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.CloudDownload, "Offline & data", "Data saver, natural voices, offline translator and brain", RowHue.TEAL) { page = "data" }
        }
        }

        // ---- Places with no tab of their own (Languages and Plan are tabs) ----
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsLabel("Your things and help")
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
        ) {
            NavRow(Icons.Default.Mic, "What can I say?", "Every voice command, tap one to try it", RowHue.BLUE) { save(); showCommands = true }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.Info, "Replay the welcome tour", "Choose your AI, permissions, voice and a first question", RowHue.BLUE) { save(); WelcomeTourState.replay() }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.History, "Conversation history", "Past conversations with the assistant", RowHue.TEAL) { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see your conversation history") { showHistory = true } }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.ManageHistory, "What Ubuntu Vision did", "Every action the assistant took, when and how it went", RowHue.GREY) { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see what Ubuntu Vision did") { showActivityLog = true } }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.Psychology, "Memory", "What the assistant remembers about you", RowHue.TEAL) { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see what the assistant remembers") { showMemory = true } }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.EventNote, "Meetings", "Recorded meeting notes and summaries", RowHue.TEAL) { save(); showMeetings = true }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.ShoppingCart, "Grocery trolley", "Running total in rand against your budget", RowHue.GREEN) { save(); showTrolley = true }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.PhotoLibrary, "Photos", "Pictures taken with the Photo button", RowHue.TEAL) { save(); showPhotos = true }
            HorizontalDivider(Modifier.padding(start = 56.dp))
            NavRow(Icons.Default.Description, "Your documents", "Manuals, recipes and guides to ask about", RowHue.TEAL) { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see your documents") { showDocuments = true } }
        }
        }
        }

        // ---- Developer ----
        SettingsLabel("Advanced")
        if (BuildConfig.DEBUG) {
            SingleControl {
                SwitchRow("Show debug tools", "The mock-glasses button for testing without hardware.", developerMode) { developerMode = it; SettingsManager.developerMode = it } // applies at once
            }
        }

        OutlinedButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        ) { Text("Reset all settings") }

        Text(
            "Ubuntu Vision ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

    }
}
