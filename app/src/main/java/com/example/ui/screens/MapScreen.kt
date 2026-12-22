package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstrumentUiState
import com.example.data.SearchedPlace
import com.example.map.OsmTileManager
import com.example.ui.components.HeaderActionButtons
import com.example.ui.theme.AzimuthTheme
import com.example.ui.theme.RedHatMonoFamily
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Screen 7 — Emergency Offline Reference Map View.
 * Matches the attached dark Vermilion Figma layout:
 * pill Search bar + Settings/Sliders | interactive OSM map canvas | Locate & Download pills.
 */
@Composable
fun MapScreen(
    state: InstrumentUiState,
    tileManager: OsmTileManager,
    onSearchQueryChanged: (String) -> Unit,
    onSelectSearchResult: (SearchedPlace) -> Unit,
    onClearSearch: () -> Unit,
    onPanMap: (Double, Double) -> Unit,
    onChangeZoom: (Int) -> Unit,
    onLocate: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzimuthTheme.colors
    val focusManager = LocalFocusManager.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var pinchAccumulator by remember { mutableFloatStateOf(1f) }
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    var anyTileLoaded by remember { mutableStateOf(true) }
    var tileAttemptFinished by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "map_gps_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_progress",
    )

    val tileColorFilter = remember(colors.isDark) {
        if (colors.isDark) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.68f, 0f, 0f, 0f, 200f,
                        0f, -0.68f, 0f, 0f, 202f,
                        0f, 0f, -0.62f, 0f, 198f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        } else null
    }

    val tileScale = 1.45f
    val zoom = state.mapZoom

    // Fetch visible tiles cleanly from cache-first, rate-limited OsmTileManager
    LaunchedEffect(state.mapCenterLat, state.mapCenterLon, zoom, canvasSize) {
        if (canvasSize.width == 0 || canvasSize.height == 0) return@LaunchedEffect
        val centerWX = OsmTileManager.lonToWorldX(state.mapCenterLon, zoom)
        val centerWY = OsmTileManager.latToWorldY(state.mapCenterLat, zoom)
        val halfW = canvasSize.width / (2.0 * tileScale)
        val halfH = canvasSize.height / (2.0 * tileScale)
        val tileSize = OsmTileManager.TILE_SIZE_PX
        val minTx = floor((centerWX - halfW) / tileSize).toInt()
        val maxTx = floor((centerWX + halfW) / tileSize).toInt()
        val minTy = floor((centerWY - halfH) / tileSize).toInt()
        val maxTy = floor((centerWY + halfH) / tileSize).toInt()
        val maxIdx = (1 shl zoom) - 1

        var foundAny = false
        for (tx in minTx..maxTx) {
            for (ty in minTy..maxTy) {
                if (ty < 0 || ty > maxIdx) continue
                val wrappedX = ((tx % (1 shl zoom)) + (1 shl zoom)) % (1 shl zoom)
                val key = "$zoom/$wrappedX/$ty"
                if (loadedTiles.containsKey(key)) {
                    foundAny = true
                    continue
                }
                launch {
                    val bmp = tileManager.getOrFetchTile(zoom, wrappedX, ty, allowNetwork = true)
                    if (bmp != null) {
                        loadedTiles[key] = bmp
                        anyTileLoaded = true
                    }
                    tileAttemptFinished = true
                }
            }
        }
        if (foundAny) {
            anyTileLoaded = true
            tileAttemptFinished = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))

        // Top App Bar: pill Search bar (left) + Settings & Sliders (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.cardLow,
                border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("map_search_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.onCanvasMuted,
                        modifier = Modifier.size(19.dp),
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.mapSearchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.map_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onCanvasMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = state.mapSearchQuery,
                            onValueChange = onSearchQueryChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onCanvas),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    state.mapSearchResults.firstOrNull()?.let(onSelectSearchResult)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("map_search_input"),
                        )
                    }
                    if (state.mapSearching) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    } else if (state.mapSearchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onClearSearch()
                            },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = colors.onCanvasMuted),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            HeaderActionButtons(
                onOpenThemeStudio = onOpenThemeStudio,
                onOpenCalibration = onOpenCalibration,
            )
        }

        Spacer(Modifier.height(12.dp))

        // Main Interactive Map Canvas Card (24dp radius)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (colors.isDark) Color(0xFF141519) else Color(0xFFE9EDF2))
                .border(
                    width = 1.dp,
                    color = colors.outlineSubtle.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(24.dp),
                )
                .onSizeChanged { canvasSize = it }
                .pointerInput(zoom, state.mapCenterLat, state.mapCenterLon) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (pan != Offset.Zero) {
                            val curWX = OsmTileManager.lonToWorldX(state.mapCenterLon, zoom)
                            val curWY = OsmTileManager.latToWorldY(state.mapCenterLat, zoom)
                            val nextLat = OsmTileManager.worldYToLat(curWY - pan.y / tileScale, zoom)
                            val nextLon = OsmTileManager.worldXToLon(curWX - pan.x / tileScale, zoom)
                            onPanMap(nextLat, nextLon)
                        }
                        if (gestureZoom != 1f) {
                            pinchAccumulator *= gestureZoom
                            if (pinchAccumulator > 1.32f) {
                                pinchAccumulator = 1f
                                onChangeZoom(zoom + 1)
                            } else if (pinchAccumulator < 0.76f) {
                                pinchAccumulator = 1f
                                onChangeZoom(zoom - 1)
                            }
                        }
                    }
                }
                .testTag("map_canvas"),
        ) {
            val accentColor = colors.accent
            val successColor = colors.success
            val warningColor = colors.warning
            val gridColor = if (colors.isDark) Color(0xFF23252D) else Color(0xFFD2D8E0)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val centerWX = OsmTileManager.lonToWorldX(state.mapCenterLon, zoom)
                val centerWY = OsmTileManager.latToWorldY(state.mapCenterLat, zoom)
                val tileSize = OsmTileManager.TILE_SIZE_PX
                val drawSize = (tileSize * tileScale).roundToInt() + 1

                // Clean offline topographic fallback grid
                val step = 64.dp.toPx()
                var gx = 0f
                while (gx < w) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.dp.toPx())
                    gx += step
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
                    gy += step
                }

                // Cached / fetched OpenStreetMap slippy tiles
                val halfW = w / (2.0 * tileScale)
                val halfH = h / (2.0 * tileScale)
                val minTx = floor((centerWX - halfW) / tileSize).toInt()
                val maxTx = floor((centerWX + halfW) / tileSize).toInt()
                val minTy = floor((centerWY - halfH) / tileSize).toInt()
                val maxTy = floor((centerWY + halfH) / tileSize).toInt()
                val maxIdx = (1 shl zoom) - 1

                for (tx in minTx..maxTx) {
                    for (ty in minTy..maxTy) {
                        if (ty < 0 || ty > maxIdx) continue
                        val wrappedX = ((tx % (1 shl zoom)) + (1 shl zoom)) % (1 shl zoom)
                        val bmp = loadedTiles["$zoom/$wrappedX/$ty"] ?: tileManager.getCachedTileMemory(zoom, wrappedX, ty)
                        if (bmp != null) {
                            val sx = ((tx * tileSize - centerWX) * tileScale + w / 2.0).roundToInt()
                            val sy = ((ty * tileSize - centerWY) * tileScale + h / 2.0).roundToInt()
                            drawImage(
                                image = bmp.asImageBitmap(),
                                dstOffset = IntOffset(sx, sy),
                                dstSize = IntSize(drawSize, drawSize),
                                colorFilter = tileColorFilter,
                            )
                        }
                    }
                }

                fun toOffset(lat: Double, lon: Double): Offset = Offset(
                    x = ((OsmTileManager.lonToWorldX(lon, zoom) - centerWX) * tileScale + w / 2.0).toFloat(),
                    y = ((OsmTileManager.latToWorldY(lat, zoom) - centerWY) * tileScale + h / 2.0).toFloat(),
                )

                // Recorded breadcrumb trail overlay
                if (state.trackPoints.size >= 2) {
                    val trailPath = Path()
                    state.trackPoints.forEachIndexed { idx, pt ->
                        val p = toOffset(pt.latitude, pt.longitude)
                        if (idx == 0) trailPath.moveTo(p.x, p.y) else trailPath.lineTo(p.x, p.y)
                    }
                    drawPath(
                        path = trailPath,
                        color = accentColor,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    val startOffset = toOffset(state.trackPoints.first().latitude, state.trackPoints.first().longitude)
                    drawCircle(color = successColor, radius = 6.dp.toPx(), center = startOffset)
                }

                // Searched landmark marker pin
                state.searchedPlace?.let { place ->
                    val pin = toOffset(place.latitude, place.longitude)
                    drawCircle(color = warningColor.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = pin)
                    drawCircle(color = warningColor, radius = 8.dp.toPx(), center = pin)
                    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = pin)
                }

                // Current GPS pulsing #D9381E dot + accuracy ring
                val userPos = toOffset(state.latitude, state.longitude)
                val mpp = OsmTileManager.metersPerPixel(state.latitude, zoom) / tileScale
                val accMeters = (state.horizontalAccuracyMeters ?: 18f).coerceIn(6f, 180f)
                val accRadiusPx = (accMeters / mpp).toFloat().coerceIn(24.dp.toPx(), 78.dp.toPx())

                drawCircle(
                    color = accentColor.copy(alpha = 0.14f),
                    radius = accRadiusPx,
                    center = userPos,
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.55f),
                    radius = accRadiusPx,
                    center = userPos,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                // Animated pulse wave
                drawCircle(
                    color = accentColor.copy(alpha = (1f - pulseProgress) * 0.45f),
                    radius = 12.dp.toPx() + pulseProgress * (accRadiusPx * 0.72f),
                    center = userPos,
                    style = Stroke(width = 2.dp.toPx()),
                )
                // Inner Vermilion beacon dot
                drawCircle(color = accentColor.copy(alpha = 0.32f), radius = 16.dp.toPx(), center = userPos)
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = userPos)
                drawCircle(color = accentColor, radius = 5.5.dp.toPx(), center = userPos)
            }

            // Search Results Dropdown Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = state.mapSearchResults.isNotEmpty() || state.mapSearchError != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardLow.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        state.mapSearchError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warning,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                        state.mapSearchResults.forEach { place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        focusManager.clearFocus()
                                        onSelectSearchResult(place)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.onCanvas,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (place.subtitle.isNotEmpty()) {
                                        Text(
                                            text = place.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onCanvasMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Zoom +/- pill buttons (top-right inside map canvas)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.cardLow.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
                ) {
                    IconButton(onClick = { onChangeZoom(zoom + 1) }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_zoom_in),
                            tint = colors.onCanvas,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.cardLow.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.45f)),
                ) {
                    IconButton(onClick = { onChangeZoom(zoom - 1) }) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cd_zoom_out),
                            tint = colors.onCanvas,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Offline fallback chip (only when network/tiles unavailable)
            if (tileAttemptFinished && !anyTileLoaded && loadedTiles.isEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = colors.cardHigh.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.map_offline_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onCanvas,
                        )
                    }
                }
            }

            // Bottom-left scale bar inside map canvas
            val mpp = OsmTileManager.metersPerPixel(state.latitude, zoom) / tileScale
            val scaleMeters = when {
                mpp * 80 > 2000 -> 2000
                mpp * 80 > 1000 -> 1000
                mpp * 80 > 500 -> 500
                mpp * 80 > 200 -> 200
                mpp * 80 > 100 -> 100
                else -> 50
            }
            val scaleText = if (scaleMeters >= 1000) "${scaleMeters / 1000} km" else "$scaleMeters m"
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceCanvas.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = "z$zoom · $scaleText",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RedHatMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.onCanvas,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Mandatory always-visible OpenStreetMap attribution watermark (bottom-right)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceCanvas.copy(alpha = 0.80f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .testTag("osm_attribution_watermark"),
            ) {
                Text(
                    text = OsmTileManager.OSM_ATTRIBUTION,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.onCanvasMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Map Actions Row: strictly 2 equal pill buttons (Locate | Download — NO Delete button!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.cardLow,
                border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.4f)),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onLocate,
                    )
                    .testTag("map_locate_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = colors.onCanvas,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_locate),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = colors.onCanvas,
                        maxLines = 1,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = colors.cardLow,
                border = BorderStroke(1.dp, colors.outlineSubtle.copy(alpha = 0.4f)),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onOpenExport,
                    )
                    .testTag("map_download_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = colors.onCanvas,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_download),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = colors.onCanvas,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}
