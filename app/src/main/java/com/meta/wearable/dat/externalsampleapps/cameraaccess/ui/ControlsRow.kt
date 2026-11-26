package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Camera-screen controls: Stop, Look & do (scan what's in view), and Capture. The assistant is
 * started with the voice orb above.
 */
@Composable
fun ControlsRow(
    onStopStream: () -> Unit,
    onCapturePhoto: () -> Unit,
    onLookAndDo: () -> Unit,
    lookAndDoBusy: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(56.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SwitchButton(
            label = "Stop",
            onClick = onStopStream,
            isDestructive = true,
            modifier = Modifier.weight(1f),
        )
        CircleButton(onClick = { if (!lookAndDoBusy) onLookAndDo() }) {
            if (lookAndDoBusy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.Black)
            } else {
                Icon(Icons.Filled.DocumentScanner, contentDescription = "Look and do: save a card, event, Wi-Fi or receipt", tint = Color.Black)
            }
        }
        CaptureButton(onClick = onCapturePhoto)
    }
}
