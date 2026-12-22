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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstrumentUiState
import com.example.data.MapExportFormat
import com.example.map.OsmTileManager
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatDisplayFamily

@Composable
fun MapExportSheet(
    state: InstrumentUiState,
    onDismiss: () -> Unit,
    onExport: (MapExportFormat) -> Unit,
) {
    val colors = AzimuthTheme.colors

    ExpressiveBottomSheet(
        visible = state.showExportSheet,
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
                    text = stringResource(R.string.export_sheet_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = RedHatDisplayFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.onCanvas,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.export_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = colors.onCanvasMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.cardHigh,
                modifier = Modifier.testTag("export_sheet_close_button"),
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

        if (state.exportInProgress) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = colors.accent,
                trackColor = colors.cardHighest,
            )
            Spacer(Modifier.height(12.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExportOptionCard(
                title = stringResource(R.string.export_png_title),
                subtitle = stringResource(R.string.export_png_subtitle),
                icon = Icons.Outlined.Image,
                enabled = !state.exportInProgress,
                onClick = { onExport(MapExportFormat.PNG) },
                modifier = Modifier.testTag("export_option_png"),
            )
            ExportOptionCard(
                title = stringResource(R.string.export_pdf_title),
                subtitle = stringResource(R.string.export_pdf_subtitle),
                icon = Icons.Outlined.Description,
                enabled = !state.exportInProgress,
                onClick = { onExport(MapExportFormat.PDF) },
                modifier = Modifier.testTag("export_option_pdf"),
            )
            ExportOptionCard(
                title = stringResource(R.string.export_geojson_title),
                subtitle = stringResource(R.string.export_geojson_subtitle),
                icon = Icons.Outlined.Route,
                enabled = !state.exportInProgress,
                onClick = { onExport(MapExportFormat.GEOJSON) },
                modifier = Modifier.testTag("export_option_geojson"),
            )
        }

        Spacer(Modifier.height(16.dp))

        // Attribution notice
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.cardHigh.copy(alpha = 0.7f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = colors.onCanvasMuted,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.export_attribution_note, OsmTileManager.OSM_ATTRIBUTION),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.onCanvasMuted,
            )
        }

        Spacer(Modifier.height(16.dp))

        // Cancel / Close pill
        Surface(
            shape = CircleShape,
            color = colors.cardHigh,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onDismiss,
                )
                .testTag("export_sheet_done_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (state.exportInProgress) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.action_done),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        ),
                        color = colors.onCanvas,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardHigh,
        border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    ),
                    color = if (enabled) colors.onCanvas else colors.onCanvasMuted,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.onCanvasMuted,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.onCanvasMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
