package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ElevationUnit
import com.example.data.InstrumentUiState
import com.example.data.TrackStatus
import com.example.data.formatDuration
import com.example.data.haversineMeters
import com.example.ui.components.ExpressiveColorSpring
import com.example.ui.components.HeaderActionButtons
import com.example.ui.components.drawGlowingDot
import com.example.ui.components.drawGlowingLine
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatMonoFamily
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Screen 8 — GPS Tracking & Backtrack.
 * Matches the attached dark Vermilion Figma layout:
 * "Backtracking ON" chip + Settings/Sliders | radar breadcrumb canvas | 3 telemetry cards | Start/Pause/Resume/Delete pills.
 */
@Composable
fun TrackScreen(
    state: InstrumentUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors

    val pulseTransition = rememberInfiniteTransition(label = "track_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val (statusLabel, statusDotColor) = when (state.trackStatus) {
        TrackStatus.RECORDING -> stringResource(R.string.track_status_on) to colors.success
        TrackStatus.PAUSED -> stringResource(R.string.track_status_paused) to colors.warning
        TrackStatus.IDLE -> stringResource(R.string.track_status_ready) to colors.onCanvasMuted
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))

        // Top Bar: Backtracking ON status chip (left) | Settings & Sliders (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.cardLow,
                    border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("backtrack_status_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.trackStatus == TrackStatus.RECORDING) {
                                        statusDotColor.copy(alpha = pulseAlpha)
                                    } else {
                                        statusDotColor
                                    },
                                ),
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                            color = colors.onCanvas,
                            maxLines = 1,
                        )
                    }
                }

                if (state.isTrackSimulated && state.trackPoints.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = colors.warning.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = stringResource(R.string.sim_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RedHatMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = colors.warning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            HeaderActionButtons(
                onOpenThemeStudio = onOpenThemeStudio,
                onOpenCalibration = onOpenCalibration,
            )
        }

        Spacer(Modifier.height(14.dp))

        // Path Canvas Card (24dp radius, radar ring + real-time breadcrumb trail)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.cardLow,
            border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.4f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .testTag("track_path_canvas"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val accentColor = colors.accent
                val successColor = colors.success
                val mutedTrail = colors.onCanvasMuted.copy(alpha = 0.55f)
                val ringColor = colors.outlineSubtle.copy(alpha = 0.35f)
                val waypointColor = colors.onCanvas.copy(alpha = 0.85f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val radarRadius = minOf(w, h) * 0.40f

                    // Subtle radar circle matching Figma Screenshot 8
                    drawCircle(
                        color = ringColor,
                        radius = radarRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    val pts = state.trackPoints
                    if (pts.size < 2) {
                        if (pts.size == 1) {
                            drawGlowingDot(
                                color = successColor,
                                center = Offset(cx, cy),
                                radius = 8.dp.toPx(),
                                glowBlurPx = 12.dp.toPx(),
                                glowAlpha = 0.45f,
                                strokeHighlight = false,
                            )
                        }
                        return@Canvas
                    }

                    // Project lat/lon into local meters around midpoint and fit cleanly inside card
                    val midLat = (pts.minOf { it.latitude } + pts.maxOf { it.latitude }) / 2.0
                    val midLon = (pts.minOf { it.longitude } + pts.maxOf { it.longitude }) / 2.0
                    val mPerDegLat = 111_132.0
                    val mPerDegLon = 111_320.0 * cos(Math.toRadians(midLat)).coerceAtLeast(0.15)

                    val localPts = pts.map { pt ->
                        val x = ((pt.longitude - midLon) * mPerDegLon).toFloat()
                        val y = (-(pt.latitude - midLat) * mPerDegLat).toFloat()
                        Offset(x, y)
                    }
                    val maxSpanX = max(localPts.maxOf { it.x } - localPts.minOf { it.x }, 20f)
                    val maxSpanY = max(localPts.maxOf { it.y } - localPts.minOf { it.y }, 20f)
                    val usableW = w * 0.70f
                    val usableH = h * 0.72f
                    val scale = minOf(usableW / maxSpanX, usableH / maxSpanY)

                    val screenPts = localPts.map { Offset(cx + it.x * scale, cy + it.y * scale) }

                    // Split trail: earlier muted portion + active glowing Vermilion backtrack leg
                    val splitIndex = (screenPts.size * 0.38f).roundToInt().coerceIn(0, screenPts.size - 2)

                    if (splitIndex > 0) {
                        val pastPath = Path()
                        for (i in 0..splitIndex) {
                            val p = screenPts[i]
                            if (i == 0) pastPath.moveTo(p.x, p.y) else pastPath.lineTo(p.x, p.y)
                        }
                        drawPath(
                            path = pastPath,
                            color = mutedTrail,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }

                    // Active glowing Vermilion trail
                    val activePath = Path()
                    for (i in splitIndex until screenPts.size) {
                        val p = screenPts[i]
                        if (i == splitIndex) activePath.moveTo(p.x, p.y) else activePath.lineTo(p.x, p.y)
                    }
                    drawPath(
                        path = activePath,
                        color = accentColor.copy(alpha = 0.25f),
                        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = activePath,
                        color = accentColor,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Subtle intermediate waypoint dots
                    val stride = max(1, screenPts.size / 6)
                    for (i in stride until screenPts.size - 1 step stride) {
                        drawCircle(color = waypointColor, radius = 3.2.dp.toPx(), center = screenPts[i])
                    }

                    // Starting point (bright green dot)
                    drawGlowingDot(
                        color = successColor,
                        center = screenPts.first(),
                        radius = 6.5.dp.toPx(),
                        glowBlurPx = 10.dp.toPx(),
                        glowAlpha = 0.42f,
                        strokeHighlight = false,
                    )

                    // Current position + directional arrow head
                    val tip = screenPts.last()
                    val prev = screenPts[screenPts.size - 2]
                    val angle = atan2(tip.y - prev.y, tip.x - prev.x)
                    val arrowLen = 14.dp.toPx()
                    val wing = 0.58f
                    val wing1 = Offset(
                        tip.x - arrowLen * cos(angle - wing),
                        tip.y - arrowLen * sin(angle - wing),
                    )
                    val wing2 = Offset(
                        tip.x - arrowLen * cos(angle + wing),
                        tip.y - arrowLen * sin(angle + wing),
                    )
                    drawGlowingLine(
                        color = accentColor,
                        start = wing1,
                        end = tip,
                        coreWidthPx = 3.dp.toPx(),
                        glowWidthPx = 8.dp.toPx(),
                        glowBlurPx = 8.dp.toPx(),
                        glowAlpha = 0.42f,
                    )
                    drawGlowingLine(
                        color = accentColor,
                        start = wing2,
                        end = tip,
                        coreWidthPx = 3.dp.toPx(),
                        glowWidthPx = 8.dp.toPx(),
                        glowBlurPx = 8.dp.toPx(),
                        glowAlpha = 0.42f,
                    )
                    drawGlowingDot(
                        color = accentColor,
                        center = tip,
                        radius = 6.5.dp.toPx(),
                        glowBlurPx = 12.dp.toPx(),
                        glowAlpha = 0.55f,
                        strokeHighlight = false,
                    )
                }

                // Helpful empty state prompt when no track has started
                if (state.trackPoints.isEmpty()) {
                    Text(
                        text = stringResource(R.string.track_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onCanvasMuted,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp),
                    )
                }

                // Distance-back-to-start pill when a trail exists
                if (state.trackPoints.size >= 2) {
                    val start = state.trackPoints.first()
                    val cur = state.trackPoints.last()
                    val distToStartM = haversineMeters(cur.latitude, cur.longitude, start.latitude, start.longitude)
                    val backLabel = if (distToStartM >= 1000.0) {
                        String.format(Locale.US, "%.2f km to start", distToStartM / 1000.0)
                    } else {
                        "${distToStartM.roundToInt()} m to start"
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceCanvas.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = backLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RedHatMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.onCanvas,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Telemetry Row: Distance (km), Duration, Elevation Gain (+m / +ft)
        val distKm = state.trackDistanceMeters / 1000.0
        val distText = String.format(Locale.US, if (distKm >= 10.0) "%.1f km" else "%.2f km", distKm)
        val durText = formatDuration(state.trackDurationSeconds)
        val elevGainText = if (state.elevationUnit == ElevationUnit.FEET) {
            "+${(state.trackElevationGainMeters * 3.28084).roundToInt()} ft"
        } else {
            "+${state.trackElevationGainMeters.roundToInt()} m"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryMiniCard(
                label = stringResource(R.string.label_distance),
                value = distText,
                valueColor = colors.onCanvas,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_distance_card"),
            )
            TelemetryMiniCard(
                label = stringResource(R.string.label_duration),
                value = durText,
                valueColor = colors.onCanvas,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_duration_card"),
            )
            TelemetryMiniCard(
                label = stringResource(R.string.label_elevation),
                value = elevGainText,
                valueColor = colors.success,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_elevation_card"),
            )
        }

        Spacer(Modifier.height(14.dp))

        // Controls Row: Start, Pause, Resume, Delete pills (matching Figma Screenshot 8)
        val canStart = state.trackStatus == TrackStatus.IDLE
        val canPause = state.trackStatus == TrackStatus.RECORDING
        val canResume = state.trackStatus == TrackStatus.PAUSED
        val canDelete = state.trackPoints.isNotEmpty() || state.trackStatus != TrackStatus.IDLE

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TrackControlPill(
                label = stringResource(R.string.action_start),
                enabled = canStart,
                containerColor = if (canStart) colors.success else colors.cardLow,
                contentColor = if (canStart) Color(0xFF062010) else colors.onCanvasMuted.copy(alpha = 0.45f),
                borderColor = Color.Transparent,
                onClick = onStart,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_start_button"),
            )
            TrackControlPill(
                label = stringResource(R.string.action_pause),
                enabled = canPause,
                containerColor = if (canPause) colors.cardHigh else colors.cardLow,
                contentColor = if (canPause) colors.onCanvas else colors.onCanvasMuted.copy(alpha = 0.45f),
                borderColor = if (canPause) colors.outlineSubtle.copy(alpha = 0.6f) else Color.Transparent,
                onClick = onPause,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_pause_button"),
            )
            TrackControlPill(
                label = stringResource(R.string.action_resume),
                enabled = canResume,
                containerColor = if (canResume) colors.cardHigh else colors.cardLow,
                contentColor = if (canResume) colors.onCanvas else colors.onCanvasMuted.copy(alpha = 0.45f),
                borderColor = if (canResume) colors.outlineSubtle.copy(alpha = 0.6f) else Color.Transparent,
                onClick = onResume,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_resume_button"),
            )
            TrackControlPill(
                label = stringResource(R.string.action_delete),
                enabled = canDelete,
                containerColor = colors.cardLow,
                contentColor = if (canDelete) colors.accent else colors.accent.copy(alpha = 0.35f),
                borderColor = if (canDelete) colors.accent.copy(alpha = 0.85f) else colors.accent.copy(alpha = 0.25f),
                onClick = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .testTag("track_delete_button"),
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun TelemetryMiniCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.cardLow,
        border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.38f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = colors.onCanvasMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = RedHatMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackControlPill(
    label: String,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(containerColor, ExpressiveColorSpring, label = "track_pill_bg")
    val fg by animateColorAsState(contentColor, ExpressiveColorSpring, label = "track_pill_fg")
    val brd by animateColorAsState(borderColor, ExpressiveColorSpring, label = "track_pill_border")

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, brd, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
