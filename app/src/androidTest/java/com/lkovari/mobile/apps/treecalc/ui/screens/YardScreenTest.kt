package com.lkovari.mobile.apps.treecalc.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lkovari.mobile.apps.treecalc.engine.BinaryNode
import com.lkovari.mobile.apps.treecalc.engine.EvaluationResult
import com.lkovari.mobile.apps.treecalc.engine.NumericBase
import com.lkovari.mobile.apps.treecalc.engine.OperatorKind
import com.lkovari.mobile.apps.treecalc.engine.Token
import com.lkovari.mobile.apps.treecalc.engine.ValueNode
import com.lkovari.mobile.apps.treecalc.ui.PageIndicator
import com.lkovari.mobile.apps.treecalc.ui.theme.TreeCalcTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YardScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ninePlusSevenTimesSixStepsOneOperationAtATime() {
        composeRule.setContent {
            TreeCalcTheme(darkTheme = false) {
                YardScreen(state = mixedState(), stepByStep = true)
            }
        }
        next()
        composeRule.onNodeWithText("input of the expression tree").assertIsDisplayed()
        composeRule.onNodeWithTag("yard.incoming").assertTextEquals("9 + 7 × 6")
        composeRule.onNodeWithContentDescription("Expression highlight: 9").assertIsDisplayed()
        composeRule.onNodeWithTag("yard.output").assertTextEquals("9")
        composeRule.onNodeWithTag("yard.sentence").assertTextEquals("The number goes straight to the output.")
        next()
        composeRule.onNodeWithText("+").assertIsDisplayed()
        composeRule.onNodeWithTag("yard.sentence").assertTextEquals("It goes onto an empty stack.")
        composeRule.onNodeWithTag("yard.output").assertTextEquals("9")
        next()
        next()
        composeRule.onNodeWithTag("yard.sentence").assertTextEquals(
            "The precedence of + is 11, and of × is 12. 11 does not reach 12, so + stays."
        )
        composeRule.onNodeWithTag("yard.stack").assertTextContains("+₁₁")
        composeRule.onNodeWithContentDescription("Stack top: +₁₁").assertIsDisplayed()
        composeRule.onNodeWithTag("yard.incoming").assertTextEquals("9 + 7 ×₁₂ 6")
        composeRule.onNodeWithContentDescription("Expression highlight: ×₁₂").assertIsDisplayed()
        composeRule.onNodeWithTag("yard.output").assertTextEquals("9, 7")
        next()
        composeRule.onNodeWithTag("yard.stack").assertTextContains("×₁₂")
        composeRule.onNodeWithContentDescription("Stack top: ×₁₂").assertIsDisplayed()
        composeRule.onNodeWithTag("yard.stack").assertTextContains("+")
        composeRule.onNodeWithText("+₁₁").assertDoesNotExist()
        next()
        next()
        next()
        composeRule.onNodeWithTag("yard.output").assertTextEquals("9, 7, 6, ×, +")
        composeRule.onNodeWithTag("yard.stack").assertTextEquals("empty")
        composeRule.onNodeWithTag("yard.incoming").assertTextEquals("9 + 7 × 6")
        composeRule.onNodeWithContentDescription("Expression highlight: 9").assertDoesNotExist()
        composeRule.onNodeWithTag("yard.sentence").assertTextEquals("+ is written out too.")
    }

    @Test
    fun treeDoesNotGrowHere() {
        composeRule.setContent {
            TreeCalcTheme(darkTheme = false) {
                YardScreen(state = mixedState(), stepByStep = true)
            }
        }
        composeRule.onNodeWithContentDescription("Tree node: +", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Expression tree").assertDoesNotExist()
    }

    @Test
    fun playIsDisabledWithoutTokens() {
        composeRule.setContent {
            TreeCalcTheme(darkTheme = false) {
                YardScreen(
                    state = EvaluationResult(
                        display = "0",
                        expression = "",
                        postfix = "",
                        tree = null,
                        base = NumericBase.DECIMAL,
                        errorKind = null,
                        memorySet = false,
                        afterEquals = false
                    ),
                    stepByStep = true
                )
            }
        }
        composeRule.onNodeWithTag("yard.playback").assertIsNotEnabled()
        composeRule.onNodeWithText("Evaluate an expression with = to see the conversion.").assertIsDisplayed()
    }

    @Test
    fun unbalancedTokensDoNotCrash() {
        composeRule.setContent {
            TreeCalcTheme(darkTheme = false) {
                YardScreen(
                    state = EvaluationResult(
                        display = "0",
                        expression = ")",
                        postfix = "",
                        tree = null,
                        base = NumericBase.DECIMAL,
                        errorKind = null,
                        memorySet = false,
                        afterEquals = false,
                        infixTokens = listOf(Token.RightParen)
                    ),
                    stepByStep = true
                )
            }
        }
        composeRule.onNodeWithTag("yard.playback").assertIsNotEnabled()
        composeRule.onNodeWithText("Evaluate an expression with = to see the conversion.").assertIsDisplayed()
    }

    @Test
    fun pageIndicatorHasThreeStations() {
        composeRule.setContent {
            TreeCalcTheme(darkTheme = false) {
                Column {
                    PageIndicator(selectedIndex = 0)
                    PageIndicator(selectedIndex = 1)
                    PageIndicator(selectedIndex = 2)
                }
            }
        }
        composeRule.onNodeWithContentDescription("Calculator page").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Conversion page").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Expression tree page").assertIsDisplayed()
    }

    private fun next() {
        composeRule.onNodeWithTag("yard.playback").performClick()
    }

    private fun mixedState(): EvaluationResult {
        val infix = listOf(
            Token.NumberLiteral("9"),
            Token.OperatorToken(OperatorKind.ADD),
            Token.NumberLiteral("7"),
            Token.OperatorToken(OperatorKind.MUL),
            Token.NumberLiteral("6")
        )
        return EvaluationResult(
            display = "51",
            expression = "9 + 7 × 6",
            postfix = "9, 7, 6, ×, +",
            postfixTokens = listOf("9", "7", "6", "×", "+"),
            tree = BinaryNode(
                OperatorKind.ADD,
                ValueNode(9.0, "9"),
                BinaryNode(
                    OperatorKind.MUL,
                    ValueNode(7.0, "7"),
                    ValueNode(6.0, "6")
                )
            ),
            base = NumericBase.DECIMAL,
            errorKind = null,
            memorySet = false,
            afterEquals = true,
            infixTokens = infix
        )
    }
}
