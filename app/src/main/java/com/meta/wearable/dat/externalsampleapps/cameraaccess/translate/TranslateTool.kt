package com.meta.wearable.dat.externalsampleapps.cameraaccess.translate

import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import org.json.JSONObject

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
