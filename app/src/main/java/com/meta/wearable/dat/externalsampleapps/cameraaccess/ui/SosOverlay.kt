package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Sos

/** Full-screen SOS countdown with a big Cancel button, then the result. Shown over every screen. */
@Composable
fun SosOverlay() {
    val s by Sos.state.collectAsStateWithLifecycle()
    val left = s.secondsLeft
    if (left == null && s.result == null) return
    Column(
        Modifier.fillMaxSize().background(if (left != null) Color(0xEEB91C1C) else Color(0xEE111827)).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (left != null) {
            Text("SOS", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black)
            Text(
                "Texting ${Sos.contactName.ifBlank { Sos.contactNumber }} your location in",
                color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center,
            )
            Text("$left", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = { Sos.cancel() },
                modifier = Modifier.fillMaxWidth().height(72.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFB91C1C)),
            ) { Text("CANCEL", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        } else {
            Text(s.result ?: "", color = Color.White, fontSize = 22.sp, textAlign = TextAlign.Center)
            Button(onClick = { Sos.dismiss() }, modifier = Modifier.fillMaxWidth()) { Text("OK") }
        }
    }
}
