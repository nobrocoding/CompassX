package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstrumentTab
import com.example.ui.theme.AzimuthTheme

// Liquid-smooth Material 3 Expressive motion constants
val ExpressiveSpatialSpring = spring<Float>(
    stiffness = 280f,
    dampingRatio = 0.84f,
)

val ExpressiveDpSpring = spring<androidx.compose.ui.unit.Dp>(
    stiffness = 290f,
    dampingRatio = 0.82f,
)

val ExpressiveColorSpring = spring<Color>(
    stiffness = 300f,
    dampingRatio = Spring.DampingRatioNoBouncy,
)

val SheetEnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
val SheetAnimationSpec = tween<Float>(durationMillis = 360, easing = SheetEnterEasing)

@Composable
fun HeaderActionButtons(
    onOpenThemeStudio: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left button: Sliders (Theme Studio)
        Surface(
            shape = CircleShape,
            color = colors.cardHigh,
            border = if (colors.highContrast) BorderStroke(1.dp, colors.outlineSubtle) else null,
            modifier = Modifier.testTag("theme_studio_button"),
        ) {
            IconButton(
                onClick = onOpenThemeStudio,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = colors.onCanvas,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_theme_studio),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        // Right button: Settings gear (Calibration & Haptics)
        Surface(
            shape = CircleShape,
            color = colors.cardHigh,
            border = if (colors.highContrast) BorderStroke(1.dp, colors.outlineSubtle) else null,
            modifier = Modifier.testTag("calibration_button"),
        ) {
            IconButton(
                onClick = onOpenCalibration,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = colors.onCanvas,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_calibration_haptics),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

/**
 * Connected button group that morphs the active segment to a full pill (999dp)
 * and inactive segments to squircles (12dp) on selection.
 */
@Composable
fun <T> ConnectedSegmentGroup(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AzimuthTheme.colors.cardLow,
    testTagPrefix: String = "segment",
) {
    val colors = AzimuthTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            val cornerRadius by animateDpAsState(
                targetValue = if (selected) 24.dp else 12.dp,
                animationSpec = ExpressiveDpSpring,
                label = "segment_corner",
            )
            val bgColor by animateColorAsState(
                targetValue = if (selected) colors.accent else containerColor,
                animationSpec = ExpressiveColorSpring,
                label = "segment_bg",
            )
            val fgColor by animateColorAsState(
                targetValue = if (selected) colors.onAccent else colors.onCanvas,
                animationSpec = ExpressiveColorSpring,
                label = "segment_fg",
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) Color.Transparent else colors.outlineSubtle.copy(alpha = 0.55f),
                animationSpec = ExpressiveColorSpring,
                label = "segment_border",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(bgColor)
                    .border(
                        width = if (selected && !colors.highContrast) 0.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(cornerRadius),
                    )
                    .clickable(
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = { onSelect(item) },
                    )
                    .testTag("${testTagPrefix}_${labelProvider(item).lowercase().replace(' ', '_')}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelProvider(item),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Floating Instrument Pill Navigation with 2 classic tabs: Compass | Level.
 * Respects system navigation bar insets for gesture pill & 3-button nav safety.
 */
@Composable
fun BottomInstrumentPillNav(
    activeTab: InstrumentTab,
    onSelectTab: (InstrumentTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 16.dp, top = 8.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = colors.cardHighest,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = if (colors.highContrast) 1f else 0.7f)),
            shadowElevation = if (colors.isDark) 0.dp else 6.dp,
            modifier = Modifier.testTag("bottom_pill_nav"),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InstrumentNavPill(
                    label = stringResource(R.string.nav_compass),
                    icon = Icons.Outlined.Explore,
                    selected = activeTab == InstrumentTab.COMPASS,
                    onClick = { onSelectTab(InstrumentTab.COMPASS) },
                    modifier = Modifier.testTag("tab_compass"),
                )
                InstrumentNavPill(
                    label = stringResource(R.string.nav_level),
                    icon = Icons.Rounded.GraphicEq,
                    selected = activeTab == InstrumentTab.LEVEL,
                    onClick = { onSelectTab(InstrumentTab.LEVEL) },
                    modifier = Modifier.testTag("tab_level"),
                )
            }
        }
    }
}

@Composable
private fun InstrumentNavPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        animationSpec = ExpressiveColorSpring,
        label = "nav_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.onCanvasMuted,
        animationSpec = ExpressiveColorSpring,
        label = "nav_content",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else colors.accent.copy(alpha = 0.45f),
        animationSpec = ExpressiveColorSpring,
        label = "nav_border",
    )

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
