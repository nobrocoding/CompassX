package com.example.ui.sheets

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstrumentUiState
import com.example.map.OsmTileManager
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.components.ExpressiveColorSpring
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.InstrumentPalette
import com.example.ui.theme.RedHatDisplayFamily
import com.example.ui.theme.RedHatMonoFamily
import com.example.ui.theme.SurfaceMode

@Composable
fun ThemeStudioSheet(
    state: InstrumentUiState,
    onDismiss: () -> Unit,
    onSelectSurfaceMode: (SurfaceMode) -> Unit,
    onSelectPalette: (InstrumentPalette) -> Unit,
    onToggleDynamicColor: () -> Unit,
    onToggleMapMode: (Boolean) -> Unit,
    onOpenOfflineArea: () -> Unit,
) {
    val colors = AzimuthTheme.colors

    ExpressiveBottomSheet(
        visible = state.showThemeStudio,
        onDismiss = onDismiss,
    ) {
        Spacer(Modifier.height(14.dp))

        // Header row matching Screenshot 5
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.theme_studio_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = RedHatDisplayFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.onCanvas,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.theme_studio_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = colors.onCanvasMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.cardHigh,
                modifier = Modifier.testTag("theme_studio_close_button"),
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

        Spacer(Modifier.height(20.dp))

        // Surface Mode Connected Group (System / Light / Dark / AMOLED)
        Text(
            text = stringResource(R.string.surface_mode_label),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onCanvasMuted,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ConnectedSegmentGroup(
            items = SurfaceMode.entries,
            selectedItem = state.surfaceMode,
            labelProvider = { it.label },
            onSelect = onSelectSurfaceMode,
            containerColor = colors.cardHigh,
            testTagPrefix = "surface_mode",
        )

        Spacer(Modifier.height(18.dp))

        // 6 Built-in Palettes Card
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
                Text(
                    text = stringResource(R.string.palettes_label),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onCanvasMuted,
                )

                val paletteRows = InstrumentPalette.entries.chunked(2)
                paletteRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { palette ->
                            PaletteSwatchCard(
                                palette = palette,
                                selected = !state.useDynamicColor && state.palette == palette,
                                onClick = { onSelectPalette(palette) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("palette_${palette.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Use System Dynamic Color Pill Button
        Surface(
            shape = CircleShape,
            color = if (state.useDynamicColor) colors.accentSoft else colors.accent,
            border = if (state.useDynamicColor) BorderStroke(1.5.dp, colors.accent) else null,
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(50.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onToggleDynamicColor,
                )
                .testTag("dynamic_color_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 18.dp),
            ) {
                Icon(
                    imageVector = if (state.useDynamicColor) Icons.Rounded.Check else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (state.useDynamicColor) colors.accent else colors.onAccent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.useDynamicColor) {
                        stringResource(R.string.using_dynamic_color)
                    } else {
                        stringResource(R.string.use_dynamic_color)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    ),
                    color = if (state.useDynamicColor) colors.accent else colors.onAccent,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Map & Offline Area Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardHigh,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.mapModeEnabled) colors.accent.copy(alpha = 0.45f) else colors.outlineSubtle.copy(alpha = 0.35f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Switch,
                            onClick = { onToggleMapMode(!state.mapModeEnabled) },
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("theme_studio_map_mode_toggle"),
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

                HorizontalDivider(
                    color = colors.outlineSubtle.copy(alpha = 0.3f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = onOpenOfflineArea,
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("theme_studio_offline_area_button"),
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
                            imageVector = Icons.Rounded.CloudDownload,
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
                            text = stringResource(R.string.offline_area_row_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            ),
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
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                            ),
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
    }
}

@Composable
private fun PaletteSwatchCard(
    palette: InstrumentPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.outlineSubtle.copy(alpha = 0.3f),
        animationSpec = ExpressiveColorSpring,
        label = "swatch_border",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.cardLow,
        animationSpec = ExpressiveColorSpring,
        label = "swatch_bg",
    )

    Row(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Dual-tone circular swatch preview
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(palette.swatchPrimary)
                .border(2.dp, palette.swatchSurface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                val checkTint = if (palette == InstrumentPalette.MONOCHROME || palette == InstrumentPalette.BOTANICAL || palette == InstrumentPalette.COBALT) {
                    Color(0xFF111113)
                } else {
                    Color.White
                }
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Text(
            text = palette.label.replace("OnePlus ", ""),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp,
            ),
            color = colors.onCanvas,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
