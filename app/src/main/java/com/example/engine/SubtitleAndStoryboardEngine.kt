package com.example.engine

import com.example.data.WorldPlaces
import com.example.model.AmbientSoundMood
import com.example.model.AnimationScene
import com.example.model.CustomPolygonZone
import com.example.model.DayNightMode
import com.example.model.DocumentaryIconType
import com.example.model.MapCalloutOverlay
import com.example.model.MapIconMarker
import com.example.model.MapLabelFont
import com.example.model.MapStyle
import com.example.model.RangeRingOverlay
import com.example.model.RouteWaypoint
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.StatCounterOverlay
import com.example.model.SubtitleCue
import com.example.model.VehicleType
import com.example.model.VideoProject
import com.example.model.WeatherEffect
import kotlin.math.roundToLong

/**
 * Pure-Kotlin Documentary Tooling Engine:
 * 1. Offline Preset Custom Polygon Zones (e.g., Russia 65% Permafrost Belt, Arctic Tundra, Yamal Peninsula).
 * 2. SRT Subtitle Parser & Timed Bengali Subtitle Generator.
 * 3. Script-to-Storyboard Engine turning any long Bengali/English voiceover script
 *    (with [বিরতি], [সামান্য বিরতি], [কণ্ঠ একটু নিচু করুন]) into a full multi-scene documentary timeline.
 */
object SubtitleAndStoryboardEngine {

    /**
     * Built-in accurate regional polygon presets for Arctic / Russia documentary storytelling.
     */
    fun russiaPermafrostZonePreset(): CustomPolygonZone = CustomPolygonZone(
        name = "পার্মাফ্রস্ট (৬৫% এলাকা)",
        points = listOf(
            RouteWaypoint("NW", 66.5, 58.0),
            RouteWaypoint("Yamal", 71.8, 68.0),
            RouteWaypoint("Taymyr", 75.5, 98.0),
            RouteWaypoint("Lena", 73.2, 128.0),
            RouteWaypoint("Chukotka", 68.8, 174.0),
            RouteWaypoint("KamchatkaN", 61.5, 162.0),
            RouteWaypoint("Magadan", 59.5, 143.0),
            RouteWaypoint("Amur", 53.5, 124.0),
            RouteWaypoint("Baikal", 55.2, 108.0),
            RouteWaypoint("CentralSib", 58.8, 92.0),
            RouteWaypoint("WestSib", 61.8, 72.0),
            RouteWaypoint("Ural", 64.2, 60.0)
        ),
        fillColorHex = 0xFF38BDF8.toInt(),
        strokeColorHex = 0xFF7DD3FC.toInt(),
        fillAlpha = 0.26f,
        showLabel = true
    )

    fun arcticTundraZonePreset(): CustomPolygonZone = CustomPolygonZone(
        name = "আর্কটিক তুন্দ্রা অঞ্চল",
        points = listOf(
            RouteWaypoint("W1", 68.0, 38.0),
            RouteWaypoint("W2", 71.5, 65.0),
            RouteWaypoint("W3", 74.0, 95.0),
            RouteWaypoint("W4", 73.5, 130.0),
            RouteWaypoint("W5", 70.0, 168.0),
            RouteWaypoint("S5", 66.5, 165.0),
            RouteWaypoint("S4", 68.5, 128.0),
            RouteWaypoint("S3", 69.0, 95.0),
            RouteWaypoint("S2", 67.5, 68.0),
            RouteWaypoint("S1", 66.5, 42.0)
        ),
        fillColorHex = 0xFF00E5FF.toInt(),
        strokeColorHex = 0xFFE0F2FE.toInt(),
        fillAlpha = 0.24f,
        showLabel = true
    )

    fun yamalPeninsulaZonePreset(): CustomPolygonZone = CustomPolygonZone(
        name = "ইয়ামাল উপদ্বীপ",
        points = listOf(
            RouteWaypoint("N1", 72.8, 69.5),
            RouteWaypoint("N2", 72.5, 72.2),
            RouteWaypoint("E1", 70.8, 73.0),
            RouteWaypoint("E2", 69.2, 72.1),
            RouteWaypoint("S1", 68.2, 69.0),
            RouteWaypoint("W1", 69.6, 66.8),
            RouteWaypoint("W2", 71.2, 67.2)
        ),
        fillColorHex = 0xFFFF3B30.toInt(),
        strokeColorHex = 0xFFFFB300.toInt(),
        fillAlpha = 0.30f,
        showLabel = true
    )

    /**
     * Parses standard .SRT subtitle text into sorted [SubtitleCue] items.
     */
    fun parseSrt(rawSrt: String): List<SubtitleCue> {
        if (rawSrt.isBlank()) return emptyList()
        val normalized = rawSrt.replace("\r\n", "\n").replace('\r', '\n').trim()
        val blocks = normalized.split(Regex("\n{2,}"))
        val timeRegex = Regex("""(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})""")

        return blocks.mapNotNull { block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) return@mapNotNull null
            val timeLineIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeLineIdx < 0) return@mapNotNull null
            val match = timeRegex.find(lines[timeLineIdx]) ?: return@mapNotNull null
            val startMs = hmsToMs(
                match.groupValues[1].toLong(),
                match.groupValues[2].toLong(),
                match.groupValues[3].toLong(),
                match.groupValues[4].padEnd(3, '0').take(3).toLong()
            )
            val endMs = hmsToMs(
                match.groupValues[5].toLong(),
                match.groupValues[6].toLong(),
                match.groupValues[7].toLong(),
                match.groupValues[8].padEnd(3, '0').take(3).toLong()
            )
            val text = lines.drop(timeLineIdx + 1).joinToString(" ").trim()
            if (text.isBlank() || endMs <= startMs) return@mapNotNull null
            SubtitleCue(startMs = startMs, endMs = endMs, text = text)
        }.sortedBy { it.startMs }
    }

    /**
     * Returns the currently visible subtitle cue at [timeMs], or null.
     */
    fun findActiveCue(cues: List<SubtitleCue>, timeMs: Long): SubtitleCue? {
        if (cues.isEmpty()) return null
        return cues.firstOrNull { timeMs in it.startMs..it.endMs }
    }

    /**
     * Automatically divides plain narration text evenly across [totalDurationMs].
     */
    fun buildSubtitlesFromPlainText(rawText: String, totalDurationMs: Long): List<SubtitleCue> {
        val cleanSentences = splitNarrationLines(rawText)
        if (cleanSentences.isEmpty()) return emptyList()
        val safeTotal = totalDurationMs.coerceAtLeast(cleanSentences.size * 1_500L)
        val totalChars = cleanSentences.sumOf { it.length.coerceAtLeast(6) }.toDouble()
        var cursor = 0L
        return cleanSentences.mapIndexed { idx, line ->
            val weight = line.length.coerceAtLeast(6) / totalChars
            val dur = if (idx == cleanSentences.lastIndex) {
                (safeTotal - cursor).coerceAtLeast(1_200L)
            } else {
                (safeTotal * weight).roundToLong().coerceAtLeast(1_200L)
            }
            val start = cursor
            val end = (start + dur - 120L).coerceAtLeast(start + 800L)
            cursor += dur
            SubtitleCue(startMs = start, endMs = end, text = line.take(120))
        }
    }

    /**
     * Sample Russia–Yamal–Reindeer–Anthrax documentary script for 1-tap demo generation.
     */
    val SAMPLE_RUSSIA_YAMAL_SCRIPT: String = """
        এটা হলো রাশিয়া।
        [সামান্য বিরতি]
        আয়তনের দিক থেকে পৃথিবীর সবচেয়ে বড় দেশ। যার হাতে রয়েছে বিশাল সেনাবাহিনী, হাজার হাজার পারমাণবিক অস্ত্র, আর মাটির নিচে রয়েছে তেল ও প্রাকৃতিক গ্যাসের বিশাল ভান্ডার।
        [বিরতি]
        রাশিয়ার একেবারে উত্তরে, আর্কটিক অঞ্চলের বিস্তীর্ণ বরফে ঢাকা একটি ভূখণ্ড রয়েছে। এই অঞ্চলকে বলা হয় আর্কটিক তুন্দ্রা।
        তাদের মধ্যে অন্যতম হলো নেনেটস জনগোষ্ঠী। এই মানুষের কাছে বল্গাহরিণ শুধু একটি প্রাণী নয়, বরং তাদের পুরো জীবনব্যবস্থার অংশ।
        [বিরতি]
        ২০১৬ সালের জুলাই মাস। রাশিয়ার সাইবেরিয়ার উত্তরে ইয়ামাল উপদ্বীপ।
        কিছু এলাকায় তাপমাত্রা ৩৫ ডিগ্রি সেলসিয়াসেরও বেশি উঠে গেল।
        কয়েক সপ্তাহের মধ্যেই মারা গেল দুই হাজারেরও বেশি বল্গাহরিণ।
        [কণ্ঠ একটু নিচু করুন]
        সাত দশকেরও বেশি সময় পর সাইবেরিয়ার এই অঞ্চলে আবার ফিরে এসেছে অ্যানথ্রাক্স! একটি মারাত্মক ব্যাকটেরিয়াজনিত রোগ।
        [বিরতি]
        রাশিয়ার বিশাল ভূখণ্ডের প্রায় ৬৫ শতাংশ এলাকাজুড়ে রয়েছে এক বিশেষ ধরনের জমাটবাঁধা মাটি। এর নাম পার্মাফ্রস্ট।
        এবার ফিরে যাই আজ থেকে প্রায় ৭০-৮০ বছর আগের সময়ে।
        [সামান্য বিরতি]
        ২০১৬ সালের অস্বাভাবিক গরমে বরফে জমে থাকা মাটির উপরের স্তর গলতে লাগল।
        বিশেষ করে ইয়ামাল উপদ্বীপ প্রাকৃতিক গ্যাস উৎপাদনের জন্য অত্যন্ত গুরুত্বপূর্ণ।
        তাহলে বুঝতেই পারছেন, রাশিয়ার আসল বিপদ বল্গাহরিণ নয়—বিপদটা লুকিয়ে আছে বরফের নিচে থাকা অদৃশ্য জীবাণু ও পরিবর্তিত জলবায়ুর মধ্যে।
    """.trimIndent()

    data class StoryboardResult(
        val projectTitle: String,
        val scenes: List<AnimationScene>,
        val subtitleCues: List<SubtitleCue>,
        val ambientMood: AmbientSoundMood,
        val detectedChapterCount: Int
    )

    /**
     * Parses a long documentary voiceover script into a ready-to-render multi-scene storyboard
     * with matched places, custom shaded zones, weather shifts (snow / heatwave), icon markers,
     * stat counters, year tickers, timed Bengali subtitles, and suspense ambient audio mood.
     */
    fun generateStoryboardFromScript(
        rawScript: String,
        currentProject: VideoProject
    ): StoryboardResult {
        val cleaned = rawScript.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (cleaned.isBlank()) {
            return StoryboardResult(currentProject.title, emptyList(), emptyList(), AmbientSoundMood.NONE, 0)
        }

        // Split script into chapter chunks at [বিরতি] / [সামান্য বিরতি] / [কণ্ঠ ...] markers or double newlines
        val rawChunks = cleaned
            .split(Regex("""(?:\[(?:সামান্য\s*)?বিরতি[^\]]*\]|\n{2,})"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        // Group tiny consecutive lines so we don't spawn 40 2-second scenes unless clearly distinct
        val chunks = mutableListOf<String>()
        rawChunks.forEach { ch ->
            val stripped = ch.replace(Regex("""\[[^\]]*\]"""), "").trim()
            if (stripped.isEmpty()) return@forEach
            val isHeadingCue = stripped.length <= 28 && chunks.isEmpty()
            if (!isHeadingCue && chunks.isNotEmpty() && chunks.last().length < 55 && stripped.length < 70 && !containsNewPlace(stripped)) {
                chunks[chunks.lastIndex] = chunks.last() + " " + stripped
            } else {
                chunks.add(stripped)
            }
        }

        val isArcticMystery = containsAny(cleaned, "রাশিয়া", "রাশিয়া", "ইয়ামাল", "ইয়ামাল", "পার্মাফ্রস্ট", "অ্যানথ্রাক্স", "বল্গাহরিণ", "yamal", "permafrost", "anthrax")
        val ambientMood = when {
            containsAny(cleaned, "অ্যানথ্রাক্স", "রহস্য", "ভয়ংকর", "ভয়ংকর", "বিপদ", "anthrax", "mystery", "danger") -> AmbientSoundMood.MYSTERY_DRONE
            containsAny(cleaned, "আর্কটিক", "তুন্দ্রা", "বরফ", "তুষার", "arctic", "tundra", "snow") -> AmbientSoundMood.ARCTIC_WIND
            containsAny(cleaned, "যুদ্ধ", "হামলা", "মিসাইল", "war", "attack") -> AmbientSoundMood.TENSION_HEARTBEAT
            else -> AmbientSoundMood.NONE
        }

        var lastLat = 61.5240
        var lastLon = 105.3188
        var lastZoom = 3.2f
        var lastPlace = if (isArcticMystery) "Russia" else "World View"

        val scenes = mutableListOf<AnimationScene>()
        val subtitles = mutableListOf<SubtitleCue>()
        var timeCursorMs = 0L

        chunks.forEachIndexed { idx, chunk ->
            val lower = chunk.lowercase()
            val wordCount = chunk.split(Regex("\\s+")).count { it.isNotBlank() }
            // Natural Bengali documentary narration speed ~2.1 words/sec
            val durMs = ((wordCount / 2.1) * 1000.0).roundToLong().coerceIn(4_500L, 18_000L)

            val place = detectPlaceInChunk(chunk)
            val lat = place?.lat ?: lastLat
            val lon = place?.lon ?: lastLon
            val zoom = place?.defaultZoom ?: lastZoom
            val placeName = place?.nameBn?.ifBlank { place.nameEn } ?: lastPlace
            val countryHighlight = when {
                place?.category == "Country" -> place.nameEn
                containsAny(lower, "রাশিয়া", "রাশিয়া", "russia") -> "Russia"
                else -> null
            }

            if (place != null) {
                lastLat = lat
                lastLon = lon
                lastZoom = zoom
                lastPlace = placeName
            }

            // Detect Weather (Snow vs Heatwave)
            val weather = when {
                containsAny(lower, "গরম", "তাপমাত্রা", "৩৫", "35", "গলতে", "উষ্ণ", "heat", "warm", "melt") -> WeatherEffect.HEATWAVE
                containsAny(lower, "বরফ", "তুষার", "তুন্দ্রা", "আর্কটিক", "শীত", "tundra", "arctic", "snow", "ice", "winter") -> WeatherEffect.SNOW
                containsAny(lower, "বৃষ্টি", "rain") -> WeatherEffect.RAIN
                containsAny(lower, "ঝড়", "ঝড়", "storm") -> WeatherEffect.STORM
                else -> if (isArcticMystery && idx > 0) WeatherEffect.CLOUDS else WeatherEffect.NONE
            }

            // Detect Day-Night Mood
            val dayNight = when {
                containsAny(lower, "অন্ধকার", "রহস্য", "ভয়ংকর", "ভয়ংকর", "অদৃশ্য", "অ্যানথ্রাক্স", "mystery", "anthrax", "danger") -> DayNightMode.NIGHT_SHADOW
                containsAny(lower, "২০১৬", "জুলাই", "গরম", "৩৫") -> DayNightMode.GOLDEN_SUNSET
                containsAny(lower, "তুন্দ্রা", "বরফ", "আর্কটিক") -> DayNightMode.DAY_TO_NIGHT
                else -> DayNightMode.OFF
            }

            // Detect Custom Polygon Zone Presets
            val zones = buildList {
                if (containsAny(lower, "পার্মাফ্রস্ট", "৬৫ শতাংশ", "65%", "permafrost")) {
                    add(russiaPermafrostZonePreset())
                } else if (containsAny(lower, "তুন্দ্রা", "আর্কটিক অঞ্চল", "tundra")) {
                    add(arcticTundraZonePreset())
                } else if (containsAny(lower, "ইয়ামাল", "ইয়ামাল", "yamal")) {
                    add(yamalPeninsulaZonePreset())
                }
            }

            // Detect Documentary Vector Icons
            val icons = buildList {
                var offsetIdx = 0
                fun addIcon(type: DocumentaryIconType, label: String, color: Int = type.defaultColorHex) {
                    val ox = if (offsetIdx == 0) 0f else (if (offsetIdx % 2 == 1) -0.18f else 0.18f)
                    val oy = -0.10f - (offsetIdx / 2) * 0.08f
                    add(
                        MapIconMarker(
                            iconType = type,
                            label = label,
                            lat = lat,
                            lon = lon,
                            offsetX = ox,
                            offsetY = oy,
                            colorHex = color,
                            showPulseRing = true
                        )
                    )
                    offsetIdx++
                }
                if (containsAny(lower, "অ্যানথ্রাক্স", "জীবাণু", "ব্যাকটেরিয়া", "সংক্রমণ", "রোগ", "anthrax", "virus")) {
                    addIcon(DocumentaryIconType.BIOHAZARD, "অ্যানথ্রাক্স জীবাণু")
                }
                if (containsAny(lower, "পারমাণবিক", "nuclear")) {
                    addIcon(DocumentaryIconType.NUCLEAR, "পারমাণবিক অস্ত্র")
                }
                if (containsAny(lower, "গ্যাস", "গ্যাসক্ষেত্র", "gas")) {
                    addIcon(DocumentaryIconType.GAS_FLAME, "প্রাকৃতিক গ্যাস")
                }
                if (containsAny(lower, "তেল", "oil")) {
                    addIcon(DocumentaryIconType.OIL_DROP, "তেল ভান্ডার")
                }
                if (containsAny(lower, "বল্গাহরিণ", "হরিণ", "reindeer")) {
                    addIcon(DocumentaryIconType.REINDEER, "বল্গাহরিণ")
                }
                if (containsAny(lower, "৩৫", "35", "তাপমাত্রা", "গরম")) {
                    addIcon(DocumentaryIconType.THERMOMETER, "৩৫°C+ তাপমাত্রা")
                }
                if (containsAny(lower, "পার্মাফ্রস্ট", "permafrost")) {
                    addIcon(DocumentaryIconType.SNOWFLAKE, "পার্মাফ্রস্ট (৬৫%)")
                }
                if (containsAny(lower, "চিকিৎসক", "পরীক্ষা", "হাসপাতাল", "গবেষণা")) {
                    addIcon(DocumentaryIconType.LAB_CROSS, "চিকিৎসা ও গবেষণা")
                }
                if (containsAny(lower, "সেনাবাহিনী", "যুদ্ধবিমান", "সামরিক")) {
                    addIcon(DocumentaryIconType.SHIELD, "সামরিক শক্তি")
                }
            }

            // Detect Live Stat Counter
            val statCounter = when {
                containsAny(lower, "৩৫ ডিগ্রি", "35") -> StatCounterOverlay("সর্বোচ্চ তাপমাত্রা", 5.0, 35.0, "°C", 0xFFFF5E3A.toInt())
                containsAny(lower, "দুই হাজার", "২০০০", "2000") -> StatCounterOverlay("মৃত বল্গাহরিণ", 0.0, 2300.0, "+", 0xFFFF3B30.toInt())
                containsAny(lower, "৬৫ শতাংশ", "65%") -> StatCounterOverlay("পার্মাফ্রস্ট এলাকা", 0.0, 65.0, "%", 0xFF38BDF8.toInt())
                else -> null
            }

            // Detect Year Ticker
            val (startYr, endYr) = when {
                containsAny(lower, "৭০-৮০ বছর", "সাত দশক") -> 2016 to 1941
                containsAny(lower, "২০১৬", "2016") -> 2015 to 2016
                else -> null to null
            }

            // Detect Vehicle Type
            val vehicle = when {
                containsAny(lower, "যুদ্ধবিমান", "বিমান") -> VehicleType.AIRPLANE
                containsAny(lower, "যুদ্ধজাহাজ", "জাহাজ", "সমুদ্রে") -> VehicleType.SHIP
                containsAny(lower, "সেনাবাহিনী", "সামরিক", "অভিযান") -> VehicleType.ARMY
                else -> VehicleType.NONE
            }

            // Alert callout / Range ring on dangerous scenes
            val callout = when {
                containsAny(lower, "অ্যানথ্রাক্স") -> MapCalloutOverlay("অ্যানথ্রাক্স ফিরে এসেছে!", lat, lon, isAlert = true, colorHex = 0xFFFF3B30.toInt())
                containsAny(lower, "পার্মাফ্রস্ট") -> MapCalloutOverlay("পার্মাফ্রস্ট — জমাটবাঁধা মাটি", lat, lon, isAlert = false, colorHex = 0xFF38BDF8.toInt())
                else -> null
            }
            val rangeRing = if (containsAny(lower, "ইয়ামাল", "ইয়ামাল", "অ্যানথ্রাক্স", "সংক্রমণ")) {
                RangeRingOverlay(placeName, lat, lon, radiusKm = 650.0, colorHex = 0xFFFF3B30.toInt(), showRadarSweep = true, showBadge = true)
            } else null

            val sceneType = when {
                idx == 0 && countryHighlight != null -> SceneType.COUNTRY_HIGHLIGHT
                zones.isNotEmpty() -> SceneType.FLY_TO_PLACE
                countryHighlight != null && place?.category == "Country" -> SceneType.COUNTRY_HIGHLIGHT
                else -> SceneType.FLY_TO_PLACE
            }

            val firstLine = splitNarrationLines(chunk).firstOrNull()?.take(56) ?: chunk.take(56)

            scenes.add(
                AnimationScene(
                    sceneType = sceneType,
                    placeName = placeName,
                    subtitle = firstLine,
                    lat = lat,
                    lon = lon,
                    zoom = if (zones.isNotEmpty()) minOf(zoom, 4.4f) else zoom,
                    tiltDegrees = if (idx == 0 || countryHighlight != null) 34f else 26f,
                    durationMs = durMs,
                    transitionMs = minOf(1_600L, durMs / 3),
                    mapStyleOverride = MapStyle.SATELLITE_HYBRID,
                    highlightCountry = countryHighlight,
                    countryPopOut3D = countryHighlight != null && idx == 0,
                    dimSurroundings = countryHighlight != null || rangeRing != null,
                    cinematicFrame = true,
                    kenBurnsDrift = true,
                    vehicleType = vehicle,
                    weatherEffect = weather,
                    dayNightMode = dayNight,
                    labelFont = MapLabelFont.HIND_SILIGURI,
                    statCounter = statCounter,
                    startYear = startYr,
                    endYear = endYr,
                    calloutOverlay = callout,
                    rangeRing = rangeRing,
                    lowerThirdText = if (idx == 0) "ডকুমেন্টারি • $placeName" else firstLine.take(42),
                    hookTitleText = if (idx == 0) "বরফের নিচে লুকানো বিপদ" else null,
                    customZones = zones,
                    iconMarkers = icons,
                    sfxEnabled = true,
                    sfxStyleOverride = when {
                        containsAny(lower, "অ্যানথ্রাক্স", "বিপদ", "সংক্রমণ") -> SfxStyle.SATELLITE_SCAN
                        containsAny(lower, "যুদ্ধবিমান") -> SfxStyle.JET_FLYBY
                        containsAny(lower, "সেনাবাহিনী", "অভিযান") -> SfxStyle.ARMY_MARCH
                        else -> SfxStyle.AUTO
                    }
                )
            )

            // Generate crisp timed Bengali subtitles within this scene's window
            val sceneLines = splitNarrationLines(chunk)
            val totalChars = sceneLines.sumOf { it.length.coerceAtLeast(4) }.toDouble()
            var localCursor = 0L
            sceneLines.forEachIndexed { li, line ->
                val weight = line.length.coerceAtLeast(4) / totalChars
                val lineDur = if (li == sceneLines.lastIndex) {
                    (durMs - localCursor).coerceAtLeast(900L)
                } else {
                    (durMs * weight).roundToLong().coerceAtLeast(900L)
                }
                val sStart = timeCursorMs + localCursor
                val sEnd = (sStart + lineDur - 100L).coerceAtLeast(sStart + 600L)
                subtitles.add(SubtitleCue(startMs = sStart, endMs = sEnd, text = line.take(120)))
                localCursor += lineDur
            }

            timeCursorMs += durMs
        }

        val title = if (isArcticMystery) "রাশিয়া • ইয়ামাল অ্যানথ্রাক্স রহস্য" else "ডকুমেন্টারি • ${scenes.firstOrNull()?.placeName ?: "GeoMotion"}"
        return StoryboardResult(
            projectTitle = title,
            scenes = scenes,
            subtitleCues = subtitles,
            ambientMood = ambientMood,
            detectedChapterCount = scenes.size
        )
    }

    private fun splitNarrationLines(raw: String): List<String> {
        val cleaned = raw.replace(Regex("""\[[^\]]*\]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned
            .split(Regex("""(?<=[।!?])\s+|\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .flatMap { sentence ->
                if (sentence.length <= 95) listOf(sentence)
                else sentence.chunked(85).map { it.trim() }.filter { it.isNotEmpty() }
            }
    }

    private fun detectPlaceInChunk(chunk: String): com.example.data.PlaceEntry? {
        val lower = chunk.lowercase()
        val priorityNames = listOf(
            "বভানেনকোভো" to "Bovanenkovo Gas Field",
            "বোভানেনকোভো" to "Bovanenkovo Gas Field",
            "সাবেত্তা" to "Sabetta Gas Field",
            "সালেখার্ড" to "Salekhard",
            "ইয়ামাল" to "Yamal Peninsula",
            "ইয়ামাল" to "Yamal Peninsula",
            "yamal" to "Yamal Peninsula",
            "তুন্দ্রা" to "Arctic Tundra",
            "tundra" to "Arctic Tundra",
            "সাইবেরিয়া" to "Siberia",
            "সাইবেরিয়া" to "Siberia",
            "siberia" to "Siberia",
            "কারা সাগর" to "Kara Sea",
            "আর্কটিক মহাসাগর" to "Arctic Ocean",
            "তাইমির" to "Taymyr Peninsula",
            "নরিলস্ক" to "Norilsk",
            "ইয়াকুতস্ক" to "Yakutsk",
            "মুরমানস্ক" to "Murmansk",
            "রাশিয়া" to "Russia",
            "রাশিয়া" to "Russia",
            "russia" to "Russia",
            "মস্কো" to "Moscow",
            "moscow" to "Moscow",
            "বাংলাদেশ" to "Bangladesh",
            "ভারত" to "India",
            "চীন" to "China"
        )
        for ((token, placeEn) in priorityNames) {
            if (lower.contains(token)) {
                WorldPlaces.allPlaces.firstOrNull { it.nameEn.equals(placeEn, ignoreCase = true) }?.let { return it }
            }
        }
        return null
    }

    private fun containsNewPlace(text: String): Boolean = detectPlaceInChunk(text) != null

    private fun containsAny(text: String, vararg tokens: String): Boolean {
        val lower = text.lowercase()
        return tokens.any { lower.contains(it.lowercase()) }
    }

    private fun hmsToMs(h: Long, m: Long, s: Long, ms: Long): Long =
        (((h * 60L + m) * 60L) + s) * 1000L + ms
}
