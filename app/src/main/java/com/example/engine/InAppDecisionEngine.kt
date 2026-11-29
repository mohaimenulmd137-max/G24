package com.example.engine

import com.example.data.PlaceEntry
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.DecisionReport
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% Self-Contained In-App Intelligent Decision Engine.
 * Supports multi-scene sequential Bengali/English/Banglish prompts,
 * exact per-scene durations (1 sec up to 60 min / 1 hour), blank pauses,
 * country highlights, typo/phonetic self-correction, and beat-sync alignment.
 */
object InAppDecisionEngine {

    data class GenerationResult(
        val project: VideoProject,
        val report: DecisionReport
    )

    private val stopConnectors = setOf(
        "to", "then", "and", "via", "towards", "into", "from",
        "থেকে", "হয়ে", "হয়ে", "তারপর", "এরপর", "এবং", "ও", "দিয়ে", "দিয়ে", "যাবে", "যাও", "পর্যন্ত"
    )

    private val noiseWords = setOf(
        "make", "create", "build", "generate", "show", "video", "map", "animation", "animated",
        "travel", "trip", "tour", "journey", "route", "path", "please", "pls", "a", "an", "the",
        "with", "for", "me", "my", "in", "on", "of", "sec", "secs", "second", "seconds", "min",
        "mins", "minute", "minutes", "hour", "hours", "hr", "hrs", "s", "m", "h",
        "fast", "slow", "cinematic", "beat", "sync", "synced", "highlight", "country", "orbit",
        "dark", "night", "satellite", "street", "topo", "terrain", "atlas", "reels", "shorts",
        "vertical", "square", "landscape", "drone", "fly", "zoom", "track", "blank", "pause", "nothing",
        "title", "card", "text",
        "আমাকে", "একটা", "একটি", "ভিডিও", "ম্যাপ", "অ্যানিমেশন", "বানাও", "তৈরি", "করো", "দাও",
        "দেখাও", "সুন্দর", "ভালো", "সেকেন্ড", "সেকেন্ডে", "মিনিট", "মিনিটে", "ঘন্টা", "ঘণ্টা",
        "দ্রুত", "স্লো", "রাত", "ডার্ক", "স্যাটেলাইট", "ভ্রমণ", "রুট", "বিট", "সিঙ্ক", "অডিও",
        "সহ", "সাথে", "দিয়ে", "দিয়ে", "করতে", "চাই", "যাত্রা", "শহর", "দেশ", "স্থান", "সব",
        "পৃথিবীর", "প্রথমে", "হাইলাইট", "বিরতি", "কিছু", "দেখাবে", "না", "ফাঁকা"
    )

    fun analyzeAndBuildProject(
        rawPrompt: String,
        currentProject: VideoProject,
        audioTrack: AudioTrackInfo? = currentProject.audioTrack
    ): GenerationResult {
        val normalized = normalizeBengaliDigits(rawPrompt.trim())
        val lower = normalized.lowercase()

        val inferredStyle = inferMapStyle(lower, currentProject.mapStyle)
        val inferredAspect = inferAspectRatio(lower, currentProject.aspectRatio)
        val (inferredTransition, moodLabel, beatSyncRequested) = inferMoodAndMotion(lower)

        val corrections = mutableListOf<String>()

        // Split sequential clauses if user described step-by-step scenes ("তারপর", "এরপর", "then")
        val clauses = normalized
            .split(Regex("""(?i)\s*(?:তারপর|এরপর|\bthen\b|;|।)\s*"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val builtScenes = mutableListOf<AnimationScene>()

        if (clauses.size >= 2) {
            for (clause in clauses) {
                val cLower = clause.lowercase()
                val clauseDuration = extractDurationMs(cLower)
                val clauseStyle = inferMapStyleOrNull(cLower)

                // Check if clause asks for Blank / Nothing ("কিছু দেখাবে না", "blank", "pause")
                if (isBlankClause(cLower)) {
                    builtScenes.add(
                        AnimationScene(
                            sceneType = SceneType.BLANK_PAUSE,
                            placeName = "Pause / Blank",
                            subtitle = "Silent Interval",
                            lat = builtScenes.lastOrNull()?.lat ?: 23.8103,
                            lon = builtScenes.lastOrNull()?.lon ?: 90.4125,
                            zoom = builtScenes.lastOrNull()?.zoom ?: 6f,
                            durationMs = (clauseDuration ?: 2_000L).coerceIn(1_000L, 3_600_000L),
                            transitionMs = 300L,
                            mapStyleOverride = clauseStyle,
                            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                        )
                    )
                    continue
                }

                // Check if clause asks for a Title Card
                if (isTitleClause(cLower) && extractOrderedPlaces(clause, mutableListOf()).isEmpty()) {
                    builtScenes.add(
                        AnimationScene(
                            sceneType = SceneType.TEXT_TITLE_CARD,
                            placeName = clause.take(40),
                            subtitle = "Chapter Title",
                            lat = builtScenes.lastOrNull()?.lat ?: 23.8103,
                            lon = builtScenes.lastOrNull()?.lon ?: 90.4125,
                            zoom = builtScenes.lastOrNull()?.zoom ?: 6f,
                            durationMs = (clauseDuration ?: 4_000L).coerceIn(1_000L, 3_600_000L),
                            transitionMs = 600L,
                            mapStyleOverride = clauseStyle,
                            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                        )
                    )
                    continue
                }

                val clausePlaces = extractOrderedPlaces(clause, corrections)
                if (clausePlaces.isNotEmpty()) {
                    val requestedClauseDur = (clauseDuration ?: (clausePlaces.size * 4_500L))
                        .coerceIn(1_000L, 3_600_000L)
                    val baseDur = (requestedClauseDur / clausePlaces.size).coerceIn(1_000L, 3_600_000L)
                    val remainderMs = (requestedClauseDur - baseDur * clausePlaces.size).coerceAtLeast(0L)
                    clausePlaces.forEachIndexed { idx, place ->
                        val stopDur = if (idx == clausePlaces.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                        val isCountry = place.category == "Country" || cLower.contains("highlight") || cLower.contains("হাইলাইট")
                        val isOrbit = cLower.contains("orbit") || cLower.contains("360") || cLower.contains("অরবিট")
                        val type = when {
                            isOrbit -> SceneType.ORBIT_360
                            isCountry && WorldAtlasData.countryHighlights.containsKey(place.nameEn) ->
                                SceneType.COUNTRY_HIGHLIGHT
                            idx > 0 || builtScenes.isNotEmpty() -> SceneType.ROUTE_JOURNEY
                            else -> SceneType.FLY_TO_PLACE
                        }
                        builtScenes.add(
                            AnimationScene(
                                sceneType = type,
                                placeName = place.nameEn,
                                subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                                lat = place.lat,
                                lon = place.lon,
                                zoom = place.defaultZoom,
                                bearing = if (isOrbit) 45f else 0f,
                                durationMs = stopDur,
                                transitionMs = minOf(1_500L, stopDur / 2),
                                transition = inferredTransition,
                                markerStyle = MarkerStyle.entries[builtScenes.size % MarkerStyle.entries.size],
                                mapStyleOverride = clauseStyle,
                                highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                                accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                            )
                        )
                    }
                }
            }
        }

        // Single-clause parsing fallback
        if (builtScenes.isEmpty()) {
            val explicitDurationMs = extractDurationMs(lower)
            val extractedStops = extractOrderedPlaces(normalized, corrections)

            if (isBlankClause(lower) && extractedStops.isEmpty()) {
                builtScenes.add(
                    AnimationScene(
                        sceneType = SceneType.BLANK_PAUSE,
                        placeName = "Pause / Blank",
                        subtitle = "Clean Black Screen",
                        lat = 23.8103,
                        lon = 90.4125,
                        zoom = 6f,
                        durationMs = (explicitDurationMs ?: 3_000L).coerceIn(1_000L, 3_600_000L),
                        transitionMs = 300L
                    )
                )
            } else {
                val finalStops = when {
                    extractedStops.size >= 2 -> extractedStops
                    extractedStops.size == 1 -> {
                        val target = extractedStops.first()
                        if (target.category == "Country" && !lower.contains("only") &&
                            (lower.contains("ভ্রমণ") || lower.contains("tour") || lower.contains("trip"))
                        ) {
                            corrections.add("Expanded ${target.nameEn} into scenic multi-stop expedition")
                            curatedFallbackRoute(lower)
                        } else {
                            listOf(target)
                        }
                    }
                    else -> {
                        corrections.add("Curated Iconic Expedition selected")
                        curatedFallbackRoute(lower)
                    }
                }

                val totalDur = explicitDurationMs
                    ?: audioTrack?.durationMs?.coerceIn(8_000L, 3_600_000L)
                    ?: (finalStops.size * 4_500L).coerceIn(4_000L, 60_000L)

                val baseDur = (totalDur / finalStops.size.coerceAtLeast(1)).coerceIn(1_000L, 3_600_000L)
                val remainderMs = (totalDur - baseDur * finalStops.size).coerceAtLeast(0L)
                finalStops.forEachIndexed { idx, place ->
                    val stopDur = if (idx == finalStops.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                    val type = when {
                        place.category == "Country" && WorldAtlasData.countryHighlights.containsKey(place.nameEn) ->
                            SceneType.COUNTRY_HIGHLIGHT
                        idx == 0 -> SceneType.FLY_TO_PLACE
                        else -> SceneType.ROUTE_JOURNEY
                    }
                    builtScenes.add(
                        AnimationScene(
                            sceneType = type,
                            placeName = place.nameEn,
                            subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                            lat = place.lat,
                            lon = place.lon,
                            zoom = place.defaultZoom,
                            bearing = if (inferredTransition == TransitionStyle.ORBIT_SWEEP) ((idx * 30f) - 20f) else 0f,
                            durationMs = stopDur,
                            transitionMs = minOf(1_600L, stopDur / 2),
                            transition = inferredTransition,
                            markerStyle = MarkerStyle.entries[idx % MarkerStyle.entries.size],
                            highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                            accentColorHex = inferredStyle.accentHex
                        )
                    )
                }
            }
        }

        // Enforce 1-hour total cap cleanly
        val cappedScenes = enforceOneHourCap(builtScenes)
        val syncedScenes = if ((beatSyncRequested || currentProject.beatSyncEnabled) && audioTrack != null) {
            snapScenesToBeats(cappedScenes, audioTrack.beatTimestampsMs)
        } else {
            cappedScenes
        }

        val routeTitle = syncedScenes
            .filter { it.sceneType != SceneType.BLANK_PAUSE }
            .joinToString(" → ") { it.placeName }
            .ifBlank { "GeoMotion Sequence" }

        val updatedProject = currentProject.copy(
            title = routeTitle.take(42),
            mapStyle = inferredStyle,
            aspectRatio = inferredAspect,
            routeStyle = if (syncedScenes.size >= 2) RouteStyle.GREAT_CIRCLE_ARC else RouteStyle.NONE,
            beatSyncEnabled = beatSyncRequested || currentProject.beatSyncEnabled,
            scenes = syncedScenes,
            audioTrack = audioTrack,
            lastModifiedMs = System.currentTimeMillis()
        )

        val report = DecisionReport(
            originalPrompt = rawPrompt,
            understoodSummary = "${syncedScenes.size} scenes • ${com.example.model.formatDurationHms(updatedProject.totalDurationMs)} • ${inferredStyle.displayName}",
            correctionsApplied = corrections.distinct(),
            detectedMood = moodLabel,
            stopCount = syncedScenes.size
        )

        return GenerationResult(updatedProject, report)
    }

    private fun enforceOneHourCap(scenes: List<AnimationScene>): List<AnimationScene> {
        var remaining = 3_600_000L
        val out = mutableListOf<AnimationScene>()
        for (s in scenes) {
            if (remaining < 1_000L) break
            val dur = s.durationMs.coerceIn(1_000L, remaining)
            out.add(s.copy(durationMs = dur))
            remaining -= dur
        }
        return out
    }

    private fun isBlankClause(lower: String): Boolean =
        listOf("কিছু দেখাবে না", "কিছুই দেখাবে না", "ফাঁকা", "blank", "black screen", "nothing", "pause")
            .any { lower.contains(it) }

    private fun isTitleClause(lower: String): Boolean =
        listOf("টাইটেল", "লেখা দেখাও", "title", "chapter", "text card")
            .any { lower.contains(it) }

    fun snapScenesToBeats(
        scenes: List<AnimationScene>,
        beatsMs: List<Long>
    ): List<AnimationScene> {
        if (scenes.size <= 1 || beatsMs.isEmpty()) return scenes
        // Only beat-snap scenes under 30s so long 5-min/1-hr educational/documentary scenes keep exact timing!
        val result = mutableListOf<AnimationScene>()
        var runningTime = 0L
        for (scene in scenes) {
            if (scene.durationMs > 30_000L) {
                result.add(scene)
                runningTime += scene.durationMs
                continue
            }
            val targetEnd = runningTime + scene.durationMs
            val nearestEnd = beatsMs
                .filter { it in (runningTime + 900L)..(targetEnd + 900L) }
                .minByOrNull { abs(it - targetEnd) }
            val newDur = if (nearestEnd != null) (nearestEnd - runningTime).coerceAtLeast(1_000L) else scene.durationMs
            result.add(scene.copy(durationMs = newDur))
            runningTime += newDur
        }
        return result
    }

    private fun extractOrderedPlaces(
        input: String,
        corrections: MutableList<String>
    ): List<PlaceEntry> {
        val found = mutableListOf<PlaceEntry>()
        val coordRegex = Regex("""(-?\d{1,2}\.\d{2,6})\s*[, ]\s*(-?\d{1,3}\.\d{2,6})""")
        coordRegex.findAll(input).forEachIndexed { idx, match ->
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (lat != null && lon != null && lat in -85.0..85.0 && lon in -180.0..180.0) {
                found.add(
                    PlaceEntry(
                        nameEn = "Pin ${idx + 1} (${"%.2f".format(lat)}, ${"%.2f".format(lon)})",
                        nameBn = "পিন ${idx + 1}",
                        country = "Custom Coordinate",
                        lat = lat,
                        lon = lon,
                        defaultZoom = 12f,
                        category = "Custom"
                    )
                )
            }
        }

        val cleaned = input
            .replace("->", " , ")
            .replace("→", " , ")
            .replace("–", " , ")
            .replace("-", " ")
            .replace("|", " , ")
            .replace("।", " , ")
            .replace(";", " , ")

        val rawTokens = cleaned
            .split(Regex("""[\s,]+"""))
            .map { it.trim().trim('.', '!', '?', '"', '\'', '(', ')') }
            .filter { it.isNotEmpty() }

        val filteredTokens = rawTokens.filter { tok ->
            val lower = tok.lowercase()
            !lower.matches(Regex("""^\d+[smh]?$""")) && lower !in noiseWords
        }

        var i = 0
        while (i < filteredTokens.size) {
            val tokLower = filteredTokens[i].lowercase()
            if (tokLower in stopConnectors) {
                i++
                continue
            }

            var matched = false
            for (windowSize in listOf(3, 2, 1)) {
                if (i + windowSize <= filteredTokens.size) {
                    val slice = filteredTokens.subList(i, i + windowSize)
                    if (slice.any { it.lowercase() in stopConnectors }) continue
                    val phrase = slice.joinToString(" ")
                    val matchResult = matchBestPlace(phrase, allowFuzzy = windowSize == 1 || phrase.length >= 4)
                    if (matchResult != null) {
                        val (place, wasCorrected) = matchResult
                        if (found.lastOrNull()?.nameEn != place.nameEn) {
                            found.add(place)
                            if (wasCorrected) {
                                corrections.add("“$phrase” → ${place.nameEn}")
                            }
                        }
                        i += windowSize
                        matched = true
                        break
                    }
                }
            }
            if (!matched) i++
        }

        return found
    }

    private fun matchBestPlace(phrase: String, allowFuzzy: Boolean): Pair<PlaceEntry, Boolean>? {
        val q = phrase.trim().lowercase()
        if (q.length < 2) return null

        for (place in WorldPlaces.allPlaces) {
            if (place.nameEn.lowercase() == q || place.nameBn.lowercase() == q) {
                return place to false
            }
            if (place.aliases.any { it.lowercase() == q }) {
                val isTypoLike = q != place.nameEn.lowercase() && q != place.nameBn.lowercase()
                return place to isTypoLike
            }
        }

        if (!allowFuzzy || q.length < 3) return null

        val qPhonetic = phoneticSkeleton(q)
        var bestPlace: PlaceEntry? = null
        var bestScore = Int.MAX_VALUE

        for (place in WorldPlaces.allPlaces) {
            val candidates = listOf(place.nameEn.lowercase(), place.nameBn.lowercase()) +
                place.aliases.map { it.lowercase() }

            for (cand in candidates) {
                if (cand.length < 3) continue
                val dist = WorldPlaces.editDistance(q, cand)
                val maxAllowed = when {
                    q.length <= 4 -> 1
                    q.length <= 8 -> 2
                    else -> 3
                }
                if (dist <= maxAllowed && dist < bestScore) {
                    bestScore = dist
                    bestPlace = place
                } else if (qPhonetic.length >= 3 && qPhonetic == phoneticSkeleton(cand)) {
                    if (1 < bestScore) {
                        bestScore = 1
                        bestPlace = place
                    }
                }
            }
        }

        return bestPlace?.let { it to true }
    }

    private fun phoneticSkeleton(input: String): String {
        val s = input.lowercase()
            .replace("'", "")
            .replace("ph", "f")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("ck", "k")
            .replace("q", "k")
            .replace("c", "k")
            .replace("z", "j")
            .replace("oo", "u")
            .replace("ee", "i")
            .replace("w", "v")
        val sb = StringBuilder()
        var prev = '\u0000'
        for (ch in s) {
            if (ch != prev && (sb.isEmpty() || ch !in "aeiou")) {
                sb.append(ch)
            }
            prev = ch
        }
        return sb.toString()
    }

    /**
     * Extracts combined hours + minutes + seconds up to 1 hour (3,600,000 ms).
     * Supports inputs like "5 মিনিট 2 সেকেন্ড", "1 hour", "30s", "2m 15s".
     */
    fun extractDurationMs(lower: String): Long? {
        var totalMs = 0L
        var matchedAny = false

        val hourRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:hours?|hrs?|h|ঘন্টা|ঘণ্টা)(?=$|[\s.,!?;।])""")
        hourRegex.find(lower)?.let {
            val h = it.groupValues[1].toDoubleOrNull() ?: 0.0
            totalMs += (h * 3_600_000.0).toLong()
            matchedAny = true
        }

        val minRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:minutes?|mins?|m|মিনিটে?)(?=$|[\s.,!?;।])""")
        minRegex.find(lower)?.let {
            val m = it.groupValues[1].toDoubleOrNull() ?: 0.0
            totalMs += (m * 60_000.0).toLong()
            matchedAny = true
        }

        val secRegex = Regex("""(\d+)\s*(?:seconds?|secs?|s|সেকেন্ডে?)(?=$|[\s.,!?;।])""")
        secRegex.find(lower)?.let {
            val s = it.groupValues[1].toLongOrNull() ?: 0L
            totalMs += s * 1_000L
            matchedAny = true
        }

        return if (matchedAny) totalMs.coerceIn(1_000L, 3_600_000L) else null
    }

    private fun inferMapStyleOrNull(lower: String): MapStyle? = when {
        listOf("satellite", "earth", "aerial", "স্যাটেলাইট", "রিয়েল", "রিয়েল")
            .any { lower.contains(it) } -> MapStyle.SATELLITE_HYBRID
        listOf("street", "road", "osm", "রাস্তা", "স্ট্রিট")
            .any { lower.contains(it) } -> MapStyle.REAL_STREET_OSM
        listOf("topo", "terrain", "hill", "mountain", "টপো", "পাহাড়", "পাহাড়")
            .any { lower.contains(it) } -> MapStyle.TERRAIN_TOPO
        listOf("atlas", "vintage", "editorial", "voyager", "অ্যাটলাস")
            .any { lower.contains(it) } -> MapStyle.VOYAGER_CLEAN
        listOf("dark", "night", "tactical", "black", "রাত", "ডার্ক")
            .any { lower.contains(it) } -> MapStyle.TACTICAL_DARK
        else -> null
    }

    private fun inferMapStyle(lower: String, fallback: MapStyle): MapStyle =
        inferMapStyleOrNull(lower) ?: fallback

    private fun inferAspectRatio(lower: String, fallback: AspectRatioPreset): AspectRatioPreset = when {
        listOf("reels", "reel", "shorts", "short", "tiktok", "vertical", "9:16", "রিলস", "শর্টস")
            .any { lower.contains(it) } -> AspectRatioPreset.VERTICAL_9_16
        listOf("square", "1:1", "instagram", "স্কয়ার")
            .any { lower.contains(it) } -> AspectRatioPreset.SQUARE_1_1
        listOf("youtube", "wide", "landscape", "16:9", "ইউটিউব")
            .any { lower.contains(it) } -> AspectRatioPreset.LANDSCAPE_16_9
        else -> fallback
    }

    private fun inferMoodAndMotion(lower: String): Triple<TransitionStyle, String, Boolean> {
        val beatSync = listOf("beat", "music", "audio", "rhythm", "sync", "রিলস", "বিট", "ছন্দ", "গান", "অডিও")
            .any { lower.contains(it) }
        return when {
            listOf("orbit", "3d", "rotate", "spin", "ঘোরাও", "অরবিট").any { lower.contains(it) } ->
                Triple(TransitionStyle.ORBIT_SWEEP, "Orbital Sweep", beatSync)
            listOf("fast", "snap", "beat", "quick", "দ্রুত", "বিট", "রিলস").any { lower.contains(it) } ->
                Triple(TransitionStyle.BEAT_SNAP, "Beat-Snapped Dynamic", true)
            listOf("slow", "smooth", "glide", "calm", "স্লো", "শান্ত").any { lower.contains(it) } ->
                Triple(TransitionStyle.SMOOTH_GLIDE, "Smooth Glide", beatSync)
            else ->
                Triple(TransitionStyle.CINEMATIC_ARC, "Cinematic Fly-Over", true)
        }
    }

    private fun curatedFallbackRoute(lower: String): List<PlaceEntry> {
        val byName = { name: String -> WorldPlaces.allPlaces.first { it.nameEn == name } }
        return when {
            lower.contains("bangladesh") || lower.contains("বাংলাদেশ") || lower.contains("desh") ->
                listOf("Bangladesh", "Dhaka", "Sylhet", "Sajek Valley", "Cox's Bazar").map(byName)
            lower.contains("europe") || lower.contains("ইউরোপ") ->
                listOf("London", "Paris", "Swiss Alps", "Rome", "Santorini").map(byName)
            lower.contains("hajj") || lower.contains("umrah") || lower.contains("মক্কা") ->
                listOf("Dhaka", "Makkah", "Madinah").map(byName)
            else ->
                listOf("Dhaka", "Dubai", "Istanbul", "Paris", "Tokyo").map(byName)
        }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun normalizeBengaliDigits(text: String): String {
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }
}
