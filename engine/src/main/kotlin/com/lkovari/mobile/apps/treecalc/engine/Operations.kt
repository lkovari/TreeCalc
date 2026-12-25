package com.lkovari.mobile.apps.treecalc.engine

import java.math.BigInteger

object Operations {
    fun executeBinary(left: Double, right: Double, kind: OperatorKind): Double {
        return when (kind) {
            OperatorKind.ADD -> left + right
            OperatorKind.SUB -> left - right
            OperatorKind.MUL -> left * right
            OperatorKind.DIV -> {
                if (right == 0.0) {
                    if (left == 0.0) {
                        throw CalculatorException(ErrorKind.UNDEFINED)
                    }
                    throw CalculatorException(ErrorKind.DIVISION_BY_ZERO)
                }
                left / right
            }
            OperatorKind.MOD -> {
                if (right == 0.0) {
                    throw CalculatorException(ErrorKind.DIVISION_BY_ZERO)
                }
                left % right
            }
            OperatorKind.POW -> guardedPower(left, right)
            OperatorKind.AND -> (toInt32(left) and toInt32(right)).toDouble()
            OperatorKind.OR -> (toInt32(left) or toInt32(right)).toDouble()
            OperatorKind.XOR -> (toInt32(left) xor toInt32(right)).toDouble()
            OperatorKind.LSH -> {
                val shift = toInt32(right)
                if (shift < 0 || shift > 31) {
                    throw CalculatorException(ErrorKind.DOMAIN)
                }
                (toInt32(left) shl shift).toDouble()
            }
            OperatorKind.NOT,
            OperatorKind.NEG,
            OperatorKind.SQRT,
            OperatorKind.REC,
            OperatorKind.SIN,
            OperatorKind.COS,
            OperatorKind.TAN,
            OperatorKind.LN,
            OperatorKind.LOG,
            OperatorKind.EXP,
            OperatorKind.SQ,
            OperatorKind.CUBE,
            OperatorKind.FACT -> throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
        }
    }

    fun executeUnary(
        operand: Double,
        kind: OperatorKind,
        angleMode: AngleMode = AngleMode.DEGREES
    ): Double {
        return when (kind) {
            OperatorKind.NEG -> -operand
            OperatorKind.NOT -> toInt32(operand).inv().toDouble()
            OperatorKind.SQRT -> {
                if (operand < 0.0) {
                    throw CalculatorException(ErrorKind.DOMAIN)
                }
                Math.sqrt(operand)
            }
            OperatorKind.REC -> {
                if (operand == 0.0) {
                    throw CalculatorException(ErrorKind.DIVISION_BY_ZERO)
                }
                1.0 / operand
            }
            OperatorKind.SIN,
            OperatorKind.COS,
            OperatorKind.TAN -> trigonometric(operand, angleMode, kind)
            OperatorKind.LN -> {
                if (operand <= 0.0) {
                    throw CalculatorException(ErrorKind.DOMAIN)
                }
                Math.log(operand)
            }
            OperatorKind.LOG -> {
                if (operand <= 0.0) {
                    throw CalculatorException(ErrorKind.DOMAIN)
                }
                Math.log10(operand)
            }
            OperatorKind.EXP -> guardedExp(operand)
            OperatorKind.SQ -> operand * operand
            OperatorKind.CUBE -> operand * operand * operand
            OperatorKind.FACT -> factorial(operand)
            OperatorKind.ADD,
            OperatorKind.SUB,
            OperatorKind.MUL,
            OperatorKind.DIV,
            OperatorKind.MOD,
            OperatorKind.POW,
            OperatorKind.AND,
            OperatorKind.OR,
            OperatorKind.XOR,
            OperatorKind.LSH -> throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
        }
    }

    fun rationalTrig(degrees: Int, kind: OperatorKind): Fraction? {
        val reduced = Math.floorMod(degrees, 360)
        if (kind == OperatorKind.TAN) {
            if (reduced == 90 || reduced == 270) {
                return null
            }
            return when (reduced) {
                0, 180 -> fraction(0)
                45, 225 -> fraction(1)
                135, 315 -> fraction(-1)
                else -> null
            }
        }
        val sineAngle = if (kind == OperatorKind.COS) {
            Math.floorMod(reduced + 90, 360)
        } else {
            reduced
        }
        return when (sineAngle) {
            0, 180 -> fraction(0)
            90 -> fraction(1)
            270 -> fraction(-1)
            30, 150 -> fraction(1, 2)
            210, 330 -> fraction(-1, 2)
            else -> null
        }
    }

    private fun trigonometric(operand: Double, angleMode: AngleMode, kind: OperatorKind): Double {
        val reduced = if (angleMode == AngleMode.DEGREES) {
            reducedDegrees(operand)
        } else {
            null
        }
        if (reduced != null) {
            val exact = exactUnit(reduced, kind)
            if (exact != null) {
                return exact
            }
            return rawTrig(reduced.toDouble(), AngleMode.DEGREES, kind)
        }
        return rawTrig(operand, angleMode, kind)
    }

    private fun rawTrig(operand: Double, angleMode: AngleMode, kind: OperatorKind): Double {
        val radians = toRadians(operand, angleMode)
        return when (kind) {
            OperatorKind.SIN -> Math.sin(radians)
            OperatorKind.COS -> Math.cos(radians)
            OperatorKind.TAN -> finite(Math.tan(radians))
            else -> throw CalculatorException(ErrorKind.MALFORMED_EXPRESSION)
        }
    }

    private fun exactUnit(degrees: Int, kind: OperatorKind): Double? {
        val reduced = Math.floorMod(degrees, 360)
        if (kind == OperatorKind.TAN && (reduced == 90 || reduced == 270)) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        val sine = unitSin(reduced) ?: return null
        return when (kind) {
            OperatorKind.SIN -> sine
            OperatorKind.COS -> unitSin(reduced + 90)
            OperatorKind.TAN -> {
                val cosine = unitSin(reduced + 90) ?: return null
                if (cosine == 0.0) {
                    throw CalculatorException(ErrorKind.DOMAIN)
                }
                sine / cosine
            }
            else -> null
        }
    }

    private fun unitSin(degrees: Int): Double? {
        val reduced = Math.floorMod(degrees, 360)
        val reference = when {
            reduced <= 90 -> reduced
            reduced <= 180 -> 180 - reduced
            reduced <= 270 -> reduced - 180
            else -> 360 - reduced
        }
        val magnitude = when (reference) {
            0 -> 0.0
            30 -> 0.5
            45 -> Math.sqrt(2.0) / 2.0
            60 -> Math.sqrt(3.0) / 2.0
            90 -> 1.0
            else -> return null
        }
        return if (reduced > 180) -magnitude else magnitude
    }

    private fun reducedDegrees(operand: Double): Int? {
        if (!operand.isFinite()) {
            return null
        }
        if (operand != Math.rint(operand)) {
            return null
        }
        if (operand > Int.MAX_VALUE.toDouble() || operand < Int.MIN_VALUE.toDouble()) {
            return null
        }
        return operand.toInt()
    }

    private fun guardedPower(left: Double, right: Double): Double {
        if (left == 0.0 && right == 0.0) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        val result = Math.pow(left, right)
        if (result == 0.0 && left != 0.0 && left.isFinite() && right.isFinite()) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        return finite(result)
    }

    private fun guardedExp(operand: Double): Double {
        val result = Math.exp(operand)
        if (result == 0.0 && operand != 0.0 && operand.isFinite()) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        return finite(result)
    }

    private fun toRadians(operand: Double, angleMode: AngleMode): Double {
        return if (angleMode == AngleMode.DEGREES) {
            Math.toRadians(operand)
        } else {
            operand
        }
    }

    private fun finite(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        return value
    }

    private fun toInt32(value: Double): Int {
        val whole = exactInteger(value) ?: throw CalculatorException(ErrorKind.BITWISE_NON_INTEGER)
        if (whole > Int.MAX_VALUE.toDouble() || whole < Int.MIN_VALUE.toDouble()) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        return whole.toInt()
    }

    private fun factorial(value: Double): Double {
        val whole = exactInteger(value)
        if (whole == null || whole < 0.0) {
            throw CalculatorException(ErrorKind.INVALID_FACTORIAL)
        }
        if (whole > 170.0) {
            throw CalculatorException(ErrorKind.DOMAIN)
        }
        val n = whole.toInt()
        var result = 1.0
        for (i in 2..n) {
            result *= i
        }
        return result
    }

    private fun exactInteger(value: Double): Double? {
        if (!value.isFinite()) {
            return null
        }
        val rounded = Math.rint(value)
        if (value != rounded) {
            return null
        }
        return rounded
    }

    private fun fraction(numerator: Long, denominator: Long = 1): Fraction? {
        return Fraction.reduced(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator))
    }
}
