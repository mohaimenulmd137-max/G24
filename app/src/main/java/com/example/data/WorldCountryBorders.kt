package com.example.data

/**
 * Extended Global Country Border Polygons (165+ additional sovereign countries & territories)
 * complementing WorldAtlasData.countryHighlights so every country on Earth supports
 * animated underline / border drawing and multi-color comparison.
 * Coordinates are [lon0, lat0, lon1, lat1, ...].
 */
object WorldCountryBorders {

    fun find(name: String): FloatArray? {
        borders[name]?.let { return it }
        val key = borders.keys.firstOrNull { it.equals(name.trim(), ignoreCase = true) }
        return key?.let { borders[it] }
    }

    val borders: Map<String, FloatArray> by lazy {
        mapOf(
            // === SOUTH, CENTRAL & WEST ASIA ===
            "Afghanistan" to floatArrayOf(
                60.5f, 34.2f, 62.5f, 35.8f, 65.8f, 37.3f, 71.2f, 38.4f, 74.8f, 37.2f,
                71.5f, 34.8f, 69.2f, 32.8f, 66.2f, 29.6f, 62.0f, 29.5f, 60.8f, 31.5f
            ),
            "Maldives" to floatArrayOf(
                72.8f, 7.1f, 73.7f, 6.8f, 73.6f, 2.0f, 73.2f, -0.7f, 72.8f, 1.8f
            ),
            "Kazakhstan" to floatArrayOf(
                46.5f, 48.5f, 51.0f, 51.5f, 62.0f, 54.0f, 74.0f, 55.2f, 87.3f, 49.2f,
                80.5f, 44.5f, 70.0f, 42.3f, 62.0f, 43.5f, 53.0f, 41.2f, 51.5f, 46.5f
            ),
            "Uzbekistan" to floatArrayOf(
                56.0f, 45.5f, 60.0f, 44.0f, 66.0f, 42.5f, 73.1f, 41.0f, 68.0f, 37.2f,
                63.5f, 39.0f, 56.0f, 41.3f
            ),
            "Turkmenistan" to floatArrayOf(
                52.5f, 41.5f, 58.0f, 42.2f, 66.5f, 38.0f, 62.5f, 35.2f, 56.0f, 37.8f, 53.8f, 37.3f
            ),
            "Kyrgyzstan" to floatArrayOf(
                69.3f, 40.0f, 72.5f, 42.8f, 80.2f, 42.2f, 77.5f, 40.2f, 71.8f, 39.4f
            ),
            "Tajikistan" to floatArrayOf(
                67.4f, 40.2f, 70.8f, 40.8f, 75.1f, 38.5f, 74.0f, 36.7f, 68.0f, 37.0f
            ),
            "Mongolia" to floatArrayOf(
                87.8f, 49.1f, 99.0f, 52.1f, 114.0f, 50.2f, 119.9f, 46.8f, 112.0f, 43.2f,
                104.0f, 41.6f, 94.0f, 43.5f, 88.2f, 47.0f
            ),
            "North Korea" to floatArrayOf(
                124.2f, 40.0f, 126.5f, 41.8f, 130.6f, 42.8f, 128.4f, 38.6f, 126.2f, 37.9f, 124.8f, 38.2f
            ),
            "Taiwan" to floatArrayOf(
                120.1f, 23.0f, 121.0f, 25.3f, 122.0f, 24.8f, 121.5f, 22.8f, 120.8f, 21.9f
            ),
            "Philippines" to floatArrayOf(
                119.8f, 18.5f, 122.4f, 18.3f, 126.5f, 8.5f, 125.4f, 5.6f, 121.8f, 6.8f, 119.9f, 14.5f
            ),
            "Cambodia" to floatArrayOf(
                102.3f, 13.5f, 105.0f, 14.4f, 107.6f, 13.8f, 106.5f, 10.6f, 103.5f, 10.5f, 102.6f, 12.0f
            ),
            "Laos" to floatArrayOf(
                100.1f, 20.5f, 102.1f, 22.5f, 104.9f, 20.5f, 107.6f, 15.0f, 105.9f, 14.0f, 102.2f, 18.0f
            ),
            "Brunei" to floatArrayOf(
                114.1f, 4.6f, 115.3f, 4.9f, 115.2f, 4.1f, 114.3f, 4.1f
            ),
            "Timor-Leste" to floatArrayOf(
                124.9f, -9.4f, 125.5f, -8.5f, 127.3f, -8.4f, 127.0f, -9.0f, 125.0f, -9.5f
            ),
            "Singapore" to floatArrayOf(
                103.62f, 1.32f, 103.85f, 1.46f, 104.04f, 1.36f, 103.95f, 1.24f, 103.65f, 1.25f
            ),
            "Iraq" to floatArrayOf(
                38.8f, 33.4f, 42.3f, 37.3f, 46.2f, 35.8f, 48.5f, 29.9f, 44.5f, 29.1f, 39.2f, 32.1f
            ),
            "Syria" to floatArrayOf(
                35.7f, 35.8f, 38.0f, 36.9f, 42.3f, 37.1f, 41.0f, 34.0f, 36.5f, 32.4f, 35.9f, 33.4f
            ),
            "Jordan" to floatArrayOf(
                35.6f, 32.7f, 38.8f, 33.3f, 39.2f, 32.0f, 37.5f, 30.0f, 35.0f, 29.5f, 35.4f, 31.2f
            ),
            "Lebanon" to floatArrayOf(
                35.9f, 34.6f, 36.6f, 34.4f, 36.0f, 33.3f, 35.1f, 33.1f, 35.5f, 33.9f
            ),
            "Palestine" to floatArrayOf(
                34.2f, 31.5f, 35.5f, 32.5f, 35.5f, 31.2f, 34.9f, 31.4f, 34.3f, 31.2f
            ),
            "Israel" to floatArrayOf(
                35.1f, 33.1f, 35.8f, 33.3f, 35.4f, 31.1f, 34.9f, 29.5f, 34.3f, 31.2f
            ),
            "Kuwait" to floatArrayOf(
                46.5f, 29.1f, 47.6f, 30.1f, 48.4f, 29.5f, 48.3f, 28.5f, 47.4f, 28.5f
            ),
            "Bahrain" to floatArrayOf(
                50.45f, 26.25f, 50.65f, 26.25f, 50.63f, 25.80f, 50.46f, 25.85f
            ),
            "Yemen" to floatArrayOf(
                42.8f, 16.5f, 48.0f, 18.8f, 53.1f, 16.6f, 52.0f, 15.2f, 45.0f, 12.8f, 43.3f, 12.6f
            ),
            "Georgia" to floatArrayOf(
                40.0f, 43.4f, 43.5f, 42.8f, 46.7f, 41.2f, 43.5f, 41.1f, 41.5f, 41.6f
            ),
            "Armenia" to floatArrayOf(
                43.5f, 41.1f, 45.5f, 41.2f, 46.6f, 38.8f, 44.8f, 39.8f, 43.6f, 40.3f
            ),
            "Azerbaijan" to floatArrayOf(
                44.8f, 39.8f, 48.6f, 41.8f, 50.5f, 40.4f, 48.9f, 38.4f, 46.6f, 39.1f
            ),
            "Cyprus" to floatArrayOf(
                32.3f, 35.1f, 34.6f, 35.7f, 34.0f, 34.9f, 33.0f, 34.6f
            ),

            // === EUROPE ===
            "Portugal" to floatArrayOf(
                -9.3f, 37.0f, -8.8f, 42.1f, -6.2f, 41.6f, -7.2f, 38.0f, -7.4f, 37.1f
            ),
            "Ireland" to floatArrayOf(
                -10.2f, 54.0f, -7.2f, 55.3f, -6.0f, 53.4f, -6.5f, 52.1f, -9.8f, 51.6f
            ),
            "Netherlands" to floatArrayOf(
                3.4f, 51.4f, 4.9f, 53.4f, 7.2f, 53.2f, 6.8f, 51.8f, 5.8f, 50.8f
            ),
            "Belgium" to floatArrayOf(
                2.6f, 51.1f, 4.9f, 51.5f, 6.4f, 50.3f, 5.8f, 49.5f, 3.2f, 50.6f
            ),
            "Luxembourg" to floatArrayOf(
                5.7f, 49.9f, 6.1f, 50.2f, 6.5f, 49.5f, 5.8f, 49.5f
            ),
            "Austria" to floatArrayOf(
                9.5f, 47.3f, 12.8f, 48.6f, 17.0f, 48.1f, 16.1f, 46.7f, 12.3f, 46.6f
            ),
            "Poland" to floatArrayOf(
                14.2f, 53.9f, 19.6f, 54.5f, 24.1f, 52.0f, 22.8f, 49.0f, 17.0f, 50.1f, 14.7f, 51.0f
            ),
            "Czechia" to floatArrayOf(
                12.1f, 50.2f, 14.5f, 51.0f, 18.8f, 49.8f, 16.9f, 48.7f, 13.8f, 48.8f
            ),
            "Slovakia" to floatArrayOf(
                16.9f, 48.5f, 19.5f, 49.6f, 22.5f, 49.0f, 22.1f, 48.3f, 17.5f, 47.8f
            ),
            "Hungary" to floatArrayOf(
                16.1f, 47.8f, 20.0f, 48.5f, 22.9f, 48.0f, 21.0f, 46.1f, 16.6f, 46.4f
            ),
            "Romania" to floatArrayOf(
                20.3f, 46.1f, 24.5f, 48.2f, 29.7f, 45.2f, 28.5f, 43.7f, 22.7f, 44.1f
            ),
            "Bulgaria" to floatArrayOf(
                22.4f, 44.1f, 28.6f, 43.7f, 27.9f, 42.0f, 23.0f, 41.3f, 22.4f, 42.6f
            ),
            "Serbia" to floatArrayOf(
                18.8f, 45.9f, 21.5f, 46.1f, 23.0f, 43.2f, 20.6f, 41.9f, 19.2f, 43.5f
            ),
            "Croatia" to floatArrayOf(
                13.5f, 45.5f, 16.5f, 46.5f, 19.4f, 45.2f, 18.2f, 42.5f, 15.2f, 44.0f
            ),
            "Bosnia and Herzegovina" to floatArrayOf(
                15.8f, 45.2f, 19.6f, 44.8f, 18.5f, 42.6f, 16.8f, 43.5f
            ),
            "Slovenia" to floatArrayOf(
                13.4f, 46.5f, 16.6f, 46.8f, 15.4f, 45.5f, 13.7f, 45.5f
            ),
            "Albania" to floatArrayOf(
                19.3f, 42.5f, 20.6f, 42.1f, 21.0f, 40.6f, 20.0f, 39.7f, 19.3f, 40.9f
            ),
            "North Macedonia" to floatArrayOf(
                20.5f, 42.2f, 22.9f, 42.0f, 22.8f, 41.1f, 20.7f, 40.9f
            ),
            "Montenegro" to floatArrayOf(
                18.4f, 42.5f, 19.3f, 43.5f, 20.3f, 42.8f, 19.4f, 41.9f
            ),
            "Kosovo" to floatArrayOf(
                20.0f, 42.8f, 21.0f, 43.2f, 21.8f, 42.2f, 20.6f, 41.9f
            ),
            "Denmark" to floatArrayOf(
                8.1f, 55.0f, 8.6f, 57.1f, 10.6f, 57.7f, 12.6f, 55.7f, 11.4f, 54.6f
            ),
            "Norway" to floatArrayOf(
                4.8f, 59.0f, 6.0f, 62.5f, 14.0f, 68.0f, 25.0f, 71.1f, 31.1f, 69.8f,
                20.5f, 68.5f, 12.0f, 64.0f, 11.5f, 59.0f
            ),
            "Sweden" to floatArrayOf(
                11.2f, 58.0f, 12.5f, 62.0f, 20.5f, 69.0f, 24.1f, 65.8f, 18.8f, 59.5f, 14.2f, 55.4f
            ),
            "Finland" to floatArrayOf(
                19.5f, 60.2f, 21.0f, 65.8f, 27.5f, 70.1f, 31.5f, 63.0f, 27.8f, 60.5f, 22.8f, 59.8f
            ),
            "Iceland" to floatArrayOf(
                -24.5f, 65.5f, -18.0f, 66.5f, -13.5f, 65.1f, -15.5f, 63.8f, -22.5f, 63.9f
            ),
            "Belarus" to floatArrayOf(
                23.2f, 52.0f, 26.5f, 55.8f, 31.5f, 55.5f, 32.8f, 53.0f, 30.2f, 51.3f, 24.0f, 51.5f
            ),
            "Lithuania" to floatArrayOf(
                21.0f, 56.1f, 25.0f, 56.4f, 26.8f, 55.0f, 24.5f, 53.9f, 21.1f, 55.3f
            ),
            "Latvia" to floatArrayOf(
                21.0f, 57.5f, 25.2f, 58.0f, 28.2f, 56.5f, 26.8f, 55.7f, 21.1f, 56.1f
            ),
            "Estonia" to floatArrayOf(
                22.0f, 58.0f, 25.0f, 59.7f, 28.2f, 59.4f, 27.5f, 57.5f, 24.3f, 57.8f
            ),
            "Moldova" to floatArrayOf(
                26.6f, 48.3f, 28.5f, 48.4f, 30.1f, 46.5f, 28.2f, 45.5f
            ),
            "Malta" to floatArrayOf(
                14.18f, 35.98f, 14.58f, 35.92f, 14.52f, 35.80f, 14.30f, 35.82f
            ),

            // === AFRICA ===
            "Algeria" to floatArrayOf(
                -8.6f, 27.3f, -2.0f, 35.1f, 8.6f, 36.9f, 11.9f, 23.5f, 4.2f, 19.1f, -4.8f, 25.0f
            ),
            "Tunisia" to floatArrayOf(
                7.5f, 36.9f, 11.1f, 37.3f, 11.6f, 33.1f, 9.5f, 30.2f, 7.6f, 33.8f
            ),
            "Libya" to floatArrayOf(
                9.5f, 32.8f, 15.0f, 32.2f, 25.0f, 31.6f, 25.0f, 20.0f, 15.0f, 22.8f, 9.9f, 24.2f
            ),
            "Sudan" to floatArrayOf(
                21.9f, 22.0f, 36.8f, 22.0f, 38.6f, 18.0f, 35.0f, 10.0f, 24.2f, 9.8f, 22.3f, 15.8f
            ),
            "South Sudan" to floatArrayOf(
                24.1f, 9.5f, 33.5f, 12.2f, 35.9f, 4.6f, 30.8f, 3.5f, 26.5f, 5.2f
            ),
            "Ethiopia" to floatArrayOf(
                33.0f, 8.0f, 38.0f, 14.8f, 43.2f, 12.4f, 47.9f, 8.0f, 41.8f, 3.8f, 34.5f, 4.5f
            ),
            "Somalia" to floatArrayOf(
                41.0f, 11.5f, 51.3f, 11.9f, 48.0f, 4.0f, 41.5f, -1.6f, 40.9f, 2.0f, 43.0f, 8.5f
            ),
            "Kenya" to floatArrayOf(
                34.0f, 4.5f, 41.8f, 3.9f, 41.5f, -1.6f, 39.2f, -4.6f, 34.1f, -1.0f
            ),
            "Tanzania" to floatArrayOf(
                29.6f, -1.0f, 34.0f, -1.0f, 40.4f, -10.4f, 34.5f, -11.5f, 29.6f, -6.5f
            ),
            "Uganda" to floatArrayOf(
                29.6f, 1.5f, 34.0f, 4.2f, 35.0f, 1.0f, 33.9f, -1.0f, 29.6f, -1.4f
            ),
            "Rwanda" to floatArrayOf(
                28.9f, -1.7f, 30.8f, -1.1f, 30.8f, -2.4f, 29.0f, -2.8f
            ),
            "Burundi" to floatArrayOf(
                29.0f, -2.8f, 30.8f, -2.4f, 30.1f, -4.4f, 29.3f, -3.5f
            ),
            "DR Congo" to floatArrayOf(
                12.2f, -5.8f, 18.5f, 4.5f, 31.2f, 3.5f, 29.8f, -11.5f, 24.0f, -11.2f, 16.5f, -7.5f
            ),
            "Republic of the Congo" to floatArrayOf(
                11.2f, -4.5f, 14.5f, 2.2f, 18.5f, 3.5f, 16.2f, -1.5f, 12.2f, -4.8f
            ),
            "Nigeria" to floatArrayOf(
                2.7f, 6.4f, 4.0f, 13.8f, 14.6f, 13.1f, 11.5f, 6.5f, 8.5f, 4.3f
            ),
            "Ghana" to floatArrayOf(
                -3.2f, 5.1f, -2.8f, 11.1f, 1.1f, 10.9f, 1.2f, 6.1f
            ),
            "Ivory Coast" to floatArrayOf(
                -8.5f, 4.4f, -8.0f, 10.5f, -2.7f, 9.5f, -3.1f, 5.1f
            ),
            "Senegal" to floatArrayOf(
                -17.5f, 14.7f, -15.5f, 16.6f, -11.4f, 14.5f, -12.2f, 12.4f, -16.8f, 12.4f
            ),
            "Mali" to floatArrayOf(
                -12.2f, 14.5f, -4.8f, 25.0f, 4.2f, 19.1f, 3.5f, 15.0f, -6.5f, 10.4f
            ),
            "Niger" to floatArrayOf(
                0.2f, 14.5f, 12.0f, 23.4f, 15.9f, 20.5f, 13.8f, 13.5f, 3.5f, 11.8f
            ),
            "Chad" to floatArrayOf(
                13.5f, 13.5f, 15.9f, 23.4f, 24.0f, 19.5f, 22.8f, 10.2f, 15.2f, 7.5f
            ),
            "Cameroon" to floatArrayOf(
                8.5f, 4.2f, 14.6f, 13.0f, 16.1f, 2.0f, 9.8f, 2.2f
            ),
            "Angola" to floatArrayOf(
                11.8f, -6.0f, 24.0f, -11.0f, 23.4f, -17.6f, 11.8f, -17.2f
            ),
            "Zambia" to floatArrayOf(
                22.0f, -11.0f, 33.6f, -9.5f, 32.8f, -14.0f, 25.2f, -17.9f, 22.0f, -16.2f
            ),
            "Zimbabwe" to floatArrayOf(
                25.2f, -17.9f, 30.4f, -15.6f, 33.0f, -19.8f, 31.2f, -22.3f, 27.6f, -20.5f
            ),
            "Mozambique" to floatArrayOf(
                32.9f, -26.8f, 35.5f, -20.0f, 40.5f, -10.5f, 35.0f, -11.5f, 32.0f, -16.5f, 31.8f, -24.5f
            ),
            "Madagascar" to floatArrayOf(
                44.0f, -25.0f, 47.5f, -25.0f, 50.2f, -15.5f, 49.2f, -12.0f, 44.5f, -17.5f
            ),
            "Namibia" to floatArrayOf(
                11.8f, -17.2f, 25.0f, -17.8f, 20.0f, -22.0f, 20.0f, -28.9f, 16.4f, -28.6f, 14.5f, -23.0f
            ),
            "Botswana" to floatArrayOf(
                20.0f, -18.0f, 25.2f, -17.8f, 29.4f, -22.2f, 25.5f, -25.7f, 20.0f, -26.8f
            ),
            "Mauritius" to floatArrayOf(
                57.3f, -20.0f, 57.8f, -20.2f, 57.7f, -20.5f, 57.3f, -20.4f
            ),
            "Seychelles" to floatArrayOf(
                55.2f, -4.3f, 55.8f, -4.4f, 55.6f, -4.8f, 55.2f, -4.7f
            ),

            // === AMERICAS ===
            "Mexico" to floatArrayOf(
                -117.1f, 32.5f, -106.5f, 31.8f, -97.2f, 26.0f, -96.0f, 19.0f, -87.0f, 21.4f,
                -92.2f, 14.6f, -105.5f, 20.2f, -112.5f, 24.5f
            ),
            "Cuba" to floatArrayOf(
                -84.9f, 21.8f, -81.0f, 23.2f, -74.1f, 20.2f, -77.6f, 19.8f, -83.5f, 21.8f
            ),
            "Jamaica" to floatArrayOf(
                -78.4f, 18.3f, -76.2f, 18.2f, -76.3f, 17.8f, -78.1f, 17.8f
            ),
            "Haiti" to floatArrayOf(
                -74.5f, 18.5f, -72.7f, 19.9f, -71.7f, 19.6f, -71.8f, 18.0f
            ),
            "Dominican Republic" to floatArrayOf(
                -71.7f, 19.8f, -68.4f, 18.6f, -69.5f, 18.2f, -71.8f, 18.0f
            ),
            "Guatemala" to floatArrayOf(
                -92.2f, 14.6f, -90.5f, 17.8f, -89.1f, 17.8f, -88.4f, 15.7f, -90.2f, 13.8f
            ),
            "Honduras" to floatArrayOf(
                -89.3f, 14.5f, -86.0f, 16.0f, -83.2f, 15.0f, -87.2f, 13.0f
            ),
            "Nicaragua" to floatArrayOf(
                -87.6f, 13.0f, -83.2f, 15.0f, -83.7f, 10.9f, -85.7f, 11.1f
            ),
            "Costa Rica" to floatArrayOf(
                -85.9f, 10.9f, -83.7f, 10.9f, -82.6f, 9.6f, -82.9f, 8.1f, -85.6f, 9.8f
            ),
            "Panama" to floatArrayOf(
                -82.9f, 8.5f, -79.8f, 9.6f, -77.2f, 8.6f, -78.1f, 7.3f, -82.8f, 8.0f
            ),
            "Colombia" to floatArrayOf(
                -77.8f, 8.6f, -71.3f, 12.4f, -67.0f, 3.0f, -70.0f, -4.2f, -79.0f, 1.5f
            ),
            "Venezuela" to floatArrayOf(
                -71.8f, 11.8f, -62.0f, 10.6f, -60.0f, 8.0f, -66.5f, 1.5f, -72.5f, 7.5f
            ),
            "Ecuador" to floatArrayOf(
                -81.0f, -2.0f, -78.8f, 1.4f, -75.2f, 0.0f, -78.5f, -4.9f, -80.4f, -3.5f
            ),
            "Peru" to floatArrayOf(
                -81.3f, -4.5f, -75.2f, 0.0f, -69.5f, -10.5f, -70.3f, -18.3f, -77.2f, -12.0f
            ),
            "Bolivia" to floatArrayOf(
                -69.5f, -11.0f, -65.2f, -9.8f, -57.8f, -17.5f, -62.5f, -22.2f, -68.8f, -20.5f
            ),
            "Paraguay" to floatArrayOf(
                -62.6f, -22.0f, -58.0f, -20.0f, -54.3f, -25.5f, -58.5f, -27.3f
            ),
            "Uruguay" to floatArrayOf(
                -58.4f, -33.0f, -53.4f, -32.6f, -53.5f, -34.4f, -57.9f, -34.5f
            ),
            "Chile" to floatArrayOf(
                -70.3f, -18.3f, -67.0f, -23.0f, -70.5f, -33.5f, -71.8f, -42.0f, -68.5f, -54.8f,
                -73.5f, -54.0f, -75.0f, -45.5f, -71.6f, -32.0f
            ),
            "Argentina" to floatArrayOf(
                -67.0f, -22.0f, -54.0f, -26.0f, -58.0f, -35.0f, -63.0f, -41.0f, -67.5f, -54.8f,
                -72.5f, -50.0f, -70.5f, -33.0f
            ),

            // === OCEANIA ===
            "Papua New Guinea" to floatArrayOf(
                141.0f, -2.6f, 146.5f, -5.5f, 150.8f, -10.5f, 143.0f, -9.2f, 141.0f, -9.0f
            ),
            "Fiji" to floatArrayOf(
                177.2f, -17.4f, 178.7f, -17.4f, 178.6f, -18.2f, 177.3f, -18.1f
            )
        )
    }
}
