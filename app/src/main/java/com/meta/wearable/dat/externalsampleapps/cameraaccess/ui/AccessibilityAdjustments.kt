package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Blind
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Everything on the Accessibility page that changes how the app looks, in one value the theme can watch. */
data class AccessibilityPrefs(
    val textSizeStep: Int = 0,
    val lineSpacingStep: Int = 0,
    val letterSpacingStep: Int = 0,
    val contrast: String = SettingsManager.CONTRAST_OFF,
    val mono: Boolean = false,
    val stopMotion: Boolean = false,
    val showFocus: Boolean = false,
    val largerButtons: Boolean = false,
) {
    val textScale get() = TEXT_SCALES[textSizeStep.coerceIn(TEXT_SCALES.indices)]
    val lineHeightFactor get() = LINE_FACTORS[lineSpacingStep.coerceIn(LINE_FACTORS.indices)]
    val letterSpacingEm get() = LETTER_EMS[letterSpacingStep.coerceIn(LETTER_EMS.indices)]

    companion object {
        val TEXT_SCALES = listOf(1f, 1.1f, 1.25f, 1.5f, 1.75f)
        val TEXT_LABELS = listOf("Default", "110%", "125%", "150%", "175%")
        // 1.5× line height and 0.12 em letter spacing are WCAG 1.4.12's "text spacing" values.
        val LINE_FACTORS = listOf(1f, 1.2f, 1.35f, 1.5f)
        val LETTER_EMS = listOf(0f, 0.04f, 0.08f, 0.12f)
        val SPACING_LABELS = listOf("Default", "Wide", "Wider", "Widest")
        /** "Larger buttons": the whole layout scales up by this much. */
        const val LARGER_BUTTONS_SCALE = 1.15f

        fun fromSettings() = AccessibilityPrefs(
            textSizeStep = SettingsManager.textSizeStep,
            lineSpacingStep = SettingsManager.lineSpacingStep,
            letterSpacingStep = SettingsManager.letterSpacingStep,
            contrast = SettingsManager.contrastMode,
            mono = SettingsManager.monoColours,
            stopMotion = SettingsManager.stopMotion,
            showFocus = SettingsManager.showFocus,
            largerButtons = SettingsManager.largerButtons,
        )
    }
}

/** Live copy of [AccessibilityPrefs]: the page writes SettingsManager, then calls [refresh]. */
object AccessibilityState {
    private val _prefs = MutableStateFlow(AccessibilityPrefs.fromSettings())
    val prefs: StateFlow<AccessibilityPrefs> = _prefs.asStateFlow()

    fun refresh() { _prefs.value = AccessibilityPrefs.fromSettings() }
}

/** True when the user asked for no animations (Stop motion / Seizure safe). Animated screens should read this. */
val LocalStopMotion = staticCompositionLocalOf { false }

// ---- One-tap profiles ----

/**
 * A profile is a bundle of ordinary settings. Turning one on sets them; turning it off puts each back to its
 * default unless another active profile still wants it. The settings stay individually adjustable.
 */
enum class A11yProfile(val id: String, val title: String, val subtitle: String, val icon: ImageVector) {
    LOW_VISION("lowvision", "Low vision", "Bigger text, high contrast", Icons.Default.ZoomIn),
    BLIND("blind", "Blind", "Speaks everything, describes scenes", Icons.Default.Blind),
    SEIZURE_SAFE("seizure", "Seizure safe", "No flashing, calm motion", Icons.Default.FlashOff),
    FOCUS("focus", "Focus", "Fewer distractions, short replies", Icons.Default.DoNotDisturbOn),
    EASY_READING("easyreading", "Easy reading", "Plain words, readable font", Icons.AutoMirrored.Filled.MenuBook),
    OLDER_ADULTS("older", "Older adults", "Larger buttons, slower speech", Icons.Default.TouchApp),
    ;

    /** The settings this profile turns on. [dark]: which high-contrast look Low vision picks. */
    fun settings(dark: Boolean): Map<String, Any> = when (this) {
        LOW_VISION -> mapOf(K_TEXT to 3, K_CONTRAST to if (dark) SettingsManager.CONTRAST_DARK else SettingsManager.CONTRAST_LIGHT)
        BLIND -> mapOf(K_ASSISTIVE to true, K_EARCONS to true, K_HAPTICS to true, K_ALERTS_SPEAK to true)
        SEIZURE_SAFE -> mapOf(K_STOP_MOTION to true)
        FOCUS -> mapOf(K_SHORT to true, K_STOP_MOTION to true)
        EASY_READING -> mapOf(K_PLAIN to true, K_LINE to 2, K_LETTER to 1)
        OLDER_ADULTS -> mapOf(K_LARGER to true, K_TEXT to 2, K_VOICE_SPEED to 0.8f)
    }

    companion object {
        fun byId(id: String) = entries.firstOrNull { it.id == id }
    }
}

private const val K_TEXT = "text"
private const val K_LINE = "line"
private const val K_LETTER = "letter"
private const val K_CONTRAST = "contrast"
private const val K_ASSISTIVE = "assistive"
private const val K_EARCONS = "earcons"
private const val K_HAPTICS = "haptics"
private const val K_ALERTS_SPEAK = "alertsSpeak"
private const val K_STOP_MOTION = "stopMotion"
private const val K_SHORT = "short"
private const val K_PLAIN = "plain"
private const val K_LARGER = "larger"
private const val K_VOICE_SPEED = "voiceSpeed"

private val PROFILE_DEFAULTS: Map<String, Any> = mapOf(
    K_TEXT to 0, K_LINE to 0, K_LETTER to 0, K_CONTRAST to SettingsManager.CONTRAST_OFF,
    K_ASSISTIVE to false, K_EARCONS to true, K_HAPTICS to true, K_ALERTS_SPEAK to true,
    K_STOP_MOTION to false, K_SHORT to false, K_PLAIN to false, K_LARGER to false, K_VOICE_SPEED to 1f,
)

/** Two profiles wanting the same setting: the bigger text / slower voice / "on" wins. */
private fun combine(key: String, a: Any, b: Any): Any = when {
    key == K_VOICE_SPEED -> minOf(a as Float, b as Float)
    a is Int && b is Int -> maxOf(a, b)
    a is Boolean && b is Boolean -> a || b
    else -> a // contrast: the first profile's choice
}

/** What the given profiles want, merged. Pure, so it is easy to reason about. */
internal fun mergedProfileSettings(active: Collection<A11yProfile>, dark: Boolean): Map<String, Any> {
    val out = mutableMapOf<String, Any>()
    active.forEach { p -> p.settings(dark).forEach { (k, v) -> out[k] = out[k]?.let { combine(k, it, v) } ?: v } }
    return out
}

/** Turns [profile] on or off and writes the settings it touches. */
fun setProfile(profile: A11yProfile, on: Boolean, dark: Boolean) {
    val active = SettingsManager.a11yProfiles.mapNotNull { A11yProfile.byId(it) }.toMutableSet()
    if (on) active += profile else active -= profile
    SettingsManager.a11yProfiles = active.map { it.id }.toSet()
    val wanted = mergedProfileSettings(active, dark)
    profile.settings(dark).keys.forEach { key -> writeSetting(key, wanted[key] ?: PROFILE_DEFAULTS.getValue(key)) }
    AccessibilityState.refresh()
}

private fun writeSetting(key: String, value: Any) {
    when (key) {
        K_TEXT -> SettingsManager.textSizeStep = value as Int
        K_LINE -> SettingsManager.lineSpacingStep = value as Int
        K_LETTER -> SettingsManager.letterSpacingStep = value as Int
        K_CONTRAST -> SettingsManager.contrastMode = value as String
        K_ASSISTIVE -> SettingsManager.assistiveMode = value as Boolean
        K_EARCONS -> SettingsManager.earconsEnabled = value as Boolean
        K_HAPTICS -> SettingsManager.hapticsEnabled = value as Boolean
        K_ALERTS_SPEAK -> SettingsManager.alertsSpeak = value as Boolean
        K_STOP_MOTION -> SettingsManager.stopMotion = value as Boolean
        K_SHORT -> SettingsManager.shortReplies = value as Boolean
        K_PLAIN -> SettingsManager.plainLanguage = value as Boolean
        K_LARGER -> SettingsManager.largerButtons = value as Boolean
        K_VOICE_SPEED -> SettingsManager.voiceSpeed = value as Float
    }
}

// ---- Theme transforms ----

private fun TextStyle.adjusted(lineFactor: Float, letterEm: Float): TextStyle {
    if (lineFactor == 1f && letterEm == 0f) return this
    val size = fontSize
    val extraLetter = if (size.isSpecified) (size.value * letterEm).sp else 0.sp
    val baseLetter: TextUnit = if (letterSpacing.isSpecified && letterSpacing.type == androidx.compose.ui.unit.TextUnitType.Sp) letterSpacing else 0.sp
    return copy(
        lineHeight = if (lineHeight.isSpecified) lineHeight * lineFactor else lineHeight,
        letterSpacing = (baseLetter.value + extraLetter.value).sp,
    )
}

/** The Material type scale with the chosen line and letter spacing (text size is applied as a font scale). */
fun accessibleTypography(base0: Typography, prefs: AccessibilityPrefs): Typography {
    // Justified text everywhere (owner, 29 Nov), with hyphenation so lines don't get big gaps. Text that sets its own
    // alignment (centred labels, buttons) keeps it; one-line text looks the same. Not with extra letter spacing
    // (Easy reading and dyslexia-friendly settings): uneven word gaps make those harder to read.
    val justify = prefs.letterSpacingEm == 0f
    val base = if (!justify) base0 else base0.run {
        fun TextStyle.j() = copy(textAlign = androidx.compose.ui.text.style.TextAlign.Justify, hyphens = androidx.compose.ui.text.style.Hyphens.Auto)
        copy(
            displayLarge = displayLarge.j(), displayMedium = displayMedium.j(), displaySmall = displaySmall.j(),
            headlineLarge = headlineLarge.j(), headlineMedium = headlineMedium.j(), headlineSmall = headlineSmall.j(),
            titleLarge = titleLarge.j(), titleMedium = titleMedium.j(), titleSmall = titleSmall.j(),
            bodyLarge = bodyLarge.j(), bodyMedium = bodyMedium.j(), bodySmall = bodySmall.j(),
            labelLarge = labelLarge.j(), labelMedium = labelMedium.j(), labelSmall = labelSmall.j(),
        )
    }
    val l = prefs.lineHeightFactor
    val e = prefs.letterSpacingEm
    if (l == 1f && e == 0f) return base
    return base.copy(
        displayLarge = base.displayLarge.adjusted(l, e), displayMedium = base.displayMedium.adjusted(l, e), displaySmall = base.displaySmall.adjusted(l, e),
        headlineLarge = base.headlineLarge.adjusted(l, e), headlineMedium = base.headlineMedium.adjusted(l, e), headlineSmall = base.headlineSmall.adjusted(l, e),
        titleLarge = base.titleLarge.adjusted(l, e), titleMedium = base.titleMedium.adjusted(l, e), titleSmall = base.titleSmall.adjusted(l, e),
        bodyLarge = base.bodyLarge.adjusted(l, e), bodyMedium = base.bodyMedium.adjusted(l, e), bodySmall = base.bodySmall.adjusted(l, e),
        labelLarge = base.labelLarge.adjusted(l, e), labelMedium = base.labelMedium.adjusted(l, e), labelSmall = base.labelSmall.adjusted(l, e),
    )
}

/** Pure black / white backgrounds, full-strength text and an accent pushed to 7:1 (WCAG AAA). */
fun highContrast(base: ColorScheme, dark: Boolean): ColorScheme {
    val bg = if (dark) Color.Black else Color.White
    val fg = if (dark) Color.White else Color.Black
    val tile = if (dark) Color(0xFF1A1A1A) else Color(0xFFF0F0F0)
    val primary = readableOn(base.primary, bg, fg, target = 7f)
    val onPrimary = if (dark) Color.Black else Color.White
    return base.copy(
        primary = primary, onPrimary = readableOn(onPrimary, primary, if (dark) Color.Black else Color.White),
        primaryContainer = tile, onPrimaryContainer = fg,
        secondaryContainer = tile, onSecondaryContainer = fg,
        background = bg, onBackground = fg,
        surface = bg, onSurface = fg,
        surfaceVariant = tile, onSurfaceVariant = fg,
        surfaceContainer = tile, surfaceContainerLow = bg, surfaceContainerHigh = tile,
        surfaceContainerLowest = bg, surfaceContainerHighest = tile,
        outline = fg, outlineVariant = if (dark) Color(0xFF8A8A8A) else Color(0xFF5A5A5A),
    )
}

private fun Color.grey(): Color {
    val l = 0.299f * red + 0.587f * green + 0.114f * blue
    return Color(l, l, l, alpha)
}

/** Every colour in the scheme turned to grey of the same lightness (Mono). */
fun ColorScheme.greyscale(): ColorScheme = copy(
    primary = primary.grey(), onPrimary = onPrimary.grey(), primaryContainer = primaryContainer.grey(), onPrimaryContainer = onPrimaryContainer.grey(),
    inversePrimary = inversePrimary.grey(),
    secondary = secondary.grey(), onSecondary = onSecondary.grey(), secondaryContainer = secondaryContainer.grey(), onSecondaryContainer = onSecondaryContainer.grey(),
    tertiary = tertiary.grey(), onTertiary = onTertiary.grey(), tertiaryContainer = tertiaryContainer.grey(), onTertiaryContainer = onTertiaryContainer.grey(),
    background = background.grey(), onBackground = onBackground.grey(),
    surface = surface.grey(), onSurface = onSurface.grey(), surfaceVariant = surfaceVariant.grey(), onSurfaceVariant = onSurfaceVariant.grey(),
    surfaceTint = surfaceTint.grey(), inverseSurface = inverseSurface.grey(), inverseOnSurface = inverseOnSurface.grey(),
    error = error.grey(), onError = onError.grey(), errorContainer = errorContainer.grey(), onErrorContainer = onErrorContainer.grey(),
    outline = outline.grey(), outlineVariant = outlineVariant.grey(),
    surfaceBright = surfaceBright.grey(), surfaceDim = surfaceDim.grey(),
    surfaceContainer = surfaceContainer.grey(), surfaceContainerHigh = surfaceContainerHigh.grey(), surfaceContainerHighest = surfaceContainerHighest.grey(),
    surfaceContainerLow = surfaceContainerLow.grey(), surfaceContainerLowest = surfaceContainerLowest.grey(),
)

/**
 * Show focus: the usual ripple plus a thick outline while the element has keyboard / switch-access focus.
 * Applies to everything that uses the theme's indication (clickable rows, cards, tiles).
 */
class FocusRingIndication(private val base: Indication, private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = FocusRingNode(base, interactionSource, color)

    override fun equals(other: Any?) = other is FocusRingIndication && other.base == base && other.color == color
    override fun hashCode() = 31 * base.hashCode() + color.hashCode()
}

private class FocusRingNode(base: Indication, private val source: InteractionSource, private val color: Color) :
    DelegatingNode(), DrawModifierNode {
    private var focusCount = 0

    init {
        // Keep the normal ripple (the theme's indication) underneath the ring.
        (base as? IndicationNodeFactory)?.let { delegate(it.create(source)) }
    }

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { i ->
                when (i) {
                    is FocusInteraction.Focus -> { focusCount++; invalidateDraw() }
                    is FocusInteraction.Unfocus -> { focusCount = (focusCount - 1).coerceAtLeast(0); invalidateDraw() }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (focusCount > 0) {
            val w = 3.dp.toPx()
            drawRoundRect(
                color, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w),
                cornerRadius = CornerRadius(12.dp.toPx()), style = Stroke(w),
            )
        }
    }
}
