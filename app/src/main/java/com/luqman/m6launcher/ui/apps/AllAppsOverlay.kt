package com.luqman.m6launcher.ui.apps

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.ui.components.AccentDot
import com.luqman.m6launcher.ui.components.AppIcon
import com.luqman.m6launcher.ui.components.GlassIconButton
import com.luqman.m6launcher.ui.glass.GlassPanel
import com.luqman.m6launcher.ui.theme.LauncherColors
import com.luqman.m6launcher.ui.theme.LocalAccent

/** Full-screen glass list of every app: alphabetical, searchable. Tap opens, long-press pins. */
@Composable
fun AllAppsOverlay(
    apps: List<AppInfo>,
    loaded: Boolean,
    pinnedPackages: Set<String>,
    onLaunch: (AppInfo) -> Unit,
    onTogglePin: (AppInfo) -> Unit,
    onClose: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
    }
    val focus = LocalFocusManager.current
    val accent = LocalAccent.current

    GlassPanel(
        Modifier
            .fillMaxSize()
            // Stops touches falling through to the home screen underneath.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focus.clearFocus() },
        shape = RectangleShape,
        tintAlpha = 0.86f,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(LauncherConfig.SAFE_PADDING),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("All apps", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(24.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search apps") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Clear search") }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    shape = RoundedCornerShape(32.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LauncherColors.Border,
                        cursorColor = accent,
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = LauncherConfig.MIN_TOUCH),
                )
                Spacer(Modifier.width(16.dp))
                GlassIconButton(Icons.Filled.Close, "Close", onClose)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap to open. Long-press to pin to or unpin from the dock (max ${LauncherConfig.MAX_DOCK_APPS}).",
                style = MaterialTheme.typography.bodySmall,
                color = LauncherColors.TextSecondary,
            )
            Spacer(Modifier.height(16.dp))

            when {
                !loaded -> CenterMessage("Loading apps…")
                filtered.isEmpty() -> CenterMessage(if (apps.isEmpty()) "No apps found" else "No apps match \"$query\"")
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 136.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { it.key }) { app ->
                        AppGridItem(
                            app = app,
                            pinned = app.packageName in pinnedPackages,
                            onClick = { onLaunch(app) },
                            onLongClick = { onTogglePin(app) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterMessage(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = LauncherColors.TextSecondary)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(app: AppInfo, pinned: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            AppIcon(app, 72.dp)
            if (pinned) AccentDot(Modifier.align(Alignment.TopEnd), size = 12.dp)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            app.label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
