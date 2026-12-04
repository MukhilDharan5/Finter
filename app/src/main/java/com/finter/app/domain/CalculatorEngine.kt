package com.finter.app.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class CalcOperator(val symbol: Char) {
    ADD('+'),
    SUBTRACT('−'),
    MULTIPLY('×'),
    DIVIDE('÷'),
    ;

    companion object {
        fun fromChar(ch: Char): CalcOperator? = when (ch) {
            '+' -> ADD
            '−', '-' -> SUBTRACT
            '×', '*' -> MULTIPLY
            '÷', '/' -> DIVIDE
            else -> null
        }
    }
}

sealed interface EvaluationResult {
    data class Success(val value: BigDecimal) : EvaluationResult
    data class Error(val message: String) : EvaluationResult
}

/**
 * Pure BigDecimal financial expression engine supporting arithmetic (+, −, ×, ÷),
 * tip/tax-aware percentages (e.g. `100 + 15% = 115`, `200 × 15% = 30`),
 * and exact minor-unit conversion without IEEE-754 rounding drift.
 */
object CalculatorEngine {

    private val mathContext = MathContext(16, RoundingMode.HALF_UP)
    private val oneHundred = BigDecimal(100)
    private const val MAX_EXPRESSION_LENGTH = 48

    fun appendDigit(expression: String, digit: Char): String {
        if (digit !in '0'..'9') return expression
        if (expression.length >= MAX_EXPRESSION_LENGTH) return expression

        val trimmed = normalizeInitial(expression)
        if (trimmed.isEmpty()) return digit.toString()

        val lastChar = trimmed.last()
        if (lastChar == '%') return trimmed

        val currentNumber = currentNumberToken(trimmed)
        if (currentNumber == "0") {
            return trimmed.dropLast(1) + digit
        }
        return trimmed + digit
    }

    fun appendDoubleZero(expression: String): String {
        if (expression.length + 2 > MAX_EXPRESSION_LENGTH) return expression
        val trimmed = normalizeInitial(expression)
        if (trimmed.isEmpty() || trimmed == "0") return "0"

        val lastChar = trimmed.last()
        if (lastChar == '%' || CalcOperator.fromChar(lastChar) != null) {
            return trimmed
        }
        val currentNumber = currentNumberToken(trimmed)
        if (currentNumber == "0") return trimmed
        return trimmed + "00"
    }

    fun appendDecimal(expression: String): String {
        if (expression.length >= MAX_EXPRESSION_LENGTH) return expression
        val trimmed = normalizeInitial(expression)
        if (trimmed.isEmpty()) return "0."

        val lastChar = trimmed.last()
        if (lastChar == '%') return trimmed
        if (CalcOperator.fromChar(lastChar) != null) {
            return trimmed + "0."
        }
        val currentNumber = currentNumberToken(trimmed)
        if (currentNumber.contains('.')) return trimmed
        return trimmed + "."
    }

    fun appendOperator(expression: String, operator: CalcOperator): String {
        if (expression.length >= MAX_EXPRESSION_LENGTH) return expression
        val trimmed = normalizeInitial(expression)

        val lastChar = trimmed.last()
        if (CalcOperator.fromChar(lastChar) != null) {
            return trimmed.dropLast(1) + operator.symbol
        }
        if (lastChar == '.') {
            return trimmed.dropLast(1) + operator.symbol
        }
        return trimmed + operator.symbol
    }

    fun appendPercent(expression: String): String {
        if (expression.length >= MAX_EXPRESSION_LENGTH) return expression
        val trimmed = normalizeInitial(expression)
        if (trimmed.isEmpty()) return "0"

        val lastChar = trimmed.last()
        if (lastChar == '%' || CalcOperator.fromChar(lastChar) != null) return trimmed
        if (lastChar == '.') return trimmed.dropLast(1) + "%"
        return trimmed + "%"
    }

    fun backspace(expression: String): String {
        if (expression.isEmpty() || expression == "0") return "0"
        val updated = expression.dropLast(1)
        return if (updated.isEmpty() || updated == "-" || updated == "−") "0" else updated
    }

    fun hasOperators(expression: String): Boolean {
        val start = if (expression.startsWith('-') || expression.startsWith('−')) 1 else 0
        for (i in start until expression.length) {
            val ch = expression[i]
            if (CalcOperator.fromChar(ch) != null || ch == '%') return true
        }
        return false
    }

    fun formatForDisplay(value: BigDecimal, maxFractionDigits: Int = 2): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val scaled = value.setScale(maxFractionDigits, RoundingMode.HALF_UP).stripTrailingZeros()
        if (scaled.compareTo(BigDecimal.ZERO) == 0) return "0"
        val plain = scaled.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    fun toMinorUnits(value: BigDecimal, fractionDigits: Int): Long {
        val scaled = value.movePointRight(fractionDigits).setScale(0, RoundingMode.HALF_UP)
        return scaled.longValueExact()
    }

    fun fromMinorUnits(minorUnits: Long, fractionDigits: Int): BigDecimal {
        return BigDecimal.valueOf(minorUnits).movePointLeft(fractionDigits)
    }

    fun evaluate(expression: String): EvaluationResult {
        val cleaned = sanitizeForEvaluation(expression)
        if (cleaned.isEmpty()) return EvaluationResult.Success(BigDecimal.ZERO)

        val tokens = tokenize(cleaned)
            ?: return EvaluationResult.Error("Invalid expression")

        if (tokens.isEmpty()) return EvaluationResult.Success(BigDecimal.ZERO)

        return try {
            val value = evaluateTokens(tokens)
            EvaluationResult.Success(value)
        } catch (_: ArithmeticException) {
            EvaluationResult.Error("Cannot divide by zero")
        } catch (_: NumberFormatException) {
            EvaluationResult.Error("Invalid number")
        }
    }

    private fun normalizeInitial(expression: String): String {
        val trimmed = expression.trim()
        return if (trimmed.isEmpty()) "0" else trimmed
    }

    private fun sanitizeForEvaluation(expression: String): String {
        var s = expression.replace(" ", "").trim()
        while (s.isNotEmpty() && (CalcOperator.fromChar(s.last()) != null || s.last() == '.')) {
            s = s.dropLast(1)
        }
        return s
    }

    private fun currentNumberToken(expression: String): String {
        var idx = expression.length - 1
        while (idx >= 0) {
            val ch = expression[idx]
            if (CalcOperator.fromChar(ch) != null) {
                if (idx == 0 && (ch == '-' || ch == '−')) {
                    idx--
                    continue
                }
                break
            }
            idx--
        }
        return expression.substring(idx + 1)
    }

    private sealed interface Token {
        data class Number(val value: BigDecimal, val isPercent: Boolean) : Token
        data class Op(val operator: CalcOperator) : Token
    }

    private fun tokenize(expression: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            val op = CalcOperator.fromChar(ch)
            val isUnaryMinus = (ch == '-' || ch == '−') &&
                (tokens.isEmpty() || tokens.last() is Token.Op)

            if (op != null && !isUnaryMinus) {
                tokens += Token.Op(op)
                i++
                continue
            }

            val start = i
            if (isUnaryMinus) {
                i++
            }
            var hasDigit = false
            var hasDot = false
            while (i < expression.length) {
                val c = expression[i]
                when {
                    c in '0'..'9' -> {
                        hasDigit = true
                        i++
                    }
                    c == '.' && !hasDot -> {
                        hasDot = true
                        i++
                    }
                    else -> break
                }
            }
            if (!hasDigit) return null

            var isPercent = false
            if (i < expression.length && expression[i] == '%') {
                isPercent = true
                i++
            }

            val numString = expression.substring(start, i)
                .removeSuffix("%")
                .replace('−', '-')
            val number = BigDecimal(numString)
            tokens += Token.Number(number, isPercent)
        }
        return tokens
    }

    private fun evaluateTokens(tokens: List<Token>): BigDecimal {
        if (tokens.size == 1) {
            val first = tokens[0] as Token.Number
            return if (first.isPercent) {
                first.value.divide(oneHundred, mathContext)
            } else {
                first.value
            }
        }

        // First pass: resolve × and ÷ left-to-right (where % means value / 100).
        val additiveTerms = mutableListOf<Token>()
        var idx = 0
        while (idx < tokens.size) {
            val current = tokens[idx]
            if (current is Token.Op && (current.operator == CalcOperator.MULTIPLY || current.operator == CalcOperator.DIVIDE)) {
                val left = (additiveTerms.removeAt(additiveTerms.lastIndex) as Token.Number)
                val right = tokens[idx + 1] as Token.Number

                val leftVal = if (left.isPercent) left.value.divide(oneHundred, mathContext) else left.value
                val rightVal = if (right.isPercent) right.value.divide(oneHundred, mathContext) else right.value

                val combined = when (current.operator) {
                    CalcOperator.MULTIPLY -> leftVal.multiply(rightVal, mathContext)
                    CalcOperator.DIVIDE -> {
                        if (rightVal.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        leftVal.divide(rightVal, mathContext)
                    }
                    else -> error("Unexpected operator")
                }
                additiveTerms += Token.Number(combined, isPercent = false)
                idx += 2
            } else {
                additiveTerms += current
                idx++
            }
        }

        // Second pass: resolve + and − left-to-right (where `base + 15%` = `base + (base * 0.15)`).
        val firstToken = additiveTerms[0] as Token.Number
        var accumulator = if (firstToken.isPercent) {
            firstToken.value.divide(oneHundred, mathContext)
        } else {
            firstToken.value
        }

        var j = 1
        while (j < additiveTerms.size) {
            val opToken = additiveTerms[j] as Token.Op
            val rightToken = additiveTerms[j + 1] as Token.Number
            val rightValue = if (rightToken.isPercent) {
                accumulator.multiply(rightToken.value, mathContext).divide(oneHundred, mathContext)
            } else {
                rightToken.value
            }

            accumulator = when (opToken.operator) {
                CalcOperator.ADD -> accumulator.add(rightValue, mathContext)
                CalcOperator.SUBTRACT -> accumulator.subtract(rightValue, mathContext)
                else -> error("Unexpected operator")
            }
            j += 2
        }

        return accumulator
    }
}
