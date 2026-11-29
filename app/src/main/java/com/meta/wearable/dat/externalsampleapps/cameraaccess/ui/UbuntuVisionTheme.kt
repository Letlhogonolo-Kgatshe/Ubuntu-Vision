package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Ubuntu Vision colours: deep teal (sight / calm) with a warm saffron accent. */
private object Brand {
    val Teal = Color(0xFF0F766E)
    val TealLight = Color(0xFF5EEAD4)
    val TealContainer = Color(0xFFCCFBF1)
    val TealContainerDark = Color(0xFF134E4A)
    val Saffron = Color(0xFFD97706)
    val SaffronLight = Color(0xFFFBBF24)
    val Ink = Color(0xFF0B1220)
    val Night = Color(0xFF0A0F14)
    val NightSurface = Color(0xFF111A21)
    val NightSurfaceVariant = Color(0xFF1C2830)
    val Paper = Color(0xFFF8FAF9)
    val PaperVariant = Color(0xFFE6EEEC)
}

val UbuntuVisionLight: ColorScheme = lightColorScheme(
    primary = Brand.Teal, onPrimary = Color.White,
    primaryContainer = Brand.TealContainer, onPrimaryContainer = Color(0xFF042F2E),
    secondary = Brand.Saffron, onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7), onSecondaryContainer = Color(0xFF451A03),
    background = Brand.Paper, onBackground = Brand.Ink,
    surface = Color.White, onSurface = Brand.Ink,
    surfaceVariant = Brand.PaperVariant, onSurfaceVariant = Color(0xFF3F4B4A),
    outline = Color(0xFF8A9A98),
)

val UbuntuVisionDark: ColorScheme = darkColorScheme(
    primary = Brand.TealLight, onPrimary = Color(0xFF003733),
    primaryContainer = Brand.TealContainerDark, onPrimaryContainer = Brand.TealContainer,
    secondary = Brand.SaffronLight, onSecondary = Color(0xFF3B2300),
    secondaryContainer = Color(0xFF5C3A00), onSecondaryContainer = Color(0xFFFEF3C7),
    background = Brand.Night, onBackground = Color(0xFFE6EDF0),
    surface = Brand.NightSurface, onSurface = Color(0xFFE6EDF0),
    surfaceVariant = Brand.NightSurfaceVariant, onSurfaceVariant = Color(0xFFB7C4C9),
    outline = Color(0xFF6B7B80),
)

/** An accent the user can pick (Settings > Accessibility & display > Appearance), WhatsApp-style. */
/**
 * A colour pair the user can pick (Settings > Accessibility & display > Appearance): [swatch] for buttons and
 * highlights, [tile] to tint cards and tiles. Shown as a split circle, accent on top.
 */
data class Accent(val id: String, val name: String, val swatch: Color, val tile: Color)

/** Teal & Mist first (the default). Ids are kept from the single-colour picker so saved choices still match. */
val ACCENTS = listOf(
    Accent("teal", "Teal & Mist", Color(0xFF0F9488), Color(0xFFCFE9E4)),
    Accent("coral", "Coral & Sand", Color(0xFFE56D55), Color(0xFFEFD6BE)),
    Accent("blue", "Ocean & Sky", Color(0xFF2F7FD8), Color(0xFFBCD6F1)),
    Accent("graphite", "Graphite & Silver", Color(0xFF4A5055), Color(0xFFBCC1C5)),
    Accent("brown", "Copper & Mocha", Color(0xFFC77B4C), Color(0xFFB08A72)),
    Accent("pink", "Rose & Blush", Color(0xFFE0507E), Color(0xFFF4D2DE)),
    Accent("forest", "Forest & Sage", Color(0xFF2F8F5B), Color(0xFFCCE2D1)),
    Accent("indigo", "Violet & Lilac", Color(0xFF7C5CE0), Color(0xFFDACFF6)),
    Accent("gold", "Saffron & Cream", Color(0xFFE3A21A), Color(0xFFF4E4BD)),
)

/** Theme choice, applied immediately (Settings > Appearance). */
object ThemeState {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    private val _mode = MutableStateFlow(SettingsManager.themeMode)
    val mode: StateFlow<String> = _mode.asStateFlow()
    private val _accent = MutableStateFlow(SettingsManager.accentColor)
    val accent: StateFlow<String> = _accent.asStateFlow()

    fun setMode(m: String) { SettingsManager.themeMode = m; _mode.value = m }

    fun setAccent(id: String) { SettingsManager.accentColor = id; _accent.value = id }
}

private fun contrast(a: Color, b: Color): Float {
    val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (hi + 0.05f) / (lo + 0.05f)
}

/** Shifts [c] toward [toward] until it reaches [target] (4.5:1 = readable as text) against [against]. */
internal fun readableOn(c: Color, against: Color, toward: Color, target: Float = 4.5f): Color {
    var x = c
    var t = 0f
    while (contrast(x, against) < target && t < 1f) { t += 0.05f; x = lerp(c, toward, t) }
    return x
}

/**
 * Only the primary family changes with the accent; backgrounds, surfaces and the saffron secondary stay.
 * The accent is darkened (light theme) or lightened (dark theme) just enough to be readable as text,
 * and its text colour is white or near-black, whichever reads better.
 */
fun withAccent(base: ColorScheme, accent: Accent, dark: Boolean): ColorScheme {
    // Cards and tiles take a soft tint of the accent, so they match whichever colour is chosen
    // (they used to be a fixed green-grey). Text on them keeps its contrast: the tint is light.
    val tiles = if (dark) lerp(accent.tile, Color(0xFF0B0F12), 0.82f) else lerp(accent.tile, Color.White, 0.35f)
    val tinted = base.copy(
        surfaceVariant = tiles,
        surfaceContainer = tiles, surfaceContainerLow = base.surface, surfaceContainerHigh = tiles,
    )
    val container = lerp(accent.swatch, base.background, if (dark) 0.6f else 0.8f)
    val onContainer = readableOn(accent.swatch, container, if (dark) Color.White else Color.Black)
    // Selected chips use the accent's container too (they were yellow whatever the accent).
    val chips = tinted.copy(secondaryContainer = container, onSecondaryContainer = onContainer)
    if (accent.id == "teal") return chips
    val primary = readableOn(accent.swatch, base.background, if (dark) Color.White else Color.Black)
    val onPrimary = if (contrast(Color.White, primary) >= contrast(Color(0xFF0B1220), primary)) Color.White else Color(0xFF0B1220)
    return chips.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = container, onPrimaryContainer = onContainer,
        inversePrimary = accent.swatch, surfaceTint = primary,
    )
}

@Composable
fun ubuntuVisionColors(): ColorScheme {
    val mode by ThemeState.mode.collectAsStateWithLifecycle()
    val accentId by ThemeState.accent.collectAsStateWithLifecycle()
    val a11y by AccessibilityState.prefs.collectAsStateWithLifecycle()
    // Dark / Light contrast (Accessibility page) override the theme choice while on.
    val dark = when {
        a11y.contrast == SettingsManager.CONTRAST_DARK -> true
        a11y.contrast == SettingsManager.CONTRAST_LIGHT -> false
        mode == ThemeState.LIGHT -> false
        mode == ThemeState.DARK -> true
        else -> isSystemInDarkTheme()
    }
    val accent = ACCENTS.firstOrNull { it.id == accentId } ?: ACCENTS.first()
    var scheme = if (dark) withAccent(UbuntuVisionDark, accent, dark = true) else withAccent(UbuntuVisionLight, accent, dark = false)
    if (a11y.contrast != SettingsManager.CONTRAST_OFF) scheme = highContrast(scheme, dark)
    if (a11y.mono) scheme = scheme.greyscale()
    return scheme
}

/** The camera home screen is always dark, in the user's accent. */
@Composable
fun ubuntuVisionCameraColors(): ColorScheme {
    val accentId by ThemeState.accent.collectAsStateWithLifecycle()
    val a11y by AccessibilityState.prefs.collectAsStateWithLifecycle()
    var scheme = withAccent(UbuntuVisionDark, ACCENTS.firstOrNull { it.id == accentId } ?: ACCENTS.first(), dark = true)
    if (a11y.contrast != SettingsManager.CONTRAST_OFF) scheme = highContrast(scheme, dark = true)
    if (a11y.mono) scheme = scheme.greyscale()
    return scheme
}

@Composable
fun UbuntuVisionTheme(content: @Composable () -> Unit) {
    val colors = ubuntuVisionColors()
    // Dark status/navigation bar icons on light backgrounds, light icons on dark ones.
    val view = androidx.compose.ui.platform.LocalView.current
    val lightBars = colors.background.luminance() > 0.5f
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightBars
                isAppearanceLightNavigationBars = lightBars
            }
        }
    }
    // Accessibility page: text size as a font scale (on top of the phone's own), line / letter spacing in the
    // type scale, "larger buttons" as a slightly bigger layout, plus the focus ring and stop-motion flag.
    val a11y by AccessibilityState.prefs.collectAsStateWithLifecycle()
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val density = androidx.compose.ui.unit.Density(
        density = baseDensity.density * (if (a11y.largerButtons) AccessibilityPrefs.LARGER_BUTTONS_SCALE else 1f),
        fontScale = baseDensity.fontScale * a11y.textScale,
    )
    MaterialTheme(colorScheme = colors, typography = accessibleTypography(androidx.compose.material3.Typography(), a11y)) {
        val ripple = androidx.compose.foundation.LocalIndication.current
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides density,
            LocalStopMotion provides a11y.stopMotion,
            androidx.compose.foundation.LocalIndication provides
                if (a11y.showFocus) FocusRingIndication(ripple, colors.primary) else ripple,
            content = content,
        )
    }
}

/** [c] shaded just enough to read as text on this theme's surfaces (status greens, ambers, blues). */
@Composable
fun readableStatus(c: Color): Color {
    val bg = MaterialTheme.colorScheme.surfaceVariant
    return readableOn(c, bg, if (bg.luminance() < 0.5f) Color.White else Color.Black)
}
