package com.meta.wearable.dat.externalsampleapps.cameraaccess.translate

/** South Africa's 12 official languages (Constitution, as amended in 2023). */
data class SaLanguage(
    val code: String,          // ISO 639-1/3 used in the app and by OPUS-MT
    val name: String,          // name in English
    val nativeName: String,
    val nllb: String?,         // NLLB-200 / FLORES-200 code, or null if NLLB doesn't cover it
    val isSignLanguage: Boolean = false,
    val aliases: List<String> = emptyList(),
)

object SaLanguages {
    val all = listOf(
        SaLanguage("en", "English", "English", "eng_Latn", aliases = listOf("eng")),
        SaLanguage("af", "Afrikaans", "Afrikaans", "afr_Latn", aliases = listOf("afr")),
        SaLanguage("zu", "isiZulu", "isiZulu", "zul_Latn", aliases = listOf("zulu", "zul")),
        SaLanguage("xh", "isiXhosa", "isiXhosa", "xho_Latn", aliases = listOf("xhosa", "xho")),
        SaLanguage("nso", "Sepedi", "Sesotho sa Leboa", "nso_Latn", aliases = listOf("northern sotho", "pedi", "sesotho sa leboa")),
        SaLanguage("st", "Sesotho", "Sesotho", "sot_Latn", aliases = listOf("southern sotho", "sotho", "sot")),
        SaLanguage("tn", "Setswana", "Setswana", "tsn_Latn", aliases = listOf("tswana", "tsn")),
        SaLanguage("ss", "siSwati", "siSwati", "ssw_Latn", aliases = listOf("swati", "swazi", "ssw")),
        SaLanguage("ts", "Xitsonga", "Xitsonga", "tso_Latn", aliases = listOf("tsonga", "tso")),
        SaLanguage("ve", "Tshivenda", "Tshivenḓa", null, aliases = listOf("venda", "tshivenḓa", "ven")),
        SaLanguage("nr", "isiNdebele", "isiNdebele", null, aliases = listOf("ndebele", "south ndebele", "southern ndebele", "nbl")),
        SaLanguage("sasl", "South African Sign Language", "SASL", null, isSignLanguage = true, aliases = listOf("sign language", "sasl")),
    )

    /** "isiZulu", "zulu", "zu", "zul_Latn" → isiZulu. */
    fun find(query: String): SaLanguage? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        return all.firstOrNull { l ->
            q == l.code || q == l.name.lowercase() || q == l.nativeName.lowercase() || q == l.nllb?.lowercase() || q in l.aliases
        } ?: all.firstOrNull { l -> l.name.lowercase().contains(q) || q.contains(l.name.lowercase()) }
    }

    fun byCode(code: String) = all.first { it.code == code }
}
