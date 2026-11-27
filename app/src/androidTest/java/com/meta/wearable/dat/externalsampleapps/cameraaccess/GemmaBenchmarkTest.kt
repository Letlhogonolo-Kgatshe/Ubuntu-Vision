package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.content.Context
import android.os.PowerManager
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Speed test for Gemma 4 on this phone (TODO_NEXT §7). Not part of the normal test run: it needs the model pushed to
 * the app's external files folder first (see docs/ON_DEVICE_AI.md) and is skipped without it.
 * Run one backend at a time: -e class ...GemmaBenchmarkTest#cpu (or #gpu). Results go to logcat tag "GemmaBench".
 */
class GemmaBenchmarkTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val modelName = InstrumentationRegistry.getArguments().getString("model") ?: "gemma-4-E2B-it.litertlm"
    private val model = File(context.getExternalFilesDir(null), modelName)

    @Test fun cpu(): Unit = bench("CPU") { Backend.CPU() }
    @Test fun gpu(): Unit = bench("GPU") { Backend.GPU() }

    private fun log(s: String) { Log.i("GemmaBench", s); println(s) }

    private fun vm(key: String): String =
        File("/proc/self/status").readLines().firstOrNull { it.startsWith(key) }?.substringAfter(":")?.trim() ?: "?"

    private fun thermal(): Int = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).currentThermalStatus

    private fun bench(name: String, backend: () -> Backend) = runBlocking {
        assumeTrue("Push the model to ${model.path} first", model.exists())
        log("[$name] model=${model.name} size=${model.length() / 1_000_000} MB thermal=${thermal()} rss=${vm("VmRSS")}")

        val t0 = System.nanoTime()
        val engine = Engine(EngineConfig(modelPath = model.path, backend = backend(), cacheDir = context.cacheDir.path, maxNumTokens = 2048))
        engine.initialize()
        log("[$name] load=${ms(t0)} ms rss=${vm("VmRSS")}")

        engine.use {
            // Short question (how a voice reply feels), then a long prompt (a document or briefing), each in a new chat.
            run(engine, name, "short", "In two sentences, what should I pack for a rainy day in Johannesburg?")
            run(engine, name, "long", LONG_PROMPT)
            run(engine, name, "short-again", "Give me three quick tips for staying focused while studying.")
        }
        log("[$name] peak rss=${vm("VmHWM")} thermal=${thermal()}")
    }

    private fun run(engine: Engine, name: String, label: String, prompt: String) {
        engine.createConversation().use { chat ->
            val start = System.nanoTime()
            var first = 0L
            var chunks = 0
            val text = StringBuilder()
            // Callback API: the Flow variant needs a newer kotlinx-coroutines than the app ships.
            val done = CountDownLatch(1)
            var error: Throwable? = null
            chat.sendMessageAsync(prompt, object : MessageCallback {
                override fun onMessage(message: Message) {
                    val piece = message.toString()
                    if (piece.isNotEmpty()) {
                        if (first == 0L) first = System.nanoTime()
                        chunks++
                        text.append(piece)
                    }
                }
                override fun onDone() { done.countDown() }
                override fun onError(throwable: Throwable) { error = throwable; done.countDown() }
            })
            check(done.await(10, TimeUnit.MINUTES)) { "No reply after 10 minutes" }
            error?.let { throw it }
            val end = System.nanoTime()
            val decodeSec = (end - first) / 1e9
            val estTokens = text.length / 4.0
            log(
                "[$name] $label: prompt≈${prompt.length / 4} tokens, first word=${(first - start) / 1_000_000} ms, " +
                    "reply=${text.length} chars in ${"%.1f".format(decodeSec)} s, chunks=$chunks " +
                    "(${"%.1f".format(chunks / decodeSec)} chunks/s, ≈${"%.1f".format(estTokens / decodeSec)} tokens/s), " +
                    "thermal=${thermal()}",
            )
            log("[$name] $label reply: ${text.toString().replace('\n', ' ').take(300)}")
        }
    }

    private fun ms(from: Long) = (System.nanoTime() - from) / 1_000_000

    companion object {
        private val LONG_PROMPT = buildString {
            append("Here are my notes for the day. Summarise them in five short bullet points, then tell me the one thing I should do first.\n\n")
            repeat(6) { i ->
                append(
                    "Note ${i + 1}: The project meeting moved to Thursday at ten. I still need to finish the budget sheet, " +
                        "email the supplier about the late delivery, and book the car service. Load-shedding is stage two " +
                        "from 18:00 to 20:30, so charge the laptop and the power bank before then. Mom asked me to buy bread, " +
                        "milk and airtime on the way home. The gym closes early on public holidays. ",
                )
            }
        }
    }
}
