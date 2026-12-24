package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BezelTickInterval
import com.example.data.CoordsFormat
import com.example.data.ElevationSignalQuality
import com.example.data.ElevationUnit
import com.example.data.HapticIntensity
import com.example.data.InstrumentPreferences
import com.example.data.InstrumentTab
import com.example.data.InstrumentUiState
import com.example.data.LevelMode
import com.example.data.applyCardinalSnap
import com.example.data.normalizeAngle
import com.example.sensors.HapticEngine
import com.example.sensors.InstrumentSensorManager
import com.example.ui.theme.InstrumentPalette
import com.example.ui.theme.SurfaceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

class InstrumentViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = InstrumentPreferences(application)
    private val sensorManager = InstrumentSensorManager(application)
    private val haptics = HapticEngine(application)

    private val _uiState = MutableStateFlow(InstrumentUiState())
    val uiState: StateFlow<InstrumentUiState> = _uiState.asStateFlow()

    private var lastTickBucket: Int? = null
    private var lastCardinalBucket: Int? = null
    private var wasLevel2D = false
    private var wasLevel1D = false
    private var bannerJob: Job? = null

    init {
        purgeLegacyMapArtifacts(application)
        observePreferences()
        observeSensors()
        observeLocation()
    }

    /**
     * One-time cleanup removing leftover map tile caches, exported files, saved API keys,
     * track storage, and usage counters from previous builds.
     */
    private fun purgeLegacyMapArtifacts(app: Application) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { prefs.clearLegacyMapData() }
            runCatching {
                listOf("compassx_secure_map_keys", "compassx_map_usage", "compassx_track_store")
                    .forEach { name ->
                        app.getSharedPreferences(name, Context.MODE_PRIVATE).edit { clear() }
                    }
            }
            runCatching { File(app.filesDir, "osm_tiles").deleteRecursively() }
            runCatching { File(app.filesDir, "exports").deleteRecursively() }
            runCatching { File(app.cacheDir, "exports").deleteRecursively() }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefs.preferencesFlow.collect { stored ->
                _uiState.update { cur ->
                    cur.copy(
                        surfaceMode = stored.surfaceMode,
                        palette = stored.palette,
                        highContrast = stored.highContrast,
                        useDynamicColor = stored.useDynamicColor,
                        trueNorthRequested = stored.trueNorthRequested,
                        coordsFormat = stored.coordsFormat,
                        elevationUnit = stored.elevationUnit,
                        bezelTickInterval = stored.bezelTickInterval,
                        hapticIntensity = stored.hapticIntensity,
                        rollZeroOffset = stored.rollZeroOffset,
                        pitchZeroOffset = stored.pitchZeroOffset,
                        autoLevelMode = stored.autoLevelMode,
                    )
                }
            }
        }
    }

    private fun observeSensors() {
        viewModelScope.launch {
            sensorManager.sensorFlow.collect { raw ->
                if (!raw.isLive) return@collect
                val snapshot = _uiState.value
                val effectiveHeading = computeEffectiveHeading(
                    rawMagnetic = raw.magneticHeadingDegrees,
                    trueNorthActive = snapshot.trueNorthActive,
                    declination = snapshot.declinationDegrees,
                )
                // Always update live sensor state unconditionally so sensors can never freeze
                _uiState.update { cur ->
                    cur.copy(
                        sensorAvailable = true,
                        rawMagneticHeading = raw.magneticHeadingDegrees,
                        headingDegrees = effectiveHeading,
                        rollDegrees = raw.rollDegrees,
                        pitchDegrees = raw.pitchDegrees,
                        edgeTiltDegrees = raw.edgeTiltDegrees,
                        isFlatSurface = raw.isFlatSurface,
                        magneticFieldUt = raw.magneticFieldUt,
                    )
                }
                // Fire haptics safely outside _uiState.update retry loop
                val effectiveLevelMode = if (snapshot.autoLevelMode) {
                    if (raw.isFlatSurface) LevelMode.BULLSEYE_2D else LevelMode.EDGE_1D
                } else {
                    snapshot.levelMode
                }
                handleHeadingHaptics(effectiveHeading, snapshot.bezelTickInterval, snapshot.hapticIntensity)
                handleLevelHaptics(
                    roll = raw.rollDegrees - snapshot.rollZeroOffset,
                    pitch = raw.pitchDegrees - snapshot.pitchZeroOffset,
                    edgeTilt = raw.edgeTiltDegrees - snapshot.rollZeroOffset,
                    intensity = snapshot.hapticIntensity,
                    activeTab = snapshot.activeTab,
                    levelMode = effectiveLevelMode,
                )
            }
        }
    }

    private fun observeLocation() {
        viewModelScope.launch {
            sensorManager.locationFlow.collect { loc ->
                if (loc == null) return@collect
                _uiState.update { cur ->
                    if (cur.locationPermissionDenied) return@update cur
                    val useTrue = cur.trueNorthRequested
                    val effectiveHeading = computeEffectiveHeading(
                        rawMagnetic = cur.rawMagneticHeading,
                        trueNorthActive = useTrue,
                        declination = loc.declinationDegrees,
                    )
                    cur.copy(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        elevationMeters = loc.altitudeMeters ?: cur.elevationMeters,
                        hasElevation = loc.hasAltitude,
                        elevationSignalQuality = loc.elevationQuality,
                        elevationAccuracyMeters = loc.verticalAccuracyMeters,
                        isMslElevation = loc.isMslAltitude,
                        horizontalAccuracyMeters = loc.horizontalAccuracyMeters,
                        locationProvider = loc.provider,
                        declinationDegrees = loc.declinationDegrees,
                        hasRealLocation = true,
                        trueNorthActive = useTrue,
                        headingDegrees = effectiveHeading,
                    )
                }
            }
        }
    }

    fun onStart() {
        sensorManager.startSensors()
        if (!_uiState.value.locationPermissionDenied) {
            sensorManager.startLocationUpdates()
        }
    }

    fun onStop() {
        sensorManager.stopSensors()
        sensorManager.stopLocationUpdates()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            _uiState.update { cur ->
                cur.copy(
                    locationPermissionDenied = false,
                    trueNorthActive = cur.trueNorthRequested && cur.hasRealLocation,
                    elevationSignalQuality = if (cur.hasRealLocation) {
                        cur.elevationSignalQuality
                    } else {
                        ElevationSignalQuality.ACQUIRING
                    },
                    statusBannerMessage = null,
                )
            }
            sensorManager.startLocationUpdates()
        } else {
            sensorManager.clearLocation()
            _uiState.update { cur ->
                cur.copy(
                    locationPermissionDenied = true,
                    hasRealLocation = false,
                    hasElevation = false,
                    elevationSignalQuality = ElevationSignalQuality.NO_PERMISSION,
                    elevationAccuracyMeters = null,
                    horizontalAccuracyMeters = null,
                    locationProvider = null,
                    isMslElevation = false,
                    trueNorthActive = false,
                    headingDegrees = normalizeAngle(cur.rawMagneticHeading),
                )
            }
            if (_uiState.value.trueNorthRequested) {
                showTemporaryBanner("Location denied — using Magnetic North")
            }
        }
    }

    fun selectTab(tab: InstrumentTab) {
        if (_uiState.value.activeTab == tab) return
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectLevelMode(mode: LevelMode) {
        if (_uiState.value.levelMode == mode) return
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(levelMode = mode) }
    }

    fun toggleNorthMode(requestLocationPermission: () -> Unit) {
        val cur = _uiState.value
        val nextRequested = !cur.trueNorthRequested
        haptics.playTick(cur.hapticIntensity)
        viewModelScope.launch { prefs.setTrueNorth(nextRequested) }

        if (nextRequested) {
            requestLocationPermission()
            val canApplyTrue = cur.hasRealLocation && !cur.locationPermissionDenied
            _uiState.update {
                it.copy(
                    trueNorthRequested = true,
                    trueNorthActive = canApplyTrue,
                    headingDegrees = computeEffectiveHeading(
                        rawMagnetic = it.rawMagneticHeading,
                        trueNorthActive = canApplyTrue,
                        declination = it.declinationDegrees,
                    ),
                )
            }
            if (canApplyTrue) {
                val sign = if (cur.declinationDegrees >= 0f) "+" else ""
                showTemporaryBanner(
                    "True North · ${sign}${String.format(Locale.US, "%.1f", cur.declinationDegrees)}° decl",
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    trueNorthRequested = false,
                    trueNorthActive = false,
                    statusBannerMessage = null,
                    headingDegrees = normalizeAngle(it.rawMagneticHeading),
                )
            }
        }
    }

    fun toggleBearingLock() {
        val cur = _uiState.value
        if (cur.lockedBearing == null) {
            haptics.playBearingLock(cur.hapticIntensity)
            _uiState.update { it.copy(lockedBearing = normalizeAngle(cur.headingDegrees)) }
        } else {
            haptics.playTick(cur.hapticIntensity)
            _uiState.update { it.copy(lockedBearing = null) }
        }
    }

    fun unlockBearing() {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(lockedBearing = null) }
    }

    fun toggleCoordsFormat() {
        val next = if (_uiState.value.coordsFormat == CoordsFormat.DEC) CoordsFormat.DMS else CoordsFormat.DEC
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(coordsFormat = next) }
        viewModelScope.launch { prefs.setCoordsFormat(next) }
    }

    fun onCoordinatesCopied() {
        haptics.playTick(_uiState.value.hapticIntensity)
        showTemporaryBanner("Coordinates copied to clipboard")
    }

    fun toggleElevationUnit(requestLocationPermission: () -> Unit = {}) {
        val cur = _uiState.value
        when (cur.elevationSignalQuality) {
            ElevationSignalQuality.NO_PERMISSION -> {
                requestLocationPermission()
                return
            }
            ElevationSignalQuality.UNAVAILABLE -> {
                haptics.playTick(cur.hapticIntensity)
                showTemporaryBanner("GPS signal too weak for reliable elevation")
                return
            }
            ElevationSignalQuality.ACQUIRING -> {
                haptics.playTick(cur.hapticIntensity)
                showTemporaryBanner("Acquiring GPS signal for elevation…")
                return
            }
            ElevationSignalQuality.WEAK -> {
                val next = if (cur.elevationUnit == ElevationUnit.METERS) ElevationUnit.FEET else ElevationUnit.METERS
                haptics.playTick(cur.hapticIntensity)
                _uiState.update { it.copy(elevationUnit = next) }
                viewModelScope.launch { prefs.setElevationUnit(next) }
                val accText = cur.elevationAccuracyMeters?.let { " (±${it.toInt()} m)" }.orEmpty()
                showTemporaryBanner("Weak GPS signal$accText — elevation may be approximate")
            }
            ElevationSignalQuality.GOOD -> {
                val next = if (cur.elevationUnit == ElevationUnit.METERS) ElevationUnit.FEET else ElevationUnit.METERS
                haptics.playTick(cur.hapticIntensity)
                _uiState.update { it.copy(elevationUnit = next) }
                viewModelScope.launch { prefs.setElevationUnit(next) }
            }
        }
    }

    fun zeroOrResetLevel() {
        val cur = _uiState.value
        haptics.playLevelLock(cur.hapticIntensity)
        if (cur.hasZeroOffset) {
            _uiState.update { it.copy(rollZeroOffset = 0f, pitchZeroOffset = 0f) }
            viewModelScope.launch { prefs.setZeroOffsets(0f, 0f) }
            showTemporaryBanner("Zero reference cleared")
        } else {
            val activeMode = cur.effectiveLevelMode
            val newRollOffset = if (activeMode == LevelMode.EDGE_1D) cur.edgeTiltDegrees else cur.rollDegrees
            val newPitchOffset = if (activeMode == LevelMode.EDGE_1D) cur.pitchZeroOffset else cur.pitchDegrees
            _uiState.update { it.copy(rollZeroOffset = newRollOffset, pitchZeroOffset = newPitchOffset) }
            viewModelScope.launch { prefs.setZeroOffsets(newRollOffset, newPitchOffset) }
            showTemporaryBanner("Level zeroed at current angle")
        }
    }

    fun setAutoLevelMode(enabled: Boolean) {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(autoLevelMode = enabled) }
        viewModelScope.launch { prefs.setAutoLevelMode(enabled) }
    }

    // Sheets
    fun setShowThemeStudio(show: Boolean) {
        if (show) haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(showThemeStudio = show, showHapticsSheet = false) }
    }

    fun setShowHapticsSheet(show: Boolean) {
        if (show) haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(showHapticsSheet = show, showThemeStudio = false) }
    }

    // Theme Studio actions
    fun setSurfaceMode(mode: SurfaceMode) {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(surfaceMode = mode) }
        viewModelScope.launch { prefs.setSurfaceMode(mode) }
    }

    fun setPalette(palette: InstrumentPalette) {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(palette = palette, useDynamicColor = false) }
        viewModelScope.launch {
            prefs.setPalette(palette)
            prefs.setUseDynamicColor(false)
        }
    }

    fun setHighContrast(enabled: Boolean) {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(highContrast = enabled) }
        viewModelScope.launch { prefs.setHighContrast(enabled) }
    }

    fun toggleDynamicColor() {
        val next = !_uiState.value.useDynamicColor
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(useDynamicColor = next) }
        viewModelScope.launch { prefs.setUseDynamicColor(next) }
    }

    // Haptics actions
    fun setBezelTickInterval(interval: BezelTickInterval) {
        haptics.playTick(_uiState.value.hapticIntensity)
        lastTickBucket = null
        _uiState.update { it.copy(bezelTickInterval = interval) }
        viewModelScope.launch { prefs.setBezelTickInterval(interval) }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        haptics.playCardinalSnap(intensity)
        _uiState.update { it.copy(hapticIntensity = intensity) }
        viewModelScope.launch { prefs.setHapticIntensity(intensity) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    private fun showTemporaryBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBannerMessage = message) }
        bannerJob = viewModelScope.launch {
            delay(3200L)
            _uiState.update { it.copy(statusBannerMessage = null) }
        }
    }

    private fun computeEffectiveHeading(
        rawMagnetic: Float,
        trueNorthActive: Boolean,
        declination: Float,
    ): Float {
        val offset = if (trueNorthActive) declination else 0f
        return applyCardinalSnap(normalizeAngle(rawMagnetic + offset))
    }

    private fun handleHeadingHaptics(
        heading: Float,
        interval: BezelTickInterval,
        intensity: HapticIntensity,
    ) {
        val cardinalIdx = (((normalizeAngle(heading) + 2f) % 360f) / 90f).toInt()
        val nearCardinal = abs(heading % 90f) < 1.2f || abs(heading % 90f) > 88.8f
        if (nearCardinal && lastCardinalBucket != cardinalIdx) {
            lastCardinalBucket = cardinalIdx
            haptics.playCardinalSnap(intensity)
            return
        } else if (!nearCardinal) {
            lastCardinalBucket = null
        }

        if (interval.degrees <= 0) return
        val bucket = floor(normalizeAngle(heading) / interval.degrees).toInt()
        if (lastTickBucket != null && lastTickBucket != bucket) {
            haptics.playTick(intensity)
        }
        lastTickBucket = bucket
    }

    private fun handleLevelHaptics(
        roll: Float,
        pitch: Float,
        edgeTilt: Float,
        intensity: HapticIntensity,
        activeTab: InstrumentTab,
        levelMode: LevelMode,
    ) {
        if (activeTab != InstrumentTab.LEVEL) return
        if (levelMode == LevelMode.BULLSEYE_2D) {
            val isExact = abs(roll) < 0.6f && abs(pitch) < 0.6f
            if (isExact && !wasLevel2D) haptics.playLevelLock(intensity)
            wasLevel2D = isExact
        } else {
            val isExact = abs(edgeTilt) < 0.5f
            if (isExact && !wasLevel1D) haptics.playLevelLock(intensity)
            wasLevel1D = isExact
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stopSensors()
        sensorManager.stopLocationUpdates()
    }
}
