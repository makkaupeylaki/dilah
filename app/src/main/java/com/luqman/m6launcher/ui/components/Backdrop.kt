package com.luqman.m6launcher.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.luqman.m6launcher.ui.theme.LauncherColors

/**
 * The static near-black background. Two very dim glows give the glass something to blur,
 * so panels read as frosted glass rather than flat grey. Drawn once, never animated.
 */
@Composable
fun LauncherBackdrop(accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.drawBehind {
            drawRect(LauncherColors.Background)
            drawRect(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.05f),
                    radius = size.maxDimension * 0.45f,
                ),
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFF3A4A66).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.95f),
                    radius = size.maxDimension * 0.5f,
                ),
            )
        },
    )
}
