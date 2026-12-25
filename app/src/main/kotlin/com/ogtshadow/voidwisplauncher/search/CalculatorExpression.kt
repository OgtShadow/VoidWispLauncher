package com.ogtshadow.voidwisplauncher.search

import java.math.BigDecimal
import java.math.MathContext

/** Dłuższy tekst to na pewno nie działanie; granica chroni też przed głębokim zagnieżdżeniem. */
private const val MAX_EXPRESSION_LENGTH = 100

/** Większe potęgi nie mieszczą się w wyniku, a potrafią zająć wyszukiwanie na długo. */
private const val MAX_EXPONENT = 100

/** Tyle cyfr ma już numer telefonu, a nie odejmowanie (patrz [looksLikePhoneNumber]). */
private const val MIN_PHONE_LIKE_DIGITS = 7

private val calculatorContext = MathContext(34)
private val hundred = BigDecimal(100)
private val phoneLikePattern = Regex("""[0-9 ()\-]+""")
private val slashDatePattern = Regex("""\d{1,2}/\d{1,2}/\d{2,4}""")

/**
 * Wynik działania albo `null`, gdy tekst nie jest kompletnym działaniem (`O1`–`O3`).
 *
 * `=` na początku wymusza kalkulator: bez niego odejmowanie wyglądające jak numer telefonu
 * i dzielenie wyglądające jak data nie są liczone (`O8`).
 */
fun calculate(raw: String): BigDecimal? {
    val trimmed = raw.trim()
    val forced = trimmed.startsWith('=')
    val expression = trimmed.removePrefix("=").trim()
    if (expression.isEmpty() || expression.length > MAX_EXPRESSION_LENGTH) return null
    if (!forced && (looksLikePhoneNumber(expression) || slashDatePattern.matches(expression))) return null
    return try {
        val tokens = tokenize(expression) ?: return null
        ExpressionParser(tokens).parse()
    } catch (_: ArithmeticException) {
        // Dzielenie przez zero albo wynik poza zakresem — nie ma czego pokazać.
        null
    }
}

/** `600-100-200`, `22-123-45-67`: same cyfry i myślniki, długie albo zaczynające się od zera. */
private fun looksLikePhoneNumber(expression: String): Boolean =
    phoneLikePattern.matches(expression) &&
        (expression.startsWith('0') || expression.count(Char::isDigit) >= MIN_PHONE_LIKE_DIGITS)

private sealed interface Token {
    data class Number(val value: BigDecimal) : Token
    data class Symbol(val char: Char) : Token
}

/** `null`, gdy w tekście jest cokolwiek, czego kalkulator nie zna. */
private fun tokenize(text: String): List<Token>? {
    val tokens = mutableListOf<Token>()
    var index = 0
    while (index < text.length) {
        val char = text[index]
        when {
            char.isWhitespace() -> index++
            char in '0'..'9' || char == '.' || char == ',' -> {
                val end = numberEnd(text, index)
                val number = text.substring(index, end)
                    .filterNot(Char::isWhitespace)
                    .replace(',', '.')
                    .toBigDecimalOrNull() ?: return null
                tokens += Token.Number(number)
                index = end
            }
            else -> {
                val symbol = when (char) {
                    '+', '-', '*', '/', '^', '(', ')', '%' -> char
                    '−', '–' -> '-'
                    '×', '·', 'x', 'X' -> '*'
                    '÷' -> '/'
                    // „15% z 200": „z" po procencie to mnożenie.
                    'z', 'Z' -> if (tokens.lastOrNull() == Token.Symbol('%')) '*' else return null
                    else -> return null
                }
                tokens += Token.Symbol(symbol)
                index++
            }
        }
    }
    return tokens
}

/** Koniec liczby; odstęp należy do niej tylko jako separator tysięcy (`1 000 000`). */
private fun numberEnd(text: String, start: Int): Int {
    var end = start
    while (end < text.length) {
        val char = text[end]
        val continues = char in '0'..'9' || char == '.' || char == ',' ||
            (char.isWhitespace() && end - start in 1..MAX_GROUPED_PREFIX && isThousandsGroup(text, end + 1))
        if (!continues) break
        end++
    }
    return end
}

private const val MAX_GROUPED_PREFIX = 24

private fun isThousandsGroup(text: String, start: Int): Boolean =
    start + 3 <= text.length &&
        (start until start + 3).all { text[it] in '0'..'9' } &&
        text.getOrNull(start + 3)?.isDigit() != true

/** Zejście rekurencyjne: suma → iloczyn → znak → potęga → procent → liczba albo nawias. */
private class ExpressionParser(private val tokens: List<Token>) {
    private var position = 0
    private var operations = 0

    /** Wartość z informacją, czy to „gołe" procenty: `200 + 10%` liczy się od 200. */
    private class Operand(val value: BigDecimal, val isPercent: Boolean = false)

    fun parse(): BigDecimal? {
        val result = sum() ?: return null
        // Sama liczba albo sam procent to jeszcze nie działanie.
        if (position != tokens.size || operations == 0) return null
        return result.value
    }

    private fun accept(char: Char): Boolean {
        if (tokens.getOrNull(position) != Token.Symbol(char)) return false
        position++
        return true
    }

    private fun sum(): Operand? {
        var left = product() ?: return null
        while (true) {
            val sign = when {
                accept('+') -> BigDecimal.ONE
                accept('-') -> BigDecimal.ONE.negate()
                else -> return left
            }
            val right = product() ?: return null
            val change = if (right.isPercent) {
                left.value.multiply(right.value, calculatorContext)
            } else {
                right.value
            }
            left = Operand(left.value.add(change.multiply(sign), calculatorContext))
            operations++
        }
    }

    private fun product(): Operand? {
        var left = signed() ?: return null
        while (true) {
            left = when {
                accept('*') -> {
                    val right = signed() ?: return null
                    Operand(left.value.multiply(right.value, calculatorContext))
                }
                accept('/') -> {
                    val right = signed() ?: return null
                    Operand(left.value.divide(right.value, calculatorContext))
                }
                else -> return left
            }
            operations++
        }
    }

    private fun signed(): Operand? {
        if (!accept('-')) return power()
        val operand = signed() ?: return null
        return Operand(operand.value.negate(), operand.isPercent)
    }

    private fun power(): Operand? {
        val base = percent() ?: return null
        if (!accept('^')) return base
        val exponent = signed()?.value?.stripTrailingZeros() ?: return null
        if (exponent.scale() > 0 || exponent.abs() > BigDecimal(MAX_EXPONENT)) return null
        operations++
        return Operand(base.value.pow(exponent.intValueExact(), calculatorContext))
    }

    private fun percent(): Operand? {
        val value = primary() ?: return null
        if (!accept('%')) return Operand(value)
        return Operand(value.divide(hundred, calculatorContext), isPercent = true)
    }

    private fun primary(): BigDecimal? {
        val token = tokens.getOrNull(position) ?: return null
        if (token is Token.Number) {
            position++
            return token.value
        }
        if (!accept('(')) return null
        val inner = sum() ?: return null
        return if (accept(')')) inner.value else null
    }
}
