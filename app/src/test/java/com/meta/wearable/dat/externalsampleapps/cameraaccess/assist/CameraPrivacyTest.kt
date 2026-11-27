package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraPrivacyTest {
    @After fun reset() = CameraPrivacy.resume()

    @Test fun framesPassWhenNotPaused() = assertEquals("frame", CameraPrivacy.allow("frame"))

    @Test fun noFrameWhilePaused() {
        CameraPrivacy.pause()
        assertNull(CameraPrivacy.allow("frame captured just before the pause"))
    }

    @Test fun framesFlowAgainAfterResume() {
        CameraPrivacy.pause()
        CameraPrivacy.resume()
        assertEquals("frame", CameraPrivacy.allow("frame"))
    }
}
