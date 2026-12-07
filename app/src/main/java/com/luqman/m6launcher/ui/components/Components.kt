package com.luqman.m6launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.data.IconCache
import com.luqman.m6launcher.ui.glass.GlassPanel
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.ui.theme.LocalAccent
import kotlinx.coroutines.delay

/** Gives composables access to the icon cache. Null in Compose previews (letter icons are drawn instead). */
val LocalIconCache = staticCompositionLocalOf<IconCache?> { null }

/** An app's icon, loaded in the background. Shows the first letter until the icon is ready. */
@Composable
fun AppIcon(app: AppInfo, size: Dp, modifier: Modifier = Modifier) {
    val cache = LocalIconCache.current
    val bitmap: ImageBitmap? by produceState(initialValue = cache?.peek(app)?.asImageBitmap(), app.key, cache) {
        if (value == null && cache != null) value = cache.load(app)?.asImageBitmap()
    }
    val image = bitmap
    if (image != null) {
        Image(image, contentDescription = app.label, modifier = modifier.size(size))
    } else {
        LetterIcon(app.label, size, modifier)
    }
}

@Composable
fun LetterIcon(label: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label.take(1).uppercase(),
            fontSize = (size.value * 0.42f).sp,
            color = LauncherColors.TextPrimary,
        )
    }
}

/** A big glass button with an optional icon. At least 64dp tall. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
) {
    val accent = LocalAccent.current
    GlassPanel(
        modifier = modifier
            .defaultMinSize(minHeight = LauncherConfig.MIN_TOUCH, minWidth = LauncherConfig.MIN_TOUCH)
            .then(if (highlighted) Modifier.border(2.dp, accent, RoundedCornerShape(32.dp)) else Modifier),
        shape = RoundedCornerShape(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .defaultMinSize(minHeight = LauncherConfig.MIN_TOUCH, minWidth = LauncherConfig.MIN_TOUCH)
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
                if (text.isNotEmpty()) Spacer(Modifier.width(12.dp))
            }
            if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** A round 64dp icon button on glass. */
@Composable
fun GlassIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(modifier = modifier.size(LauncherConfig.MIN_TOUCH), shape = CircleShape, contentAlignment = Alignment.Center) {
        Box(Modifier.size(LauncherConfig.MIN_TOUCH).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(30.dp))
        }
    }
}

/**
 * A button that must be tapped twice within 3 seconds, for actions like "Reset layout".
 * Stops one stray tap from wiping your setup.
 */
@Composable
fun ConfirmGlassButton(text: String, confirmText: String, onConfirm: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed) {
            delay(3_000)
            armed = false
        }
    }
    GlassButton(
        text = if (armed) confirmText else text,
        icon = icon,
        highlighted = armed,
        modifier = modifier,
        onClick = {
            if (armed) {
                armed = false
                onConfirm()
            } else {
                armed = true
            }
        },
    )
}

/** 3 x 3 dots, used for the "All apps" button. Drawn, so no extra icon library is needed. */
@Composable
fun GridDotsIcon(size: Dp, color: Color = LauncherColors.TextPrimary) {
    Canvas(Modifier.size(size)) {
        val step = this.size.width / 3f
        val r = step * 0.16f
        for (x in 0..2) for (y in 0..2) {
            drawCircle(color, radius = r, center = Offset(step * (x + 0.5f), step * (y + 0.5f)))
        }
    }
}

/** Small round selection marker. */
@Composable
fun AccentDot(modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier.size(size).clip(CircleShape).background(LocalAccent.current))
}

/** Thin outline used to show empty grid cells in edit mode. */
fun Modifier.cellOutline(): Modifier =
    this.border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
