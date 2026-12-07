package com.luqman.m6launcher

import androidx.compose.ui.unit.dp

/** Tunable constants in one place. Change these, rebuild, reinstall. */
object LauncherConfig {
    /** Hide the status and navigation bars by default? Also switchable in Settings. Kept OFF for the first car test. */
    const val IMMERSIVE_MODE_DEFAULT = false

    const val DEFAULT_GRID_COLUMNS = 6
    const val DEFAULT_GRID_ROWS = 3
    val GRID_COLUMN_RANGE = 4..8
    val GRID_ROW_RANGE = 2..4

    const val MAX_DOCK_APPS = 7

    /** Minimum distance from every screen edge. */
    val SAFE_PADDING = 24.dp

    /** Smallest touch target used anywhere. Car screens need big targets. */
    val MIN_TOUCH = 64.dp

    /** Gap between widget cells. */
    val GRID_GAP = 16.dp
}
