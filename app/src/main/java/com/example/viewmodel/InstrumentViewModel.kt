package com.example.viewmodel

import android.app.Application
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
import com.example.data.MapExportFormat
import com.example.data.OfflineDownloadState
import com.example.data.PersistedTrackState
import com.example.data.SearchedPlace
import com.example.data.TrackPersistence
import com.example.data.TrackPoint
import com.example.data.TrackStatus
import com.example.data.applyCardinalSnap
import com.example.data.normalizeAngle
import com.example.map.MapExportEngine
import com.example.map.OsmTileManager
import com.example.map.TrackRecorder
import com.example.sensors.HapticEngine
import com.example.sensors.InstrumentSensorManager
import com.example.ui.theme.InstrumentPalette
import com.example.ui.theme.SurfaceMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

class InstrumentViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = InstrumentPreferences(application)
    private val sensorManager = InstrumentSensorManager(application)
    private val haptics = HapticEngine(application)
    private val trackPersistence = TrackPersistence(application)
    private val trackRecorder = TrackRecorder()
    val tileManager = OsmTileManager(application)

    private val _uiState = MutableStateFlow(InstrumentUiState())
    val uiState: StateFlow<InstrumentUiState> = _uiState.asStateFlow()

    private var lastTickBucket: Int? = null
    private var lastCardinalBucket: Int? = null
    private var wasLevel2D = false
    private var wasLevel1D = false
    private var bannerJob: Job? = null
    private var searchJob: Job? = null
    private var trackTimerJob: Job? = null
    private var offlineDownloadJob: Job? = null
    private var lastRealTrackFixMs = 0L
    private var demoStepIndex = 0
    private var hasSeededMapCenter = false

    init {
        observePreferences()
        observeSensors()
        observeLocation()
        restorePersistedTrackAndCache()
    }

    private fun restorePersistedTrackAndCache() {
        viewModelScope.launch {
            val saved = trackPersistence.load()
            val (tileCount, tileBytes) = tileManager.getCacheStats()
            _uiState.update { cur ->
                cur.copy(
                    trackStatus = saved.status,
                    trackPoints = saved.points,
                    trackDistanceMeters = saved.distanceMeters,
                    trackDurationSeconds = saved.durationSeconds,
                    trackElevationGainMeters = saved.elevationGainMeters,
                    isTrackSimulated = saved.isSimulated,
                    cachedTileCount = tileCount,
                    cachedTileBytes = tileBytes,
                )
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefs.preferencesFlow.collect { stored ->
                _uiState.update { cur ->
                    val safeTab = if (!stored.mapModeEnabled && (cur.activeTab == InstrumentTab.MAP || cur.activeTab == InstrumentTab.TRACK)) {
                        InstrumentTab.COMPASS
                    } else {
                        cur.activeTab
                    }
                    cur.copy(
                        activeTab = safeTab,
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
                        mapModeEnabled = stored.mapModeEnabled,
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
                var recordedSnapshot: PersistedTrackState? = null
                _uiState.update { cur ->
                    if (cur.locationPermissionDenied) return@update cur
                    val useTrue = cur.trueNorthRequested
                    val effectiveHeading = computeEffectiveHeading(
                        rawMagnetic = cur.rawMagneticHeading,
                        trueNorthActive = useTrue,
                        declination = loc.declinationDegrees,
                    )
                    val shouldRecenter = !hasSeededMapCenter || cur.mapFollowUser
                    hasSeededMapCenter = true

                    // Append real GPS breadcrumb when recording
                    var trackState = PersistedTrackState(
                        status = cur.trackStatus,
                        points = cur.trackPoints,
                        distanceMeters = cur.trackDistanceMeters,
                        durationSeconds = cur.trackDurationSeconds,
                        elevationGainMeters = cur.trackElevationGainMeters,
                        isSimulated = cur.isTrackSimulated,
                    )
                    if (cur.trackStatus == TrackStatus.RECORDING && !cur.isTrackSimulated) {
                        val candidate = TrackPoint(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            altitudeMeters = loc.altitudeMeters,
                            accuracyMeters = loc.horizontalAccuracyMeters ?: 50f,
                            timestampMs = loc.timestampMs,
                        )
                        val updated = trackRecorder.appendFilteredPoint(trackState, candidate, isSimulated = false)
                        if (updated.points.size != trackState.points.size) {
                            lastRealTrackFixMs = System.currentTimeMillis()
                            trackState = updated
                            recordedSnapshot = updated
                        }
                    }

                    cur.copy(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        mapCenterLat = if (shouldRecenter) loc.latitude else cur.mapCenterLat,
                        mapCenterLon = if (shouldRecenter) loc.longitude else cur.mapCenterLon,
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
                        trackPoints = trackState.points,
                        trackDistanceMeters = trackState.distanceMeters,
                        trackElevationGainMeters = trackState.elevationGainMeters,
                    )
                }
                recordedSnapshot?.let { snap -> viewModelScope.launch { trackPersistence.save(snap) } }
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
        _uiState.update { it.copy(showThemeStudio = show, showHapticsSheet = false, showExportSheet = false, showOfflineAreaSheet = false) }
    }

    fun setShowHapticsSheet(show: Boolean) {
        if (show) haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(showHapticsSheet = show, showThemeStudio = false, showExportSheet = false, showOfflineAreaSheet = false) }
    }

    fun setShowExportSheet(show: Boolean) {
        if (show) haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { it.copy(showExportSheet = show, showThemeStudio = false, showHapticsSheet = false, showOfflineAreaSheet = false) }
    }

    fun setShowOfflineAreaSheet(show: Boolean) {
        if (show) {
            haptics.playTick(_uiState.value.hapticIntensity)
            refreshCacheStats()
        }
        _uiState.update { it.copy(showOfflineAreaSheet = show, showThemeStudio = false, showHapticsSheet = false, showExportSheet = false) }
    }

    // Map Mode toggle
    fun setMapModeEnabled(enabled: Boolean) {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update { cur ->
            val nextTab = if (!enabled && (cur.activeTab == InstrumentTab.MAP || cur.activeTab == InstrumentTab.TRACK)) {
                InstrumentTab.COMPASS
            } else cur.activeTab
            cur.copy(mapModeEnabled = enabled, activeTab = nextTab)
        }
        viewModelScope.launch { prefs.setMapModeEnabled(enabled) }
    }

    // Map View controls
    fun panMapTo(lat: Double, lon: Double) {
        _uiState.update { it.copy(mapCenterLat = lat.coerceIn(-85.0, 85.0), mapCenterLon = ((lon + 540.0) % 360.0) - 180.0, mapFollowUser = false) }
    }

    fun setMapZoom(zoom: Int) {
        _uiState.update { it.copy(mapZoom = zoom.coerceIn(OsmTileManager.MIN_ZOOM, OsmTileManager.MAX_ZOOM)) }
    }

    fun locateUserOnMap() {
        val cur = _uiState.value
        haptics.playTick(cur.hapticIntensity)
        _uiState.update { it.copy(mapCenterLat = cur.latitude, mapCenterLon = cur.longitude, mapFollowUser = true, mapZoom = cur.mapZoom.coerceAtLeast(15)) }
    }

    fun onMapSearchQueryChanged(query: String) {
        _uiState.update { it.copy(mapSearchQuery = query, mapSearchError = null) }
        searchJob?.cancel()
        if (query.trim().isEmpty()) {
            _uiState.update { it.copy(mapSearchResults = emptyList(), mapSearching = false, mapSearchError = null) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(mapSearching = true) }
            // >= 700ms debounce to stay strictly polite to free Nominatim API
            val instantCoords = OsmTileManager.parseRawCoordinates(query)
            if (instantCoords == null) delay(700L)
            val result = tileManager.searchPlaces(query)
            result.onSuccess { list ->
                _uiState.update { it.copy(mapSearchResults = list, mapSearching = false, mapSearchError = if (list.isEmpty()) "No matches found" else null) }
            }.onFailure { err ->
                _uiState.update { it.copy(mapSearchResults = emptyList(), mapSearching = false, mapSearchError = err.message ?: "Search unavailable") }
            }
        }
    }

    fun selectSearchedPlace(place: SearchedPlace) {
        haptics.playTick(_uiState.value.hapticIntensity)
        _uiState.update {
            it.copy(
                searchedPlace = place,
                mapCenterLat = place.latitude,
                mapCenterLon = place.longitude,
                mapFollowUser = false,
                mapZoom = it.mapZoom.coerceAtLeast(15),
                mapSearchResults = emptyList(),
                mapSearchQuery = place.name,
                mapSearchError = null,
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(mapSearchQuery = "", mapSearchResults = emptyList(), mapSearching = false, mapSearchError = null, searchedPlace = null) }
    }

    // Offline Map Area Download
    fun setOfflineRadiusKm(km: Int) {
        _uiState.update { it.copy(offlineRadiusKm = km.coerceIn(1, 4), offlineDownloadState = OfflineDownloadState.Idle) }
    }

    fun startOfflineAreaDownload() {
        val cur = _uiState.value
        if (cur.offlineDownloadState is OfflineDownloadState.Downloading) return
        offlineDownloadJob?.cancel()
        offlineDownloadJob = viewModelScope.launch {
            val planned = tileManager.planOfflineTiles(cur.mapCenterLat, cur.mapCenterLon, cur.offlineRadiusKm)
            _uiState.update { it.copy(offlineDownloadState = OfflineDownloadState.Downloading(0, planned.size)) }
            val result = tileManager.downloadOfflineArea(cur.mapCenterLat, cur.mapCenterLon, cur.offlineRadiusKm) { done, total ->
                _uiState.update { it.copy(offlineDownloadState = OfflineDownloadState.Downloading(done, total)) }
            }
            val (count, bytes) = tileManager.getCacheStats()
            result.onSuccess { okCount ->
                _uiState.update {
                    it.copy(
                        cachedTileCount = count,
                        cachedTileBytes = bytes,
                        offlineDownloadState = OfflineDownloadState.Completed(okCount),
                    )
                }
                showTemporaryBanner("Saved $okCount map tiles offline")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        cachedTileCount = count,
                        cachedTileBytes = bytes,
                        offlineDownloadState = OfflineDownloadState.Error(err.message ?: "Download failed"),
                    )
                }
            }
        }
    }

    fun clearOfflineTileCache() {
        viewModelScope.launch {
            offlineDownloadJob?.cancel()
            tileManager.clearCache()
            _uiState.update { it.copy(cachedTileCount = 0, cachedTileBytes = 0L, offlineDownloadState = OfflineDownloadState.Idle) }
            showTemporaryBanner("Offline map cache cleared")
        }
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            val (count, bytes) = tileManager.getCacheStats()
            _uiState.update { it.copy(cachedTileCount = count, cachedTileBytes = bytes) }
        }
    }

    fun exportMap(format: MapExportFormat) {
        val cur = _uiState.value
        if (cur.exportInProgress) return
        haptics.playTick(cur.hapticIntensity)
        viewModelScope.launch {
            _uiState.update { it.copy(exportInProgress = true) }
            val result = MapExportEngine.exportAndShare(getApplication(), cur, tileManager, format)
            _uiState.update { it.copy(exportInProgress = false, showExportSheet = false) }
            result.onSuccess { name ->
                showTemporaryBanner("Exported $name")
            }.onFailure {
                showTemporaryBanner("Export failed — please try again")
            }
        }
    }

    // GPS Backtrack Recording (single coroutine timer, zero duplicate intervals)
    fun startTracking() {
        val cur = _uiState.value
        if (cur.trackStatus == TrackStatus.RECORDING) return
        haptics.playBearingLock(cur.hapticIntensity)
        demoStepIndex = 0
        lastRealTrackFixMs = if (cur.hasRealLocation) System.currentTimeMillis() else 0L
        val useDemo = !cur.hasRealLocation
        val seedPoint = TrackPoint(
            latitude = cur.latitude,
            longitude = cur.longitude,
            altitudeMeters = if (cur.hasElevation) cur.elevationMeters else 42.0,
            accuracyMeters = if (useDemo) 6f else (cur.horizontalAccuracyMeters ?: 12f),
        )
        val initialPoints = if (cur.trackPoints.isEmpty()) listOf(seedPoint) else cur.trackPoints
        _uiState.update {
            it.copy(
                trackStatus = TrackStatus.RECORDING,
                trackPoints = initialPoints,
                isTrackSimulated = useDemo || cur.isTrackSimulated,
            )
        }
        persistCurrentTrack()
        startSingleTrackTimer()
    }

    fun pauseTracking() {
        val cur = _uiState.value
        if (cur.trackStatus != TrackStatus.RECORDING) return
        haptics.playTick(cur.hapticIntensity)
        trackTimerJob?.cancel()
        trackTimerJob = null
        _uiState.update { it.copy(trackStatus = TrackStatus.PAUSED) }
        persistCurrentTrack()
    }

    fun resumeTracking() {
        val cur = _uiState.value
        if (cur.trackStatus != TrackStatus.PAUSED) return
        haptics.playTick(cur.hapticIntensity)
        _uiState.update { it.copy(trackStatus = TrackStatus.RECORDING) }
        persistCurrentTrack()
        startSingleTrackTimer()
    }

    fun deleteTrack() {
        haptics.playTick(_uiState.value.hapticIntensity)
        trackTimerJob?.cancel()
        trackTimerJob = null
        demoStepIndex = 0
        _uiState.update {
            it.copy(
                trackStatus = TrackStatus.IDLE,
                trackPoints = emptyList(),
                trackDistanceMeters = 0.0,
                trackDurationSeconds = 0L,
                trackElevationGainMeters = 0.0,
                isTrackSimulated = false,
            )
        }
        viewModelScope.launch { trackPersistence.clear() }
        showTemporaryBanner("Track cleared")
    }

    private fun startSingleTrackTimer() {
        trackTimerJob?.cancel()
        trackTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                var snapshotToSave: PersistedTrackState? = null
                _uiState.update { cur ->
                    if (cur.trackStatus != TrackStatus.RECORDING) return@update cur
                    val nextDuration = cur.trackDurationSeconds + 1L
                    var nextState = PersistedTrackState(
                        status = cur.trackStatus,
                        points = cur.trackPoints,
                        distanceMeters = cur.trackDistanceMeters,
                        durationSeconds = nextDuration,
                        elevationGainMeters = cur.trackElevationGainMeters,
                        isSimulated = cur.isTrackSimulated,
                    )
                    // Simulate smooth desktop/emulator demo movement only when no real GPS is active
                    if (cur.isTrackSimulated && nextDuration % 2L == 0L && cur.trackPoints.isNotEmpty()) {
                        val last = cur.trackPoints.last()
                        val demoPt = trackRecorder.nextDemoPoint(
                            last.latitude,
                            last.longitude,
                            last.altitudeMeters ?: 42.0,
                            demoStepIndex++,
                        )
                        nextState = trackRecorder.appendFilteredPoint(nextState, demoPt, isSimulated = true)
                        snapshotToSave = nextState
                    } else if (nextDuration % 10L == 0L) {
                        snapshotToSave = nextState
                    }
                    cur.copy(
                        trackDurationSeconds = nextDuration,
                        trackPoints = nextState.points,
                        trackDistanceMeters = nextState.distanceMeters,
                        trackElevationGainMeters = nextState.elevationGainMeters,
                        latitude = if (cur.isTrackSimulated && nextState.points.isNotEmpty()) nextState.points.last().latitude else cur.latitude,
                        longitude = if (cur.isTrackSimulated && nextState.points.isNotEmpty()) nextState.points.last().longitude else cur.longitude,
                    )
                }
                snapshotToSave?.let { snap -> viewModelScope.launch { trackPersistence.save(snap) } }
            }
        }
    }

    private fun persistCurrentTrack() {
        val cur = _uiState.value
        val snap = PersistedTrackState(
            status = cur.trackStatus,
            points = cur.trackPoints,
            distanceMeters = cur.trackDistanceMeters,
            durationSeconds = cur.trackDurationSeconds,
            elevationGainMeters = cur.trackElevationGainMeters,
            isSimulated = cur.isTrackSimulated,
        )
        viewModelScope.launch { trackPersistence.save(snap) }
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
        trackTimerJob?.cancel()
        offlineDownloadJob?.cancel()
        searchJob?.cancel()
        sensorManager.stopSensors()
        sensorManager.stopLocationUpdates()
    }
}
