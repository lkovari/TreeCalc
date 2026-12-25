package com.lkovari.mobile.apps.treecalc.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import kotlin.math.abs

class CalculationFixesTest {
    @Test
    fun squareAfterSineSquaresTheSine() {
        val engine = equalsAfter("90", CalculatorKey.SIN, CalculatorKey.SQ)
        assertNull(engine.snapshot().errorKind)
        assertEquals("1", engine.snapshot().display)
        assertEquals("90, sin, ²", engine.snapshot().postfix)
    }

    @Test
    fun factorialAfterSineUsesTheSine() {
        val engine = equalsAfter("90", CalculatorKey.SIN, CalculatorKey.FACT)
        assertNull(engine.snapshot().errorKind)
        assertEquals("1", engine.snapshot().display)
        assertEquals("90, sin, !", engine.snapshot().postfix)
    }

    @Test
    fun reciprocalAfterCosineUsesTheCosine() {
        val postfix = InfixToPostfix.convert(
            listOf(
                Token.NumberLiteral("90"),
                Token.OperatorToken(OperatorKind.COS),
                Token.OperatorToken(OperatorKind.REC)
            )
        )
        assertEquals(listOf("90", "cos", "1/"), postfix.map(::tokenText))
        val engine = equalsAfter("90", CalculatorKey.COS, CalculatorKey.REC)
        assertEquals(ErrorKind.DIVISION_BY_ZERO, engine.snapshot().errorKind)
    }

    @Test
    fun logThenSquareSquaresTheLog() {
        val engine = equalsAfter("10", CalculatorKey.LOG, CalculatorKey.SQ)
        assertNull(engine.snapshot().errorKind)
        assertEquals("1", engine.snapshot().display)
    }

    @Test
    fun chainedPostfixStillWrapsOutside() {
        val engine = equalsAfter("5", CalculatorKey.SQ, CalculatorKey.REC)
        assertNull(engine.snapshot().errorKind)
        assertEquals("0.04", engine.snapshot().display)
    }

    @Test
    fun squareBindsTighterThanMultiplication() {
        val engine = CalculatorEngine()
        pressAll(engine, "2*3")
        engine.press(CalculatorKey.SQ)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals("18", engine.snapshot().display)
    }

    @Test
    fun sineStillWrapsADivision() {
        val engine = CalculatorEngine()
        engine.press(CalculatorKey.PI)
        engine.press(CalculatorKey.DIV)
        engine.press(CalculatorKey.DIGIT_2)
        engine.press(CalculatorKey.SIN)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals("π, 2, ÷, sin", engine.snapshot().postfix)
        assertEquals(
            NumberFormatter.format(Math.sin(Math.toRadians(Math.PI / 2.0)), NumericBase.DECIMAL),
            engine.snapshot().display
        )
    }

    @Test
    fun squareBindsTighterThanUnaryMinusAndPower() {
        val squared = equalsAfter("", CalculatorKey.NEGATE, CalculatorKey.DIGIT_5, CalculatorKey.SQ)
        assertNull(squared.snapshot().errorKind)
        assertEquals("-25", squared.snapshot().display)

        val factorial = equalsAfter("", CalculatorKey.NEGATE, CalculatorKey.DIGIT_5, CalculatorKey.FACT)
        assertNull(factorial.snapshot().errorKind)
        assertEquals("-120", factorial.snapshot().display)

        val root = equalsAfter("", CalculatorKey.NEGATE, CalculatorKey.DIGIT_9, CalculatorKey.SQRT)
        assertNull(root.snapshot().errorKind)
        assertEquals("-3", root.snapshot().display)

        val powerFactorial = equalsAfter("2^3", CalculatorKey.FACT)
        assertNull(powerFactorial.snapshot().errorKind)
        assertEquals("64", powerFactorial.snapshot().display)

        val powerSquare = equalsAfter("2^3", CalculatorKey.SQ)
        assertNull(powerSquare.snapshot().errorKind)
        assertEquals("512", powerSquare.snapshot().display)
    }

    @Test
    fun parenthesesStillGroupAPowerBeforeAPostfix() {
        val engine = CalculatorEngine()
        pressAll(engine, "(2^3)")
        engine.press(CalculatorKey.FACT)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals("40320", engine.snapshot().display)
    }

    @Test
    fun yardExplainsAPostfixChainPop() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.NumberLiteral("90"),
                Token.OperatorToken(OperatorKind.SIN),
                Token.OperatorToken(OperatorKind.SQ)
            )
        )
        val pop = steps.first { step -> step.sentence is YardSentence.ComparePop }
        assertEquals(
            YardSentence.ComparePop(
                waiting = "sin",
                waitingPrecedence = 12,
                incoming = "²",
                incomingPrecedence = 100,
                strict = false,
                chain = true
            ),
            pop.sentence
        )
    }

    @Test
    fun standardDegreeAnglesAreExact() {
        assertEquals("0", equalsAfter("180", CalculatorKey.SIN).snapshot().display)
        assertEquals("0", equalsAfter("360", CalculatorKey.SIN).snapshot().display)
        assertEquals("0", equalsAfter("90", CalculatorKey.COS).snapshot().display)
        assertEquals("0", equalsAfter("180", CalculatorKey.TAN).snapshot().display)
        assertEquals("-1", equalsAfter("180", CalculatorKey.COS).snapshot().display)
        assertEquals("0.5", equalsAfter("30", CalculatorKey.SIN).snapshot().display)
        assertEquals("1", equalsAfter("45", CalculatorKey.TAN).snapshot().display)
        assertEquals("1", equalsAfter("450", CalculatorKey.SIN).snapshot().display)
        assertEquals(ErrorKind.DOMAIN, equalsAfter("90", CalculatorKey.TAN).snapshot().errorKind)
        assertEquals(ErrorKind.DOMAIN, equalsAfter("270", CalculatorKey.TAN).snapshot().errorKind)
        assertEquals(ErrorKind.DOMAIN, equalsAfter("450", CalculatorKey.TAN).snapshot().errorKind)
    }

    @Test
    fun rationalMultiplesOfPiUseTheDegreeTable() {
        val sine = radiansAfter(CalculatorKey.PI, CalculatorKey.SIN)
        assertNull(sine.snapshot().errorKind)
        assertEquals("0", sine.snapshot().display)

        val halfTurn = CalculatorEngine()
        halfTurn.press(CalculatorKey.ANGLE_MODE)
        halfTurn.press(CalculatorKey.PI)
        halfTurn.press(CalculatorKey.DIV)
        halfTurn.press(CalculatorKey.DIGIT_2)
        halfTurn.press(CalculatorKey.TAN)
        halfTurn.press(CalculatorKey.EQUALS)
        assertEquals(ErrorKind.DOMAIN, halfTurn.snapshot().errorKind)

        val rightAngle = CalculatorEngine()
        rightAngle.press(CalculatorKey.ANGLE_MODE)
        rightAngle.press(CalculatorKey.PI)
        rightAngle.press(CalculatorKey.DIV)
        rightAngle.press(CalculatorKey.DIGIT_2)
        rightAngle.press(CalculatorKey.SIN)
        rightAngle.press(CalculatorKey.EQUALS)
        assertEquals("1", rightAngle.snapshot().display)
    }

    @Test
    fun exactSineKeepsTheSurroundingFraction() {
        val engine = CalculatorEngine()
        pressAll(engine, "0.1+0.2-0.3+")
        engine.press(CalculatorKey.DIGIT_0)
        engine.press(CalculatorKey.SIN)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals("0", engine.snapshot().display)
    }

    @Test
    fun underflowIsADomainErrorUnlessTheFractionIsExact() {
        val tenth = equalsAfter("10^-400")
        assertNull(tenth.snapshot().errorKind)
        assertEquals("0." + "0".repeat(399) + "1", tenth.snapshot().display)

        val subnormal = equalsAfter("2^-1074")
        assertNull(subnormal.snapshot().errorKind)
        assertFalse(subnormal.snapshot().display.contains('e'))
        assertTrue(subnormal.snapshot().display.startsWith("0."))

        assertEquals(ErrorKind.DOMAIN, equalsAfter("2^-5000").snapshot().errorKind)

        val exponential = CalculatorEngine()
        pressAll(exponential, "1000")
        exponential.press(CalculatorKey.NEGATE)
        exponential.press(CalculatorKey.EXP)
        exponential.press(CalculatorKey.EQUALS)
        assertEquals(ErrorKind.DOMAIN, exponential.snapshot().errorKind)
    }

    @Test
    fun zeroToTheZeroIsUndefined() {
        assertEquals(ErrorKind.DOMAIN, equalsAfter("0^0").snapshot().errorKind)
        assertCalculatorError(ErrorKind.DOMAIN) {
            Operations.executeBinary(0.0, 0.0, OperatorKind.POW)
        }
    }

    @Test
    fun hugeIntegerPowerCanContinue() {
        val engine = equalsAfter("2^1024")
        val expected = DecimalDisplay.scientificInteger(BigInteger.ONE.shiftLeft(1024), 10, false)
        assertNull(engine.snapshot().errorKind)
        assertEquals(expected, engine.snapshot().display)
        engine.press(CalculatorKey.ADD)
        engine.press(CalculatorKey.DIGIT_0)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals(expected, engine.snapshot().display)
    }

    @Test
    fun hexadecimalIntegerAboveTheScientificThresholdRoundTrips() {
        val engine = CalculatorEngine()
        engine.setBase(NumericBase.HEXADECIMAL)
        pressAll(engine, "1" + "0".repeat(30))
        engine.press(CalculatorKey.SQRT)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals("1" + "0".repeat(15), engine.snapshot().display)
        engine.press(CalculatorKey.ADD)
        engine.press(CalculatorKey.DIGIT_1)
        engine.press(CalculatorKey.EQUALS)
        assertNull(engine.snapshot().errorKind)
        assertEquals("1" + "0".repeat(14) + "1", engine.snapshot().display)
    }

    @Test
    fun nonDecimalScientificUsesAMarkerThatIsNotADigit() {
        val value = Math.PI * 1e-12
        val text = NumberFormatter.format(value, NumericBase.HEXADECIMAL)
        assertTrue(text.contains('p'))
        assertFalse(text.contains('e'))
        val parsed = NumberFormatter.parse(text, NumericBase.HEXADECIMAL)
        assertEquals(0.0, abs(parsed - value) / value, 1e-9)
    }

    @Test
    fun factorialAndBitwiseRejectNearIntegers() {
        assertCalculatorError(ErrorKind.INVALID_FACTORIAL) {
            Operations.executeUnary(4.9999999992, OperatorKind.FACT)
        }
        assertEquals(120.0, Operations.executeUnary(5.0, OperatorKind.FACT), 0.0)
        assertCalculatorError(ErrorKind.BITWISE_NON_INTEGER) {
            Operations.executeUnary(1.0000000004, OperatorKind.NOT)
        }
        assertCalculatorError(ErrorKind.BITWISE_NON_INTEGER) {
            Operations.executeBinary(-1e-10, 1.0, OperatorKind.AND)
        }
    }

    private fun equalsAfter(expression: String, vararg keys: CalculatorKey): CalculatorEngine {
        val engine = CalculatorEngine()
        if (expression.isNotEmpty()) {
            pressAll(engine, expression)
        }
        for (key in keys) {
            engine.press(key)
        }
        engine.press(CalculatorKey.EQUALS)
        return engine
    }

    private fun radiansAfter(vararg keys: CalculatorKey): CalculatorEngine {
        val engine = CalculatorEngine()
        engine.press(CalculatorKey.ANGLE_MODE)
        for (key in keys) {
            engine.press(key)
        }
        engine.press(CalculatorKey.EQUALS)
        return engine
    }

    private fun tokenText(token: Token): String {
        return when (token) {
            is Token.NumberLiteral -> token.raw
            is Token.OperatorToken -> token.kind.displaySymbol
            is Token.LeftParen -> "("
            is Token.RightParen -> ")"
        }
    }
}
