package com.example.data.security

import android.util.Patterns
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

data class CardValidationResult(
    val isValid: Boolean,
    val brand: String,
    val last4: String,
    val error: String? = null
)

object PrivacySecurity {

    private const val LOCAL_SALT = "traceguard_local_v1:"

    fun sha256Fingerprint(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest((LOCAL_SALT + value.trim().lowercase(Locale.US)).toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.length in 7..15
    }

    fun isValidAddress(address: String): Boolean {
        return address.trim().length >= 8
    }

    fun isValidSsnInput(input: String): Boolean {
        val digits = input.filter { it.isDigit() }
        return digits.length == 4 || digits.length == 9
    }

    fun maskSsn(input: String): Pair<String, String> {
        val digits = input.filter { it.isDigit() }
        val last4 = digits.takeLast(4).padStart(4, '•')
        return "•••-••-$last4" to "SSN-$last4"
    }

    fun validateCard(input: String): CardValidationResult {
        val digits = input.filter { it.isDigit() }
        if (digits.length == 4) {
            return CardValidationResult(
                isValid = true,
                brand = "Card",
                last4 = digits
            )
        }
        if (digits.length !in 13..19) {
            return CardValidationResult(
                isValid = false,
                brand = "Card",
                last4 = "",
                error = "Enter last 4 digits or a full 13–19 digit card number."
            )
        }
        if (!passesLuhn(digits)) {
            return CardValidationResult(
                isValid = false,
                brand = detectCardBrand(digits),
                last4 = digits.takeLast(4),
                error = "Card number failed Luhn check. Double-check or enter last 4 digits."
            )
        }
        return CardValidationResult(
            isValid = true,
            brand = detectCardBrand(digits),
            last4 = digits.takeLast(4)
        )
    }

    fun passesLuhn(digits: String): Boolean {
        if (digits.isEmpty() || !digits.all { it.isDigit() }) return false
        var sum = 0
        var doubleDigit = false
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (doubleDigit) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleDigit = !doubleDigit
        }
        return sum % 10 == 0
    }

    fun detectCardBrand(digits: String): String = when {
        digits.startsWith("4") -> "Visa"
        digits.startsWith("51") || digits.startsWith("52") || digits.startsWith("53") ||
            digits.startsWith("54") || digits.startsWith("55") ||
            digits.take(4).toIntOrNull() in 2221..2720 -> "Mastercard"
        digits.startsWith("34") || digits.startsWith("37") -> "Amex"
        digits.startsWith("6011") || digits.startsWith("65") -> "Discover"
        else -> "Card"
    }

    fun maskEmail(email: String): String {
        val parts = email.trim().split("@")
        if (parts.size != 2) return "••••@••••"
        val user = parts[0]
        val maskedUser = when {
            user.length <= 2 -> "${user.firstOrNull() ?: '•'}••"
            else -> "${user.first()}${"•".repeat(minOf(user.length - 2, 5))}${user.last()}"
        }
        return "$maskedUser@${parts[1]}"
    }

    fun maskPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        val last4 = digits.takeLast(4)
        return "(•••) •••-$last4"
    }

    fun maskAddress(address: String): String {
        val trimmed = address.trim()
        val parts = trimmed.split(" ")
        return if (parts.size >= 3) {
            "•••• ${parts.drop(1).joinToString(" ").take(26)}"
        } else {
            "•••• ${trimmed.takeLast(minOf(trimmed.length, 10))}"
        }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun isValidUrl(raw: String): Boolean {
        val normalized = normalizeUrl(raw)
        return try {
            val uri = URI(normalized)
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host
            (scheme == "http" || scheme == "https") && !host.isNullOrBlank() && host.contains(".")
        } catch (_: Exception) {
            false
        }
    }

    fun extractDomain(raw: String): String {
        val normalized = normalizeUrl(raw)
        return try {
            URI(normalized).host?.removePrefix("www.") ?: normalized
        } catch (_: Exception) {
            normalized
        }
    }

    fun buildExposureSearchUrl(query: String, targetDomain: String? = null): String {
        val rawQuery = if (!targetDomain.isNullOrBlank()) {
            "site:$targetDomain \"$query\""
        } else {
            "\"$query\""
        }
        val encoded = URLEncoder.encode(rawQuery, "UTF-8")
        return "https://duckduckgo.com/?q=$encoded"
    }

    fun generateReferenceCode(brokerName: String): String {
        val prefix = brokerName.filter { it.isLetter() }.take(3).uppercase(Locale.US).ifEmpty { "OPT" }
        val stamp = (System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')
        return "TG-$prefix-$stamp"
    }
}
