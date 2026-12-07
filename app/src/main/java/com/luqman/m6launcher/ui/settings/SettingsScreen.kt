package com.luqman.m6launcher.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.luqman.m6launcher.BuildConfig
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.data.LauncherSettings
import com.luqman.m6launcher.ui.components.AppIcon
import com.luqman.m6launcher.ui.components.ConfirmGlassButton
import com.luqman.m6launcher.ui.components.GlassButton
import com.luqman.m6launcher.ui.glass.GlassPanel
import com.luqman.m6launcher.ui.glass.GlassPath
import com.luqman.m6launcher.ui.glass.GlassQuality
import com.luqman.m6launcher.ui.theme.AccentOption
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.ui.theme.LocalAccent
import com.luqman.m6launcher.util.readScreenInfo

class SettingsActions(
    val onClose: () -> Unit,
    val setAccent: (AccentOption) -> Unit,
    val setGlassQuality: (GlassQuality) -> Unit,
    val setImmersive: (Boolean) -> Unit,
    val setGrid: (columns: Int, rows: Int) -> Unit,
    val resetLayout: () -> Unit,
    val movePinned: (packageName: String, delta: Int) -> Unit,
    val unpin: (packageName: String) -> Unit,
    val resetDock: () -> Unit,
    val openAllApps: () -> Unit,
)

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    glassPath: GlassPath,
    pinnedApps: List<AppInfo>,
    vehicleSource: String,
    actions: SettingsActions,
) {
    val context = LocalContext.current
    val screen = remember { context.readScreenInfo() }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(LauncherConfig.SAFE_PADDING),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Back", onClick = actions.onClose, icon = Icons.AutoMirrored.Filled.ArrowBack)
            Spacer(Modifier.width(24.dp))
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))

        LazyColumn(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Section("Appearance") {
                    Label("Accent colour")
                    AccentPicker(settings.accent, actions.setAccent)
                    Spacer(Modifier.height(20.dp))
                    Label("Glass quality")
                    Segmented(
                        options = GlassQuality.entries.map { it.label },
                        selectedIndex = GlassQuality.entries.indexOf(settings.glassQuality),
                        onSelect = { actions.setGlassQuality(GlassQuality.entries[it]) },
                    )
                    Note("Active on this head unit: ${glassPath.description}")
                    Note("Full = most blur. Lite = lighter blur (Android 12+) or tint only. Off = solid cards, fastest.")
                }
            }

            item {
                Section("Home screen") {
                    Label("Grid size")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Stepper("Columns", settings.gridColumns, LauncherConfig.GRID_COLUMN_RANGE) { actions.setGrid(it, settings.gridRows) }
                        Spacer(Modifier.width(32.dp))
                        Stepper("Rows", settings.gridRows, LauncherConfig.GRID_ROW_RANGE) { actions.setGrid(settings.gridColumns, it) }
                    }
                    Note("Widgets that no longer fit are moved to free space, or removed if there is none.")
                    Spacer(Modifier.height(12.dp))
                    ConfirmGlassButton("Reset layout", "Tap again to reset", onConfirm = actions.resetLayout, icon = Icons.Filled.Refresh)
                    Note("To edit widgets: long-press the home screen or tap the pencil. Parked only.")
                }
            }

            item {
                Section("Dock") {
                    if (pinnedApps.isEmpty()) Note("No apps pinned.")
                    pinnedApps.forEachIndexed { index, app ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app, 48.dp)
                            Spacer(Modifier.width(16.dp))
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            RoundButton(Icons.Filled.KeyboardArrowUp, "Move up", enabled = index > 0) { actions.movePinned(app.packageName, -1) }
                            Spacer(Modifier.width(8.dp))
                            RoundButton(Icons.Filled.KeyboardArrowDown, "Move down", enabled = index < pinnedApps.lastIndex) { actions.movePinned(app.packageName, 1) }
                            Spacer(Modifier.width(8.dp))
                            RoundButton(Icons.Filled.Close, "Remove from dock") { actions.unpin(app.packageName) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row {
                        GlassButton("Add apps", onClick = actions.openAllApps)
                        Spacer(Modifier.width(12.dp))
                        ConfirmGlassButton("Reset dock", "Tap again to reset", onConfirm = actions.resetDock, icon = Icons.Filled.Refresh)
                    }
                    Note("Add apps: open All apps and long-press an app. Up to ${LauncherConfig.MAX_DOCK_APPS} apps.")
                }
            }

            item {
                Section("System") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Hide status and navigation bars", style = MaterialTheme.typography.bodyLarge)
                            Note("Swipe from the screen edge to show them briefly. Leave OFF if DiLink needs its bars.")
                        }
                        Switch(
                            checked = settings.immersive,
                            onCheckedChange = actions.setImmersive,
                            colors = SwitchDefaults.colors(checkedTrackColor = LocalAccent.current),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row {
                        GlassButton("Choose home app", onClick = { openHomeSettings(context) })
                        Spacer(Modifier.width(12.dp))
                        GlassButton("Android settings", onClick = { openSettings(context, Intent(Settings.ACTION_SETTINGS)) })
                    }
                    Note("\"Choose home app\" lets you switch back to the BYD launcher at any time.")
                }
            }

            item {
                Section("About") {
                    InfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    InfoRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.SUPPORTED_ABIS.firstOrNull() ?: "?"}")
                    InfoRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
                    InfoRow("Screen", screen.toString())
                    InfoRow("Glass", glassPath.description)
                    InfoRow("Vehicle data", vehicleSource)
                    InfoRow("Licence", "GPL-3.0. Source code and third-party notices: see the NOTICE file.")
                }
            }
        }
    }
}

private fun openHomeSettings(context: Context) {
    openSettings(context, Intent(Settings.ACTION_HOME_SETTINGS), fallback = Intent(Settings.ACTION_SETTINGS))
}

private fun openSettings(context: Context, intent: Intent, fallback: Intent? = null) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        try {
            if (fallback != null) context.startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) else throw e
        } catch (_: Exception) {
            Toast.makeText(context, "This head unit doesn't allow opening that screen", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassPanel(Modifier.widthIn(max = 960.dp).fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = LauncherColors.Divider)
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = LauncherColors.TextSecondary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LauncherColors.TextSecondary, modifier = Modifier.width(160.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentPicker(selected: AccentOption, onSelect: (AccentOption) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccentOption.entries.forEach { option ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(LauncherConfig.MIN_TOUCH)
                        .clip(CircleShape)
                        .background(option.color)
                        .border(3.dp, if (option == selected) Color.White else Color.Transparent, CircleShape)
                        .clickable { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (option == selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.Black.copy(alpha = 0.75f))
                }
                Spacer(Modifier.height(4.dp))
                Text(option.label, style = MaterialTheme.typography.bodySmall, color = LauncherColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun Segmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .clip(RoundedCornerShape(32.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val selected = i == selectedIndex
            Box(
                Modifier
                    .height(LauncherConfig.MIN_TOUCH - 8.dp)
                    .widthIn(min = 120.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (selected) accent.copy(alpha = 0.85f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(100.dp))
        RoundText("−", enabled = value > range.first) { onChange(value - 1) }
        Text("$value", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        RoundText("+", enabled = value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun RoundText(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(LauncherConfig.MIN_TOUCH)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.10f else 0.03f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.headlineSmall, color = if (enabled) LauncherColors.TextPrimary else LauncherColors.TextSecondary)
    }
}

@Composable
private fun RoundButton(icon: ImageVector, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(LauncherConfig.MIN_TOUCH)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.10f else 0.03f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = if (enabled) LauncherColors.TextPrimary else LauncherColors.TextSecondary)
    }
}
