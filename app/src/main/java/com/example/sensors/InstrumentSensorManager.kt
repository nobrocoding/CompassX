package com.example.sensors

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.altitude.AltitudeConverter
import android.os.Build
import android.os.Bundle
import android.os.Looper
import com.example.data.ElevationSignalQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.atan2
import kotlin.math.sqrt

data class RawSensorReading(
    val magneticHeadingDegrees: Float = 247f,
    val rollDegrees: Float = 0.4f,
    val pitchDegrees: Float = -0.2f,
    val edgeTiltDegrees: Float = 0f,
    val isFlatSurface: Boolean = true,
    val magneticFieldUt: Float = 48f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
    val isLive: Boolean = false,
)

data class GeoLocationReading(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double?,
    val hasAltitude: Boolean,
    val isMslAltitude: Boolean,
    val verticalAccuracyMeters: Float?,
    val horizontalAccuracyMeters: Float?,
    val provider: String?,
    val elevationQuality: ElevationSignalQuality,
    val declinationDegrees: Float,
    val timestampMs: Long,
)

/**
 * Streams hardware orientation, accelerometer, magnetometer (µT), and GPS location
 * with real WMM magnetic declination via Android's [GeomagneticField], offline MSL
 * altitude conversion via [AltitudeConverter] (API 34+), and strict signal-quality gating.
 */
class InstrumentSensorManager(context: Context) : SensorEventListener, LocationListener {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val locationSessionCounter = AtomicLong(0L)
    private var altitudeConverter: Any? = null
    private var lastGoodAltitudeReading: GeoLocationReading? = null

    private val appContext = context.applicationContext
    private val sensorManager =
        appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val rotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magneticSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _sensorFlow = MutableStateFlow(RawSensorReading())
    val sensorFlow: StateFlow<RawSensorReading> = _sensorFlow.asStateFlow()

    private val _locationFlow = MutableStateFlow<GeoLocationReading?>(null)
    val locationFlow: StateFlow<GeoLocationReading?> = _locationFlow.asStateFlow()

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var hasGravity = false
    private var hasMagnetic = false
    private var latestMagUt = 48f
    private var latestAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    private var sensorsRegistered = false
    private var locationRegistered = false

    // Low-pass smoothed values to eliminate jitter
    private var smoothedHeading = 247f
    private var smoothedRoll = 0.4f
    private var smoothedPitch = -0.2f
    private var smoothedEdge = 0f
    private var smoothedScreenAngle = 0f
    private var isFlatPosture = true
    private var hasInitialEdge = false
    private var firstHeading = true

    fun hasMotionSensors(): Boolean =
        rotationSensor != null || (accelSensor != null && magneticSensor != null)

    fun startSensors() {
        if (sensorsRegistered || sensorManager == null) return
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        accelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        magneticSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        sensorsRegistered = true
    }

    fun stopSensors() {
        if (!sensorsRegistered) return
        sensorManager?.unregisterListener(this)
        sensorsRegistered = false
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        val lm = locationManager ?: return
        if (locationRegistered) return
        val sessionId = locationSessionCounter.incrementAndGet()
        try {
            val allProviders = buildList {
                add(LocationManager.GPS_PROVIDER)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }
            // Seed with freshest accurate last known location immediately (preferring GPS/Fused for elevation)
            var bestLast: Location? = null
            for (provider in allProviders) {
                val enabled = runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
                if (enabled) {
                    val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                    if (bestLast == null || isBetterSeedLocation(last, bestLast)) {
                        bestLast = last
                    }
                }
            }
            bestLast?.let { publishLocationAsync(it, sessionId) }

            val activeProviders = buildList {
                add(LocationManager.GPS_PROVIDER)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                add(LocationManager.NETWORK_PROVIDER)
            }
            for (provider in activeProviders) {
                val enabled = runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
                if (enabled) {
                    lm.requestLocationUpdates(
                        provider,
                        1500L,
                        0f,
                        this,
                        Looper.getMainLooper(),
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        runCatching {
                            lm.getCurrentLocation(
                                provider,
                                null,
                                appContext.mainExecutor,
                            ) { loc ->
                                if (loc != null && locationSessionCounter.get() == sessionId) {
                                    publishLocationAsync(loc, sessionId)
                                }
                            }
                        }
                    }
                }
            }
            locationRegistered = true
        } catch (_: SecurityException) {
            locationRegistered = false
        } catch (_: Exception) {
            locationRegistered = false
        }
    }

    fun stopLocationUpdates() {
        locationSessionCounter.incrementAndGet()
        if (!locationRegistered) return
        runCatching { locationManager?.removeUpdates(this) }
        locationRegistered = false
    }

    fun clearLocation() {
        stopLocationUpdates()
        lastGoodAltitudeReading = null
        _locationFlow.value = null
    }

    private fun isBetterSeedLocation(candidate: Location, current: Location): Boolean {
        val timeDelta = candidate.time - current.time
        val isSignificantlyNewer = timeDelta > 2 * 60_000L
        val isSignificantlyOlder = timeDelta < -2 * 60_000L
        if (isSignificantlyNewer) return true
        if (isSignificantlyOlder) return false

        val candidateHasAlt = candidate.hasAltitude()
        val currentHasAlt = current.hasAltitude()
        if (candidateHasAlt && !currentHasAlt && timeDelta > -30_000L) return true
        if (!candidateHasAlt && currentHasAlt && timeDelta < 30_000L) return false

        val candidateAcc = if (candidate.hasAccuracy()) candidate.accuracy else Float.MAX_VALUE
        val currentAcc = if (current.hasAccuracy()) current.accuracy else Float.MAX_VALUE
        return candidateAcc < currentAcc || (candidateAcc == currentAcc && timeDelta > 0)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD -> {
                geomagnetic[0] = event.values[0]
                geomagnetic[1] = event.values[1]
                geomagnetic[2] = event.values[2]
                hasMagnetic = true
                val mag = sqrt(
                    geomagnetic[0] * geomagnetic[0] +
                        geomagnetic[1] * geomagnetic[1] +
                        geomagnetic[2] * geomagnetic[2],
                )
                latestMagUt = latestMagUt * 0.85f + mag * 0.15f
                if (rotationSensor == null && hasGravity) {
                    computeFromAccelMag()
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                // Smooth gravity vector (adaptive low-pass for silky 60fps response without jitter)
                val gAlpha = 0.78f
                gravity[0] = gAlpha * gravity[0] + (1f - gAlpha) * event.values[0]
                gravity[1] = gAlpha * gravity[1] + (1f - gAlpha) * event.values[1]
                gravity[2] = gAlpha * gravity[2] + (1f - gAlpha) * event.values[2]
                hasGravity = true

                val gx = gravity[0]
                val gy = gravity[1]
                val gz = gravity[2]
                val totalG = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(0.01f)
                val nx = gx / totalG
                val ny = gy / totalG
                val nz = gz / totalG

                // Hysteresis for Adaptive Auto Level: flat 2D bullseye vs upright 1D edge horizon
                val absNz = kotlin.math.abs(nz)
                isFlatPosture = when {
                    isFlatPosture && absNz < 0.56f -> false
                    !isFlatPosture && absNz > 0.70f -> true
                    else -> isFlatPosture
                }

                // True 2D transversal/horizontal (X) and longitudinal/vertical (Y) tilts
                // Works accurately both on a flat table and when tilted sharply toward a wall/edge
                val rawRoll = Math.toDegrees(
                    atan2(nx.toDouble(), sqrt((ny * ny + nz * nz).toDouble())),
                ).toFloat()
                val rawPitch = Math.toDegrees(
                    atan2(ny.toDouble(), sqrt((nx * nx + nz * nz).toDouble())),
                ).toFloat()

                // Guard against flat/longitudinal gimbal-lock singularity where gx≈0 & gy≈0
                val planeMag = sqrt(gx * gx + gy * gy)
                val targetEdge = if (planeMag > 1.35f) {
                    val rawScreenAngle = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()
                    if (!hasInitialEdge) {
                        smoothedScreenAngle = rawScreenAngle
                        hasInitialEdge = true
                    } else {
                        var delta = (rawScreenAngle - smoothedScreenAngle) % 360f
                        if (delta > 180f) delta -= 360f
                        if (delta <= -180f) delta += 360f
                        smoothedScreenAngle = ((smoothedScreenAngle + delta * 0.24f) + 540f) % 360f - 180f
                    }
                    // Signed deviation from nearest cardinal edge (0°, ±90°, ±180°) in [-45°, +45°]
                    // Never jumps or goes crazy across portrait/landscape/longitudinal boundaries
                    val nearestCardinal = kotlin.math.round(smoothedScreenAngle / 90f) * 90f
                    var edgeDelta = (smoothedScreenAngle - nearestCardinal)
                    if (edgeDelta > 45f) edgeDelta -= 90f
                    if (edgeDelta < -45f) edgeDelta += 90f
                    -edgeDelta
                } else {
                    // Phone is nearly flat on back/face — hold steady using gentle roll reference
                    smoothedRoll.coerceIn(-45f, 45f)
                }

                val tiltAlpha = 0.24f
                smoothedRoll = smoothedRoll * (1f - tiltAlpha) + rawRoll * tiltAlpha
                smoothedPitch = smoothedPitch * (1f - tiltAlpha) + rawPitch * tiltAlpha
                smoothedEdge = smoothedEdge * (1f - tiltAlpha) + targetEdge * tiltAlpha

                if (rotationSensor == null && hasMagnetic) {
                    computeFromAccelMag()
                } else {
                    emitCurrent()
                }
            }

            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
                smoothAndSetHeading(azimuthDeg)
                emitCurrent()
            }
        }
    }

    private fun computeFromAccelMag() {
        val ok = SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
        if (!ok) return
        SensorManager.getOrientation(rotationMatrix, orientationAngles)
        val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
        smoothAndSetHeading(azimuthDeg)
        emitCurrent()
    }

    private fun smoothAndSetHeading(target: Float) {
        if (firstHeading) {
            smoothedHeading = target
            firstHeading = false
            return
        }
        var delta = (target - smoothedHeading) % 360f
        if (delta > 180f) delta -= 360f
        if (delta <= -180f) delta += 360f
        // Adaptive auto-calibration smoothing: dampens jitter when field accuracy is low
        val alpha = when (latestAccuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> 0.18f
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 0.14f
            else -> 0.08f
        }
        smoothedHeading = ((smoothedHeading + delta * alpha) + 360f) % 360f
    }

    private fun emitCurrent() {
        _sensorFlow.value = RawSensorReading(
            magneticHeadingDegrees = smoothedHeading,
            rollDegrees = smoothedRoll,
            pitchDegrees = smoothedPitch,
            edgeTiltDegrees = smoothedEdge,
            isFlatSurface = isFlatPosture,
            magneticFieldUt = latestMagUt,
            accuracy = latestAccuracy,
            isLive = true,
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            latestAccuracy = accuracy
        }
    }

    override fun onLocationChanged(location: Location) {
        publishLocationAsync(location, locationSessionCounter.get())
    }

    private fun publishLocationAsync(rawLocation: Location, sessionId: Long) {
        // Clone immediately so background MSL conversion never mutates the framework Location instance
        val locationCopy = Location(rawLocation)
        ioScope.launch {
            if (locationSessionCounter.get() != sessionId) return@launch

            var isMsl = false
            var resolvedAltitude: Double? = if (locationCopy.hasAltitude() && locationCopy.altitude.isFinite()) {
                locationCopy.altitude
            } else {
                null
            }
            var verticalAcc: Float? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && locationCopy.hasVerticalAccuracy()) {
                locationCopy.verticalAccuracyMeters
            } else {
                null
            }

            // Convert WGS84 ellipsoidal altitude to Mean Sea Level (orthometric) height on API 34+
            // Matches iOS CoreLocation's sea-level elevation reporting (offline EGM2008 geoid model).
            if (resolvedAltitude != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    val converter = (altitudeConverter as? AltitudeConverter)
                        ?: AltitudeConverter().also { altitudeConverter = it }
                    converter.addMslAltitudeToLocation(appContext, locationCopy)
                    if (locationCopy.hasMslAltitude() && locationCopy.mslAltitudeMeters.isFinite()) {
                        resolvedAltitude = locationCopy.mslAltitudeMeters
                        isMsl = true
                        if (locationCopy.hasMslAltitudeAccuracy()) {
                            verticalAcc = locationCopy.mslAltitudeAccuracyMeters
                        }
                    }
                }
            }

            if (locationSessionCounter.get() != sessionId) return@launch

            val nowMs = System.currentTimeMillis()
            val ageMs = (nowMs - locationCopy.time).coerceAtLeast(0L)
            val horizontalAcc = if (locationCopy.hasAccuracy() && locationCopy.accuracy.isFinite()) {
                locationCopy.accuracy
            } else {
                null
            }
            val provider = locationCopy.provider
            val elevationQuality = classifyElevationQuality(
                altitudeMeters = resolvedAltitude,
                verticalAccuracyMeters = verticalAcc,
                horizontalAccuracyMeters = horizontalAcc,
                provider = provider,
                ageMs = ageMs,
            )

            val fieldAltitude = (resolvedAltitude ?: 0.0).toFloat()
            val field = GeomagneticField(
                locationCopy.latitude.toFloat(),
                locationCopy.longitude.toFloat(),
                fieldAltitude,
                nowMs,
            )

            val candidate = GeoLocationReading(
                latitude = locationCopy.latitude,
                longitude = locationCopy.longitude,
                altitudeMeters = if (elevationQuality == ElevationSignalQuality.GOOD ||
                    elevationQuality == ElevationSignalQuality.WEAK
                ) {
                    resolvedAltitude
                } else {
                    null
                },
                hasAltitude = elevationQuality == ElevationSignalQuality.GOOD ||
                    elevationQuality == ElevationSignalQuality.WEAK,
                isMslAltitude = isMsl,
                verticalAccuracyMeters = verticalAcc,
                horizontalAccuracyMeters = horizontalAcc,
                provider = provider,
                elevationQuality = elevationQuality,
                declinationDegrees = field.declination,
                timestampMs = locationCopy.time,
            )

            // Do not let a coarse network/passive fix erase a recent valid satellite elevation fix
            val prevAlt = lastGoodAltitudeReading
            val finalReading = if (
                (elevationQuality == ElevationSignalQuality.UNAVAILABLE ||
                    (provider == LocationManager.NETWORK_PROVIDER && elevationQuality == ElevationSignalQuality.WEAK)) &&
                prevAlt != null &&
                prevAlt.hasAltitude &&
                (nowMs - prevAlt.timestampMs) <= RECENT_GPS_HOLD_MS &&
                (prevAlt.elevationQuality == ElevationSignalQuality.GOOD ||
                    (prevAlt.elevationQuality == ElevationSignalQuality.WEAK && elevationQuality == ElevationSignalQuality.UNAVAILABLE))
            ) {
                candidate.copy(
                    altitudeMeters = prevAlt.altitudeMeters,
                    hasAltitude = prevAlt.hasAltitude,
                    isMslAltitude = prevAlt.isMslAltitude,
                    verticalAccuracyMeters = prevAlt.verticalAccuracyMeters,
                    elevationQuality = prevAlt.elevationQuality,
                    timestampMs = prevAlt.timestampMs,
                )
            } else {
                if (candidate.hasAltitude && (provider == LocationManager.GPS_PROVIDER ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && provider == LocationManager.FUSED_PROVIDER))
                ) {
                    lastGoodAltitudeReading = candidate
                } else if (elevationQuality == ElevationSignalQuality.UNAVAILABLE &&
                    prevAlt != null &&
                    (nowMs - prevAlt.timestampMs) > RECENT_GPS_HOLD_MS
                ) {
                    lastGoodAltitudeReading = null
                }
                candidate
            }

            if (locationSessionCounter.get() == sessionId) {
                _locationFlow.value = finalReading
            }
        }
    }

    private fun classifyElevationQuality(
        altitudeMeters: Double?,
        verticalAccuracyMeters: Float?,
        horizontalAccuracyMeters: Float?,
        provider: String?,
        ageMs: Long,
    ): ElevationSignalQuality {
        if (altitudeMeters == null || !altitudeMeters.isFinite()) {
            return ElevationSignalQuality.UNAVAILABLE
        }
        // Reject impossible Earth elevations (below Dead Sea -450m or above Everest +9000m)
        if (altitudeMeters < -450.0 || altitudeMeters > 9000.0) {
            return ElevationSignalQuality.UNAVAILABLE
        }
        // Reject stale fixes older than 5 minutes for altitude display
        if (ageMs > MAX_ALTITUDE_AGE_MS) {
            return ElevationSignalQuality.UNAVAILABLE
        }
        val hAcc = horizontalAccuracyMeters ?: Float.MAX_VALUE
        val vAcc = verticalAccuracyMeters?.takeIf { it.isFinite() }

        // Invalid or wildly inaccurate uncertainty — suppress reading entirely
        if (vAcc != null && (vAcc <= 0f || vAcc > MAX_USABLE_VERTICAL_ACC_M)) {
            return ElevationSignalQuality.UNAVAILABLE
        }
        if (hAcc > MAX_USABLE_HORIZONTAL_ACC_M) {
            return ElevationSignalQuality.UNAVAILABLE
        }
        if (provider == LocationManager.NETWORK_PROVIDER && vAcc == null && hAcc > 45f) {
            return ElevationSignalQuality.UNAVAILABLE
        }
        if (provider == LocationManager.PASSIVE_PROVIDER && vAcc == null) {
            return ElevationSignalQuality.UNAVAILABLE
        }

        // Good fix: satellite/fused, fresh, tight horizontal & vertical accuracy
        val isPrimaryProvider = provider == LocationManager.GPS_PROVIDER ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && provider == LocationManager.FUSED_PROVIDER)
        if (
            isPrimaryProvider &&
            ageMs <= FRESH_ALTITUDE_AGE_MS &&
            hAcc <= GOOD_HORIZONTAL_ACC_M &&
            vAcc != null &&
            vAcc <= GOOD_VERTICAL_ACC_M
        ) {
            return ElevationSignalQuality.GOOD
        }

        // Otherwise usable but weak — warn the user while showing the elevation
        return ElevationSignalQuality.WEAK
    }

    private companion object {
        const val GOOD_HORIZONTAL_ACC_M = 30f
        const val GOOD_VERTICAL_ACC_M = 25f
        const val MAX_USABLE_HORIZONTAL_ACC_M = 100f
        const val MAX_USABLE_VERTICAL_ACC_M = 65f
        const val FRESH_ALTITUDE_AGE_MS = 60_000L
        const val MAX_ALTITUDE_AGE_MS = 5 * 60_000L
        const val RECENT_GPS_HOLD_MS = 25_000L
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit
}
