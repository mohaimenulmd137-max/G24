package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.model.MapStyle
import com.example.model.SceneType
import com.example.model.VideoProject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/**
 * Real Public Slippy Map Tile Engine (Zero API Keys Required).
 * Fetches, memory-caches, and disk-caches real Satellite, Street, Dark Matter,
 * Terrain Topo, and Editorial Atlas 256x256 PNG/JPG tiles for both live preview
 * and frame-accurate offscreen MP4 export.
 */
class RealMapTileEngine(context: Context) {

    private val tileCacheDir = File(context.cacheDir, "map_tiles").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ~24MB in-memory LRU cache of decoded 256x256 tile Bitmaps
    private val memoryCache = object : LruCache<String, Bitmap>(180) {}
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    private val _tileVersion = MutableStateFlow(0L)
    val tileVersion: StateFlow<Long> = _tileVersion.asStateFlow()

    data class TileLookupResult(
        val bitmap: Bitmap,
        val sourceZ: Int,
        val sourceX: Int,
        val sourceY: Int,
        val isExactZoom: Boolean
    )

    fun getTileOrParent(style: MapStyle, z: Int, x: Int, y: Int, isOverlayLabels: Boolean = false): TileLookupResult? {
        val maxTile = (1 shl z)
        if (y < 0 || y >= maxTile) return null
        val wrappedX = ((x % maxTile) + maxTile) % maxTile

        val exactKey = cacheKey(style, z, wrappedX, y, isOverlayLabels)
        val exactBmp = getFromCacheOrDisk(style, z, wrappedX, y, isOverlayLabels, exactKey)
        if (exactBmp != null) {
            return TileLookupResult(exactBmp, z, wrappedX, y, isExactZoom = true)
        }

        // Kick off async download for missing tile
        triggerAsyncFetch(style, z, wrappedX, y, isOverlayLabels, exactKey)

        // Walk up parent zoom levels so there is NEVER a blank hole while zooming
        var pz = z - 1
        var px = wrappedX shr 1
        var py = y shr 1
        while (pz >= 1) {
            val pKey = cacheKey(style, pz, px, py, isOverlayLabels)
            val parentBmp = getFromCacheOrDisk(style, pz, px, py, isOverlayLabels, pKey)
            if (parentBmp != null) {
                return TileLookupResult(parentBmp, pz, px, py, isExactZoom = false)
            }
            pz--
            px = px shr 1
            py = py shr 1
        }
        return null
    }

    /**
     * Synchronously preloads visible map tiles along the entire project's scene path
     * before offscreen MP4 rendering so exported videos show crisp real imagery.
     */
    suspend fun preloadProjectTiles(
        project: VideoProject,
        onProgress: (Float, String) -> Unit,
        tileZoomBoost: Int = 0
    ) = withContext(Dispatchers.IO) {
        if (!project.useRealMapTiles) return@withContext
        val tasks = linkedSetOf<TileSpec>()

        project.scenes.forEach { scene ->
            if (scene.sceneType == SceneType.BLANK_PAUSE) return@forEach
            val style = scene.mapStyleOverride ?: project.mapStyle
            val z = (scene.zoom.toInt() + tileZoomBoost).coerceIn(2, 17)
            val points = buildList {
                add(scene.lat to scene.lon)
                if (scene.originLat != null && scene.originLon != null) {
                    add(scene.originLat to scene.originLon)
                }
                scene.routeWaypoints.forEach { wp -> add(wp.lat to wp.lon) }
            }
            // Preload destination neighborhood + waypoints + regional overview zoom
            val zoomLevels = listOf(z, (z - 3).coerceAtLeast(2), 2).distinct()
            for (zl in zoomLevels) {
                val n = 1 shl zl
                val radius = if (zl == z && points.size == 1) 2 else 1
                for ((pLat, pLon) in points) {
                    val cx = lonToTileX(pLon, zl)
                    val cy = latToTileY(pLat, zl)
                    for (dx in -radius..radius) {
                        for (dy in -radius..radius) {
                            val tx = ((cx + dx) % n + n) % n
                            val ty = (cy + dy).coerceIn(0, n - 1)
                            tasks.add(TileSpec(style, zl, tx, ty, false))
                            if (style == MapStyle.SATELLITE_HYBRID) {
                                tasks.add(TileSpec(style, zl, tx, ty, true))
                            }
                        }
                    }
                }
            }
        }

        if (tasks.isEmpty()) return@withContext
        val total = tasks.size
        var done = 0
        for (spec in tasks) {
            val key = cacheKey(spec.style, spec.z, spec.x, spec.y, spec.isOverlay)
            if (getFromCacheOrDisk(spec.style, spec.z, spec.x, spec.y, spec.isOverlay, key) == null) {
                fetchAndCacheSync(spec.style, spec.z, spec.x, spec.y, spec.isOverlay, key)
            }
            done++
            if (done % 4 == 0 || done == total) {
                onProgress(done.toFloat() / total * 0.12f, "Caching real map tiles ($done/$total)...")
            }
        }
    }

    private data class TileSpec(
        val style: MapStyle,
        val z: Int,
        val x: Int,
        val y: Int,
        val isOverlay: Boolean
    )

    private fun triggerAsyncFetch(
        style: MapStyle,
        z: Int,
        x: Int,
        y: Int,
        isOverlay: Boolean,
        key: String
    ) {
        if (!inFlight.add(key)) return
        scope.launch {
            try {
                val bmp = fetchAndCacheSync(style, z, x, y, isOverlay, key)
                if (bmp != null) {
                    _tileVersion.value = _tileVersion.value + 1L
                }
            } finally {
                inFlight.remove(key)
            }
        }
    }

    private fun getFromCacheOrDisk(
        style: MapStyle,
        z: Int,
        x: Int,
        y: Int,
        isOverlay: Boolean,
        key: String
    ): Bitmap? {
        memoryCache.get(key)?.let { return it }
        val file = diskFile(style, z, x, y, isOverlay)
        if (file.exists() && file.length() > 100) {
            val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (decoded != null) {
                memoryCache.put(key, decoded)
                return decoded
            }
        }
        return null
    }

    private fun fetchAndCacheSync(
        style: MapStyle,
        z: Int,
        x: Int,
        y: Int,
        isOverlay: Boolean,
        key: String
    ): Bitmap? {
        val urlString = tileUrl(style, z, x, y, isOverlay)
        return try {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 6_000
                setRequestProperty("User-Agent", "GeoMotionStudio/1.0 (Android Map Video Editor)")
                setRequestProperty("Accept", "image/png,image/jpeg,image/*")
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val bytes = conn.inputStream.use { it.readBytes() }
                conn.disconnect()
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
                memoryCache.put(key, bmp)
                val outFile = diskFile(style, z, x, y, isOverlay)
                outFile.parentFile?.mkdirs()
                FileOutputStream(outFile).use { it.write(bytes) }
                bmp
            } else {
                conn.disconnect()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun tileUrl(style: MapStyle, z: Int, x: Int, y: Int, isOverlay: Boolean): String {
        if (isOverlay) {
            return "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/$z/$y/$x"
        }
        return when (style) {
            MapStyle.SATELLITE_HYBRID ->
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            MapStyle.TACTICAL_DARK ->
                "https://basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
            MapStyle.REAL_STREET_OSM ->
                "https://tile.openstreetmap.org/$z/$x/$y.png"
            MapStyle.TERRAIN_TOPO ->
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/$z/$y/$x"
            MapStyle.VOYAGER_CLEAN ->
                "https://basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png"
        }
    }

    private fun cacheKey(style: MapStyle, z: Int, x: Int, y: Int, isOverlay: Boolean): String {
        val tag = if (isOverlay) "LBL" else style.name
        return "${tag}_${z}_${x}_${y}"
    }

    private fun diskFile(style: MapStyle, z: Int, x: Int, y: Int, isOverlay: Boolean): File {
        val folder = if (isOverlay) "LABELS_OVERLAY" else style.name
        return File(tileCacheDir, "$folder/$z/$x/$y.tile")
    }

    companion object {
        fun lonToTileX(lon: Double, z: Int): Int {
            val n = 1 shl z
            return floor((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, n - 1)
        }

        fun latToTileY(lat: Double, z: Int): Int {
            val clamped = lat.coerceIn(-85.0511, 85.0511)
            val rad = Math.toRadians(clamped)
            val n = 1 shl z
            val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n
            return floor(y).toInt().coerceIn(0, n - 1)
        }
    }
}
