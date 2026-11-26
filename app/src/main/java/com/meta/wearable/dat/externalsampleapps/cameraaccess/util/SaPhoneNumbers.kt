package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

/** South African mobile networks, by the number ranges ICASA allocated to them. */
enum class MobileNetwork(val displayName: String) {
    VODACOM("Vodacom"),
    MTN("MTN"),
    CELL_C("Cell C"),
    TELKOM("Telkom Mobile"),
}

sealed interface PhoneCheck {
    /**
     * [e164] is the stored form ("+27821234567"); [national] the familiar "082 123 4567".
     * [networks] is empty for a landline; [isMobile] says whether it can receive an SMS.
     */
    data class Valid(val e164: String, val national: String, val networks: List<MobileNetwork>) : PhoneCheck {
        val isMobile get() = networks.isNotEmpty()
    }

    data class Invalid(val reason: PhoneError) : PhoneCheck
}

enum class PhoneError { EMPTY, WRONG_LENGTH, NOT_SOUTH_AFRICAN, NOT_A_MOBILE_PREFIX, NOT_A_PHONE_PREFIX, PLACEHOLDER_DIGITS }

/**
 * South African phone numbers, adapted from the Collective app's validator.
 *
 * Accepted ways of typing one: `082 123 4567`, `0821234567`, `+27 82 123 4567`, `27821234567`, and the common
 * slip `+27 082 123 4567` (the trunk 0 kept after +27). Spaces, dashes, dots and brackets are ignored. Every
 * number is stored as E.164 (`+27821234567`).
 *
 * Mobile prefixes (after the trunk 0), by the network that was allocated the range:
 *   Vodacom 060, 064, 066, 071, 072, 076, 079, 082
 *   MTN     060, 063, 073, 078, 083
 *   Cell C  061, 062, 065, 074, 084
 *   Telkom  061, 067, 068, 081
 * 060 and 061 are shared. Since number portability a number may have moved network, so the network shown is
 * the one it was issued by.
 *
 * With [allowLandline], geographic area codes (010–018, 021–023, 027–028, 031–036, 039–049, 051, 053–058) are
 * accepted too: an emergency contact may be a home or work number. Toll-free / shared-cost (080x, 086x),
 * VoIP (087) and unallocated ranges are always refused: they're no use in an emergency.
 */
object SaPhoneNumbers {

    private val NETWORKS_BY_PREFIX: Map<String, List<MobileNetwork>> = buildMap {
        fun add(network: MobileNetwork, vararg prefixes: String) =
            prefixes.forEach { put(it, (get(it) ?: emptyList()) + network) }
        add(MobileNetwork.VODACOM, "60", "64", "66", "71", "72", "76", "79", "82")
        add(MobileNetwork.MTN, "60", "63", "73", "78", "83")
        add(MobileNetwork.CELL_C, "61", "62", "65", "74", "84")
        add(MobileNetwork.TELKOM, "61", "67", "68", "81")
    }

    /** Geographic area codes as they appear after the trunk 0 ("11" for Johannesburg's 011). */
    private val LANDLINE_PREFIXES: Set<String> =
        (10..18).map { "$it" }.toSet() + setOf("21", "22", "23", "27", "28") + (31..36).map { "$it" } +
            (39..49).map { "$it" } + setOf("51") + (53..58).map { "$it" }

    val MOBILE_PREFIXES: Set<String> get() = NETWORKS_BY_PREFIX.keys

    /** Keeps only digits and a leading "+", capped at the longest accepted form (+27 0XX XXX XXXX = 12 digits). */
    fun sanitizeInput(raw: String): String {
        val plus = raw.trimStart().startsWith("+")
        val digits = raw.filter { it.isDigit() }.take(12)
        return if (plus) "+$digits" else digits
    }

    fun check(input: String, allowLandline: Boolean = false): PhoneCheck {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return PhoneCheck.Invalid(PhoneError.EMPTY)
        val digits = trimmed.filter { it.isDigit() }

        // Reduce every accepted format to the 9 digits after +27 / 0.
        var subscriber = when {
            trimmed.startsWith("+") ->
                if (digits.startsWith("27")) digits.drop(2) else return PhoneCheck.Invalid(PhoneError.NOT_SOUTH_AFRICAN)
            digits.startsWith("27") && digits.length in 11..12 -> digits.drop(2)
            digits.startsWith("0") -> digits.drop(1)
            else -> return PhoneCheck.Invalid(
                if (digits.length == 10 || digits.length == 9) PhoneError.NOT_SOUTH_AFRICAN else PhoneError.WRONG_LENGTH
            )
        }
        // "+27 082 …": the trunk 0 doesn't belong after the country code, but it's an easy slip.
        if (subscriber.length == 10 && subscriber.startsWith("0")) subscriber = subscriber.drop(1)
        if (subscriber.length != 9) return PhoneCheck.Invalid(PhoneError.WRONG_LENGTH)

        val prefix = subscriber.take(2)
        val networks = NETWORKS_BY_PREFIX[prefix]
        if (networks == null && !(allowLandline && prefix in LANDLINE_PREFIXES)) {
            return PhoneCheck.Invalid(if (allowLandline) PhoneError.NOT_A_PHONE_PREFIX else PhoneError.NOT_A_MOBILE_PREFIX)
        }
        // "082 000 0000", "083 111 1111": a prefix followed by one repeated digit is a placeholder, not a number.
        if (subscriber.drop(2).toSet().size == 1) return PhoneCheck.Invalid(PhoneError.PLACEHOLDER_DIGITS)

        val national = "0$prefix ${subscriber.substring(2, 5)} ${subscriber.substring(5)}"
        return PhoneCheck.Valid(e164 = "+27$subscriber", national = national, networks = networks ?: emptyList())
    }

    fun isValid(input: String, allowLandline: Boolean = false): Boolean = check(input, allowLandline) is PhoneCheck.Valid

    /** User-facing reason. */
    fun errorMessage(error: PhoneError): String = when (error) {
        PhoneError.EMPTY -> "Enter a phone number"
        PhoneError.WRONG_LENGTH -> "A South African number has 10 digits, e.g. 082 123 4567"
        PhoneError.NOT_SOUTH_AFRICAN -> "Enter a South African number (starting with 0 or +27)"
        PhoneError.NOT_A_MOBILE_PREFIX ->
            "That isn't a Vodacom, MTN, Cell C or Telkom cellphone number: check the first three digits (e.g. 082, 073, 084, 081)"
        PhoneError.NOT_A_PHONE_PREFIX ->
            "That isn't a South African cellphone or landline number: check the first three digits (e.g. 082 or 011)"
        PhoneError.PLACEHOLDER_DIGITS -> "That doesn't look like a real number"
    }
}
