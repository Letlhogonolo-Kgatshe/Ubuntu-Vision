package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceHealthTest {
    @Test fun eachLevelSaysWhatUbuntuVisionDoes() {
        val r = DeviceHealth.Reading(31.4f, 82, false)
        val cool = DeviceHealth.describe(HeatGuard.Level.NORMAL, r, glassesConnected = false)
        assertEquals("Cool · 31°C", cool.headline)
        assertEquals("All normal.", cool.doing)
        assertEquals("Battery 82% · Glasses off", cool.details)
        assertEquals("Warm", DeviceHealth.describe(HeatGuard.Level.WARM, r, false).word)
        assertEquals("Camera paused; voice only until the phone cools.", DeviceHealth.describe(HeatGuard.Level.HOT, r, false).doing)
    }

    @Test fun missingFiguresAreLeftOut() {
        val s = DeviceHealth.describe(HeatGuard.Level.NORMAL, DeviceHealth.Reading(null, null, false), glassesConnected = true)
        assertEquals("Cool", s.headline)
        assertEquals("Glasses on", s.details)
        assertEquals("Battery 50%, charging · Glasses on", DeviceHealth.describe(HeatGuard.Level.NORMAL, DeviceHealth.Reading(30f, 50, true), true).details)
    }
}
