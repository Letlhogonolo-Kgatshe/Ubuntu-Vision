package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Camera screen actions as labelled tiles (Scan, Read, Photo, End) instead of a big Stop button and two
 * unlabelled icons: every action says what it does, and End no longer dominates the screen.
 */
@Composable
fun ControlsRow(
    onStopStream: () -> Unit,
    onCapturePhoto: () -> Unit,
    onLookAndDo: () -> Unit,
    lookAndDoBusy: Boolean,
    onReadPage: () -> Unit,
    readBusy: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        // Four pills sharing the row (owner, 30 Nov): sized to their words, End was squeezed off at large text sizes.
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ActionTile(
            label = if (lookAndDoBusy) "Scanning…" else "Scan",
            icon = Icons.Filled.DocumentScanner,
            busy = lookAndDoBusy,
            onClick = { if (!lookAndDoBusy) onLookAndDo() },
            modifier = Modifier.weight(1f),
        )
        ActionTile(
            label = if (readBusy) "Reading…" else "Read",
            icon = Icons.AutoMirrored.Outlined.Article,
            busy = readBusy,
            onClick = { if (!readBusy) onReadPage() },
            modifier = Modifier.weight(1f),
        )
        ActionTile(label = "Photo", icon = Icons.Filled.PhotoCamera, onClick = onCapturePhoto, modifier = Modifier.weight(1f))
        ActionTile(
            label = "End",
            icon = Icons.Filled.Stop,
            onClick = onStopStream,
            tint = Color(0xFFFCA5A5),
            border = Color(0x99F87171),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    tint: Color = Color(0xFFE6EDF0),
    border: Color = Color(0x40E6EDF0),
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = androidx.compose.foundation.shape.CircleShape,
        color = Color(0xC70A0F14),
        contentColor = tint,
        border = BorderStroke(1.dp, border),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tint)
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}
