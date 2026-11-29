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

/**
 * Everything the Settings pages edit, in one place (split out of SettingsScreen.kt, 28 Nov), so each page can live
 * in its own file as an extension on this class. Values are written back to [SettingsManager] by [save].
 */
internal class SettingsUi(val context: android.content.Context) {
    var geminiAPIKey by mutableStateOf(SettingsManager.geminiAPIKey)
    var systemPrompt by mutableStateOf(SettingsManager.geminiSystemPrompt)
    var openClawHost by mutableStateOf(SettingsManager.openClawHost)
    var openClawPort by mutableStateOf(SettingsManager.openClawPort.toString())
    var openClawHookToken by mutableStateOf(SettingsManager.openClawHookToken)
    var openClawGatewayToken by mutableStateOf(SettingsManager.openClawGatewayToken)
    var videoStreamingEnabled by mutableStateOf(SettingsManager.videoStreamingEnabled)
    var proactiveNotificationsEnabled by mutableStateOf(SettingsManager.proactiveNotificationsEnabled)
    var showResetDialog by mutableStateOf(false)
    var showDeleteAll by mutableStateOf(false)
    var showBackup by mutableStateOf(false)
    var showRestore by mutableStateOf(false)
    var aiBackend by mutableStateOf(SettingsManager.aiBackend)
    var geminiVoice by mutableStateOf(SettingsManager.geminiVoice)
    var voiceMenuOpen by mutableStateOf(false)
    var showHistory by mutableStateOf(false)
    var showActivityLog by mutableStateOf(false)
    var showMeetings by mutableStateOf(false)
    var showTrolley by mutableStateOf(false)
    var showLanguages by mutableStateOf(false)
    var showMemory by mutableStateOf(false)
    var showPhotos by mutableStateOf(false)
    var showDocuments by mutableStateOf(false)
    var showDailySummary by mutableStateOf(false)
    var showCommands by mutableStateOf(false)
    // Settings is split into category pages; null = the main menu. The pages opened form a history, so Back
    // steps back one page at a time (AI & voice > Assistant voice > Offline & data, then back the same way),
    // and each page keeps its scroll position while it's in the history.
    val pageStack = androidx.compose.runtime.mutableStateListOf<String>()
    /** The page on screen. Setting it opens that page on top of the current one; null goes back to the menu. */
    var page: String?
        get() = pageStack.lastOrNull()
        set(value) {
            navigatingBack = false
            if (value == null) { pageStack.toList().forEach { scrollStates.remove(it) }; pageStack.clear(); return }
            if (value == pageStack.lastOrNull()) return
            // Opening a page that's already further back: return to it, rather than having it twice.
            val at = pageStack.indexOf(value)
            if (at >= 0) { while (pageStack.size > at + 1) scrollStates.remove(pageStack.removeAt(pageStack.lastIndex)); navigatingBack = true }
            else pageStack.add(value)
        }
    /** True while the last move was a step back, so the page slides the other way. */
    var navigatingBack by mutableStateOf(false)
    private val scrollStates = mutableMapOf<String, androidx.compose.foundation.ScrollState>()
    /** Each page's own scroll position ("menu" for the main menu), kept while the page is in the history. */
    fun scrollFor(p: String?): androidx.compose.foundation.ScrollState = scrollStates.getOrPut(p ?: "menu") { androidx.compose.foundation.ScrollState(0) }
    /** One page back. False when already on the menu. */
    fun goBack(): Boolean {
        if (pageStack.isEmpty()) return false
        navigatingBack = true
        scrollStates.remove(pageStack.removeAt(pageStack.lastIndex)) // opened fresh next time, at the top
        return true
    }
    /** Close every page and screen opened from Settings and show the menu at the top (More tapped again). */
    fun showMenu() {
        showHistory = false; showActivityLog = false; showLanguages = false; showMeetings = false; showTrolley = false
        showMemory = false; showPhotos = false; showDocuments = false; showDailySummary = false; showCommands = false
        settingsQuery = ""
        page = null; navigatingBack = true
    }
    var settingsQuery by mutableStateOf("")
    var openAIAPIKey by mutableStateOf(SettingsManager.openAIAPIKey)
    var openAIBaseURL by mutableStateOf(SettingsManager.openAIBaseURL)
    var openAIModel by mutableStateOf(SettingsManager.openAIModel)
    var claudeAPIKey by mutableStateOf(SettingsManager.claudeAPIKey)
    var claudeModel by mutableStateOf(SettingsManager.claudeModel)
    var tavilyAPIKey by mutableStateOf(SettingsManager.tavilyAPIKey)
    var userPrompt by mutableStateOf(SettingsManager.userPrompt)
    var showFullPrompt by mutableStateOf(false)
    var testResult by mutableStateOf<String?>(null)
    var wakeWordEnabled by mutableStateOf(SettingsManager.wakeWordEnabled)
    var wakeWord by mutableStateOf(SettingsManager.wakeWord)
    var developerMode by mutableStateOf(SettingsManager.developerMode)
    var assistiveMode by mutableStateOf(SettingsManager.assistiveMode)
    var captions by mutableStateOf(SettingsManager.captionsEnabled)
    var earcons by mutableStateOf(SettingsManager.earconsEnabled)
    var haptics by mutableStateOf(SettingsManager.hapticsEnabled)
    var glanceSeconds by mutableStateOf(SettingsManager.assistiveGlanceSeconds)
    var showA11yReset by mutableStateOf(false)
    // Bumped after a profile or Reset changes several settings at once, so the switches below re-read them.
    var a11yTick by mutableStateOf(0)
    fun reloadAccess() {
        captions = SettingsManager.captionsEnabled; earcons = SettingsManager.earconsEnabled; haptics = SettingsManager.hapticsEnabled
        assistiveMode = SettingsManager.assistiveMode; glanceSeconds = SettingsManager.assistiveGlanceSeconds
        AccessibilityState.refresh(); a11yTick++
    }
    var toolPermissionResult by mutableStateOf<String?>(null)
    lateinit var toolPermissionLauncher: androidx.activity.compose.ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>
    lateinit var scope: kotlinx.coroutines.CoroutineScope
    var knownFaces by mutableStateOf(FaceRecognition.known.value)
    var sosName by mutableStateOf(SettingsManager.emergencyContactName)
    var sosNumber by mutableStateOf(SettingsManager.emergencyContactNumber)
    var sosPermissionResult by mutableStateOf<String?>(null)
    var voiceTesting by mutableStateOf(false)
    var voiceTestResult by mutableStateOf<String?>(null)
    var readNotifications by mutableStateOf(SettingsManager.readNotifications)
    var readNotificationsOnlyWhenOpen by mutableStateOf(SettingsManager.readNotificationsOnlyWhenOpen)
    var seenApps by mutableStateOf(NotificationPrefs.seen.value)
    var alertsSpeak by mutableStateOf(SettingsManager.alertsSpeak)
    // Which permission row's "Turn off" dialog is open, and what happened after it (shown under the card).
    var turnOffRow by mutableStateOf<PermissionOff.Row?>(null)
    var turnOffResult by mutableStateOf<String?>(null)
    var allowedApps by mutableStateOf(NotificationPrefs.allowed.value)
    var nudges by mutableStateOf(com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges.items.value)
    var resumeTick by mutableStateOf(0)
    var locationTick by mutableStateOf(0)
    // Like SMS below: once Android stops showing the location dialog ("don't ask again", or turned off in Android
    // Settings), a denial comes back at once. Then Allow opens Ubuntu Vision's page in Android Settings instead
    // (owner, 28 Nov: "unable to change when I press allow").
    var locationBlocked by mutableStateOf(false)
    var locationAskedAt by mutableLongStateOf(0L)
    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }
    lateinit var fineLocationLauncher: androidx.activity.compose.ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>
    // "All the time" must be asked for on its own, after precise location (Android shows its settings page).
    lateinit var backgroundLocationLauncher: androidx.activity.compose.ManagedActivityResultLauncher<String, Boolean>
    // Set once Android stops showing the SMS dialog (denied twice / "don't ask again"): the row then opens app settings.
    // Android doesn't say so directly; a denial that comes back almost at once means no dialog was shown. (Closing
    // the dialog with Back takes longer, so that keeps the Allow button.)
    var smsBlocked by mutableStateOf(false)
    var smsAskedAt by mutableLongStateOf(0L)
    lateinit var sosPermissionLauncher: androidx.activity.compose.ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>
    // Pick a phone number from Contacts (no contacts permission needed: the picker grants this one number).
    lateinit var contactPicker: androidx.activity.compose.ManagedActivityResultLauncher<Unit?, android.net.Uri?>

    // What's wrong with each typed value (null = fine). Shown under the field; a value with a problem isn't saved.
    val officialOpenAI get() = openAIBaseURL.isBlank() || openAIBaseURL.contains("api.openai.com")
    // A saved key that can't be decrypted any more (e.g. the Keystore key was lost) shows as blank with this note.
    fun reenter(name: String, typed: String) =
        if (typed.isBlank() && SettingsManager.isKeyUnreadable(name)) "Your saved key couldn't be read on this phone. Enter it again." else null
    val geminiKeyError get() = InputChecks.apiKeyProblem(InputChecks.KeyKind.GEMINI, geminiAPIKey) ?: reenter("geminiAPIKey", geminiAPIKey)
    val openAIKeyError get() = InputChecks.apiKeyProblem(InputChecks.KeyKind.OPENAI, openAIAPIKey, strictPrefix = officialOpenAI) ?: reenter("openAIAPIKey", openAIAPIKey)
    val claudeKeyError get() = InputChecks.apiKeyProblem(InputChecks.KeyKind.ANTHROPIC, claudeAPIKey) ?: reenter("claudeAPIKey", claudeAPIKey)
    val tavilyKeyError get() = InputChecks.apiKeyProblem(InputChecks.KeyKind.TAVILY, tavilyAPIKey) ?: reenter("tavilyAPIKey", tavilyAPIKey)
    val hostError get() = InputChecks.hostProblem(openClawHost)
    val portError get() = InputChecks.portProblem(openClawPort)
    val baseUrlError get() = InputChecks.baseUrlProblem(openAIBaseURL)
    val openAIModelError get() = InputChecks.modelProblem(openAIModel)
    val claudeModelError get() = InputChecks.modelProblem(claudeModel)
    val wakeWordError get() = if (wakeWordEnabled) InputChecks.wakeWordProblem(wakeWord) else null
    val sosNameError get() = if (sosName.isBlank()) null else InputChecks.nameProblem(sosName)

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

    val isChat get() = aiBackend == SettingsManager.BACKEND_OPENAI ||
            aiBackend == SettingsManager.BACKEND_CLAUDE || aiBackend == SettingsManager.BACKEND_OFFLINE
}
