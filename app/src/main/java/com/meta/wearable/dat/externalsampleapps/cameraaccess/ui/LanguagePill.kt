package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import za.openvision.satranslate.SaLanguage
import za.openvision.satranslate.SaLanguages

private val ItemHeight = 52.dp

/**
 * A language choice as a rounded pill. It opens a rounded list a little below the pill, four languages tall
 * with the rest a scroll away; each language is a pill and the chosen one is filled with the accent.
 */
@Composable
fun LanguagePill(selected: SaLanguage, modifier: Modifier = Modifier, onPick: (SaLanguage) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        PillButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
            Text(selected.name, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
        }
        // This Material version takes the menu's corners from the theme's smallest shape.
        MaterialTheme(shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(24.dp))) {
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, 8.dp),
            // Four rows, then scroll (the menu scrolls its content on its own).
            modifier = Modifier.width(220.dp).heightIn(max = ItemHeight * 4 + 16.dp),
        ) {
            SaLanguages.all.filterNot { it.isSignLanguage }.forEach { l ->
                val chosen = l.code == selected.code
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).heightIn(min = ItemHeight - 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .selectable(selected = chosen, role = Role.RadioButton, onClick = { onPick(l); open = false })
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        l.name, modifier = Modifier.weight(1f),
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (chosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    if (chosen) Icon(Icons.Default.Check, contentDescription = "Chosen", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        }
    }
}
