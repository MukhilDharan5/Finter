package com.finter.app.domain

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
    val fractionDigits: Int,
)

object CurrencyCatalog {
    val supported: List<CurrencyOption> = listOf(
        CurrencyOption("USD", "$", "US Dollar", 2),
        CurrencyOption("EUR", "€", "Euro", 2),
        CurrencyOption("GBP", "£", "British Pound", 2),
        CurrencyOption("INR", "₹", "Indian Rupee", 2),
        CurrencyOption("JPY", "¥", "Japanese Yen", 0),
        CurrencyOption("CAD", "C$", "Canadian Dollar", 2),
        CurrencyOption("AUD", "A$", "Australian Dollar", 2),
        CurrencyOption("CHF", "CHF", "Swiss Franc", 2),
    )

    fun findByCode(code: String): CurrencyOption {
        return supported.firstOrNull { it.code == code } ?: supported.first()
    }

    fun formatMinorUnits(
        amountMinorUnits: Long,
        currencyCode: String,
        includeSign: Boolean = false,
        isExpense: Boolean = false,
    ): String {
        val option = findByCode(currencyCode)
        val major = CalculatorEngine.fromMinorUnits(amountMinorUnits, option.fractionDigits)
        val formatted = formatBigDecimal(major, option)
        return when {
            !includeSign -> formatted
            isExpense -> "−$formatted"
            else -> "+$formatted"
        }
    }

    fun formatBigDecimal(amount: BigDecimal, option: CurrencyOption): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
            runCatching {
                currency = Currency.getInstance(option.code)
            }
            minimumFractionDigits = option.fractionDigits
            maximumFractionDigits = option.fractionDigits
        }
        return formatter.format(amount)
    }
}
