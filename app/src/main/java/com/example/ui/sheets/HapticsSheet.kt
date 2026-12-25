package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.BezelTickInterval
import com.example.data.HapticIntensity
import com.example.data.InstrumentUiState
import com.example.data.MagneticFieldQuality
import com.example.data.RingerModeOption
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatDisplayFamily
import com.example.ui.theme.RedHatMonoFamily
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/nobrocoding/CompassX"
private const val GITHUB_RELEASES_URL = "https://github.com/nobrocoding/CompassX/releases"
private const val GITHUB_ISSUES_URL = "https://github.com/nobrocoding/CompassX/issues"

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
    onSelectRingerMode: (RingerModeOption) -> Unit,
    onToggleClickSound: (Boolean) -> Unit,
    onToggleAutoLevel: (Boolean) -> Unit,
) {
    val colors = AzimuthTheme.colors
    val uriHandler = LocalUriHandler.current
    val openUrl: (String) -> Unit = { url ->
        runCatching { uriHandler.openUri(url) }
    }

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
            Text(
                text = stringResource(R.string.haptics_sheet_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = RedHatDisplayFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.56).sp,
                ),
                color = colors.onCanvas,
                modifier = Modifier.weight(1f),
            )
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

        // Sound / Ringer Mode & Click Audio Card
        RingerModeCard(
            state = state,
            onSelectRingerMode = onSelectRingerMode,
            onToggleClickSound = onToggleClickSound,
        )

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

        Spacer(Modifier.height(18.dp))

        // Open Source & Updates Section
        Text(
            text = stringResource(R.string.oss_section_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onCanvasMuted,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardHigh,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("oss_updates_card"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                OpenSourceRow(
                    icon = Icons.Rounded.Code,
                    title = stringResource(R.string.oss_repo_title),
                    subtitle = stringResource(R.string.oss_repo_subtitle),
                    onClick = { openUrl(GITHUB_REPO_URL) },
                    modifier = Modifier.testTag("github_repo_button"),
                )
                HorizontalDivider(
                    color = colors.outlineSubtle.copy(alpha = 0.3f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                OpenSourceRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = stringResource(R.string.oss_releases_title),
                    subtitle = stringResource(R.string.oss_releases_subtitle),
                    onClick = { openUrl(GITHUB_RELEASES_URL) },
                    modifier = Modifier.testTag("github_releases_button"),
                )
                HorizontalDivider(
                    color = colors.outlineSubtle.copy(alpha = 0.3f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                OpenSourceRow(
                    icon = Icons.Rounded.BugReport,
                    title = stringResource(R.string.oss_issues_title),
                    subtitle = stringResource(R.string.oss_issues_subtitle),
                    onClick = { openUrl(GITHUB_ISSUES_URL) },
                    modifier = Modifier.testTag("github_issues_button"),
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Centered About / Open Source Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_footer"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(5.dp)),
                )
                Text(
                    text = stringResource(R.string.footer_built_in_india),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                    color = colors.onCanvas,
                )
            }
            Text(
                text = stringResource(R.string.footer_open_source),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.onCanvasMuted,
            )
            Text(
                text = stringResource(R.string.footer_made_by),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                ),
                color = colors.onCanvasMuted,
            )
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = CircleShape,
                color = colors.cardHigh,
                border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("version_badge"),
            ) {
                Text(
                    text = stringResource(R.string.footer_version_badge, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RedHatMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 0.3.sp,
                    ),
                    color = colors.onCanvasMuted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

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

@Composable
private fun OpenSourceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                ),
                color = colors.onCanvas,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.onCanvasMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = stringResource(R.string.cd_open_external_link),
            tint = colors.onCanvasMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
