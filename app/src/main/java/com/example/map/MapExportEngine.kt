package com.example.map

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.CoordsFormat
import com.example.data.InstrumentUiState
import com.example.data.MapExportFormat
import com.example.data.formatCoordinates
import com.example.data.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Exports the current CompassX map reference as PNG, printable emergency PDF sheet,
 * or RFC 7946 GeoJSON overlay — always embedding "© OpenStreetMap contributors".
 */
object MapExportEngine {

    private val darkTileFilter = ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                -0.68f, 0f, 0f, 0f, 200f,
                0f, -0.68f, 0f, 0f, 202f,
                0f, 0f, -0.62f, 0f, 198f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )

    suspend fun exportAndShare(
        context: Context,
        state: InstrumentUiState,
        tileManager: OsmTileManager,
        format: MapExportFormat,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val timestampSlug = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "CompassX_map_$timestampSlug.${format.extension}"
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cacheFile = File(exportsDir, fileName)

            when (format) {
                MapExportFormat.PNG -> {
                    val bitmap = renderSnapshotBitmap(state, tileManager, 1080, 1080)
                    FileOutputStream(cacheFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
                    }
                    bitmap.recycle()
                }
                MapExportFormat.PDF -> {
                    val bitmap = renderSnapshotBitmap(state, tileManager, 900, 900)
                    writeEmergencyPdf(cacheFile, bitmap, state)
                    bitmap.recycle()
                }
                MapExportFormat.GEOJSON -> {
                    val json = buildGeoJson(state)
                    cacheFile.writeText(json)
                }
            }

            // Also save a persistent copy to Downloads/CompassX on Android 10+ (zero permissions required)
            saveCopyToDownloads(context, cacheFile, fileName, format.mimeType)

            // Launch Android share sheet via FileProvider
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile,
            )
            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "CompassX Emergency Map Reference")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Export ${format.label}")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun renderSnapshotBitmap(
        state: InstrumentUiState,
        tileManager: OsmTileManager,
        width: Int,
        height: Int,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#141418"))

        val zoom = state.mapZoom
        val centerWorldX = OsmTileManager.lonToWorldX(state.mapCenterLon, zoom)
        val centerWorldY = OsmTileManager.latToWorldY(state.mapCenterLat, zoom)
        val tileSize = OsmTileManager.TILE_SIZE_PX
        val scale = 1.65f
        val drawTileSize = tileSize * scale

        val halfWorldW = width / (2.0 * scale)
        val halfWorldH = height / (2.0 * scale)
        val minTx = floor((centerWorldX - halfWorldW) / tileSize).toInt()
        val maxTx = floor((centerWorldX + halfWorldW) / tileSize).toInt()
        val minTy = floor((centerWorldY - halfWorldH) / tileSize).toInt()
        val maxTy = floor((centerWorldY + halfWorldH) / tileSize).toInt()
        val maxIdx = (1 shl zoom) - 1

        // Draw subtle fallback coordinate grid first
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24242C")
            strokeWidth = 1.5f
        }
        val step = 90f
        var gx = 0f
        while (gx < width) {
            canvas.drawLine(gx, 0f, gx, height.toFloat(), gridPaint)
            gx += step
        }
        var gy = 0f
        while (gy < height) {
            canvas.drawLine(0f, gy, width.toFloat(), gy, gridPaint)
            gy += step
        }

        // Composite cached OSM tiles with clean dark-mode filter
        val tilePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = darkTileFilter
        }
        for (tx in minTx..maxTx) {
            for (ty in minTy..maxTy) {
                if (ty < 0 || ty > maxIdx) continue
                val tile = tileManager.getOrFetchTile(zoom, tx, ty, allowNetwork = false) ?: continue
                val screenX = ((tx * tileSize - centerWorldX) * scale + width / 2.0).toFloat()
                val screenY = ((ty * tileSize - centerWorldY) * scale + height / 2.0).toFloat()
                canvas.drawBitmap(
                    tile,
                    Rect(0, 0, tile.width, tile.height),
                    RectF(screenX, screenY, screenX + drawTileSize + 1f, screenY + drawTileSize + 1f),
                    tilePaint,
                )
            }
        }

        fun toScreen(lat: Double, lon: Double): Pair<Float, Float> {
            val sx = ((OsmTileManager.lonToWorldX(lon, zoom) - centerWorldX) * scale + width / 2.0).toFloat()
            val sy = ((OsmTileManager.latToWorldY(lat, zoom) - centerWorldY) * scale + height / 2.0).toFloat()
            return sx to sy
        }

        // Recorded track polyline
        if (state.trackPoints.size >= 2) {
            val path = Path()
            state.trackPoints.forEachIndexed { idx, pt ->
                val (sx, sy) = toScreen(pt.latitude, pt.longitude)
                if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D9381E")
                    style = Paint.Style.STROKE
                    strokeWidth = 7f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                },
            )
            val startPt = state.trackPoints.first()
            val (ssx, ssy) = toScreen(startPt.latitude, startPt.longitude)
            canvas.drawCircle(ssx, ssy, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22C55E") })
        }

        // Searched place pin
        state.searchedPlace?.let { place ->
            val (px, py) = toScreen(place.latitude, place.longitude)
            canvas.drawCircle(px, py, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59E0B") })
            canvas.drawCircle(px, py, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }

        // User GPS pulsing dot & accuracy ring
        val (ux, uy) = toScreen(state.latitude, state.longitude)
        val mpp = OsmTileManager.metersPerPixel(state.latitude, zoom) / scale
        val accMeters = (state.horizontalAccuracyMeters ?: 18f).coerceIn(5f, 150f)
        val accPx = (accMeters / mpp).toFloat().coerceIn(28f, 180f)
        canvas.drawCircle(
            ux,
            uy,
            accPx,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, 217, 56, 30)
                style = Paint.Style.FILL
            },
        )
        canvas.drawCircle(
            ux,
            uy,
            accPx,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 217, 56, 30)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            },
        )
        canvas.drawCircle(ux, uy, 17f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9381E") })
        canvas.drawCircle(ux, uy, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(ux, uy, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9381E") })

        // Scale bar (bottom-left)
        val targetScaleMeters = chooseNiceScaleMeters(mpp * 180.0)
        val barWidthPx = (targetScaleMeters / mpp).toFloat().coerceIn(60f, 260f)
        val barY = height - 42f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawRoundRect(
            RectF(24f, barY - 40f, 24f + barWidthPx + 36f, barY + 18f),
            16f,
            16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(180, 14, 14, 17) },
        )
        canvas.drawLine(42f, barY, 42f + barWidthPx, barY, barPaint)
        canvas.drawLine(42f, barY - 8f, 42f, barY + 2f, barPaint)
        canvas.drawLine(42f + barWidthPx, barY - 8f, 42f + barWidthPx, barY + 2f, barPaint)
        val scaleLabel = if (targetScaleMeters >= 1000) "${(targetScaleMeters / 1000).roundToInt()} km" else "${targetScaleMeters.roundToInt()} m"
        canvas.drawText(
            scaleLabel,
            42f,
            barY - 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            },
        )

        // Mandatory OSM attribution watermark (bottom-right)
        val attrText = OsmTileManager.OSM_ATTRIBUTION
        val attrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        val textW = attrPaint.measureText(attrText)
        val badgeRect = RectF(width - textW - 48f, height - 56f, width - 20f, height - 18f)
        canvas.drawRoundRect(
            badgeRect,
            14f,
            14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(195, 14, 14, 17) },
        )
        canvas.drawText(attrText, badgeRect.left + 14f, badgeRect.bottom - 12f, attrPaint)

        return bmp
    }

    private fun writeEmergencyPdf(outFile: File, mapBitmap: Bitmap, state: InstrumentUiState) {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.parseColor("#0E0E11"))

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A1A1AA")
            textSize = 11f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9381E")
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Header
        canvas.drawText("CompassX — Emergency Reference Map", 36f, 52f, titlePaint)
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
        canvas.drawText("Generated: $nowStr", 36f, 72f, subPaint)
        canvas.drawLine(36f, 84f, 559f, 84f, Paint().apply { color = Color.parseColor("#2E2E36"); strokeWidth = 1f })

        // Map snapshot
        val mapRect = RectF(36f, 102f, 559f, 625f)
        canvas.drawBitmap(mapBitmap, null, mapRect, Paint(Paint.FILTER_BITMAP_FLAG))

        // Telemetry Summary Box
        val boxRect = RectF(36f, 646f, 559f, 780f)
        canvas.drawRoundRect(boxRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#18181B") })
        canvas.drawText("POSITION & TELEMETRY", 54f, 672f, accentPaint)
        canvas.drawText("DMS: ${formatCoordinates(state.latitude, state.longitude, CoordsFormat.DMS)}", 54f, 696f, monoPaint)
        canvas.drawText("DEC: ${formatCoordinates(state.latitude, state.longitude, CoordsFormat.DEC)}", 54f, 718f, monoPaint)
        val elevStr = if (state.hasElevation) "${state.elevationMeters.roundToInt()} m MSL" else "Unavailable"
        canvas.drawText("Heading: ${state.headingDegrees.roundToInt()}° (${state.cardinal})   Elevation: $elevStr", 54f, 742f, subPaint.apply { textSize = 12f; color = Color.WHITE })
        val trackSummary = if (state.trackPoints.size >= 2) {
            "Track: ${String.format(Locale.US, "%.2f", state.trackDistanceMeters / 1000.0)} km · ${formatDuration(state.trackDurationSeconds)} · +${state.trackElevationGainMeters.roundToInt()} m"
        } else {
            "Track: No active breadcrumb trail recorded"
        }
        canvas.drawText(trackSummary, 54f, 764f, subPaint.apply { color = Color.parseColor("#A1A1AA") })

        // Footer attribution
        canvas.drawText(
            "Map data ${OsmTileManager.OSM_ATTRIBUTION} · Emergency reference sheet (not for turn-by-turn navigation).",
            36f,
            814f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#A1A1AA"); textSize = 10f },
        )

        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
    }

    private fun buildGeoJson(state: InstrumentUiState): String {
        val features = JSONArray()

        // Current GPS pin
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put(
                    "geometry",
                    JSONObject().apply {
                        put("type", "Point")
                        put(
                            "coordinates",
                            JSONArray().apply {
                                put(state.longitude)
                                put(state.latitude)
                                if (state.hasElevation) put(state.elevationMeters)
                            },
                        )
                    },
                )
                put(
                    "properties",
                    JSONObject().apply {
                        put("name", "Current Position")
                        put("accuracy_m", (state.horizontalAccuracyMeters ?: 0f).toDouble())
                        put("heading_deg", state.headingDegrees.toDouble())
                        put("cardinal", state.cardinal)
                        put("attribution", OsmTileManager.OSM_ATTRIBUTION)
                        put("timestamp", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
                    },
                )
            },
        )

        // Optional searched landmark pin
        state.searchedPlace?.let { place ->
            features.put(
                JSONObject().apply {
                    put("type", "Feature")
                    put(
                        "geometry",
                        JSONObject().apply {
                            put("type", "Point")
                            put("coordinates", JSONArray().apply { put(place.longitude); put(place.latitude) })
                        },
                    )
                    put(
                        "properties",
                        JSONObject().apply {
                            put("name", place.name)
                            put("subtitle", place.subtitle)
                            put("kind", "searched_landmark")
                        },
                    )
                },
            )
        }

        // Recorded backtrack path
        if (state.trackPoints.size >= 2) {
            val coords = JSONArray()
            state.trackPoints.forEach { pt ->
                coords.put(
                    JSONArray().apply {
                        put(pt.longitude)
                        put(pt.latitude)
                        if (pt.altitudeMeters != null) put(pt.altitudeMeters)
                    },
                )
            }
            features.put(
                JSONObject().apply {
                    put("type", "Feature")
                    put(
                        "geometry",
                        JSONObject().apply {
                            put("type", "LineString")
                            put("coordinates", coords)
                        },
                    )
                    put(
                        "properties",
                        JSONObject().apply {
                            put("name", "CompassX Backtrack Trail")
                            put("distance_m", state.trackDistanceMeters)
                            put("duration_s", state.trackDurationSeconds)
                            put("elevation_gain_m", state.trackElevationGainMeters)
                            put("simulated", state.isTrackSimulated)
                        },
                    )
                },
            )
        }

        return JSONObject().apply {
            put("type", "FeatureCollection")
            put("features", features)
        }.toString(2)
    }

    private fun saveCopyToDownloads(context: Context, src: File, fileName: String, mimeType: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CompassX")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
                resolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                }
            }
        }
    }

    private fun chooseNiceScaleMeters(rawMeters: Double): Double {
        val candidates = doubleArrayOf(20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10000.0)
        return candidates.firstOrNull { it >= rawMeters * 0.6 } ?: 10000.0
    }
}
