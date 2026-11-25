package com.meta.wearable.dat.externalsampleapps.cameraaccess.translate

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.util.Log
import java.io.File
import java.nio.LongBuffer

/**
 * An encoder–decoder translation model exported to ONNX (Hugging Face Optimum layout:
 * encoder_model*.onnx + decoder_model*.onnx), run with greedy decoding.
 *
 * NLLB:   encoder input  = [src_lang] + tokens + [</s>], decoder starts with [</s>, tgt_lang]
 * Marian: encoder input  = tokens + [</s>],             decoder starts with [<pad>]
 */
class Seq2SeqModel(
    encoderFile: File,
    decoderFile: File,
    val tokenizer: SubwordTokenizer,
    private val eosId: Int,
    private val bannedIds: Set<Int> = emptySet(),
) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val options = OrtSession.SessionOptions().apply {
        setIntraOpNumThreads(4)
        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
    }
    private val encoder = env.createSession(encoderFile.absolutePath, options)
    private val decoder = env.createSession(decoderFile.absolutePath, options)

    private fun name(session: OrtSession, vararg candidates: String) =
        candidates.firstOrNull { it in session.inputNames } ?: candidates.first()

    /**
     * Translates one sentence. [prefix]/[suffix] wrap the source ids (e.g. language token, </s>);
     * [decoderStart] are the forced first decoder ids.
     */
    fun generate(sourceIds: IntArray, decoderStart: IntArray, maxNewTokens: Int): IntArray {
        val srcLen = sourceIds.size
        val ids = LongArray(srcLen) { sourceIds[it].toLong() }
        val mask = LongArray(srcLen) { 1L }
        val shape = longArrayOf(1, srcLen.toLong())

        OnnxTensor.createTensor(env, LongBuffer.wrap(ids), shape).use { idsT ->
            OnnxTensor.createTensor(env, LongBuffer.wrap(mask), shape).use { maskT ->
                encoder.run(mapOf(name(encoder, "input_ids") to idsT, name(encoder, "attention_mask") to maskT)).use { encOut ->
                    val hidden = encOut[0] as OnnxTensor
                    val out = decoderStart.toMutableList()
                    repeat(maxNewTokens) {
                        val dec = LongArray(out.size) { out[it].toLong() }
                        OnnxTensor.createTensor(env, LongBuffer.wrap(dec), longArrayOf(1, dec.size.toLong())).use { decT ->
                            val inputs = mapOf(
                                name(decoder, "input_ids") to decT,
                                name(decoder, "encoder_hidden_states") to hidden,
                                name(decoder, "encoder_attention_mask", "attention_mask") to maskT,
                            )
                            decoder.run(inputs).use { res ->
                                val logits = res[0] as OnnxTensor
                                val buf = logits.floatBuffer
                                val vocab = logits.info.shape[2].toInt()
                                val offset = (out.size - 1) * vocab
                                var best = 0; var bestScore = Float.NEGATIVE_INFINITY
                                for (v in 0 until vocab) {
                                    if (v in bannedIds) continue
                                    val s = buf.get(offset + v)
                                    if (s > bestScore) { bestScore = s; best = v }
                                }
                                out += best
                                if (best == eosId) return out.drop(decoderStart.size).dropLast(1).toIntArray()
                            }
                        }
                    }
                    return out.drop(decoderStart.size).toIntArray()
                }
            }
        }
    }

    override fun close() {
        runCatching { encoder.close() }
        runCatching { decoder.close() }
        runCatching { options.close() }
    }

    companion object {
        private const val TAG = "Seq2SeqModel"

        /** Splits text into sentence-sized chunks so each fits the model comfortably. */
        fun sentences(text: String): List<String> =
            text.split(Regex("(?<=[.!?;:])\\s+|\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
                .flatMap { s -> if (s.length <= 400) listOf(s) else s.chunked(400) }

        fun log(msg: String) = Log.d(TAG, msg)
    }
}
