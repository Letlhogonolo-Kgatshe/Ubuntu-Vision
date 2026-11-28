package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PermissionOff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertSwitchesTest {
    @Test fun eachKindHasItsSwitch() {
        assertEquals(AlertSwitches.KEY_TIMERS, AlertSwitches.keyFor(AlertStore.TIMER))
        assertEquals(AlertSwitches.KEY_TIMERS, AlertSwitches.keyFor(AlertStore.POMODORO))
        assertEquals(AlertSwitches.KEY_REMINDERS, AlertSwitches.keyFor(AlertStore.REMINDER))
        assertEquals(AlertSwitches.KEY_PLACES, AlertSwitches.keyFor(AlertSwitches.PLACE))
        // Alarms set before the kind was sent along, or an unknown kind: treated as a reminder.
        assertEquals(AlertSwitches.KEY_REMINDERS, AlertSwitches.keyFor(null))
        assertEquals(AlertSwitches.KEY_REMINDERS, AlertSwitches.keyFor("something new"))
    }

    @Test fun offNoteNeverPromisesARing() {
        assertTrue(AlertSwitches.offNote(AlertStore.TIMER).contains("won't ring"))
        assertTrue(AlertSwitches.offNote(AlertStore.REMINDER).contains("won't notify"))
        assertTrue(AlertSwitches.offNote(AlertSwitches.PLACE).contains("won't notify"))
    }

    @Test fun permissionRowsRevokeTheRightPermissions() {
        val tools33 = PermissionOff.runtimeFor(PermissionOff.Row.TOOLS, 33)
        assertTrue("android.permission.POST_NOTIFICATIONS" in tools33)
        // Approximate location is shared with the weather; turning off timers & calendar leaves it.
        assertFalse(tools33.any { it.contains("LOCATION") })
        assertFalse("android.permission.POST_NOTIFICATIONS" in PermissionOff.runtimeFor(PermissionOff.Row.TOOLS, 32))
        assertEquals(
            listOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_BACKGROUND_LOCATION"),
            PermissionOff.runtimeFor(PermissionOff.Row.PRECISE_LOCATION, 34),
        )
        assertEquals(listOf("android.permission.SEND_SMS"), PermissionOff.runtimeFor(PermissionOff.Row.SMS, 34))
    }

    @Test fun onlyAndroid13RevokesInApp() {
        assertTrue(PermissionOff.canRevokeInApp(PermissionOff.Row.SMS, 33))
        assertFalse(PermissionOff.canRevokeInApp(PermissionOff.Row.SMS, 32))
        // Special access always goes through Android's settings.
        assertFalse(PermissionOff.canRevokeInApp(PermissionOff.Row.NOTIFICATION_ACCESS, 35))
    }
}
