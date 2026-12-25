package com.lkovari.mobile.apps.treecalc.engine

data class YardStep(
    val incoming: YardIncoming,
    val focus: Int?,
    val focusPrecedence: Int?,
    val stack: List<YardPlate>,
    val output: List<String>,
    val sentence: YardSentence,
    val motion: YardMotion
)

data class YardPlate(
    val symbol: String,
    val precedence: Int? = null
)

sealed class YardIncoming {
    data class Formula(val text: String) : YardIncoming()
    data object End : YardIncoming()
}

enum class YardMotion {
    NONE,
    TO_STACK,
    TO_OUTPUT,
    VANISH
}

sealed class YardSentence {
    data class NumberToOutput(val first: Boolean) : YardSentence()
    data object PushOntoEmpty : YardSentence()
    data class PushOnTop(val symbol: String) : YardSentence()
    data class CompareStay(
        val waiting: String,
        val waitingPrecedence: Int,
        val incoming: String,
        val incomingPrecedence: Int,
        val strict: Boolean
    ) : YardSentence()
    data class ComparePop(
        val waiting: String,
        val waitingPrecedence: Int,
        val incoming: String,
        val incomingPrecedence: Int,
        val strict: Boolean,
        val chain: Boolean = false
    ) : YardSentence()
    data class WriteOut(val symbol: String, val also: Boolean) : YardSentence()
    data object DrainTopFirst : YardSentence()
    data object LeftParenWall : YardSentence()
    data class PullToWall(val symbol: String, val first: Boolean) : YardSentence()
    data object ParenthesesVanish : YardSentence()
}
