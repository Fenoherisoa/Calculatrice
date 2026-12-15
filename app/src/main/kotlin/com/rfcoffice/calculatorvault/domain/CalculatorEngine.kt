package com.rfcoffice.calculatorvault.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Deterministic arithmetic expression evaluator for the disguised calculator UI.
 */
object CalculatorEngine {

    private val mc = MathContext(12, RoundingMode.HALF_UP)

    sealed class EvalResult {
        data class Value(val formatted: String) : EvalResult()
        data class Error(val message: String) : EvalResult()
    }

    fun isPurePinCandidate(expression: String): Boolean {
        val trimmed = expression.trim()
        return trimmed.length in 4..12 && trimmed.all { it.isDigit() }
    }

    fun evaluate(expression: String): EvalResult {
        val sanitized = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("%", "/100")
            .trim()

        if (sanitized.isEmpty()) return EvalResult.Value("0")

        return try {
            val tokens = tokenize(sanitized)
            if (tokens.isEmpty()) return EvalResult.Value("0")
            val parser = RecursiveParser(tokens)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalResult.Error("Error")
            }
            EvalResult.Value(formatDecimal(result))
        } catch (_: ArithmeticException) {
            EvalResult.Error("Cannot divide by 0")
        } catch (_: Throwable) {
            EvalResult.Error("Error")
        }
    }

    private fun formatDecimal(value: BigDecimal): String {
        val stripped = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.stripTrailingZeros()
        }
        return if (stripped.scale() <= 0) {
            stripped.toPlainString()
        } else {
            stripped.setScale(stripped.scale().coerceAtMost(8), RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }
    }

    private sealed class Token {
        data class Number(val value: BigDecimal) : Token()
        data class Op(val symbol: Char) : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dotSeen = ch == '.'
                    i++
                    while (i < input.length && (input[i].isDigit() || (input[i] == '.' && !dotSeen))) {
                        if (input[i] == '.') dotSeen = true
                        i++
                    }
                    val numStr = input.substring(start, i)
                    tokens += Token.Number(numStr.toBigDecimal())
                }
                ch in listOf('+', '-', '*', '/', '(', ')') -> {
                    tokens += Token.Op(ch)
                    i++
                }
                else -> throw IllegalArgumentException("Unexpected character: $ch")
            }
        }
        return tokens
    }

    private class RecursiveParser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (!isAtEnd()) {
                val op = (tokens[pos] as? Token.Op)?.symbol
                if (op == '+' || op == '-') {
                    pos++
                    val right = parseTerm()
                    left = if (op == '+') left.add(right, mc) else left.subtract(right, mc)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parseFactor()
            while (!isAtEnd()) {
                val op = (tokens[pos] as? Token.Op)?.symbol
                if (op == '*' || op == '/') {
                    pos++
                    val right = parseFactor()
                    left = if (op == '*') {
                        left.multiply(right, mc)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        left.divide(right, mc)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseFactor(): BigDecimal {
            if (isAtEnd()) throw IllegalStateException("Unexpected end")
            val token = tokens[pos]
            if (token is Token.Op) {
                when (token.symbol) {
                    '-' -> {
                        pos++
                        return parseFactor().negate()
                    }
                    '+' -> {
                        pos++
                        return parseFactor()
                    }
                    '(' -> {
                        pos++
                        val inside = parseExpression()
                        val closing = tokens.getOrNull(pos) as? Token.Op
                        if (closing?.symbol != ')') throw IllegalStateException("Missing closing parenthesis")
                        pos++
                        return inside
                    }
                }
            }
            if (token is Token.Number) {
                pos++
                return token.value
            }
            throw IllegalStateException("Invalid expression token")
        }
    }
}
