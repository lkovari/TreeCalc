package com.lkovari.mobile.apps.treecalc.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lkovari.mobile.apps.treecalc.R
import com.lkovari.mobile.apps.treecalc.engine.AngleMode
import com.lkovari.mobile.apps.treecalc.engine.ExpressionNode
import com.lkovari.mobile.apps.treecalc.engine.NumericBase
import com.lkovari.mobile.apps.treecalc.engine.OperatorKind
import com.lkovari.mobile.apps.treecalc.ui.theme.LocalTreeCalcPalette

private val GuideGutter = 18.dp
private val ExpandBoxSize = 16.dp

@Composable
fun ExpressionTreeView(
    node: ExpressionNode?,
    base: NumericBase,
    angleMode: AngleMode = AngleMode.DEGREES,
    highlightedPath: String? = null,
    revealedPaths: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    if (node == null) {
        Text(
            text = stringResource(R.string.tree_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(8.dp)
        )
    } else {
        key(node) {
            TreeNodeRow(
                node = node,
                base = base,
                angleMode = angleMode,
                path = "root",
                depth = 0,
                isLastSibling = true,
                ancestorContinues = emptyList(),
                highlightedPath = highlightedPath,
                revealedPaths = revealedPaths,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun TreeNodeRow(
    node: ExpressionNode,
    base: NumericBase,
    angleMode: AngleMode,
    path: String,
    depth: Int,
    isLastSibling: Boolean,
    ancestorContinues: List<Boolean>,
    highlightedPath: String?,
    revealedPaths: Set<String>,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(path) { mutableStateOf(true) }
    val hasChildren = node.childCount() > 0
    val spec = treeGuideSpec(depth = depth, isLastSibling = isLastSibling)
    val palette = LocalTreeCalcPalette.current
    val inSubtree = isInHighlightedSubtree(path, highlightedPath)
    val isSelectedNode = path == highlightedPath
    val mustExpand = highlightedPath != null && (
        path == highlightedPath || highlightedPath.startsWith("$path/")
    )
    val kind = node.operatorKind()
    val revealed = revealedPaths.contains(path)
    val value = node.valueText(base, angleMode)
    val inCircle = revealed && value.length <= 4
    val beside = if (revealed && !inCircle) value else null
    val spoken = when {
        revealed -> value
        kind != null -> kind.displaySymbol
        else -> null
    }
    val nodeDescription = spoken?.let { label ->
        stringResource(R.string.cd_tree_node, label)
    }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(highlightedPath) {
        if (mustExpand && hasChildren) {
            expanded = true
        }
    }
    LaunchedEffect(highlightedPath) {
        if (isSelectedNode) {
            withFrameNanos { }
            bringIntoViewRequester.bringIntoView()
        }
    }
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .bringIntoViewRequester(bringIntoViewRequester)
                .semantics(mergeDescendants = true) {
                    selected = inSubtree
                    if (nodeDescription != null) {
                        contentDescription = nodeDescription
                    }
                }
                .background(
                    color = if (inSubtree) {
                        palette.badgeFill.copy(alpha = 0.45f)
                    } else {
                        Color.Transparent
                    },
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(enabled = hasChildren) { expanded = !expanded }
                .drawBehind {
                    drawTreeGuides(
                        spec = spec,
                        ancestorContinues = ancestorContinues,
                        color = palette.displayBorder
                    )
                }
                .padding(vertical = 4.dp)
        ) {
            val gutterCount = ancestorContinues.size + if (spec.drawElbow) 1 else 0
            if (gutterCount > 0) {
                Spacer(
                    modifier = Modifier
                        .width(GuideGutter * gutterCount)
                        .fillMaxHeight()
                )
            }
            if (hasChildren) {
                Box(
                    modifier = Modifier
                        .size(ExpandBoxSize)
                        .border(
                            width = 1.dp,
                            color = palette.displayBorder,
                            shape = RoundedCornerShape(2.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Filled.Remove
                        } else {
                            Icons.Filled.Add
                        },
                        contentDescription = if (expanded) {
                            stringResource(R.string.collapse_node)
                        } else {
                            stringResource(R.string.expand_node)
                        },
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(ExpandBoxSize))
            }
            Spacer(modifier = Modifier.width(8.dp))
            OperatorBadge(
                kind = kind,
                isRoot = spec.isRoot,
                face = if (inCircle) value else null
            )
            if (beside != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = beside,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (kind == null) {
                        palette.operandLabel
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        AnimatedVisibility(visible = expanded && hasChildren) {
            Column {
                val count = node.childCount()
                val childContinues = childAncestorContinues(
                    depth = depth,
                    ancestorContinues = ancestorContinues,
                    isLastSibling = isLastSibling
                )
                var index = 0
                while (index < count) {
                    val child = node.childAt(index)
                    if (child != null) {
                        val childPath = "$path/$index"
                        key(childPath) {
                            TreeNodeRow(
                                node = child,
                                base = base,
                                angleMode = angleMode,
                                path = childPath,
                                depth = depth + 1,
                                isLastSibling = index == count - 1,
                                ancestorContinues = childContinues,
                                highlightedPath = highlightedPath,
                                revealedPaths = revealedPaths
                            )
                        }
                    }
                    index += 1
                }
            }
        }
    }
}

private fun DrawScope.drawTreeGuides(
    spec: TreeGuideSpec,
    ancestorContinues: List<Boolean>,
    color: Color
) {
    val gutter = GuideGutter.toPx()
    val strokeWidth = 1.5.dp.toPx()
    val dash = PathEffect.dashPathEffect(
        floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
        0f
    )
    val midY = size.height / 2f
    var index = 0
    while (index < ancestorContinues.size) {
        if (ancestorContinues[index]) {
            val x = gutter * index + gutter / 2f
            drawLine(
                color = color,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
                pathEffect = dash
            )
        }
        index += 1
    }
    if (spec.drawElbow) {
        val x = gutter * ancestorContinues.size + gutter / 2f
        val verticalEndY = if (spec.verticalThrough) {
            size.height
        } else {
            midY
        }
        drawLine(
            color = color,
            start = Offset(x, 0f),
            end = Offset(x, verticalEndY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = dash
        )
        drawLine(
            color = color,
            start = Offset(x, midY),
            end = Offset(x + gutter / 2f, midY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = dash
        )
    }
}

@Composable
private fun OperatorBadge(kind: OperatorKind?, isRoot: Boolean, face: String?) {
    val palette = LocalTreeCalcPalette.current
    val fill = if (isRoot) {
        palette.rootBadgeFill
    } else {
        palette.badgeFill
    }
    val iconRes = operatorIconRes(kind)
    val shapeModifier = if (face == null) {
        Modifier.size(32.dp)
    } else {
        Modifier
            .height(32.dp)
            .widthIn(min = 32.dp)
    }
    Box(
        modifier = shapeModifier
            .background(fill, CircleShape)
            .border(2.5.dp, palette.operandRing, CircleShape)
            .padding(horizontal = if (face == null) 0.dp else 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (face != null) {
            Text(
                text = face,
                style = MaterialTheme.typography.labelMedium,
                color = palette.badgeGlyph,
                maxLines = 1,
                softWrap = false
            )
            return@Box
        }
        if (kind == null) {
            return@Box
        }
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = palette.badgeGlyph,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = kind.displaySymbol,
                style = MaterialTheme.typography.labelMedium,
                color = palette.badgeGlyph
            )
        }
    }
}

private fun isInHighlightedSubtree(path: String, highlightedPath: String?): Boolean {
    if (highlightedPath == null) {
        return false
    }
    return path == highlightedPath || path.startsWith("$highlightedPath/")
}

@DrawableRes
private fun operatorIconRes(kind: OperatorKind?): Int? {
    return when (kind) {
        OperatorKind.ADD -> R.drawable.ic_op_add
        OperatorKind.SUB, OperatorKind.NEG -> R.drawable.ic_op_sub
        OperatorKind.MUL -> R.drawable.ic_op_mul
        OperatorKind.DIV -> R.drawable.ic_op_div
        OperatorKind.POW -> R.drawable.ic_op_pow
        OperatorKind.SQRT -> R.drawable.ic_op_sqrt
        else -> null
    }
}
