package com.luqman.m6launcher.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One launchable app (one launcher icon). */
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
) {
    val key: String get() = "$packageName/$activityName"
}

/** Installed apps plus the packages that handle "phone" and "settings" on this head unit. */
data class AppCatalog(
    val apps: List<AppInfo> = emptyList(),
    val dialerPackage: String? = null,
    val settingsPackage: String? = null,
    val loaded: Boolean = false,
)

/**
 * Lists launchable apps, keeps the list fresh when apps are installed or removed,
 * and launches apps safely (a failed launch shows a toast, never a crash).
 */
class AppRepository(private val context: Context, private val scope: CoroutineScope) {
    private val pm: PackageManager = context.packageManager
    private val _catalog = MutableStateFlow(AppCatalog())
    val catalog: StateFlow<AppCatalog> = _catalog.asStateFlow()

    val iconCache = IconCache(context)
    private var refreshJob: Job? = null

    init {
        refresh()
        registerPackageCallback()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch(Dispatchers.IO) {
            _catalog.value = AppCatalog(
                apps = queryLaunchableApps(),
                dialerPackage = resolvePackage(Intent(Intent.ACTION_DIAL)),
                settingsPackage = resolvePackage(Intent(Settings.ACTION_SETTINGS)),
                loaded = true,
            )
        }
    }

    private fun queryLaunchableApps(): List<AppInfo> = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        queryActivities(intent)
            .mapNotNull { ri ->
                val ai = ri.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) return@mapNotNull null
                val label = ri.loadLabel(pm).toString().trim().orEmpty().ifEmpty { ai.packageName }
                AppInfo(ai.packageName, ai.name, label)
            }
            .distinctBy { it.key }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    } catch (e: Exception) {
        Log.e(TAG, "Could not list apps", e)
        emptyList()
    }

    private fun queryActivities(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    private fun resolvePackage(intent: Intent): String? = try {
        val ri = if (Build.VERSION.SDK_INT >= 33) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        // "android" means the system chooser, i.e. no single default app.
        ri?.activityInfo?.packageName?.takeIf { it != "android" }
    } catch (e: Exception) {
        null
    }

    /** LauncherApps tells launchers when apps are installed, updated or removed. */
    private fun registerPackageCallback() {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(packageName)
            override fun onPackageAdded(packageName: String, user: UserHandle) = changed(packageName)
            override fun onPackageChanged(packageName: String, user: UserHandle) = changed(packageName)
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
                packageNames.forEach(::changed)
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
                packageNames.forEach(::changed)
        }
        try {
            launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        } catch (e: Exception) {
            Log.w(TAG, "Could not watch for app changes; list refreshes on next start", e)
        }
    }

    private fun changed(packageName: String) {
        iconCache.invalidate(packageName)
        refresh()
    }

    /** Opens an app. Returns false (and shows a short toast) if it could not be opened. */
    fun launch(app: AppInfo): Boolean {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Direct launch failed for ${app.key}, trying package launch intent", e)
            launchPackage(app.packageName, app.label)
        }
    }

    /** Opens an app by package name using its default launch intent. */
    fun launchPackage(packageName: String, label: String = packageName): Boolean {
        return try {
            val intent = pm.getLaunchIntentForPackage(packageName)
                ?: throw ActivityNotFoundException("No launch intent for $packageName")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Launch failed for $packageName", e)
            Toast.makeText(context, "Couldn't open $label", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun isInstalled(packageName: String): Boolean = _catalog.value.apps.any { it.packageName == packageName }

    private companion object {
        const val TAG = "M6Apps"
    }
}
