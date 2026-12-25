package com.lkovari.mobile.apps.treecalc.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CalcStationTest {
    @Test
    fun stationsFollowTheProcessingOrder() {
        val start = pagerStartPage()
        assertEquals(0, start.mod(3))
        assertEquals(CalcStation.CALCULATOR, calcStation(start))
        assertEquals(CalcStation.YARD, calcStation(start + 1))
        assertEquals(CalcStation.TREE, calcStation(start + 2))
        assertEquals(CalcStation.CALCULATOR, calcStation(start + 3))
        assertEquals(CalcStation.TREE, calcStation(start - 1))
    }
}
