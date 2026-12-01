package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter
import za.openvision.satranslate.SaLanguage
import za.openvision.satranslate.SaLanguages
import za.openvision.satranslate.Translator

private val YouColor = Color(0xFF2563EB)
private val ThemColor = Color(0xFF16A34A)

/** Live interpreter: two languages, turn by turn, with a big-text view to show the other person. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterpreterScreen() {
    val s by Interpreter.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showToThem by remember { mutableStateOf(false) }
    // Back: leave the big-text view first, then close the interpreter.
    BackHandler { if (showToThem) showToThem = false else Interpreter.close() }
    var typed by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(s.entries.size) { if (s.entries.isNotEmpty()) listState.animateScrollToItem(s.entries.size - 1) }

    if (showToThem) {
        ShowToThem(s) { showToThem = false }
        return
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // No imePadding: Android already slides the window up for the keyboard; adding it too left the text box at the
        // top of the screen with an empty gap the height of the keyboard (found while recording the video, 30 Nov).
        Column(Modifier.fillMaxSize()) {
            SubHeader("Interpreter", onBack = { Interpreter.close() }) {
                IconButton(onClick = { showToThem = true }) { Icon(Icons.Default.Fullscreen, contentDescription = "Show to them in big text") }
                IconButton(onClick = { Interpreter.clear() }) { Icon(Icons.Default.DeleteSweep, contentDescription = "Clear the conversation") }
            }

            // Languages, in one card with a swap button between them
            ScreenCard(Modifier.padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    LangChooser("You speak", s.you, YouColor, Modifier.weight(1f)) { Interpreter.setLanguages(it, s.them) }
                    IconButton(
                        onClick = { Interpreter.setLanguages(s.them, s.you) },
                        modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.background, androidx.compose.foundation.shape.CircleShape),
                    ) { Icon(Icons.Default.SwapHoriz, contentDescription = "Swap languages") }
                    LangChooser("They speak", s.them, ThemColor, Modifier.weight(1f)) { Interpreter.setLanguages(s.you, it) }
                }
            }
            // Mode: two-way conversation, or one-way live translation of what they say
            val listenMode = s.mode == Interpreter.Mode.LISTEN
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeSegment("Take turns", !listenMode, Modifier.weight(1f)) { Interpreter.setMode(Interpreter.Mode.CONVERSATION) }
                ModeSegment("Listen (captions)", listenMode, Modifier.weight(1f)) { Interpreter.setMode(Interpreter.Mode.LISTEN) }
            }
            val netOnline by com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState.online.collectAsStateWithLifecycle()
            Text(
                "You → Them: ${offlineAware(Translator.routeLabel(s.you, s.them), netOnline)}   ·   Them → You: ${offlineAware(Translator.routeLabel(s.them, s.you), netOnline)}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )

            // Conversation
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.entries.isEmpty()) item {
                    val steps = if (listenMode) listOf(
                        "Tap Start",
                        "Point the phone (or your glasses) at whoever is talking",
                        if (s.speakInListen) "Hear ${s.them.name} in ${s.you.name}, quietly in your ear" else "Read ${s.you.name} captions here, with no gaps",
                    ) else listOf(
                        "Tap Start and speak ${s.you.name}",
                        "They hear it in ${s.them.name} from the phone's speaker",
                        "They answer; you hear it in ${s.you.name}",
                    )
                    EmptyState(steps, showToThem = if (listenMode) null else ({ showToThem = true }))
                }
                items(s.entries, key = { it.id }) { e -> EntryBubble(e) }
            }

            s.notice?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }

            // Live status
            val who = if (s.turn == Interpreter.Side.YOU) "You (${s.you.name})" else "Them (${s.them.name})"
            val status = when (s.phase) {
                Interpreter.Phase.IDLE -> if (s.running) "Paused" else "Not started"
                Interpreter.Phase.LISTENING -> "Listening to $who…"
                Interpreter.Phase.TRANSLATING -> "Translating…"
                Interpreter.Phase.SPEAKING -> "Speaking…"
            }
            // Only while something is happening: "Not started" was noise before the first tap.
            if (s.running || s.partial.isNotBlank()) Text(
                status + if (s.partial.isNotBlank()) "\n“${s.partial}”" else "",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            )

            // Typed input (for languages the phone can't hear)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = typed, onValueChange = { typed = it.take(com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.INTERPRETER_MAX_CHARS) },
                    placeholder = { Text("Or type ${if (s.turn == Interpreter.Side.YOU) s.you.name else s.them.name}…") },
                    modifier = Modifier.weight(1f), singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                )
                IconButton(onClick = { Interpreter.submitTyped(s.turn, typed); typed = "" }, enabled = typed.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Translate typed text")
                }
            }

            // Who is speaking + start/stop
            Row(
                Modifier.fillMaxWidth().padding(12.dp).navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                if (listenMode) {
                    Box(Modifier.weight(1f))
                } else {
                    SideButton("Me", s.turn == Interpreter.Side.YOU && s.running, YouColor, Modifier.weight(1f)) { Interpreter.speakerIs(Interpreter.Side.YOU) }
                }
                // Start is a pill the height of the language pills (owner-approved consistency fixes, 29 Nov; was 104 x 64 dp).
                Button(
                    onClick = { if (s.running) Interpreter.stop() else Interpreter.start(context) },
                    modifier = Modifier.heightIn(min = PillHeight),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    contentPadding = PillPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (s.running) Color(0xFFB91C1C) else MaterialTheme.colorScheme.primary,
                        contentColor = if (s.running) Color.White else MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(if (s.running) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                    Text(if (s.running) "Stop" else "Start", fontWeight = FontWeight.Bold)
                }
                if (listenMode) {
                    // Listen mode: the "Speak" switch sits beside Start, where "Them" is in Take turns.
                    // Label and switch are one control for TalkBack.
                    Row(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .toggleable(value = s.speakInListen, role = Role.Switch, onValueChange = { Interpreter.setSpeakInListen(it) }),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Speak", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        androidx.compose.material3.Switch(checked = s.speakInListen, onCheckedChange = null)
                    }
                } else {
                    SideButton("Them", s.turn == Interpreter.Side.THEM && s.running, ThemColor, Modifier.weight(1f)) { Interpreter.speakerIs(Interpreter.Side.THEM) }
                }
            }
        }
    }
}

@Composable
private fun EntryBubble(e: Interpreter.Entry) {
    val mine = e.speaker == Interpreter.Side.YOU
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 320.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    if (mine) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(e.original, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when {
                e.translation != null -> Text(e.translation, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                e.error != null -> Text("Couldn't translate: ${e.error}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                else -> Text("…", style = MaterialTheme.typography.bodyLarge)
            }
            e.engine?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/**
 * Full screen for the other person: the latest translation into their language, large, and
 * the top half upside down so someone sitting opposite can read it too.
 */
@Composable
private fun ShowToThem(s: Interpreter.State, onClose: () -> Unit) {
    val forThem = s.entries.lastOrNull { it.speaker == Interpreter.Side.YOU && it.translation != null }?.translation
        ?: "…"
    Column(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onClose).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth().rotate(180f), contentAlignment = Alignment.Center) {
            Text(forThem, color = Color.White, fontSize = 30.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.DarkGray))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(forThem, color = Color.White, fontSize = 30.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
        }
        Text("Tap to go back", color = Color.Gray, modifier = Modifier.fillMaxWidth().padding(8.dp), textAlign = TextAlign.Center)
    }
}

/** One half of the mode switch: filled when chosen. */
@Composable
private fun ModeSegment(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 44.dp)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(10.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SideButton(label: String, active: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    // A 40 dp pill like the rest of the row: filled in the side's colour while it's that side's turn, else a soft
    // tint of it (owner-approved consistency fixes, 29 Nov; was a 64 dp outlined box).
    if (active) {
        Button(onClick = onClick, modifier = modifier.heightIn(min = PillHeight), shape = androidx.compose.foundation.shape.CircleShape, colors = ButtonDefaults.buttonColors(containerColor = color)) {
            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
            Text(label)
        }
    } else {
        PillButton(
            onClick = onClick, modifier = modifier,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = color.copy(alpha = 0.16f), contentColor = MaterialTheme.colorScheme.onBackground),
        ) { Text(label) }
    }
}

@Composable
private fun LangChooser(caption: String, selected: SaLanguage, color: Color, modifier: Modifier, onPick: (SaLanguage) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        // Colour as a dot; the caption itself in the normal secondary text colour (readable in light and dark).
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            Box(Modifier.size(10.dp).background(color, androidx.compose.foundation.shape.CircleShape))
            Text("  $caption", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LanguagePill(selected, Modifier.fillMaxWidth(), onPick)
    }
}

/** Before the first line: what will happen, as three numbered steps, plus the big-text view for the other person. */
@Composable
private fun EmptyState(steps: List<String>, showToThem: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().padding(top = 24.dp, start = 8.dp, end = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(Icons.Default.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
        steps.forEachIndexed { i, step ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge) }
                Text(step, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
            }
        }
        showToThem?.let { PillButton(onClick = it) { Text("Show to them (big text)") } }
    }
}
