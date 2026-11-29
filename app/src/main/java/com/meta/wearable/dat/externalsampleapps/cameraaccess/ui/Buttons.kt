package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Every pill and button is this tall (owner-approved consistency fixes, 29 Nov); touch areas stay 48 dp. */
val PillHeight = 40.dp

/** Inside a pill: 16 dp at the sides, so labels fit in half-width pills. Labels are never clipped (no maxLines). */
val PillPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

/** The one full-width main action on a screen (Ask with the phone camera, Add to trolley). */
val MainActionHeight = 48.dp

/**
 * The app's secondary button: a fully round, soft filled (tonal) pill with no outline, 40 dp tall. Replaces
 * OutlinedButton everywhere except the dark camera screen. Same parameters as OutlinedButton, so call sites only
 * change the name.
 */
@Composable
fun PillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PillPadding,
    content: @Composable RowScope.() -> Unit,
) = FilledTonalButton(
    onClick = onClick, modifier = modifier.heightIn(min = PillHeight), enabled = enabled, shape = CircleShape,
    colors = colors, border = border, contentPadding = contentPadding, content = content,
)

/** A [PillButton] for removing or deleting: the error colours, still soft filled. */
@Composable
fun dangerPillColors(): ButtonColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.errorContainer,
    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
)
