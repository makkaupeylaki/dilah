package com.luqman.m6launcher.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads app icons off the main thread and keeps them in memory (capped at about 24 MB),
 * so scrolling the app grid stays smooth on a slow head unit.
 */
class IconCache(context: Context) {
    private val pm = context.packageManager

    /** One fixed bitmap size (80dp, capped) so each icon is decoded only once. */
    private val iconPx: Int = (80 * context.resources.displayMetrics.density).toInt().coerceIn(96, 192)

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    fun peek(app: AppInfo): Bitmap? = cache.get(app.key)

    suspend fun load(app: AppInfo): Bitmap? {
        cache.get(app.key)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val drawable = try {
                    pm.getActivityIcon(ComponentName(app.packageName, app.activityName))
                } catch (e: Exception) {
                    pm.getApplicationIcon(app.packageName)
                }
                drawable.toBitmap(iconPx, iconPx, Bitmap.Config.ARGB_8888).also { cache.put(app.key, it) }
            } catch (e: Exception) {
                Log.w("M6Icons", "No icon for ${app.key}", e)
                null
            }
        }
    }

    fun invalidate(packageName: String) {
        cache.snapshot().keys.filter { it.startsWith("$packageName/") }.forEach { cache.remove(it) }
    }
}
