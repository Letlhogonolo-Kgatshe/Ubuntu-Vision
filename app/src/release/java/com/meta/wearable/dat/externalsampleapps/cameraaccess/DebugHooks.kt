package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Release builds: no fake-glasses kit (it's debug-only), so nothing to show. */
object DebugHooks {
    @Suppress("UNUSED_PARAMETER")
    fun hasMockDevices(context: Context): Boolean = false

    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun MockDeviceScreen(modifier: Modifier) = Unit
}
