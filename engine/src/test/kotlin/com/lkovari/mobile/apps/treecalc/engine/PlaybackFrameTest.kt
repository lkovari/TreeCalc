package com.lkovari.mobile.apps.treecalc.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackFrameTest {
    @Test
    fun idleFrameHasNoPlatesAndNoRevealedNodes() {
        val frame = mixedTree().playbackFrame(null, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertTrue(frame.revealedPaths.isEmpty())
        assertTrue(frame.plates.isEmpty())
        assertNull(frame.infixReplacement)
    }

    @Test
    fun numberStepStacksThreeValuesAndHidesOperators() {
        val frame = mixedTree().playbackFrame(2, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertEquals(listOf("9", "7", "6"), frame.plates)
        assertEquals("6", frame.plates.last())
        assertEquals(setOf("root/0", "root/1/0", "root/1/1"), frame.revealedPaths)
        assertFalse(frame.revealedPaths.contains("root/1"))
        assertFalse(frame.revealedPaths.contains("root"))
        assertNull(frame.infixReplacement)
    }

    @Test
    fun multiplicationRevealsProductAndReplacesInfix() {
        val frame = mixedTree().playbackFrame(3, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertEquals(listOf("9", "42"), frame.plates)
        assertEquals("42", frame.plates.last())
        assertTrue(frame.revealedPaths.contains("root/1"))
        assertFalse(frame.revealedPaths.contains("root"))
        assertEquals("42", frame.infixReplacement)
    }

    @Test
    fun additionLeavesOnePlate() {
        val frame = mixedTree().playbackFrame(4, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertEquals(listOf("51"), frame.plates)
        assertTrue(frame.revealedPaths.contains("root"))
        assertEquals("51", frame.infixReplacement)
    }

    @Test
    fun squareRootReplacesTheSinglePlate() {
        val tree = UnaryNode(OperatorKind.SQRT, ValueNode(9.0, "9"))
        val frame = tree.playbackFrame(1, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertEquals(listOf("3"), frame.plates)
        assertEquals("3", frame.infixReplacement)
        assertEquals(setOf("root/0", "root"), frame.revealedPaths)
    }

    @Test
    fun powerReducesInnerExponentFirst() {
        val tree = BinaryNode(
            OperatorKind.POW,
            ValueNode(2.0, "2"),
            BinaryNode(
                OperatorKind.POW,
                ValueNode(3.0, "3"),
                ValueNode(2.0, "2")
            )
        )
        val inner = tree.playbackFrame(3, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertEquals(listOf("2", "9"), inner.plates)
        val outer = tree.playbackFrame(4, NumericBase.DECIMAL, AngleMode.DEGREES)
        assertEquals(listOf("512"), outer.plates)
        assertEquals("512", outer.infixReplacement)
    }

    @Test
    fun tokenPhaseMarksPastCurrentAndAhead() {
        assertEquals(TokenPhase.REST, tokenPhase(0, null))
        assertEquals(TokenPhase.REST, tokenPhase(3, null))
        assertEquals(TokenPhase.REST, tokenPhase(4, null))
        assertEquals(TokenPhase.PAST, tokenPhase(0, 3))
        assertEquals(TokenPhase.CURRENT, tokenPhase(3, 3))
        assertEquals(TokenPhase.AHEAD, tokenPhase(4, 3))
    }

    private fun mixedTree(): ExpressionNode {
        return BinaryNode(
            OperatorKind.ADD,
            ValueNode(9.0, "9"),
            BinaryNode(
                OperatorKind.MUL,
                ValueNode(7.0, "7"),
                ValueNode(6.0, "6")
            )
        )
    }
}
