package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CoordsFormat
import com.example.data.ElevationSignalQuality
import com.example.data.InstrumentUiState
import com.example.data.MagneticFieldQuality
import com.example.data.formatBearingDelta
import com.example.data.formatCoordinates
import com.example.data.formatElevation
import com.example.ui.components.CompassDial
import com.example.ui.components.HeaderActionButtons
import com.example.ui.theme.AzimuthTheme
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.ui.theme.RedHatDisplayFamily
import com.example.ui.theme.RedHatMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CompassScreen(
    state: InstrumentUiState,
    onToggleNorthMode: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenCalibration: () -> Unit,
    onTapDial: () -> Unit,
    onUnlockBearing: () -> Unit,
    onToggleCoordsFormat: () -> Unit,
    onCopyCoordinates: () -> Unit,
    onRequestLocation: () -> Unit,
    onToggleElevationUnit: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val context = LocalContext.current
    var justCopied by remember { mutableStateOf(false) }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1800L)
            justCopied = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))

        // Top Bar: True North chip (left) | Settings gear + Sliders (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = colors.cardLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (colors.highContrast) colors.outlineSubtle else colors.outlineSubtle.copy(alpha = 0.35f),
                ),
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onToggleNorthMode,
                    )
                    .testTag("north_mode_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = stringResource(R.string.cd_north_mode),
                        tint = if (state.trueNorthRequested) colors.accent else colors.onCanvasMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (state.trueNorthRequested) {
                            stringResource(R.string.true_north)
                        } else {
                            stringResource(R.string.magnetic_north)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onCanvas,
                        maxLines = 1,
                    )
                }
            }

            HeaderActionButtons(
                onOpenThemeStudio = onOpenThemeStudio,
                onOpenCalibration = onOpenCalibration,
            )
        }

        // Optional graceful True North / status notification banner
        AnimatedVisibility(
            visible = state.statusBannerMessage != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically(),
        ) {
            val message = state.statusBannerMessage.orEmpty()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardHigh,
                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f)),
                modifier = Modifier
                    .padding(top = 10.dp)
                    .widthIn(max = 520.dp)
                    .clickable(onClick = onDismissBanner),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onCanvas,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        Spacer(Modifier.weight(0.55f))

        // Precision 72-tick Compass Dial with integrated spirit level bubble
        CompassDial(
            headingDegrees = state.headingDegrees,
            lockedBearing = state.lockedBearing,
            rollDegrees = state.calibratedRoll,
            pitchDegrees = state.calibratedPitch,
            isLevelExact = state.isLevelExact2D,
            onTapDial = onTapDial,
            modifier = Modifier
                .weight(4.2f, fill = false)
                .fillMaxWidth(0.84f)
                .widthIn(max = 310.dp),
        )

        Spacer(Modifier.weight(0.5f))

        // Hero Bearing Readout: "247°" + "[WSW]" pill badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val headingInt = state.headingDegrees.roundToInt() % 360
            Text(
                text = "${headingInt}°",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = RedHatDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 68.sp,
                    letterSpacing = (-2.0).sp,
                    fontFeatureSettings = "tnum",
                ),
                color = colors.onCanvas,
                maxLines = 1,
                modifier = Modifier.testTag("hero_heading_readout"),
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.accentSoft)
                    .border(
                        width = 1.dp,
                        color = colors.accent.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = state.cardinal,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = RedHatDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 0.6.sp,
                    ),
                    color = colors.accent,
                    maxLines = 1,
                )
            }
        }

        // Bearing lock chip appears smoothly only when a bearing is locked
        AnimatedVisibility(
            visible = state.lockedBearing != null,
            enter = fadeIn() + scaleIn(initialScale = 0.90f) + slideInVertically { -it / 4 },
            exit = fadeOut() + scaleOut(targetScale = 0.90f) + slideOutVertically { -it / 4 },
        ) {
            val locked = state.lockedBearing ?: state.headingDegrees
            val deltaLabel = formatBearingDelta(state.headingDegrees, locked)
            Surface(
                shape = CircleShape,
                color = colors.accent,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onUnlockBearing,
                    )
                    .testTag("bearing_lock_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = deltaLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = RedHatMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onAccent,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_unlock_bearing),
                        tint = colors.onAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(Modifier.weight(0.65f))

        // Telemetry Cards Stack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Coordinates Card with Copy button & DEC / DMS toggle pill
            val formattedCoords = formatCoordinates(state.latitude, state.longitude, state.coordsFormat)
            val coordsDisplayText = when {
                state.hasRealLocation -> formattedCoords
                state.locationPermissionDenied -> stringResource(R.string.coords_permission_needed)
                else -> stringResource(R.string.coords_acquiring)
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.cardLow,
                border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.8f else 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!state.hasRealLocation && state.locationPermissionDenied) {
                            Modifier.clickable(onClick = onRequestLocation)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_coordinates),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.onCanvasMuted,
                        )
                        Text(
                            text = coordsDisplayText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = RedHatMonoFamily,
                                fontSize = if (!state.hasRealLocation) {
                                    13.sp
                                } else if (state.coordsFormat == CoordsFormat.DMS) {
                                    12.5.sp
                                } else {
                                    13.5.sp
                                },
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (state.hasRealLocation) colors.onCanvas else colors.onCanvasMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("coordinates_readout"),
                        )
                    }

                    // Copy Coordinates button (48dp touch target)
                    IconButton(
                        onClick = {
                            if (state.hasRealLocation) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Coordinates", formattedCoords))
                                justCopied = true
                                onCopyCoordinates()
                            } else {
                                onRequestLocation()
                            }
                        },
                        enabled = state.hasRealLocation || state.locationPermissionDenied,
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = if (justCopied) colors.success else colors.onCanvasMuted,
                        ),
                        modifier = Modifier.testTag("copy_coordinates_button"),
                    ) {
                        Icon(
                            imageVector = if (justCopied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_coordinates),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // DEC / DMS format toggle pill (48dp accessible touch target)
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = onToggleCoordsFormat,
                            )
                            .padding(horizontal = 4.dp)
                            .testTag("coords_format_toggle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.cardHighest)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = state.coordsFormat.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RedHatMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                ),
                                color = colors.onCanvas,
                            )
                        }
                    }
                }
            }

            // Elevation & Magnetic Field side-by-side cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Elevation Card (toggles m / ft; strictly gated by GPS signal quality & permission)
                val (elevValue, elevUnit) = formatElevation(state.elevationMeters, state.elevationUnit)
                val showElevValue = state.hasElevation && !state.locationPermissionDenied &&
                    (state.elevationSignalQuality == ElevationSignalQuality.GOOD ||
                        state.elevationSignalQuality == ElevationSignalQuality.WEAK)
                val (elevStatusText, elevStatusColor) = when {
                    state.locationPermissionDenied || state.elevationSignalQuality == ElevationSignalQuality.NO_PERMISSION ->
                        stringResource(R.string.elevation_no_gps) to colors.onCanvasMuted
                    state.elevationSignalQuality == ElevationSignalQuality.WEAK ->
                        stringResource(R.string.elevation_weak) to colors.warning
                    state.elevationSignalQuality == ElevationSignalQuality.UNAVAILABLE ->
                        stringResource(R.string.elevation_low_signal) to colors.warning
                    state.elevationSignalQuality == ElevationSignalQuality.ACQUIRING || !state.hasRealLocation ->
                        stringResource(R.string.elevation_acquiring) to colors.onCanvasMuted
                    else -> null to colors.onCanvasMuted
                }
                val elevBorderColor = if (state.elevationSignalQuality == ElevationSignalQuality.WEAK && !state.locationPermissionDenied) {
                    colors.warning.copy(alpha = 0.55f)
                } else {
                    colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.8f else 0.35f)
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.cardLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = elevBorderColor,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = onToggleElevationUnit,
                        )
                        .testTag("elevation_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_elevation),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.onCanvasMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (showElevValue) elevValue else "—",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = RedHatMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 20.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (showElevValue) colors.onCanvas else colors.onCanvasMuted,
                                    maxLines = 1,
                                )
                                if (showElevValue) {
                                    Text(
                                        text = elevUnit,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onCanvasMuted,
                                        modifier = Modifier.padding(bottom = 1.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (elevStatusText != null) {
                                Text(
                                    text = elevStatusText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = elevStatusColor,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("elevation_status_badge"),
                                )
                            }
                        }
                    }
                }

                // Magnetic Field µT Card (taps to open Calibration sheet)
                val (statusText, statusColor) = when (state.fieldQuality) {
                    MagneticFieldQuality.GOOD -> stringResource(R.string.field_good) to colors.success
                    MagneticFieldQuality.FAIR -> stringResource(R.string.field_fair) to colors.warning
                    MagneticFieldQuality.INTERFERENCE -> stringResource(R.string.field_interference) to colors.danger
                    MagneticFieldQuality.WEAK -> stringResource(R.string.field_weak) to colors.warning
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.cardLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (state.isInterferenceDetected) {
                            colors.danger.copy(alpha = 0.65f)
                        } else {
                            colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.8f else 0.35f)
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = onOpenCalibration,
                        )
                        .testTag("magnetic_field_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_magnetic_field),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.onCanvasMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${state.magneticFieldUt.roundToInt()}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = RedHatMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 20.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = colors.onCanvas,
                                )
                                Text(
                                    text = "µT",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onCanvasMuted,
                                    modifier = Modifier.padding(bottom = 1.dp),
                                )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}
