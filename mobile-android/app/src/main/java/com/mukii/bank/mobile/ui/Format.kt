package com.mukii.bank.mobile.ui

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Currency
import java.util.Locale

/** Formats the API's exact decimal strings ("5309.01") as money, using BigDecimal end to end and never Double. */
object Money {

    fun format(amount: String, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val value = amount.toBigDecimalOrNull() ?: return amount
        return format(value, currencyCode, locale)
    }

    /** "+$1,000.00" or "-$12.50". The sign is written out, so the direction doesn't depend on color alone. */
    fun formatSigned(amount: String, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val value = amount.toBigDecimalOrNull() ?: return amount
        val sign = if (value.signum() < 0) "-" else "+"
        return sign + format(value.abs(), currencyCode, locale)
    }

    private fun format(value: BigDecimal, currencyCode: String, locale: Locale): String {
        val currency = runCatching { Currency.getInstance(currencyCode) }.getOrNull()
        if (currency == null) {
            // Unknown currency code: show the number and the code rather than guess a symbol.
            val number = NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            return "${number.format(value)} $currencyCode"
        }
        val format = NumberFormat.getCurrencyInstance(locale)
        format.currency = currency
        return format.format(value)
    }
}

/** Display text for the API's enum values and timestamps. */
object Labels {

    fun accountType(type: String): String = when (type) {
        "CHECKING" -> "Checking"
        "SAVINGS" -> "Savings"
        "CREDIT_CARD" -> "Credit card"
        else -> words(type)
    }

    fun status(status: String): String = words(status)

    /** "Nov 2, 2026" in the phone's time zone. Falls back to the raw text if the server sends something unexpected. */
    fun date(isoDateTime: String, locale: Locale = Locale.getDefault(), zone: ZoneId = ZoneId.systemDefault()): String =
        try {
            OffsetDateTime.parse(isoDateTime)
                .atZoneSameInstant(zone)
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))
        } catch (e: DateTimeParseException) {
            isoDateTime
        }

    private fun words(value: String): String =
        value.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar { it.titlecase(Locale.ROOT) }
}
