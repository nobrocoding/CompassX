package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.drawGlowingLine
import com.example.ui.components.drawGlowingRing
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstrumentUiState
import com.example.data.LevelMode
import com.example.ui.components.ExpressiveColorSpring
import com.example.ui.components.ExpressiveDpSpring
import com.example.ui.components.HeaderActionButtons
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatDisplayFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LevelScreen(
    state: InstrumentUiState,
    onSelectLevelMode: (LevelMode) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenCalibration: () -> Unit,
    onZeroCalibrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val activeMode = state.effectiveLevelMode

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))

        // Top Bar: hides 2D/1D toggle cleanly when Adaptive Auto Level is enabled
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (state.autoLevelMode) Arrangement.End else Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = !state.autoLevelMode,
                enter = fadeIn(tween(220)) + expandHorizontally(),
                exit = fadeOut(tween(180)) + shrinkHorizontally(),
                modifier = if (!state.autoLevelMode) Modifier.weight(1f) else Modifier,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.cardLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = colors.outlineSubtle.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        LevelModeSegment(
                            label = stringResource(R.string.level_mode_2d),
                            icon = Icons.Rounded.Adjust,
                            selected = state.levelMode == LevelMode.BULLSEYE_2D,
                            onClick = { onSelectLevelMode(LevelMode.BULLSEYE_2D) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("level_mode_2d"),
                        )
                        LevelModeSegment(
                            label = stringResource(R.string.level_mode_1d),
                            icon = Icons.Rounded.OpenWith,
                            selected = state.levelMode == LevelMode.EDGE_1D,
                            onClick = { onSelectLevelMode(LevelMode.EDGE_1D) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("level_mode_1d"),
                        )
                    }
                }
            }

            HeaderActionButtons(
                onOpenThemeStudio = onOpenThemeStudio,
                onOpenCalibration = onOpenCalibration,
            )
        }

        Spacer(Modifier.weight(0.65f))

        // Liquid-smooth transition between 2D Bullseye and 1D Edge Horizon
        AnimatedContent(
            targetState = activeMode,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(stiffness = 280f, dampingRatio = 0.84f),
                )) togetherWith (fadeOut(tween(180)) + scaleOut(
                    targetScale = 0.95f,
                    animationSpec = spring(stiffness = 300f, dampingRatio = 0.88f),
                ))
            },
            label = "level_mode_transition",
            modifier = Modifier.weight(5.0f, fill = false),
        ) { mode ->
            when (mode) {
                LevelMode.BULLSEYE_2D -> BullseyeLevelContent(
                    roll = state.calibratedRoll,
                    pitch = state.calibratedPitch,
                    isLevelExact = state.isLevelExact2D,
                    adaptiveLayout = state.autoLevelMode,
                )

                LevelMode.EDGE_1D -> EdgeInclinometerContent(
                    tiltDegrees = state.calibratedEdgeTilt,
                    isLevelExact = state.isLevelExact1D,
                    adaptiveLayout = state.autoLevelMode,
                )
            }
        }

        Spacer(Modifier.weight(0.55f))

        // Zero / Calibrate pill button
        Surface(
            shape = CircleShape,
            color = if (state.hasZeroOffset) colors.accentSoft else colors.cardHigh,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.hasZeroOffset) colors.accent.copy(alpha = 0.6f) else colors.outlineSubtle.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .height(48.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onZeroCalibrate,
                )
                .testTag("zero_calibrate_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    tint = if (state.hasZeroOffset) colors.accent else colors.onCanvas,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (state.hasZeroOffset) {
                        stringResource(R.string.action_reset_zero)
                    } else {
                        stringResource(R.string.action_zero_calibrate)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (state.hasZeroOffset) colors.accent else colors.onCanvas,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun LevelModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = ExpressiveDpSpring,
        label = "level_seg_radius",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        animationSpec = ExpressiveColorSpring,
        label = "level_seg_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.onCanvasMuted,
        animationSpec = ExpressiveColorSpring,
        label = "level_seg_fg",
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Reworked 2D Bullseye with fine concentric rings, crosshair lines, and a glowing hollow ring bubble
 * inspired by the screen recording. Works smoothly across flat & transversal tilt angles (±45°).
 */
@Composable
private fun BullseyeLevelContent(
    roll: Float,
    pitch: Float,
    isLevelExact: Boolean,
    adaptiveLayout: Boolean,
) {
    val colors = AzimuthTheme.colors
    val bullseyeCd = stringResource(R.string.cd_bullseye_level)

    val animatedRoll by animateFloatAsState(
        targetValue = roll.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = 240f, dampingRatio = 0.84f),
        label = "bullseye_roll",
    )
    val animatedPitch by animateFloatAsState(
        targetValue = pitch.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = 240f, dampingRatio = 0.84f),
        label = "bullseye_pitch",
    )
    val ringColor by animateColorAsState(
        targetValue = if (isLevelExact) colors.success else colors.accent,
        animationSpec = tween(durationMillis = 220),
        label = "bullseye_color",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Adaptive mode shows Vertical readout right above the bullseye (matching screen recording)
        if (adaptiveLayout) {
            AxisHeroReadout(
                degrees = pitch,
                label = stringResource(R.string.label_vertical),
                isExact = abs(pitch) < 0.8f,
            )
            Spacer(Modifier.height(18.dp))
        }

        // Precision multi-ring bullseye canvas with true optical glow on rim & hollow bubble ring
        Canvas(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(0.86f)
                .widthIn(max = 316.dp)
                .aspectRatio(1f)
                .padding(10.dp)
                .semantics { contentDescription = bullseyeCd }
                .testTag("bullseye_level_canvas"),
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val rOuter = size.minDimension / 2f - 8.dp.toPx()
            val ringCount = 9

            // Subtle ambient optical glow around the outer bullseye circle
            drawGlowingRing(
                color = ringColor,
                center = center,
                radius = rOuter,
                coreWidthPx = 1.4.dp.toPx(),
                glowWidthPx = 10.dp.toPx(),
                glowBlurPx = 16.dp.toPx(),
                glowAlpha = if (isLevelExact) 0.48f else if (colors.isDark) 0.24f else 0.14f,
            )

            // Subtle recessed housing fill
            drawCircle(
                color = colors.cardLow.copy(alpha = if (colors.isDark) 0.56f else 0.76f),
                radius = rOuter,
                center = center,
            )

            // Fine concentric guide rings
            for (i in 1..ringCount) {
                val r = rOuter * (i.toFloat() / ringCount)
                val alpha = when {
                    i == ringCount -> 0.55f
                    i == 3 -> 0.42f
                    else -> 0.16f
                }
                drawCircle(
                    color = colors.outlineSubtle.copy(alpha = alpha),
                    radius = r,
                    center = center,
                    style = Stroke(width = if (i == ringCount) 1.5.dp.toPx() else 0.9.dp.toPx()),
                )
            }

            // Subtle crosshair guide axes
            val crossColor = colors.outlineSubtle.copy(alpha = 0.25f)
            drawLine(crossColor, Offset(center.x - rOuter, center.y), Offset(center.x + rOuter, center.y), 1.dp.toPx())
            drawLine(crossColor, Offset(center.x, center.y - rOuter), Offset(center.x, center.y + rOuter), 1.dp.toPx())

            // Center reference target circle
            val bubbleRadius = 24.dp.toPx()
            drawCircle(
                color = colors.cardHighest.copy(alpha = if (isLevelExact) 0.25f else 0.5f),
                radius = bubbleRadius + 2.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = if (isLevelExact) ringColor.copy(alpha = 0.45f) else colors.outlineSubtle.copy(alpha = 0.38f),
                radius = bubbleRadius + 2.dp.toPx(),
                center = center,
                style = Stroke(width = 1.25.dp.toPx()),
            )

            // Bubble offset mapped smoothly up to ±45° (full transversal usability!)
            val maxTravel = rOuter - bubbleRadius - 6.dp.toPx()
            val dx = (animatedRoll / 38f) * maxTravel
            val dy = (animatedPitch / 38f) * maxTravel
            val dist = hypot(dx, dy)
            val scale = if (dist > maxTravel && dist > 0f) maxTravel / dist else 1f
            val bubblePos = Offset(center.x + dx * scale, center.y + dy * scale)

            // True Gaussian-blurred luminous hollow bubble ring
            drawGlowingRing(
                color = ringColor,
                center = bubblePos,
                radius = bubbleRadius,
                coreWidthPx = 3.8.dp.toPx(),
                glowWidthPx = 11.dp.toPx(),
                glowBlurPx = 14.dp.toPx(),
                glowAlpha = if (colors.isDark) 0.68f else 0.46f,
                drawHighlight = true,
            )
        }

        if (adaptiveLayout) {
            Spacer(Modifier.height(18.dp))
            AxisHeroReadout(
                degrees = roll,
                label = stringResource(R.string.label_horizontal),
                isExact = abs(roll) < 0.8f,
            )
        } else {
            Spacer(Modifier.height(26.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AxisReadoutCard(
                    label = stringResource(R.string.label_roll),
                    degrees = roll,
                    isExact = abs(roll) < 0.8f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("roll_readout_card"),
                )
                AxisReadoutCard(
                    label = stringResource(R.string.label_pitch),
                    degrees = pitch,
                    isExact = abs(pitch) < 0.8f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pitch_readout_card"),
                )
            }
        }
    }
}

@Composable
private fun AxisHeroReadout(
    degrees: Float,
    label: String,
    isExact: Boolean,
) {
    val colors = AzimuthTheme.colors
    val rounded = degrees.roundToInt()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${rounded}°",
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = RedHatDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                fontFeatureSettings = "tnum",
            ),
            color = if (isExact) colors.success else colors.onCanvas,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.onCanvasMuted,
        )
    }
}

@Composable
private fun AxisReadoutCard(
    label: String,
    degrees: Float,
    isExact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val sign = if (degrees >= 0.05f) "+" else if (degrees <= -0.05f) "−" else ""
    val formatted = String.format(Locale.US, "%s%.1f°", sign, abs(degrees))

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.cardLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isExact) colors.success.copy(alpha = 0.45f) else colors.outlineSubtle.copy(alpha = 0.35f),
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.onCanvasMuted,
            )
            Text(
                text = formatted,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = RedHatDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isExact) colors.success else colors.onCanvas,
                maxLines = 1,
            )
        }
    }
}

/**
 * Reworked 1D Edge Horizon inclinometer inspired by the screen recording:
 * soft tinted upper half-circle fill, glowing horizon bar, green lock at 0°,
 * and rock-solid gimbal-lock-free angle physics across all 4 edges.
 */
@Composable
private fun EdgeInclinometerContent(
    tiltDegrees: Float,
    isLevelExact: Boolean,
    adaptiveLayout: Boolean,
) {
    val colors = AzimuthTheme.colors
    val edgeCd = stringResource(R.string.cd_edge_level)

    val animatedTilt by animateFloatAsState(
        targetValue = tiltDegrees.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = 240f, dampingRatio = 0.85f),
        label = "edge_tilt",
    )
    val accentColor by animateColorAsState(
        targetValue = if (isLevelExact) colors.success else colors.accent,
        animationSpec = tween(durationMillis = 220),
        label = "edge_accent_color",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(0.84f)
                .widthIn(max = 308.dp)
                .aspectRatio(1f)
                .semantics { contentDescription = edgeCd }
                .testTag("edge_inclinometer_canvas"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 8.dp.toPx()

                // Ambient luminous rim glow around the housing circle
                drawGlowingRing(
                    color = accentColor,
                    center = center,
                    radius = radius,
                    coreWidthPx = 1.5.dp.toPx(),
                    glowWidthPx = 10.dp.toPx(),
                    glowBlurPx = 16.dp.toPx(),
                    glowAlpha = if (isLevelExact) 0.50f else if (colors.isDark) 0.28f else 0.16f,
                )

                // Base housing circle
                drawCircle(
                    color = colors.cardLow.copy(alpha = if (colors.isDark) 0.58f else 0.78f),
                    radius = radius,
                    center = center,
                )

                // Soft gradient tinted upper half-circle fill clipped cleanly inside the circular housing
                val circlePath = Path().apply {
                    addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
                }
                clipPath(circlePath) {
                    rotate(degrees = animatedTilt, pivot = center) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = if (colors.isDark) 0.08f else 0.06f),
                                    accentColor.copy(alpha = if (colors.isDark) 0.28f else 0.22f),
                                ),
                                startY = center.y - radius,
                                endY = center.y,
                            ),
                            topLeft = Offset(center.x - radius * 1.5f, center.y - radius * 1.5f),
                            size = androidx.compose.ui.geometry.Size(radius * 3f, radius * 1.5f),
                        )
                    }
                }

                // Subtle vertical reference axis ticks inside housing
                val refColor = colors.outlineSubtle.copy(alpha = 0.28f)
                drawLine(refColor, Offset(center.x, center.y - radius + 12.dp.toPx()), Offset(center.x, center.y - 36.dp.toPx()), 1.2.dp.toPx(), StrokeCap.Round)
                drawLine(refColor, Offset(center.x, center.y + 36.dp.toPx()), Offset(center.x, center.y + radius - 12.dp.toPx()), 1.2.dp.toPx(), StrokeCap.Round)

                // Crisp outer bezel ring
                drawCircle(
                    color = colors.outlineSubtle.copy(alpha = 0.50f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx()),
                )

                // True Gaussian-blurred glowing rotating horizon line
                rotate(degrees = animatedTilt, pivot = center) {
                    val halfBar = radius - 2.dp.toPx()
                    drawGlowingLine(
                        color = accentColor,
                        start = Offset(center.x - halfBar, center.y),
                        end = Offset(center.x + halfBar, center.y),
                        coreWidthPx = 3.5.dp.toPx(),
                        glowWidthPx = 11.dp.toPx(),
                        glowBlurPx = 14.dp.toPx(),
                        glowAlpha = if (colors.isDark) 0.72f else 0.48f,
                    )
                }

                // Edge horizon degree ticks at 0°, ±15°, ±30°, ±45°
                val tickAngles = listOf(-45f, -30f, -15f, 0f, 15f, 30f, 45f)
                for (side in listOf(0f, 180f)) {
                    tickAngles.forEach { a ->
                        val rad = Math.toRadians((side + a).toDouble())
                        val tickLen = if (a == 0f) 10.dp.toPx() else 5.dp.toPx()
                        val start = Offset(
                            center.x + (cos(rad) * (radius - 2.dp.toPx())).toFloat(),
                            center.y + (sin(rad) * (radius - 2.dp.toPx())).toFloat(),
                        )
                        val end = Offset(
                            center.x + (cos(rad) * (radius - 2.dp.toPx() - tickLen)).toFloat(),
                            center.y + (sin(rad) * (radius - 2.dp.toPx() - tickLen)).toFloat(),
                        )
                        drawLine(
                            color = if (a == 0f) colors.onCanvas.copy(alpha = 0.45f) else colors.ringMinorTick.copy(alpha = 0.35f),
                            start = start,
                            end = end,
                            strokeWidth = if (a == 0f) 1.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Centered bold degree readout inside the circle (matches screen recording)
            if (adaptiveLayout) {
                val signedInt = tiltDegrees.roundToInt()
                Text(
                    text = "${signedInt}°",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = RedHatDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isLevelExact) colors.success else colors.onCanvas,
                    modifier = Modifier
                        .graphicsLayer { rotationZ = animatedTilt * 0.25f }
                        .testTag("edge_tilt_readout"),
                )
            }
        }

        if (!adaptiveLayout) {
            Spacer(Modifier.height(26.dp))
            Text(
                text = String.format(Locale.US, "%.1f°", abs(tiltDegrees)),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = RedHatDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp,
                    letterSpacing = (-1.5).sp,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isLevelExact) colors.success else colors.onCanvas,
                maxLines = 1,
                modifier = Modifier.testTag("edge_tilt_readout"),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isLevelExact) {
                    stringResource(R.string.level_status_exact)
                } else {
                    stringResource(R.string.label_edge_horizon)
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = if (isLevelExact) colors.success else colors.onCanvasMuted,
            )
        }
    }
}
