package com.example.core.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val indonesiaLocale = Locale("in", "ID")
    private val numberFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(indonesiaLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

    fun formatIdr(amount: Long, showSign: Boolean = false): String {
        val formatted = numberFormat.format(abs(amount))
        return when {
            amount < 0L -> "-Rp$formatted"
            showSign && amount > 0L -> "+Rp$formatted"
            else -> "Rp$formatted"
        }
    }

    fun formatCompactIdr(amount: Long): String {
        val absAmount = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absAmount >= 1_000_000_000L -> "${sign}Rp${String.format(indonesiaLocale, "%.1fM", absAmount / 1_000_000_000.0)}"
            absAmount >= 1_000_000L -> {
                val valJt = absAmount / 1_000_000.0
                if (valJt == valJt.toLong().toDouble()) {
                    "${sign}Rp${valJt.toLong()}jt"
                } else {
                    "${sign}Rp${String.format(indonesiaLocale, "%.1fjt", valJt)}"
                }
            }
            absAmount >= 1_000L -> "${sign}Rp${absAmount / 1_000L}rb"
            else -> "${sign}Rp$absAmount"
        }
    }

    fun parseRupiahInput(raw: String): Long? {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return digits.toLongOrNull()
    }

    fun formatThousandsInput(digitsOnly: String): String {
        val cleaned = digitsOnly.filter { it.isDigit() }.trimStart('0')
        if (cleaned.isEmpty()) return if (digitsOnly.contains('0')) "0" else ""
        val parsed = cleaned.toLongOrNull() ?: return ""
        return numberFormat.format(parsed)
    }
}
