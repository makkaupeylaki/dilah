package com.luqman.m6launcher.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.ui.components.ClockAndDate
import com.luqman.m6launcher.ui.components.ClockSize
import com.luqman.m6launcher.ui.components.ConfirmGlassButton
import com.luqman.m6launcher.ui.components.GlassButton
import com.luqman.m6launcher.ui.components.GlassIconButton
import com.luqman.m6launcher.widgets.GridSpec
import com.luqman.m6launcher.widgets.WidgetContext
import com.luqman.m6launcher.widgets.WidgetPlacement
import com.luqman.m6launcher.widgets.WidgetSize
import com.luqman.m6launcher.widgets.WidgetType

/** Everything the home screen shows. Plain data, so previews can fake it. */
data class HomeUiState(
    val layout: List<WidgetPlacement>,
    val spec: GridSpec,
    val editMode: Boolean,
    val pinnedApps: List<AppInfo>,
    val widgetContext: WidgetContext,
)

/** Everything the home screen can ask for. */
class HomeActions(
    val onEnterEdit: () -> Unit,
    val onExitEdit: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenAllApps: () -> Unit,
    val onLaunchApp: (AppInfo) -> Unit,
    val onMoveWidget: (id: String, col: Int, row: Int) -> Unit,
    val onResizeWidget: (id: String) -> Unit,
    val onRemoveWidget: (id: String) -> Unit,
    val onAddWidget: (WidgetType, WidgetSize) -> Unit,
    val onResetLayout: () -> Unit,
)

@Composable
fun HomeScreen(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    var catalogOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.editMode) { if (!state.editMode) catalogOpen = false }

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Wide, short screens (e.g. 1920x720 at high density) put the clock in the bottom bar
        // next to the dock, so the widget grid keeps as much height as possible.
        val short = maxHeight < 560.dp
        val compact = maxHeight < 680.dp
        val spacing = if (compact) 12.dp else 20.dp

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(LauncherConfig.SAFE_PADDING),
        ) {
            if (!short) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ClockAndDate(
                        size = if (compact) ClockSize.MEDIUM else ClockSize.LARGE,
                        modifier = Modifier.weight(1f),
                    )
                    TopActions(state.editMode, actions, onAddWidget = { catalogOpen = true })
                }
                Spacer(Modifier.height(spacing))
            }

            WidgetGrid(
                layout = state.layout,
                spec = state.spec,
                editMode = state.editMode,
                ctx = state.widgetContext,
                onLongPress = actions.onEnterEdit,
                onMove = actions.onMoveWidget,
                onResize = actions.onResizeWidget,
                onRemove = actions.onRemoveWidget,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Spacer(Modifier.height(spacing))

            if (short) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ClockAndDate(size = ClockSize.SMALL)
                    Box(Modifier.weight(1f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        // While editing, the dock steps aside to make room for the edit buttons.
                        if (!state.editMode) {
                            Dock(state.pinnedApps, compact = true, onLaunch = actions.onLaunchApp, onOpenAllApps = actions.onOpenAllApps)
                        }
                    }
                    TopActions(state.editMode, actions, onAddWidget = { catalogOpen = true })
                }
            } else {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Dock(
                        apps = state.pinnedApps,
                        compact = compact,
                        onLaunch = actions.onLaunchApp,
                        onOpenAllApps = actions.onOpenAllApps,
                    )
                }
            }
        }

        if (catalogOpen) {
            WidgetCatalogSheet(
                onAdd = { type, size ->
                    actions.onAddWidget(type, size)
                    catalogOpen = false
                },
                onClose = { catalogOpen = false },
            )
        }
    }
}

/** Edit + Settings buttons, or the edit-mode buttons (Add widget, Reset layout, Done). */
@Composable
private fun TopActions(editMode: Boolean, actions: HomeActions, onAddWidget: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (editMode) {
            GlassButton("Add widget", onClick = onAddWidget, icon = Icons.Filled.Add)
            Spacer(Modifier.width(12.dp))
            ConfirmGlassButton("Reset layout", "Tap again to reset", onConfirm = actions.onResetLayout, icon = Icons.Filled.Refresh)
            Spacer(Modifier.width(12.dp))
            GlassButton("Done", onClick = actions.onExitEdit, icon = Icons.Filled.Check, highlighted = true)
        } else {
            GlassIconButton(Icons.Filled.Edit, "Edit home screen", actions.onEnterEdit)
            Spacer(Modifier.width(12.dp))
            GlassIconButton(Icons.Filled.Settings, "Settings", actions.onOpenSettings)
        }
    }
}
