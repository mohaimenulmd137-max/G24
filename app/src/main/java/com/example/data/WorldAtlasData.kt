package com.example.data

/**
 * Self-contained vector world coastlines, major landmasses, and iconic rivers.
 * Coordinates are (longitude, latitude) pairs in WGS84 degrees.
 * Zero external API or internet dependency.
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

    val landPolygons: List<LandPolygon> by lazy {
        listOf(
            // North America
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
            // Greenland
            LandPolygon(
                "Greenland",
                floatArrayOf(
                    -52f, 60f, -43f, 60f, -34f, 68f, -20f, 74f, -18f, 81f, -35f, 83f,
                    -55f, 82f, -68f, 77f, -56f, 71f, -52f, 65f
                )
            ),
            // Cuba & Caribbean
            LandPolygon(
                "Cuba",
                floatArrayOf(-84.5f, 22f, -80f, 23f, -74.5f, 20.5f, -77f, 19.8f, -82f, 21.5f)
            ),
            // South America
            LandPolygon(
                "South America",
                floatArrayOf(
                    -78f, 9f, -72f, 12f, -62f, 10.5f, -52f, 4f, -49f, 0f, -42f, -3f,
                    -35f, -6f, -38f, -13f, -40f, -21f, -46f, -24f, -50f, -30f, -54f, -34f,
                    -58f, -38f, -64f, -42f, -67f, -48f, -68f, -54f, -72f, -54f, -75f, -46f,
                    -73f, -38f, -71f, -30f, -70f, -18f, -77f, -12f, -81f, -5f, -79f, 2f
                )
            ),
            // Great Britain & Ireland
            LandPolygon(
                "United Kingdom",
                floatArrayOf(
                    -5.5f, 50.1f, -1.5f, 50.8f, 1.7f, 52.5f, -1.0f, 54.5f, -2.0f, 57.6f,
                    -5.5f, 58.4f, -6.2f, 56.0f, -3.5f, 54.0f, -5.0f, 51.6f
                )
            ),
            LandPolygon(
                "Ireland",
                floatArrayOf(-10.2f, 51.6f, -6.2f, 52.2f, -5.8f, 54.8f, -8.5f, 55.2f, -10.0f, 53.5f)
            ),
            // Continental Europe & Iberia & Italy & Balkans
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
            // Scandinavia
            LandPolygon(
                "Scandinavia",
                floatArrayOf(
                    5.0f, 59.0f, 10.5f, 59.5f, 13.0f, 56.0f, 18.5f, 59.5f, 21.0f, 65.0f,
                    28.0f, 70.5f, 20.0f, 70.0f, 12.0f, 66.0f, 6.0f, 62.5f
                )
            ),
            // Iceland
            LandPolygon(
                "Iceland",
                floatArrayOf(-24.0f, 64.0f, -14.0f, 64.5f, -15.0f, 66.4f, -23.0f, 66.2f)
            ),
            // Africa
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
            // Madagascar
            LandPolygon(
                "Madagascar",
                floatArrayOf(44.0f, -25.0f, 47.5f, -25.0f, 50.2f, -15.5f, 49.2f, -12.0f, 44.5f, -17.5f)
            ),
            // Asia, Middle East, India, Bangladesh, Indochina, East Asia, Siberia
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
            // Sri Lanka
            LandPolygon(
                "Sri Lanka",
                floatArrayOf(79.8f, 9.7f, 81.8f, 7.8f, 81.2f, 6.1f, 79.7f, 7.2f)
            ),
            // Japan
            LandPolygon(
                "Japan",
                floatArrayOf(
                    130.5f, 31.5f, 132.0f, 33.5f, 135.5f, 34.5f, 139.8f, 35.5f, 141.5f, 39.0f,
                    145.0f, 43.5f, 141.5f, 45.0f, 139.5f, 41.0f, 136.5f, 37.0f, 132.5f, 34.5f
                )
            ),
            // Taiwan
            LandPolygon(
                "Taiwan",
                floatArrayOf(120.2f, 22.0f, 121.5f, 22.8f, 121.9f, 25.1f, 120.5f, 24.5f)
            ),
            // Philippines
            LandPolygon(
                "Philippines",
                floatArrayOf(
                    120.0f, 14.5f, 122.2f, 18.2f, 124.0f, 13.0f, 126.2f, 7.0f, 122.0f, 6.8f,
                    121.0f, 12.0f
                )
            ),
            // Indonesia (Sumatra, Java, Borneo, Sulawesi)
            LandPolygon(
                "Sumatra & Java",
                floatArrayOf(
                    95.3f, 5.5f, 99.5f, 3.0f, 105.8f, -5.8f, 114.4f, -8.5f, 114.0f, -7.0f,
                    106.0f, -6.0f, 102.0f, -1.0f, 97.5f, 3.5f
                )
            ),
            LandPolygon(
                "Borneo",
                floatArrayOf(109.0f, -3.0f, 116.5f, -3.5f, 118.8f, 5.0f, 115.0f, 6.8f, 110.0f, 1.5f)
            ),
            // Australia
            LandPolygon(
                "Australia",
                floatArrayOf(
                    114.0f, -22.0f, 122.0f, -17.0f, 130.5f, -12.0f, 136.5f, -12.5f, 136.0f, -15.5f,
                    141.0f, -17.5f, 142.5f, -10.8f, 146.0f, -18.0f, 153.5f, -27.5f, 150.0f, -37.5f,
                    144.5f, -38.5f, 138.0f, -35.5f, 132.0f, -32.0f, 124.0f, -33.5f, 115.0f, -34.2f,
                    113.5f, -26.0f
                )
            ),
            // New Zealand
            LandPolygon(
                "New Zealand",
                floatArrayOf(166.5f, -46.2f, 173.5f, -41.5f, 178.5f, -37.5f, 174.5f, -34.5f, 172.0f, -41.0f, 167.0f, -45.0f)
            ),
            // Antarctica ribbon
            LandPolygon(
                "Antarctica",
                floatArrayOf(
                    -180f, -78f, -120f, -74f, -60f, -64f, -30f, -76f, 30f, -70f,
                    90f, -67f, 150f, -71f, 180f, -78f, 180f, -85f, -180f, -85f
                )
            )
        )
    }

    // Highlight border detail for Bangladesh & South Asia delta
    val regionalBorders: List<RiverLine> by lazy {
        listOf(
            // Bangladesh approximate national boundary highlight
            RiverLine(
                "Bangladesh Border",
                floatArrayOf(
                    88.05f, 26.63f, 88.90f, 26.35f, 89.80f, 26.00f, 90.60f, 25.18f,
                    92.15f, 25.15f, 92.45f, 24.45f, 92.30f, 23.20f, 92.60f, 21.85f,
                    92.32f, 20.85f, 91.95f, 21.45f, 91.55f, 22.35f, 90.70f, 22.30f,
                    89.85f, 21.90f, 89.05f, 21.70f, 88.90f, 22.80f, 88.65f, 24.10f,
                    88.15f, 24.65f, 88.45f, 25.55f, 88.05f, 26.63f
                )
            ),
            // Padma-Jamuna-Meghna River System
            RiverLine(
                "Padma & Jamuna",
                floatArrayOf(
                    89.70f, 26.05f, 89.75f, 24.90f, 89.78f, 23.85f, 90.40f, 23.45f, 90.75f, 22.75f
                )
            ),
            // Nile River
            RiverLine(
                "Nile",
                floatArrayOf(32.5f, 15.6f, 32.8f, 21.0f, 31.2f, 27.0f, 31.2f, 30.1f, 30.9f, 31.5f)
            ),
            // Amazon River
            RiverLine(
                "Amazon",
                floatArrayOf(-73.2f, -3.7f, -66.0f, -3.1f, -60.0f, -3.1f, -54.5f, -2.2f, -49.5f, -0.5f)
            ),
            // US-Canada Border
            RiverLine(
                "US-Canada",
                floatArrayOf(-123.0f, 49.0f, -95.0f, 49.0f, -84.0f, 46.5f, -75.0f, 45.0f, -67.0f, 45.0f)
            )
        )
    }
}
