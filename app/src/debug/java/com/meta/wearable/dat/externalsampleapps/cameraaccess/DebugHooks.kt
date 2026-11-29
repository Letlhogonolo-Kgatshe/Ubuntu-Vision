package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.meta.wearable.dat.externalsampleapps.cameraaccess.ui.MockDeviceKitScreen
import com.meta.wearable.dat.mockdevice.MockDeviceKit

/** Debug builds: the fake-glasses kit (Meta's mwdat-mockdevice), for testing without hardware. */
object DebugHooks {
    fun hasMockDevices(context: Context): Boolean =
        runCatching { MockDeviceKit.getInstance(context).pairedDevices.isNotEmpty() }.getOrDefault(false)

    @Composable
    fun MockDeviceScreen(modifier: Modifier) = MockDeviceKitScreen(modifier = modifier)
}
