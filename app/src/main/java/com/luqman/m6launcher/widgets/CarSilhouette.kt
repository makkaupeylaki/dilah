package com.luqman.m6launcher.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.ui.theme.LocalAccent

/**
 * A simple side view of an MPV, drawn with lines (no image files). Scales to any size.
 * Drawn on a 100 x 40 grid, then scaled to fit and centred.
 */
@Composable
fun CarSilhouette(modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Canvas(modifier) {
        val scale = minOf(size.width / 100f, size.height / 40f)
        if (scale <= 0f) return@Canvas
        val dx = (size.width - 100f * scale) / 2f
        val dy = (size.height - 40f * scale) / 2f
        fun p(x: Float, y: Float) = Offset(x * scale, y * scale)

        val body = Path().apply {
            moveTo(5f * scale, 29f * scale)
            lineTo(5f * scale, 20f * scale)
            quadraticTo(5f * scale, 11f * scale, 13f * scale, 10f * scale)
            lineTo(58f * scale, 9f * scale)
            quadraticTo(65f * scale, 9f * scale, 72f * scale, 15.5f * scale)
            lineTo(88f * scale, 18f * scale)
            quadraticTo(96f * scale, 19.5f * scale, 96f * scale, 24f * scale)
            lineTo(96f * scale, 29f * scale)
            close()
        }
        val window = Path().apply {
            moveTo(10f * scale, 17.5f * scale)
            lineTo(10f * scale, 15f * scale)
            quadraticTo(10f * scale, 12.5f * scale, 14f * scale, 12.2f * scale)
            lineTo(57f * scale, 11.5f * scale)
            quadraticTo(62f * scale, 11.5f * scale, 67f * scale, 16.5f * scale)
            close()
        }
        val stroke = Stroke(width = (1.2f * scale).coerceAtLeast(2f), cap = StrokeCap.Round)

        translate(dx, dy) {
            drawPath(
                body,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f)),
                    startY = 9f * scale, endY = 29f * scale,
                ),
            )
            drawPath(body, Color.White.copy(alpha = 0.55f), style = stroke)
            drawPath(window, Color.White.copy(alpha = 0.08f))
            drawPath(window, Color.White.copy(alpha = 0.30f), style = stroke)
            // Headlight accent: the only colour on the car.
            drawLine(accent, p(90f, 21.5f), p(95f, 22.5f), strokeWidth = stroke.width * 1.4f, cap = StrokeCap.Round)
            // Wheels: cut out of the body with the background colour, then outlined.
            for (x in listOf(23f, 78f)) {
                drawCircle(LauncherColors.Background, radius = 6.5f * scale, center = p(x, 29f))
                drawCircle(Color.White.copy(alpha = 0.55f), radius = 6.5f * scale, center = p(x, 29f), style = stroke)
                drawCircle(Color.White.copy(alpha = 0.20f), radius = 3f * scale, center = p(x, 29f), style = stroke)
            }
            // Ground shadow line.
            drawLine(Color.White.copy(alpha = 0.10f), p(2f, 36.5f), p(98f, 36.5f), strokeWidth = 2f)
        }
    }
}
