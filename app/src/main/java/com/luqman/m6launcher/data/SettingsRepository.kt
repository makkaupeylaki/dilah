package com.luqman.m6launcher.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luqman.m6launcher.LauncherConfig
import com.luqman.m6launcher.ui.glass.GlassQuality
import com.luqman.m6launcher.ui.theme.AccentOption
import com.luqman.m6launcher.widgets.WidgetPlacement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_settings")

/** Everything the user can change. Null means "never set, use the default". */
data class LauncherSettings(
    val accent: AccentOption = AccentOption.RED,
    val glassQuality: GlassQuality = GlassQuality.LITE,
    val immersive: Boolean = LauncherConfig.IMMERSIVE_MODE_DEFAULT,
    val gridColumns: Int = LauncherConfig.DEFAULT_GRID_COLUMNS,
    val gridRows: Int = LauncherConfig.DEFAULT_GRID_ROWS,
    val pinnedPackages: List<String>? = null,
    val layout: List<WidgetPlacement>? = null,
)

/** Reads and writes settings with Jetpack DataStore (async, safe, survives reboots). */
class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val ACCENT = stringPreferencesKey("accent")
        val GLASS = stringPreferencesKey("glass_quality")
        val IMMERSIVE = booleanPreferencesKey("immersive")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val PINNED = stringPreferencesKey("pinned_packages_json")
        val LAYOUT = stringPreferencesKey("widget_layout_json")
    }

    val settings: Flow<LauncherSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            LauncherSettings(
                accent = AccentOption.fromId(p[Keys.ACCENT]),
                glassQuality = GlassQuality.fromId(p[Keys.GLASS]),
                immersive = p[Keys.IMMERSIVE] ?: LauncherConfig.IMMERSIVE_MODE_DEFAULT,
                gridColumns = (p[Keys.GRID_COLUMNS] ?: LauncherConfig.DEFAULT_GRID_COLUMNS)
                    .coerceIn(LauncherConfig.GRID_COLUMN_RANGE),
                gridRows = (p[Keys.GRID_ROWS] ?: LauncherConfig.DEFAULT_GRID_ROWS)
                    .coerceIn(LauncherConfig.GRID_ROW_RANGE),
                pinnedPackages = p[Keys.PINNED]?.let { decode<List<String>>(it) },
                layout = p[Keys.LAYOUT]?.let { decode<List<WidgetPlacement>>(it) },
            )
        }

    /** A corrupt saved value falls back to the default instead of crashing. */
    private inline fun <reified T> decode(text: String): T? = try {
        json.decodeFromString<T>(text)
    } catch (e: Exception) {
        Log.w(TAG, "Ignoring unreadable saved value", e)
        null
    }

    suspend fun setAccent(accent: AccentOption) = store.edit { it[Keys.ACCENT] = accent.id }
    suspend fun setGlassQuality(quality: GlassQuality) = store.edit { it[Keys.GLASS] = quality.id }
    suspend fun setImmersive(enabled: Boolean) = store.edit { it[Keys.IMMERSIVE] = enabled }
    /** Grid size and the re-fitted layout are saved together, in one write. */
    suspend fun setGrid(columns: Int, rows: Int, layout: List<WidgetPlacement>) = store.edit {
        it[Keys.GRID_COLUMNS] = columns
        it[Keys.GRID_ROWS] = rows
        it[Keys.LAYOUT] = json.encodeToString(layout)
    }

    suspend fun setPinned(packages: List<String>) = store.edit { it[Keys.PINNED] = json.encodeToString(packages) }
    suspend fun resetPinned() = store.edit { it.remove(Keys.PINNED) }

    suspend fun setLayout(layout: List<WidgetPlacement>) = store.edit { it[Keys.LAYOUT] = json.encodeToString(layout) }
    suspend fun resetLayout() = store.edit { it.remove(Keys.LAYOUT) }

    private companion object {
        const val TAG = "M6Settings"
    }
}
