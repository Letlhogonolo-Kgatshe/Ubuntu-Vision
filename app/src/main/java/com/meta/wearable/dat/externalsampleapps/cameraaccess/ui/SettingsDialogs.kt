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
 * "Delete all my data": says exactly what goes, lets the owner keep or remove the downloaded packs (with their size),
 * then asks for the phone's own check (fingerprint, face or PIN) before [DeleteMyData] wipes and restarts the app.
 */
@Composable
internal fun DeleteAllDialog(onDismiss: () -> Unit) {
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
                Text("This deletes everything Ubuntu Vision keeps on this phone:")
                Text("Conversations and memories · the “What Ubuntu Vision did” log · known faces · notes, meetings and meals · photos and documents · SOS recordings · timers, reminders and location reminders · daily summary choices · your emergency contact · API keys and OpenClaw tokens · all settings, including app lock")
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
internal fun withPhoneCheck(context: android.content.Context, title: String, onError: (String) -> Unit, go: () -> Unit) {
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
internal fun BackupDialog(onDismiss: () -> Unit) {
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
                        Hint("Next you choose where the file goes: Downloads, Google Drive, a USB stick. Ubuntu Vision itself sends nothing anywhere.")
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
internal fun RestoreDialog(onDismiss: () -> Unit) {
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
                error = "This file isn't a backup Ubuntu Vision can restore. Nothing was changed."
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
                        Text("Everything Ubuntu Vision keeps on this phone now (conversations, memories, faces, notes, meetings, meals, photos, documents, timers and reminders, settings) is replaced by what's in the backup. Anything added since the backup was made is lost.")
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
