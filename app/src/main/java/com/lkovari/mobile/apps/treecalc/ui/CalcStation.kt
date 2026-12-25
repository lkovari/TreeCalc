package com.lkovari.mobile.apps.treecalc.ui

internal enum class CalcStation {
    CALCULATOR,
    YARD,
    TREE
}

internal fun calcStation(page: Int): CalcStation {
    return when (page.mod(3)) {
        0 -> CalcStation.CALCULATOR
        1 -> CalcStation.YARD
        else -> CalcStation.TREE
    }
}

internal fun pagerStartPage(): Int {
    val middle = Int.MAX_VALUE / 2
    return middle - (middle % 3)
}
