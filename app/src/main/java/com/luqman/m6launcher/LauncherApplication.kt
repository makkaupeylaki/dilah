package com.luqman.m6launcher

import android.app.Application
import com.luqman.m6launcher.data.AppRepository
import com.luqman.m6launcher.data.SettingsRepository
import com.luqman.m6launcher.vehicle.FakeVehicleDataSource
import com.luqman.m6launcher.vehicle.VehicleDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Starts once per process and holds the app-wide singletons (simple manual dependency injection). */
class LauncherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    /** Lives as long as the process. Used for work that must not stop when the screen changes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(app)
    val apps = AppRepository(app, appScope)

    /**
     * v1: placeholder data only ("--" everywhere).
     * v2 adds BydVehicleDataSource and uses BuildConfig.USE_FAKE_VEHICLE_DATA to choose.
     */
    val vehicle: VehicleDataSource = FakeVehicleDataSource()
}
