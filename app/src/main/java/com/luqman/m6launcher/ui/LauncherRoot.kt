package com.luqman.m6launcher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luqman.m6launcher.data.LauncherSettings
import com.luqman.m6launcher.ui.apps.AllAppsOverlay
import com.luqman.m6launcher.ui.components.LauncherBackdrop
import com.luqman.m6launcher.ui.components.LocalIconCache
import com.luqman.m6launcher.ui.glass.GlassConfig
import com.luqman.m6launcher.ui.glass.GlassPath
import com.luqman.m6launcher.ui.glass.GlassQuality
import com.luqman.m6launcher.ui.glass.LocalGlass
import com.luqman.m6launcher.ui.glass.resolveGlassPath
import com.luqman.m6launcher.ui.home.HomeActions
import com.luqman.m6launcher.ui.home.HomeScreen
import com.luqman.m6launcher.ui.home.HomeUiState
import com.luqman.m6launcher.ui.settings.SettingsActions
import com.luqman.m6launcher.ui.settings.SettingsScreen
import com.luqman.m6launcher.ui.theme.AccentOption
import com.luqman.m6launcher.ui.theme.LauncherTheme
import com.luqman.m6launcher.widgets.WidgetContext
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.Flow

enum class Screen { HOME, SETTINGS }

/** Top of the UI tree: theme, glass setup, background, and switching between screens. */
@Composable
fun LauncherRoot(
    vm: LauncherViewModel,
    homePresses: Flow<Unit>,
    onGlassPathResolved: (GlassPath) -> Unit,
    onImmersiveChange: (Boolean) -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val accent = settings?.accent ?: AccentOption.RED
    val glassPath = resolveGlassPath(settings?.glassQuality ?: GlassQuality.LITE)
    val hazeState = rememberHazeState()

    LaunchedEffect(glassPath) { onGlassPathResolved(glassPath) }
    LaunchedEffect(settings?.immersive) { settings?.let { onImmersiveChange(it.immersive) } }

    LauncherTheme(accent = accent.color) {
        Box(Modifier.fillMaxSize()) {
            LauncherBackdrop(
                accent = accent.color,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glassPath.usesBlur) Modifier.hazeSource(hazeState) else Modifier),
            )
            // Until settings are read (a few ms), show only the background: no flash of the wrong layout.
            val loaded = settings
            if (loaded != null) {
                CompositionLocalProvider(
                    LocalGlass provides GlassConfig(glassPath, if (glassPath.usesBlur) hazeState else null),
                    LocalIconCache provides vm.iconCache,
                ) {
                    LauncherContent(vm, loaded, glassPath, homePresses)
                }
            }
        }
    }
}

@Composable
private fun LauncherContent(
    vm: LauncherViewModel,
    settings: LauncherSettings,
    glassPath: GlassPath,
    homePresses: Flow<Unit>,
) {
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var allAppsOpen by rememberSaveable { mutableStateOf(false) }

    val editMode by vm.editMode.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val spec by vm.gridSpec.collectAsStateWithLifecycle()
    val pinnedApps by vm.pinnedApps.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val vehicle by vm.vehicle.collectAsStateWithLifecycle()

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    // Pressing the Home button while already home: close everything and return to the main view.
    LaunchedEffect(homePresses) {
        homePresses.collect {
            allAppsOpen = false
            screen = Screen.HOME
            vm.exitEditMode()
        }
    }

    // A launcher never exits on Back. Back only closes what is open.
    BackHandler(enabled = true) {
        when {
            allAppsOpen -> allAppsOpen = false
            screen == Screen.SETTINGS -> screen = Screen.HOME
            editMode -> vm.exitEditMode()
            else -> Unit
        }
    }

    val widgetContext = remember(vehicle, pinnedApps, catalog) {
        WidgetContext(
            vehicle = vehicle,
            pinnedApps = pinnedApps,
            launchApp = { vm.launch(it) },
            launchPackage = { vm.launchPackage(it) },
            isInstalled = { pkg -> catalog.apps.any { it.packageName == pkg } },
        )
    }

    when (screen) {
        Screen.HOME -> HomeScreen(
            state = HomeUiState(layout, spec, editMode, pinnedApps, widgetContext),
            actions = HomeActions(
                onEnterEdit = { if (!vm.enterEditMode()) toast("Editing is only available while parked") },
                onExitEdit = vm::exitEditMode,
                onOpenSettings = { screen = Screen.SETTINGS },
                onOpenAllApps = { allAppsOpen = true },
                onLaunchApp = { vm.launch(it) },
                onMoveWidget = { id, col, row -> if (!vm.moveWidget(id, col, row)) toast("Can't drop there. Make space first.") },
                onResizeWidget = { id -> if (!vm.resizeWidget(id)) toast("No room to resize here. Move it first.") },
                onRemoveWidget = vm::removeWidget,
                onAddWidget = { type, size ->
                    if (!vm.addWidget(type.id, size)) toast("No free space for ${type.displayName} ${size.label}")
                },
                onResetLayout = vm::resetLayout,
            ),
        )
        Screen.SETTINGS -> SettingsScreen(
            settings = settings,
            glassPath = glassPath,
            pinnedApps = pinnedApps,
            vehicleSource = vehicle.sourceLabel,
            actions = SettingsActions(
                onClose = { screen = Screen.HOME },
                setAccent = vm::setAccent,
                setGlassQuality = vm::setGlassQuality,
                setImmersive = vm::setImmersive,
                setGrid = vm::setGrid,
                resetLayout = vm::resetLayout,
                movePinned = vm::movePinned,
                unpin = vm::unpin,
                resetDock = vm::resetDock,
                openAllApps = { allAppsOpen = true },
            ),
        )
    }

    AnimatedVisibility(
        visible = allAppsOpen,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(120)),
    ) {
        AllAppsOverlay(
            apps = catalog.apps,
            loaded = catalog.loaded,
            pinnedPackages = remember(pinnedApps) { pinnedApps.map { it.packageName }.toSet() },
            onLaunch = { app ->
                if (vm.launch(app)) allAppsOpen = false
            },
            onTogglePin = { app ->
                when (vm.togglePin(app)) {
                    PinResult.PINNED -> toast("${app.label} pinned to dock")
                    PinResult.UNPINNED -> toast("${app.label} removed from dock")
                    PinResult.DOCK_FULL -> toast("Dock is full. Remove an app first.")
                }
            },
            onClose = { allAppsOpen = false },
        )
    }
}
