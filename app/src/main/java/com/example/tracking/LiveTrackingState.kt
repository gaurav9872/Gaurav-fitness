package com.example.tracking

import com.example.model.KmSplit
import com.example.model.RoutePoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class TrackingStatus {
    IDLE,
    RUNNING,
    PAUSED
}

enum class GpsSignalQuality(val label: String, val bars: Int) {
    SEARCHING("Searching GPS", 0),
    WEAK("Weak GPS", 1),
    GOOD("GPS Locked", 2),
    EXCELLENT("High Accuracy", 3)
}

enum class IntervalPhase(val label: String) {
    OFF("Standard"),
    RUN("RUN"),
    WALK("WALK"),
    COMPLETED("COMPLETE")
}

data class LiveRunState(
    val status: TrackingStatus = TrackingStatus.IDLE,
    val startTimeMillis: Long = 0L,
    val elapsedMillis: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val currentPaceSecPerKm: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val avgPaceSecPerKm: Double = 0.0,
    val caloriesBurned: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0,
    val currentAltitudeMeters: Double? = null,
    val routePoints: List<RoutePoint> = emptyList(),
    val splits: List<KmSplit> = emptyList(),
    val lastKnownLocation: RoutePoint? = null,
    val gpsAccuracyMeters: Float? = null,
    val gpsQuality: GpsSignalQuality = GpsSignalQuality.SEARCHING,
    val lastAnnouncedCheckpoint: Int = 0,
    val lastRecordedKmSplit: Int = 0,
    val lastSavedRunId: Long? = null,
    // Interval Training Live Telemetry
    val intervalPhase: IntervalPhase = IntervalPhase.OFF,
    val intervalCurrentRound: Int = 0,
    val intervalTotalRounds: Int = 0,
    val intervalRemainingSec: Int = 0,
    val intervalPhaseDurationSec: Int = 0
) {
    val distanceKm: Double get() = distanceMeters / 1000.0
    val isActiveSession: Boolean get() = status != TrackingStatus.IDLE
    val isIntervalActive: Boolean get() = intervalPhase != IntervalPhase.OFF
}

object TrackingStateHolder {
    private val _state = MutableStateFlow(LiveRunState())
    val state: StateFlow<LiveRunState> = _state.asStateFlow()

    fun update(transform: (LiveRunState) -> LiveRunState) {
        _state.update(transform)
    }

    fun resetToIdle(keepLastLocation: Boolean = true, savedRunId: Long? = null) {
        _state.update { prev ->
            LiveRunState(
                lastKnownLocation = if (keepLastLocation) prev.lastKnownLocation else null,
                gpsAccuracyMeters = if (keepLastLocation) prev.gpsAccuracyMeters else null,
                gpsQuality = if (keepLastLocation) prev.gpsQuality else GpsSignalQuality.SEARCHING,
                lastSavedRunId = savedRunId
            )
        }
    }

    fun clearSavedRunBanner() {
        _state.update { it.copy(lastSavedRunId = null) }
    }
}
