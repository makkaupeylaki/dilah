package com.luqman.m6launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.ui.components.cellOutline
import com.luqman.m6launcher.ui.glass.GlassDefaults
import com.luqman.m6launcher.ui.glass.GlassPanel
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.ui.theme.LocalAccent
import com.luqman.m6launcher.widgets.GridSpec
import com.luqman.m6launcher.widgets.LayoutEngine
import com.luqman.m6launcher.widgets.WidgetContext
import com.luqman.m6launcher.widgets.WidgetErrorCard
import com.luqman.m6launcher.widgets.WidgetPlacement
import com.luqman.m6launcher.widgets.WidgetRegistry
import kotlin.math.roundToInt

/**
 * The home widget grid. Cell size comes from the space actually available on this screen
 * (window size minus clock and dock), so it adapts to any resolution and density.
 */
@Composable
fun WidgetGrid(
    layout: List<WidgetPlacement>,
    spec: GridSpec,
    editMode: Boolean,
    ctx: WidgetContext,
    onLongPress: () -> Unit,
    onMove: (id: String, col: Int, row: Int) -> Unit,
    onResize: (id: String) -> Unit,
    onRemove: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.longPressAnywhere(enabled = !editMode, onLongPress = onLongPress)) {
        val gap = LauncherConfig.GRID_GAP
        val cellW = ((maxWidth - gap * (spec.columns - 1)) / spec.columns).coerceAtLeast(1.dp)
        val cellH = ((maxHeight - gap * (spec.rows - 1)) / spec.rows).coerceAtLeast(1.dp)
        val density = LocalDensity.current
        val stepX = with(density) { (cellW + gap).toPx() }
        val stepY = with(density) { (cellH + gap).toPx() }

        var dragId by remember { mutableStateOf<String?>(null) }
        val dragOffset = remember { mutableStateOf(Offset.Zero) }

        if (editMode) {
            for (r in 0 until spec.rows) for (c in 0 until spec.columns) {
                Box(Modifier.offset(x = (cellW + gap) * c, y = (cellH + gap) * r).size(cellW, cellH).cellOutline())
            }
        }

        // Drop-target preview while dragging: accent outline = OK to drop (or swap), grey = blocked.
        val dragged = layout.firstOrNull { it.id == dragId }
        if (dragged != null) {
            val target by remember(dragged, stepX, stepY, spec) {
                derivedStateOf { snap(dragged, dragOffset.value, stepX, stepY, spec) }
            }
            // Valid if the spot is free, or if the widget there can swap places with this one.
            val valid = LayoutEngine.moveOrSwap(layout, dragged.id, target.first, target.second, spec) != null
            Box(
                Modifier
                    .offset { IntOffset((stepX * target.first).roundToInt(), (stepY * target.second).roundToInt()) }
                    .size(span(cellW, gap, dragged.w), span(cellH, gap, dragged.h))
                    .border(
                        3.dp,
                        if (valid) LocalAccent.current else Color.White.copy(alpha = 0.25f),
                        GlassDefaults.CardShape,
                    ),
            )
        }

        layout.forEach { p ->
            key(p.id) {
                WidgetSlot(
                    p = p,
                    cellW = cellW,
                    cellH = cellH,
                    gap = gap,
                    editMode = editMode,
                    isDragging = dragId == p.id,
                    dragOffset = dragOffset,
                    ctx = ctx,
                    onDragStart = {
                        dragOffset.value = Offset.Zero
                        dragId = p.id
                    },
                    onDragEnd = {
                        val (col, row) = snap(p, dragOffset.value, stepX, stepY, spec)
                        dragId = null
                        dragOffset.value = Offset.Zero
                        if (col != p.col || row != p.row) onMove(p.id, col, row)
                    },
                    onDragCancel = {
                        dragId = null
                        dragOffset.value = Offset.Zero
                    },
                    onResize = { onResize(p.id) },
                    onRemove = { onRemove(p.id) },
                )
            }
        }
    }
}

private fun span(cell: Dp, gap: Dp, count: Int): Dp = cell * count + gap * (count - 1)

private fun snap(p: WidgetPlacement, offset: Offset, stepX: Float, stepY: Float, spec: GridSpec): Pair<Int, Int> {
    val col = (p.col + (offset.x / stepX).roundToInt()).coerceIn(0, (spec.columns - p.w).coerceAtLeast(0))
    val row = (p.row + (offset.y / stepY).roundToInt()).coerceIn(0, (spec.rows - p.h).coerceAtLeast(0))
    return col to row
}

@Composable
private fun WidgetSlot(
    p: WidgetPlacement,
    cellW: Dp,
    cellH: Dp,
    gap: Dp,
    editMode: Boolean,
    isDragging: Boolean,
    dragOffset: MutableState<Offset>,
    ctx: WidgetContext,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onResize: () -> Unit,
    onRemove: () -> Unit,
) {
    val type = WidgetRegistry.find(p.type)
    Box(
        Modifier
            .offset(x = (cellW + gap) * p.col, y = (cellH + gap) * p.row)
            .size(span(cellW, gap, p.w), span(cellH, gap, p.h))
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                // Reading the offset here (draw phase) moves the card without re-laying out the grid.
                if (isDragging) {
                    translationX = dragOffset.value.x
                    translationY = dragOffset.value.y
                    scaleX = 1.03f
                    scaleY = 1.03f
                    alpha = 0.92f
                }
            },
    ) {
        GlassPanel(Modifier.fillMaxSize()) {
            if (editMode) {
                // While editing, only the edit controls are drawn: clearer, and nothing gets tapped by mistake.
            } else if (type == null) {
                WidgetErrorCard("Unknown widget \"${p.type}\". Remove it in edit mode.")
            } else {
                type.content(ctx, p.size)
            }
        }
        if (editMode) {
            EditOverlay(
                p = p,
                name = type?.displayName ?: "Unknown",
                canResize = (type?.allowedSizes?.size ?: 0) > 1,
                onDragStart = onDragStart,
                onDrag = { dragOffset.value += it },
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                onResize = onResize,
                onRemove = onRemove,
            )
        }
    }
}

/** Covers a widget in edit mode: drag anywhere to move, buttons to resize and remove. */
@Composable
private fun EditOverlay(
    p: WidgetPlacement,
    name: String,
    canResize: Boolean,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onResize: () -> Unit,
    onRemove: () -> Unit,
) {
    val accent = LocalAccent.current
    val start by rememberUpdatedState(onDragStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val cancel by rememberUpdatedState(onDragCancel)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clip(GlassDefaults.CardShape)
            .background(Color.Black.copy(alpha = 0.25f))
            .border(2.dp, accent.copy(alpha = 0.7f), GlassDefaults.CardShape)
            .pointerInput(p.id) {
                detectDragGestures(
                    onDragStart = { start() },
                    onDragEnd = { end() },
                    onDragCancel = { cancel() },
                ) { change, amount ->
                    change.consume()
                    drag(amount)
                }
            },
    ) {
        val roomy = maxWidth >= 320.dp
        val tall = maxHeight >= 150.dp
        Row(
            Modifier.align(Alignment.TopEnd).padding(if (tall) 8.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (canResize) {
                Box(
                    Modifier.size(LauncherConfig.MIN_TOUCH).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onResize),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(p.size.label, style = MaterialTheme.typography.labelLarge)
                }
            }
            Box(
                Modifier.size(LauncherConfig.MIN_TOUCH).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Remove widget")
            }
        }
        // Name: top-left beside the buttons on wide cards, bottom-left on narrow ones.
        Column(
            Modifier
                .align(if (roomy) Alignment.TopStart else Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = if (tall) 14.dp else 6.dp),
        ) {
            Text(
                name,
                style = if (tall) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (tall) {
                Text("Drag to move", style = MaterialTheme.typography.bodySmall, color = LauncherColors.TextSecondary, maxLines = 1)
            }
        }
    }
}
