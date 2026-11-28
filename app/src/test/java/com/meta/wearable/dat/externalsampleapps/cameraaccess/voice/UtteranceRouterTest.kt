package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UtteranceRouterTest {
    @Test fun eachUtteranceFinishesOnce() {
        val r = UtteranceRouter<String>()
        r.register("a", "done-a", null)
        assertEquals("done-a", r.finish("a"))
        assertNull("onStop after onDone is ignored", r.finish("a"))
        assertNull("unknown id", r.finish("zzz"))
        assertTrue(r.isEmpty())
    }

    @Test fun startRunsOnce() {
        val r = UtteranceRouter<String>()
        var started = 0
        r.register("a", null, { started++ })
        r.started("a")?.invoke(); r.started("a")?.invoke()
        assertEquals(1, started)
        assertNull("registered without a done callback", r.finish("a"))
        assertTrue(r.isEmpty())
    }

    @Test fun stopDrainsInOrder() {
        val r = UtteranceRouter<String>()
        r.register("1", "one", null); r.register("2", null, null); r.register("3", "three", null)
        assertEquals(listOf("one", "three"), r.drainAll())
        assertTrue(r.isEmpty())
    }
}
