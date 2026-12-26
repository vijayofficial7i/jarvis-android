package com.jarvis.assistant.core.domain.validation

import kotlin.math.pow

/**
 * Pure Kotlin recursive-descent arithmetic evaluator supporting +, -, *, /, %, ^, and parentheses.
 * Rejects arbitrary code or oversized expressions safely.
 */
object SafeMathEvaluator {
    fun evaluate(rawExpression: String): Result<Double> {
        val expr = rawExpression.replace(",", "").replace("×", "*").replace("÷", "/").trim()
        if (expr.isEmpty() || expr.length > 160) {
            return Result.failure(IllegalArgumentException("Expression empty or too long"))
        }
        if (!expr.all { it.isDigit() || it in "+-*/%^(). " }) {
            return Result.failure(IllegalArgumentException("Unsupported characters in math expression"))
        }
        return runCatching {
            val parser = Parser(expr)
            val result = parser.parseExpression()
            parser.skipWhitespace()
            if (parser.pos < expr.length) {
                throw IllegalArgumentException("Unexpected token at position ${parser.pos}")
            }
            if (result.isNaN() || result.isInfinite()) {
                throw ArithmeticException("Math overflow or division by zero")
            }
            result
        }
    }

    private class Parser(private val s: String) {
        var pos = 0

        fun skipWhitespace() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                skipWhitespace()
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                skipWhitespace()
                x = when {
                    eat('*') -> x * parseFactor()
                    eat('/') -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x / denom
                    }
                    eat('%') -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Modulo by zero")
                        x % denom
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            skipWhitespace()
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('(')) {
                x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing parenthesis")
            } else {
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                if (startPos == pos) throw IllegalArgumentException("Expected number at $pos")
                x = s.substring(startPos, pos).toDouble()
            }
            skipWhitespace()
            if (eat('^')) {
                x = x.pow(parseFactor())
            }
            return x
        }

        private fun eat(ch: Char): Boolean {
            skipWhitespace()
            if (pos < s.length && s[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }
}
