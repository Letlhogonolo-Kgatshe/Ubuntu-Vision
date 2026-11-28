package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.BrightnessAuto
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

/** Settings > Accessibility & display: profiles, text, colours, captions, tones, assistive mode. Split out of SettingsScreen.kt (28 Nov); the state is [SettingsUi]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsUi.SettingsAccessPage(onBack: () -> Unit, onTalk: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
        AccessibilityControls(tick = a11yTick, onChanged = { reloadAccess() }, earcons = earcons, onEarcons = { earcons = it; SettingsManager.earconsEnabled = it })

        // ---- Captions & cues ----
        SettingsSection("Captions & cues", summary = listOfNotNull("Captions".takeIf { captions }, "tones".takeIf { earcons }, "vibration".takeIf { haptics }).joinToString(" · ").ifEmpty { "All off" }) {
            SwitchRow("Live captions", "Show what you and the assistant say over the camera view.", captions) { captions = it; SettingsManager.captionsEnabled = it }
            SwitchRow("Tones", "A short sound when the assistant starts, stops, or hears the wake word (heard in the glasses).", earcons) { earcons = it; SettingsManager.earconsEnabled = it }
            SwitchRow("Vibration", "The phone vibrates at the same moments.", haptics) { haptics = it; SettingsManager.hapticsEnabled = it }
        }

        // ---- Appearance ----
        val themeMode by ThemeState.mode.collectAsStateWithLifecycle()
        val accentId by ThemeState.accent.collectAsStateWithLifecycle()
        val accentName = ACCENTS.firstOrNull { it.id == accentId }?.name ?: "Ubuntu Vision teal"
        SettingsSection("Appearance", summary = (when (themeMode) { ThemeState.LIGHT -> "Light"; ThemeState.DARK -> "Dark"; else -> "Follow phone" }) + " · " + accentName, startOpen = true) {
            Text("Theme", style = MaterialTheme.typography.titleSmall)
            Segmented(
                listOf(ThemeState.SYSTEM to "Auto", ThemeState.LIGHT to "Light", ThemeState.DARK to "Dark"), themeMode,
                icons = listOf(Icons.Default.BrightnessAuto, Icons.Default.LightMode, Icons.Default.DarkMode),
                spoken = listOf("Auto, follow the phone", "Light", "Dark"),
            ) { ThemeState.setMode(it) }
            if (themeMode == ThemeState.SYSTEM) Hint("Auto follows your phone: light by day, dark when the phone is dark.")
            Text("Colour", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
            Hint("The top colour is for buttons and highlights; the bottom one tints cards and tiles.")
            AccentGrid(selected = accentId) { ThemeState.setAccent(it) }
            Hint("The camera home screen always stays dark so the video stands out.")
        }

        // ---- Assistive mode (low vision) ----
        SingleControl {
            SwitchRow("Assistive mode (blind / low vision)", "Hazards first, clock-position directions, exact text reading. Applies from the next conversation.", assistiveMode) {
                assistiveMode = it; SettingsManager.assistiveMode = it
            }
            if (assistiveMode) {
                Hint("Automatic glance checks (Gemini Live): every few seconds the assistant looks and mentions anything new that matters, or says \"Clear\". Uses more data.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15 s", 30 to "30 s", 60 to "60 s").forEach { (sec, label) ->
                        androidx.compose.material3.FilterChip(selected = glanceSeconds == sec, onClick = {
                            glanceSeconds = sec; SettingsManager.assistiveGlanceSeconds = sec
                        }, label = { Text(label) })
                    }
                }
            }
        }

    }
}
