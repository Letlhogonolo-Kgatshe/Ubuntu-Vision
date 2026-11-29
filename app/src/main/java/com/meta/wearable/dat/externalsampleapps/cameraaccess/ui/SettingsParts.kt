package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.layout.width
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

// Spacing scale used on the Settings pages: 8 / 12 / 16 / 24 dp.
internal val SectionGap = 24.dp
internal val ItemGap = 12.dp

/** Category pages of Settings: id to title. */
internal val SETTINGS_PAGES = listOf(
    "ai" to "AI & voice",
    "voice" to "Assistant voice",
    "access" to "Accessibility", // the menu row still says "Accessibility & display"
    "tools" to "Phone tools & alerts",
    "privacy" to "Safety & privacy",
    "data" to "Offline & data",
)

/**
 * A setting that is really one control (a switch, maybe with options that appear when it's on): no header
 * repeating its label, the control itself leads. Sections with headers are for groups of several controls.
 */
@Composable
internal fun SingleControl(content: @Composable () -> Unit) {
    SettingsCard(content)
}

/** Settings v2 (approved mockup, 28 Nov): a rounded card in the tile colour holding a group of controls. */
@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(ItemGap),
    ) { content() }
}

/** Small-caps group label above a card ("THEME", "ON THE CAMERA SCREEN"); a heading for TalkBack. */
@Composable
internal fun SettingsLabel(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = TypeScale.LABEL_SPACING, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp).semantics { heading() },
    )
}

/**
 * A group of settings (Settings v2, approved mockup 28 Nov): a small-caps label and a card, always open. It replaced
 * the fold-out headers; [summary] and [startOpen] are kept so callers didn't need to change.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun SettingsSection(title: String, summary: String = "", startOpen: Boolean = false, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsLabel(title)
        SettingsCard(content)
    }
}

/**
 * One choice out of a few as a segmented control (the theme: Auto, Light, Dark). Every segment is the same width and
 * height, one line each, with an optional icon; [spoken] gives TalkBack a fuller name ("Follow phone" for Auto).
 */
@Composable
internal fun <T> Segmented(
    options: List<Pair<T, String>>, selected: T, icons: List<ImageVector?> = emptyList(),
    spoken: List<String?> = emptyList(), onPick: (T) -> Unit,
) {
    Row(
        // At large text a label wraps and the control grows; all options stay the same height. Never clipped.
        Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).heightIn(min = 56.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, (value, label) ->
            val on = value == selected
            val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Row(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(12.dp))
                    .selectable(selected = on, role = Role.RadioButton) { onPick(value) }
                    .then(spoken.getOrNull(i)?.let { d -> Modifier.semantics { contentDescription = d } } ?: Modifier)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                icons.getOrNull(i)?.let { Icon(it, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp).padding(end = 0.dp)) }
                if (icons.getOrNull(i) != null) Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = fg, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp), fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.SemiBold else null)
            }
        }
    }
}

@Composable
internal fun Hint(text: String, error: Boolean = false, beside: Boolean = false) {
    // beside = in a narrow column next to a switch, arrow or button: left-aligned, as justifying made wide gaps there.
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.let { if (beside) it.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Start) else it },
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun NavRow(icon: ImageVector, title: String, subtitle: String, hue: RowHue = RowHue.BLUE, onClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A coloured circle per kind of setting (polish, 28 Nov): blue AI and help, purple accessibility, amber
        // alerts and your day, red safety, teal your saved things, green shopping, grey the log.
        Box(Modifier.size(38.dp).background(Color(if (dark) hue.dark else hue.light), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (dark) Color(0xFF111827) else Color.White)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(subtitle, beside = true)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** An icon in a coloured circle, as on the More list (also Languages). */
@Composable
internal fun IconDot(icon: ImageVector, hue: RowHue) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    Box(Modifier.size(38.dp).background(Color(if (dark) hue.dark else hue.light), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (dark) Color(0xFF111827) else Color.White)
    }
}

/** Icon-circle colours for [NavRow], light and dark theme. */
internal enum class RowHue(val light: Long, val dark: Long) {
    BLUE(0xFF2563EB, 0xFF60A5FA), GREEN(0xFF15803D, 0xFF4ADE80), PURPLE(0xFF7C3AED, 0xFFA78BFA),
    RED(0xFFDC2626, 0xFFF87171), TEAL(0xFF0F766E, 0xFF2DD4BF), AMBER(0xFFB45309, 0xFFFBBF24), GREY(0xFF4B5563, 0xFF9CA3AF),
}


@Composable
internal fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // weight(1f) keeps long text from pushing the switch off the screen
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(subtitle, beside = true)
        }
        Switch(checked = checked, onCheckedChange = null) // the row handles it
    }
}

@Composable
internal fun BackendOption(title: String, summary: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null) // the row handles it
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(summary, beside = true)
        }
    }
}

@Composable
internal fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label) }, placeholder = { Text(placeholder) },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
    )
}

/**
 * API keys and tokens: hidden by default, with an eye button to show them. With "Also lock private screens" on, showing
 * or changing a saved key asks for the fingerprint first (an empty field can be filled freely: there's nothing to see).
 */
@Composable
internal fun SecretField(value: String, onValueChange: (String) -> Unit, label: String, placeholder: String, error: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var visible by remember { mutableStateOf(false) }
    val open = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.rememberPrivateOpen()
    // Decided when the field first shows, so typing a new key into an empty field doesn't lock it halfway through.
    val hadKey = remember { value.isNotEmpty() }
    val guarded = !open && hadKey
    androidx.compose.runtime.LaunchedEffect(open) { if (!open) visible = false }
    val interactions = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val stillGuarded by androidx.compose.runtime.rememberUpdatedState(guarded)
    androidx.compose.runtime.LaunchedEffect(interactions) {
        interactions.interactions.collect {
            if (it is androidx.compose.foundation.interaction.PressInteraction.Release && stillGuarded) {
                com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To change your keys") {}
            }
        }
    }
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label) }, placeholder = { Text(placeholder) },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        readOnly = guarded,
        interactionSource = interactions,
        visualTransformation = if (visible && !guarded) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrect = false),
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        trailingIcon = {
            IconButton(onClick = {
                if (visible) visible = false
                else com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see your keys") { visible = true }
            }) {
                Icon(
                    if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide" else "Show",
                )
            }
        },
    )
}

/** A private list's stand-in until the fingerprint check: a short line and a Show button. */
@Composable
internal fun PrivateHidden(text: String, onShow: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        PillButton(onClick = onShow) { Text("Show") }
    }
}

/**
 * The SOS audio clips (files/sos, a minute each, newest first): play, stop and delete. Hidden behind the fingerprint
 * check when "Also lock private screens" is on.
 */
@Composable
internal fun SosRecordingsSection() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dir = remember { java.io.File(context.filesDir, "sos") }
    var refresh by remember { mutableStateOf(0) }
    val clips = remember(refresh) {
        dir.listFiles { f -> f.isFile && f.name.endsWith(".m4a") }?.sortedByDescending { it.lastModified() }.orEmpty()
    }
    var playing by remember { mutableStateOf<String?>(null) }
    val player = remember { arrayOfNulls<android.media.MediaPlayer>(1) }
    fun stop() { player[0]?.let { runCatching { it.stop() }; it.release() }; player[0] = null; playing = null }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { stop() } }
    val open = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.rememberPrivateOpen()
    androidx.compose.runtime.LaunchedEffect(open) { if (!open) stop() }
    var confirmDelete by remember { mutableStateOf<java.io.File?>(null) }

    SettingsSection("SOS recordings", summary = if (clips.isEmpty()) "None" else "${clips.size} saved") {
        Hint("Each SOS records a minute of sound on this phone, so there's a record of what happened. They stay on this phone.")
        when {
            clips.isEmpty() -> Text("None yet.", style = MaterialTheme.typography.bodyMedium)
            !open -> PrivateHidden("Recordings are hidden until you check it's you.") { com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see SOS recordings") {} }
            else -> clips.forEach { clip ->
                val whenText = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(clip.lastModified()))
                val isPlaying = playing == clip.name
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (isPlaying) stop()
                        else {
                            stop()
                            runCatching {
                                player[0] = android.media.MediaPlayer().apply {
                                    setDataSource(clip.absolutePath)
                                    setOnCompletionListener { stop() }
                                    prepare(); start()
                                }
                                playing = clip.name
                            }.onFailure { stop() }
                        }
                    }) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "Stop $whenText" else "Play $whenText")
                    }
                    Column(Modifier.weight(1f)) {
                        Text(whenText, style = MaterialTheme.typography.bodyLarge)
                        Hint("${(clip.length() + 1023) / 1024} KB", beside = true)
                    }
                    TextButton(
                        onClick = { confirmDelete = clip },
                        modifier = Modifier.semantics { contentDescription = "Delete recording from $whenText" },
                    ) { Text("Delete") }
                }
            }
        }
    }

    confirmDelete?.let { clip ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this recording?") },
            text = { Text("It can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    if (playing == clip.name) stop()
                    clip.delete(); confirmDelete = null; refresh++
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

/** WhatsApp-style colour picker: a grid of circles, the chosen one ringed with a tick. */
/** Colour pairs as split circles (accent on top, tile colour below), the chosen one ringed, its name shown. */
@Composable
internal fun AccentGrid(selected: String?, onPick: (String) -> Unit) {
    val ring = MaterialTheme.colorScheme.primary
    val chosen = ACCENTS.firstOrNull { it.id == selected } ?: ACCENTS.first()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(chosen.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ACCENTS.forEach { pair ->
                val isOn = pair.id == chosen.id
                Box(
                    Modifier.size(58.dp)
                        .border(2.dp, if (isOn) ring else Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .selectable(selected = isOn, role = Role.RadioButton, onClick = { onPick(pair.id) })
                        .semantics { contentDescription = pair.name },
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().weight(1f).background(pair.swatch))
                        Box(Modifier.fillMaxWidth().weight(1f).background(pair.tile))
                    }
                }
            }
        }
    }
}

/**
 * A permission with its real state: a tick and "Allowed" with a "Turn off" button, or an Allow (or "Open settings")
 * button. [pendingOff]: Android has been asked to revoke it when the app closes, so it is still allowed until then.
 */
@Composable
internal fun PermissionRow(
    title: String, subtitle: String, granted: Boolean, actionLabel: String = "Allow",
    pendingOff: Boolean = false, onTurnOff: (() -> Unit)? = null, onCloseNow: (() -> Unit)? = null,
    onAllow: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(subtitle, beside = true)
        }
        if (granted && pendingOff) {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(" Off when closed", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onCloseNow != null) {
                    TextButton(onClick = onCloseNow, modifier = Modifier.semantics { contentDescription = "Close Ubuntu Vision now to turn off $title" }) { Text("Close now") }
                }
            }
        } else if (granted) {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(" Allowed", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (onTurnOff != null) {
                    TextButton(onClick = onTurnOff, modifier = Modifier.semantics { contentDescription = "Turn off: $title" }) { Text("Turn off") }
                }
            }
        } else {
            androidx.compose.material3.Button(onClick = onAllow, modifier = Modifier.semantics { contentDescription = "$actionLabel: $title" }) { Text(actionLabel) }
        }
    }
}

/**
 * Confirms taking a permission back and says honestly when it happens: runtime permissions on Android 13+ go
 * when Ubuntu Vision closes (offering to close it now); special access and Android 12 open Android's own settings.
 */
@Composable
internal fun TurnOffDialog(row: PermissionOff.Row, onDismiss: () -> Unit, onDone: (String?) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val name = when (row) {
        PermissionOff.Row.TOOLS -> "notifications and calendar"
        PermissionOff.Row.PRECISE_LOCATION -> "precise location"
        PermissionOff.Row.BACKGROUND_LOCATION -> "location all the time"
        PermissionOff.Row.NOTIFICATION_ACCESS -> "notification access"
        PermissionOff.Row.SMS -> "SMS"
    }
    val effect = when (row) {
        PermissionOff.Row.TOOLS -> "Timers, reminders and Pomodoro can't alert you, and the assistant can't read or add calendar events. Approximate location stays (the daily briefing uses it for weather)."
        PermissionOff.Row.PRECISE_LOCATION -> "Location reminders and place-tagged notes stop, and \"all the time\" goes with it. Approximate location stays for the weather."
        PermissionOff.Row.BACKGROUND_LOCATION -> "Location reminders then only work while Ubuntu Vision is open."
        PermissionOff.Row.NOTIFICATION_ACCESS -> "Ubuntu Vision stops reading your notifications aloud and can't answer or end calls by voice."
        PermissionOff.Row.SMS -> "SOS and Share my trip can't text your emergency contact any more. Think twice: this is your safety net."
    }
    val inApp = PermissionOff.canRevokeInApp(row)
    val how = when {
        inApp -> "Android turns it off when Ubuntu Vision is closed, not straight away. Until then it stays allowed."
        row == PermissionOff.Row.NOTIFICATION_ACCESS -> "Android only lets you change this in its own settings: switch Ubuntu Vision off on the next screen."
        else -> "This phone's Android version only lets you change this in its own settings: open Permissions and choose Don't allow."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Turn off $name?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(effect)
                Text(how)
                // Exact alarms are special access: only Android's "Alarms & reminders" page can take them back.
                if (row == PermissionOff.Row.TOOLS && PermissionOff.exactAlarmsAllowed(context)) {
                    Hint("On-time alarms (\"Alarms & reminders\") are separate special access.")
                    TextButton(onClick = { PermissionOff.openAlarmAccess(context); onDone(null) }) { Text("Open alarm settings") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    row == PermissionOff.Row.NOTIFICATION_ACCESS -> {
                        PermissionOff.openNotificationAccess(context, com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationReaderService::class.java)
                        onDone(null)
                    }
                    inApp && PermissionOff.requestOnClose(context, row) ->
                        onDone("${name.replaceFirstChar(Char::titlecase)} will be turned off when Ubuntu Vision closes. Tap Close now, or just leave the app.")
                    else -> { PermissionOff.openAppSettings(context); onDone(null) }
                }
            }) { Text(if (inApp) "Turn off" else "Open settings") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** One short line, with the details folded behind it. */
@Composable
internal fun LearnMore(title: String, summary: String, details: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .clickable(onClickLabel = if (open) "Hide details" else "Show details") { open = !open }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Hint(summary, beside = true)
            }
            Icon(if (open) Icons.Default.ExpandMore else Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        if (open) details()
    }
}


/**
 * The offline brain (Gemma 4 on the phone): download / remove with the size, how it runs, and the automatic
 * fallback for the cloud backends. Open when it's the chosen AI; a closed section otherwise.
 */
@Composable
internal fun OfflineBrainSection(chosen: Boolean) {
    val pack by OfflineBrain.pack.collectAsStateWithLifecycle()
    val brain by OfflineBrain.brain.collectAsStateWithLifecycle()
    var saveMemory by remember { mutableStateOf(SettingsManager.offlineSaveMemory) }
    var fallback by remember { mutableStateOf(SettingsManager.offlineFallback) }
    var confirmDownload by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    val size = OfflineText.size(OfflineBrain.MODEL_BYTES)
    val status = when (val p = pack) {
        OfflineBrain.Pack.Missing -> "Not downloaded · $size"
        is OfflineBrain.Pack.Downloading -> "Downloading ${OfflineText.size(p.done)} of ${OfflineText.size(p.total)}"
        is OfflineBrain.Pack.Paused -> "Paused at ${OfflineText.size(p.done)} of $size"
        OfflineBrain.Pack.Verifying -> "Checking the download…"
        OfflineBrain.Pack.Ready -> when (val b = brain) {
            is OfflineBrain.Brain.Loading -> if (b.firstGpu) "Getting the offline brain ready (about a minute, once)…" else "Loading…"
            is OfflineBrain.Brain.Loaded -> "Ready · running on the ${b.backend}"
            is OfflineBrain.Brain.Failed -> b.message
            OfflineBrain.Brain.Unloaded -> "Downloaded · $size"
        }
        is OfflineBrain.Pack.Failed -> p.message
    }
    SettingsSection("Offline brain", summary = status, startOpen = chosen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Gemma 4 E2B", style = MaterialTheme.typography.bodyLarge)
                Hint(status, error = pack is OfflineBrain.Pack.Failed || brain is OfflineBrain.Brain.Failed, beside = true)
                (pack as? OfflineBrain.Pack.Paused)?.let { Hint(it.reason, beside = true) }
                (pack as? OfflineBrain.Pack.Downloading)?.let {
                    androidx.compose.material3.LinearProgressIndicator(progress = { it.done.toFloat() / it.total }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                if (pack == OfflineBrain.Pack.Verifying || brain is OfflineBrain.Brain.Loading) {
                    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
            when (pack) {
                OfflineBrain.Pack.Ready -> PillButton(onClick = { confirmRemove = true }) { Text("Remove") }
                is OfflineBrain.Pack.Downloading -> PillButton(onClick = { OfflineBrain.pauseDownload() }) { Text("Pause") }
                OfflineBrain.Pack.Verifying -> {}
                is OfflineBrain.Pack.Paused -> PillButton(onClick = { OfflineBrain.download() }) { Text("Resume") }
                else -> PillButton(onClick = { confirmDownload = true }) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp)); Text("Download")
                }
            }
        }
        Hint("Answers spoken questions with no internet, in one or two sentences, in your chosen voice. Speech recognition uses the phone's offline mode: download your language in the Google app's offline speech settings.")
        SwitchRow("Save memory", "Run on the processor instead of the graphics chip: the first word comes a little later, but it uses about 0.7 GB less memory.", saveMemory) {
            saveMemory = it; SettingsManager.offlineSaveMemory = it
        }
        if (!chosen) SwitchRow("Answer offline when there's no signal", "With a cloud AI chosen: short questions get a short offline answer when there's no internet or the AI is busy, and it says so.", fallback) {
            fallback = it; SettingsManager.offlineFallback = it
        }
    }
    if (confirmDownload) AlertDialog(
        onDismissRequest = { confirmDownload = false },
        title = { Text("Download the offline brain?") },
        text = { Text("Gemma 4 is $size. It downloads on Wi-Fi only, never on mobile data, can be paused and resumed, and can be removed here any time. It needs about ${OfflineText.size(OfflineBrain.MODEL_BYTES + 1_500_000_000L)} of free space, including its speed-up cache.") },
        confirmButton = { TextButton(onClick = { confirmDownload = false; OfflineBrain.download() }) { Text("Download") } },
        dismissButton = { TextButton(onClick = { confirmDownload = false }) { Text("Not now") } },
    )
    if (confirmRemove) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        title = { Text("Remove the offline brain?") },
        text = { Text("This frees ${OfflineText.size(OfflineBrain.bytesOnPhone())}. Getting it back means downloading $size again on Wi-Fi.") },
        confirmButton = { TextButton(onClick = { confirmRemove = false; OfflineBrain.remove() }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Keep") } },
    )
}
