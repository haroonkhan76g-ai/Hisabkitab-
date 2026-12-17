package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.CurrencyOption
import java.text.NumberFormat
import java.util.Locale

sealed interface AmountParseResult {
    data class Valid(val minorUnits: Long) : AmountParseResult
    data class Invalid(val message: String) : AmountParseResult
}

sealed interface RupeeParseResult {
    data class Valid(val rupees: Long) : RupeeParseResult
    data class Invalid(val message: String) : RupeeParseResult
}

object CurrencyFormatter {
    const val MAX_RUPEES = 9_999_999_999L

    fun formatRupees(
        amountRupees: Long,
        currencyOption: CurrencyOption = CurrencyOption.PKR
    ): String {
        val isNegative = amountRupees < 0L
        val absRupees = kotlin.math.abs(amountRupees)
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        val prefix = if (isNegative) "-${currencyOption.symbol}" else currencyOption.symbol
        return "$prefix ${formatter.format(absRupees)}"
    }

    fun formatSignedRupees(
        amountRupees: Long,
        isIncome: Boolean,
        currencyOption: CurrencyOption = CurrencyOption.PKR
    ): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        val sign = if (isIncome) "+" else "-"
        return "$sign${currencyOption.symbol} ${formatter.format(kotlin.math.abs(amountRupees))}"
    }

    fun formatMinorUnits(
        amountMinor: Long,
        currencyOption: CurrencyOption = CurrencyOption.PKR
    ): String = formatRupees(amountMinor / 100L, currencyOption)

    fun formatMinorUnitsForInput(amountMinor: Long): String =
        (amountMinor / 100L).toString()

    fun parseMajorToMinorUnits(rawInput: String): AmountParseResult {
        val trimmed = rawInput.trim().replace(",", "")
        if (trimmed.isEmpty()) {
            return AmountParseResult.Invalid("Enter an opening balance (0 for an empty wallet).")
        }
        if (trimmed.startsWith("-")) {
            return AmountParseResult.Invalid("Opening balance cannot be negative.")
        }
        if (!Regex("^\\d+$").matches(trimmed)) {
            return AmountParseResult.Invalid("Enter whole rupees only (no decimals or paisa).")
        }
        return try {
            val rupees = trimmed.toLong()
            if (rupees > MAX_RUPEES) {
                return AmountParseResult.Invalid("Amount exceeds supported ledger limit.")
            }
            AmountParseResult.Valid(rupees * 100L)
        } catch (_: Exception) {
            AmountParseResult.Invalid("Enter a valid whole-rupee amount.")
        }
    }

    fun parseWholeRupees(
        rawInput: String,
        requirePositive: Boolean = true
    ): RupeeParseResult {
        val trimmed = rawInput.trim().replace(",", "")
        if (trimmed.isEmpty()) {
            return RupeeParseResult.Invalid("Enter an amount in whole rupees.")
        }
        if (trimmed.startsWith("-")) {
            return RupeeParseResult.Invalid("Amount cannot be negative.")
        }
        if (!Regex("^\\d+$").matches(trimmed)) {
            return RupeeParseResult.Invalid("Enter whole rupees only (no decimals or paisa).")
        }
        return try {
            val rupees = trimmed.toLong()
            if (requirePositive && rupees <= 0L) {
                return RupeeParseResult.Invalid("Amount must be greater than zero.")
            }
            if (rupees > MAX_RUPEES) {
                return RupeeParseResult.Invalid("Amount exceeds supported ledger limit.")
            }
            RupeeParseResult.Valid(rupees)
        } catch (_: Exception) {
            RupeeParseResult.Invalid("Enter a valid whole-rupee amount.")
        }
    }
}
