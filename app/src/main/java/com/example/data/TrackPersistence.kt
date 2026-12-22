package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PersistedTrackState(
    val status: TrackStatus = TrackStatus.IDLE,
    val points: List<TrackPoint> = emptyList(),
    val distanceMeters: Double = 0.0,
    val durationSeconds: Long = 0L,
    val elevationGainMeters: Double = 0.0,
    val isSimulated: Boolean = false,
)

/**
 * Local JSON persistence for the active GPS breadcrumb backtrack trail
 * (Android equivalent of localStorage — survives process restarts cleanly).
 */
class TrackPersistence(context: Context) {

    private val trackFile = File(context.applicationContext.filesDir, "active_track.json")

    suspend fun load(): PersistedTrackState = withContext(Dispatchers.IO) {
        runCatching {
            if (!trackFile.exists()) return@withContext PersistedTrackState()
            val root = JSONObject(trackFile.readText())
            val statusName = root.optString("status", TrackStatus.IDLE.name)
            val savedStatus = TrackStatus.entries.firstOrNull { it.name == statusName } ?: TrackStatus.IDLE
            // Resume paused rather than silently restarting timer across cold launches
            val restoredStatus = if (savedStatus == TrackStatus.RECORDING) TrackStatus.PAUSED else savedStatus
            val arr = root.optJSONArray("points") ?: JSONArray()
            val points = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optDouble("lat", Double.NaN)
                    val lon = obj.optDouble("lon", Double.NaN)
                    if (!lat.isFinite() || !lon.isFinite()) continue
                    val alt = if (obj.has("alt") && !obj.isNull("alt")) {
                        obj.optDouble("alt").takeIf { it.isFinite() }
                    } else null
                    add(
                        TrackPoint(
                            latitude = lat,
                            longitude = lon,
                            altitudeMeters = alt,
                            accuracyMeters = obj.optDouble("acc", 5.0).toFloat(),
                            timestampMs = obj.optLong("ts", System.currentTimeMillis()),
                        ),
                    )
                }
            }
            PersistedTrackState(
                status = if (points.isEmpty()) TrackStatus.IDLE else restoredStatus,
                points = points,
                distanceMeters = root.optDouble("distanceMeters", 0.0).coerceAtLeast(0.0),
                durationSeconds = root.optLong("durationSeconds", 0L).coerceAtLeast(0L),
                elevationGainMeters = root.optDouble("elevationGainMeters", 0.0).coerceAtLeast(0.0),
                isSimulated = root.optBoolean("isSimulated", false),
            )
        }.getOrDefault(PersistedTrackState())
    }

    suspend fun save(state: PersistedTrackState) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("status", state.status.name)
                put("distanceMeters", state.distanceMeters)
                put("durationSeconds", state.durationSeconds)
                put("elevationGainMeters", state.elevationGainMeters)
                put("isSimulated", state.isSimulated)
                val arr = JSONArray()
                state.points.forEach { pt ->
                    arr.put(
                        JSONObject().apply {
                            put("lat", pt.latitude)
                            put("lon", pt.longitude)
                            if (pt.altitudeMeters != null && pt.altitudeMeters.isFinite()) {
                                put("alt", pt.altitudeMeters)
                            }
                            put("acc", pt.accuracyMeters.toDouble())
                            put("ts", pt.timestampMs)
                        },
                    )
                }
                put("points", arr)
            }
            val tmp = File(trackFile.parentFile, "${trackFile.name}.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(trackFile)) {
                trackFile.writeText(root.toString())
                tmp.delete()
            }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching {
            if (trackFile.exists()) trackFile.delete()
        }
    }
}

fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2.0) * sin(dLon / 2.0)
    val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    return r * c
}

fun bearingDegreesBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
    val phi1 = Math.toRadians(lat1)
    val phi2 = Math.toRadians(lat2)
    val dLambda = Math.toRadians(lon2 - lon1)
    val y = sin(dLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
    val deg = Math.toDegrees(atan2(y, x))
    return ((deg + 360.0) % 360.0).toFloat()
}

fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600L
    val mins = (totalSeconds % 3600L) / 60L
    val secs = totalSeconds % 60L
    return when {
        hours > 0 -> String.format(java.util.Locale.US, "%dh %02dm", hours, mins)
        mins >= 10 -> "${mins}m"
        else -> String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }
}
