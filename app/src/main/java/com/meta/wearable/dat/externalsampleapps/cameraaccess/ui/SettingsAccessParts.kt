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

// ---- Accessibility page (mockup docs/mockups/8-new-home/05-mockup-accessibility-page-profiles-text-colour-motion.png) ----

@Composable
internal fun GroupLabel(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = TypeScale.LABEL_SPACING, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() },
    )
}

internal class A11yTile(val icon: ImageVector, val label: String, val on: Boolean, val onToggle: (Boolean) -> Unit)

/**
 * One-tap profiles, text size / spacing steppers and colour & motion tiles. [tick] changes whenever several
 * settings were changed at once (a profile, Reset), so this re-reads them; [onChanged] asks the page to do that.
 */
@Composable
internal fun AccessibilityControls(tick: Int, onChanged: () -> Unit, earcons: Boolean, onEarcons: (Boolean) -> Unit) {
    val prefs by AccessibilityState.prefs.collectAsStateWithLifecycle()
    val profiles = remember(tick) { SettingsManager.a11yProfiles }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    fun change(block: () -> Unit) { block(); AccessibilityState.refresh(); onChanged() }

    // Text steppers first (owner testing): below the profiles, each tap made the text above them grow and pushed
    // the − / + buttons down, so quick repeated taps missed. Up here only the short page title sits above them.
    Column(verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        GroupLabel("Text")
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))) {
            StepperRow("Text size", AccessibilityPrefs.TEXT_LABELS, prefs.textSizeStep, "text size") { v -> change { SettingsManager.textSizeStep = v } }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            StepperRow("Line spacing", AccessibilityPrefs.SPACING_LABELS, prefs.lineSpacingStep, "line spacing") { v -> change { SettingsManager.lineSpacingStep = v } }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            StepperRow("Letter spacing", AccessibilityPrefs.SPACING_LABELS, prefs.letterSpacingStep, "letter spacing") { v -> change { SettingsManager.letterSpacingStep = v } }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        GroupLabel("One-tap profiles")
        A11yProfile.entries.chunked(if (isLargeText()) 1 else 2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
                pair.forEach { p ->
                    ProfileCard(p, on = p.id in profiles, modifier = Modifier.weight(1f).fillMaxHeight()) { on ->
                        setProfile(p, on, dark); onChanged()
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        GroupLabel("Colour and motion")
        val tiles = listOf(
            A11yTile(Icons.Default.DarkMode, "Dark contrast", prefs.contrast == SettingsManager.CONTRAST_DARK) { on ->
                change { SettingsManager.contrastMode = if (on) SettingsManager.CONTRAST_DARK else SettingsManager.CONTRAST_OFF }
            },
            A11yTile(Icons.Default.LightMode, "Light contrast", prefs.contrast == SettingsManager.CONTRAST_LIGHT) { on ->
                change { SettingsManager.contrastMode = if (on) SettingsManager.CONTRAST_LIGHT else SettingsManager.CONTRAST_OFF }
            },
            A11yTile(Icons.Default.Contrast, "Mono", prefs.mono) { on -> change { SettingsManager.monoColours = on } },
            A11yTile(Icons.Default.Pause, "Stop motion", prefs.stopMotion) { on -> change { SettingsManager.stopMotion = on } },
            A11yTile(Icons.Default.CenterFocusStrong, "Show focus", prefs.showFocus) { on -> change { SettingsManager.showFocus = on } },
            A11yTile(Icons.AutoMirrored.Filled.VolumeOff, "Mute tones", !earcons) { on -> onEarcons(!on) },
        )
        tiles.chunked(if (isLargeText()) 2 else 3).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
                row.forEach { t -> ToggleTile(t.icon, t.label, t.on, Modifier.weight(1f).fillMaxHeight(), t.onToggle) }
            }
        }
        Hint("Captions and tones also apply on the glasses. Profiles set the switches on this page; you can still change each one.")
    }
}

@Composable
internal fun ProfileCard(profile: A11yProfile, on: Boolean, modifier: Modifier, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .clip(shape)
            .background(if (on) cs.primaryContainer else cs.surfaceVariant, shape)
            .border(2.dp, if (on) cs.primary else Color.Transparent, shape)
            .toggleable(value = on, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(profile.icon, contentDescription = null, tint = if (on) cs.primary else cs.onSurface, modifier = Modifier.padding(end = 12.dp).size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(
                profile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                color = if (on) cs.onPrimaryContainer else cs.onSurface,
            )
            Text(profile.subtitle, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = if (on) cs.onPrimaryContainer else cs.onSurfaceVariant)
        }
    }
}

@Composable
internal fun StepperRow(title: String, labels: List<String>, step: Int, what: String, onStep: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val value = labels[step.coerceIn(labels.indices)]
    val label = @Composable { m: Modifier -> Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = m) }
    val controls = @Composable {
        IconButton(
            onClick = { onStep(step - 1) }, enabled = step > 0,
            modifier = Modifier.background(cs.background.copy(alpha = 0.6f), CircleShape).semantics { contentDescription = "Less $what" },
        ) { Icon(Icons.Default.Remove, contentDescription = null) }
        Text(
            value, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 76.dp).padding(horizontal = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "$title: $value" },
        )
        IconButton(
            onClick = { onStep(step + 1) }, enabled = step < labels.lastIndex,
            modifier = Modifier.background(cs.background.copy(alpha = 0.6f), CircleShape).semantics { contentDescription = "More $what" },
        ) { Icon(Icons.Default.Add, contentDescription = null) }
    }
    val pad = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    if (isLargeText()) {
        // Big text: the label gets its own line so it doesn't break mid-word beside the buttons.
        Column(pad, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            label(Modifier)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { controls() }
        }
    } else {
        Row(pad, verticalAlignment = Alignment.CenterVertically) {
            label(Modifier.weight(1f).padding(end = 8.dp))
            controls()
        }
    }
}

/** True when text is drawn at 140% or more (the phone's font size times the Text size step). */
@Composable
internal fun isLargeText() = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f

@Composable
internal fun ToggleTile(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val cs = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(shape)
            .background(if (on) cs.primaryContainer else cs.surfaceVariant, shape)
            .border(2.dp, if (on) cs.primary else Color.Transparent, shape)
            .toggleable(value = on, role = Role.Checkbox, onValueChange = onToggle)
            .heightIn(min = 88.dp)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = if (on) cs.primary else cs.onSurface, modifier = Modifier.size(26.dp))
        Text(
            label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, color = if (on) cs.onPrimaryContainer else cs.onSurface,
        )
    }
}
