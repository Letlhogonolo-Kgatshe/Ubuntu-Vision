package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiConnectionState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiUiState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw.ToolCallStatus
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

// Port of the iOS OpenVision app's voice orb: idle / connecting / listening / thinking / speaking.
enum class AgentState(val label: String, val color: Color) {
    IDLE("Tap to talk", Color(0xFF6B7280)),
    CONNECTING("Connecting…", Color(0xFFF59E0B)),
    WAKE("Say the wake word", Color(0xFF64748B)),
    LISTENING("Listening", Color(0xFF3B82F6)),
    THINKING("Working on it…", Color(0xFFA855F7)),
    SPEAKING("Speaking", Color(0xFF10B981)),
}

fun GeminiUiState.agentState(): AgentState = when {
    !isGeminiActive -> AgentState.IDLE
    connectionState != GeminiConnectionState.Ready -> AgentState.CONNECTING
    isModelSpeaking -> AgentState.SPEAKING
    toolCallStatus is ToolCallStatus.Executing -> AgentState.THINKING
    awaitingWakeWord -> AgentState.WAKE
    else -> AgentState.LISTENING
}

@Composable
fun VoiceOrb(state: AgentState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = when (state) {
            AgentState.SPEAKING -> 1.15f
            AgentState.LISTENING, AgentState.THINKING, AgentState.CONNECTING -> 1.07f
            AgentState.IDLE -> 1f
            AgentState.WAKE -> 1.03f
        },
        animationSpec = infiniteRepeatable(
            tween(if (state == AgentState.SPEAKING) 350 else 900),
            RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    // Listening (the main state) follows the chosen accent colour; the others keep their status colours.
    val target = if (state == AgentState.LISTENING) androidx.compose.material3.MaterialTheme.colorScheme.primary else state.color
    val color by animateColorAsState(target, label = "orbColor")

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            // Stop motion / Seizure safe: hold still; the colour still shows the state.
            Modifier.size(76.dp).scale(if (LocalStopMotion.current) 1f else pulse).clip(CircleShape)
                .background(Brush.radialGradient(listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.45f))))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = "AI assistant", tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Text(
            if (state == AgentState.WAKE) "Say \"${SettingsManager.wakeWord}\"" else state.label,
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}
