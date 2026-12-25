package com.ogtshadow.voidwisplauncher.search

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Odpowiedź do pokazania i jej zapis do schowka (bez odstępów w tysiącach). */
data class FormattedNumber(val display: String, val copy: String)

private const val SIGNIFICANT_DIGITS = 10

/** Przeliczenia jednostek nie potrzebują więcej cyfr, a krótszą liczbę łatwiej przeczytać. */
const val CONVERSION_SIGNIFICANT_DIGITS = 6

/** Od tej wielkości zapis wykładniczy — dłuższe liczby i tak nie zmieszczą się w wierszu. */
private val scientificFrom = BigDecimal.TEN.pow(15)
private val scientificBelow = BigDecimal.ONE.movePointLeft(9)

/** Odstęp nierozdzielający, żeby liczba nie łamała się w połowie. */
private const val GROUP_SEPARATOR = '\u00A0'

/**
 * Polski zapis liczby: przecinek dziesiętny, odstępy w tysiącach. Zostaje [significantDigits]
 * cyfr znaczących, ale część całkowita nigdy nie jest zaokrąglana.
 */
fun formatNumber(value: BigDecimal, significantDigits: Int = SIGNIFICANT_DIGITS): FormattedNumber {
    val magnitude = value.abs()
    if (magnitude.signum() != 0 && (magnitude >= scientificFrom || magnitude < scientificBelow)) {
        val rounded = value.round(MathContext(significantDigits, RoundingMode.HALF_UP)).stripTrailingZeros()
        val exponent = rounded.precision() - rounded.scale() - 1
        val mantissa = rounded.movePointLeft(exponent).stripTrailingZeros().toPlainString().replace('.', ',')
        return FormattedNumber(display = "${mantissa}E$exponent", copy = "${mantissa}E$exponent")
    }
    val integerDigits = (value.precision() - value.scale()).coerceAtLeast(0)
    val plain = value
        .round(MathContext(maxOf(significantDigits, integerDigits), RoundingMode.HALF_UP))
        .let { if (it.signum() == 0) BigDecimal.ZERO else it.stripTrailingZeros() }
        .toPlainString()
        .replace('.', ',')
    val sign = if (plain.startsWith('-')) "-" else ""
    val integerPart = plain.removePrefix("-").substringBefore(',')
    val fraction = plain.substringAfter(',', missingDelimiterValue = "")
    val grouped = integerPart.reversed().chunked(3).joinToString(GROUP_SEPARATOR.toString()).reversed()
    val display = sign + grouped + if (fraction.isEmpty()) "" else ",$fraction"
    return FormattedNumber(display = display, copy = plain)
}
