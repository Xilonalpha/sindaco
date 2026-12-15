package com.example.ui.map

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

enum class MapBasemapStyle(
    val id: String,
    val labelIt: String,
    val attribution: String,
    val isDark: Boolean
) {
    STRADALE("voyager", "Stradale", "© OpenStreetMap • © CARTO", false),
    SATELLITE("esri_sat", "Satellite", "© Esri World Imagery", true),
    TATTICA("dark_matter", "Tattica", "© OpenStreetMap • © CARTO", true);

    fun primaryTileUrl(z: Int, x: Int, y: Int): String {
        val sub = listOf("a", "b", "c", "d")[((x + y) and 3)]
        return when (this) {
            STRADALE -> "https://$sub.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y@2x.png"
            SATELLITE -> "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            TATTICA -> "https://$sub.basemaps.cartocdn.com/dark_all/$z/$x/$y@2x.png"
        }
    }

    fun fallbackTileUrl(z: Int, x: Int, y: Int): String? = when (this) {
        STRADALE -> "https://tile.openstreetmap.org/$z/$x/$y.png"
        SATELLITE -> null
        TATTICA -> "https://a.basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
    }
}

/**
 * Standard EPSG:3857 Web Mercator projection math for accurate WGS84 -> screen pixel mapping.
 */
object WebMercator {
    const val TILE_SIZE = 256.0
    const val MIN_ZOOM = 11.5f
    const val MAX_ZOOM = 18.5f

    fun latLonToWorldPx(lat: Double, lon: Double, zoom: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val x = ((lon + 180.0) / 360.0) * scale
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return x to y
    }

    fun worldPxToLatLon(wx: Double, wy: Double, zoom: Double): Pair<Double, Double> {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val lon = (wx / scale) * 360.0 - 180.0
        val n = PI - (2.0 * PI * wy) / scale
        val lat = Math.toDegrees(atan(sinh(n)))
        return lat to lon
    }

    fun metersPerPixel(lat: Double, zoom: Double): Double {
        return 156543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom)
    }

    fun niceScaleBar(metersPerPx: Double, maxBarPx: Float): Pair<Float, String> {
        val maxMeters = metersPerPx * maxBarPx
        val steps = doubleArrayOf(10.0, 20.0, 25.0, 50.0, 100.0, 200.0, 250.0, 500.0, 1000.0, 2000.0, 5000.0)
        val chosen = steps.lastOrNull { it <= maxMeters } ?: steps.first()
        val widthPx = (chosen / metersPerPx).toFloat().coerceIn(32f, maxBarPx)
        val label = if (chosen >= 1000.0) "${(chosen / 1000.0).toInt()} km" else "${chosen.toInt()} m"
        return widthPx to label
    }

    fun tileCountForZoom(z: Int): Int = 1 shl z
}

data class CachedTileLookup(
    val bitmap: ImageBitmap,
    val srcLeftFrac: Float = 0f,
    val srcTopFrac: Float = 0f,
    val srcSpanFrac: Float = 1f
)

/**
 * Multi-tier (RAM LruCache + app-private disk cache) real XYZ map tile loader using OkHttp.
 * Zero API keys required; falls back to parent cached tiles while zooming for zero white flashes.
 */
class MapTileRepository(context: Context) {

    private val cacheDir = File(context.cacheDir, "map_tiles_v1").apply { mkdirs() }

    private val memoryCache = object : LruCache<String, ImageBitmap>(140) {}
    private val inFlight = ConcurrentHashMap<String, Boolean>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun tileKey(style: MapBasemapStyle, z: Int, x: Int, y: Int): String =
        "${style.id}_${z}_${x}_${y}"

    fun getMemoryTile(style: MapBasemapStyle, z: Int, x: Int, y: Int): ImageBitmap? =
        memoryCache.get(tileKey(style, z, x, y))

    /**
     * Returns exact tile if in RAM, or a cropped quadrant of an already-cached parent tile
     * (up to 3 zoom levels up) so panning & zooming feel seamless with zero blank holes.
     */
    fun getTileOrParentFallback(style: MapBasemapStyle, z: Int, x: Int, y: Int): CachedTileLookup? {
        getMemoryTile(style, z, x, y)?.let { return CachedTileLookup(it) }
        var pz = z - 1
        var px = x / 2
        var py = y / 2
        var scale = 2
        while (pz >= 10 && scale <= 8) {
            val parentBmp = getMemoryTile(style, pz, px, py)
            if (parentBmp != null) {
                val dx = x - px * scale
                val dy = y - py * scale
                val span = 1f / scale.toFloat()
                return CachedTileLookup(
                    bitmap = parentBmp,
                    srcLeftFrac = dx * span,
                    srcTopFrac = dy * span,
                    srcSpanFrac = span
                )
            }
            pz--
            px /= 2
            py /= 2
            scale *= 2
        }
        return null
    }

    suspend fun loadTile(style: MapBasemapStyle, z: Int, x: Int, y: Int): ImageBitmap? {
        val key = tileKey(style, z, x, y)
        memoryCache.get(key)?.let { return it }

        if (inFlight.putIfAbsent(key, true) != null) return null

        return try {
            withContext(Dispatchers.IO) {
                val diskFile = File(cacheDir, "$key.png")
                if (diskFile.exists() && diskFile.length() > 100L) {
                    val bmp = BitmapFactory.decodeFile(diskFile.absolutePath)?.asImageBitmap()
                    if (bmp != null) {
                        memoryCache.put(key, bmp)
                        return@withContext bmp
                    }
                }

                val bytes = downloadTileBytes(style.primaryTileUrl(z, x, y))
                    ?: style.fallbackTileUrl(z, x, y)?.let { downloadTileBytes(it) }

                if (bytes != null && bytes.size > 100) {
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    if (decoded != null) {
                        memoryCache.put(key, decoded)
                        runCatching { diskFile.writeBytes(bytes) }
                        return@withContext decoded
                    }
                }
                null
            }
        } finally {
            inFlight.remove(key)
        }
    }

    private fun downloadTileBytes(url: String): ByteArray? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "XilonCivitasAI-Canicatti/2026 (Android; Municipal-Digital-Twin)")
            .header("Accept", "image/png,image/jpeg,image/*")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.bytes()
        }
    }.getOrNull()
}
