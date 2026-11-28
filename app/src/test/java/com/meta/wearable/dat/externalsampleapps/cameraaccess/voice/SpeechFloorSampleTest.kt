package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A voice sample must never be heard as the user (owner's bug: a Gemini sample was remembered as their words). */
class SpeechFloorSampleTest {
    @Test fun micIsBlockedWhileASamplePlaysAndJustAfter() {
        Thread.sleep(800) // let any earlier quiet period end
        assertFalse(SpeechFloor.micBlockedBySample)
        SpeechFloor.sampleStarted()
        assertTrue(SpeechFloor.micBlockedBySample)
        SpeechFloor.sampleFinished()
        assertTrue("echo time right after the sample", SpeechFloor.micBlockedBySample)
        Thread.sleep(800)
        assertFalse(SpeechFloor.micBlockedBySample)
    }

    @Test fun extraFinishCallsNeverLeaveTheMicBlocked() {
        SpeechFloor.sampleFinished()
        SpeechFloor.sampleFinished()
        Thread.sleep(800)
        assertFalse(SpeechFloor.micBlockedBySample)
    }

    @Test fun samplesWithoutAnEndBlockForTheirLength() {
        SpeechFloor.sampleFor(200)
        assertTrue(SpeechFloor.micBlockedBySample)
        Thread.sleep(1_000)
        assertFalse(SpeechFloor.micBlockedBySample)
    }
}
