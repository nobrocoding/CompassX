package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BezelTickInterval
import com.example.data.HapticIntensity
import com.example.data.InstrumentUiState
import com.example.data.MagneticFieldQuality
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatDisplayFamily
import com.example.ui.theme.RedHatMonoFamily
import kotlin.math.roundToInt

/**
 * Streamlined Haptics settings sheet. Sensor calibration runs automatically
 * in the background with adaptive filtering — no manual calibration needed.
 */
@Composable
fun HapticsSheet(
    state: InstrumentUiState,
    onDismiss: () -> Unit,
    onSelectBezelTick: (BezelTickInterval) -> Unit,
    onSelectHapticIntensity: (HapticIntensity) -> Unit,
    onToggleAutoLevel: (Boolean) -> Unit,
    onToggleMapMode: (Boolean) -> Unit,
) {
    val colors = AzimuthTheme.colors

    ExpressiveBottomSheet(
        visible = state.showHapticsSheet,
        onDismiss = onDismiss,
    ) {
        Spacer(Modifier.height(14.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.haptics_sheet_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = RedHatDisplayFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.onCanvas,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.haptics_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = colors.onCanvasMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.cardHigh,
                modifier = Modifier.testTag("haptics_close_button"),
            ) {
                IconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = colors.onCanvas),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Tactile Haptics Engine Card (Bezel Tick Interval + Haptic Intensity)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardHigh,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.haptics_engine_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onCanvas,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.bezel_tick_interval),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.onCanvasMuted,
                    )
                    ConnectedSegmentGroup(
                        items = BezelTickInterval.entries,
                        selectedItem = state.bezelTickInterval,
                        labelProvider = { it.label },
                        onSelect = onSelectBezelTick,
                        containerColor = colors.cardLow,
                        testTagPrefix = "bezel_tick",
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.haptic_intensity),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.onCanvasMuted,
                    )
                    ConnectedSegmentGroup(
                        items = HapticIntensity.entries,
                        selectedItem = state.hapticIntensity,
                        labelProvider = { it.label },
                        onSelect = onSelectHapticIntensity,
                        containerColor = colors.cardLow,
                        testTagPrefix = "haptic_intensity",
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Adaptive Auto Level Toggle Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardHigh,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.autoLevelMode) colors.accent.copy(alpha = 0.5f) else colors.outlineSubtle.copy(alpha = 0.35f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(
                    role = Role.Switch,
                    onClick = { onToggleAutoLevel(!state.autoLevelMode) },
                )
                .testTag("auto_level_toggle"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.auto_level_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onCanvas,
                    )
                    Text(
                        text = stringResource(R.string.auto_level_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onCanvasMuted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = state.autoLevelMode,
                    onCheckedChange = onToggleAutoLevel,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.onCanvasMuted,
                        uncheckedTrackColor = colors.cardHighest,
                    ),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Map Mode Toggle Card (expands bottom nav to Compass | Level | Map | Track)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardHigh,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.mapModeEnabled) colors.accent.copy(alpha = 0.5f) else colors.outlineSubtle.copy(alpha = 0.35f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(
                    role = Role.Switch,
                    onClick = { onToggleMapMode(!state.mapModeEnabled) },
                )
                .testTag("haptics_map_mode_toggle"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.map_mode_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onCanvas,
                    )
                    Text(
                        text = stringResource(
                            if (state.mapModeEnabled) R.string.map_mode_subtitle_on else R.string.map_mode_subtitle_off,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onCanvasMuted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = state.mapModeEnabled,
                    onCheckedChange = onToggleMapMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.onCanvasMuted,
                        uncheckedTrackColor = colors.cardHighest,
                    ),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Passive Auto-Calibration Status Pill (read-only indicator)
        val utRounded = state.magneticFieldUt.roundToInt()
        val (statusText, statusColor, statusIcon) = when (state.fieldQuality) {
            MagneticFieldQuality.INTERFERENCE -> Triple(
                stringResource(R.string.auto_cal_interference_fmt, utRounded),
                colors.warning,
                Icons.Rounded.WarningAmber,
            )
            MagneticFieldQuality.WEAK -> Triple(
                stringResource(R.string.auto_cal_weak_fmt, utRounded),
                colors.warning,
                Icons.Rounded.AutoMode,
            )
            MagneticFieldQuality.FAIR -> Triple(
                stringResource(R.string.auto_cal_active_fmt, utRounded),
                colors.success,
                Icons.Rounded.AutoMode,
            )
            MagneticFieldQuality.GOOD -> Triple(
                stringResource(R.string.auto_cal_active_fmt, utRounded),
                colors.success,
                Icons.Rounded.AutoMode,
            )
        }

        Surface(
            shape = CircleShape,
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("auto_calibration_status_chip"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = RedHatMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = statusColor,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Done primary pill button
        Surface(
            shape = CircleShape,
            color = colors.accent,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onDismiss,
                )
                .testTag("haptics_done_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.action_done),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                    color = colors.onAccent,
                )
            }
        }
    }
}
