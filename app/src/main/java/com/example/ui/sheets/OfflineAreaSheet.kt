package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CoordsFormat
import com.example.data.InstrumentUiState
import com.example.data.OfflineDownloadState
import com.example.data.formatCoordinates
import com.example.map.OsmTileManager
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatDisplayFamily
import com.example.ui.theme.RedHatMonoFamily

private val OFFLINE_RADIUS_OPTIONS = listOf(1, 2, 4)

@Composable
fun OfflineAreaSheet(
    state: InstrumentUiState,
    tileManager: OsmTileManager,
    onDismiss: () -> Unit,
    onSelectRadiusKm: (Int) -> Unit,
    onStartDownload: () -> Unit,
    onClearCache: () -> Unit,
) {
    val colors = AzimuthTheme.colors
    val plannedTiles = remember(state.mapCenterLat, state.mapCenterLon, state.offlineRadiusKm) {
        tileManager.planOfflineTiles(state.mapCenterLat, state.mapCenterLon, state.offlineRadiusKm)
    }
    val zoomLabel = remember(state.offlineRadiusKm) {
        when (state.offlineRadiusKm) {
            1 -> "z13–z15"
            2 -> "z12–z14"
            else -> "z12–z13"
        }
    }
    val isDownloading = state.offlineDownloadState is OfflineDownloadState.Downloading
    val centerCoords = remember(state.mapCenterLat, state.mapCenterLon) {
        formatCoordinates(state.mapCenterLat, state.mapCenterLon, CoordsFormat.DMS)
    }

    ExpressiveBottomSheet(
        visible = state.showOfflineAreaSheet,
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
                    text = stringResource(R.string.offline_sheet_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = RedHatDisplayFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.onCanvas,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.offline_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = colors.onCanvasMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.cardHigh,
                modifier = Modifier.testTag("offline_sheet_close_button"),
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

        // Center & Radius Card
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.offline_center_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onCanvasMuted,
                    )
                    Text(
                        text = centerCoords,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = RedHatMonoFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onCanvas,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = stringResource(R.string.offline_radius_label),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.onCanvasMuted,
                )

                ConnectedSegmentGroup(
                    items = OFFLINE_RADIUS_OPTIONS,
                    selectedItem = state.offlineRadiusKm,
                    labelProvider = { "$it km" },
                    onSelect = { if (!isDownloading) onSelectRadiusKm(it) },
                    containerColor = colors.cardLow,
                    testTagPrefix = "offline_radius",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.offline_planned_tiles_fmt,
                            plannedTiles.size,
                            zoomLabel,
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = RedHatMonoFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onCanvasMuted,
                    )
                    Text(
                        text = stringResource(R.string.offline_cap_note, OsmTileManager.MAX_OFFLINE_TILES),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = colors.onCanvasMuted,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Cached Tiles Summary Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardHigh,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.offline_cache_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onCanvas,
                        )
                        Text(
                            text = stringResource(
                                R.string.offline_cache_stats_fmt,
                                state.cachedTileCount,
                                OsmTileManager.formatCacheSize(state.cachedTileBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = RedHatMonoFamily,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.onCanvasMuted,
                        )
                    }
                }
                Text(
                    text = OsmTileManager.OSM_ATTRIBUTION,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.onCanvasMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Live download progress / status
        when (val dl = state.offlineDownloadState) {
            is OfflineDownloadState.Downloading -> {
                val fraction = if (dl.total > 0) dl.completed.toFloat() / dl.total else 0f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { fraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = colors.accent,
                        trackColor = colors.cardHighest,
                    )
                    Text(
                        text = stringResource(R.string.offline_downloading_fmt, dl.completed, dl.total),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = RedHatMonoFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onCanvasMuted,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            is OfflineDownloadState.Completed -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.success.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.offline_completed_fmt, dl.tileCount),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        ),
                        color = colors.success,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            is OfflineDownloadState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.warning.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = dl.message,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        ),
                        color = colors.warning,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            OfflineDownloadState.Idle -> Unit
        }

        // Primary Download Area pill button
        Surface(
            shape = CircleShape,
            color = if (isDownloading) colors.cardHighest else colors.accent,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = !isDownloading,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onStartDownload,
                )
                .testTag("offline_download_start_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = if (isDownloading) colors.onCanvasMuted else colors.onAccent,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isDownloading) {
                        stringResource(R.string.offline_downloading_button)
                    } else {
                        stringResource(R.string.offline_download_button)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    ),
                    color = if (isDownloading) colors.onCanvasMuted else colors.onAccent,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Secondary Clear Cache pill button
        Surface(
            shape = CircleShape,
            color = colors.cardHigh,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = !isDownloading && state.cachedTileCount > 0,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onClearCache,
                )
                .testTag("offline_clear_cache_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = if (!isDownloading && state.cachedTileCount > 0) colors.onCanvas else colors.onCanvasMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.offline_clear_cache_button),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    ),
                    color = if (!isDownloading && state.cachedTileCount > 0) colors.onCanvas else colors.onCanvasMuted,
                )
            }
        }
    }
}
