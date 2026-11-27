package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Natural voices on the phone: downloads the voice pack if it's missing (about 110 MB), then times each voice.
 * Results in logcat tag "NaturalVoiceTest". Run on its own: -e class ...NaturalVoiceTest
 */
class NaturalVoiceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun log(s: String) { Log.i("NaturalVoiceTest", s); println(s) }

    @Test fun downloadAndSpeak(): Unit {
        SettingsManager.init(context)
        NaturalVoice.init(context)
        if (!NaturalVoice.isInstalled()) {
            val t0 = System.currentTimeMillis()
            NaturalVoice.download()
            var last = ""
            while (System.currentTimeMillis() - t0 < 15 * 60_000L) {
                val p = NaturalVoice.pack.value
                if (p.toString() != last) { last = p.toString(); log("pack: $p") }
                if (p is NaturalVoice.Pack.Ready || p is NaturalVoice.Pack.Failed) break
                Thread.sleep(1000)
            }
            log("download took ${(System.currentTimeMillis() - t0) / 1000} s")
        }
        assertTrue("pack: ${NaturalVoice.pack.value}", NaturalVoice.isInstalled())

        val text = "Hi Letlhogonolo. Your rooibos timer is done, and it's 24 degrees in Johannesburg. " +
            "You have R250 left in your grocery budget, and your next meeting is at 10:30."
        for (n in listOf(4)) {
            NaturalVoice.threads = n
            NaturalVoice.measure("Warm up.", "sarah")
            val (sec, ms) = NaturalVoice.measure(text, "sarah")!!
            log("threads=$n: ${"%.1f".format(sec)} s of speech in $ms ms (real-time factor ${"%.2f".format(ms / 1000f / sec)})")
        }
        NaturalVoice.threads = 4
        for (v in NaturalVoice.VOICES) {
            val r = NaturalVoice.measure(text, v.id)
            assertTrue("no audio for ${v.name}", r != null && r.first > 3f)
            val (sec, ms) = r!!
            log("${v.name}: ${"%.1f".format(sec)} s of speech in $ms ms (real-time factor ${"%.2f".format(ms / 1000f / sec)})")
        }
        // First sentence only: how long until speech starts.
        val t1 = System.currentTimeMillis()
        val first = NaturalVoice.measure("Hi Letlhogonolo.", "sarah")!!
        log("first short sentence: ${System.currentTimeMillis() - t1} ms for ${"%.1f".format(first.first)} s")

        // Out loud, so a person can listen: Sarah says one line.
        var done = false
        NaturalVoice.say("This is Sarah, speaking offline on your Galaxy S21.", voiceId = "sarah") { done = true }
        val t2 = System.currentTimeMillis()
        while (!done && System.currentTimeMillis() - t2 < 30_000) Thread.sleep(100)
        log("spoken aloud: $done")
    }
}
