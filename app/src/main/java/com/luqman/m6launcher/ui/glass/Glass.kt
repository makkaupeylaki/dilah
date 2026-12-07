package com.luqman.m6launcher.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luqman.m6launcher.ui.theme.LauncherColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** The user's choice in Settings. */
enum class GlassQuality(val id: String, val label: String) {
    FULL("full", "Full"),
    LITE("lite", "Lite"),
    OFF("off", "Off");

    companion object {
        fun fromId(id: String?): GlassQuality = entries.firstOrNull { it.id == id } ?: LITE
    }
}

/**
 * What actually draws on THIS head unit, decided at runtime from the Android version.
 * Shown in Settings > About so you can see which path is active.
 */
enum class GlassPath(val usesBlur: Boolean, val blurRadius: Dp, val description: String) {
    RENDER_EFFECT(true, 24.dp, "Full blur (RenderEffect, Android 12+)"),
    RENDER_EFFECT_LITE(true, 16.dp, "Light blur (RenderEffect, Android 12+)"),
    RENDERSCRIPT(true, 20.dp, "Blur via RenderScript (Android 10/11). Can be slow, switch to Lite if laggy."),
    TINT_ONLY(false, 0.dp, "Tinted glass, no blur (Android 10/11 has no RenderEffect)"),
    SOLID(false, 0.dp, "Glass off: solid dark cards");
}

fun resolveGlassPath(quality: GlassQuality, sdkInt: Int = Build.VERSION.SDK_INT): GlassPath = when (quality) {
    GlassQuality.FULL -> if (sdkInt >= 31) GlassPath.RENDER_EFFECT else GlassPath.RENDERSCRIPT
    GlassQuality.LITE -> if (sdkInt >= 31) GlassPath.RENDER_EFFECT_LITE else GlassPath.TINT_ONLY
    GlassQuality.OFF -> GlassPath.SOLID
}

/** Passed down the UI tree so every glass panel knows how to draw itself. */
@Immutable
data class GlassConfig(val path: GlassPath, val hazeState: HazeState?)

val LocalGlass = staticCompositionLocalOf { GlassConfig(GlassPath.SOLID, null) }

object GlassDefaults {
    val CardShape = RoundedCornerShape(28.dp)
    /** 55-75 % dark tint keeps text readable in sunlight. Never a see-through fishbowl. */
    const val TINT_ALPHA = 0.66f
}

/**
 * A frosted "Liquid Glass" panel: blurred backdrop (where supported) + dark tint +
 * 1dp light edge + a very soft top highlight. No drop shadow.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = GlassDefaults.CardShape,
    tintAlpha: Float = GlassDefaults.TINT_ALPHA,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlass.current
    val hazeState = glass.hazeState
    val clipped = modifier.clip(shape)

    val surface = when {
        glass.path == GlassPath.SOLID -> clipped.background(LauncherColors.GlassSolid)
        glass.path.usesBlur && hazeState != null -> {
            val style = remember(glass.path, tintAlpha) {
                HazeBlurStyle {
                    blurEnabled(true)
                    blurRadius(glass.path.blurRadius)
                    noiseFactor(0.05f)
                    colorEffects(listOf(HazeColorEffect.tint(LauncherColors.GlassTint.copy(alpha = tintAlpha))))
                    // Used by Haze if blur fails on this device: a stronger tint so text stays readable.
                    fallbackColorEffect(HazeColorEffect.tint(LauncherColors.GlassTint.copy(alpha = (tintAlpha + 0.16f).coerceAtMost(0.94f))))
                }
            }
            val input = remember(hazeState) { HazeInput.Sources(hazeState) }
            clipped.hazeBlur(input = input, style = style)
        }
        // Tint only: a slightly stronger tint over the backdrop, no blur cost at all.
        else -> clipped.background(LauncherColors.GlassTint.copy(alpha = (tintAlpha + 0.08f).coerceAtMost(0.94f)))
    }

    Box(
        modifier = surface
            .drawBehind {
                // Soft top-edge highlight: a faint white sheen fading out within the top third.
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.07f),
                        0.35f to Color.Transparent,
                        startY = 0f,
                        endY = size.height,
                    ),
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f)),
                    start = Offset.Zero,
                    end = Offset(0f, Float.POSITIVE_INFINITY),
                ),
                shape = shape,
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}
