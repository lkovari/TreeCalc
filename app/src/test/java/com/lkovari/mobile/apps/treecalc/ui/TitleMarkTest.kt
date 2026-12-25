package com.lkovari.mobile.apps.treecalc.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleMarkTest {
    @Test
    fun calculatorMarkUnderlinesTheEnglishWord() {
        val title = titleWithUnderline("Expression Tree Calculator", "Calculator")
        assertEquals("Calculator", underlined(title))
    }

    @Test
    fun treeMarkUnderlinesTheEnglishPhrase() {
        val title = titleWithUnderline("Expression Tree Calculator", "Expression Tree")
        assertEquals("Expression Tree", underlined(title))
    }

    @Test
    fun calculatorMarkUnderlinesTheHungarianWord() {
        val title = titleWithUnderline("Kifejezésfa-számológép", "számológép")
        assertEquals("számológép", underlined(title))
    }

    @Test
    fun treeMarkUnderlinesTheHungarianWord() {
        val title = titleWithUnderline("Kifejezésfa-számológép", "Kifejezésfa")
        assertEquals("Kifejezésfa", underlined(title))
    }

    @Test
    fun missingPhraseLeavesTheTitlePlain() {
        val title = titleWithUnderline("Expression Tree Calculator", null)
        assertTrue(title.spanStyles.isEmpty())
    }

    private fun underlined(title: AnnotatedString): String {
        val span = title.spanStyles.single()
        assertEquals(TextDecoration.Underline, span.item.textDecoration)
        return title.text.substring(span.start, span.end)
    }
}
