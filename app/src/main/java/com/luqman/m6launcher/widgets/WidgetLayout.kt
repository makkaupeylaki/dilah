package com.luqman.m6launcher.widgets

import kotlinx.serialization.Serializable
import java.util.UUID

/** A widget size in grid cells: w columns wide, h rows tall. */
@Serializable
data class WidgetSize(val w: Int, val h: Int) {
    val label: String get() = "$w×$h"

    companion object {
        val S1x1 = WidgetSize(1, 1)
        val S2x1 = WidgetSize(2, 1)
        val S1x2 = WidgetSize(1, 2)
        val S2x2 = WidgetSize(2, 2)
        val S3x1 = WidgetSize(3, 1)
        val S3x2 = WidgetSize(3, 2)
        val S4x2 = WidgetSize(4, 2)
        val S3x3 = WidgetSize(3, 3)
        val S4x3 = WidgetSize(4, 3)
    }
}

/** One widget on the home grid. This is what gets saved (as JSON) in DataStore. */
@Serializable
data class WidgetPlacement(
    val id: String,
    val type: String,
    val col: Int,
    val row: Int,
    val w: Int,
    val h: Int,
) {
    val size: WidgetSize get() = WidgetSize(w, h)

    fun overlaps(other: WidgetPlacement): Boolean =
        col < other.col + other.w && other.col < col + w &&
            row < other.row + other.h && other.row < row + h
}

data class GridSpec(val columns: Int, val rows: Int)

/** Pure grid maths: snapping, collision checks, finding free space. No UI here. */
object LayoutEngine {

    fun fitsInGrid(p: WidgetPlacement, spec: GridSpec): Boolean =
        p.col >= 0 && p.row >= 0 && p.col + p.w <= spec.columns && p.row + p.h <= spec.rows

    fun canPlace(layout: List<WidgetPlacement>, p: WidgetPlacement, spec: GridSpec): Boolean =
        fitsInGrid(p, spec) && layout.none { it.id != p.id && it.overlaps(p) }

    /** First free top-left cell (row by row) where a widget of [size] fits, or null if the grid is full. */
    fun findFreeSpot(layout: List<WidgetPlacement>, size: WidgetSize, spec: GridSpec): Pair<Int, Int>? {
        for (row in 0..spec.rows - size.h) {
            for (col in 0..spec.columns - size.w) {
                val candidate = WidgetPlacement("probe", "", col, row, size.w, size.h)
                if (layout.none { it.overlaps(candidate) }) return col to row
            }
        }
        return null
    }

    fun add(layout: List<WidgetPlacement>, type: String, size: WidgetSize, spec: GridSpec): List<WidgetPlacement>? {
        val (col, row) = findFreeSpot(layout, size, spec) ?: return null
        return layout + WidgetPlacement(newId(), type, col, row, size.w, size.h)
    }

    fun move(layout: List<WidgetPlacement>, id: String, col: Int, row: Int, spec: GridSpec): List<WidgetPlacement>? {
        val current = layout.firstOrNull { it.id == id } ?: return null
        val moved = current.copy(col = col, row = row)
        if (!canPlace(layout, moved, spec)) return null
        return layout.map { if (it.id == id) moved else it }
    }

    /**
     * Drop a widget at (col, row). If the spot is free it just moves. If exactly one other widget
     * is in the way, the two swap places (when both still fit). Otherwise returns null (blocked).
     */
    fun moveOrSwap(layout: List<WidgetPlacement>, id: String, col: Int, row: Int, spec: GridSpec): List<WidgetPlacement>? {
        move(layout, id, col, row, spec)?.let { return it }
        val current = layout.firstOrNull { it.id == id } ?: return null
        val moved = current.copy(col = col, row = row)
        if (!fitsInGrid(moved, spec)) return null
        val blockers = layout.filter { it.id != id && it.overlaps(moved) }
        if (blockers.size != 1) return null
        val other = blockers.first().copy(col = current.col, row = current.row)
        val result = layout.map {
            when (it.id) {
                id -> moved
                other.id -> other
                else -> it
            }
        }
        val valid = result.all { p -> fitsInGrid(p, spec) && result.none { it.id != p.id && it.overlaps(p) } }
        return if (valid) result else null
    }

    /**
     * Switch to the next allowed size that fits, cycling through [allowed].
     * Keeps the top-left corner where possible, otherwise nudges left/up to stay on the grid.
     */
    fun resizeToNext(layout: List<WidgetPlacement>, id: String, allowed: List<WidgetSize>, spec: GridSpec): List<WidgetPlacement>? {
        val current = layout.firstOrNull { it.id == id } ?: return null
        if (allowed.size < 2) return null
        val start = allowed.indexOf(current.size).coerceAtLeast(0)
        for (step in 1 until allowed.size) {
            val size = allowed[(start + step) % allowed.size]
            val candidates = listOf(
                current.copy(w = size.w, h = size.h),
                current.copy(
                    w = size.w,
                    h = size.h,
                    col = current.col.coerceAtMost(spec.columns - size.w).coerceAtLeast(0),
                    row = current.row.coerceAtMost(spec.rows - size.h).coerceAtLeast(0),
                ),
            )
            val fit = candidates.firstOrNull { canPlace(layout, it, spec) }
            if (fit != null) return layout.map { if (it.id == id) fit else it }
        }
        return null
    }

    fun remove(layout: List<WidgetPlacement>, id: String): List<WidgetPlacement> = layout.filterNot { it.id == id }

    /**
     * Makes any saved layout valid for the current grid: keeps what fits, moves what doesn't
     * to a free spot, drops what can't fit anywhere. Used after loading and after the grid size changes.
     */
    fun normalize(layout: List<WidgetPlacement>, spec: GridSpec): List<WidgetPlacement> {
        val result = mutableListOf<WidgetPlacement>()
        val leftovers = mutableListOf<WidgetPlacement>()
        for (p in layout.distinctBy { it.id }) {
            if (p.w <= 0 || p.h <= 0) continue
            if (canPlace(result, p, spec)) result += p else leftovers += p
        }
        for (p in leftovers) {
            if (p.w > spec.columns || p.h > spec.rows) continue
            val spot = findFreeSpot(result, p.size, spec) ?: continue
            result += p.copy(col = spot.first, row = spot.second)
        }
        return result
    }

    fun newId(): String = UUID.randomUUID().toString().take(8)
}

/** The layout you get on first launch, or after "Reset layout". Designed for 6 x 3. */
object DefaultLayout {
    fun build(spec: GridSpec): List<WidgetPlacement> {
        val base = listOf(
            WidgetPlacement("map", WidgetIds.MAP, 0, 0, 3, 2),
            WidgetPlacement("car", WidgetIds.CAR, 3, 0, 2, 2),
            WidgetPlacement("weather", WidgetIds.WEATHER, 5, 0, 1, 1),
            WidgetPlacement("erp", WidgetIds.ERP, 5, 1, 1, 1),
            WidgetPlacement("media", WidgetIds.MEDIA, 0, 2, 2, 1),
            WidgetPlacement("carpark", WidgetIds.CARPARK, 2, 2, 2, 1),
            WidgetPlacement("ev", WidgetIds.EV_CHARGER, 4, 2, 1, 1),
            WidgetPlacement("sentry", WidgetIds.SENTRY, 5, 2, 1, 1),
        )
        return LayoutEngine.normalize(base, spec)
    }
}
