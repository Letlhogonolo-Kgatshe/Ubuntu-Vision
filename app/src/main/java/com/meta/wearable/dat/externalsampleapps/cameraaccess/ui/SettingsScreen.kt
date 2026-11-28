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

// Spacing scale used on this screen: 8 / 12 / 16 / 24 dp.
private val SectionGap = 24.dp
private val ItemGap = 12.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTalk: () -> Unit = {},
) {
    var geminiAPIKey by remember { mutableStateOf(SettingsManager.geminiAPIKey) }
    var systemPrompt by remember { mutableStateOf(SettingsManager.geminiSystemPrompt) }
    var openClawHost by remember { mutableStateOf(SettingsManager.openClawHost) }
    var openClawPort by remember { mutableStateOf(SettingsManager.openClawPort.toString()) }
    var openClawHookToken by remember { mutableStateOf(SettingsManager.openClawHookToken) }
    var openClawGatewayToken by remember { mutableStateOf(SettingsManager.openClawGatewayToken) }
    var videoStreamingEnabled by remember { mutableStateOf(SettingsManager.videoStreamingEnabled) }
    var proactiveNotificationsEnabled by remember { mutableStateOf(SettingsManager.proactiveNotificationsEnabled) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showDeleteAll by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var showRestore by remember { mutableStateOf(false) }
    var aiBackend by remember { mutableStateOf(SettingsManager.aiBackend) }
    var geminiVoice by remember { mutableStateOf(SettingsManager.geminiVoice) }
    var voiceMenuOpen by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showActivityLog by remember { mutableStateOf(false) }
    var showMeetings by remember { mutableStateOf(false) }
    var showTrolley by remember { mutableStateOf(false) }
    var showLanguages by remember { mutableStateOf(false) }
    var showMemory by remember { mutableStateOf(false) }
    var showPhotos by remember { mutableStateOf(false) }
    var showDocuments by remember { mutableStateOf(false) }
    var showDailySummary by remember { mutableStateOf(false) }
    var showCommands by remember { mutableStateOf(false) }
    // Settings is split into category pages; null = the main menu.
    var page by remember { mutableStateOf<String?>(null) }
    var settingsQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var openAIAPIKey by remember { mutableStateOf(SettingsManager.openAIAPIKey) }
    var openAIBaseURL by remember { mutableStateOf(SettingsManager.openAIBaseURL) }
    var openAIModel by remember { mutableStateOf(SettingsManager.openAIModel) }
    var claudeAPIKey by remember { mutableStateOf(SettingsManager.claudeAPIKey) }
    var claudeModel by remember { mutableStateOf(SettingsManager.claudeModel) }
    var tavilyAPIKey by remember { mutableStateOf(SettingsManager.tavilyAPIKey) }
    var userPrompt by remember { mutableStateOf(SettingsManager.userPrompt) }
    var showFullPrompt by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var wakeWordEnabled by remember { mutableStateOf(SettingsManager.wakeWordEnabled) }
    var wakeWord by remember { mutableStateOf(SettingsManager.wakeWord) }
    var developerMode by remember { mutableStateOf(SettingsManager.developerMode) }
    var assistiveMode by remember { mutableStateOf(SettingsManager.assistiveMode) }
    var captions by remember { mutableStateOf(SettingsManager.captionsEnabled) }
    var earcons by remember { mutableStateOf(SettingsManager.earconsEnabled) }
    var haptics by remember { mutableStateOf(SettingsManager.hapticsEnabled) }
    var glanceSeconds by remember { mutableStateOf(SettingsManager.assistiveGlanceSeconds) }
    var showA11yReset by remember { mutableStateOf(false) }
    // Bumped after a profile or Reset changes several settings at once, so the switches below re-read them.
    var a11yTick by remember { mutableStateOf(0) }
    fun reloadAccess() {
        captions = SettingsManager.captionsEnabled; earcons = SettingsManager.earconsEnabled; haptics = SettingsManager.hapticsEnabled
        assistiveMode = SettingsManager.assistiveMode; glanceSeconds = SettingsManager.assistiveGlanceSeconds
        AccessibilityState.refresh(); a11yTick++
    }
    var toolPermissionResult by remember { mutableStateOf<String?>(null) }
    val toolPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val denied = result.filterValues { !it }.keys.map { it.substringAfterLast('.').lowercase().replace('_', ' ') }
        toolPermissionResult = if (denied.isEmpty()) "All phone tools allowed."
            else "Not allowed: ${denied.joinToString(", ")}. You can change this in Android Settings > Apps > OpenVision."
    }
    val scope = rememberCoroutineScope()
    val knownFaces by FaceRecognition.known.collectAsStateWithLifecycle()
    var sosName by remember { mutableStateOf(SettingsManager.emergencyContactName) }
    var sosNumber by remember { mutableStateOf(SettingsManager.emergencyContactNumber) }
    var sosPermissionResult by remember { mutableStateOf<String?>(null) }
    var voiceTesting by remember { mutableStateOf(false) }
    var voiceTestResult by remember { mutableStateOf<String?>(null) }
    var readNotifications by remember { mutableStateOf(SettingsManager.readNotifications) }
    var readNotificationsOnlyWhenOpen by remember { mutableStateOf(SettingsManager.readNotificationsOnlyWhenOpen) }
    val seenApps by NotificationPrefs.seen.collectAsStateWithLifecycle()
    var alertsSpeak by remember { mutableStateOf(SettingsManager.alertsSpeak) }
    // Which permission row's "Turn off" dialog is open, and what happened after it (shown under the card).
    var turnOffRow by remember { mutableStateOf<PermissionOff.Row?>(null) }
    var turnOffResult by remember { mutableStateOf<String?>(null) }
    val allowedApps by NotificationPrefs.allowed.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val nudges by com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges.items.collectAsStateWithLifecycle()
    var resumeTick by remember { mutableStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    var locationTick by remember { mutableStateOf(0) }
    // Like SMS below: once Android stops showing the location dialog ("don't ask again", or turned off in Android
    // Settings), a denial comes back at once. Then Allow opens OpenVision's page in Android Settings instead
    // (owner, 28 Nov: "unable to change when I press allow").
    var locationBlocked by remember { mutableStateOf(false) }
    var locationAskedAt by remember { mutableLongStateOf(0L) }
    val openAppSettings = {
        runCatching {
            context.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }
    val fineLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val allowed = r[android.Manifest.permission.ACCESS_FINE_LOCATION] == true // this row is precise location; approximate alone isn't it
        val activity = context as? android.app.Activity
        val noDialog = !allowed && System.currentTimeMillis() - locationAskedAt < 500 && activity != null &&
            !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, android.Manifest.permission.ACCESS_FINE_LOCATION)
        if (noDialog) { locationBlocked = true; openAppSettings() }
        locationTick++
    }
    // "All the time" must be asked for on its own, after precise location (Android shows its settings page).
    val backgroundLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locationTick++ }
    // Set once Android stops showing the SMS dialog (denied twice / "don't ask again"): the row then opens app settings.
    // Android doesn't say so directly; a denial that comes back almost at once means no dialog was shown. (Closing
    // the dialog with Back takes longer, so that keeps the Allow button.)
    var smsBlocked by remember { mutableStateOf(false) }
    var smsAskedAt by remember { mutableLongStateOf(0L) }
    val sosPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val allowed = r[android.Manifest.permission.SEND_SMS] == true
        sosPermissionResult = if (allowed) "SMS allowed: SOS can send texts." else "SMS not allowed: SOS can't send texts."
        val activity = context as? android.app.Activity
        smsBlocked = !allowed && System.currentTimeMillis() - smsAskedAt < 500 && activity != null &&
            !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, android.Manifest.permission.SEND_SMS)
        locationTick++
    }
    // Pick a phone number from Contacts (no contacts permission needed: the picker grants this one number).
    val contactPicker = rememberLauncherForActivityResult(object : androidx.activity.result.contract.ActivityResultContract<Unit?, android.net.Uri?>() {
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

    // What's wrong with each typed value (null = fine). Shown under the field; a value with a problem isn't saved.
    val officialOpenAI = openAIBaseURL.isBlank() || openAIBaseURL.contains("api.openai.com")
    // A saved key that can't be decrypted any more (e.g. the Keystore key was lost) shows as blank with this note.
    fun reenter(name: String, typed: String) =
        if (typed.isBlank() && SettingsManager.isKeyUnreadable(name)) "Your saved key couldn't be read on this phone. Enter it again." else null
    val geminiKeyError = InputChecks.apiKeyProblem(InputChecks.KeyKind.GEMINI, geminiAPIKey) ?: reenter("geminiAPIKey", geminiAPIKey)
    val openAIKeyError = InputChecks.apiKeyProblem(InputChecks.KeyKind.OPENAI, openAIAPIKey, strictPrefix = officialOpenAI) ?: reenter("openAIAPIKey", openAIAPIKey)
    val claudeKeyError = InputChecks.apiKeyProblem(InputChecks.KeyKind.ANTHROPIC, claudeAPIKey) ?: reenter("claudeAPIKey", claudeAPIKey)
    val tavilyKeyError = InputChecks.apiKeyProblem(InputChecks.KeyKind.TAVILY, tavilyAPIKey) ?: reenter("tavilyAPIKey", tavilyAPIKey)
    val hostError = InputChecks.hostProblem(openClawHost)
    val portError = InputChecks.portProblem(openClawPort)
    val baseUrlError = InputChecks.baseUrlProblem(openAIBaseURL)
    val openAIModelError = InputChecks.modelProblem(openAIModel)
    val claudeModelError = InputChecks.modelProblem(claudeModel)
    val wakeWordError = if (wakeWordEnabled) InputChecks.wakeWordProblem(wakeWord) else null
    val sosNameError = if (sosName.isBlank()) null else InputChecks.nameProblem(sosName)

    fun save() {
        SettingsManager.aiBackend = aiBackend
        SettingsManager.geminiVoice = geminiVoice
        // Keys are cleaned of pasted spaces / new lines; anything with a problem keeps the last good value.
        if (openAIKeyError == null) SettingsManager.openAIAPIKey = InputChecks.cleanKey(openAIAPIKey)
        if (baseUrlError == null) SettingsManager.openAIBaseURL = openAIBaseURL.trim()
        if (openAIModelError == null) SettingsManager.openAIModel = openAIModel.trim()
        if (claudeKeyError == null) SettingsManager.claudeAPIKey = InputChecks.cleanKey(claudeAPIKey)
        if (claudeModelError == null) SettingsManager.claudeModel = claudeModel.trim()
        if (tavilyKeyError == null) SettingsManager.tavilyAPIKey = InputChecks.cleanKey(tavilyAPIKey)
        SettingsManager.userPrompt = userPrompt.trim()
        SettingsManager.wakeWordEnabled = wakeWordEnabled
        if (InputChecks.wakeWordProblem(wakeWord) == null) SettingsManager.wakeWord = InputChecks.cleanName(wakeWord)
        if (geminiKeyError == null) SettingsManager.geminiAPIKey = InputChecks.cleanKey(geminiAPIKey)
        SettingsManager.geminiSystemPrompt = systemPrompt.trim()
        if (hostError == null) SettingsManager.openClawHost = openClawHost.trim()
        if (portError == null) SettingsManager.openClawPort = openClawPort.trim().toInt()
        SettingsManager.openClawHookToken = openClawHookToken.trim()
        SettingsManager.openClawGatewayToken = openClawGatewayToken.trim()
        SettingsManager.videoStreamingEnabled = videoStreamingEnabled
        SettingsManager.proactiveNotificationsEnabled = proactiveNotificationsEnabled
        SettingsManager.developerMode = developerMode
        if (sosNameError == null) SettingsManager.emergencyContactName = InputChecks.cleanName(sosName)
        // Only a real SA cellphone number is saved (as +27…); an invalid entry keeps the last good one.
        when (val c = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.check(sosNumber)) {
            is com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PhoneCheck.Valid -> SettingsManager.emergencyContactNumber = c.e164
            else -> if (sosNumber.isBlank()) SettingsManager.emergencyContactNumber = ""
        }
        SettingsManager.readNotifications = readNotifications
        SettingsManager.readNotificationsOnlyWhenOpen = readNotificationsOnlyWhenOpen
    }

    fun reload() {
        aiBackend = SettingsManager.aiBackend
        geminiVoice = SettingsManager.geminiVoice
        openAIAPIKey = SettingsManager.openAIAPIKey
        openAIBaseURL = SettingsManager.openAIBaseURL
        openAIModel = SettingsManager.openAIModel
        claudeAPIKey = SettingsManager.claudeAPIKey
        claudeModel = SettingsManager.claudeModel
        tavilyAPIKey = SettingsManager.tavilyAPIKey
        userPrompt = SettingsManager.userPrompt
        wakeWordEnabled = SettingsManager.wakeWordEnabled
        wakeWord = SettingsManager.wakeWord
        geminiAPIKey = SettingsManager.geminiAPIKey
        systemPrompt = SettingsManager.geminiSystemPrompt
        openClawHost = SettingsManager.openClawHost
        openClawPort = SettingsManager.openClawPort.toString()
        openClawHookToken = SettingsManager.openClawHookToken
        openClawGatewayToken = SettingsManager.openClawGatewayToken
        videoStreamingEnabled = SettingsManager.videoStreamingEnabled
        proactiveNotificationsEnabled = SettingsManager.proactiveNotificationsEnabled
        developerMode = SettingsManager.developerMode
    }

    // Back (gesture or button) saves and leaves Settings; sub-screens below handle their own back first.
    BackHandler { save(); if (page == "voice") page = "ai" else if (page != null) page = null else onBack() }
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

    val isChat = aiBackend == SettingsManager.BACKEND_OPENAI ||
        aiBackend == SettingsManager.BACKEND_CLAUDE || aiBackend == SettingsManager.BACKEND_OFFLINE

    Column(modifier = modifier.fillMaxSize()) {
        // The menu is a tab (big title, no back arrow); its pages get a back button.
        val pageTitle = SETTINGS_PAGES.firstOrNull { it.first == page }?.second
        if (pageTitle == null) TabHeader("Settings")
        else SubHeader(pageTitle, onBack = { save(); page = if (page == "voice") "ai" else null }) {
            if (page == "access") {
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
                .verticalScroll(androidx.compose.runtime.key(page) { rememberScrollState() })
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(SectionGap),
        ) {
            if (page == null) {
            // ---- Search (owner, 28 Nov): type a word, tap a result to go straight to that setting ----
            val PS = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens
            fun openEntry(e: com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsIndex.Entry) {
                save(); settingsQuery = ""
                when (e.opens) {
                    "history" -> PS.open(context, "To see your conversation history") { showHistory = true }
                    "activity" -> PS.open(context, "To see what OpenVision did") { showActivityLog = true }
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
                                Hint(e.where)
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
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
            ) {
                NavRow(Icons.Default.RecordVoiceOver, "AI & voice", "$backendName · keys, voice, wake word, web search") { page = "ai" }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.Accessibility, "Accessibility & display", "Captions, tones, theme, assistive mode") { page = "access" }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.Notifications, "Phone tools & alerts", "Read notifications, timers, calendar, location reminders") { page = "tools" }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.Security, "Safety & privacy", "Emergency contact, known faces, camera, back up or delete my data") { page = "privacy" }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.CloudDownload, "Offline & data", "Data saver, natural voices, offline translator and brain") { page = "data" }
            }

            // ---- Places with no tab of their own (Languages and Plan are tabs) ----
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
            ) {
                NavRow(Icons.Default.Mic, "What can I say?", "Every voice command, tap one to try it") { save(); showCommands = true }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.Info, "Replay the welcome tour", "Choose your AI, permissions, voice and a first question") { save(); WelcomeTourState.replay() }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.History, "Conversation history", "Past conversations with the assistant") { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see your conversation history") { showHistory = true } }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.ManageHistory, "What OpenVision did", "Every action the assistant took, when and how it went") { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see what OpenVision did") { showActivityLog = true } }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.Psychology, "Memory", "What the assistant remembers about you") { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see what the assistant remembers") { showMemory = true } }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.EventNote, "Meetings", "Recorded meeting notes and summaries") { save(); showMeetings = true }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.ShoppingCart, "Grocery trolley", "Running total in rand against your budget") { save(); showTrolley = true }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.PhotoLibrary, "Photos", "Pictures taken with the Photo button") { save(); showPhotos = true }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                NavRow(Icons.Default.Description, "Your documents", "Manuals, recipes and guides to ask about") { save(); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see your documents") { showDocuments = true } }
            }
            }
            }

            if (page == "ai") {
            // ---- AI backend ----
            Section("AI backend", startOpen = true) {
                BackendOption("Gemini Live", "Real-time voice + vision. Only needs a Gemini API key.",
                    aiBackend == SettingsManager.BACKEND_GEMINI_LIVE) { aiBackend = SettingsManager.BACKEND_GEMINI_LIVE }
                BackendOption("OpenClaw", "Gemini Live plus OpenClaw tools: messages, web search, lists, smart home. Needs an OpenClaw gateway.",
                    aiBackend == SettingsManager.BACKEND_OPENCLAW) { aiBackend = SettingsManager.BACKEND_OPENCLAW }
                BackendOption("OpenAI", "GPT models (or any OpenAI-compatible server) with web search. Speak, then it answers.",
                    aiBackend == SettingsManager.BACKEND_OPENAI) { aiBackend = SettingsManager.BACKEND_OPENAI }
                BackendOption("Claude", "Anthropic's Claude: web search, all phone tools, and photos of what you see. Speak, then it answers.",
                    aiBackend == SettingsManager.BACKEND_CLAUDE) { aiBackend = SettingsManager.BACKEND_CLAUDE }
                BackendOption("Offline brain", "Gemma 4 on this phone: answers with no internet and no key. Text questions only for now, no camera or phone tools. One ${OfflineText.size(OfflineBrain.MODEL_BYTES)} download on Wi-Fi.",
                    aiBackend == SettingsManager.BACKEND_OFFLINE) { aiBackend = SettingsManager.BACKEND_OFFLINE }
            }

            OfflineBrainSection(chosen = aiBackend == SettingsManager.BACKEND_OFFLINE)

            AssistantVoiceRow { save(); page = "voice" }

            YourInstructionsCard(userPrompt) { userPrompt = it }

            // ---- Backend-specific setup ----
            if (!isChat) {
                Section("Gemini", summary = if (geminiAPIKey.isBlank()) "Key missing" else "Key set · $geminiVoice", startOpen = true) {
                    SecretField(geminiAPIKey, { geminiAPIKey = it }, "Gemini API key", "From aistudio.google.com/apikey", error = geminiKeyError)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            OutlinedButton(onClick = { voiceMenuOpen = true }) { Text("Voice: $geminiVoice") }
                            DropdownMenu(expanded = voiceMenuOpen, onDismissRequest = { voiceMenuOpen = false }) {
                                SettingsManager.GEMINI_VOICES.forEach { v ->
                                    DropdownMenuItem(text = { Text(v) }, onClick = { geminiVoice = v; voiceMenuOpen = false })
                                }
                            }
                        }
                        OutlinedButton(enabled = !voiceTesting, onClick = {
                            voiceTesting = true; voiceTestResult = null
                            val key = InputChecks.cleanKey(geminiAPIKey)
                            scope.launch {
                                SettingsManager.geminiAPIKey = key
                                voiceTestResult = VoicePreview.gemini(geminiVoice)
                                voiceTesting = false
                            }
                        }) { if (!voiceTesting) Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp)); Text(if (voiceTesting) "Playing…" else "Test") }
                    }
                    voiceTestResult?.let { Hint(it, error = true) }
                    // Google Search in Gemini Live (owner's approved mockup, 28 Nov).
                    var webSearch by remember { mutableStateOf(SettingsManager.geminiWebSearch) }
                    SwitchRow(
                        "Web search",
                        if (webSearch && com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.unavailable)
                            "Google search isn't available on your Gemini key right now, so free search is used instead."
                        else "Gemini looks up news, prices and opening hours with Google, using your Gemini key. If Google search isn't available on your key, free search is used instead.",
                        webSearch,
                    ) {
                        webSearch = it
                        SettingsManager.geminiWebSearch = it
                        if (it) com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.unavailable = false // try Google again
                    }
                    AdvancedGeminiPrompt(
                        open = showFullPrompt, onOpen = { showFullPrompt = it },
                        prompt = systemPrompt, onChange = { systemPrompt = it },
                        onReset = { systemPrompt = SettingsManager.defaultPromptForBackend },
                    )
                }
            }
            if (aiBackend == SettingsManager.BACKEND_OPENCLAW) {
                Section("OpenClaw gateway", summary = openClawHost.ifBlank { "Not set" }, startOpen = true) {
                    PlainField(openClawHost, { openClawHost = it }, "Host", "http://your-computer.local", KeyboardType.Uri, error = hostError)
                    PlainField(openClawPort, { openClawPort = it.filter(Char::isDigit).take(5) }, "Port", "18789", KeyboardType.Number, error = portError)
                    SecretField(openClawHookToken, { openClawHookToken = it }, "Hook token", "Hook token", error = reenter("openClawHookToken", openClawHookToken))
                    SecretField(openClawGatewayToken, { openClawGatewayToken = it }, "Gateway token", "Gateway auth token", error = reenter("openClawGatewayToken", openClawGatewayToken))
                    SwitchRow("Proactive notifications", "Updates from OpenClaw spoken through the glasses.", proactiveNotificationsEnabled) {
                        proactiveNotificationsEnabled = it
                    }
                }
            }
            if (aiBackend == SettingsManager.BACKEND_OPENAI) {
                Section("OpenAI", summary = if (openAIAPIKey.isBlank()) "Key missing" else "Key set · $openAIModel", startOpen = true) {
                    SecretField(openAIAPIKey, { openAIAPIKey = it }, "API key", "sk-...", error = openAIKeyError)
                    PlainField(openAIModel, { openAIModel = it }, "Model", "gpt-4o-mini", error = openAIModelError)
                    PlainField(openAIBaseURL, { openAIBaseURL = it }, "Base URL", "https://api.openai.com/v1", KeyboardType.Uri, error = baseUrlError)
                }
            }
            if (aiBackend == SettingsManager.BACKEND_CLAUDE) {
                Section("Claude", summary = if (claudeAPIKey.isBlank()) "Key missing" else "Key set · $claudeModel", startOpen = true) {
                    Hint("Your Anthropic API key from console.anthropic.com (Settings → API keys). Stored only on this phone.")
                    SecretField(claudeAPIKey, { claudeAPIKey = it }, "Anthropic API key", "sk-ant-...", error = claudeKeyError)
                    PlainField(claudeModel, { claudeModel = it }, "Model", "claude-opus-5-5", error = claudeModelError)
                    Hint("Claude searches the web itself and can use every phone tool (timers, calendar, notes, memory, look and do, SOS).")
                }
            }
            if (isChat) {
                if (aiBackend != SettingsManager.BACKEND_OFFLINE) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        save()
                        testResult = "Testing…"
                        scope.launch {
                            testResult = if (aiBackend == SettingsManager.BACKEND_CLAUDE) {
                                if (claudeAPIKey.isBlank()) "Add your Anthropic API key first."
                                else runCatching {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.ClaudeText.complete("Reply with exactly: OK", "Connection test", null)
                                    }
                                    "Connected to Claude ($claudeModel)."
                                }.getOrElse { "Couldn't reach Claude: ${it.message}" }
                            } else {
                                val ep = CloudChat.endpointFor(aiBackend)
                                if (ep == null) "Fill in the fields above first." else CloudChat.test(ep)
                            }
                        }
                    }) { Text("Test connection") }
                    testResult?.let { Hint(it) }
                }
                Section("Voice", summary = if (wakeWordEnabled) "Wake word: $wakeWord" else "Wake word off") {
                    SwitchRow(
                        "Hands-free wake word",
                        "Only answer when you start with the wake word. Follow-ups within 20 seconds don't need it; say \"stop\" or \"goodbye\" to end them.",
                        wakeWordEnabled,
                    ) { wakeWordEnabled = it }
                    if (wakeWordEnabled) PlainField(wakeWord, { wakeWord = it }, "Wake word", "Ok Vision", error = wakeWordError)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Hint("Uses your phone's speech recognition and text-to-speech.")
                    }
                }
            }

            // Web search key for every AI (owner, 28 Nov): fact checks, the daily summary's news and your own summary
            // items search with it whichever AI is chosen; OpenAI's web search too.
            SingleControl {
                Hint("Free DuckDuckGo search is built in. A Tavily key gives better live results (news, prices, scores) for fact checks, the daily summary and web questions, with any AI.")
                SecretField(tavilyAPIKey, { tavilyAPIKey = it }, "Tavily API key (optional)", "tvly-...", error = tavilyKeyError)
            }

            }

            if (page == "voice") VoiceSettingsPage(onManageDownloads = { save(); page = "data" })
            if (page == "data") OfflineDataPage()

            if (page == "access") {
            AccessibilityControls(tick = a11yTick, onChanged = { reloadAccess() }, earcons = earcons, onEarcons = { earcons = it; SettingsManager.earconsEnabled = it })

            // ---- Captions & cues ----
            Section("Captions & cues", summary = listOfNotNull("Captions".takeIf { captions }, "tones".takeIf { earcons }, "vibration".takeIf { haptics }).joinToString(" · ").ifEmpty { "All off" }) {
                SwitchRow("Live captions", "Show what you and the assistant say over the camera view.", captions) { captions = it; SettingsManager.captionsEnabled = it }
                SwitchRow("Tones", "A short sound when the assistant starts, stops, or hears the wake word (heard in the glasses).", earcons) { earcons = it; SettingsManager.earconsEnabled = it }
                SwitchRow("Vibration", "The phone vibrates at the same moments.", haptics) { haptics = it; SettingsManager.hapticsEnabled = it }
            }

            // ---- Appearance ----
            val themeMode by ThemeState.mode.collectAsStateWithLifecycle()
            val accentId by ThemeState.accent.collectAsStateWithLifecycle()
            val accentName = ACCENTS.firstOrNull { it.id == accentId }?.name ?: "OpenVision teal"
            Section("Appearance", summary = (when (themeMode) { ThemeState.LIGHT -> "Light"; ThemeState.DARK -> "Dark"; else -> "Follow phone" }) + " · " + accentName, startOpen = true) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeState.SYSTEM to "Follow phone", ThemeState.LIGHT to "Light", ThemeState.DARK to "Dark").forEach { (m, label) ->
                        androidx.compose.material3.FilterChip(selected = themeMode == m, onClick = { ThemeState.setMode(m) }, label = { Text(label) })
                    }
                }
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

            if (page == "privacy") {
            // ---- App lock (Collective's AppLock): turning it on needs one successful check, so nobody locks themselves out ----
            var appLock by remember { mutableStateOf(SettingsManager.appLock) }
            var lockPrivate by remember { mutableStateOf(SettingsManager.lockPrivateScreens) }
            var appLockError by remember { mutableStateOf<String?>(null) }
            val canLock = remember { com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.isAvailable(context) }
            fun setAppLock(on: Boolean) {
                SettingsManager.settleLockPrivateScreens() // first change: private screens stay locked (see SettingsManager)
                appLock = on; SettingsManager.appLock = on
                lockPrivate = SettingsManager.lockPrivateScreens
                com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.settingChanged()
            }
            Section("App lock", summary = when {
                !canLock -> "Off"
                appLock && lockPrivate -> "On, private screens too"
                appLock -> "On"
                lockPrivate -> "Private screens only"
                else -> "Off"
            }) {
                if (canLock) {
                    SwitchRow("Lock OpenVision", "Ask for your fingerprint, face or phone PIN when the app opens and after a minute away.", appLock) { want ->
                        appLockError = null
                        if (!want) setAppLock(false)
                        else {
                            val host = context.findFragmentActivity()
                            if (host == null) appLockError = "Couldn't show the fingerprint check here."
                            else com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.prompt(
                                activity = host, title = "Turn on app lock", subtitle = "Check it's you first",
                                onSuccess = { setAppLock(true); com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.unlocked() },
                                onError = { appLockError = it },
                            )
                        }
                    }
                    // Turning it off is itself guarded, or anyone holding the open app could switch it off and look.
                    SwitchRow("Also lock private screens", "Ask again before showing API keys, known faces, memories, SOS recordings, documents and conversation history. One check covers them all for 5 minutes, or until you leave the app for over a minute.", lockPrivate) { want ->
                        appLockError = null
                        if (want) { lockPrivate = true; SettingsManager.lockPrivateScreens = true; com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.settingChanged() }
                        else com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To stop locking private screens") {
                            lockPrivate = false; SettingsManager.lockPrivateScreens = false; com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.settingChanged()
                        }
                    }
                } else {
                    Hint("Set up a fingerprint, face unlock or screen lock (PIN, pattern or password) in Android settings first. Until then nothing in OpenVision is locked: not the app, and not the private screens (keys, faces, memories, SOS recordings, documents, history).")
                }
                appLockError?.let { Hint(it, error = true) }
            }

            // ---- Emergency contact (SOS) ----
            val sosCheck = if (sosNumber.isBlank()) null else com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.check(sosNumber, allowLandline = true)
            Section("Emergency contact", summary = when {
                sosNumber.isBlank() -> "Not set"
                sosCheck is com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PhoneCheck.Valid && sosCheck.isMobile -> sosName.ifBlank { sosCheck.national }
                else -> "Check the number"
            }) {
                Hint("Say \"Ok Vision, help\" or \"SOS\": after a 5-second countdown you can cancel, this person gets a text with your location.")
                PlainField(sosName, { sosName = it.take(40) }, "Name", "e.g. Mom", error = sosNameError)
                PlainField(sosNumber, { sosNumber = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.sanitizeInput(it) }, "Cellphone number", "082 123 4567", KeyboardType.Phone)
                when (sosCheck) {
                    null -> {}
                    is com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PhoneCheck.Invalid -> Hint(com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.errorMessage(sosCheck.reason), error = true)
                    is com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PhoneCheck.Valid ->
                        if (sosCheck.isMobile) Hint("Valid: ${sosCheck.national} · ${sosCheck.networks.joinToString(" / ") { it.displayName }}")
                        else Hint("${sosCheck.national} is a landline: SOS sends a text, which a landline can't receive. Use a cellphone number.", error = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { contactPicker.launch(null) }) { Text("Choose from contacts") }
                    OutlinedButton(onClick = { smsAskedAt = System.currentTimeMillis(); sosPermissionLauncher.launch(arrayOf(android.Manifest.permission.SEND_SMS, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Text("Allow SMS") }
                }
                sosPermissionResult?.let { Hint(it) }
            }

            // ---- SOS recordings (the minute of audio each SOS saves, files/sos): private, behind the check ----
            SosRecordingsSection()

            }

            if (page == "tools") {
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
            Section("Location reminders", summary = if (nudges.isEmpty()) "None" else "${nudges.size} active") {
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

            if (page == "privacy") {
            // ---- Known faces ----
            Section("Known faces", summary = "${knownFaces.size} known") {
                Hint("Say \"remember this person as Sara\" while they're in view, or \"who is this?\". Faces stay on this phone. Only add people who have agreed.")
                val facesOpen = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.rememberPrivateOpen()
                if (knownFaces.isEmpty()) Text("No one yet.", style = MaterialTheme.typography.bodyMedium)
                else if (!facesOpen) PrivateHidden("Names are hidden until you check it's you.") {
                    com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.open(context, "To see known faces") {}
                }
                if (facesOpen) knownFaces.forEach { face ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(face.name, style = MaterialTheme.typography.bodyLarge)
                            Hint("${face.samples.size} sample${if (face.samples.size == 1) "" else "s"}")
                        }
                        TextButton(
                            onClick = { FaceRecognition.forgetId(face.id) },
                            modifier = Modifier.semantics { contentDescription = "Forget ${face.name}" },
                        ) { Text("Forget") }
                    }
                }
            }

            // ---- Camera ----
            Section("Camera", summary = if (videoStreamingEnabled) "Video to AI on" else "Video to AI off") {
                SwitchRow("Send video to the AI", "Turn off to save battery and data. Voice keeps working.", videoStreamingEnabled) {
                    videoStreamingEnabled = it
                }
                TextButton(onClick = { save(); page = "data" }) { Text("Data saver is in Offline & data") }
                var whereThings by remember { mutableStateOf(SettingsManager.rememberWhereThingsAre) }
                SwitchRow("Remember where things are", "Keeps small pictures from the last 10 minutes in memory (never saved or uploaded until you ask), so \"where are my keys?\" works.", whereThings) {
                    whereThings = it; SettingsManager.rememberWhereThingsAre = it
                    if (!it) com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.ObjectMemory.clear()
                }
                var blurFaces by remember { mutableStateOf(SettingsManager.blurFacesWhenSharing) }
                SwitchRow("Blur faces when sharing photos", "People in the background can't be recognised. Done on this phone.", blurFaces) {
                    blurFaces = it; SettingsManager.blurFacesWhenSharing = it
                }
                Hint("Say \"stop looking\" any time to pause the camera completely (nothing is sent, even to on-phone features), and \"you can look again\" to resume.")
                val share by com.meta.wearable.dat.externalsampleapps.cameraaccess.stream.MjpegServer.state.collectAsStateWithLifecycle()
                SwitchRow("Share view to a browser / OBS", "Same Wi-Fi only. Open the link in a browser, or add it in OBS as a Media Source (untick Local File) or Browser source.", share.running) {
                    if (it) com.meta.wearable.dat.externalsampleapps.cameraaccess.stream.MjpegServer.start(context)
                    else com.meta.wearable.dat.externalsampleapps.cameraaccess.stream.MjpegServer.stop()
                }
                share.error?.let { Hint(it, error = true) }
                share.url?.let { url ->
                    Text(url, style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            context.getSystemService(android.content.ClipboardManager::class.java)
                                .setPrimaryClip(android.content.ClipData.newPlainText("OpenVision stream", url))
                        }) { Text("Copy link") }
                        Hint("${share.viewers} watching · shows frames only while the camera is running")
                    }
                }
            }

            // ---- Back up / restore (POPIA: the owner can take a copy of their data) ----
            Section("Back up my data", summary = "An encrypted file you keep") {
                Hint("Saves your conversations, memories, known faces, notes, meetings, meals, photos, documents, timers and reminders, and settings in one file locked with a passphrase you choose. You pick where it goes. Restore it on this phone or a new one.")
                OutlinedButton(onClick = { showBackup = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Back up my data", modifier = Modifier.padding(start = 8.dp))
                }
                OutlinedButton(onClick = { showRestore = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Restore from a backup", modifier = Modifier.padding(start = 8.dp))
                }
            }

            // ---- Delete all my data (POPIA: the owner can delete everything the app keeps) ----
            Section("Delete all my data", summary = "Everything on this phone") {
                Hint("Deletes everything OpenVision keeps on this phone: conversations, memories, known faces, notes, photos, documents, meetings, meals, SOS recordings, timers and reminders, the “What OpenVision did” log, your API keys and settings. The app then starts again as if new.")
                OutlinedButton(
                    onClick = { showDeleteAll = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Delete all my data", modifier = Modifier.padding(start = 8.dp))
                }
            }

            }

            if (page == null) {
            // ---- Developer ----
            if (BuildConfig.DEBUG) {
                SingleControl {
                    SwitchRow("Show debug tools", "The mock-glasses button for testing without hardware.", developerMode) { developerMode = it }
                }
            }

            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            ) { Text("Reset all settings") }

            Text(
                "OpenVision ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            }

            Spacer(Modifier.height(16.dp))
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

/**
 * "Delete all my data": says exactly what goes, lets the owner keep or remove the downloaded packs (with their size),
 * then asks for the phone's own check (fingerprint, face or PIN) before [DeleteMyData] wipes and restarts the app.
 */
@Composable
private fun DeleteAllDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var keepPacks by remember { mutableStateOf(true) }
    var packBytes by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        packBytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.security.DeleteMyData.packBytes(context) }.getOrDefault(0L)
        }
    }
    fun wipe() {
        val host = context.findFragmentActivity()
        if (host == null) { error = "Couldn't start from here. Close Settings and try again."; return }
        val go = { com.meta.wearable.dat.externalsampleapps.cameraaccess.security.DeleteMyData.start(host, keepPacks) }
        if (com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.isAvailable(context)) {
            com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.prompt(
                activity = host, title = "Delete all my data", subtitle = "Check it's you first",
                onSuccess = { go() },
                onError = { error = it },
            )
        } else {
            go() // no fingerprint, face or screen lock on this phone: this dialog is the check
        }
    }
    val size = packBytes
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Delete all your data?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("This deletes everything OpenVision keeps on this phone:")
                Text("Conversations and memories · the “What OpenVision did” log · known faces · notes, meetings and meals · photos and documents · SOS recordings · timers, reminders and location reminders · daily summary choices · your emergency contact · API keys and OpenClaw tokens · all settings, including app lock")
                Text("It can't be undone. The app closes and opens again as if new.", fontWeight = FontWeight.SemiBold)
                Hint("Not affected: events added to your phone's calendar, texts already sent, and anything kept by AI providers (delete that with them).")
                Column(Modifier.selectableGroup()) {
                    listOf(true, false).forEach { keep ->
                        Row(
                            Modifier.fillMaxWidth().selectable(selected = keepPacks == keep, role = Role.RadioButton) { keepPacks = keep }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = keepPacks == keep, onClick = null)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(if (keep) "Keep downloaded packs" else "Also remove downloaded packs", style = MaterialTheme.typography.bodyLarge)
                                Hint(
                                    when {
                                        keep -> "Languages, natural voices and the offline brain stay, so you don't download them again. They hold none of your data."
                                        size == null -> "Working out their size…"
                                        size == 0L -> "None downloaded"
                                        else -> "Frees ${com.meta.wearable.dat.externalsampleapps.cameraaccess.security.DataWipe.formatBytes(size)}"
                                    },
                                )
                            }
                        }
                    }
                }
                error?.let { Hint(it, error = true) }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = null; wipe() }) { Text("Delete everything", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Runs [go] after the phone's own check (fingerprint, face or PIN), or straight away if the phone has none. */
private fun withPhoneCheck(context: android.content.Context, title: String, onError: (String) -> Unit, go: () -> Unit) {
    val host = context.findFragmentActivity()
    if (host == null) { onError("Couldn't start from here. Close Settings and try again."); return }
    if (com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.isAvailable(context)) {
        com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics.prompt(
            activity = host, title = title, subtitle = "Check it's you first", onSuccess = go, onError = onError,
        )
    } else {
        go() // no fingerprint, face or screen lock on this phone: the dialog is the check
    }
}

/**
 * "Back up my data": a passphrase (typed twice, with a strength hint and the warning that it can't be recovered),
 * the opt-in for API keys, then the phone's check and Android's "save as" picker. [BackupRestore] writes the file.
 */
@Composable
private fun BackupDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var pass by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var includeKeys by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val strength = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupCrypto.strength(pass)
    val tooShort = strength == com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupCrypto.Strength.TOO_SHORT
    val mismatch = again.isNotEmpty() && again != pass
    val save = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.MIME),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        working = true
        scope.launch {
            val chars = pass.toCharArray()
            try {
                val m = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.export(context, uri, chars, includeKeys)
                done = "Saved ${m.fileCount} files" + (if (m.includesKeys) ", with your API keys." else ".") +
                    " Keep the file and your passphrase somewhere safe."
                pass = ""; again = ""
            } catch (e: Exception) {
                error = "Couldn't save the backup. Nothing was changed on this phone. (${e.message ?: e.javaClass.simpleName})"
            } finally {
                chars.fill(' ')
                working = false
            }
        }
    }
    fun close() { pass = ""; again = ""; onDismiss() }
    AlertDialog(
        onDismissRequest = { if (!working) close() },
        icon = { Icon(Icons.Default.Backup, contentDescription = null) },
        title = { Text(if (done != null) "Backup saved" else "Back up my data") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val finished = done
                when {
                    finished != null -> Text(finished)
                    working -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp))
                        Text("Backing up… this can take a minute with many photos.")
                    }
                    else -> {
                        Text("One encrypted file with your conversations, memories, known faces, notes, meetings, meals, photos, documents, SOS recordings, timers and reminders, daily summary choices, emergency contact and settings. Downloaded packs aren't included.")
                        SecretField(pass, { pass = it; error = null }, "Passphrase", "At least 8 characters; a few words is best")
                        if (pass.isNotEmpty()) Hint(strength.label, error = tooShort)
                        SecretField(again, { again = it; error = null }, "Type it again", "", error = if (mismatch) "The two don't match" else null)
                        Text("If you forget this passphrase, the backup can't be opened by you, by us or by anyone. It can't be recovered or reset.", fontWeight = FontWeight.SemiBold)
                        SwitchRow(
                            "Include my API keys",
                            if (includeKeys) "Anyone with the file and the passphrase could use your keys." else "Off: you type your keys again after restoring on another phone.",
                            includeKeys,
                        ) { includeKeys = it }
                        Hint("Next you choose where the file goes: Downloads, Google Drive, a USB stick. OpenVision itself sends nothing anywhere.")
                    }
                }
                error?.let { Hint(it, error = true) }
            }
        },
        confirmButton = {
            when {
                done != null -> TextButton(onClick = { close() }) { Text("Done") }
                !working -> TextButton(
                    enabled = !tooShort && again == pass,
                    onClick = {
                        error = null
                        withPhoneCheck(context, "Back up my data", onError = { error = it }) {
                            save.launch(com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.suggestedName())
                        }
                    },
                ) { Text("Choose where to save") }
            }
        },
        dismissButton = { if (done == null && !working) TextButton(onClick = { close() }) { Text("Cancel") } },
    )
}

/**
 * "Restore from a backup": pick the file, type its passphrase (the whole backup is decrypted and checked before
 * anything changes), then confirm replacing the current data and pass the phone's check. The app then restarts.
 */
@Composable
private fun RestoreDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pass by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf<com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupContents.Manifest?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) { uri = picked; error = null }
    }
    fun close() {
        pass = ""
        if (ready != null) com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.discard(context)
        onDismiss()
    }
    fun open() {
        val u = uri ?: return
        working = true
        error = null
        scope.launch {
            val chars = pass.toCharArray()
            try {
                ready = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.prepare(context, u, chars)
                pass = ""
            } catch (e: com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupContents.BadContents) {
                error = "This file isn't a backup OpenVision can restore. Nothing was changed."
            } catch (e: java.io.IOException) {
                // BackupCrypto's own messages (wrong passphrase, damaged, not a backup, too new) say nothing changed.
                error = if (e.javaClass.name.contains("BackupCrypto")) e.message else "Couldn't read that file. Nothing was changed."
            } catch (e: Exception) {
                error = "Couldn't read that file. Nothing was changed."
            } finally {
                chars.fill(' ')
                working = false
            }
        }
    }
    val m = ready
    AlertDialog(
        onDismissRequest = { if (!working) close() },
        icon = { Icon(Icons.Default.Restore, contentDescription = null) },
        title = { Text(if (m != null) "Replace your data?" else "Restore from a backup") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    working -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp))
                        Text("Unlocking and checking the backup…")
                    }
                    m != null -> {
                        val made = if (m.createdMillis > 0) {
                            java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(m.createdMillis))
                        } else {
                            "an unknown date"
                        }
                        Text("Backup from $made, ${m.fileCount} files" + (if (m.includesKeys) ", with API keys." else ", without API keys."))
                        Text("Everything OpenVision keeps on this phone now (conversations, memories, faces, notes, meetings, meals, photos, documents, timers and reminders, settings) is replaced by what's in the backup. Anything added since the backup was made is lost.")
                        Hint(if (m.includesKeys) "The backup's API keys replace the ones on this phone." else "Your API keys on this phone stay as they are.")
                        Hint("Downloaded packs stay. The app closes and opens again.")
                        Text("This can't be undone. Back up first if you want to keep today's data.", fontWeight = FontWeight.SemiBold)
                    }
                    else -> {
                        Text("Brings back a backup made with Back up my data. You'll be asked before anything on this phone is replaced.")
                        OutlinedButton(onClick = { pick.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(if (uri == null) "Choose backup file" else "Choose another file", modifier = Modifier.padding(start = 8.dp))
                        }
                        if (uri != null) {
                            Hint("File chosen")
                            SecretField(pass, { pass = it; error = null }, "Passphrase", "The one you chose when backing up")
                        }
                    }
                }
                error?.let { Hint(it, error = true) }
            }
        },
        confirmButton = {
            when {
                working -> Unit
                m != null -> TextButton(onClick = {
                    error = null
                    withPhoneCheck(context, "Restore from a backup", onError = { error = it }) {
                        val host = context.findFragmentActivity()
                        if (host != null) com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.start(host)
                    }
                }) { Text("Replace my data", color = MaterialTheme.colorScheme.error) }
                else -> TextButton(enabled = uri != null && pass.isNotEmpty(), onClick = { open() }) { Text("Unlock") }
            }
        },
        dismissButton = { if (!working) TextButton(onClick = { close() }) { Text("Cancel") } },
    )
}

/** Category pages of Settings: id to title. */
private val SETTINGS_PAGES = listOf(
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
private fun SingleControl(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ItemGap)) { content() }
}

@Composable
private fun Section(title: String, summary: String = "", startOpen: Boolean = false, content: @Composable () -> Unit) {
    // Collapsible: tap the header. Open/closed is remembered per section; a one-line summary shows when closed.
    var open by remember(title) { mutableStateOf(SettingsManager.isSectionOpen(title, startOpen)) }
    Column(verticalArrangement = Arrangement.spacedBy(ItemGap)) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open; SettingsManager.setSectionOpen(title, open) }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (open) Icons.Default.ExpandMore else Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            if (!open && summary.isNotBlank()) Hint(summary)
        }
        if (open) content()
    }
}

@Composable
private fun Hint(text: String, error: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(subtitle)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // weight(1f) keeps long text from pushing the switch off the screen
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(subtitle)
        }
        Switch(checked = checked, onCheckedChange = null) // the row handles it
    }
}

@Composable
private fun BackendOption(title: String, summary: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null) // the row handles it
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(summary)
        }
    }
}

@Composable
private fun PlainField(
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
private fun SecretField(value: String, onValueChange: (String) -> Unit, label: String, placeholder: String, error: String? = null) {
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
private fun PrivateHidden(text: String, onShow: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        OutlinedButton(onClick = onShow) { Text("Show") }
    }
}

/**
 * The SOS audio clips (files/sos, a minute each, newest first): play, stop and delete. Hidden behind the fingerprint
 * check when "Also lock private screens" is on.
 */
@Composable
private fun SosRecordingsSection() {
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

    Section("SOS recordings", summary = if (clips.isEmpty()) "None" else "${clips.size} saved") {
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
                        Hint("${(clip.length() + 1023) / 1024} KB")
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
private fun AccentGrid(selected: String?, onPick: (String) -> Unit) {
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
private fun PermissionRow(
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
            Hint(subtitle)
        }
        if (granted && pendingOff) {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(" Off when closed", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onCloseNow != null) {
                    TextButton(onClick = onCloseNow, modifier = Modifier.semantics { contentDescription = "Close OpenVision now to turn off $title" }) { Text("Close now") }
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
 * when OpenVision closes (offering to close it now); special access and Android 12 open Android's own settings.
 */
@Composable
private fun TurnOffDialog(row: PermissionOff.Row, onDismiss: () -> Unit, onDone: (String?) -> Unit) {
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
        PermissionOff.Row.BACKGROUND_LOCATION -> "Location reminders then only work while OpenVision is open."
        PermissionOff.Row.NOTIFICATION_ACCESS -> "OpenVision stops reading your notifications aloud and can't answer or end calls by voice."
        PermissionOff.Row.SMS -> "SOS and Share my trip can't text your emergency contact any more. Think twice: this is your safety net."
    }
    val inApp = PermissionOff.canRevokeInApp(row)
    val how = when {
        inApp -> "Android turns it off when OpenVision is closed, not straight away. Until then it stays allowed."
        row == PermissionOff.Row.NOTIFICATION_ACCESS -> "Android only lets you change this in its own settings: switch OpenVision off on the next screen."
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
                        onDone("${name.replaceFirstChar(Char::titlecase)} will be turned off when OpenVision closes. Tap Close now, or just leave the app.")
                    else -> { PermissionOff.openAppSettings(context); onDone(null) }
                }
            }) { Text(if (inApp) "Turn off" else "Open settings") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** One short line, with the details folded behind it. */
@Composable
private fun LearnMore(title: String, summary: String, details: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .clickable(onClickLabel = if (open) "Hide details" else "Show details") { open = !open }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Hint(summary)
            }
            Icon(if (open) Icons.Default.ExpandMore else Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        if (open) details()
    }
}

// ---- Accessibility page (mockup docs/mockups/8-new-home/05-mockup-accessibility-page-profiles-text-colour-motion.png) ----

@Composable
private fun GroupLabel(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() },
    )
}

private class A11yTile(val icon: ImageVector, val label: String, val on: Boolean, val onToggle: (Boolean) -> Unit)

/**
 * One-tap profiles, text size / spacing steppers and colour & motion tiles. [tick] changes whenever several
 * settings were changed at once (a profile, Reset), so this re-reads them; [onChanged] asks the page to do that.
 */
@Composable
private fun AccessibilityControls(tick: Int, onChanged: () -> Unit, earcons: Boolean, onEarcons: (Boolean) -> Unit) {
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
private fun ProfileCard(profile: A11yProfile, on: Boolean, modifier: Modifier, onToggle: (Boolean) -> Unit) {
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
            Text(profile.subtitle, style = MaterialTheme.typography.bodySmall, color = if (on) cs.onPrimaryContainer else cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun StepperRow(title: String, labels: List<String>, step: Int, what: String, onStep: (Int) -> Unit) {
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
private fun isLargeText() = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f

@Composable
private fun ToggleTile(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onToggle: (Boolean) -> Unit) {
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

/**
 * The offline brain (Gemma 4 on the phone): download / remove with the size, how it runs, and the automatic
 * fallback for the cloud backends. Open when it's the chosen AI; a closed section otherwise.
 */
@Composable
private fun OfflineBrainSection(chosen: Boolean) {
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
    Section("Offline brain", summary = status, startOpen = chosen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Gemma 4 E2B", style = MaterialTheme.typography.bodyLarge)
                Hint(status, error = pack is OfflineBrain.Pack.Failed || brain is OfflineBrain.Brain.Failed)
                (pack as? OfflineBrain.Pack.Paused)?.let { Hint(it.reason) }
                (pack as? OfflineBrain.Pack.Downloading)?.let {
                    androidx.compose.material3.LinearProgressIndicator(progress = { it.done.toFloat() / it.total }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                if (pack == OfflineBrain.Pack.Verifying || brain is OfflineBrain.Brain.Loading) {
                    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
            when (pack) {
                OfflineBrain.Pack.Ready -> OutlinedButton(onClick = { confirmRemove = true }) { Text("Remove") }
                is OfflineBrain.Pack.Downloading -> OutlinedButton(onClick = { OfflineBrain.pauseDownload() }) { Text("Pause") }
                OfflineBrain.Pack.Verifying -> {}
                is OfflineBrain.Pack.Paused -> OutlinedButton(onClick = { OfflineBrain.download() }) { Text("Resume") }
                else -> OutlinedButton(onClick = { confirmDownload = true }) {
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
