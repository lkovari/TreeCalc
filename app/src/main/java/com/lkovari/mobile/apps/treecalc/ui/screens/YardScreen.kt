package com.lkovari.mobile.apps.treecalc.ui.screens

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lkovari.mobile.apps.treecalc.R
import com.lkovari.mobile.apps.treecalc.engine.CalculatorException
import com.lkovari.mobile.apps.treecalc.engine.EvaluationResult
import com.lkovari.mobile.apps.treecalc.engine.InfixToPostfix
import com.lkovari.mobile.apps.treecalc.engine.PostfixPlayback
import com.lkovari.mobile.apps.treecalc.engine.Token
import com.lkovari.mobile.apps.treecalc.engine.YardPlate
import com.lkovari.mobile.apps.treecalc.engine.YardSentence
import com.lkovari.mobile.apps.treecalc.engine.YardStep
import com.lkovari.mobile.apps.treecalc.ui.components.GlossKey
import com.lkovari.mobile.apps.treecalc.ui.components.KeyVisual
import com.lkovari.mobile.apps.treecalc.ui.rememberAdaptiveMetrics
import com.lkovari.mobile.apps.treecalc.ui.theme.LocalTreeCalcPalette
import com.lkovari.mobile.apps.treecalc.ui.theme.pastelScreenBrush
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val PlaybackControlScale = 0.75f
private val PlaybackButtonHeight = 24.dp
private val PlaybackButtonWidth = 72.dp

@Composable
fun YardScreen(
    state: EvaluationResult,
    modifier: Modifier = Modifier,
    stepByStep: Boolean? = null
) {
    val palette = LocalTreeCalcPalette.current
    val metrics = rememberAdaptiveMetrics()
    val steps = remember(state.infixTokens) { yardStepsOrEmpty(state.infixTokens) }
    val animationsDisabled = rememberAnimationsDisabled()
    var playbackIndex by rememberSaveable(state.expression, state.postfix) { mutableIntStateOf(-1) }
    var playbackRunning by rememberSaveable(state.expression, state.postfix) { mutableStateOf(false) }
    var userStep by rememberSaveable { mutableStateOf(false) }
    val stepped = stepByStep ?: (userStep || animationsDisabled)
    val switchEnabled = stepByStep == null && !animationsDisabled
    val selectedIndex = playbackIndex.takeIf { index -> index >= 0 }
    val stepCount = steps.size
    fun applyPlayback(next: PostfixPlayback) {
        playbackIndex = next.index ?: -1
        playbackRunning = next.running
    }
    LaunchedEffect(playbackRunning, playbackIndex, stepCount, stepped) {
        if (!playbackRunning || stepped) {
            return@LaunchedEffect
        }
        delay(700)
        applyPlayback(PostfixPlayback(selectedIndex, true).tick(stepCount))
    }
    val onLastStep = stepped && selectedIndex != null && selectedIndex == stepCount - 1
    val playbackEnabled = stepCount > 0 && !onLastStep
    val playbackLabel = when {
        !stepped && playbackRunning -> stringResource(R.string.playback_pause)
        stepped && selectedIndex != null -> stringResource(R.string.playback_next)
        else -> stringResource(R.string.playback_play)
    }
    val showStop = stepped && selectedIndex != null
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(pastelScreenBrush(palette)),
        contentAlignment = Alignment.TopCenter
    ) {
        val bandMin = metrics.chipHeight + metrics.displayPadding * 2
        val formulaMax = (maxHeight * 0.25f).coerceAtLeast(bandMin)
        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
                .padding(horizontal = metrics.screenPadding, vertical = 8.dp)
        ) {
            YardControls(
                stepped = stepped,
                switchEnabled = switchEnabled,
                showStop = showStop,
                playbackLabel = playbackLabel,
                playbackEnabled = playbackEnabled,
                onStep = { checked ->
                    userStep = checked
                    if (checked) {
                        applyPlayback(PostfixPlayback(selectedIndex, false))
                    }
                },
                onStop = {
                    applyPlayback(PostfixPlayback(selectedIndex, playbackRunning).stop())
                },
                onPlay = {
                    val playback = PostfixPlayback(selectedIndex, playbackRunning)
                    val next = if (stepped) {
                        playback.step(stepCount)
                    } else {
                        playback.toggle(stepCount, false)
                    }
                    applyPlayback(next)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (steps.isEmpty()) {
                Text(
                    text = stringResource(R.string.yard_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            } else {
                val step = selectedIndex?.let { index -> steps.getOrNull(index) }
                YardBeat(
                    step = step,
                    tokens = state.infixTokens,
                    formulaMax = formulaMax,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

internal fun precedenceSubscript(value: Int): String {
    val digits = "₀₁₂₃₄₅₆₇₈₉"
    return value.toString().map { character ->
        val index = character - '0'
        if (index in digits.indices) digits[index] else character
    }.joinToString("")
}

@Composable
private fun YardControls(
    stepped: Boolean,
    switchEnabled: Boolean,
    showStop: Boolean,
    playbackLabel: String,
    playbackEnabled: Boolean,
    onStep: (Boolean) -> Unit,
    onStop: () -> Unit,
    onPlay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                Switch(
                    checked = stepped,
                    onCheckedChange = onStep,
                    enabled = switchEnabled,
                    modifier = Modifier
                        .scaledTo(PlaybackControlScale)
                        .testTag("yard.step")
                )
            }
            Text(
                text = stringResource(R.string.step_by_step),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showStop) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                GlossKey(
                    label = stringResource(R.string.playback_stop),
                    visual = KeyVisual.ACTION,
                    enabled = true,
                    selected = false,
                    onClick = onStop,
                    modifier = Modifier
                        .height(PlaybackButtonHeight)
                        .width(PlaybackButtonWidth),
                    fontSize = 11.sp,
                    testTag = "yard.playback.stop"
                )
            }
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            GlossKey(
                label = playbackLabel,
                visual = KeyVisual.ACTION,
                enabled = playbackEnabled,
                selected = false,
                onClick = onPlay,
                modifier = Modifier
                    .height(PlaybackButtonHeight)
                    .width(PlaybackButtonWidth),
                fontSize = 11.sp,
                testTag = "yard.playback"
            )
        }
    }
}

@Composable
private fun YardBeat(
    step: YardStep?,
    tokens: List<Token>,
    formulaMax: Dp,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        IncomingExpression(step = step, tokens = tokens, formulaMax = formulaMax)
        Spacer(modifier = Modifier.height(8.dp))
        OutputExpression(step = step, formulaMax = formulaMax)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.yard_stack),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        OperatorStack(
            step = step,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = step?.sentence?.sentenceText() ?: "—",
            modifier = Modifier.testTag("yard.sentence"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun OutputExpression(step: YardStep?, formulaMax: Dp) {
    val palette = LocalTreeCalcPalette.current
    val metrics = rememberAdaptiveMetrics()
    val bandMin = metrics.chipHeight + metrics.displayPadding * 2
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.yard_output),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.yard_output_role),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = bandMin, max = formulaMax),
        shape = RoundedCornerShape(metrics.displayCorner),
        color = palette.displaySurface,
        shadowElevation = metrics.keyElevation,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(metrics.displayPadding)
        ) {
            Text(
                text = outputText(step),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("yard.output"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                softWrap = true
            )
        }
    }
}

@Composable
private fun OperatorStack(step: YardStep?, modifier: Modifier = Modifier) {
    val palette = LocalTreeCalcPalette.current
    val metrics = rememberAdaptiveMetrics()
    val plates = step?.stack.orEmpty()
    val scroll = rememberScrollState()
    val bandMin = metrics.chipHeight + metrics.displayPadding * 2
    LaunchedEffect(plates) {
        scroll.scrollTo(0)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = bandMin),
        shape = RoundedCornerShape(metrics.displayCorner),
        color = palette.displaySurface,
        shadowElevation = metrics.keyElevation,
        tonalElevation = 0.dp
    ) {
        if (plates.isEmpty()) {
            Text(
                text = stringResource(R.string.yard_empty_band),
                modifier = Modifier
                    .padding(metrics.displayPadding)
                    .testTag("yard.stack"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        } else {
            val top = plates.last()
            val topLabel = plateLabel(top.symbol, top.precedence)
            val topDescription = stringResource(R.string.cd_stack_top, topLabel)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(metrics.displayPadding)
                    .semantics(mergeDescendants = true) {
                        contentDescription = topDescription
                    }
                    .testTag("yard.stack"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (index in plates.indices.reversed()) {
                    val plate = plates[index]
                    StackPlate(
                        label = plateLabel(plate.symbol, plate.precedence),
                        top = index == plates.lastIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun StackPlate(label: String, top: Boolean) {
    val palette = LocalTreeCalcPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = if (top) palette.badgeFill else palette.chipIdle,
        border = BorderStroke(
            width = if (top) 2.dp else 1.dp,
            color = if (top) palette.operandRing else palette.chipIdleBorder
        ),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1
        )
    }
}

@Composable
private fun IncomingExpression(step: YardStep?, tokens: List<Token>, formulaMax: Dp) {
    val palette = LocalTreeCalcPalette.current
    val metrics = rememberAdaptiveMetrics()
    val formula = tokens.joinToString(" ") { token -> tokenSymbol(token) }
    val ranges = tokenRanges(tokens)
    val focus = step?.focus
    val range = focus?.let { index -> ranges.getOrNull(index) }
    val highlighted = if (range == null) {
        null
    } else {
        val raw = formula.substring(range.first, range.last + 1)
        val precedence = step?.focusPrecedence
        if (precedence == null) raw else plateLabel(raw, precedence)
    }
    val styled = buildAnnotatedString {
        if (range == null || highlighted == null) {
            append(formula)
        } else {
            append(formula.substring(0, range.first))
            withStyle(
                SpanStyle(
                    background = palette.badgeFill,
                    color = MaterialTheme.colorScheme.onBackground
                )
            ) {
                append(highlighted)
            }
            if (range.last + 1 < formula.length) {
                append(formula.substring(range.last + 1))
            }
        }
    }
    val highlightDescription = highlighted?.let { slice ->
        stringResource(R.string.cd_expression_highlight, slice)
    }
    Text(
        text = stringResource(R.string.yard_incoming),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(2.dp))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = metrics.chipHeight + metrics.displayPadding * 2, max = formulaMax),
        shape = RoundedCornerShape(metrics.displayCorner),
        color = palette.displaySurface,
        shadowElevation = metrics.keyElevation,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(metrics.displayPadding)
        ) {
            Text(
                text = styled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("yard.incoming")
                    .semantics {
                        if (highlightDescription != null) {
                            contentDescription = highlightDescription
                        }
                    },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                softWrap = true
            )
        }
    }
}

private fun tokenRanges(tokens: List<Token>): List<IntRange> {
    val ranges = ArrayList<IntRange>(tokens.size)
    var cursor = 0
    for ((index, token) in tokens.withIndex()) {
        if (index > 0) {
            cursor += 1
        }
        val text = tokenSymbol(token)
        if (text.isEmpty()) {
            return emptyList()
        }
        val start = cursor
        val end = cursor + text.length - 1
        ranges.add(start..end)
        cursor = end + 1
    }
    return ranges
}

@Composable
private fun outputText(step: YardStep?): String {
    val empty = stringResource(R.string.yard_empty_band)
    if (step == null || step.output.isEmpty()) {
        return empty
    }
    return step.output.joinToString(", ")
}

private fun plateLabel(symbol: String, precedence: Int?): String {
    if (precedence == null) {
        return symbol
    }
    return symbol + precedenceSubscript(precedence)
}

private fun tokenSymbol(token: Token): String {
    return when (token) {
        is Token.NumberLiteral -> token.raw
        is Token.OperatorToken -> token.kind.displaySymbol
        is Token.LeftParen -> "("
        is Token.RightParen -> ")"
    }
}

@Composable
private fun YardSentence.sentenceText(): String {
    return when (this) {
        is YardSentence.NumberToOutput -> stringResource(
            if (first) R.string.yard_number_first else R.string.yard_number
        )
        is YardSentence.PushOntoEmpty -> stringResource(R.string.yard_push_empty)
        is YardSentence.PushOnTop -> stringResource(R.string.yard_push_top, symbol)
        is YardSentence.CompareStay -> stringResource(
            if (strict) R.string.yard_stay_strict else R.string.yard_stay,
            waiting,
            waitingPrecedence,
            incoming,
            incomingPrecedence
        )
        is YardSentence.ComparePop -> if (chain) {
            stringResource(R.string.yard_pop_chain, waiting, incoming)
        } else {
            stringResource(
                if (strict) R.string.yard_pop_strict else R.string.yard_pop,
                waiting,
                waitingPrecedence,
                incoming,
                incomingPrecedence
            )
        }
        is YardSentence.WriteOut -> stringResource(
            if (also) R.string.yard_write_also else R.string.yard_write,
            symbol
        )
        is YardSentence.DrainTopFirst -> stringResource(R.string.yard_drain)
        is YardSentence.LeftParenWall -> stringResource(R.string.yard_wall)
        is YardSentence.PullToWall -> if (first) {
            stringResource(R.string.yard_pull)
        } else {
            stringResource(R.string.yard_write_also, symbol)
        }
        is YardSentence.ParenthesesVanish -> stringResource(R.string.yard_vanish)
    }
}

private fun yardStepsOrEmpty(tokens: List<Token>): List<YardStep> {
    return try {
        InfixToPostfix.steps(tokens)
    } catch (ignored: CalculatorException) {
        emptyList()
    }
}

@Composable
private fun rememberAnimationsDisabled(): Boolean {
    val context = LocalContext.current
    return remember {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }
}

private fun Modifier.scaledTo(scale: Float): Modifier {
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val width = (placeable.width * scale).roundToInt()
        val height = (placeable.height * scale).roundToInt()
        layout(width, height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}
