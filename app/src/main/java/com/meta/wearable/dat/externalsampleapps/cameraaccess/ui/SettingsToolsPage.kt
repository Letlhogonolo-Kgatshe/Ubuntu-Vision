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

/** Settings > Phone tools & alerts: permissions, alerts, notifications read aloud, location reminders. Split out of SettingsScreen.kt (28 Nov); the state is [SettingsUi]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsUi.SettingsToolsPage(onBack: () -> Unit, onTalk: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
        // ---- Permissions: each shows its real state, rechecked when you come back to the screen ----
        val ln = com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges
        @Suppress("UNUSED_EXPRESSION") locationTick
        @Suppress("UNUSED_EXPRESSION") resumeTick
        val toolsGranted = MainActivity.TOOL_PERMISSIONS.all {
            androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        Text("Permissions", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))) {
            PermissionRow(
                "Timers, reminders, calendar", "Notifications, calendar and alarms", toolsGranted,
                pendingOff = PermissionOff.isPending(PermissionOff.Row.TOOLS), onTurnOff = { turnOffRow = PermissionOff.Row.TOOLS },
                onCloseNow = { PermissionOff.closeApp(context as? android.app.Activity) },
            ) {
                toolPermissionLauncher.launch(MainActivity.TOOL_PERMISSIONS)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            PermissionRow(
                "Precise location", "For location reminders, place-tagged notes and the weather in your daily summary", ln.hasForegroundLocation(context),
                actionLabel = if (locationBlocked) "Open settings" else "Allow",
                pendingOff = PermissionOff.isPending(PermissionOff.Row.PRECISE_LOCATION), onTurnOff = { turnOffRow = PermissionOff.Row.PRECISE_LOCATION },
                onCloseNow = { PermissionOff.closeApp(context as? android.app.Activity) },
            ) {
                if (locationBlocked) openAppSettings()
                else {
                    locationAskedAt = System.currentTimeMillis()
                    fineLocationLauncher.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            }
            if (ln.hasForegroundLocation(context)) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                PermissionRow(
                    "Location all the time", "So location reminders work with the app closed", ln.hasBackgroundLocation(context),
                    pendingOff = PermissionOff.isPending(PermissionOff.Row.BACKGROUND_LOCATION) || PermissionOff.isPending(PermissionOff.Row.PRECISE_LOCATION),
                    onTurnOff = { turnOffRow = PermissionOff.Row.BACKGROUND_LOCATION },
                    onCloseNow = { PermissionOff.closeApp(context as? android.app.Activity) },
                ) {
                    backgroundLocationLauncher.launch(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            }
            // Also shown while access is still on after "Read notifications aloud" was switched off, so it can be taken back.
            if (readNotifications || NotificationPrefs.hasAccess(context)) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                PermissionRow(
                    "Notification access", "To read your notifications aloud", NotificationPrefs.hasAccess(context),
                    onTurnOff = { turnOffRow = PermissionOff.Row.NOTIFICATION_ACCESS },
                ) {
                    NotificationPrefs.openAccessSettings(context)
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            val smsGranted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.SEND_SMS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            PermissionRow(
                "SMS for SOS", "So SOS and Share my trip can text your emergency contact", smsGranted,
                actionLabel = if (smsBlocked) "Open settings" else "Allow",
                pendingOff = PermissionOff.isPending(PermissionOff.Row.SMS), onTurnOff = { turnOffRow = PermissionOff.Row.SMS },
                onCloseNow = { PermissionOff.closeApp(context as? android.app.Activity) },
            ) {
                if (smsBlocked) {
                    // Android won't show the dialog again: send them to OpenVision's page in Android Settings.
                    context.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } else {
                    smsAskedAt = System.currentTimeMillis()
                    sosPermissionLauncher.launch(arrayOf(android.Manifest.permission.SEND_SMS, android.Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            }
        }
        toolPermissionResult?.let { Hint(it) }
        sosPermissionResult?.let { Hint(it) }
        turnOffResult?.let { Hint(it) }
        turnOffRow?.let { row ->
            TurnOffDialog(
                row = row,
                onDismiss = { turnOffRow = null },
                onDone = { result -> turnOffRow = null; turnOffResult = result; locationTick++ },
            )
        }

        // ---- Alerts: one switch per kind. Off = no notification and no voice for that kind. ----
        Text("Alerts", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        SingleControl {
            var timersOn by remember { mutableStateOf(AlertSwitches.isOn(context, com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore.TIMER)) }
            var remindersOn by remember { mutableStateOf(AlertSwitches.isOn(context, com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore.REMINDER)) }
            var placesOn by remember { mutableStateOf(AlertSwitches.isOn(context, AlertSwitches.PLACE)) }
            SwitchRow("Timers and Pomodoro", "Off = they still count down on the Timer screen, but don't ring or speak.", timersOn) {
                timersOn = it; AlertSwitches.set(context, AlertSwitches.KEY_TIMERS, it)
            }
            SwitchRow("Reminders at a time", "\"Remind me to call Mom at 5pm\"", remindersOn) {
                remindersOn = it; AlertSwitches.set(context, AlertSwitches.KEY_REMINDERS, it)
            }
            SwitchRow("Location reminders", "\"...when I get to Checkers\"", placesOn) {
                placesOn = it; AlertSwitches.set(context, AlertSwitches.KEY_PLACES, it)
            }
            var weatherOn by remember { mutableStateOf(AlertSwitches.isOn(context, AlertSwitches.WEATHER)) }
            SwitchRow("Weather warnings", "Rain, storms, heat or cold today: one alert at about 06:30, only when it matters. Uses the area from your last briefing.", weatherOn) {
                weatherOn = it; AlertSwitches.set(context, AlertSwitches.KEY_WEATHER, it)
            }
            SwitchRow("Say timers and reminders out loud", "As well as the notification. Same as \"Say it out loud\" on the Timer screen.", alertsSpeak) {
                alertsSpeak = it; SettingsManager.alertsSpeak = it
            }
            Hint("Trip check-ins always show: they are part of your safety.")
        }

        // ---- Notifications ----
        SingleControl {
            SwitchRow("Read notifications aloud", "Through the glasses (or the phone speaker), for the apps you tick below.", readNotifications) {
                readNotifications = it
                if (it && !NotificationPrefs.hasAccess(context)) NotificationPrefs.openAccessSettings(context)
            }
            if (readNotifications) {
                SwitchRow("Only while OpenVision is open", "Off = also read them when the app is in the background.", readNotificationsOnlyWhenOpen) {
                    readNotificationsOnlyWhenOpen = it
                }
                if (seenApps.isEmpty()) {
                    Hint("Apps appear here after they send a notification. Leave this on for a bit, then come back to tick the ones to read.")
                }
                seenApps.forEach { app ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(value = app.packageName in allowedApps, role = Role.Checkbox) { NotificationPrefs.setAllowed(app.packageName, it) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(checked = app.packageName in allowedApps, onCheckedChange = null)
                        Text(app.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        // ---- Location reminders ----
        SettingsSection("Location reminders", summary = if (nudges.isEmpty()) "None" else "${nudges.size} active") {
            Hint("Say \"remind me to buy bread when I get to Checkers Sandton\" or \"...when I'm back here\".")
            LearnMore("How your data is stored", "Reminders stay on this phone. Nothing is uploaded.") {
                Hint("Each reminder (text, place name, coordinates) is saved only in OpenVision's private storage and deleted if you uninstall. Android itself watches for arrival; OpenVision keeps no location history. Looking up a place name sends just that name to the phone's map service (usually Google).")
            }
            nudges.forEach { n ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(n.message, style = MaterialTheme.typography.bodyLarge)
                        Text("${n.place} · ${n.radiusM.toInt()} m${if (n.repeat) " · every time" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.TextButton(onClick = { ln.remove(context, n.id) }) { Text("Delete") }
                }
            }
        }

        // ---- Daily summary: what "give me a summary of the day" includes ----
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))) {
            val on = com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.DailySummary.decode(SettingsManager.dailySummaryItems).filter { it.on }
            NavRow(Icons.Default.WbSunny, "Daily summary", if (on.isEmpty()) "Everything switched off" else on.joinToString(", ") { it.part?.title ?: it.text }) { save(); showDailySummary = true }
        }

    }
}
