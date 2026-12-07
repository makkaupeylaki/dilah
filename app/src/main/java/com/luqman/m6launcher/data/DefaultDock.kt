package com.luqman.m6launcher.data

import com.luqman.m6launcher.LauncherConfig

/** Picks the dock apps used until you change the dock yourself. */
object DefaultDock {
    private const val GOOGLE_MAPS = "com.google.android.apps.maps"
    private const val WAZE = "com.waze"
    private const val SPOTIFY = "com.spotify.music"
    private const val YOUTUBE = "com.google.android.youtube"
    private const val YOUTUBE_MUSIC = "com.google.android.apps.youtube.music"

    /**
     * Whichever of Maps, Waze, Spotify, YouTube, YouTube Music, Phone and Settings are installed.
     * Phone and Settings are found by asking Android which app handles them, because
     * BYD may use its own packages. Tops up with the first installed apps if fewer than 5 are found.
     */
    fun pick(catalog: AppCatalog): List<String> {
        val installed = catalog.apps.map { it.packageName }.toSet()
        val preferred = listOfNotNull(
            GOOGLE_MAPS, WAZE, SPOTIFY, YOUTUBE, YOUTUBE_MUSIC,
            catalog.dialerPackage, catalog.settingsPackage,
        ).filter { it in installed }.distinct().toMutableList()

        if (preferred.size < 5) {
            catalog.apps.map { it.packageName }.distinct()
                .filterNot { it in preferred }
                .take(6 - preferred.size)
                .forEach { preferred += it }
        }
        return preferred.take(LauncherConfig.MAX_DOCK_APPS)
    }
}
