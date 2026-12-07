package com.luqman.m6launcher.ui.previews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.ui.components.LauncherBackdrop
import com.luqman.m6launcher.ui.glass.GlassConfig
import com.luqman.m6launcher.ui.glass.GlassPath
import com.luqman.m6launcher.ui.glass.LocalGlass
import com.luqman.m6launcher.ui.home.HomeActions
import com.luqman.m6launcher.ui.home.HomeScreen
import com.luqman.m6launcher.ui.home.HomeUiState
import com.luqman.m6launcher.ui.theme.AccentOption
import com.luqman.m6launcher.ui.theme.LauncherTheme
import com.luqman.m6launcher.vehicle.VehicleState
import com.luqman.m6launcher.widgets.DefaultLayout
import com.luqman.m6launcher.widgets.GridSpec
import com.luqman.m6launcher.widgets.WidgetContext

/*
 * Android Studio previews at common head-unit sizes. Open this file and click "Split" or "Design"
 * at the top right of the editor. Previews use tinted glass (no blur) and letter icons.
 */

private val sampleApps = listOf("Maps", "Waze", "Spotify", "YouTube", "Phone", "Settings")
    .map { AppInfo("sample.${it.lowercase()}", "Main", it) }

@Composable
private fun HomePreview(editMode: Boolean = false) {
    val spec = GridSpec(6, 3)
    val ctx = WidgetContext(VehicleState(), sampleApps, {}, {}, { false })
    LauncherTheme(AccentOption.RED.color) {
        CompositionLocalProvider(LocalGlass provides GlassConfig(GlassPath.TINT_ONLY, null)) {
            Box(Modifier.fillMaxSize()) {
                LauncherBackdrop(AccentOption.RED.color, Modifier.fillMaxSize())
                HomeScreen(
                    state = HomeUiState(DefaultLayout.build(spec), spec, editMode, sampleApps, ctx),
                    actions = HomeActions({}, {}, {}, {}, {}, { _, _, _ -> }, {}, {}, { _, _ -> }, {}),
                )
            }
        }
    }
}

@Preview(name = "1280x720 @160dpi", device = "spec:width=1280dp,height=720dp,dpi=160", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun Home1280x720() = HomePreview()

@Preview(name = "1920x720 @240dpi (wide, short)", device = "spec:width=1280dp,height=480dp,dpi=240", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun Home1920x720() = HomePreview()

@Preview(name = "1920x1080 @240dpi", device = "spec:width=1280dp,height=720dp,dpi=240", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun Home1920x1080() = HomePreview()

@Preview(name = "Odd: 1024x600 @160dpi", device = "spec:width=1024dp,height=600dp,dpi=160", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HomeOdd1024x600() = HomePreview()

@Preview(name = "Edit mode 1920x1080", device = "spec:width=1280dp,height=720dp,dpi=240", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HomeEditMode() = HomePreview(editMode = true)
