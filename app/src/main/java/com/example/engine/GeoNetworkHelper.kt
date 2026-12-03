package com.example.engine

import com.example.data.PlaceEntry
import com.example.model.RouteWaypoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

/**
 * Optional online helpers (Zero API keys, 100% graceful offline fallback):
 * 1. Nominatim (OpenStreetMap) global place search
 * 2. OSRM driving route snapping along real highways & roads
 */
object GeoNetworkHelper {

    private const val USER_AGENT = "GeoMotionStudio/1.0 (Android Map Video Studio)"

    suspend fun searchOnlinePlaces(query: String, limit: Int = 8): List<PlaceEntry> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = URL(
                "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&addressdetails=1&limit=${limit.coerceIn(1, 15)}"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext emptyList()
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val arr = JSONArray(body)
            val results = ArrayList<PlaceEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                val displayName = obj.optString("display_name")
                val shortName = obj.optString("name").ifBlank {
                    displayName.substringBefore(",").trim()
                }
                if (shortName.isBlank()) continue
                val address = obj.optJSONObject("address")
                val country = address?.optString("country")?.ifBlank { "" }
                    ?: displayName.substringAfterLast(",").trim().ifBlank { "World" }
                val type = obj.optString("type").ifBlank { obj.optString("category", "Place") }
                val zoom = when (type.lowercase()) {
                    "country", "administrative" -> 5.5f
                    "state", "region", "province" -> 7.8f
                    "city", "municipality", "county" -> 11.8f
                    "town", "suburb" -> 13.2f
                    "village", "hamlet", "neighbourhood" -> 14.5f
                    else -> 14.0f
                }
                val cat = type.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                results.add(
                    PlaceEntry(
                        nameEn = shortName,
                        nameBn = shortName,
                        country = country,
                        lat = lat.coerceIn(-85.0, 85.0),
                        lon = lon.coerceIn(-180.0, 180.0),
                        defaultZoom = zoom,
                        category = cat,
                        aliases = emptyList()
                    )
                )
            }
            results
        }.getOrElse { emptyList() }
    }

    /**
     * Fetches real driving road coordinates via public OSRM API for a sequence of stops.
     * Returns simplified intermediate RouteWaypoints (excluding the start & end stops).
     * Returns emptyList() gracefully if offline or if no drivable road exists between stops.
     */
    suspend fun fetchDrivingRouteWaypoints(
        stopsLatLon: List<Pair<Double, Double>>,
        maxWaypoints: Int = 44
    ): List<RouteWaypoint> = withContext(Dispatchers.IO) {
        if (stopsLatLon.size < 2) return@withContext emptyList()
        runCatching {
            val coordString = stopsLatLon.joinToString(";") { (lat, lon) ->
                "${"%.5f".format(lon)},${"%.5f".format(lat)}"
            }
            val url = URL(
                "https://router.project-osrm.org/route/v1/driving/$coordString?overview=full&geometries=geojson"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext emptyList()
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            if (root.optString("code") != "Ok") return@withContext emptyList()
            val routes = root.optJSONArray("routes") ?: return@withContext emptyList()
            if (routes.length() == 0) return@withContext emptyList()
            val geom = routes.optJSONObject(0)?.optJSONObject("geometry") ?: return@withContext emptyList()
            val coords = geom.optJSONArray("coordinates") ?: return@withContext emptyList()
            if (coords.length() < 3) return@withContext emptyList()

            val rawPts = ArrayList<Pair<Double, Double>>(coords.length())
            for (i in 0 until coords.length()) {
                val pair = coords.optJSONArray(i) ?: continue
                if (pair.length() < 2) continue
                val lon = pair.optDouble(0, Double.NaN)
                val lat = pair.optDouble(1, Double.NaN)
                if (!lat.isNaN() && !lon.isNaN()) {
                    rawPts.add(lat to lon)
                }
            }
            if (rawPts.size < 3) return@withContext emptyList()

            // Drop exact start & end stops and downsample smoothly
            val inner = rawPts.subList(1, rawPts.size - 1)
            val step = ((inner.size.toFloat() / maxWaypoints.coerceAtLeast(8)).toInt()).coerceAtLeast(1)
            val picked = ArrayList<RouteWaypoint>()
            for (i in inner.indices step step) {
                val (lat, lon) = inner[i]
                val prev = picked.lastOrNull()
                if (prev == null || abs(prev.lat - lat) > 0.0004 || abs(prev.lon - lon) > 0.0004) {
                    picked.add(RouteWaypoint(name = "", lat = lat, lon = lon))
                }
            }
            picked
        }.getOrElse { emptyList() }
    }
}
