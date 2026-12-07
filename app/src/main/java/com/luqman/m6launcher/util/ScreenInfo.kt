package com.luqman.m6launcher.util

import android.content.Context
import android.os.Build
import android.view.WindowManager
import kotlin.math.roundToInt

/** The real window size and density of this screen, read from WindowMetrics where available. */
data class ScreenInfo(val widthPx: Int, val heightPx: Int, val density: Float, val densityDpi: Int) {
    val widthDp: Int get() = (widthPx / density).roundToInt()
    val heightDp: Int get() = (heightPx / density).roundToInt()

    override fun toString(): String =
        "${widthPx}x$heightPx px, density $density ($densityDpi dpi) = ${widthDp}x$heightDp dp"
}

fun Context.readScreenInfo(): ScreenInfo {
    val dm = resources.displayMetrics
    if (Build.VERSION.SDK_INT >= 30) {
        try {
            val bounds = getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
            return ScreenInfo(bounds.width(), bounds.height(), dm.density, dm.densityDpi)
        } catch (_: Exception) {
            // Falls through to DisplayMetrics below.
        }
    }
    return ScreenInfo(dm.widthPixels, dm.heightPixels, dm.density, dm.densityDpi)
}
