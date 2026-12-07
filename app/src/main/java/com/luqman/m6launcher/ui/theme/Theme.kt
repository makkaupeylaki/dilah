package com.luqman.m6launcher.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The fixed dark palette. There is no light theme anywhere. */
object LauncherColors {
    val Background = Color(0xFF050506)
    val BackgroundRaised = Color(0xFF0B0B0D)
    val GlassTint = Color(0xFF14141A)
    val GlassSolid = Color(0xFF16161C)
    val TextPrimary = Color(0xFFF2F2F2)
    val TextSecondary = Color(0xFF8A8A93)
    val Border = Color.White.copy(alpha = 0.12f)
    val Divider = Color.White.copy(alpha = 0.08f)
    val Warning = Color(0xFFFFB020)
}

/** The one accent colour, picked in Settings. Used sparingly: selected state and small indicators. */
enum class AccentOption(val id: String, val label: String, val color: Color) {
    RED("red", "Red", Color(0xFFE31937)),
    ICE("ice", "Ice blue", Color(0xFF4FA3FF)),
    TEAL("teal", "Teal", Color(0xFF2EC4B6)),
    GREEN("green", "Green", Color(0xFF3DDC84)),
    AMBER("amber", "Amber", Color(0xFFFFB020)),
    VIOLET("violet", "Violet", Color(0xFF8E7CFF)),
    SILVER("silver", "Silver", Color(0xFFC8CCD4));

    companion object {
        fun fromId(id: String?): AccentOption = entries.firstOrNull { it.id == id } ?: RED
    }
}

val LocalAccent = staticCompositionLocalOf { AccentOption.RED.color }

private val Sans = FontFamily.SansSerif

/** Big, legible text sizes for a car screen read at arm's length. */
private val LauncherTypography = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Thin, fontSize = 96.sp, letterSpacing = (-1).sp),
    displayMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Light, fontSize = 56.sp),
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Light, fontSize = 40.sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Light, fontSize = 32.sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 24.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 20.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 18.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 18.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp),
)

@Composable
fun LauncherTheme(accent: Color = AccentOption.RED.color, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color.White,
        secondary = accent,
        onSecondary = Color.White,
        background = LauncherColors.Background,
        onBackground = LauncherColors.TextPrimary,
        surface = LauncherColors.GlassSolid,
        onSurface = LauncherColors.TextPrimary,
        surfaceVariant = LauncherColors.GlassTint,
        onSurfaceVariant = LauncherColors.TextSecondary,
        outline = LauncherColors.Border,
        error = Color(0xFFFF5A5F),
    )
    MaterialTheme(colorScheme = scheme, typography = LauncherTypography) {
        CompositionLocalProvider(
            LocalAccent provides accent,
            LocalContentColor provides LauncherColors.TextPrimary,
            content = content,
        )
    }
}
