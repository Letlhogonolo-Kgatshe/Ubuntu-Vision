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
import androidx.compose.animation.togetherWith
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTalk: () -> Unit = {},
    startPage: String? = null,
    /** Goes up each time the More tab is tapped while already on it: back to the menu, at the top. */
    reselect: Int = 0,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val ui = remember { SettingsUi(context).also { it.page = startPage } }
    with(ui) {
        toolPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val denied = result.filterValues { !it }.keys.map { it.substringAfterLast('.').lowercase().replace('_', ' ') }
            toolPermissionResult = if (denied.isEmpty()) "All phone tools allowed."
                else "Not allowed: ${denied.joinToString(", ")}. You can change this in Android Settings > Apps > Ubuntu Vision."
        }
        scope = rememberCoroutineScope()
        androidx.compose.runtime.LaunchedEffect(Unit) { FaceRecognition.known.collect { knownFaces = it } }
        androidx.compose.runtime.LaunchedEffect(Unit) { NotificationPrefs.seen.collect { seenApps = it } }
        androidx.compose.runtime.LaunchedEffect(Unit) { NotificationPrefs.allowed.collect { allowedApps = it } }
        androidx.compose.runtime.LaunchedEffect(Unit) { com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges.items.collect { nudges = it } }
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
            val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++ }
            lifecycleOwner.lifecycle.addObserver(obs)
            onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
        }
        fineLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
            val allowed = r[android.Manifest.permission.ACCESS_FINE_LOCATION] == true // this row is precise location; approximate alone isn't it
            val activity = context as? android.app.Activity
            val noDialog = !allowed && System.currentTimeMillis() - locationAskedAt < 500 && activity != null &&
                !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, android.Manifest.permission.ACCESS_FINE_LOCATION)
            if (noDialog) { locationBlocked = true; openAppSettings() }
            locationTick++
        }
        backgroundLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locationTick++ }
        sosPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
            val allowed = r[android.Manifest.permission.SEND_SMS] == true
            sosPermissionResult = if (allowed) "SMS allowed: SOS can send texts." else "SMS not allowed: SOS can't send texts."
            val activity = context as? android.app.Activity
            smsBlocked = !allowed && System.currentTimeMillis() - smsAskedAt < 500 && activity != null &&
                !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, android.Manifest.permission.SEND_SMS)
            locationTick++
        }
        contactPicker = rememberLauncherForActivityResult(object : androidx.activity.result.contract.ActivityResultContract<Unit?, android.net.Uri?>() {
            override fun createIntent(context: android.content.Context, input: Unit?) =
                android.content.Intent(android.content.Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            override fun parseResult(resultCode: Int, intent: android.content.Intent?) = intent?.data
        }) { uri ->
            if (uri != null) {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
                    null, null, null,
                )?.use { c -> if (c.moveToFirst()) { sosName = c.getString(0) ?: ""; sosNumber = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.sanitizeInput(c.getString(1) ?: "") } }
            }
        }
        androidx.compose.runtime.LaunchedEffect(reselect) {
            if (reselect > 0) { save(); showMenu(); scrollFor(null).animateScrollTo(0) }
        }
        // Back (gesture or button) saves and goes one page back, then leaves Settings from the menu;
        // sub-screens below handle their own back first.
        BackHandler { save(); if (!goBack()) onBack() }
        if (showHistory) { HistoryScreen(onBack = { showHistory = false }); return }
        if (showActivityLog) { ActivityLogScreen(onBack = { showActivityLog = false }); return }
        if (showLanguages) { LanguagesScreen(onBack = { showLanguages = false }); return }
        if (showMeetings) { MeetingsScreen(onBack = { showMeetings = false }); return }
        if (showTrolley) { TrolleyScreen(onBack = { showTrolley = false }, onOpenCamera = onTalk); return }
        if (showMemory) { MemoriesScreen(onBack = { showMemory = false }); return }
        if (showPhotos) { GalleryScreen(onBack = { showPhotos = false }); return }
        if (showDocuments) { DocumentsScreen(onBack = { showDocuments = false }); return }
        if (showDailySummary) { DailySummaryScreen(onBack = { showDailySummary = false }); return }
        if (showCommands) { WhatCanISayScreen(onBack = { showCommands = false }, onTalk = { showCommands = false; onTalk() }); return }


        // Pages slide in from the right going forward and back out to the right going back.
        androidx.compose.animation.AnimatedContent(
            targetState = page,
            transitionSpec = {
                val dir = if (navigatingBack) -1 else 1
                (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(260)) { w -> dir * w / 4 } +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260))) togetherWith
                    (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(220)) { w -> -dir * w / 4 } +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)))
            },
            modifier = modifier.fillMaxSize(),
            label = "settings page",
        ) { shown ->
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            // The menu is a tab (big title, no back arrow); its pages get a back button.
            val pageTitle = SETTINGS_PAGES.firstOrNull { it.first == shown }?.second
            if (pageTitle == null) TabHeader("Settings")
            else SubHeader(pageTitle, onBack = { save(); goBack() }) {
                if (shown == "access") {
                    // Big text: just the icon, so the page title keeps its room.
                    if (isLargeText()) IconButton(onClick = { showA11yReset = true }) { Icon(Icons.Default.Refresh, contentDescription = "Reset accessibility") }
                    else OutlinedButton(onClick = { showA11yReset = true }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Reset", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // each page keeps where you were while it's in the history, so Back returns to the same spot
                    .verticalScroll(scrollFor(shown))
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(SectionGap),
            ) {
                when (shown) {
                    null -> SettingsMenuPage(onBack, onTalk)
                    "ai" -> SettingsAiPage(onBack, onTalk)
                    "voice" -> VoiceSettingsPage(onManageDownloads = { save(); page = "data" })
                    "data" -> OfflineDataPage()
                    "access" -> SettingsAccessPage(onBack, onTalk)
                    "privacy" -> SettingsPrivacyPage(onBack, onTalk)
                    "tools" -> SettingsToolsPage(onBack, onTalk)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        }

        if (showA11yReset) {
            AlertDialog(
                onDismissRequest = { showA11yReset = false },
                title = { Text("Reset accessibility?") },
                text = { Text("Profiles, text size and spacing, contrast, motion, captions, tones and assistive mode go back to the defaults. Your theme and colour are kept.") },
                confirmButton = {
                    TextButton(onClick = { SettingsManager.resetAccessibility(); reloadAccess(); showA11yReset = false }) { Text("Reset") }
                },
                dismissButton = { TextButton(onClick = { showA11yReset = false }) { Text("Cancel") } },
            )
        }

        if (showDeleteAll) DeleteAllDialog(onDismiss = { showDeleteAll = false })
        if (showBackup) BackupDialog(onDismiss = { showBackup = false })
        if (showRestore) RestoreDialog(onDismiss = { showRestore = false })

        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = { Text("Reset all settings?") },
                text = { Text("Your keys, backend choice and preferences go back to the defaults. Conversations, notes, meetings, faces and downloaded language models are kept.") },
                confirmButton = {
                    TextButton(onClick = { SettingsManager.resetAll(); reload(); reloadAccess(); showResetDialog = false }) {
                        Text("Reset", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } },
            )
        }
    }
}
