package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.normalizeAngle
import com.example.data.shortestAngleDelta
import com.example.ui.theme.AzimuthTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Precision 72-tick circular compass dial with:
 * - Outer shortest-arc glowing accent line connecting current heading to North (0°)
 * - Radial heading-proximity glow on ticks near 12 o'clock
 * - Smooth wrap-around rotation so 359° -> 0° never spins backwards
 * - Integrated 2D concentric bullseye spirit level well in the center
 */
@Composable
fun CompassDial(
    headingDegrees: Float,
    lockedBearing: Float?,
    rollDegrees: Float,
    pitchDegrees: Float,
    isLevelExact: Boolean,
    onTapDial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val context = LocalContext.current
    val dialCd = stringResource(R.string.cd_compass_dial)

    // Unwrapped continuous angle to avoid spinning 359° -> 0° backwards
    var continuousHeading by remember { mutableFloatStateOf(headingDegrees) }
    LaunchedEffect(headingDegrees) {
        val delta = shortestAngleDelta(continuousHeading, headingDegrees)
        continuousHeading += delta
    }

    val animatedHeading by animateFloatAsState(
        targetValue = continuousHeading,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.86f),
        label = "compass_heading_rotation",
    )
    val animatedRoll by animateFloatAsState(
        targetValue = rollDegrees.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = 250f, dampingRatio = 0.84f),
        label = "compass_bubble_roll",
    )
    val animatedPitch by animateFloatAsState(
        targetValue = pitchDegrees.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = 250f, dampingRatio = 0.84f),
        label = "compass_bubble_pitch",
    )
    val bubbleColor by animateColorAsState(
        targetValue = if (isLevelExact) colors.success else colors.accent,
        animationSpec = tween(durationMillis = 220),
        label = "compass_bubble_color",
    )

    val displayTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.red_hat_display) }.getOrNull()
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapDial,
            )
            .semantics { contentDescription = dialCd }
            .testTag("compass_dial"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcRadius = size.minDimension / 2f - 4.dp.toPx()
            val outerRadius = arcRadius - 6.dp.toPx()
            val innerRingRadius = outerRadius * 0.77f
            val levelOuterRadius = outerRadius * 0.30f

            // Subtle ambient rim glow around the entire compass circle
            drawGlowingRing(
                color = colors.accent,
                center = center,
                radius = outerRadius,
                coreWidthPx = 1.25.dp.toPx(),
                glowWidthPx = 10.dp.toPx(),
                glowBlurPx = 18.dp.toPx(),
                glowAlpha = if (colors.isDark) 0.28f else 0.16f,
            )

            // Subtle ambient radial bloom near the top lubber stick
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.13f),
                        Color.Transparent,
                    ),
                    center = Offset(center.x, center.y - outerRadius + 16.dp.toPx()),
                    radius = outerRadius * 0.72f,
                ),
                radius = outerRadius,
                center = center,
            )

            // Outer bezel fill & crisp border
            drawCircle(
                color = colors.cardLow.copy(alpha = if (colors.isDark) 0.56f else 0.72f),
                radius = outerRadius,
                center = center,
            )
            drawCircle(
                color = colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.95f else 0.50f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.25.dp.toPx()),
            )

            // Outer shortest-arc glowing line connecting top lubber (12 o'clock) to North (0°)
            val normHeading = normalizeAngle(animatedHeading)
            val sweepToNorth = if (normHeading <= 180f) -normHeading else 360f - normHeading
            if (abs(sweepToNorth) > 0.6f) {
                val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                drawGlowingArc(
                    color = colors.accent,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    startAngle = -90f,
                    sweepAngle = sweepToNorth,
                    coreWidthPx = 3.2.dp.toPx(),
                    glowWidthPx = 10.dp.toPx(),
                    glowBlurPx = 14.dp.toPx(),
                    glowAlpha = if (colors.isDark) 0.62f else 0.42f,
                )
            }

            // Inner cardinal guide circle
            drawCircle(
                color = colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.65f else 0.28f),
                radius = innerRingRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Rotate the 72-tick ring & cardinal letters by -heading
            val dialRotation = -animatedHeading
            rotate(degrees = dialRotation, pivot = center) {
                // 72 precision ticks (every 5°) with true glowing heading-proximity accent near 12 o'clock
                for (i in 0 until 72) {
                    val deg = i * 5f
                    val isCardinal = i % 18 == 0
                    val isMajor = i % 6 == 0

                    val distFromTop = abs(shortestAngleDelta(deg, normHeading))
                    val glowFactor = ((32f - distFromTop) / 32f).coerceIn(0f, 1f)

                    val tickLength = when {
                        isCardinal -> 18.dp.toPx()
                        isMajor -> 11.dp.toPx()
                        else -> 6.dp.toPx()
                    } + (glowFactor * 3.dp.toPx())
                    val tickWidth = when {
                        isCardinal -> 3.dp.toPx()
                        isMajor -> 2.dp.toPx()
                        else -> 1.15.dp.toPx()
                    } + (glowFactor * 0.5.dp.toPx())

                    val baseColor = when {
                        deg == 0f -> colors.accent
                        isCardinal -> colors.onCanvas
                        isMajor -> colors.ringMajorTick.copy(alpha = 0.72f)
                        else -> colors.ringMinorTick
                    }
                    val tickColor = if (deg == 0f) {
                        colors.accent
                    } else {
                        lerp(baseColor, colors.accent, glowFactor * 0.95f)
                    }

                    val rad = Math.toRadians((deg - 90f).toDouble())
                    val startR = outerRadius - 6.dp.toPx()
                    val endR = startR - tickLength
                    val start = Offset(
                        x = center.x + (cos(rad) * startR).toFloat(),
                        y = center.y + (sin(rad) * startR).toFloat(),
                    )
                    val end = Offset(
                        x = center.x + (cos(rad) * endR).toFloat(),
                        y = center.y + (sin(rad) * endR).toFloat(),
                    )

                    if (glowFactor > 0.3f) {
                        drawGlowingLine(
                            color = colors.accent,
                            start = start,
                            end = end,
                            coreWidthPx = tickWidth,
                            glowWidthPx = tickWidth + 4.dp.toPx(),
                            glowBlurPx = 6.dp.toPx(),
                            glowAlpha = glowFactor * if (colors.isDark) 0.50f else 0.32f,
                        )
                    } else {
                        drawLine(
                            color = tickColor,
                            start = start,
                            end = end,
                            strokeWidth = tickWidth,
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Crisp small glowing accent North pointer triangle right outside 0° tick
                val triTipR = outerRadius - 2.dp.toPx()
                val triBaseR = outerRadius - 10.dp.toPx()
                val triPath = Path().apply {
                    moveTo(center.x, center.y - triTipR)
                    lineTo(center.x - 4.5.dp.toPx(), center.y - triBaseR)
                    lineTo(center.x + 4.5.dp.toPx(), center.y - triBaseR)
                    close()
                }
                drawGlowingDot(
                    color = colors.accent,
                    center = Offset(center.x, center.y - (triTipR + triBaseR) / 2f),
                    radius = 2.dp.toPx(),
                    glowBlurPx = 8.dp.toPx(),
                    glowAlpha = if (colors.isDark) 0.55f else 0.35f,
                    strokeHighlight = false,
                )
                drawPath(path = triPath, color = colors.accent)

                // Cardinal labels (N, E, S, W) kept upright relative to screen
                val labelRadius = outerRadius - 43.dp.toPx()
                val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 15.5.dp.toPx()
                    isFakeBoldText = true
                    typeface = displayTypeface
                }
                val cardinals = listOf(
                    Triple("N", 0f, colors.accent),
                    Triple("E", 90f, colors.onCanvas),
                    Triple("S", 180f, colors.onCanvas),
                    Triple("W", 270f, colors.onCanvas),
                )
                cardinals.forEach { (label, deg, tint) ->
                    val rad = Math.toRadians((deg - 90f).toDouble())
                    val lx = center.x + (cos(rad) * labelRadius).toFloat()
                    val ly = center.y + (sin(rad) * labelRadius).toFloat()
                    textPaint.color = tint.toArgb()
                    val baselineOffset = (textPaint.descent() + textPaint.ascent()) / 2f
                    rotate(degrees = -dialRotation, pivot = Offset(lx, ly)) {
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            lx,
                            ly - baselineOffset,
                            textPaint,
                        )
                    }
                }

                // Locked target bearing dot on bezel ring
                if (lockedBearing != null) {
                    val bRad = Math.toRadians((lockedBearing - 90f).toDouble())
                    val markerR = outerRadius - 12.dp.toPx()
                    val mx = center.x + (cos(bRad) * markerR).toFloat()
                    val my = center.y + (sin(bRad) * markerR).toFloat()
                    drawGlowingDot(
                        color = colors.warning,
                        center = Offset(mx, my),
                        radius = 5.4.dp.toPx(),
                        glowBlurPx = 10.dp.toPx(),
                        glowAlpha = 0.65f,
                        strokeHighlight = true,
                    )
                }
            }

            // Fixed top heading lubber stick with true optical glow
            drawGlowingLine(
                color = colors.accent,
                start = Offset(center.x, center.y - outerRadius - 6.dp.toPx()),
                end = Offset(center.x, center.y - outerRadius + 19.dp.toPx()),
                coreWidthPx = 3.2.dp.toPx(),
                glowWidthPx = 10.dp.toPx(),
                glowBlurPx = 12.dp.toPx(),
                glowAlpha = if (colors.isDark) 0.72f else 0.50f,
            )

            // Integrated Center 2D Bullseye Spirit Level Well
            drawCircle(
                color = colors.cardHigh.copy(alpha = if (colors.isDark) 0.85f else 0.92f),
                radius = levelOuterRadius,
                center = center,
            )
            drawCircle(
                color = colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.9f else 0.6f),
                radius = levelOuterRadius,
                center = center,
                style = Stroke(width = 1.25.dp.toPx()),
            )
            val levelMidRadius = levelOuterRadius * 0.64f
            drawCircle(
                color = colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.72f else 0.42f),
                radius = levelMidRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            val crossGap = 15.dp.toPx()
            val crossOuter = levelOuterRadius - 4.dp.toPx()
            val crossColor = colors.outlineSubtle.copy(alpha = if (colors.highContrast) 0.65f else 0.35f)
            drawLine(crossColor, Offset(center.x - crossOuter, center.y), Offset(center.x - crossGap, center.y), 1.dp.toPx(), StrokeCap.Round)
            drawLine(crossColor, Offset(center.x + crossGap, center.y), Offset(center.x + crossOuter, center.y), 1.dp.toPx(), StrokeCap.Round)
            drawLine(crossColor, Offset(center.x, center.y - crossOuter), Offset(center.x, center.y - crossGap), 1.dp.toPx(), StrokeCap.Round)
            drawLine(crossColor, Offset(center.x, center.y + crossGap), Offset(center.x, center.y + crossOuter), 1.dp.toPx(), StrokeCap.Round)

            val targetRingRadius = 13.5.dp.toPx()
            drawGlowingRing(
                color = bubbleColor,
                center = center,
                radius = targetRingRadius,
                coreWidthPx = 1.5.dp.toPx(),
                glowWidthPx = 5.dp.toPx(),
                glowBlurPx = 8.dp.toPx(),
                glowAlpha = if (isLevelExact) 0.55f else 0.28f,
            )

            // Floating integrated bubble with true optical glow
            val bubbleRadius = 10.dp.toPx()
            val maxTravel = levelOuterRadius - bubbleRadius - 3.dp.toPx()
            val rawDx = (animatedRoll / 30f) * maxTravel
            val rawDy = (animatedPitch / 30f) * maxTravel
            val dist = hypot(rawDx, rawDy)
            val clampedScale = if (dist > maxTravel && dist > 0f) maxTravel / dist else 1f
            val bubbleCenter = Offset(center.x + rawDx * clampedScale, center.y + rawDy * clampedScale)

            drawGlowingDot(
                color = bubbleColor,
                center = bubbleCenter,
                radius = bubbleRadius,
                glowBlurPx = 14.dp.toPx(),
                glowAlpha = if (colors.isDark) 0.65f else 0.45f,
                strokeHighlight = true,
            )
        }
    }
}
