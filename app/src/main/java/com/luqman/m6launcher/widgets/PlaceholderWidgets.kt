package com.luqman.m6launcher.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.ui.components.AppIcon
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.ui.theme.LocalAccent
import java.util.Locale

/*
 * v1 widgets: real layout, fake data. Every unknown value shows "--".
 * v2 swaps each placeholder for a real data source without changing the grid system.
 */

private const val DASH = "--"
private fun Int?.orDash(): String = this?.toString() ?: DASH
private fun Double?.orDash(): String = this?.let { String.format(Locale.US, "%.0f", it) } ?: DASH

/** True when a widget is short (e.g. a 1-row widget on a wide, short screen): use smaller text. */
val LocalCompactWidget = compositionLocalOf { false }

/** Standard inner padding and header for every widget. Switches to compact text when the card is short. */
@Composable
fun WidgetFrame(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val compact = maxHeight < 140.dp
        CompositionLocalProvider(LocalCompactWidget provides compact) {
            Column(
                Modifier.fillMaxSize().padding(
                    horizontal = if (compact) 16.dp else 20.dp,
                    vertical = if (compact) 10.dp else 16.dp,
                ),
            ) {
                Text(
                    title.uppercase(),
                    style = if (compact) MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp) else MaterialTheme.typography.labelMedium,
                    color = LauncherColors.TextSecondary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
                content()
            }
        }
    }
}

@Composable
private fun BigValue(text: String, modifier: Modifier = Modifier) {
    val style = if (LocalCompactWidget.current) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall
    Text(text, style = style, maxLines = 1, modifier = modifier)
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) {
    val compact = LocalCompactWidget.current
    Text(
        text,
        style = if (compact) MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp) else MaterialTheme.typography.bodySmall,
        color = LauncherColors.TextSecondary,
        maxLines = if (compact) 1 else 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun StatLine(label: String, value: String) {
    val compact = LocalCompactWidget.current
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value, style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium, maxLines = 1)
        Spacer(Modifier.size(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = LauncherColors.TextSecondary, maxLines = 1,
            modifier = Modifier.padding(bottom = if (compact) 2.dp else 4.dp))
    }
}

/** Shown instead of a widget whose type is unknown or whose data failed to load. Never a crash. */
@Composable
fun WidgetErrorCard(message: String) {
    WidgetFrame("Widget unavailable") {
        Text("!", style = MaterialTheme.typography.headlineMedium, color = LauncherColors.Warning)
        Caption(message)
    }
}

// ---------------------------------------------------------------- Car

@Composable
fun CarWidget(ctx: WidgetContext, size: WidgetSize) {
    val v = ctx.vehicle
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxW = maxWidth
        val boxH = maxHeight
        val wide = boxW > boxH * 1.4f
        WidgetFrame("Car") {
            if (wide) {
                // How many stat lines fit depends on the real card height, not the cell count.
                val lines = when {
                    boxH >= 170.dp -> 3
                    boxH >= 120.dp -> 2
                    else -> 1
                }
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    CarSilhouette(Modifier.weight(1.2f).fillMaxHeight().padding(end = 16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        StatLine("km", v.rangeKm.orDash())
                        if (lines >= 2) StatLine("% battery", v.batteryPercent.orDash())
                        if (lines >= 3) StatLine("°C cabin", v.cabinTempC.orDash())
                    }
                }
            } else {
                CarSilhouette(Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniStat("Range", "${v.rangeKm.orDash()} km")
                    MiniStat("Battery", "${v.batteryPercent.orDash()}%")
                    if (boxW > 220.dp) MiniStat("Cabin", "${v.cabinTempC.orDash()}°C")
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = LauncherColors.TextSecondary, maxLines = 1)
    }
}

// ---------------------------------------------------------------- Battery

@Composable
fun BatteryWidget(ctx: WidgetContext, size: WidgetSize) {
    val v = ctx.vehicle
    val accent = LocalAccent.current
    WidgetFrame("Battery") {
        BigValue("${v.batteryPercent.orDash()}%")
        Spacer(Modifier.height(8.dp))
        // Charge bar. Empty while the value is unknown.
        Box(
            Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            val fraction = (v.batteryPercent ?: 0).coerceIn(0, 100) / 100f
            if (fraction > 0f) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(accent))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (size.w >= 2 || size.h >= 2) {
            Caption("Range ${v.rangeKm.orDash()} km")
            Caption("Health ${v.batteryHealthPercent.orDash()}% (if the car reports it)")
        } else {
            Caption("${v.rangeKm.orDash()} km")
        }
    }
}

// ---------------------------------------------------------------- Weather

@Composable
fun WeatherWidget(size: WidgetSize) {
    WidgetFrame("Weather") {
        BigValue("$DASH°")
        Caption("Forecast $DASH")
        if (size.w >= 2 || size.h >= 2) Caption("NEA data arrives in v2")
    }
}

// ---------------------------------------------------------------- ERP

@Composable
fun ErpWidget(size: WidgetSize) {
    WidgetFrame("ERP") {
        BigValue("$$DASH")
        Caption("Gantry $DASH")
        if (size.w >= 2) Caption("Rates and gantries arrive in v2")
    }
}

// ---------------------------------------------------------------- Carparks

@Composable
fun CarparkWidget(size: WidgetSize) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // As many rows as fit: about 34dp per row after the header.
        val rows = ((maxHeight - 48.dp) / 34.dp).toInt().coerceIn(1, if (size.h >= 2) 5 else 3)
        WidgetFrame("Carparks nearby") {
            repeat(rows) { i ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Carpark ${i + 1}", style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                        modifier = Modifier.weight(1f))
                    Text("$DASH lots", style = MaterialTheme.typography.bodyMedium, color = LauncherColors.TextSecondary,
                        maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- EV charger

@Composable
fun EvChargerWidget(size: WidgetSize) {
    WidgetFrame("EV charger") {
        BigValue("$DASH km")
        Caption(if (size.w >= 2) "Nearest charger: $DASH" else "Nearest $DASH")
    }
}

// ---------------------------------------------------------------- Map placeholder

@Composable
fun MapWidget(size: WidgetSize) {
    val accent = LocalAccent.current
    Box(Modifier.fillMaxSize()) {
        // A calm fake "street map" made of a few lines. The real MapLibre map replaces this in v2.
        Canvas(Modifier.fillMaxSize()) {
            val road = Color.White.copy(alpha = 0.07f)
            val major = Color.White.copy(alpha = 0.12f)
            val w = this.size.width
            val h = this.size.height
            for (i in 1..6) drawLine(road, Offset(w * i / 7f, 0f), Offset(w * i / 7f - w * 0.08f, h), strokeWidth = 2f)
            for (i in 1..4) drawLine(road, Offset(0f, h * i / 5f), Offset(w, h * i / 5f + h * 0.05f), strokeWidth = 2f)
            drawLine(major, Offset(0f, h * 0.7f), Offset(w, h * 0.35f), strokeWidth = 6f)
            drawLine(
                major, Offset(w * 0.3f, 0f), Offset(w * 0.55f, h), strokeWidth = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f)),
            )
            drawCircle(accent.copy(alpha = 0.25f), radius = 26f, center = Offset(w * 0.47f, h * 0.53f))
            drawCircle(accent, radius = 10f, center = Offset(w * 0.47f, h * 0.53f))
        }
        WidgetFrame("Map") {
            Spacer(Modifier.weight(1f))
            Caption("Live dark map with LTA layers arrives in v2")
        }
    }
}

// ---------------------------------------------------------------- Media

private val MEDIA_APPS = listOf(
    "com.google.android.youtube" to "YouTube",
    "com.google.android.apps.youtube.music" to "YouTube Music",
    "com.spotify.music" to "Spotify",
)

@Composable
fun MediaWidget(ctx: WidgetContext, size: WidgetSize) {
    val installed = MEDIA_APPS.filter { ctx.isInstalled(it.first) }
    WidgetFrame("Media") {
        if (installed.isEmpty()) {
            Caption("No YouTube, YouTube Music or Spotify installed")
        } else {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                installed.take(if (size.w >= 3) 3 else 2).forEach { (pkg, label) ->
                    Box(
                        Modifier.weight(1f).heightIn(min = LauncherConfig.MIN_TOUCH)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable { ctx.launchPackage(pkg) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (size.h >= 2) Caption("In-card players arrive in v2. Tap to open the app.")
        }
    }
}

// ---------------------------------------------------------------- Sentry

@Composable
fun SentryWidget(size: WidgetSize) {
    WidgetFrame("Sentry") {
        BigValue(DASH)
        Caption(if (size.w >= 2) "Handled by the OverDrive app. Status link arrives in v2." else "OverDrive, v2")
    }
}

// ---------------------------------------------------------------- Quick launch

@Composable
fun QuickLaunchWidget(ctx: WidgetContext, size: WidgetSize) {
    if (ctx.pinnedApps.isEmpty()) {
        WidgetFrame("Quick launch") { Caption("Pin apps from All apps (long-press an app)") }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val tile = 96.dp
        val perRow = (maxWidth / tile).toInt().coerceAtLeast(1)
        val rows = (maxHeight / tile).toInt().coerceAtLeast(1)
        val apps = ctx.pinnedApps.take(perRow * rows)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            apps.chunked(perRow).forEach { rowApps ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    rowApps.forEach { app ->
                        Box(
                            Modifier.size(84.dp).clip(CircleShape).clickable { ctx.launchApp(app) },
                            contentAlignment = Alignment.Center,
                        ) { AppIcon(app, 60.dp) }
                    }
                }
            }
        }
    }
}
