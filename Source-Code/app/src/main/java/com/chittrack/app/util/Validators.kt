package com.chittrack.app.util

import java.text.SimpleDateFormat
import java.util.Locale

object Validators {

    fun isValidDate(value: String): Boolean {
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(value.trim())) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fmt.isLenient = false
            fmt.parse(value.trim()) != null
        } catch (_: Exception) {
            false
        }
    }

    fun isValidMonthKey(value: String): Boolean {
        if (!Regex("""^\d{4}-\d{2}$""").matches(value.trim())) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
            fmt.isLenient = false
            fmt.parse(value.trim()) != null
        } catch (_: Exception) {
            false
        }
    }

    fun normalizePhoneDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
    }

    fun isValidMobile(raw: String): Boolean {
        val digits = normalizePhoneDigits(raw)
        return digits.length in 10..15
    }

    fun formatWhatsAppNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 11 && digits.startsWith("0") -> "91${digits.substring(1)}"
            else -> digits
        }
    }

    fun parsePositiveDouble(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "")
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value > 0.0) value else null
    }

    fun parseNonNegativeDouble(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "")
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value >= 0.0) value else null
    }

    fun parsePositiveInt(raw: String): Int? {
        val value = raw.trim().toIntOrNull() ?: return null
        return if (value > 0) value else null
    }
}
