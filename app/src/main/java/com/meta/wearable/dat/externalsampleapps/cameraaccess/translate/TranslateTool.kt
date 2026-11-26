package com.meta.wearable.dat.externalsampleapps.cameraaccess.translate

import za.openvision.satranslate.SaLanguages
import za.openvision.satranslate.Translator

import com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import org.json.JSONObject

/** "Interpret between me and this person in isiZulu" → opens the live interpreter and starts listening. */
object InterpreterTool : NativeTool {
    override val name = "start_interpreter"
    override val description = "Open the live interpreter for a face-to-face conversation with someone who speaks another South African language: the user speaks, the phone speaks the translation to the other person, and their reply is translated back. Use when the user asks you to interpret or help them talk to someone in that language. With mode 'listen' it instead translates one way, continuously, what others say (a lecture, sermon, radio, a meeting) into the user's ear. The conversation with you pauses while it runs."
    override val parameters = NativeTools.schema(
        listOf("their_language"),
        "their_language" to ("string" to "The other person's language, e.g. isiZulu, Sesotho, Xitsonga"),
        "my_language" to ("string" to "The user's language; default English"),
        "mode" to ("string" to "conversation (default, two-way) or listen (one-way live translation)"),
    )

    override suspend fun execute(args: JSONObject): String {
        val them = SaLanguages.find(args.optString("their_language")) ?: return "I don't know the language '${args.optString("their_language")}'."
        if (them.isSignLanguage) return "South African Sign Language needs a camera-based model; the interpreter can't do it yet."
        val you = SaLanguages.find(args.optString("my_language").ifBlank { "en" }) ?: SaLanguages.byCode("en")
        val ctx = NativeTools.context
        val listen = args.optString("mode").lowercase().startsWith("listen")
        Interpreter.open(ctx, them = them, you = you, mode = if (listen) Interpreter.Mode.LISTEN else Interpreter.Mode.CONVERSATION)
        // Give the assistant a moment to say it's starting, then take over the mic.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ Interpreter.start(ctx) }, 3500)
        return if (listen) "Live translation opening: ${them.name} → ${you.name}. Tell the user briefly it's listening now."
            else "Interpreter opening for ${you.name} ⇄ ${them.name}. Tell the user briefly to start speaking after the beep."
    }
}

/** "How do you say 'where is the station' in isiZulu?", "Translate this sign from Afrikaans". */
object TranslateTool : NativeTool {
    override val name = "translate"
    override val description = "Translate text between South Africa's official languages (English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati, Xitsonga, Tshivenda, isiNdebele). Uses offline on-phone models when installed, otherwise the online AI. Use it for any translation involving these languages, then say the result (and pronounce it as best you can)."
    override val parameters = NativeTools.schema(
        listOf("text", "to"),
        "text" to ("string" to "The exact text to translate"),
        "to" to ("string" to "Target language, e.g. isiZulu, Sesotho, Afrikaans"),
        "from" to ("string" to "Source language; default English"),
    )

    override suspend fun execute(args: JSONObject): String {
        val text = args.optString("text").trim()
        if (text.isEmpty()) return "What should I translate?"
        val to = SaLanguages.find(args.optString("to")) ?: return "I don't know the language '${args.optString("to")}'."
        val from = SaLanguages.find(args.optString("from").ifBlank { "en" }) ?: SaLanguages.byCode("en")
        return try {
            val r = Translator.translate(text, from, to)
            "${to.name} translation (${r.engine}): ${r.text}"
        } catch (e: Exception) {
            e.message ?: "Translation failed."
        }
    }
}
