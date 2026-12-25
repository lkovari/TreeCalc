package com.lkovari.mobile.apps.treecalc.engine

sealed class StackAction {
    data class PushValue(val raw: String) : StackAction()
    data class ApplyUnary(
        val operator: OperatorKind,
        val operand: String,
        val result: String
    ) : StackAction()
    data class ApplyBinary(
        val operator: OperatorKind,
        val left: String,
        val right: String,
        val result: String
    ) : StackAction()
}

data class EvaluationStep(
    val action: StackAction,
    val stack: List<String>,
    val plates: List<String> = emptyList()
)

data class PlaybackFrame(
    val revealedPaths: Set<String>,
    val plates: List<String>,
    val infixReplacement: String?
)

enum class TokenPhase {
    REST,
    PAST,
    CURRENT,
    AHEAD
}

fun tokenPhase(tokenIndex: Int, selected: Int?): TokenPhase {
    val current = selected ?: return TokenPhase.REST
    return when {
        tokenIndex < current -> TokenPhase.PAST
        tokenIndex == current -> TokenPhase.CURRENT
        else -> TokenPhase.AHEAD
    }
}

fun ExpressionNode.playbackFrame(
    index: Int?,
    base: NumericBase,
    angleMode: AngleMode
): PlaybackFrame {
    if (index == null || index < 0) {
        return PlaybackFrame(emptySet(), emptyList(), null)
    }
    val steps = evaluationSteps(base, angleMode)
    if (index >= steps.size) {
        return PlaybackFrame(emptySet(), emptyList(), null)
    }
    val revealed = mutableSetOf<String>()
    var cursor = 0
    while (cursor <= index) {
        val path = pathForPostOrderIndex(cursor)
        if (path != null) {
            revealed.add(path)
        }
        cursor += 1
    }
    val step = steps[index]
    val replacement = if (step.action is StackAction.PushValue) {
        null
    } else {
        postOrderNodes()[index].valueText(base, angleMode)
    }
    return PlaybackFrame(
        revealedPaths = revealed,
        plates = step.plates,
        infixReplacement = replacement
    )
}

fun ExpressionNode.evaluationSteps(base: NumericBase, angleMode: AngleMode): List<EvaluationStep> {
    val stack = ArrayDeque<ExpressionNode>()
    val steps = mutableListOf<EvaluationStep>()
    for (node in postOrderNodes()) {
        val action = when (node) {
            is ValueNode -> {
                stack.addLast(node)
                StackAction.PushValue(node.raw)
            }
            is UnaryNode -> {
                val operand = node.operand.displayLabel(base, angleMode)
                stack.removeLast()
                stack.addLast(node)
                StackAction.ApplyUnary(
                    operator = node.operator,
                    operand = operand,
                    result = node.displayLabel(base, angleMode)
                )
            }
            is BinaryNode -> {
                val left = node.left.displayLabel(base, angleMode)
                val right = node.right.displayLabel(base, angleMode)
                stack.removeLast()
                stack.removeLast()
                stack.addLast(node)
                StackAction.ApplyBinary(
                    operator = node.operator,
                    left = left,
                    right = right,
                    result = node.displayLabel(base, angleMode)
                )
            }
        }
        steps.add(
            EvaluationStep(
                action = action,
                stack = stack.map { item -> item.displayLabel(base, angleMode) },
                plates = stack.map { item -> item.valueText(base, angleMode) }
            )
        )
    }
    return steps
}
