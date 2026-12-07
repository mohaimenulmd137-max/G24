package com.example.data

import android.content.Context
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Vector world coastlines, rivers, AND highlightable country boundary polygons.
 * Loads survey-grade Natural Earth 1:10M multi-polygon borders from bundled binary asset
 * (`world_borders_50m.bin`) so borders track real Satellite & OSM map tiles 1:1.
 */
object WorldAtlasData {

    data class LandPolygon(
        val name: String,
        val points: FloatArray // interleaved [lon0, lat0, lon1, lat1, ...]
    )

    data class RiverLine(
        val name: String,
        val points: FloatArray
    )

    private val hqBorders = ConcurrentHashMap<String, List<FloatArray>>()
    @Volatile
    private var hqLoaded = false

    private val countryAliases = mapOf(
        "united states" to "united states of america",
        "usa" to "united states of america",
        "us" to "united states of america",
        "uae" to "united arab emirates",
        "dr congo" to "democratic republic of the congo",
        "drc" to "democratic republic of the congo",
        "congo" to "republic of the congo",
        "tanzania" to "united republic of tanzania",
        "czech republic" to "czechia",
        "serbia" to "republic of serbia",
        "east timor" to "timor-leste",
        "ivory coast" to "ivory coast",
        "cape verde" to "cabo verde",
        "burma" to "myanmar",
        "uk" to "united kingdom",
        "britain" to "united kingdom"
    )

    fun loadHighResBorders(context: Context) {
        if (hqLoaded) return
        runCatching {
            context.assets.open("world_borders_50m.bin").use { raw ->
                loadHighResBordersFromStream(raw)
            }
        }
    }

    fun loadHighResBordersFromStream(raw: java.io.InputStream) {
        if (hqLoaded) return
        synchronized(this) {
            if (hqLoaded) return
            runCatching {
                val dis = DataInputStream(BufferedInputStream(raw, 65536))
                val magic = ByteArray(4)
                dis.readFully(magic)
                if (String(magic, Charsets.US_ASCII) != "GM50") return
                val featureCount = dis.readInt()
                for (i in 0 until featureCount) {
                    val adminBytes = ByteArray(dis.readUnsignedShort())
                    dis.readFully(adminBytes)
                    val adminName = String(adminBytes, Charsets.UTF_8)

                    val aliasCount = dis.readUnsignedShort()
                    val aliases = ArrayList<String>(aliasCount)
                    for (a in 0 until aliasCount) {
                        val alBytes = ByteArray(dis.readUnsignedShort())
                        dis.readFully(alBytes)
                        aliases.add(String(alBytes, Charsets.UTF_8))
                    }

                    val ringCount = dis.readUnsignedShort()
                    val rings = ArrayList<FloatArray>(ringCount)
                    for (r in 0 until ringCount) {
                        val ptCount = dis.readInt()
                        val arr = FloatArray(ptCount * 2)
                        for (p in 0 until ptCount) {
                            arr[p * 2] = dis.readFloat()
                            arr[p * 2 + 1] = dis.readFloat()
                        }
                        rings.add(arr)
                    }

                    if (rings.isNotEmpty()) {
                        hqBorders[adminName.lowercase()] = rings
                        for (al in aliases) {
                            val key = al.lowercase()
                            if (!hqBorders.containsKey(key)) {
                                hqBorders[key] = rings
                            }
                        }
                    }
                }
                hqLoaded = true
            }
        }
    }

    fun findCountryRings(name: String?): List<FloatArray> {
        if (name.isNullOrBlank()) return emptyList()
        val lower = name.trim().lowercase()
        val canonical = countryAliases[lower] ?: lower
        if (hqLoaded) {
            hqBorders[canonical]?.let { return it }
            hqBorders[lower]?.let { return it }
        }
        val trimmed = name.trim()
        countryHighlights[trimmed]?.let { return listOf(it) }
        val key = countryHighlights.keys.firstOrNull { it.equals(trimmed, ignoreCase = true) }
        if (key != null) return listOf(countryHighlights.getValue(key))
        WorldCountryBorders.find(trimmed)?.let { return listOf(it) }
        return emptyList()
    }

    fun findCountryHighlight(name: String?): FloatArray? {
        return findCountryRings(name).firstOrNull()
    }

    /**
     * Computes a stable geographic center (lat, lon) for any country from its largest border ring
     * so per-country labels, pins, and buttons can be rendered and moved independently.
     */
    fun findCountryCenter(name: String?): Pair<Double, Double>? {
        val rings = findCountryRings(name)
        if (rings.isNotEmpty()) {
            // Use the ring with the greatest point count (mainland landmass)
            val main = rings.maxByOrNull { it.size } ?: rings.first()
            val ptCount = main.size / 2
            if (ptCount >= 1) {
                var minLon = Double.MAX_VALUE
                var maxLon = -Double.MAX_VALUE
                var minLat = Double.MAX_VALUE
                var maxLat = -Double.MAX_VALUE
                var prevLon = main[0].toDouble()
                for (i in 0 until ptCount) {
                    var step = main[i * 2].toDouble() - prevLon
                    while (step > 180.0) step -= 360.0
                    while (step < -180.0) step += 360.0
                    val uLon = if (i == 0) prevLon else prevLon + step
                    prevLon = uLon
                    val lat = main[i * 2 + 1].toDouble()
                    if (uLon < minLon) minLon = uLon
                    if (uLon > maxLon) maxLon = uLon
                    if (lat < minLat) minLat = lat
                    if (lat > maxLat) maxLat = lat
                }
                var cLon = (minLon + maxLon) * 0.5
                while (cLon > 180.0) cLon -= 360.0
                while (cLon < -180.0) cLon += 360.0
                val cLat = ((minLat + maxLat) * 0.5).coerceIn(-82.0, 82.0)
                return cLat to cLon
            }
        }
        val place = name?.let { WorldPlaces.searchPlaces(query = it, limit = 1).firstOrNull() }
        return place?.let { it.lat to it.lon }
    }

    val countryHighlights: Map<String, FloatArray> by lazy {
        mapOf(
            "Bangladesh" to floatArrayOf(
                88.05f, 26.63f, 88.90f, 26.35f, 89.80f, 26.00f, 90.60f, 25.18f,
                92.15f, 25.15f, 92.45f, 24.45f, 92.30f, 23.20f, 92.60f, 21.85f,
                92.32f, 20.85f, 91.95f, 21.45f, 91.55f, 22.35f, 90.70f, 22.30f,
                89.85f, 21.90f, 89.05f, 21.70f, 88.90f, 22.80f, 88.65f, 24.10f,
                88.15f, 24.65f, 88.45f, 25.55f
            ),
            "India" to floatArrayOf(
                68.2f, 23.7f, 70.5f, 27.0f, 74.5f, 32.5f, 77.5f, 35.4f, 80.2f, 31.0f,
                88.0f, 27.5f, 96.5f, 28.5f, 94.5f, 24.5f, 92.5f, 22.0f, 89.0f, 21.7f,
                84.5f, 19.0f, 80.3f, 13.0f, 77.5f, 8.1f, 74.5f, 15.0f, 72.8f, 19.0f,
                69.0f, 22.5f
            ),
            "Pakistan" to floatArrayOf(
                61.5f, 25.2f, 62.5f, 29.0f, 66.5f, 31.2f, 70.0f, 34.0f, 74.5f, 36.8f,
                77.5f, 35.4f, 74.5f, 32.5f, 70.5f, 27.0f, 68.2f, 23.7f, 66.5f, 24.8f
            ),
            "Nepal" to floatArrayOf(
                80.1f, 28.8f, 81.5f, 30.2f, 84.5f, 29.0f, 88.1f, 27.8f, 88.0f, 26.4f,
                84.5f, 27.4f, 81.0f, 28.0f
            ),
            "Bhutan" to floatArrayOf(
                88.8f, 27.2f, 89.5f, 28.1f, 91.6f, 27.9f, 92.1f, 27.0f, 90.2f, 26.7f, 88.9f, 26.8f
            ),
            "Sri Lanka" to floatArrayOf(
                79.8f, 9.7f, 81.8f, 7.8f, 81.2f, 6.1f, 79.7f, 7.2f
            ),
            "Myanmar" to floatArrayOf(
                92.3f, 21.0f, 93.2f, 24.0f, 97.5f, 28.2f, 99.5f, 24.0f, 100.8f, 20.5f,
                98.5f, 15.0f, 98.2f, 10.2f, 96.5f, 16.2f, 94.2f, 16.5f
            ),
            "China" to floatArrayOf(
                74.0f, 39.5f, 80.0f, 45.0f, 90.0f, 48.0f, 105.0f, 42.0f, 121.0f, 53.0f,
                134.5f, 48.0f, 129.0f, 42.0f, 122.0f, 37.0f, 121.5f, 31.0f, 118.0f, 24.5f,
                108.5f, 21.5f, 98.0f, 24.0f, 88.0f, 27.8f, 78.5f, 34.5f
            ),
            "Japan" to floatArrayOf(
                130.5f, 31.5f, 132.0f, 33.5f, 135.5f, 34.5f, 139.8f, 35.5f, 141.5f, 39.0f,
                145.0f, 43.5f, 141.5f, 45.0f, 139.5f, 41.0f, 136.5f, 37.0f, 132.5f, 34.5f
            ),
            "South Korea" to floatArrayOf(
                126.2f, 37.9f, 128.4f, 38.6f, 129.5f, 36.0f, 129.0f, 35.1f, 126.3f, 34.6f
            ),
            "Thailand" to floatArrayOf(
                98.0f, 19.5f, 101.0f, 19.5f, 105.5f, 15.2f, 102.5f, 12.2f, 100.3f, 13.5f,
                99.5f, 9.0f, 101.8f, 6.2f, 98.5f, 8.0f, 98.8f, 14.5f
            ),
            "Malaysia" to floatArrayOf(
                100.2f, 6.4f, 102.2f, 6.2f, 104.3f, 2.2f, 103.5f, 1.4f, 101.2f, 3.0f, 100.1f, 5.2f
            ),
            "Indonesia" to floatArrayOf(
                95.3f, 5.5f, 105.5f, -5.8f, 114.5f, -8.5f, 118.0f, -2.5f, 127.0f, -1.5f,
                140.8f, -2.6f, 140.8f, -8.5f, 115.0f, -8.8f, 105.0f, -6.5f, 98.5f, 1.5f
            ),
            "Vietnam" to floatArrayOf(
                102.5f, 22.5f, 107.8f, 21.5f, 109.3f, 13.0f, 106.8f, 10.5f, 104.8f, 8.6f,
                105.8f, 16.5f, 104.5f, 20.5f
            ),
            "Saudi Arabia" to floatArrayOf(
                34.9f, 29.3f, 39.0f, 31.8f, 44.5f, 29.2f, 50.0f, 28.5f, 51.5f, 24.2f,
                55.5f, 22.5f, 52.0f, 18.8f, 43.3f, 16.5f, 41.0f, 18.5f, 39.0f, 21.5f,
                36.0f, 26.5f
            ),
            "UAE" to floatArrayOf(
                51.6f, 24.1f, 54.4f, 24.5f, 56.3f, 25.6f, 56.2f, 24.2f, 55.2f, 22.8f, 52.5f, 23.0f
            ),
            "Qatar" to floatArrayOf(
                50.75f, 25.8f, 51.25f, 26.15f, 51.6f, 25.3f, 51.3f, 24.55f, 50.8f, 24.75f
            ),
            "Oman" to floatArrayOf(
                55.2f, 24.2f, 59.8f, 22.5f, 57.5f, 19.0f, 53.0f, 16.7f, 52.0f, 19.0f, 55.5f, 22.4f
            ),
            "Iran" to floatArrayOf(
                44.2f, 39.5f, 48.5f, 38.5f, 54.0f, 37.0f, 61.0f, 36.5f, 61.5f, 25.3f,
                56.5f, 27.1f, 50.2f, 30.0f, 46.0f, 33.5f
            ),
            "Turkey" to floatArrayOf(
                26.5f, 40.5f, 36.0f, 41.5f, 44.5f, 39.8f, 44.0f, 37.2f, 36.2f, 36.2f,
                29.0f, 36.6f, 27.0f, 38.5f
            ),
            "Egypt" to floatArrayOf(
                25.0f, 31.5f, 34.2f, 31.2f, 35.5f, 27.5f, 36.8f, 22.0f, 25.0f, 22.0f
            ),
            "Morocco" to floatArrayOf(
                -5.8f, 35.8f, -1.8f, 35.0f, -1.2f, 32.0f, -8.5f, 27.8f, -13.0f, 27.5f, -9.6f, 30.4f, -7.6f, 33.6f
            ),
            "South Africa" to floatArrayOf(
                16.5f, -28.6f, 22.0f, -24.5f, 31.2f, -22.2f, 32.8f, -26.8f, 28.0f, -33.0f,
                20.0f, -34.8f, 18.3f, -34.0f, 17.0f, -30.5f
            ),
            "United Kingdom" to floatArrayOf(
                -5.5f, 50.1f, -1.5f, 50.8f, 1.7f, 52.5f, -1.0f, 54.5f, -2.0f, 57.6f,
                -5.5f, 58.4f, -6.2f, 56.0f, -3.5f, 54.0f, -5.0f, 51.6f
            ),
            "France" to floatArrayOf(
                -4.5f, 48.4f, 2.0f, 51.0f, 7.8f, 49.0f, 7.2f, 44.0f, 3.0f, 42.5f,
                -1.8f, 43.4f, -1.2f, 46.5f
            ),
            "Germany" to floatArrayOf(
                6.0f, 51.0f, 8.6f, 54.8f, 14.2f, 53.8f, 14.8f, 50.9f, 13.0f, 47.6f,
                7.6f, 47.6f, 6.2f, 49.5f
            ),
            "Italy" to floatArrayOf(
                7.0f, 45.8f, 13.7f, 46.5f, 13.8f, 44.0f, 18.4f, 40.1f, 15.8f, 38.0f,
                12.5f, 41.5f, 9.5f, 44.2f
            ),
            "Spain" to floatArrayOf(
                -9.2f, 43.0f, -1.8f, 43.4f, 3.2f, 42.3f, -0.5f, 38.0f, -5.6f, 36.0f, -7.4f, 37.2f, -7.2f, 41.8f
            ),
            "Switzerland" to floatArrayOf(
                6.0f, 46.2f, 7.5f, 47.6f, 10.4f, 46.9f, 10.1f, 46.2f, 7.8f, 45.9f
            ),
            "Greece" to floatArrayOf(
                20.0f, 39.8f, 26.2f, 41.5f, 24.5f, 38.0f, 22.8f, 36.5f, 21.3f, 37.6f
            ),
            "Russia" to floatArrayOf(
                29.0f, 60.0f, 45.0f, 67.0f, 75.0f, 73.0f, 105.0f, 77.0f, 140.0f, 72.0f,
                178.0f, 66.0f, 160.0f, 59.0f, 135.0f, 44.0f, 115.0f, 50.0f, 80.0f, 54.0f,
                50.0f, 51.0f, 38.0f, 47.0f, 32.0f, 54.0f
            ),
            "Ukraine" to floatArrayOf(
                22.2f, 48.2f, 24.0f, 51.5f, 33.0f, 52.3f, 40.1f, 49.5f, 36.5f, 45.0f, 30.0f, 46.0f
            ),
            "United States" to floatArrayOf(
                -124.5f, 48.4f, -95.0f, 49.0f, -83.0f, 46.0f, -67.0f, 45.0f, -70.0f, 41.8f,
                -75.5f, 36.0f, -80.5f, 25.2f, -83.0f, 29.5f, -97.2f, 26.0f, -106.5f, 31.8f,
                -117.1f, 32.5f, -122.5f, 37.8f, -124.5f, 42.0f
            ),
            "Canada" to floatArrayOf(
                -141.0f, 69.5f, -120.0f, 70.0f, -95.0f, 74.0f, -64.0f, 60.0f, -55.6f, 52.0f,
                -67.0f, 45.0f, -83.0f, 46.0f, -95.0f, 49.0f, -123.0f, 49.0f, -133.0f, 55.0f, -141.0f, 60.2f
            ),
            "Brazil" to floatArrayOf(
                -73.0f, -7.5f, -60.0f, 4.5f, -50.0f, 1.5f, -35.0f, -6.0f, -38.5f, -14.0f,
                -41.0f, -22.0f, -53.5f, -33.5f, -58.0f, -27.5f, -65.0f, -15.0f
            ),
            "Australia" to floatArrayOf(
                114.0f, -22.0f, 122.0f, -17.0f, 130.5f, -12.0f, 136.5f, -12.5f, 142.5f, -10.8f,
                153.5f, -27.5f, 150.0f, -37.5f, 138.0f, -35.5f, 124.0f, -33.5f, 115.0f, -34.2f
            ),
            "New Zealand" to floatArrayOf(
                166.5f, -46.2f, 173.5f, -41.5f, 178.5f, -37.5f, 174.5f, -34.5f, 172.0f, -41.0f, 167.0f, -45.0f
            )
        )
    }

    val landPolygons: List<LandPolygon> by lazy {
        listOf(
            LandPolygon(
                "North America",
                floatArrayOf(
                    -168f, 65f, -162f, 70f, -140f, 70f, -125f, 71f, -110f, 74f, -95f, 74f,
                    -82f, 70f, -79f, 63f, -64f, 60f, -55f, 52f, -60f, 46f, -67f, 45f,
                    -70f, 42f, -75f, 38f, -80f, 32f, -81f, 25f, -83f, 28f, -89f, 30f,
                    -97f, 26f, -96f, 19f, -90f, 21f, -87f, 21f, -88f, 16f, -83f, 14f,
                    -83f, 10f, -78f, 8f, -80f, 7f, -85f, 10f, -92f, 14f, -105f, 19f,
                    -110f, 24f, -114f, 31f, -117f, 32f, -122f, 37f, -124f, 42f, -124f, 48f,
                    -130f, 54f, -138f, 59f, -150f, 60f, -162f, 55f, -166f, 60f
                )
            ),
            LandPolygon(
                "Greenland",
                floatArrayOf(
                    -52f, 60f, -43f, 60f, -34f, 68f, -20f, 74f, -18f, 81f, -35f, 83f,
                    -55f, 82f, -68f, 77f, -56f, 71f, -52f, 65f
                )
            ),
            LandPolygon(
                "South America",
                floatArrayOf(
                    -78f, 9f, -72f, 12f, -62f, 10.5f, -52f, 4f, -49f, 0f, -42f, -3f,
                    -35f, -6f, -38f, -13f, -40f, -21f, -46f, -24f, -50f, -30f, -54f, -34f,
                    -58f, -38f, -64f, -42f, -67f, -48f, -68f, -54f, -72f, -54f, -75f, -46f,
                    -73f, -38f, -71f, -30f, -70f, -18f, -77f, -12f, -81f, -5f, -79f, 2f
                )
            ),
            LandPolygon(
                "United Kingdom",
                floatArrayOf(
                    -5.5f, 50.1f, -1.5f, 50.8f, 1.7f, 52.5f, -1.0f, 54.5f, -2.0f, 57.6f,
                    -5.5f, 58.4f, -6.2f, 56.0f, -3.5f, 54.0f, -5.0f, 51.6f
                )
            ),
            LandPolygon(
                "Europe",
                floatArrayOf(
                    -9.3f, 37.0f, -9.0f, 43.0f, -2.0f, 43.4f, -4.5f, 48.4f, 2.0f, 51.0f,
                    8.5f, 54.0f, 10.0f, 57.5f, 14.0f, 54.0f, 21.0f, 55.5f, 24.0f, 57.5f,
                    28.0f, 60.0f, 32.0f, 64.0f, 42.0f, 66.0f, 58.0f, 68.0f, 60.0f, 55.0f,
                    48.0f, 46.0f, 40.0f, 43.0f, 36.0f, 45.0f, 30.0f, 46.0f, 29.0f, 41.5f,
                    26.0f, 40.5f, 23.5f, 38.0f, 22.0f, 36.5f, 20.0f, 39.5f, 16.0f, 43.0f,
                    14.0f, 45.5f, 18.0f, 40.0f, 15.8f, 38.0f, 12.5f, 41.5f, 9.5f, 44.0f,
                    4.0f, 43.2f, 3.0f, 42.0f, -0.5f, 38.0f, -5.5f, 36.0f
                )
            ),
            LandPolygon(
                "Scandinavia",
                floatArrayOf(
                    5.0f, 59.0f, 10.5f, 59.5f, 13.0f, 56.0f, 18.5f, 59.5f, 21.0f, 65.0f,
                    28.0f, 70.5f, 20.0f, 70.0f, 12.0f, 66.0f, 6.0f, 62.5f
                )
            ),
            LandPolygon(
                "Africa",
                floatArrayOf(
                    -17.5f, 14.7f, -16.0f, 21.0f, -10.0f, 30.0f, -6.0f, 35.8f, 3.0f, 36.8f,
                    10.5f, 37.2f, 15.0f, 32.5f, 25.0f, 31.5f, 32.5f, 31.2f, 35.0f, 26.0f,
                    40.0f, 16.0f, 43.3f, 12.6f, 51.3f, 11.9f, 48.0f, 4.0f, 41.0f, -2.0f,
                    40.5f, -11.0f, 35.0f, -20.0f, 32.8f, -26.0f, 28.0f, -33.0f, 20.0f, -34.8f,
                    18.3f, -34.0f, 15.0f, -26.0f, 12.0f, -16.0f, 12.3f, -6.0f, 9.3f, 3.8f,
                    3.0f, 6.4f, -4.0f, 5.2f, -11.0f, 6.5f, -16.0f, 11.5f
                )
            ),
            LandPolygon(
                "Madagascar",
                floatArrayOf(44.0f, -25.0f, 47.5f, -25.0f, 50.2f, -15.5f, 49.2f, -12.0f, 44.5f, -17.5f)
            ),
            LandPolygon(
                "Asia",
                floatArrayOf(
                    26.5f, 40.5f, 36.0f, 41.5f, 41.0f, 41.5f, 40.0f, 46.0f, 50.0f, 46.5f,
                    55.0f, 55.0f, 60.0f, 68.0f, 75.0f, 73.0f, 104.0f, 77.0f, 130.0f, 72.0f,
                    160.0f, 70.0f, 178.0f, 66.0f, 162.0f, 59.0f, 156.0f, 51.0f, 142.0f, 53.0f,
                    136.0f, 44.0f, 129.0f, 40.0f, 129.0f, 35.0f, 126.5f, 37.5f, 124.0f, 40.0f,
                    118.0f, 39.0f, 122.0f, 32.0f, 120.0f, 25.0f, 114.0f, 22.3f, 108.0f, 21.5f,
                    109.2f, 12.0f, 105.0f, 8.6f, 100.5f, 13.5f, 103.8f, 1.3f, 100.2f, 5.5f,
                    98.0f, 10.0f, 96.5f, 16.5f, 92.3f, 20.8f, 91.5f, 22.3f, 89.2f, 21.7f,
                    87.0f, 21.5f, 84.5f, 19.0f, 80.3f, 13.0f, 77.5f, 8.1f, 74.5f, 15.0f,
                    72.8f, 19.0f, 69.0f, 22.5f, 67.0f, 24.8f, 61.5f, 25.2f, 56.5f, 26.5f,
                    50.0f, 29.5f, 52.0f, 24.5f, 59.8f, 22.5f, 54.0f, 17.0f, 45.0f, 12.8f,
                    43.5f, 13.0f, 39.0f, 21.5f, 35.0f, 29.5f, 34.5f, 31.5f, 36.0f, 36.5f,
                    27.0f, 36.5f
                )
            ),
            LandPolygon(
                "Sri Lanka",
                floatArrayOf(79.8f, 9.7f, 81.8f, 7.8f, 81.2f, 6.1f, 79.7f, 7.2f)
            ),
            LandPolygon(
                "Japan",
                floatArrayOf(
                    130.5f, 31.5f, 132.0f, 33.5f, 135.5f, 34.5f, 139.8f, 35.5f, 141.5f, 39.0f,
                    145.0f, 43.5f, 141.5f, 45.0f, 139.5f, 41.0f, 136.5f, 37.0f, 132.5f, 34.5f
                )
            ),
            LandPolygon(
                "Australia",
                floatArrayOf(
                    114.0f, -22.0f, 122.0f, -17.0f, 130.5f, -12.0f, 136.5f, -12.5f, 136.0f, -15.5f,
                    141.0f, -17.5f, 142.5f, -10.8f, 146.0f, -18.0f, 153.5f, -27.5f, 150.0f, -37.5f,
                    144.5f, -38.5f, 138.0f, -35.5f, 132.0f, -32.0f, 124.0f, -33.5f, 115.0f, -34.2f,
                    113.5f, -26.0f
                )
            ),
            LandPolygon(
                "New Zealand",
                floatArrayOf(166.5f, -46.2f, 173.5f, -41.5f, 178.5f, -37.5f, 174.5f, -34.5f, 172.0f, -41.0f, 167.0f, -45.0f)
            )
        )
    }

    val regionalBorders: List<RiverLine> by lazy {
        listOf(
            RiverLine("Bangladesh", countryHighlights["Bangladesh"]!!)
        )
    }
}
