package com.luqman.m6launcher.vehicle

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Everything the launcher shows about the car. Every field is nullable:
 * null means "unknown", and the UI shows "--". We never invent numbers.
 */
data class VehicleState(
    val batteryPercent: Int? = null,
    val rangeKm: Int? = null,
    val cabinTempC: Double? = null,
    /** State of health. Only shown if the BYD service really exposes it (checked in v2). */
    val batteryHealthPercent: Int? = null,
    val speedKmh: Double? = null,
    val sourceLabel: String = "No vehicle data",
) {
    /**
     * Editing the home screen is parked-only. In v1 we cannot read speed, so speed is null
     * and editing is allowed. Only edit while parked. v2 wires real speed in here.
     */
    val isParked: Boolean get() = speedKmh == null || speedKmh < 1.0
}

/** Anything that can supply vehicle data. v1 has only the fake one; v2 adds a BYD one. */
interface VehicleDataSource {
    fun state(): Flow<VehicleState>
}

/** v1 placeholder: always "unknown", so every vehicle value shows "--". */
class FakeVehicleDataSource : VehicleDataSource {
    override fun state(): Flow<VehicleState> = flowOf(VehicleState(sourceLabel = "Placeholder (v1, no car data yet)"))
}
