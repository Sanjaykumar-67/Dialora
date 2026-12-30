package com.example.telecom

import android.net.Uri
import android.telephony.PhoneNumberUtils
import java.util.Locale

object PhoneNumberFormatter {

    private const val MAX_DIAL_LENGTH = 40
    private val ALLOWED_CHARS = setOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '#', '+', ',', ';')

    fun sanitizeDialableInput(raw: String): String {
        val trimmed = raw.trim()
        val builder = StringBuilder(trimmed.length.coerceAtMost(MAX_DIAL_LENGTH))
        for (ch in trimmed) {
            if (ch in ALLOWED_CHARS) {
                if (ch == '+' && builder.isNotEmpty()) continue
                builder.append(ch)
                if (builder.length >= MAX_DIAL_LENGTH) break
            }
        }
        return builder.toString()
    }

    fun extractFromDialUri(uri: Uri?): String {
        if (uri == null) return ""
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "tel") return ""
        return sanitizeDialableInput(uri.schemeSpecificPart.orEmpty())
    }

    fun isUssdOrMmiCode(number: String): Boolean {
        if (number.isEmpty()) return false
        return (number.startsWith("*") || number.startsWith("#")) && number.endsWith("#")
    }

    fun formatForDisplay(raw: String, countryIso: String): String {
        if (raw.isEmpty()) return ""
        if (raw.contains('*') || raw.contains('#') || raw.contains(',') || raw.contains(';')) {
            return raw
        }
        val effectiveCountry = countryIso.ifBlank { "IN" }.uppercase(Locale.US)
        return try {
            val formatted = PhoneNumberUtils.formatNumber(raw, effectiveCountry)
            if (!formatted.isNullOrBlank()) formatted else raw
        } catch (_: Throwable) {
            raw
        }
    }

    fun toTelUri(number: String): Uri {
        val encoded = Uri.encode(number, "+*#,;")
        return Uri.parse("tel:$encoded")
    }
}
