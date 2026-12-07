package com.luqman.m6launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luqman.m6launcher.ui.LauncherRoot
import com.luqman.m6launcher.ui.LauncherViewModel
import com.luqman.m6launcher.util.readScreenInfo
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * The home screen activity. Android starts it when you press Home (once it is the default launcher).
 * singleTask in the manifest means there is only ever one copy.
 */
class MainActivity : ComponentActivity() {

    /** Fires when Home is pressed while the launcher is already open. */
    private val homePresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        // One line in logcat with the facts we need when debugging on the car.
        Log.i(TAG, "Start: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), " +
            "${Build.MANUFACTURER} ${Build.MODEL}, ABI ${Build.SUPPORTED_ABIS.joinToString()}, screen ${readScreenInfo()}")

        setContent {
            val vm: LauncherViewModel = viewModel()
            LauncherRoot(
                vm = vm,
                homePresses = homePresses,
                onGlassPathResolved = { Log.i(TAG, "Glass path: ${it.name} - ${it.description}") },
                onImmersiveChange = ::applyImmersive,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) homePresses.tryEmit(Unit)
    }

    /**
     * Immersive mode hides the status and navigation bars. They can still be pulled in by swiping
     * from the edge, so DiLink's system controls stay reachable.
     */
    private fun applyImmersive(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (enabled) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private companion object {
        const val TAG = "M6Launcher"
    }
}
