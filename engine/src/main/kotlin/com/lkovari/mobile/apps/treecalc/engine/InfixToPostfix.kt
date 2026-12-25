package com.lkovari.mobile.apps.treecalc.engine

object InfixToPostfix {
    fun convert(infix: List<Token>): List<Token> {
        return walk(infix).tokens
    }

    fun steps(infix: List<Token>): List<YardStep> {
        return walk(infix).steps
    }

    fun sourceIndices(infix: List<Token>): List<Int> {
        val output = ArrayDeque<Int>()
        val operators = ArrayDeque<YardMark>()
        for ((index, token) in infix.withIndex()) {
            when (token) {
                is Token.NumberLiteral -> output.addLast(index)
                is Token.OperatorToken -> {
                    while (operators.isNotEmpty()) {
                        val top = operators.last()
                        if (top is YardMark.Operator) {
                            val stacked = infix[top.index]
                            if (stacked is Token.OperatorToken && shouldPop(token.kind, stacked.kind)) {
                                operators.removeLast()
                                output.addLast(top.index)
                            } else {
                                break
                            }
                        } else {
                            break
                        }
                    }
                    operators.addLast(YardMark.Operator(index))
                }
                is Token.LeftParen -> operators.addLast(YardMark.Paren)
                is Token.RightParen -> {
                    var foundLeft = false
                    while (operators.isNotEmpty()) {
                        val top = operators.removeLast()
                        if (top is YardMark.Paren) {
                            foundLeft = true
                            break
                        }
                        if (top is YardMark.Operator) {
                            output.addLast(top.index)
                        }
                    }
                    if (!foundLeft) {
                        return emptyList()
                    }
                }
            }
        }
        while (operators.isNotEmpty()) {
            val top = operators.removeLast()
            if (top is YardMark.Paren) {
                return emptyList()
            }
            if (top is YardMark.Operator) {
                output.addLast(top.index)
            }
        }
        return output.toList()
    }

    private fun shouldPop(incoming: OperatorKind, stackTop: OperatorKind): Boolean {
        return postfixChain(incoming, stackTop) || precedencePop(incoming, stackTop)
    }

    private fun postfixChain(incoming: OperatorKind, stackTop: OperatorKind): Boolean {
        return incoming.isPostfixUnary() &&
            stackTop.isPostfixUnary() &&
            !precedencePop(incoming, stackTop)
    }

    private fun precedencePop(incoming: OperatorKind, stackTop: OperatorKind): Boolean {
        return if (incoming.associativity == Associativity.RIGHT) {
            stackTop.precedence > incoming.precedence
        } else {
            stackTop.precedence >= incoming.precedence
        }
    }

    private fun OperatorKind.isPostfixUnary(): Boolean {
        return arity == OperatorArity.UNARY && this != OperatorKind.NEG
    }

    private fun walk(infix: List<Token>): YardWalk {
        val formula = YardIncoming.Formula(infix.joinToString(" ") { token -> tokenSymbol(token) })
        val outputTokens = ArrayDeque<Token>()
        val outputSymbols = ArrayDeque<String>()
        val stack = ArrayDeque<StackMark>()
        val steps = ArrayList<YardStep>()
        var seenNumber = false

        fun plates(topPrecedence: Int?): List<YardPlate> {
            return stack.mapIndexed { index, mark ->
                val symbol = when (mark) {
                    is StackMark.Operator -> mark.token.kind.displaySymbol
                    is StackMark.Wall -> "("
                }
                val precedence = if (index == stack.lastIndex) topPrecedence else null
                YardPlate(symbol, precedence)
            }
        }

        fun emit(
            focus: Int?,
            focusPrecedence: Int?,
            topPrecedence: Int?,
            sentence: YardSentence,
            motion: YardMotion,
            incoming: YardIncoming = formula
        ) {
            steps.add(
                YardStep(
                    incoming = incoming,
                    focus = focus,
                    focusPrecedence = focusPrecedence,
                    stack = plates(topPrecedence),
                    output = outputSymbols.toList(),
                    sentence = sentence,
                    motion = motion
                )
            )
        }

        for ((index, token) in infix.withIndex()) {
            when (token) {
                is Token.NumberLiteral -> {
                    outputTokens.addLast(token)
                    outputSymbols.addLast(token.raw)
                    val first = !seenNumber
                    seenNumber = true
                    emit(index, null, null, YardSentence.NumberToOutput(first), YardMotion.TO_OUTPUT)
                }
                is Token.LeftParen -> {
                    stack.addLast(StackMark.Wall)
                    emit(index, null, null, YardSentence.LeftParenWall, YardMotion.TO_STACK)
                }
                is Token.RightParen -> {
                    var firstPull = true
                    while (stack.isNotEmpty()) {
                        when (val top = stack.last()) {
                            is StackMark.Wall -> break
                            is StackMark.Operator -> {
                                stack.removeLast()
                                outputTokens.addLast(top.token)
                                val symbol = top.token.kind.displaySymbol
                                outputSymbols.addLast(symbol)
                                emit(
                                    index,
                                    null,
                                    null,
                                    YardSentence.PullToWall(symbol, firstPull),
                                    YardMotion.TO_OUTPUT
                                )
                                firstPull = false
                            }
                        }
                    }
                    when (stack.lastOrNull()) {
                        is StackMark.Wall -> stack.removeLast()
                        else -> throw CalculatorException(
                            ErrorKind.UNBALANCED_PARENTHESES,
                            "Unbalanced parenthesis! Missing left parenthesis"
                        )
                    }
                    emit(index, null, null, YardSentence.ParenthesesVanish, YardMotion.VANISH)
                }
                is Token.OperatorToken -> {
                    var compared = false
                    val strict = token.kind.associativity == Associativity.RIGHT
                    while (stack.isNotEmpty()) {
                        val top = stack.last()
                        if (top !is StackMark.Operator) {
                            break
                        }
                        compared = true
                        if (shouldPop(token.kind, top.token.kind)) {
                            emit(
                                index,
                                token.kind.precedence,
                                top.token.kind.precedence,
                                YardSentence.ComparePop(
                                    waiting = top.token.kind.displaySymbol,
                                    waitingPrecedence = top.token.kind.precedence,
                                    incoming = token.kind.displaySymbol,
                                    incomingPrecedence = token.kind.precedence,
                                    strict = strict,
                                    chain = postfixChain(token.kind, top.token.kind)
                                ),
                                YardMotion.NONE
                            )
                            stack.removeLast()
                            outputTokens.addLast(top.token)
                            outputSymbols.addLast(top.token.kind.displaySymbol)
                            emit(
                                index,
                                null,
                                null,
                                YardSentence.WriteOut(top.token.kind.displaySymbol, also = false),
                                YardMotion.TO_OUTPUT
                            )
                        } else {
                            emit(
                                index,
                                token.kind.precedence,
                                top.token.kind.precedence,
                                YardSentence.CompareStay(
                                    waiting = top.token.kind.displaySymbol,
                                    waitingPrecedence = top.token.kind.precedence,
                                    incoming = token.kind.displaySymbol,
                                    incomingPrecedence = token.kind.precedence,
                                    strict = strict
                                ),
                                YardMotion.NONE
                            )
                            break
                        }
                    }
                    stack.addLast(StackMark.Operator(token))
                    if (compared) {
                        emit(
                            index,
                            null,
                            token.kind.precedence,
                            YardSentence.PushOnTop(token.kind.displaySymbol),
                            YardMotion.TO_STACK
                        )
                    } else if (stack.size == 1) {
                        emit(index, null, null, YardSentence.PushOntoEmpty, YardMotion.TO_STACK)
                    } else {
                        emit(
                            index,
                            null,
                            null,
                            YardSentence.PushOnTop(token.kind.displaySymbol),
                            YardMotion.TO_STACK
                        )
                    }
                }
            }
        }
        var drained = false
        while (stack.isNotEmpty()) {
            when (val top = stack.removeLast()) {
                is StackMark.Wall -> throw CalculatorException(
                    ErrorKind.UNBALANCED_PARENTHESES,
                    "Unbalanced parenthesis! Missing right parenthesis"
                )
                is StackMark.Operator -> {
                    outputTokens.addLast(top.token)
                    outputSymbols.addLast(top.token.kind.displaySymbol)
                    val sentence = if (!drained) {
                        YardSentence.DrainTopFirst
                    } else {
                        YardSentence.WriteOut(top.token.kind.displaySymbol, also = true)
                    }
                    drained = true
                    emit(
                        null,
                        null,
                        null,
                        sentence,
                        YardMotion.TO_OUTPUT,
                        YardIncoming.End
                    )
                }
            }
        }
        return YardWalk(outputTokens.toList(), steps.toList())
    }

    private fun tokenSymbol(token: Token): String {
        return when (token) {
            is Token.NumberLiteral -> token.raw
            is Token.OperatorToken -> token.kind.displaySymbol
            is Token.LeftParen -> "("
            is Token.RightParen -> ")"
        }
    }
}

private data class YardWalk(
    val tokens: List<Token>,
    val steps: List<YardStep>
)

private sealed class StackMark {
    data class Operator(val token: Token.OperatorToken) : StackMark()
    data object Wall : StackMark()
}

private sealed class YardMark {
    data class Operator(val index: Int) : YardMark()
    data object Paren : YardMark()
}
