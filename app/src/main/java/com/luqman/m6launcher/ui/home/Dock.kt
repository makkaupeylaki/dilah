package com.luqman.m6launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.ui.components.AppIcon
import com.luqman.m6launcher.ui.components.GridDotsIcon
import com.luqman.m6launcher.ui.glass.GlassPanel
import com.luqman.m6launcher.ui.theme.LauncherColors

/** The glass dock: pinned apps plus the "All apps" button. */
@Composable
fun Dock(
    apps: List<AppInfo>,
    compact: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onOpenAllApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = if (compact) 72.dp else 84.dp
    val icon = if (compact) 52.dp else 60.dp
    GlassPanel(modifier, shape = RoundedCornerShape(44.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            apps.take(LauncherConfig.MAX_DOCK_APPS).forEach { app ->
                Box(
                    Modifier.size(target).clip(CircleShape).clickable { onLaunch(app) },
                    contentAlignment = Alignment.Center,
                ) { AppIcon(app, icon) }
            }
            if (apps.isEmpty()) {
                Text(
                    "Long-press an app in All apps to pin it here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LauncherColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
            Box(Modifier.width(1.dp).height(target * 0.5f).background(LauncherColors.Border))
            Box(
                Modifier.size(target).clip(CircleShape)
                    .clickable(onClick = onOpenAllApps)
                    .semantics { contentDescription = "All apps" },
                contentAlignment = Alignment.Center,
            ) { GridDotsIcon(icon * 0.5f) }
        }
    }
}
