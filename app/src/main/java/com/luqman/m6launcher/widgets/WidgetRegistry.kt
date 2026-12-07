package com.luqman.m6launcher.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.luqman.m6launcher.data.AppInfo
import com.luqman.m6launcher.vehicle.VehicleState

/** Stable ids saved in the layout JSON. Never rename one, or saved layouts lose that widget. */
object WidgetIds {
    const val CAR = "car"
    const val BATTERY = "battery"
    const val WEATHER = "weather"
    const val ERP = "erp"
    const val CARPARK = "carpark"
    const val EV_CHARGER = "ev_charger"
    const val MAP = "map"
    const val MEDIA = "media"
    const val SENTRY = "sentry"
    const val QUICK_LAUNCH = "quick_launch"
}

/** What a widget can read and do. Widgets get everything through here, never from globals. */
@Immutable
class WidgetContext(
    val vehicle: VehicleState,
    val pinnedApps: List<AppInfo>,
    val launchApp: (AppInfo) -> Unit,
    val launchPackage: (String) -> Unit,
    val isInstalled: (String) -> Boolean,
)

/**
 * One kind of widget in the catalog.
 * Per-widget settings arrive in v3; the field is here so the registry shape won't change.
 */
@Immutable
class WidgetType(
    val id: String,
    val displayName: String,
    val description: String,
    val allowedSizes: List<WidgetSize>,
    val hasSettings: Boolean = false,
    val content: @Composable (ctx: WidgetContext, size: WidgetSize) -> Unit,
)

object WidgetRegistry {
    val all: List<WidgetType> = listOf(
        WidgetType(
            WidgetIds.CAR, "Car", "Car picture with range, battery and cabin temperature",
            listOf(WidgetSize.S2x2, WidgetSize.S3x2, WidgetSize.S2x1, WidgetSize.S3x1, WidgetSize.S1x2),
        ) { ctx, size -> CarWidget(ctx, size) },
        WidgetType(
            WidgetIds.BATTERY, "Battery & range", "Charge level, range and battery health",
            listOf(WidgetSize.S1x1, WidgetSize.S2x1, WidgetSize.S2x2),
        ) { ctx, size -> BatteryWidget(ctx, size) },
        WidgetType(
            WidgetIds.WEATHER, "Weather", "NEA forecast for your area (live in v2)",
            listOf(WidgetSize.S1x1, WidgetSize.S2x1, WidgetSize.S2x2),
        ) { _, size -> WeatherWidget(size) },
        WidgetType(
            WidgetIds.ERP, "ERP", "ERP rate at the next gantry (live in v2)",
            listOf(WidgetSize.S1x1, WidgetSize.S2x1),
        ) { _, size -> ErpWidget(size) },
        WidgetType(
            WidgetIds.CARPARK, "Carparks", "Nearby carparks with free lots (live in v2)",
            listOf(WidgetSize.S2x1, WidgetSize.S2x2, WidgetSize.S1x2, WidgetSize.S3x1),
        ) { _, size -> CarparkWidget(size) },
        WidgetType(
            WidgetIds.EV_CHARGER, "EV charger", "Nearest charging point (v2)",
            listOf(WidgetSize.S1x1, WidgetSize.S2x1),
        ) { _, size -> EvChargerWidget(size) },
        WidgetType(
            WidgetIds.MAP, "Map", "Dark map with LTA layers (real map in v2)",
            listOf(WidgetSize.S3x2, WidgetSize.S2x2, WidgetSize.S4x2, WidgetSize.S3x3, WidgetSize.S4x3),
        ) { _, size -> MapWidget(size) },
        WidgetType(
            WidgetIds.MEDIA, "Media", "YouTube and music (players in v2)",
            listOf(WidgetSize.S2x1, WidgetSize.S2x2, WidgetSize.S3x1, WidgetSize.S3x2),
        ) { ctx, size -> MediaWidget(ctx, size) },
        WidgetType(
            WidgetIds.SENTRY, "Sentry", "Sentry status from the OverDrive app (v2)",
            listOf(WidgetSize.S1x1, WidgetSize.S2x1),
        ) { _, size -> SentryWidget(size) },
        WidgetType(
            WidgetIds.QUICK_LAUNCH, "Quick launch", "Your dock apps as big tiles",
            listOf(WidgetSize.S2x1, WidgetSize.S3x1, WidgetSize.S2x2, WidgetSize.S3x2, WidgetSize.S1x1),
        ) { ctx, size -> QuickLaunchWidget(ctx, size) },
    )

    private val byId = all.associateBy { it.id }

    fun find(id: String): WidgetType? = byId[id]
}
