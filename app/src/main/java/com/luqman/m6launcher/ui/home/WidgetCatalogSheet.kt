package com.luqman.m6launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.ui.components.GlassIconButton
import com.luqman.m6launcher.ui.glass.GlassPanel
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.widgets.WidgetRegistry
import com.luqman.m6launcher.widgets.WidgetSize
import com.luqman.m6launcher.widgets.WidgetType

/** Pick a widget and a size. It is placed in the first free space; then drag it where you like. */
@Composable
fun WidgetCatalogSheet(
    onAdd: (WidgetType, WidgetSize) -> Unit,
    onClose: () -> Unit,
) {
    val noRipple = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            Modifier
                .fillMaxWidth(0.82f)
                .fillMaxHeight(0.92f)
                // Taps inside the sheet must not close it.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            tintAlpha = 0.84f,
        ) {
            Column(Modifier.fillMaxSize().padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Add a widget", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Tap a size. It goes in the first free space; then drag it where you want.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LauncherColors.TextSecondary,
                        )
                    }
                    GlassIconButton(Icons.Filled.Close, "Close", onClose)
                }
                Spacer(Modifier.height(16.dp))
                LazyColumn(Modifier.fillMaxSize()) {
                    items(WidgetRegistry.all, key = { it.id }) { type ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 16.dp)) {
                                Text(type.displayName, style = MaterialTheme.typography.titleLarge)
                                Text(type.description, style = MaterialTheme.typography.bodyMedium, color = LauncherColors.TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                type.allowedSizes.forEach { size ->
                                    Box(
                                        Modifier
                                            .size(width = 80.dp, height = LauncherConfig.MIN_TOUCH)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable { onAdd(type, size) },
                                        contentAlignment = Alignment.Center,
                                    ) { Text(size.label, style = MaterialTheme.typography.labelLarge) }
                                }
                            }
                        }
                        HorizontalDivider(color = LauncherColors.Divider)
                    }
                    item { Spacer(Modifier.width(1.dp).height(24.dp)) }
                }
            }
        }
    }
}
