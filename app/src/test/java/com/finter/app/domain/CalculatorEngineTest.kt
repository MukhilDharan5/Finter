package com.finter.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculatorEngineTest {

    @Test
    fun `basic arithmetic respects operator precedence`() {
        val result = CalculatorEngine.evaluate("12+3×4")
        assertTrue(result is EvaluationResult.Success)
        assertEquals(0, BigDecimal("24").compareTo((result as EvaluationResult.Success).value))
    }

    @Test
    fun `additive percentage computes tip or tax on base amount`() {
        val addTip = CalculatorEngine.evaluate("200+15%")
        assertTrue(addTip is EvaluationResult.Success)
        assertEquals(0, BigDecimal("230").compareTo((addTip as EvaluationResult.Success).value))

        val discount = CalculatorEngine.evaluate("200−10%")
        assertTrue(discount is EvaluationResult.Success)
        assertEquals(0, BigDecimal("180").compareTo((discount as EvaluationResult.Success).value))
    }

    @Test
    fun `multiplicative percentage scales directly by hundredths`() {
        val result = CalculatorEngine.evaluate("200×15%")
        assertTrue(result is EvaluationResult.Success)
        assertEquals(0, BigDecimal("30").compareTo((result as EvaluationResult.Success).value))
    }

    @Test
    fun `division by zero returns graceful error`() {
        val result = CalculatorEngine.evaluate("42÷0")
        assertTrue(result is EvaluationResult.Error)
    }

    @Test
    fun `trailing operator is ignored safely on evaluation`() {
        val result = CalculatorEngine.evaluate("19.50+")
        assertTrue(result is EvaluationResult.Success)
        assertEquals(0, BigDecimal("19.50").compareTo((result as EvaluationResult.Success).value))
    }

    @Test
    fun `input helpers prevent duplicate decimals and leading zeros`() {
        var expr = "0"
        expr = CalculatorEngine.appendDigit(expr, '5')
        assertEquals("5", expr)

        expr = CalculatorEngine.appendDecimal(expr)
        expr = CalculatorEngine.appendDigit(expr, '2')
        expr = CalculatorEngine.appendDecimal(expr) // duplicate decimal ignored
        assertEquals("5.2", expr)

        expr = CalculatorEngine.appendOperator(expr, CalcOperator.ADD)
        expr = CalculatorEngine.appendOperator(expr, CalcOperator.MULTIPLY) // replaces +
        assertEquals("5.2×", expr)

        expr = CalculatorEngine.appendDecimal(expr)
        assertEquals("5.2×0.", expr)
    }

    @Test
    fun `minor unit conversion handles two-decimal and zero-decimal currencies`() {
        assertEquals(1999L, CalculatorEngine.toMinorUnits(BigDecimal("19.994"), 2))
        assertEquals(2000L, CalculatorEngine.toMinorUnits(BigDecimal("19.995"), 2))
        assertEquals(1500L, CalculatorEngine.toMinorUnits(BigDecimal("1500"), 0))
    }

    @Test
    fun `hasOperators distinguishes plain numbers from expressions`() {
        assertFalse(CalculatorEngine.hasOperators("42.50"))
        assertFalse(CalculatorEngine.hasOperators("-10"))
        assertTrue(CalculatorEngine.hasOperators("42.50+3"))
        assertTrue(CalculatorEngine.hasOperators("50%"))
    }

    @Test
    fun `calculator mode supports negative results and high-precision division`() {
        val negative = CalculatorEngine.evaluate("10−25")
        assertTrue(negative is EvaluationResult.Success)
        assertEquals("-15", CalculatorEngine.formatForDisplay((negative as EvaluationResult.Success).value, 8))

        val division = CalculatorEngine.evaluate("1÷8")
        assertTrue(division is EvaluationResult.Success)
        assertEquals("0.125", CalculatorEngine.formatForDisplay((division as EvaluationResult.Success).value, 8))

        assertEquals("0", CalculatorEngine.backspace("-5"))
        assertEquals("0", CalculatorEngine.backspace("−"))
    }
}
