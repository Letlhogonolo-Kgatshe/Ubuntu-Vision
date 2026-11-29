package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material3.Button
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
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

/** Settings > Safety & privacy: emergency contact, SOS, faces, memory, app lock, backup, delete. Split out of SettingsScreen.kt (28 Nov); the state is [SettingsUi]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsUi.SettingsPrivacyPage(onBack: () -> Unit, onTalk: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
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
        SettingsSection("App lock", summary = when {
            !canLock -> "Off"
            appLock && lockPrivate -> "On, private screens too"
            appLock -> "On"
            lockPrivate -> "Private screens only"
            else -> "Off"
        }) {
            if (canLock) {
                SwitchRow("Lock Ubuntu Vision", "Ask for your fingerprint, face or phone PIN when the app opens and after a minute away.", appLock) { want ->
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
                Hint("Set up a fingerprint, face unlock or screen lock (PIN, pattern or password) in Android settings first. Until then nothing in Ubuntu Vision is locked: not the app, and not the private screens (keys, faces, memories, SOS recordings, documents, history).")
            }
            appLockError?.let { Hint(it, error = true) }
        }

        // ---- Emergency contact (SOS) ----
        val sosCheck = if (sosNumber.isBlank()) null else com.meta.wearable.dat.externalsampleapps.cameraaccess.util.SaPhoneNumbers.check(sosNumber, allowLandline = true)
        SettingsSection("Emergency contact", summary = when {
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
            OutlinedButton(onClick = { contactPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Choose from contacts", modifier = Modifier.padding(start = 8.dp))
            }
            // Texts for SOS: the real state, rechecked when you come back (owner, 29 Nov: the old "Allow SMS" button
            // wrapped and asked again even when allowed; once Android stops asking it opens app settings instead).
            @Suppress("UNUSED_EXPRESSION") locationTick
            @Suppress("UNUSED_EXPRESSION") resumeTick
            val smsAllowed = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.SEND_SMS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (smsAllowed) {
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Texts allowed: SOS can send your location", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start)
                }
            } else {
                Button(
                    onClick = {
                        if (smsBlocked) openAppSettings()
                        else { smsAskedAt = System.currentTimeMillis(); sosPermissionLauncher.launch(arrayOf(android.Manifest.permission.SEND_SMS, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (smsBlocked) "Allow texts in Android settings" else "Allow texts for SOS", modifier = Modifier.padding(start = 8.dp))
                }
                Hint(if (smsBlocked) "Android won't ask again: turn on SMS for Ubuntu Vision there, then come back." else "Without this, SOS can't text your emergency contact.")
                sosPermissionResult?.let { Hint(it) }
            }
        }

        // ---- SOS recordings (the minute of audio each SOS saves, files/sos): private, behind the check ----
        SosRecordingsSection()


        // ---- Known faces ----
        SettingsSection("Known faces", summary = "${knownFaces.size} known") {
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
                        Hint("${face.samples.size} sample${if (face.samples.size == 1) "" else "s"}", beside = true)
                    }
                    TextButton(
                        onClick = { FaceRecognition.forgetId(face.id) },
                        modifier = Modifier.semantics { contentDescription = "Forget ${face.name}" },
                    ) { Text("Forget") }
                }
            }
        }

        // ---- Camera ----
        SettingsSection("Camera", summary = if (videoStreamingEnabled) "Video to AI on" else "Video to AI off") {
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
                            .setPrimaryClip(android.content.ClipData.newPlainText("Ubuntu Vision stream", url))
                    }) { Text("Copy link") }
                    Hint("${share.viewers} watching · shows frames only while the camera is running")
                }
            }
        }

        // ---- Back up / restore (POPIA: the owner can take a copy of their data) ----
        SettingsSection("Back up my data", summary = "An encrypted file you keep") {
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
        SettingsSection("Delete all my data", summary = "Everything on this phone") {
            Hint("Deletes everything Ubuntu Vision keeps on this phone: conversations, memories, known faces, notes, photos, documents, meetings, meals, SOS recordings, timers and reminders, the “What Ubuntu Vision did” log, your API keys and settings. The app then starts again as if new.")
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
}
