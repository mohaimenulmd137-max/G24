package com.example.engine

import com.example.data.PlaceEntry
import com.example.data.WorldPlaces
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.DecisionReport
import com.example.model.MapKeyframe
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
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
 * Understands Bengali, English, and Banglish text or voice transcripts,
 * auto-corrects spelling/phonetic mistakes, infers cinematography & duration,
 * and choreographs beat-synced map animation timelines with zero external APIs.
 */
object InAppDecisionEngine {

    data class GenerationResult(
        val project: VideoProject,
        val report: DecisionReport
    )

    private val stopConnectors = setOf(
        "to", "then", "and", "via", "towards", "into", "from",
        "থেকে", "হয়ে", "হয়ে", "তারপর", "এবং", "ও", "দিয়ে", "দিয়ে", "থেকে", "যাবে", "যাও", "পর্যন্ত"
    )

    private val noiseWords = setOf(
        "make", "create", "build", "generate", "show", "video", "map", "animation", "animated",
        "travel", "trip", "tour", "journey", "route", "path", "please", "pls", "a", "an", "the",
        "with", "for", "me", "my", "in", "on", "of", "sec", "secs", "second", "seconds", "min",
        "minute", "minutes", "s", "m", "fast", "slow", "cinematic", "beat", "sync", "synced",
        "dark", "night", "satellite", "blueprint", "vintage", "neon", "cyber", "reels", "shorts",
        "vertical", "square", "landscape", "orbit", "drone", "fly", "zoom", "track",
        "আমাকে", "একটা", "একটি", "ভিডিও", "ম্যাপ", "অ্যানিমেশন", "বানাও", "তৈরি", "করো", "দাও",
        "দেখাও", "সুন্দর", "ভালো", "সেকেন্ড", "সেকেন্ডে", "মিনিট", "মিনিটে", "দ্রুত", "স্লো",
        "রাত", "ডার্ক", "স্যাটেলাইট", "ভ্রমণ", "রুট", "বিট", "সিঙ্ক", "অডিও", "সহ", "সাথে",
        "দিয়ে", "দিয়ে", "করতে", "চাই", "যাত্রা", "শহর", "দেশ", "স্থান", "সব", "পৃথিবীর"
    )

    fun analyzeAndBuildProject(
        rawPrompt: String,
        currentProject: VideoProject,
        audioTrack: AudioTrackInfo? = currentProject.audioTrack
    ): GenerationResult {
        val normalized = normalizeBengaliDigits(rawPrompt.trim())
        val lower = normalized.lowercase()

        // 1. Detect Map Style from natural keywords
        val inferredStyle = inferMapStyle(lower, currentProject.mapStyle)

        // 2. Detect Aspect Ratio
        val inferredAspect = inferAspectRatio(lower, currentProject.aspectRatio)

        // 3. Detect Pacing / Transition / Mood
        val (inferredTransition, moodLabel, beatSyncRequested) = inferMoodAndMotion(lower)

        // 4. Extract custom duration if mentioned (supports Bengali & English)
        val explicitDurationMs = extractDurationMs(lower)

        // 5. Extract ordered places with typo & phonetic auto-correction
        val corrections = mutableListOf<String>()
        val extractedStops = extractOrderedPlaces(normalized, corrections)

        val finalStops: List<PlaceEntry> = when {
            extractedStops.size >= 2 -> extractedStops
            extractedStops.size == 1 -> {
                val target = extractedStops.first()
                if (target.category == "Country" || target.category == "Globe") {
                    corrections.add("Expanded ${target.nameEn} into scenic multi-stop expedition")
                    curatedFallbackRoute(lower)
                } else {
                    // Single city/landmark: dramatic regional zoom-in + orbital showcase!
                    listOf(
                        target.copy(
                            nameEn = "${target.nameEn} Overview",
                            defaultZoom = (target.defaultZoom - 5.5f).coerceAtLeast(3.2f)
                        ),
                        target
                    )
                }
            }
            else -> {
                corrections.add("No city typed → Curated Iconic Expedition selected")
                curatedFallbackRoute(lower)
            }
        }

        // 6. Compute total duration
        val totalDurationMs = explicitDurationMs
            ?: audioTrack?.durationMs?.coerceIn(8_000L, 90_000L)
            ?: (finalStops.size * 4_500L).coerceIn(10_000L, 45_000L)

        // 7. Build intelligent keyframes with distance-aware zoom & bearing sweeps
        val keyframes = buildChoreographedKeyframes(
            stops = finalStops,
            totalDurationMs = totalDurationMs,
            transition = inferredTransition,
            accentHex = inferredStyle.accentHex,
            audioTrack = if (beatSyncRequested || currentProject.beatSyncEnabled) audioTrack else null
        )

        val routeTitle = if (extractedStops.isNotEmpty()) {
            extractedStops.joinToString(" → ") { it.nameEn }
        } else {
            "GeoMotion Auto Expedition"
        }

        val updatedProject = currentProject.copy(
            title = routeTitle.take(40),
            totalDurationMs = totalDurationMs,
            mapStyle = inferredStyle,
            aspectRatio = inferredAspect,
            routeStyle = if (finalStops.size >= 2) RouteStyle.GREAT_CIRCLE_ARC else RouteStyle.NONE,
            beatSyncEnabled = beatSyncRequested || currentProject.beatSyncEnabled,
            keyframes = keyframes,
            audioTrack = audioTrack,
            lastModifiedMs = System.currentTimeMillis()
        )

        val summary = "${finalStops.size} stops • ${totalDurationMs / 1000}s • ${inferredStyle.displayName} • $moodLabel"
        val report = DecisionReport(
            originalPrompt = rawPrompt,
            understoodSummary = summary,
            correctionsApplied = corrections.distinct(),
            detectedMood = moodLabel,
            stopCount = finalStops.size
        )

        return GenerationResult(updatedProject, report)
    }

    private fun extractOrderedPlaces(
        input: String,
        corrections: MutableList<String>
    ): List<PlaceEntry> {
        val found = mutableListOf<PlaceEntry>()

        // Check for raw coordinates in prompt e.g. "23.81, 90.41"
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

        // Split into segments around connectors/punctuation so order is strictly preserved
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

        // Remove duration tokens like "15s", "30", "20sec"
        val filteredTokens = rawTokens.filter { tok ->
            val lower = tok.lowercase()
            !lower.matches(Regex("""^\d+[sm]?$""")) && lower !in noiseWords
        }

        // Sliding window n-gram matching (3-word -> 2-word -> 1-word)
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

        // 1. Exact match on English, Bengali, or known aliases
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

        // 2. Phonetic + Damerau-Levenshtein fuzzy correction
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

    /**
     * Phonetic skeleton that handles common English/Banglish/Bengali sound substitutions
     * (e.g., ph->f, c/k/q->k, z/j->j, oo->u, ee->i, double letters collapsed).
     */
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

    private fun extractDurationMs(lower: String): Long? {
        val minRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:minutes?|mins?|m|মিনিটে?)(?=$|[\s.,!?;।])""")
        minRegex.find(lower)?.let { m ->
            val mins = m.groupValues[1].toDoubleOrNull() ?: return@let
            return (mins * 60_000.0).toLong().coerceIn(5_000L, 120_000L)
        }
        val secRegex = Regex("""(\d+)\s*(?:seconds?|secs?|s|সেকেন্ডে?)(?=$|[\s.,!?;।])""")
        secRegex.find(lower)?.let { m ->
            val secs = m.groupValues[1].toLongOrNull() ?: return@let
            return (secs * 1_000L).coerceIn(5_000L, 120_000L)
        }
        return null
    }

    private fun inferMapStyle(lower: String, fallback: MapStyle): MapStyle = when {
        listOf("satellite", "earth", "terrain", "green", "nature", "স্যাটেলাইট", "সবুজ", "প্রকৃতি")
            .any { lower.contains(it) } -> MapStyle.SATELLITE_TOPO
        listOf("blueprint", "cad", "blue", "technical", "ব্লুপ্রিন্ট", "নীল")
            .any { lower.contains(it) } -> MapStyle.BLUEPRINT_PRO
        listOf("vintage", "classic", "retro", "old", "atlas", "ভিন্টেজ", "পুরনো")
            .any { lower.contains(it) } -> MapStyle.VINTAGE_ATLAS
        listOf("neon", "cyber", "synth", "futuristic", "নিওন", "সাইবার")
            .any { lower.contains(it) } -> MapStyle.NEON_CYBER
        listOf("dark", "night", "tactical", "black", "রাত", "ডার্ক")
            .any { lower.contains(it) } -> MapStyle.TACTICAL_DARK
        else -> fallback
    }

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
                listOf("Dhaka", "Sylhet", "Sajek Valley", "Cox's Bazar", "Saint Martin's Island").map(byName)
            lower.contains("europe") || lower.contains("ইউরোপ") ->
                listOf("London", "Paris", "Swiss Alps", "Rome", "Santorini").map(byName)
            lower.contains("hajj") || lower.contains("umrah") || lower.contains("মক্কা") ->
                listOf("Dhaka", "Makkah", "Madinah").map(byName)
            else ->
                listOf("Dhaka", "Dubai", "Istanbul", "Paris", "Tokyo").map(byName)
        }
    }

    fun buildChoreographedKeyframes(
        stops: List<PlaceEntry>,
        totalDurationMs: Long,
        transition: TransitionStyle,
        accentHex: Int,
        audioTrack: AudioTrackInfo?
    ): List<MapKeyframe> {
        if (stops.isEmpty()) return emptyList()
        val count = stops.size
        val stepMs = if (count == 1) totalDurationMs else (totalDurationMs * 0.84 / (count - 1)).toLong()
        val markerStyles = MarkerStyle.entries

        val rawFrames = stops.mapIndexed { idx, place ->
            val rawTime = if (idx == 0) 0L else (idx * stepMs).coerceAtMost(totalDurationMs - 1500L)
            val bearing = when (transition) {
                TransitionStyle.ORBIT_SWEEP -> ((idx * 35f) - 25f)
                TransitionStyle.CINEMATIC_ARC -> ((idx % 2) * 16f - 8f)
                else -> 0f
            }
            MapKeyframe(
                id = UUID.randomUUID().toString(),
                placeName = place.nameEn,
                subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                lat = place.lat,
                lon = place.lon,
                zoom = place.defaultZoom,
                bearing = bearing,
                timeMs = rawTime,
                holdMs = (stepMs * 0.25).toLong().coerceIn(500L, 2000L),
                transition = transition,
                markerStyle = markerStyles[idx % markerStyles.size],
                accentColorHex = accentHex
            )
        }

        return if (audioTrack != null && audioTrack.beatTimestampsMs.isNotEmpty()) {
            snapKeyframesToBeats(rawFrames, audioTrack.beatTimestampsMs, totalDurationMs)
        } else {
            rawFrames
        }
    }

    fun snapKeyframesToBeats(
        keyframes: List<MapKeyframe>,
        beatsMs: List<Long>,
        totalDurationMs: Long
    ): List<MapKeyframe> {
        if (keyframes.size <= 1 || beatsMs.isEmpty()) return keyframes
        val result = mutableListOf<MapKeyframe>()
        var lastTime = -1L

        keyframes.forEachIndexed { idx, kf ->
            if (idx == 0) {
                result.add(kf.copy(timeMs = 0L))
                lastTime = 0L
            } else {
                val target = kf.timeMs
                val minAllowed = lastTime + 700L
                val maxAllowed = (totalDurationMs - 600L).coerceAtLeast(minAllowed)
                val nearestBeat = beatsMs
                    .filter { it in minAllowed..maxAllowed }
                    .minByOrNull { abs(it - target) }
                    ?: target.coerceIn(minAllowed, maxAllowed)

                result.add(kf.copy(timeMs = nearestBeat, transition = TransitionStyle.BEAT_SNAP))
                lastTime = nearestBeat
            }
        }
        return result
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
