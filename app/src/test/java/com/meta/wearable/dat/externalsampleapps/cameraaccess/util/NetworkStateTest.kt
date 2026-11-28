package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkStateTest {
    @Test fun dataSaverRule() {
        assertTrue("switched on", NetworkState.dataSaverActive(manual = true, autoOnMobile = false, onMobileData = false))
        assertTrue("auto on mobile data", NetworkState.dataSaverActive(manual = false, autoOnMobile = true, onMobileData = true))
        assertFalse("auto, on Wi-Fi", NetworkState.dataSaverActive(manual = false, autoOnMobile = true, onMobileData = false))
        assertFalse("auto off", NetworkState.dataSaverActive(manual = false, autoOnMobile = false, onMobileData = true))
    }

    @Test fun threeChoicesRoundTrip() {
        NetworkState.SaverMode.values().forEach { m ->
            val (manual, auto) = NetworkState.switchesFor(m)
            org.junit.Assert.assertEquals(m, NetworkState.modeOf(manual, auto))
        }
        // Old settings map onto a choice: manual on wins, the default (auto on) is "On mobile data".
        org.junit.Assert.assertEquals(NetworkState.SaverMode.ALWAYS, NetworkState.modeOf(manual = true, autoOnMobile = false))
        org.junit.Assert.assertEquals(NetworkState.SaverMode.ON_MOBILE, NetworkState.modeOf(manual = false, autoOnMobile = true))
        val (m, a) = NetworkState.switchesFor(NetworkState.SaverMode.NEVER)
        assertFalse(NetworkState.dataSaverActive(m, a, onMobileData = true))
    }
}
