package com.lkovari.mobile.apps.treecalc.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YardStepsTest {
    @Test
    fun ninePlusSevenTimesSixIsEightBeats() {
        val steps = InfixToPostfix.steps(ninePlusSevenTimesSix())
        assertEquals(8, steps.size)
        val formula = YardIncoming.Formula("9 + 7 × 6")

        assertEquals(formula, steps[0].incoming)
        assertEquals(emptyList<String>(), plateSymbols(steps[0]))
        assertEquals(listOf("9"), steps[0].output)
        assertEquals(YardSentence.NumberToOutput(first = true), steps[0].sentence)
        assertEquals(YardMotion.TO_OUTPUT, steps[0].motion)

        assertEquals(formula, steps[1].incoming)
        assertEquals(listOf("+"), plateSymbols(steps[1]))
        assertEquals(listOf<Int?>(), platePrecedences(steps[1]))
        assertEquals(listOf("9"), steps[1].output)
        assertEquals(YardSentence.PushOntoEmpty, steps[1].sentence)
        assertEquals(YardMotion.TO_STACK, steps[1].motion)

        assertEquals(listOf("9", "7"), steps[2].output)
        assertEquals(YardSentence.NumberToOutput(first = false), steps[2].sentence)
        assertEquals(YardMotion.TO_OUTPUT, steps[2].motion)

        assertEquals(formula, steps[3].incoming)
        assertEquals(listOf("+"), plateSymbols(steps[3]))
        assertEquals(listOf(11), platePrecedences(steps[3]))
        assertEquals(12, steps[3].focusPrecedence)
        assertEquals(listOf("9", "7"), steps[3].output)
        assertEquals(
            YardSentence.CompareStay(
                waiting = "+",
                waitingPrecedence = 11,
                incoming = "×",
                incomingPrecedence = 12,
                strict = false
            ),
            steps[3].sentence
        )
        assertEquals(YardMotion.NONE, steps[3].motion)

        assertEquals(listOf("+", "×"), plateSymbols(steps[4]))
        assertEquals(listOf(null, 12), steps[4].stack.map { plate -> plate.precedence })
        assertNull(steps[4].focusPrecedence)
        assertEquals(listOf("9", "7"), steps[4].output)
        assertEquals(YardSentence.PushOnTop("×"), steps[4].sentence)
        assertEquals(YardMotion.TO_STACK, steps[4].motion)

        assertEquals(listOf("9", "7", "6"), steps[5].output)
        assertEquals(YardSentence.NumberToOutput(first = false), steps[5].sentence)
        assertTrue(platePrecedences(steps[5]).isEmpty())
        assertNull(steps[5].focusPrecedence)

        assertEquals(YardIncoming.End, steps[6].incoming)
        assertEquals(listOf("+"), plateSymbols(steps[6]))
        assertEquals(listOf("9", "7", "6", "×"), steps[6].output)
        assertEquals(YardSentence.DrainTopFirst, steps[6].sentence)
        assertEquals(YardMotion.TO_OUTPUT, steps[6].motion)

        assertEquals(YardIncoming.End, steps[7].incoming)
        assertEquals(emptyList<String>(), plateSymbols(steps[7]))
        assertEquals(listOf("9", "7", "6", "×", "+"), steps[7].output)
        assertEquals(YardSentence.WriteOut(symbol = "+", also = true), steps[7].sentence)
        assertEquals(YardMotion.TO_OUTPUT, steps[7].motion)
    }

    @Test
    fun parenthesesNeverReachOutput() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.LeftParen,
                Token.NumberLiteral("1"),
                Token.OperatorToken(OperatorKind.ADD),
                Token.NumberLiteral("2"),
                Token.RightParen,
                Token.OperatorToken(OperatorKind.MUL),
                Token.NumberLiteral("3")
            )
        )
        assertTrue(steps.any { step -> step.sentence == YardSentence.LeftParenWall })
        assertTrue(
            steps.any { step ->
                step.sentence == YardSentence.PullToWall(symbol = "+", first = true)
            }
        )
        assertTrue(steps.any { step -> step.sentence == YardSentence.ParenthesesVanish })
        val vanish = steps.indexOfFirst { step -> step.sentence == YardSentence.ParenthesesVanish }
        val plusWritten = steps.indexOfFirst { step -> step.output.contains("+") }
        assertTrue(plusWritten in 0 until vanish)
        steps.forEach { step ->
            assertTrue("(" !in step.output)
            assertTrue(")" !in step.output)
        }
        assertEquals(listOf("1", "2", "+", "3", "×"), steps.last().output)
        assertEquals(symbolsOf(InfixToPostfix.convert(parenthesized())), steps.last().output)
    }

    @Test
    fun plusAboveAWallIsNotCompared() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.NumberLiteral("1"),
                Token.OperatorToken(OperatorKind.MUL),
                Token.LeftParen,
                Token.NumberLiteral("2"),
                Token.OperatorToken(OperatorKind.ADD),
                Token.NumberLiteral("3"),
                Token.RightParen
            )
        )
        val push = steps.indexOfFirst { step -> step.sentence == YardSentence.PushOnTop("+") }
        assertTrue(push > 0)
        assertTrue(steps[push - 1].sentence !is YardSentence.CompareStay)
        assertTrue(steps[push - 1].sentence !is YardSentence.ComparePop)
        assertEquals(listOf("×", "(", "+"), plateSymbols(steps[push]))
        assertNull(steps[push].stack.last().precedence)
    }

    @Test
    fun powerStaysBecauseItIsNotGreater() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.NumberLiteral("2"),
                Token.OperatorToken(OperatorKind.POW),
                Token.NumberLiteral("3"),
                Token.OperatorToken(OperatorKind.POW),
                Token.NumberLiteral("2")
            )
        )
        val stay = steps.first { step -> step.sentence is YardSentence.CompareStay }
        assertEquals(
            YardSentence.CompareStay(
                waiting = "^",
                waitingPrecedence = 99,
                incoming = "^",
                incomingPrecedence = 99,
                strict = true
            ),
            stay.sentence
        )
        assertEquals(listOf("2", "3", "2", "^", "^"), steps.last().output)
    }

    @Test
    fun negStaysUnderPower() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.OperatorToken(OperatorKind.NEG),
                Token.NumberLiteral("5"),
                Token.OperatorToken(OperatorKind.POW),
                Token.NumberLiteral("2")
            )
        )
        val stay = steps.first { step -> step.sentence is YardSentence.CompareStay }
        assertEquals(
            YardSentence.CompareStay(
                waiting = "−",
                waitingPrecedence = 99,
                incoming = "^",
                incomingPrecedence = 99,
                strict = true
            ),
            stay.sentence
        )
        assertEquals(listOf("5", "2", "^", "−"), steps.last().output)
    }

    @Test
    fun equalPrecedencePopsThenPushes() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.NumberLiteral("9"),
                Token.OperatorToken(OperatorKind.SUB),
                Token.NumberLiteral("3"),
                Token.OperatorToken(OperatorKind.SUB),
                Token.NumberLiteral("1")
            )
        )
        val pop = steps.indexOfFirst { step -> step.sentence is YardSentence.ComparePop }
        assertEquals(
            YardSentence.ComparePop(
                waiting = "-",
                waitingPrecedence = 11,
                incoming = "-",
                incomingPrecedence = 11,
                strict = false
            ),
            steps[pop].sentence
        )
        assertEquals(YardSentence.WriteOut(symbol = "-", also = false), steps[pop + 1].sentence)
        assertEquals(YardSentence.PushOnTop("-"), steps[pop + 2].sentence)
        assertEquals(11, steps[pop + 2].stack.last().precedence)
        assertEquals(listOf("9", "3", "-", "1", "-"), steps.last().output)
    }

    @Test
    fun tighterTimesIsWrittenBeforePlusLands() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.NumberLiteral("9"),
                Token.OperatorToken(OperatorKind.MUL),
                Token.NumberLiteral("7"),
                Token.OperatorToken(OperatorKind.ADD),
                Token.NumberLiteral("6")
            )
        )
        val pop = steps.indexOfFirst { step -> step.sentence is YardSentence.ComparePop }
        assertEquals(
            YardSentence.ComparePop(
                waiting = "×",
                waitingPrecedence = 12,
                incoming = "+",
                incomingPrecedence = 11,
                strict = false
            ),
            steps[pop].sentence
        )
        assertEquals(YardSentence.WriteOut(symbol = "×", also = false), steps[pop + 1].sentence)
        assertEquals(YardSentence.PushOnTop("+"), steps[pop + 2].sentence)
        assertTrue(steps[pop + 2].sentence != YardSentence.PushOntoEmpty)
        assertEquals(11, steps[pop + 2].stack.last().precedence)
    }

    @Test
    fun emptyRightParenOnlyVanishes() {
        val steps = InfixToPostfix.steps(
            listOf(
                Token.LeftParen,
                Token.NumberLiteral("1"),
                Token.RightParen
            )
        )
        assertTrue(steps.none { step -> step.sentence is YardSentence.PullToWall })
        assertTrue(steps.any { step -> step.sentence == YardSentence.ParenthesesVanish })
        assertEquals(listOf("1"), steps.last().output)
    }

    @Test
    fun unbalancedStepsThrowTheSameError() {
        val missingLeft = listOf(Token.NumberLiteral("1"), Token.RightParen)
        val missingRight = listOf(Token.LeftParen, Token.NumberLiteral("1"))
        assertCalculatorError(ErrorKind.UNBALANCED_PARENTHESES) { InfixToPostfix.steps(missingLeft) }
        assertCalculatorError(ErrorKind.UNBALANCED_PARENTHESES) { InfixToPostfix.convert(missingLeft) }
        assertCalculatorError(ErrorKind.UNBALANCED_PARENTHESES) { InfixToPostfix.steps(missingRight) }
        assertCalculatorError(ErrorKind.UNBALANCED_PARENTHESES) { InfixToPostfix.convert(missingRight) }
    }

    @Test
    fun emptyInfixHasNoSteps() {
        assertEquals(emptyList<YardStep>(), InfixToPostfix.steps(emptyList()))
        assertEquals(emptyList<Token>(), InfixToPostfix.convert(emptyList()))
    }

    @Test
    fun precedenceOnlyOnCompareAndLanding() {
        val steps = InfixToPostfix.steps(ninePlusSevenTimesSix())
        steps.forEachIndexed { index, step ->
            val marked = platePrecedences(step).size + if (step.focusPrecedence == null) 0 else 1
            val expected = when (index) {
                3 -> 2
                4 -> 1
                else -> 0
            }
            assertEquals(expected, marked)
        }
    }

    private fun ninePlusSevenTimesSix(): List<Token> {
        return listOf(
            Token.NumberLiteral("9"),
            Token.OperatorToken(OperatorKind.ADD),
            Token.NumberLiteral("7"),
            Token.OperatorToken(OperatorKind.MUL),
            Token.NumberLiteral("6")
        )
    }

    private fun parenthesized(): List<Token> {
        return listOf(
            Token.LeftParen,
            Token.NumberLiteral("1"),
            Token.OperatorToken(OperatorKind.ADD),
            Token.NumberLiteral("2"),
            Token.RightParen,
            Token.OperatorToken(OperatorKind.MUL),
            Token.NumberLiteral("3")
        )
    }

    private fun plateSymbols(step: YardStep): List<String> {
        return step.stack.map { plate -> plate.symbol }
    }

    private fun platePrecedences(step: YardStep): List<Int> {
        return step.stack.mapNotNull { plate -> plate.precedence }
    }

    private fun symbolsOf(tokens: List<Token>): List<String> {
        return tokens.map { token ->
            when (token) {
                is Token.NumberLiteral -> token.raw
                is Token.OperatorToken -> token.kind.displaySymbol
                is Token.LeftParen -> "("
                is Token.RightParen -> ")"
            }
        }
    }
}
