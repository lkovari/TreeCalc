package com.lkovari.mobile.apps.treecalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lkovari.mobile.apps.treecalc.R
import com.lkovari.mobile.apps.treecalc.settings.ThemeMode
import com.lkovari.mobile.apps.treecalc.ui.screens.AboutScreen
import com.lkovari.mobile.apps.treecalc.ui.screens.CalculatorScreen
import com.lkovari.mobile.apps.treecalc.ui.screens.ExpressionTreeScreen
import com.lkovari.mobile.apps.treecalc.ui.screens.HelpScreen
import com.lkovari.mobile.apps.treecalc.ui.screens.YardScreen
import com.lkovari.mobile.apps.treecalc.ui.theme.LocalTreeCalcPalette
import com.lkovari.mobile.apps.treecalc.ui.theme.pastelScreenBrush
import com.lkovari.mobile.apps.treecalc.viewmodel.CalculatorViewModel

private enum class OverlayScreen {
    NONE,
    ABOUT,
    HELP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeCalcApp(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    calculatorViewModel: CalculatorViewModel = viewModel()
) {
    val state by calculatorViewModel.state.collectAsStateWithLifecycle()
    val palette = LocalTreeCalcPalette.current
    val metrics = rememberAdaptiveMetrics()
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
    var menuOpen by remember { mutableStateOf(false) }
    var themeMenuOpen by remember { mutableStateOf(false) }

    when (overlay) {
        OverlayScreen.ABOUT -> AboutScreen(onBack = { overlay = OverlayScreen.NONE })
        OverlayScreen.HELP -> HelpScreen(onBack = { overlay = OverlayScreen.NONE })
        OverlayScreen.NONE -> {
            val pagerState = rememberPagerState(initialPage = pagerStartPage(), pageCount = { Int.MAX_VALUE })
            val station = calcStation(pagerState.currentPage)
            Scaffold(
                topBar = {
                    TopAppBar(
                        expandedHeight = if (station == CalcStation.YARD) 80.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                        title = {
                            val title = stringResource(R.string.screen_calculator)
                            val mark = when (station) {
                                CalcStation.CALCULATOR -> stringResource(R.string.screen_mark_calculator)
                                CalcStation.TREE -> stringResource(R.string.screen_mark_tree)
                                CalcStation.YARD -> null
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                FittingTitle(
                                    text = title,
                                    color = palette.titleAccent,
                                    maxSize = metrics.titleSize,
                                    underline = mark
                                )
                                if (station == CalcStation.YARD) {
                                    Text(
                                        text = stringResource(R.string.screen_yard),
                                        color = palette.titleAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.Underline
                                        )
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.cd_menu)
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_about)) },
                                    onClick = {
                                        menuOpen = false
                                        overlay = OverlayScreen.ABOUT
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_help)) },
                                    onClick = {
                                        menuOpen = false
                                        overlay = OverlayScreen.HELP
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_theme)) },
                                    onClick = {
                                        menuOpen = false
                                        themeMenuOpen = true
                                    }
                                )
                            }
                            DropdownMenu(expanded = themeMenuOpen, onDismissRequest = { themeMenuOpen = false }) {
                                ThemeMenuItem(stringResource(R.string.theme_auto), themeMode == ThemeMode.AUTO) {
                                    onThemeMode(ThemeMode.AUTO)
                                    themeMenuOpen = false
                                }
                                ThemeMenuItem(stringResource(R.string.theme_light), themeMode == ThemeMode.LIGHT) {
                                    onThemeMode(ThemeMode.LIGHT)
                                    themeMenuOpen = false
                                }
                                ThemeMenuItem(stringResource(R.string.theme_dark), themeMode == ThemeMode.DARK) {
                                    onThemeMode(ThemeMode.DARK)
                                    themeMenuOpen = false
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = palette.screenWashTop,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                },
                containerColor = palette.screenWashTop
            ) { inner ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .background(pastelScreenBrush(palette))
                ) {
                    PageIndicator(
                        selectedIndex = when (station) {
                            CalcStation.CALCULATOR -> 0
                            CalcStation.YARD -> 1
                            CalcStation.TREE -> 2
                        }
                    )
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        beyondViewportPageCount = 1
                    ) { page ->
                        when (calcStation(page)) {
                            CalcStation.CALCULATOR -> CalculatorScreen(
                                state = state,
                                onKey = { key -> calculatorViewModel.press(key) },
                                onBase = { base -> calculatorViewModel.setBase(base) }
                            )
                            CalcStation.YARD -> YardScreen(state = state)
                            CalcStation.TREE -> ExpressionTreeScreen(state = state)
                        }
                    }
                }
            }
        }
    }
}

internal fun titleWithUnderline(text: String, phrase: String?): AnnotatedString {
    if (phrase.isNullOrEmpty()) {
        return AnnotatedString(text)
    }
    val start = text.indexOf(phrase)
    if (start < 0) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        addStyle(
            SpanStyle(textDecoration = TextDecoration.Underline),
            start,
            start + phrase.length
        )
    }
}

@Composable
internal fun FittingTitle(
    text: String,
    color: Color,
    maxSize: TextUnit,
    modifier: Modifier = Modifier,
    underline: String? = null,
    onOverflow: (Boolean) -> Unit = {}
) {
    val base = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val floor = 12.sp
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val available = constraints.maxWidth
        var size = maxSize
        if (available > 0 && available < Int.MAX_VALUE) {
            while (size.value > floor.value) {
                val measured = measurer.measure(
                    text = AnnotatedString(text),
                    style = base.copy(fontSize = size),
                    overflow = TextOverflow.Clip,
                    softWrap = false,
                    maxLines = 1
                )
                if (measured.size.width <= available) {
                    break
                }
                size = (size.value - 0.5f).sp
            }
        }
        Text(
            text = titleWithUnderline(text, underline),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            style = base.copy(fontSize = size),
            onTextLayout = { layout -> onOverflow(layout.hasVisualOverflow) }
        )
    }
}

@Composable
internal fun PageIndicator(selectedIndex: Int) {
    val palette = LocalTreeCalcPalette.current
    val calculatorDesc = stringResource(R.string.cd_page_calculator)
    val yardDesc = stringResource(R.string.cd_page_yard)
    val treeDesc = stringResource(R.string.cd_page_tree)
    val description = when (selectedIndex) {
        0 -> calculatorDesc
        1 -> yardDesc
        else -> treeDesc
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PageDot(selected = selectedIndex == 0, fill = MaterialTheme.colorScheme.onBackground, idle = palette.displayBorder)
        Box(modifier = Modifier.size(8.dp))
        PageDot(selected = selectedIndex == 1, fill = MaterialTheme.colorScheme.onBackground, idle = palette.displayBorder)
        Box(modifier = Modifier.size(8.dp))
        PageDot(selected = selectedIndex == 2, fill = MaterialTheme.colorScheme.onBackground, idle = palette.displayBorder)
    }
}

@Composable
private fun PageDot(selected: Boolean, fill: Color, idle: Color) {
    Box(
        modifier = Modifier
            .width(if (selected) 18.dp else 6.dp)
            .height(6.dp)
            .clip(CircleShape)
            .background(if (selected) fill else idle)
    )
}

@Composable
private fun ThemeMenuItem(label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        trailingIcon = {
            Checkbox(checked = selected, onCheckedChange = null)
        }
    )
}
