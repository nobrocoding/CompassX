package com.example.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.data.SearchedPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class TileCoord(val z: Int, val x: Int, val y: Int) {
    val key: String get() = "$z/$x/$y"
}

/**
 * OpenStreetMap tile cache, rate-limited downloader, and Nominatim search helper.
 *
 * Strictly follows the OSM Tile Usage Policy:
 * - Descriptive User-Agent header ("CompassX/1.0 ...")
 * - Disk + memory caching checked BEFORE any network fetch
 * - Concurrency capped (max 2 live fetches; 1 sequential throttled fetch for offline areas)
 * - Offline region downloads capped in zoom range (z12–z14) and total tiles (<= 85)
 */
class OsmTileManager(
    context: Context,
    private val tileUrlTemplate: String = DEFAULT_TILE_URL_TEMPLATE,
) {
    private val cacheRoot = File(context.applicationContext.filesDir, "osm_tiles").apply { mkdirs() }
    private val liveSemaphore = Semaphore(2)

    private val memoryCache = object : LruCache<String, Bitmap>(64) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    @Volatile
    private var lastLiveFetchMs = 0L

    fun getCachedTileMemory(z: Int, x: Int, y: Int): Bitmap? =
        memoryCache.get("$z/$x/$y")

    suspend fun getOrFetchTile(z: Int, x: Int, y: Int, allowNetwork: Boolean = true): Bitmap? =
        withContext(Dispatchers.IO) {
            val maxIndex = (1 shl z)
            if (z < MIN_ZOOM || z > MAX_ZOOM || y < 0 || y >= maxIndex) return@withContext null
            val wrappedX = ((x % maxIndex) + maxIndex) % maxIndex
            val key = "$z/$wrappedX/$y"

            memoryCache.get(key)?.let { return@withContext it }

            val diskFile = File(cacheRoot, "$z/$wrappedX/$y.png")
            if (diskFile.exists() && diskFile.length() > 100L) {
                BitmapFactory.decodeFile(diskFile.absolutePath)?.let { bmp ->
                    memoryCache.put(key, bmp)
                    return@withContext bmp
                }
            }

            if (!allowNetwork) return@withContext null

            liveSemaphore.withPermit {
                // Re-check disk in case another request finished while waiting
                if (diskFile.exists() && diskFile.length() > 100L) {
                    BitmapFactory.decodeFile(diskFile.absolutePath)?.let { bmp ->
                        memoryCache.put(key, bmp)
                        return@withPermit bmp
                    }
                }
                val elapsed = System.currentTimeMillis() - lastLiveFetchMs
                if (elapsed < LIVE_MIN_SPACING_MS) {
                    delay(LIVE_MIN_SPACING_MS - elapsed)
                }
                lastLiveFetchMs = System.currentTimeMillis()
                fetchTileToDisk(z, wrappedX, y, diskFile)?.also { bmp ->
                    memoryCache.put(key, bmp)
                }
            }
        }

    private fun fetchTileToDisk(z: Int, x: Int, y: Int, target: File): Bitmap? {
        val urlString = tileUrlTemplate
            .replace("{z}", z.toString())
            .replace("{x}", x.toString())
            .replace("{y}", y.toString())
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "image/png,image/*;q=0.8")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size < 100) return null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(target)) {
                target.writeBytes(bytes)
                tmp.delete()
            }
            bmp
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Builds a safe, capped list of tiles around [centerLat], [centerLon] for offline download.
     * Zoom levels are capped to z12..z14 to respect OSM tile server usage limits.
     */
    fun planOfflineTiles(centerLat: Double, centerLon: Double, radiusKm: Int): List<TileCoord> {
        val clampedRadiusKm = radiusKm.coerceIn(1, 4)
        val latDelta = clampedRadiusKm / 111.0
        val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.15)
        val lonDelta = clampedRadiusKm / (111.0 * cosLat)

        val minLat = (centerLat - latDelta).coerceIn(-85.0, 85.0)
        val maxLat = (centerLat + latDelta).coerceIn(-85.0, 85.0)
        val minLon = (centerLon - lonDelta).coerceIn(-180.0, 180.0)
        val maxLon = (centerLon + lonDelta).coerceIn(-180.0, 180.0)

        val zoomRange = when (clampedRadiusKm) {
            1 -> 13..15
            2 -> 12..14
            else -> 12..13
        }
        val coords = mutableListOf<TileCoord>()
        for (z in zoomRange) {
            val x1 = lonToTileX(minLon, z)
            val x2 = lonToTileX(maxLon, z)
            val y1 = latToTileY(maxLat, z)
            val y2 = latToTileY(minLat, z)
            val maxIdx = (1 shl z) - 1
            for (x in x1.coerceIn(0, maxIdx)..x2.coerceIn(0, maxIdx)) {
                for (y in y1.coerceIn(0, maxIdx)..y2.coerceIn(0, maxIdx)) {
                    coords.add(TileCoord(z, x, y))
                    if (coords.size >= MAX_OFFLINE_TILES) return coords
                }
            }
        }
        return coords
    }

    /**
     * Sequentially downloads offline tiles with polite throttling (180ms between requests).
     * Reuses already-cached tiles immediately without hitting the network.
     */
    suspend fun downloadOfflineArea(
        centerLat: Double,
        centerLon: Double,
        radiusKm: Int,
        onProgress: (completed: Int, total: Int) -> Unit,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val tiles = planOfflineTiles(centerLat, centerLon, radiusKm)
        if (tiles.isEmpty()) return@withContext Result.failure(IllegalStateException("No tiles in region"))
        var downloadedOrCached = 0
        var succeeded = 0
        for (tile in tiles) {
            val diskFile = File(cacheRoot, "${tile.z}/${tile.x}/${tile.y}.png")
            val alreadyCached = diskFile.exists() && diskFile.length() > 100L
            if (alreadyCached) {
                succeeded++
            } else {
                val bmp = fetchTileToDisk(tile.z, tile.x, tile.y, diskFile)
                if (bmp != null) {
                    memoryCache.put(tile.key, bmp)
                    succeeded++
                }
                delay(OFFLINE_THROTTLE_DELAY_MS)
            }
            downloadedOrCached++
            onProgress(downloadedOrCached, tiles.size)
        }
        if (succeeded == 0) {
            Result.failure(IllegalStateException("Offline — could not download tiles"))
        } else {
            Result.success(succeeded)
        }
    }

    suspend fun getCacheStats(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var count = 0
        var bytes = 0L
        cacheRoot.walkTopDown().forEach { file ->
            if (file.isFile && file.extension == "png") {
                count++
                bytes += file.length()
            }
        }
        count to bytes
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        memoryCache.evictAll()
        runCatching { cacheRoot.deleteRecursively() }
        cacheRoot.mkdirs()
    }

    /**
     * Parses raw coordinates locally (zero network traffic) or queries free OSM Nominatim.
     */
    suspend fun searchPlaces(rawQuery: String): Result<List<SearchedPlace>> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.isEmpty()) return@withContext Result.success(emptyList())

            // Try local coordinate parse first ("37.7749, -122.4194" or "21.1381 79.0601")
            parseRawCoordinates(query)?.let { parsed ->
                return@withContext Result.success(listOf(parsed))
            }

            if (query.length < 3) return@withContext Result.success(emptyList())

            var conn: HttpURLConnection? = null
            try {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val endpoint = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&q=$encoded"
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext Result.failure(IllegalStateException("Search unavailable (${conn.responseCode})"))
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                val results = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                        val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                        val display = obj.optString("display_name", "Location")
                        val parts = display.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val title = parts.firstOrNull() ?: "Location"
                        val subtitle = parts.drop(1).take(2).joinToString(", ")
                        add(SearchedPlace(title, lat, lon, subtitle))
                    }
                }
                Result.success(results)
            } catch (_: Exception) {
                Result.failure(IllegalStateException("Offline or search unavailable"))
            } finally {
                conn?.disconnect()
            }
        }

    companion object {
        const val DEFAULT_TILE_URL_TEMPLATE = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        const val OSM_ATTRIBUTION = "© OpenStreetMap contributors"
        const val USER_AGENT = "CompassX/1.0 (Android emergency reference map; offline-cache)"
        const val MIN_ZOOM = 3
        const val MAX_ZOOM = 18
        const val TILE_SIZE_PX = 256
        const val MAX_OFFLINE_TILES = 85
        const val LIVE_MIN_SPACING_MS = 100L
        const val OFFLINE_THROTTLE_DELAY_MS = 180L

        fun parseRawCoordinates(input: String): SearchedPlace? {
            val cleaned = input.replace("°", " ").replace(";", ",").trim()
            val match = Regex("""^\s*([+-]?\d{1,3}(?:\.\d+)?)\s*([NnSs])?\s*[,\s]\s*([+-]?\d{1,3}(?:\.\d+)?)\s*([EeWw])?\s*$""")
                .matchEntire(cleaned) ?: return null
            var lat = match.groupValues[1].toDoubleOrNull() ?: return null
            val latDir = match.groupValues[2].uppercase()
            var lon = match.groupValues[3].toDoubleOrNull() ?: return null
            val lonDir = match.groupValues[4].uppercase()
            if (latDir == "S") lat = -kotlin.math.abs(lat)
            if (latDir == "N") lat = kotlin.math.abs(lat)
            if (lonDir == "W") lon = -kotlin.math.abs(lon)
            if (lonDir == "E") lon = kotlin.math.abs(lon)
            if (lat !in -85.0..85.0 || lon !in -180.0..180.0) return null
            return SearchedPlace(
                name = String.format(java.util.Locale.US, "%.4f, %.4f", lat, lon),
                latitude = lat,
                longitude = lon,
                subtitle = "Coordinates",
            )
        }

        fun latToWorldY(lat: Double, zoom: Int): Double {
            val clamped = lat.coerceIn(-85.0511, 85.0511)
            val rad = Math.toRadians(clamped)
            val n = 2.0.pow(zoom) * TILE_SIZE_PX
            return (1.0 - asinh(tan(rad)) / PI) / 2.0 * n
        }

        fun lonToWorldX(lon: Double, zoom: Int): Double {
            val n = 2.0.pow(zoom) * TILE_SIZE_PX
            return (lon + 180.0) / 360.0 * n
        }

        fun worldXToLon(worldX: Double, zoom: Int): Double {
            val n = 2.0.pow(zoom) * TILE_SIZE_PX
            val wrapped = ((worldX % n) + n) % n
            return wrapped / n * 360.0 - 180.0
        }

        fun worldYToLat(worldY: Double, zoom: Int): Double {
            val n = 2.0.pow(zoom) * TILE_SIZE_PX
            val clampedY = worldY.coerceIn(0.0, n)
            val latRad = atan(sinh(PI * (1.0 - 2.0 * clampedY / n)))
            return Math.toDegrees(latRad).coerceIn(-85.0511, 85.0511)
        }

        fun lonToTileX(lon: Double, zoom: Int): Int =
            floor(lonToWorldX(lon, zoom) / TILE_SIZE_PX).toInt()

        fun latToTileY(lat: Double, zoom: Int): Int =
            floor(latToWorldY(lat, zoom) / TILE_SIZE_PX).toInt()

        fun metersPerPixel(lat: Double, zoom: Int): Double =
            156543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom)

        fun formatCacheSize(bytes: Long): String = when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
