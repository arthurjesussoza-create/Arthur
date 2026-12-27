package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin recursive-descent scientific math parser.
 * Evaluates arithmetic and scientific expressions without JS/eval.
 */
object MathEvaluator {

    fun evaluate(rawInput: String): Result<Double> {
        val sanitized = rawInput
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", PI.toString())
            .replace(",", ".")
            .replace(" ", "")
        if (sanitized.isBlank()) {
            return Result.failure(IllegalArgumentException("Expressão vazia"))
        }
        return runCatching {
            val parser = Parser(sanitized)
            val value = parser.parseExpression()
            if (parser.pos < parser.input.length) {
                throw IllegalArgumentException("Símbolo inválido em '${parser.input[parser.pos]}'")
            }
            if (value.isNaN() || value.isInfinite()) {
                throw ArithmeticException("Resultado indefinido")
            }
            value
        }
    }

    fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Erro"
        if (value == -0.0) return "0"
        val bd = BigDecimal.valueOf(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = bd.toPlainString()
        return if (plain.length > 14) {
            String.format(java.util.Locale.US, "%.6E", value)
        } else {
            plain
        }
    }

    private class Parser(val input: String) {
        var pos = 0

        private fun peek(): Char? = input.getOrNull(pos)

        private fun eat(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                when {
                    eat('*') -> x *= parsePower()
                    eat('/') -> {
                        val divisor = parsePower()
                        if (divisor == 0.0) throw ArithmeticException("Divisão por zero")
                        x /= divisor
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseUnary()
            if (eat('^')) {
                val exp = parsePower()
                x = x.pow(exp)
            }
            if (eat('%')) {
                x /= 100.0
            }
            return x
        }

        private fun parseUnary(): Double {
            if (eat('+')) return parseUnary()
            if (eat('-')) return -parseUnary()
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            val startPos = pos
            if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Parêntese não fechado")
                return x
            }
            if (eat('√')) {
                val x = parseUnary()
                if (x < 0.0) throw ArithmeticException("Raiz negativa")
                return sqrt(x)
            }
            val c = peek()
            if (c != null && (c.isDigit() || c == '.')) {
                while (peek()?.let { it.isDigit() || it == '.' } == true) {
                    pos++
                }
                return input.substring(startPos, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Número inválido")
            }
            if (c != null && c.isLetter()) {
                while (peek()?.isLetter() == true) {
                    pos++
                }
                val func = input.substring(startPos, pos).lowercase()
                if (func == "e") return Math.E
                val arg = if (eat('(')) {
                    val inner = parseExpression()
                    if (!eat(')')) throw IllegalArgumentException("Parêntese não fechado")
                    inner
                } else {
                    parseUnary()
                }
                return when (func) {
                    "sin" -> sin(Math.toRadians(arg))
                    "cos" -> cos(Math.toRadians(arg))
                    "tan" -> tan(Math.toRadians(arg))
                    "sqrt" -> {
                        if (arg < 0.0) throw ArithmeticException("Raiz negativa")
                        sqrt(arg)
                    }
                    "log" -> {
                        if (arg <= 0.0) throw ArithmeticException("Log inválido")
                        log10(arg)
                    }
                    "ln" -> {
                        if (arg <= 0.0) throw ArithmeticException("Ln inválido")
                        ln(arg)
                    }
                    else -> throw IllegalArgumentException("Função desconhecida: $func")
                }
            }
            throw IllegalArgumentException("Expressão incompleta")
        }
    }
}
