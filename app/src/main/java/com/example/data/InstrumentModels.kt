package com.example.data

import com.example.ui.theme.InstrumentPalette
import com.example.ui.theme.SurfaceMode
import java.util.Locale
import kotlin.math.abs

enum class InstrumentTab(val label: String) {
    COMPASS("Compass"),
    LEVEL("Level"),
    MAP("Map"),
    TRACK("Track"),
}

enum class LevelMode(val label: String) {
    BULLSEYE_2D("2D Bullseye"),
    EDGE_1D("1D Edge"),
}

enum class CoordsFormat(val label: String) {
    DEC("DEC"),
    DMS("DMS"),
}

enum class ElevationUnit(val label: String) {
    METERS("m"),
    FEET("ft"),
}

enum class BezelTickInterval(val label: String, val degrees: Int) {
    OFF("Off", 0),
    DEG_1("1°", 1),
    DEG_5("5°", 5),
    DEG_15("15°", 15),
}

enum class HapticIntensity(val label: String, val amplitude: Int, val durationMs: Long) {
    SUBTLE("Subtle", 60, 8L),
    CRISP("Crisp", 145, 14L),
    STRONG("Strong", 235, 22L),
}

enum class MagneticFieldQuality {
    GOOD,
    FAIR,
    INTERFERENCE,
    WEAK,
}

enum class ElevationSignalQuality {
    NO_PERMISSION,
    ACQUIRING,
    UNAVAILABLE,
    WEAK,
    GOOD,
}

enum class TrackStatus {
    IDLE,
    RECORDING,
    PAUSED,
}

enum class MapExportFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("PNG Image", "png", "image/png"),
    PDF("PDF Reference Sheet", "pdf", "application/pdf"),
    GEOJSON("GeoJSON Data", "geojson", "application/geo+json"),
}

data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float = 5f,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class SearchedPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val subtitle: String = "",
)

sealed interface OfflineDownloadState {
    data object Idle : OfflineDownloadState
    data class Downloading(val completed: Int, val total: Int) : OfflineDownloadState
    data class Completed(val tileCount: Int) : OfflineDownloadState
    data class Error(val message: String) : OfflineDownloadState
}

data class InstrumentUiState(
    // Navigation
    val activeTab: InstrumentTab = InstrumentTab.COMPASS,
    val levelMode: LevelMode = LevelMode.BULLSEYE_2D,
    val autoLevelMode: Boolean = false,
    val isFlatSurface: Boolean = true,

    // Sheets & overlays
    val showThemeStudio: Boolean = false,
    val showHapticsSheet: Boolean = false,
    val showExportSheet: Boolean = false,
    val showOfflineAreaSheet: Boolean = false,

    // Map Mode (default OFF = 2 tabs: Compass | Level; ON = 4 tabs: Compass | Level | Map | Track)
    val mapModeEnabled: Boolean = false,

    // Map View state
    val mapCenterLat: Double = 37.7749,
    val mapCenterLon: Double = -122.4194,
    val mapZoom: Int = 15,
    val mapFollowUser: Boolean = true,
    val mapOfflineFallback: Boolean = false,
    val mapSearchQuery: String = "",
    val mapSearchResults: List<SearchedPlace> = emptyList(),
    val mapSearching: Boolean = false,
    val mapSearchError: String? = null,
    val searchedPlace: SearchedPlace? = null,
    val cachedTileCount: Int = 0,
    val cachedTileBytes: Long = 0L,
    val offlineRadiusKm: Int = 2,
    val offlineDownloadState: OfflineDownloadState = OfflineDownloadState.Idle,
    val exportInProgress: Boolean = false,

    // GPS Tracking & Backtrack state
    val trackStatus: TrackStatus = TrackStatus.IDLE,
    val trackPoints: List<TrackPoint> = emptyList(),
    val trackDistanceMeters: Double = 0.0,
    val trackDurationSeconds: Long = 0L,
    val trackElevationGainMeters: Double = 0.0,
    val isTrackSimulated: Boolean = false,

    // Theme Studio preferences
    val surfaceMode: SurfaceMode = SurfaceMode.DARK,
    val palette: InstrumentPalette = InstrumentPalette.VERMILION,
    val highContrast: Boolean = false,
    val useDynamicColor: Boolean = false,

    // Compass settings & state
    val trueNorthRequested: Boolean = true,
    val trueNorthActive: Boolean = false,
    val declinationDegrees: Float = 0f,
    val locationPermissionDenied: Boolean = false,
    val hasRealLocation: Boolean = false,
    val statusBannerMessage: String? = null,
    val coordsFormat: CoordsFormat = CoordsFormat.DMS,
    val elevationUnit: ElevationUnit = ElevationUnit.METERS,
    val lockedBearing: Float? = null,

    // Live sensor readings (defaults match clean preview before first sensor event)
    val headingDegrees: Float = 247f,
    val rawMagneticHeading: Float = 247f,
    val rollDegrees: Float = 0.4f,
    val pitchDegrees: Float = -0.2f,
    val edgeTiltDegrees: Float = 12.4f,
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val elevationMeters: Double = 42.0,
    val hasElevation: Boolean = false,
    val elevationSignalQuality: ElevationSignalQuality = ElevationSignalQuality.NO_PERMISSION,
    val elevationAccuracyMeters: Float? = null,
    val isMslElevation: Boolean = false,
    val horizontalAccuracyMeters: Float? = null,
    val locationProvider: String? = null,
    val magneticFieldUt: Float = 48f,
    val sensorAvailable: Boolean = false,

    // Zero / Calibrate offsets (Level mode)
    val rollZeroOffset: Float = 0f,
    val pitchZeroOffset: Float = 0f,

    // Haptics
    val bezelTickInterval: BezelTickInterval = BezelTickInterval.DEG_5,
    val hapticIntensity: HapticIntensity = HapticIntensity.CRISP,
) {
    val calibratedRoll: Float
        get() = (rollDegrees - rollZeroOffset).coerceIn(-90f, 90f)

    val calibratedPitch: Float
        get() = (pitchDegrees - pitchZeroOffset).coerceIn(-90f, 90f)

    val calibratedEdgeTilt: Float
        get() = (edgeTiltDegrees - rollZeroOffset).coerceIn(-90f, 90f)

    val hasZeroOffset: Boolean
        get() = abs(rollZeroOffset) > 0.05f || abs(pitchZeroOffset) > 0.05f

    val fieldQuality: MagneticFieldQuality
        get() = when {
            magneticFieldUt < 20f -> MagneticFieldQuality.WEAK
            magneticFieldUt > 65f -> MagneticFieldQuality.INTERFERENCE
            magneticFieldUt > 55f || magneticFieldUt < 28f -> MagneticFieldQuality.FAIR
            else -> MagneticFieldQuality.GOOD
        }

    val isInterferenceDetected: Boolean
        get() = fieldQuality == MagneticFieldQuality.INTERFERENCE

    val effectiveLevelMode: LevelMode
        get() = if (autoLevelMode) {
            if (isFlatSurface) LevelMode.BULLSEYE_2D else LevelMode.EDGE_1D
        } else {
            levelMode
        }

    val isLevelExact2D: Boolean
        get() = abs(calibratedRoll) < 0.8f && abs(calibratedPitch) < 0.8f

    val isLevelExact1D: Boolean
        get() = abs(calibratedEdgeTilt) < 0.8f

    val cardinal: String
        get() = cardinalDirection(headingDegrees)
}

fun normalizeAngle(deg: Float): Float {
    var result = deg % 360f
    if (result < 0f) result += 360f
    return result
}

/**
 * Computes shortest signed rotation delta from [from] to [to] in (-180f, 180f].
 * Ensures 359° -> 0° rotates +1° instead of spinning backwards -359°.
 */
fun shortestAngleDelta(from: Float, to: Float): Float {
    var delta = (to - from) % 360f
    if (delta > 180f) delta -= 360f
    if (delta <= -180f) delta += 360f
    return delta
}

/**
 * Smooth magnetic-snap detent pulling readings within ±0.7° of cardinal axes (N/E/S/W).
 */
fun applyCardinalSnap(rawDeg: Float): Float {
    val norm = normalizeAngle(rawDeg)
    val cardinals = floatArrayOf(0f, 90f, 180f, 270f, 360f)
    for (c in cardinals) {
        if (abs(norm - c) <= 0.7f) {
            return normalizeAngle(c)
        }
    }
    return norm
}

private val CARDINALS = arrayOf(
    "N", "NE", "E", "SE", "S", "SW", "W", "NW",
)

fun cardinalDirection(degrees: Float): String {
    val norm = normalizeAngle(degrees)
    val index = (((norm + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return CARDINALS[index]
}

fun formatBearingDelta(currentHeading: Float, targetBearing: Float): String {
    val delta = shortestAngleDelta(currentHeading, targetBearing)
    val rounded = kotlin.math.round(delta).toInt()
    return when {
        rounded == 0 -> "0° ON"
        rounded > 0 -> "+${rounded}° R"
        else -> "${rounded}° L"
    }
}

fun formatCoordinates(lat: Double, lon: Double, format: CoordsFormat): String {
    val latDir = if (lat >= 0) "N" else "S"
    val lonDir = if (lon >= 0) "E" else "W"
    val absLat = abs(lat)
    val absLon = abs(lon)
    return when (format) {
        CoordsFormat.DEC -> String.format(
            Locale.US,
            "%.4f° %s, %.4f° %s",
            absLat, latDir, absLon, lonDir,
        )
        CoordsFormat.DMS -> {
            val (latD, latM, latS) = toDms(absLat)
            val (lonD, lonM, lonS) = toDms(absLon)
            String.format(
                Locale.US,
                "%d°%d'%d\" %s %d°%d'%d\" %s",
                latD, latM, latS, latDir,
                lonD, lonM, lonS, lonDir,
            )
        }
    }
}

private fun toDms(decimal: Double): Triple<Int, Int, Int> {
    val totalArcSeconds = kotlin.math.round(abs(decimal) * 3600.0).toLong()
    val degrees = (totalArcSeconds / 3600L).toInt()
    val remaining = totalArcSeconds % 3600L
    val minutes = (remaining / 60L).toInt()
    val seconds = (remaining % 60L).toInt()
    return Triple(degrees, minutes, seconds)
}

fun formatElevation(meters: Double, unit: ElevationUnit): Pair<String, String> = when (unit) {
    ElevationUnit.METERS -> String.format(Locale.US, "%.0f", meters) to "m"
    ElevationUnit.FEET -> String.format(Locale.US, "%.0f", meters * 3.28084) to "ft"
}
