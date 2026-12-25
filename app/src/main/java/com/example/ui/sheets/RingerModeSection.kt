package com.example.ui.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EffectiveRingerMode
import com.example.data.InstrumentUiState
import com.example.data.RingerModeOption
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.components.ExpressiveColorSpring
import com.example.ui.theme.AzimuthTheme

/**
 * Sound / Ringer Mode controls (`Auto | Ring | Vibrate | Silent`), click audio toggle,
 * and live effective-mode status badge matching CompassX's expressive card style.
 */
@Composable
fun RingerModeCard(
    state: InstrumentUiState,
    onSelectRingerMode: (RingerModeOption) -> Unit,
    onToggleClickSound: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val effectiveMode = state.effectiveRingerMode

    val (statusText, rawStatusColor, statusIcon) = when (effectiveMode) {
        EffectiveRingerMode.NORMAL -> {
            if (state.clickSoundEnabled) {
                Triple(
                    stringResource(R.string.ringer_status_ring_sound_on),
                    colors.success,
                    Icons.AutoMirrored.Rounded.VolumeUp,
                )
            } else {
                Triple(
                    stringResource(R.string.ringer_status_ring_sound_off),
                    colors.onCanvasMuted,
                    Icons.Rounded.Vibration,
                )
            }
        }
        EffectiveRingerMode.VIBRATE -> Triple(
            stringResource(R.string.ringer_status_vibrate),
            colors.warning,
            Icons.Rounded.Vibration,
        )
        EffectiveRingerMode.SILENT -> Triple(
            stringResource(R.string.ringer_status_silent),
            colors.onCanvasMuted,
            Icons.Rounded.NotificationsOff,
        )
    }

    val statusColor by animateColorAsState(
        targetValue = rawStatusColor,
        animationSpec = ExpressiveColorSpring,
        label = "ringer_status_color",
    )

    val soundSubtitle = when (effectiveMode) {
        EffectiveRingerMode.NORMAL -> stringResource(R.string.click_sound_subtitle_ring)
        EffectiveRingerMode.VIBRATE -> stringResource(R.string.click_sound_subtitle_vibrate)
        EffectiveRingerMode.SILENT -> stringResource(R.string.click_sound_subtitle_silent)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardHigh,
        border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ringer_mode_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.ringer_mode_label),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onCanvas,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                Text(
                    text = if (state.ringerModeOption == RingerModeOption.AUTO) {
                        stringResource(R.string.ringer_mode_auto_hint)
                    } else {
                        stringResource(R.string.ringer_mode_override_hint)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.onCanvasMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ConnectedSegmentGroup(
                items = RingerModeOption.entries,
                selectedItem = state.ringerModeOption,
                labelProvider = { it.label },
                onSelect = onSelectRingerMode,
                containerColor = colors.cardLow,
                testTagPrefix = "ringer_mode",
            )

            // Subtle live status badge
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ringer_status_badge"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        ),
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = colors.outlineSubtle.copy(alpha = 0.3f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        role = Role.Switch,
                        onClick = { onToggleClickSound(!state.clickSoundEnabled) },
                    )
                    .alpha(if (effectiveMode == EffectiveRingerMode.NORMAL) 1f else 0.62f)
                    .padding(vertical = 2.dp)
                    .testTag("click_sound_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.click_sound_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        ),
                        color = colors.onCanvas,
                    )
                    Text(
                        text = soundSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.onCanvasMuted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = state.clickSoundEnabled,
                    onCheckedChange = onToggleClickSound,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.onCanvasMuted,
                        uncheckedTrackColor = colors.cardHighest,
                    ),
                )
            }
        }
    }
}
