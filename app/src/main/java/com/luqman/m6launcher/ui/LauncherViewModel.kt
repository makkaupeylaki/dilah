package com.luqman.m6launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luqman.m6launcher.LauncherApplication
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.data.AppCatalog
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.data.DefaultDock
import com.luqman.m6launcher.data.LauncherSettings
import com.luqman.m6launcher.ui.glass.GlassQuality
import com.luqman.m6launcher.ui.theme.AccentOption
import com.luqman.m6launcher.vehicle.VehicleState
import com.luqman.m6launcher.widgets.DefaultLayout
import com.luqman.m6launcher.widgets.GridSpec
import com.luqman.m6launcher.widgets.LayoutEngine
import com.luqman.m6launcher.widgets.WidgetPlacement
import com.luqman.m6launcher.widgets.WidgetRegistry
import com.luqman.m6launcher.widgets.WidgetSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Result of pinning/unpinning, so the screen can show the right message. */
enum class PinResult { PINNED, UNPINNED, DOCK_FULL }

/**
 * Holds the launcher's state and the actions that change it.
 * Survives screen redraws; all saving goes through SettingsRepository (DataStore).
 */
class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as LauncherApplication).container
    private val settingsRepo = container.settings
    private val appRepo = container.apps

    val iconCache = appRepo.iconCache

    /** Null until DataStore has been read once, so we never flash the wrong layout. */
    val settings: StateFlow<LauncherSettings?> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val catalog: StateFlow<AppCatalog> = appRepo.catalog

    val vehicle: StateFlow<VehicleState> =
        container.vehicle.state().stateIn(viewModelScope, SharingStarted.Eagerly, VehicleState())

    val gridSpec: StateFlow<GridSpec> = settings.filterNotNull()
        .map { GridSpec(it.gridColumns, it.gridRows) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, GridSpec(LauncherConfig.DEFAULT_GRID_COLUMNS, LauncherConfig.DEFAULT_GRID_ROWS))

    /** Pinned package names as stored, or the default dock if you never changed it. */
    private val pinnedPackages: StateFlow<List<String>> =
        combine(settings.filterNotNull(), catalog) { s, cat -> s.pinnedPackages ?: DefaultDock.pick(cat) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Dock apps that are actually installed. An uninstalled pinned app simply disappears from view. */
    val pinnedApps: StateFlow<List<AppInfo>> =
        combine(pinnedPackages, catalog) { pkgs, cat ->
            pkgs.mapNotNull { pkg -> cat.apps.firstOrNull { it.packageName == pkg } }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * The widget layout shown on screen. Edits update this immediately (no flicker while
     * DataStore saves), then get saved in the background.
     */
    private val _layout = MutableStateFlow<List<WidgetPlacement>>(emptyList())
    val layout: StateFlow<List<WidgetPlacement>> = _layout.asStateFlow()

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    init {
        viewModelScope.launch {
            settings.filterNotNull()
                .map { it.layout to GridSpec(it.gridColumns, it.gridRows) }
                .distinctUntilChanged()
                .collect { (saved, spec) ->
                    _layout.value = LayoutEngine.normalize(saved ?: DefaultLayout.build(spec), spec)
                }
        }
    }

    // ------------------------------------------------------------ edit mode

    /** Returns false if editing is not allowed right now (car moving). */
    fun enterEditMode(): Boolean {
        if (!vehicle.value.isParked) return false
        _editMode.value = true
        return true
    }

    fun exitEditMode() {
        _editMode.value = false
    }

    private fun commitLayout(newLayout: List<WidgetPlacement>) {
        _layout.value = newLayout
        viewModelScope.launch { settingsRepo.setLayout(newLayout) }
    }

    fun moveWidget(id: String, col: Int, row: Int): Boolean {
        val result = LayoutEngine.moveOrSwap(_layout.value, id, col, row, gridSpec.value) ?: return false
        commitLayout(result)
        return true
    }

    fun resizeWidget(id: String): Boolean {
        val placement = _layout.value.firstOrNull { it.id == id } ?: return false
        val type = WidgetRegistry.find(placement.type) ?: return false
        val result = LayoutEngine.resizeToNext(_layout.value, id, type.allowedSizes, gridSpec.value) ?: return false
        commitLayout(result)
        return true
    }

    fun removeWidget(id: String) = commitLayout(LayoutEngine.remove(_layout.value, id))

    fun addWidget(typeId: String, size: WidgetSize): Boolean {
        val result = LayoutEngine.add(_layout.value, typeId, size, gridSpec.value) ?: return false
        commitLayout(result)
        return true
    }

    fun resetLayout() {
        viewModelScope.launch { settingsRepo.resetLayout() }
    }

    // ------------------------------------------------------------ dock

    fun launch(app: AppInfo) = appRepo.launch(app)
    fun launchPackage(pkg: String) = appRepo.launchPackage(pkg)
    fun isInstalled(pkg: String) = appRepo.isInstalled(pkg)

    fun togglePin(app: AppInfo): PinResult {
        val current = pinnedPackages.value
        val updated: List<String>
        val result: PinResult
        if (app.packageName in current) {
            updated = current - app.packageName
            result = PinResult.UNPINNED
        } else {
            if (current.size >= LauncherConfig.MAX_DOCK_APPS) return PinResult.DOCK_FULL
            updated = current + app.packageName
            result = PinResult.PINNED
        }
        viewModelScope.launch { settingsRepo.setPinned(updated) }
        return result
    }

    fun movePinned(packageName: String, delta: Int) {
        val list = pinnedPackages.value.toMutableList()
        val from = list.indexOf(packageName)
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        viewModelScope.launch { settingsRepo.setPinned(list) }
    }

    fun unpin(packageName: String) {
        viewModelScope.launch { settingsRepo.setPinned(pinnedPackages.value - packageName) }
    }

    fun resetDock() {
        viewModelScope.launch { settingsRepo.resetPinned() }
    }

    // ------------------------------------------------------------ settings

    fun setAccent(accent: AccentOption) {
        viewModelScope.launch { settingsRepo.setAccent(accent) }
    }

    fun setGlassQuality(quality: GlassQuality) {
        viewModelScope.launch { settingsRepo.setGlassQuality(quality) }
    }

    fun setImmersive(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setImmersive(enabled) }
    }

    fun setGrid(columns: Int, rows: Int) {
        val c = columns.coerceIn(LauncherConfig.GRID_COLUMN_RANGE)
        val r = rows.coerceIn(LauncherConfig.GRID_ROW_RANGE)
        // Widgets that no longer fit are moved to free space (or dropped if there is none).
        val refitted = LayoutEngine.normalize(_layout.value, GridSpec(c, r))
        viewModelScope.launch { settingsRepo.setGrid(c, r, refitted) }
    }
}
