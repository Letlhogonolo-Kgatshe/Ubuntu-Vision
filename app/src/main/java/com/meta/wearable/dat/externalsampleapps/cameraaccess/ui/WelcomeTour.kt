package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.PhoneVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the welcome tour is showing: on first install, and again from Settings → Replay the welcome tour. */
object WelcomeTourState {
    private val _open = MutableStateFlow(false)
    val open: StateFlow<Boolean> = _open.asStateFlow()

    /** On start: open when the tour (or the old Welcome) was never seen. */
    fun init() { _open.value = !runCatching { SettingsManager.welcomeSeen }.getOrDefault(true) }
    fun replay() { _open.value = true }
    fun finish() { runCatching { SettingsManager.welcomeSeen = true }; _open.value = false }

    const val STEPS = 6
}

/**
 * The new-user walkthrough (owner's approved mockup, 28 Nov): welcome, choose your AI, permissions and why, pick a
 * voice, try a first question, glasses. Every step can be skipped; nothing is required. Big text, one action per row,
 * headings for TalkBack.
 */
@Composable
fun WelcomeTour(onTryNow: () -> Unit, onConnectGlasses: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler { if (step > 0) step-- else WelcomeTourState.finish() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Step ${step + 1} of ${WelcomeTourState.STEPS}", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (step < WelcomeTourState.STEPS - 1) TextButton(onClick = { WelcomeTourState.finish() }) { Text("Skip tour") }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    0 -> StepWelcome()
                    1 -> StepChooseAi()
                    2 -> StepPermissions()
                    3 -> StepVoice()
                    4 -> StepTryIt()
                    else -> StepGlasses(onConnectGlasses)
                }
            }
            val last = step == WelcomeTourState.STEPS - 1
            Button(
                onClick = { if (last) WelcomeTourState.finish() else step++ },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 8.dp),
                shape = RoundedCornerShape(50),
            ) { Text(if (step == 0) "Get started" else if (last) "Go to Home" else "Next", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (step == 4) TextButton(onClick = { WelcomeTourState.finish(); onTryNow() }, modifier = Modifier.fillMaxWidth()) { Text("Try it now with the phone camera") }
        }
    }
}

@Composable
private fun Title(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() })

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun StepWelcome() {
    Box(Modifier.padding(top = 24.dp).size(88.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(48.dp))
    }
    Title("Dumela. I'm Ubuntu Vision.")
    Body("Your helper by voice, through your phone camera or your glasses.")
    listOf(
        "I can describe what's in front of you",
        "read letters, labels and count money",
        "set timers, reminders and plan your day",
        "translate the South African languages",
    ).forEach { Text(it, style = MaterialTheme.typography.titleMedium) }
    Body("About 2 minutes. Works with TalkBack and large text.")
}

@Composable
private fun StepChooseAi() {
    val context = LocalContext.current
    var backend by remember { mutableStateOf(SettingsManager.aiBackend) }
    var key by remember { mutableStateOf("") }
    val hasKey = remember { SettingsManager.geminiAPIKey.isNotBlank() }
    fun pick(b: String) { backend = b; SettingsManager.aiBackend = b }
    Title("Which AI should I use?")
    Body("You can change this any time in Settings.")
    ChoiceCard("Gemini Live", "Talks and sees in real time. Needs a free key from Google.", backend == SettingsManager.BACKEND_GEMINI_LIVE, badge = "Recommended") {
        pick(SettingsManager.BACKEND_GEMINI_LIVE)
    }
    if (backend == SettingsManager.BACKEND_GEMINI_LIVE) {
        if (hasKey && key.isEmpty()) Body("Your Gemini key is already saved.")
        OutlinedTextField(
            value = key,
            onValueChange = { key = it; InputChecks.cleanKey(it).takeIf { k -> k.length >= 20 }?.let { k -> SettingsManager.geminiAPIKey = k } },
            label = { Text(if (hasKey) "Replace your Gemini key" else "Paste your Gemini key") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }) { Text("How to get a free key (2 minutes)") }
    }
    ChoiceCard("Offline brain", "No key, no internet. One 2.6 GB download on Wi-Fi, in Settings, Offline and data.", backend == SettingsManager.BACKEND_OFFLINE) {
        pick(SettingsManager.BACKEND_OFFLINE)
    }
    ChoiceCard("Claude or OpenAI", "If you already have a paid key. Add it in Settings, AI and voice.", backend == SettingsManager.BACKEND_CLAUDE || backend == SettingsManager.BACKEND_OPENAI) {
        pick(SettingsManager.BACKEND_CLAUDE)
    }
}

@Composable
private fun ChoiceCard(title: String, text: String, selected: Boolean, badge: String? = null, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick).padding(16.dp)
            .semantics { this.selected = selected },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            badge?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun StepPermissions() {
    Title("What I need, and why")
    Body("Allow each one now or later. Nothing leaves your phone without you asking.")
    PermissionAsk("Microphone", "To hear you", arrayOf(Manifest.permission.RECORD_AUDIO))
    PermissionAsk("Camera", "To see and read for you", arrayOf(Manifest.permission.CAMERA))
    if (Build.VERSION.SDK_INT >= 33) PermissionAsk("Notifications", "So timers and reminders ring", arrayOf(Manifest.permission.POST_NOTIFICATIONS))
    PermissionAsk("Location · optional", "Weather and place reminders", arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    PermissionAsk("SMS for SOS · optional", "Text your emergency contact", arrayOf(Manifest.permission.SEND_SMS))
    Body("You can change these later in Settings, Phone tools and alerts.")
}

/** One permission: Allow asks Android; when Android won't ask again, it opens Ubuntu Vision's page in Android Settings. */
@Composable
private fun PermissionAsk(title: String, why: String, permissions: Array<String>) {
    val context = LocalContext.current
    fun granted() = permissions.any { androidx.core.content.ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    var allowed by remember { mutableStateOf(granted()) }
    var blocked by remember { mutableStateOf(false) }
    var askedAt by remember { mutableStateOf(0L) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) allowed = granted() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    fun openSettings() = runCatching {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        allowed = r.values.any { it } || granted()
        val activity = context as? android.app.Activity
        if (!allowed && System.currentTimeMillis() - askedAt < 500 && activity != null &&
            !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, permissions.first())
        ) { blocked = true; openSettings() }
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(why, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (allowed) Text("Allowed", style = MaterialTheme.typography.labelLarge, color = Color(0xFF15803D))
        else OutlinedButton(onClick = {
            if (blocked) openSettings() else { askedAt = System.currentTimeMillis(); launcher.launch(permissions) }
        }) { Text(if (blocked) "Open settings" else "Allow") }
    }
}

@Composable
private fun StepVoice() {
    val pack by NaturalVoice.pack.collectAsStateWithLifecycle()
    val ready = pack is NaturalVoice.Pack.Ready
    var chosen by remember { mutableStateOf(if (SettingsManager.voiceMode == SettingsManager.VOICE_PHONE) "phone" else SettingsManager.naturalVoice) }
    Title("How should I sound?")
    Body("Tap a voice to choose it and hear it.")
    NaturalVoice.VOICES.forEach { v ->
        VoiceRow(v.name, if (ready) "Natural, works offline" else "Natural · download it first (330 MB, Wi-Fi)", chosen == v.id) {
            chosen = v.id
            SettingsManager.voiceMode = SettingsManager.VOICE_NATURAL
            SettingsManager.naturalVoice = v.id
            if (ready) NaturalVoice.preview(v.id)
        }
    }
    VoiceRow("Phone's voice", "No download", chosen == "phone") {
        chosen = "phone"
        SettingsManager.voiceMode = SettingsManager.VOICE_PHONE
        PhoneVoice.speak("Hello, this is the phone's voice.", flush = true)
    }
    if (!ready) Body("Natural voices download in Settings, Offline and data, on Wi-Fi. Until then I use the phone's voice.")
}

@Composable
private fun VoiceRow(name: String, text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { this.selected = selected },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Text(name.take(1), fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Play", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StepTryIt() {
    Title("Let's try it")
    Body("Point the camera at something and say:")
    Text(
        "“Ok Vision, what's in front of me?”",
        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)).padding(18.dp),
    )
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(112.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(52.dp))
        }
    }
    Body("Or tap the round button at the bottom of Home and speak. Every command is in More, \"What can I say?\".")
}

@Composable
private fun StepGlasses(onConnectGlasses: () -> Unit) {
    Title("Do you have Meta glasses?")
    Body("With glasses, I see what you see and talk in your ear, hands-free.")
    ChoiceCard("Connect my glasses", "Through the Meta AI app", false) { WelcomeTourState.finish(); onConnectGlasses() }
    Body("No glasses? Tap Go to Home and use the phone camera.")
    Spacer(Modifier.size(4.dp))
    Text(
        "You can replay this tour any time: More, Settings, Replay the welcome tour.",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)).padding(14.dp),
    )
}
