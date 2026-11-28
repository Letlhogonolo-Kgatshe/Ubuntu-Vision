package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import android.os.PowerManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HeatGuardTest {
    @Test fun androidThermalStatusMapsToThreeLevels() {
        assertEquals(Level.NORMAL, HeatGuard.levelFor(PowerManager.THERMAL_STATUS_NONE))
        assertEquals(Level.NORMAL, HeatGuard.levelFor(PowerManager.THERMAL_STATUS_LIGHT))
        assertEquals(Level.WARM, HeatGuard.levelFor(PowerManager.THERMAL_STATUS_MODERATE))
        assertEquals(Level.HOT, HeatGuard.levelFor(PowerManager.THERMAL_STATUS_SEVERE))
        assertEquals(Level.HOT, HeatGuard.levelFor(PowerManager.THERMAL_STATUS_CRITICAL))
        assertEquals(Level.HOT, HeatGuard.levelFor(PowerManager.THERMAL_STATUS_SHUTDOWN))
    }

    @Test fun onlyGettingHotIsSpoken() {
        assertNotNull(HeatGuard.announcement(Level.NORMAL, Level.HOT))
        assertNotNull(HeatGuard.announcement(Level.WARM, Level.HOT))
        assertNull(HeatGuard.announcement(Level.HOT, Level.HOT))
        assertNull(HeatGuard.announcement(Level.NORMAL, Level.WARM))
        assertNull(HeatGuard.announcement(Level.HOT, Level.NORMAL))
    }
}
