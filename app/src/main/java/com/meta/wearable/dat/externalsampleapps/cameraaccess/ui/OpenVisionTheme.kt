package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** OpenVision colours: deep teal (sight / calm) with a warm saffron accent. */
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

val OpenVisionLight: ColorScheme = lightColorScheme(
    primary = Brand.Teal, onPrimary = Color.White,
    primaryContainer = Brand.TealContainer, onPrimaryContainer = Color(0xFF042F2E),
    secondary = Brand.Saffron, onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7), onSecondaryContainer = Color(0xFF451A03),
    background = Brand.Paper, onBackground = Brand.Ink,
    surface = Color.White, onSurface = Brand.Ink,
    surfaceVariant = Brand.PaperVariant, onSurfaceVariant = Color(0xFF3F4B4A),
    outline = Color(0xFF8A9A98),
)

val OpenVisionDark: ColorScheme = darkColorScheme(
    primary = Brand.TealLight, onPrimary = Color(0xFF003733),
    primaryContainer = Brand.TealContainerDark, onPrimaryContainer = Brand.TealContainer,
    secondary = Brand.SaffronLight, onSecondary = Color(0xFF3B2300),
    secondaryContainer = Color(0xFF5C3A00), onSecondaryContainer = Color(0xFFFEF3C7),
    background = Brand.Night, onBackground = Color(0xFFE6EDF0),
    surface = Brand.NightSurface, onSurface = Color(0xFFE6EDF0),
    surfaceVariant = Brand.NightSurfaceVariant, onSurfaceVariant = Color(0xFFB7C4C9),
    outline = Color(0xFF6B7B80),
)

/** Theme choice, applied immediately (Settings > Appearance). */
object ThemeState {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    private val _mode = MutableStateFlow(SettingsManager.themeMode)
    val mode: StateFlow<String> = _mode.asStateFlow()
    private val _dynamic = MutableStateFlow(SettingsManager.dynamicColor)
    val dynamic: StateFlow<Boolean> = _dynamic.asStateFlow()

    fun setMode(m: String) { SettingsManager.themeMode = m; _mode.value = m }
    fun setDynamic(on: Boolean) { SettingsManager.dynamicColor = on; _dynamic.value = on }
}

@Composable
fun openVisionColors(): ColorScheme {
    val mode by ThemeState.mode.collectAsStateWithLifecycle()
    val dynamic by ThemeState.dynamic.collectAsStateWithLifecycle()
    val dark = when (mode) { ThemeState.LIGHT -> false; ThemeState.DARK -> true; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    return when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> OpenVisionDark
        else -> OpenVisionLight
    }
}

@Composable
fun OpenVisionTheme(content: @Composable () -> Unit) {
    val colors = openVisionColors()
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
    MaterialTheme(colorScheme = colors, content = content)
}
