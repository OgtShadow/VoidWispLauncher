package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorExpressionTest {
    private fun result(raw: String): String? = calculate(raw)?.let { formatNumber(it).copy }

    @Test
    fun respectsOperatorPrecedence() {
        assertEquals("8", result("2+2*3"))
        assertEquals("12", result("(2+2)*3"))
        assertEquals("1080", result("1920/16*9"))
        assertEquals("-4", result("-2^2"))
        assertEquals("512", result("2^3^2"))
        assertEquals("0,125", result("2^-3"))
        assertEquals("5", result("2--3"))
    }

    @Test
    fun decimalsAreExactAndAcceptBothSeparators() {
        assertEquals("0,3", result("0,1+0,2"))
        assertEquals("0,3", result("0.1 + 0.2"))
        assertEquals("0,3333333333", result("1/3"))
    }

    @Test
    fun acceptsTypographicOperatorsAndThousands() {
        assertEquals("6", result("2×3"))
        assertEquals("6", result("2x3"))
        assertEquals("4", result("8÷2"))
        assertEquals("1000500", result("1 000 000 + 500"))
    }

    @Test
    fun percentsWorkLikeOnAPhoneCalculator() {
        assertEquals("30", result("15% z 200"))
        assertEquals("30", result("15%*200"))
        assertEquals("220", result("200+10%"))
        assertEquals("180", result("200-10%"))
    }

    @Test
    fun plainNumbersAndUnfinishedInputGiveNothing() {
        listOf("1.5", "2026", "15%", "2+", "+2", "(2+3", "2+3)", "", "=", "1.2.3+1", "2 3", "z 5", "2z3", "gmail", "x", "c++")
            .forEach { assertNull(it, calculate(it)) }
    }

    @Test
    fun undefinedAndHugeResultsGiveNothing() {
        assertNull(calculate("1/0"))
        assertNull(calculate("9^9^9"))
        assertNull(calculate("2^0,5"))
        assertNull(calculate("(".repeat(200) + "1+1"))
    }

    @Test
    fun phoneNumbersAndDatesAreNotCalculated() {
        listOf("600-100-200", "22 123-45-67", "0-700", "24/12/2026", "2026-12-24")
            .forEach { assertNull(it, calculate(it)) }
        assertEquals("-100", result("100-200"))
        assertEquals("7", result("10-3"))
    }

    @Test
    fun equalsSignForcesCalculation() {
        assertEquals("300", result("=600-100-200"))
        assertEquals("4", result("= 2+2"))
    }

    @Test
    fun numbersAreFormattedInPolish() {
        assertEquals("1\u00A0234\u00A0567,5", formatNumber("1234567.50".toBigDecimal()).display)
        assertEquals("-1\u00A0000", formatNumber("-1000".toBigDecimal()).display)
        assertEquals("0", formatNumber("0.000".toBigDecimal()).display)
        assertEquals("12345678901", formatNumber("12345678901".toBigDecimal()).copy)
        assertEquals("1,5E20", formatNumber("1.5E+20".toBigDecimal()).display)
        assertEquals("1E-12", formatNumber("0.000000000001".toBigDecimal()).display)
    }
}
