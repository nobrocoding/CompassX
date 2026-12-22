package com.example.map

import com.example.data.PersistedTrackState
import com.example.data.TrackPoint
import com.example.data.TrackStatus
import com.example.data.haversineMeters
import kotlin.math.abs

/**
 * Pure, deterministic breadcrumb track accumulator with GPS jump filtering
 * and simulated demo walk generator (used only when no real GPS hardware is active).
 */
class TrackRecorder {

    fun appendFilteredPoint(
        current: PersistedTrackState,
        candidate: TrackPoint,
        isSimulated: Boolean = false,
    ): PersistedTrackState {
        if (current.status != TrackStatus.RECORDING) return current
        if (!candidate.latitude.isFinite() || !candidate.longitude.isFinite()) return current
        if (!isSimulated && candidate.accuracyMeters > MAX_ACCEPTABLE_ACCURACY_M) return current

        val existing = current.points
        if (existing.isEmpty()) {
            return current.copy(
                points = listOf(candidate),
                isSimulated = isSimulated,
            )
        }

        val prev = existing.last()
        val distMeters = haversineMeters(
            prev.latitude,
            prev.longitude,
            candidate.latitude,
            candidate.longitude,
        )
        // Ignore stationary jitter
        if (!isSimulated && distMeters < MIN_STEP_DISTANCE_M) return current

        // Guard against impossible GPS teleport spikes
        val dtSec = ((candidate.timestampMs - prev.timestampMs) / 1000.0).coerceAtLeast(0.5)
        val impliedSpeedMps = distMeters / dtSec
        if (!isSimulated && distMeters > MAX_SINGLE_JUMP_M && impliedSpeedMps > MAX_PLAUSIBLE_SPEED_MPS) {
            return current
        }

        val altDelta = if (candidate.altitudeMeters != null && prev.altitudeMeters != null) {
            val delta = candidate.altitudeMeters - prev.altitudeMeters
            // Only accumulate positive climbs larger than noise floor
            if (delta in 1.2..40.0) delta else 0.0
        } else {
            0.0
        }

        // Prevent unbounded memory growth while keeping crisp path shape
        val updatedPoints = if (existing.size >= MAX_POINTS) {
            existing.drop(1) + candidate
        } else {
            existing + candidate
        }

        return current.copy(
            points = updatedPoints,
            distanceMeters = current.distanceMeters + distMeters,
            elevationGainMeters = current.elevationGainMeters + altDelta,
            isSimulated = current.isSimulated || isSimulated,
        )
    }

    /**
     * Generates a smooth, realistic scenic curved demo waypoint when testing on a desktop/emulator
     * without real GPS hardware.
     */
    fun nextDemoPoint(
        lastLat: Double,
        lastLon: Double,
        lastAlt: Double,
        stepIndex: Int,
    ): TrackPoint {
        val curve = kotlin.math.sin(stepIndex * 0.42) * 0.35 + 0.55
        val dLat = 0.00018 * (0.75 + curve * 0.35)
        val dLon = 0.00015 * kotlin.math.cos(stepIndex * 0.34)
        val altClimb = if (stepIndex % 2 == 0) 1.6 else 0.4
        return TrackPoint(
            latitude = lastLat + dLat,
            longitude = lastLon + dLon,
            altitudeMeters = lastAlt + abs(altClimb),
            accuracyMeters = 6f,
            timestampMs = System.currentTimeMillis(),
        )
    }

    companion object {
        const val MAX_ACCEPTABLE_ACCURACY_M = 50f
        const val MIN_STEP_DISTANCE_M = 3.0
        const val MAX_SINGLE_JUMP_M = 120.0
        const val MAX_PLAUSIBLE_SPEED_MPS = 45.0
        const val MAX_POINTS = 1000
    }
}
