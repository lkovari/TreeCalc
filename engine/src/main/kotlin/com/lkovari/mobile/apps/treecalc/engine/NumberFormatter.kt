package com.lkovari.mobile.apps.treecalc.engine

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

object NumberFormatter {
    private const val PI_SYMBOL = "π"
    private const val SCIENTIFIC_UPPER = 1e15
    private const val SCIENTIFIC_LOWER = 1e-9

    fun parse(raw: String, base: NumericBase): Double {
        val trimmed = raw.trim()
        if (trimmed == PI_SYMBOL || trimmed.equals("PI", ignoreCase = true)) {
            return Math.PI
        }
        if (trimmed.isEmpty() || trimmed == "-" || trimmed == "." || trimmed == "-.") {
            throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
        }
        val fraction = Fraction.fromLiteral(trimmed, base.radix)
        if (fraction != null) {
            return fraction.toDouble()
        }
        if (base == NumericBase.DECIMAL && trimmed.contains('e', ignoreCase = true)) {
            return try {
                trimmed.toDouble()
            } catch (exception: NumberFormatException) {
                throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
            }
        }
        if (base != NumericBase.DECIMAL) {
            val marker = indexOfExponent(trimmed)
            if (marker > 0) {
                val mantissa = approximateLiteral(trimmed.substring(0, marker), base.radix)
                    ?: throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
                val exponent = trimmed.substring(marker + 1).toIntOrNull()
                    ?: throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
                val scaled = mantissa * base.radix.toDouble().pow(exponent.toDouble())
                if (!scaled.isFinite()) {
                    throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
                }
                return scaled
            }
        }
        val approximate = approximateLiteral(trimmed, base.radix)
        if (approximate != null && approximate.isFinite()) {
            return approximate
        }
        throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
    }

    fun format(value: Double, base: NumericBase): String {
        if (value.isNaN() || value.isInfinite()) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        val magnitude = abs(value)
        if (base == NumericBase.DECIMAL) {
            if (magnitude >= SCIENTIFIC_UPPER || (magnitude > 0.0 && magnitude < SCIENTIFIC_LOWER)) {
                return scientific(value)
            }
            if (isWhole(value) && magnitude <= Long.MAX_VALUE.toDouble()) {
                return Math.rint(value).toLong().toString()
            }
            var text = BigDecimal.valueOf(value)
                .setScale(12, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
            if (text == "-0") {
                text = "0"
            }
            return text
        }
        val exact = exactLong(value)
        if (exact != null) {
            return exact.toString(base.radix).uppercase()
        }
        if (magnitude >= SCIENTIFIC_UPPER || (magnitude > 0.0 && magnitude < SCIENTIFIC_LOWER)) {
            return scientific(value, base.radix)
        }
        if (isWhole(value) && magnitude < Long.MAX_VALUE.toDouble()) {
            return Math.rint(value).toLong().toString(base.radix).uppercase()
        }
        return approximate(value, base.radix)
    }

    fun isValidDigit(character: Char, base: NumericBase): Boolean {
        val upper = character.uppercaseChar()
        return when (base) {
            NumericBase.BINARY -> upper in '0'..'1'
            NumericBase.OCTAL -> upper in '0'..'7'
            NumericBase.DECIMAL -> upper in '0'..'9'
            NumericBase.HEXADECIMAL -> upper in '0'..'9' || upper in 'A'..'F'
        }
    }

    fun isWhole(value: Double): Boolean {
        return abs(value - Math.rint(value)) < 1e-9
    }

    fun piSymbol(): String {
        return PI_SYMBOL
    }

    private fun scientific(value: Double): String {
        return scientific(value, 10)
    }

    private fun scientific(value: Double, radix: Int): String {
        if (radix == 10) {
            val text = String.format(Locale.US, "%.11e", value).lowercase(Locale.US)
            val parts = text.split('e')
            if (parts.size != 2) {
                return text
            }
            val exponent = parts[1].toIntOrNull() ?: return text
            var mantissa = parts[0]
            if (mantissa.contains('.')) {
                mantissa = mantissa.trimEnd('0').trimEnd('.')
            }
            return mantissa + "e" + exponent
        }
        val negative = value < 0.0
        val magnitude = abs(value)
        var exponent = floor(ln(magnitude) / ln(radix.toDouble())).toInt()
        var mantissa = magnitude / radix.toDouble().pow(exponent.toDouble())
        if (mantissa >= radix) {
            mantissa /= radix
            exponent += 1
        } else if (mantissa > 0.0 && mantissa < 1.0) {
            mantissa *= radix
            exponent -= 1
        }
        val body = approximate(if (negative) -mantissa else mantissa, radix)
        return body + "p" + exponent
    }

    private fun exactLong(value: Double): Long? {
        if (!value.isFinite() || abs(value) >= Long.MAX_VALUE.toDouble()) {
            return null
        }
        val rounded = Math.rint(value)
        if (value != rounded) {
            return null
        }
        return rounded.toLong()
    }

    private fun indexOfExponent(text: String): Int {
        val lower = text.indexOf('p')
        if (lower >= 0) {
            return lower
        }
        return text.indexOf('P')
    }

    private fun approximateLiteral(text: String, radix: Int): Double? {
        val negative = text.startsWith("-")
        val body = if (negative) text.substring(1) else text
        if (body.isEmpty()) {
            return null
        }
        val parts = body.split('.', limit = 3)
        if (parts.size > 2) {
            return null
        }
        val scale = radix.toDouble()
        var value = 0.0
        for (character in parts[0]) {
            val digit = hexDigit(character) ?: return null
            if (digit >= radix) {
                return null
            }
            value = value * scale + digit
        }
        if (parts.size == 2) {
            var place = 1.0
            for (character in parts[1]) {
                val digit = hexDigit(character) ?: return null
                if (digit >= radix) {
                    return null
                }
                place /= scale
                value += digit * place
            }
        }
        return if (negative) -value else value
    }

    private fun approximate(value: Double, radix: Int): String {
        val negative = value < 0.0
        val magnitude = abs(value)
        val whole = magnitude.toLong()
        var remainder = magnitude - whole.toDouble()
        val fractional = StringBuilder()
        for (ignored in 0 until 12) {
            remainder *= radix.toDouble()
            var digit = remainder.toInt()
            var next = remainder - digit.toDouble()
            if (next > 1.0 - 1e-9) {
                digit += 1
                next = 0.0
            }
            if (digit >= radix) {
                digit = radix - 1
                next = 0.0
            }
            if (digit < 0) {
                digit = 0
            }
            fractional.append("0123456789ABCDEF"[digit])
            remainder = next
            if (remainder < 1e-10) {
                break
            }
        }
        while (fractional.isNotEmpty() && fractional[fractional.length - 1] == '0') {
            fractional.deleteCharAt(fractional.length - 1)
        }
        val sign = if (negative) "-" else ""
        val head = whole.toString(radix).uppercase()
        if (fractional.isEmpty()) {
            return sign + head
        }
        return sign + head + "." + fractional
    }

    private fun hexDigit(character: Char): Int? {
        return when (character) {
            in '0'..'9' -> character - '0'
            in 'A'..'F' -> character - 'A' + 10
            in 'a'..'f' -> character - 'a' + 10
            else -> null
        }
    }
}
