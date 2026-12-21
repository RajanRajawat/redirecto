package com.redirecto.app

/**
 * Phone number normalization for WhatsApp chat links.
 *
 * Converts numbers to digits-only international format (no `+` prefix), as
 * expected by `https://api.whatsapp.com/send?phone=<digits>`:
 * - Strips spaces, dashes, parentheses, dots, and Unicode formatting marks.
 * - Returns null for private, unknown, blocked, short, or non-dialable inputs.
 * - Preserves international numbers starting with `+` or `00` (other countries intact).
 * - Leaves numbers that already start with `91` + 10 digits intact.
 * - Strips a leading trunk `0` and prefixes `91` for local 10-digit numbers.
 */
object PhoneFormatter {
    private val bidiAndInvisible = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")
    private val separators = Regex("[\\s\\-\\u2010-\\u2015()./]")
    private val digitsOnly = Regex("^[0-9]+$")
    private val leadingZeros = Regex("^0+")

    private val nonDialableTokens = setOf(
        "private",
        "privatenumber",
        "unknown",
        "unknownnumber",
        "blocked",
        "restricted",
        "withheld",
        "anonymous",
        "payphone",
        "unavailable",
        "null",
        "-1",
        "-2",
        "-3",
        "-4",
    )

    /**
     * Normalizes [rawNumber] into digits-only international format (`7..15` digits),
     * or returns null if the number cannot be messaged on WhatsApp.
     */
    fun normalizeForWhatsApp(rawNumber: String?): String? {
        if (rawNumber == null) return null

        val cleaned = rawNumber.replace(bidiAndInvisible, "").trim()
        if (cleaned.isEmpty()) return null

        val compactLower = cleaned.lowercase().replace(separators, "")
        if (compactLower.isEmpty() || compactLower in nonDialableTokens) {
            return null
        }

        // Reject USSD/service codes.
        if (cleaned.contains('*') || cleaned.contains('#')) return null

        val hasPlusPrefix = cleaned.startsWith('+')
        val stripped = (if (hasPlusPrefix) cleaned.substring(1) else cleaned)
            .replace(separators, "")

        if (!digitsOnly.matches(stripped)) return null

        val normalized = when {
            hasPlusPrefix -> {
                // Explicit international number: keep country code intact.
                // Handle rare "+91 09876543210" trunk-zero formatting cleanly.
                if (stripped.startsWith("910") && stripped.length == 13) {
                    "91${stripped.substring(3)}"
                } else {
                    stripped
                }
            }

            stripped.startsWith("00") -> {
                // International dialing prefix "00": strip "00" and keep country code intact.
                val international = stripped.substring(2)
                if (international.isEmpty()) return null
                if (international.startsWith("910") && international.length == 13) {
                    "91${international.substring(3)}"
                } else {
                    international
                }
            }

            stripped.startsWith("91") && stripped.length == 12 -> {
                // Already contains India's country code.
                stripped
            }

            stripped.startsWith("910") && stripped.length == 13 -> {
                // India country code followed by a redundant trunk zero.
                "91${stripped.substring(3)}"
            }

            stripped.startsWith("0") -> {
                // Local number with leading trunk zero (e.g. 098765 43210, 022-2654-3210).
                val withoutZero = stripped.replaceFirst(leadingZeros, "")
                if (withoutZero.isEmpty()) return null
                if (withoutZero.length == 10) "91$withoutZero" else withoutZero
            }

            stripped.length == 10 -> {
                // Local 10-digit number: assume India (+91).
                "91$stripped"
            }

            else -> {
                // Leave other lengths (e.g. 11–15 digit international numbers without "+") intact.
                stripped
            }
        }

        if (normalized.length !in 7..15) return null
        if (normalized.startsWith('0')) return null

        return normalized
    }

    fun fallbackLabelForNumber(rawNumber: String): String {
        val lower = rawNumber.trim().lowercase()
        return when {
            lower == "-2" || lower.contains("private") || lower.contains("restricted") ->
                "Private number"
            lower == "-3" || lower.contains("payphone") ->
                "Payphone"
            lower.isEmpty() || lower == "-1" || lower.contains("unknown") ->
                "Unknown number"
            else -> rawNumber
        }
    }
}
