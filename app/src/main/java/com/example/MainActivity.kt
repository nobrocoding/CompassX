package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.InstrumentTab
import com.example.ui.components.BottomInstrumentPillNav
import com.example.ui.screens.CompassScreen
import com.example.ui.screens.LevelScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.TrackScreen
import com.example.ui.sheets.HapticsSheet
import com.example.ui.sheets.MapExportSheet
import com.example.ui.sheets.OfflineAreaSheet
import com.example.ui.sheets.ThemeStudioSheet
import com.example.ui.theme.AzimuthAppTheme
import com.example.ui.theme.AzimuthTheme
import com.example.viewmodel.InstrumentViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AzimuthRootApp()
        }
    }
}

@Composable
private fun AzimuthRootApp(
    viewModel: InstrumentViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(650L)
        showSplash = false
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (result[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        viewModel.onLocationPermissionResult(granted)
    }

    val requestLocationPermission = {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            viewModel.onLocationPermissionResult(true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    // Check or request location permission on launch when True North is enabled
    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            viewModel.onLocationPermissionResult(true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    // Hook sensors & location to lifecycle (also re-check permission when returning from Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    val fineGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                    val coarseGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                    viewModel.onLocationPermissionResult(fineGranted || coarseGranted)
                    viewModel.onStart()
                }
                Lifecycle.Event.ON_STOP -> viewModel.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onStop()
        }
    }

    AzimuthAppTheme(
        surfaceMode = state.surfaceMode,
        palette = state.palette,
        highContrast = state.highContrast,
        useDynamicColor = state.useDynamicColor,
    ) {
        val colors = AzimuthTheme.colors

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surfaceCanvas),
        ) {
            // Main Screen Content with smooth M3 Expressive spring transitions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp),
            ) {
                AnimatedContent(
                    targetState = state.activeTab,
                    transitionSpec = {
                        val slideDir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        val springOffset = spring<IntOffset>(stiffness = 280f, dampingRatio = 0.84f)
                        (slideInHorizontally(animationSpec = springOffset) { it / 7 * slideDir } + fadeIn(androidx.compose.animation.core.tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = springOffset) { -it / 7 * slideDir } + fadeOut(androidx.compose.animation.core.tween(170)))
                    },
                    label = "tab_content_transition",
                ) { tab ->
                    when (tab) {
                        InstrumentTab.COMPASS -> CompassScreen(
                            state = state,
                            onToggleNorthMode = { viewModel.toggleNorthMode(requestLocationPermission) },
                            onOpenThemeStudio = { viewModel.setShowThemeStudio(true) },
                            onOpenCalibration = { viewModel.setShowHapticsSheet(true) },
                            onTapDial = viewModel::toggleBearingLock,
                            onUnlockBearing = viewModel::unlockBearing,
                            onToggleCoordsFormat = viewModel::toggleCoordsFormat,
                            onCopyCoordinates = viewModel::onCoordinatesCopied,
                            onRequestLocation = requestLocationPermission,
                            onToggleElevationUnit = { viewModel.toggleElevationUnit(requestLocationPermission) },
                            onDismissBanner = viewModel::dismissBanner,
                        )

                        InstrumentTab.LEVEL -> LevelScreen(
                            state = state,
                            onSelectLevelMode = viewModel::selectLevelMode,
                            onOpenThemeStudio = { viewModel.setShowThemeStudio(true) },
                            onOpenCalibration = { viewModel.setShowHapticsSheet(true) },
                            onZeroCalibrate = viewModel::zeroOrResetLevel,
                        )

                        InstrumentTab.MAP -> MapScreen(
                            state = state,
                            tileManager = viewModel.tileManager,
                            onSearchQueryChanged = viewModel::onMapSearchQueryChanged,
                            onSelectSearchResult = viewModel::selectSearchedPlace,
                            onClearSearch = viewModel::clearSearch,
                            onPanMap = viewModel::panMapTo,
                            onChangeZoom = viewModel::setMapZoom,
                            onLocate = {
                                requestLocationPermission()
                                viewModel.locateUserOnMap()
                            },
                            onOpenExport = { viewModel.setShowExportSheet(true) },
                            onOpenThemeStudio = { viewModel.setShowThemeStudio(true) },
                            onOpenCalibration = { viewModel.setShowHapticsSheet(true) },
                        )

                        InstrumentTab.TRACK -> TrackScreen(
                            state = state,
                            onStart = {
                                requestLocationPermission()
                                viewModel.startTracking()
                            },
                            onPause = viewModel::pauseTracking,
                            onResume = viewModel::resumeTracking,
                            onDelete = viewModel::deleteTrack,
                            onOpenThemeStudio = { viewModel.setShowThemeStudio(true) },
                            onOpenCalibration = { viewModel.setShowHapticsSheet(true) },
                        )
                    }
                }
            }

            // Floating feedback toast on Map / Track / Level tabs (Compass shows its own banner)
            AnimatedVisibility(
                visible = state.statusBannerMessage != null && state.activeTab != InstrumentTab.COMPASS,
                enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp, start = 20.dp, end = 20.dp),
            ) {
                state.statusBannerMessage?.let { msg ->
                    Surface(
                        shape = CircleShape,
                        color = colors.cardHighest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                        shadowElevation = 6.dp,
                        onClick = viewModel::dismissBanner,
                        modifier = Modifier.testTag("global_status_banner"),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onCanvas,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Auto-dismiss transient status banners after 3.2 seconds
            LaunchedEffect(state.statusBannerMessage) {
                if (state.statusBannerMessage != null) {
                    delay(3200L)
                    viewModel.dismissBanner()
                }
            }

            // Floating bottom Instrument Pill Navigation
            BottomInstrumentPillNav(
                activeTab = state.activeTab,
                mapModeEnabled = state.mapModeEnabled,
                onSelectTab = viewModel::selectTab,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            // Theme Studio Bottom Sheet Overlay
            ThemeStudioSheet(
                state = state,
                onDismiss = { viewModel.setShowThemeStudio(false) },
                onSelectSurfaceMode = viewModel::setSurfaceMode,
                onSelectPalette = viewModel::setPalette,
                onToggleDynamicColor = viewModel::toggleDynamicColor,
                onToggleMapMode = viewModel::setMapModeEnabled,
                onOpenOfflineArea = {
                    viewModel.setShowThemeStudio(false)
                    viewModel.refreshCacheStats()
                    viewModel.setShowOfflineAreaSheet(true)
                },
            )

            // Haptics Settings Bottom Sheet Overlay (Auto-Calibrating Sensors)
            HapticsSheet(
                state = state,
                onDismiss = { viewModel.setShowHapticsSheet(false) },
                onSelectBezelTick = viewModel::setBezelTickInterval,
                onSelectHapticIntensity = viewModel::setHapticIntensity,
                onToggleAutoLevel = viewModel::setAutoLevelMode,
                onToggleMapMode = viewModel::setMapModeEnabled,
            )

            // Map Export Modal (PNG / PDF / GeoJSON)
            MapExportSheet(
                state = state,
                onDismiss = { viewModel.setShowExportSheet(false) },
                onExport = viewModel::exportMap,
            )

            // Offline Map Area Download Modal
            OfflineAreaSheet(
                state = state,
                tileManager = viewModel.tileManager,
                onDismiss = { viewModel.setShowOfflineAreaSheet(false) },
                onSelectRadiusKm = viewModel::setOfflineRadiusKm,
                onStartDownload = viewModel::startOfflineAreaDownload,
                onClearCache = viewModel::clearOfflineTileCache,
            )

            // Brief cold-start splash overlay showing the exact official app_logo
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(tween(0)),
                exit = fadeOut(tween(320)) + scaleOut(targetScale = 1.04f, animationSpec = tween(320)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surfaceCanvas)
                        .testTag("launch_splash_overlay"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = stringResource(R.string.cd_app_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(128.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = colors.outlineSubtle.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(28.dp),
                                )
                                .testTag("splash_app_logo"),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = colors.onCanvas,
                        )
                    }
                }
            }
        }
    }
}
