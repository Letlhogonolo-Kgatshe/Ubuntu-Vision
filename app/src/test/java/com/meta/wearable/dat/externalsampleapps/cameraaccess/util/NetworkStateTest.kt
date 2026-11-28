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
}
