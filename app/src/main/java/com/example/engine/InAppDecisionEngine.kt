package com.example.engine

import com.example.data.PlaceEntry
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.DecisionReport
import com.example.model.EasingCurve
import com.example.model.HighlightedCountryLayer
import com.example.model.MapStyle
import com.example.model.MarchingUnitLayer
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TransitionStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% Self-Contained In-App Intelligent Decision Engine.
 * Supports:
 * - Natural Bengali, English & Banglish prompts (all-in-one OR step-by-step conversational)
 * - Every country underline/border highlight with per-country colors (red, blue, green, etc.)
 * - Slow/fast border drawing speeds & multi-country simultaneous screen comparison
 * - Animated vehicles (Plane, Car, Ship, Train, Drone), 3D tilt, easing curves
 * - Custom learned places/aliases & learned command rules from AdaptivePreferenceEngine
 */
object InAppDecisionEngine {

    data class GenerationResult(
        val project: VideoProject,
        val report: DecisionReport
    )

    private val stopConnectors = setOf(
        "to", "then", "and", "via", "towards", "into", "from", "toward",
        "থেকে", "হয়ে", "হয়ে", "তারপর", "তারপরে", "এরপর", "এবং", "ও", "দিয়ে", "দিয়ে", "যাবে", "যাও", "পর্যন্ত", "আর", "দিকে"
    )

    private val noiseWords = setOf(
        "make", "create", "build", "generate", "show", "video", "map", "animation", "animated",
        "travel", "trip", "tour", "journey", "route", "path", "please", "pls", "a", "an", "the",
        "with", "for", "me", "my", "in", "on", "of", "sec", "secs", "second", "seconds", "min",
        "mins", "minute", "minutes", "hour", "hours", "hr", "hrs", "s", "m", "h",
        "fast", "slow", "slowly", "cinematic", "beat", "sync", "synced", "highlight", "country", "orbit",
        "dark", "night", "satellite", "street", "topo", "terrain", "atlas", "reels", "shorts",
        "vertical", "square", "landscape", "drone", "fly", "zoom", "track", "blank", "pause", "nothing",
        "title", "card", "text", "underline", "draw", "mark", "border", "outline", "color", "colour", "ink",
        "line", "compare", "both", "together", "screen", "now", "next", "only", "will", "stay",
        "red", "blue", "green", "yellow", "gold", "orange", "pink", "purple", "white", "cyan",
        "march", "marching", "walk", "walking", "army", "troops", "soldier", "soldiers", "people",
        "crowd", "vector", "emerge", "rise", "stand", "preparation", "preparing", "camera", "overview", "wide", "facing",
        "আমাকে", "একটা", "একটি", "ভিডিও", "ম্যাপ", "ম্যাপটা", "মানচিত্র", "মানচিত্রটা", "মাঠ", "মাঠটা", "অ্যানিমেশন",
        "বানাও", "তৈরি", "করো", "কর", "দাও", "দিবা", "দেখাও", "দেখা", "সুন্দর", "ভালো",
        "সেকেন্ড", "সেকেন্ডে", "মিনিট", "মিনিটে", "ঘন্টা", "ঘণ্টা",
        "দ্রুত", "স্লো", "আস্তে", "ধীরে", "রাত", "ডার্ক", "স্যাটেলাইট", "ভ্রমণ", "রুট",
        "বিট", "সিঙ্ক", "অডিও", "সহ", "সাথে", "দিয়ে", "দিয়ে", "করতে", "চাই", "যেতে", "যাব", "যাবে",
        "যাত্রা", "শহর", "দেশ", "দেশের", "স্থান", "সব", "পৃথিবীর", "প্রথমে", "হাইলাইট", "বিরতি",
        "কিছু", "দেখাবে", "না", "ফাঁকা", "আঁকো", "আঁক", "এঁকে", "একে", "আন্ডারলাইন", "মার্ক",
        "বর্ডার", "সীমানা", "কালি", "রঙ", "রং", "রেখা", "টানো", "টান", "দাগ", "উপর", "দিয়ে", "দিকে",
        "লাল", "নীল", "সবুজ", "হলুদ", "সোনালি", "কমলা", "গোলাপি", "গোলাপী", "বেগুনি", "সাদা", "সায়ান",
        "দুটো", "দুটি", "দুই", "একসাথে", "একই", "স্ক্রিনে", "স্কিনে", "আমি", "আমরা", "তুমি", "সে", "সেও", "তারা", "তাদের",
        "এবার", "এখন", "এটা", "এটার", "এই", "ওই", "ওখান", "ওখানে", "সেখান", "সেখানে", "থাকবে", "হোক", "যাই", "তবে", "কোনো", "কোন",
        "সোজা", "সুজা", "টুক", "টুকর", "পায়ে", "পায়ে", "হাঁটতে", "হাঁটবে", "হাঁটছে", "হেঁটে", "হাঁটা",
        "উঠবে", "উঠে", "উঠছে", "দাঁড়াবে", "সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "দল", "দলবল", "মানুষ", "মানুষজন", "জনগণ", "যোদ্ধা", "ভেক্টর",
        "প্রস্তুতি", "দুজনের", "দৃশ্য", "দৃশ্যটা", "দৃশ্যরহাটা", "ক্যামেরা", "ক্যামেরাগুলো", "কেমন", "ভাবে", "রাখো", "রাখ", "বোঝা", "যায়", "যায়", "কী", "কি", "করছে",
        "বলল", "বললেই", "বলে", "ঠিক", "যাইহোক", "এমন", "যেন", "হচ্ছে", "হয়ে", "হয়ে", "উল্টো", "পাল্টা", "মুখোমুখি",
        "বিমান", "গাড়ি", "গাড়ি", "ট্রেন", "জাহাজ", "ড্রোন", "থ্রিডি", "plane", "car", "train", "ship", "3d", "flat"
    )

    fun analyzeAndBuildProject(
        rawPrompt: String,
        currentProject: VideoProject,
        audioTrack: AudioTrackInfo? = currentProject.audioTrack,
        learnedMemory: AdaptivePreferenceEngine.AdaptiveMemorySnapshot? = null,
        appendMode: Boolean = false
    ): GenerationResult {
        val normalized = normalizeBengaliDigits(rawPrompt.trim())
        val lower = normalized.lowercase()
        val learnedRules = learnedMemory?.learnedRules ?: emptyList()

        val defaultStyle = learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredStyle ?: currentProject.mapStyle
        val inferredStyle = inferMapStyle(lower, defaultStyle)
        val inferredAspect = inferAspectRatio(lower, currentProject.aspectRatio)
        val (inferredTransition, moodLabel, beatSyncRequested) = inferMoodAndMotion(lower)
        val inferredTilt = inferTiltDegrees(lower, learnedMemory?.preferredTiltDegrees ?: 24f)
        val inferredEasing = inferEasingCurve(lower, learnedMemory?.preferredEasing ?: EasingCurve.CINEMATIC_EASE)
        val extraPlaces = learnedMemory?.learnedPlaces ?: emptyList()

        val corrections = mutableListOf<String>()

        // Split sequential clauses ("তারপর", "এরপর", "then", ";", "।", or mid-sentence "এবার"/"এখন")
        val clauses = splitPromptClauses(normalized)

        // Check whether this single-clause prompt is a conversational follow-up modification on the existing timeline
        val isReferentialModifyOnly = currentProject.scenes.isNotEmpty() &&
            clauses.size == 1 &&
            !isDualPreparationClause(lower, learnedRules) &&
            !isCompareCountriesClause(lower, learnedRules) &&
            !isEmergeMarchClause(lower, learnedRules) &&
            !isBlankClause(lower, learnedRules) &&
            !isTitleClause(lower) &&
            extractOrderedPlaces(clauses.first(), mutableListOf(), extraPlaces).isEmpty() &&
            (appendMode || isFollowUpModificationClause(lower))

        if (isReferentialModifyOnly) {
            val cLower = clauses.first().lowercase()
            val modDur = extractDurationMs(cLower)
            val modColor = inferColorHex(cLower, learnedRules)
            val modSlow = isSlowDrawClause(cLower, learnedRules)
            val modDraw = isDrawBorderClause(cLower, learnedRules)
            val modVehicle = inferExplicitVehicle(cLower, learnedRules)
            val modTilt = inferTiltDegreesOrNull(cLower)
            val modStyle = inferMapStyleOrNull(cLower)

            val lastIdx = currentProject.scenes.lastIndex
            val last = currentProject.scenes[lastIdx]
            val updatedLast = last.copy(
                durationMs = modDur ?: last.durationMs,
                transitionMs = minOf(last.transitionMs, modDur ?: last.durationMs),
                sceneType = if ((modDraw || modColor != null) && WorldAtlasData.findCountryHighlight(last.highlightCountry ?: last.placeName) != null) {
                    SceneType.COUNTRY_HIGHLIGHT
                } else last.sceneType,
                highlightCountry = last.highlightCountry ?: if ((modDraw || modColor != null) && WorldAtlasData.findCountryHighlight(last.placeName) != null) last.placeName else null,
                borderColorHex = modColor ?: last.borderColorHex,
                borderDrawSpeedSlow = modSlow || last.borderDrawSpeedSlow,
                vehicleType = modVehicle ?: last.vehicleType,
                tiltDegrees = modTilt ?: last.tiltDegrees,
                mapStyleOverride = modStyle ?: last.mapStyleOverride
            )
            val updatedList = currentProject.scenes.toMutableList().apply { set(lastIdx, updatedLast) }
            val updatedProject = currentProject.copy(
                scenes = enforceOneHourCap(updatedList),
                lastModifiedMs = System.currentTimeMillis()
            )
            return GenerationResult(
                project = updatedProject,
                report = DecisionReport(
                    originalPrompt = rawPrompt,
                    understoodSummary = "Updated #${lastIdx + 1} (${updatedLast.placeName}) • ${com.example.model.formatDurationHms(updatedLast.durationMs)}",
                    correctionsApplied = listOf("Applied follow-up update to previous scene"),
                    detectedMood = moodLabel,
                    stopCount = updatedProject.scenes.size
                )
            )
        }

        val shouldAppendToExisting = currentProject.scenes.isNotEmpty() &&
            (appendMode || isFollowUpAppendPrompt(lower, learnedRules))

        val baseScenesSeed: MutableList<AnimationScene> = if (shouldAppendToExisting) {
            currentProject.scenes.toMutableList()
        } else {
            mutableListOf()
        }

        val builtScenes = mutableListOf<AnimationScene>()
        var addedNewContent = false

        if (clauses.size >= 2 || shouldAppendToExisting) {
            for (clause in clauses) {
                val cLower = clause.lowercase()
                val clauseDuration = extractDurationMs(cLower)
                val clauseStyle = inferMapStyleOrNull(cLower)
                val clauseColor = inferColorHex(cLower, learnedRules)
                val clauseSlowDraw = isSlowDrawClause(cLower, learnedRules)
                val allPriorScenes = baseScenesSeed + builtScenes

                // 1a. Dual Forces Preparation & Marching Overview Camera ("দুজনের প্রস্তুতি দেখাও")
                if (isDualPreparationClause(cLower, learnedRules)) {
                    val explicitInClause = extractOrderedPlaces(clause, corrections, extraPlaces)
                    val layers = collectHighlightedLayersForCompare(allPriorScenes, explicitInClause, clauseColor, inferredStyle)
                    val marchVehicle = inferExplicitVehicle(cLower, learnedRules)
                        ?: allPriorScenes.lastOrNull { it.vehicleType == VehicleType.ARMY || it.vehicleType == VehicleType.PEOPLE }?.vehicleType
                        ?: VehicleType.ARMY
                    val dualUnits = collectDualMarchUnits(allPriorScenes, layers, marchVehicle, extraPlaces)
                    if (layers.isNotEmpty() || dualUnits.isNotEmpty()) {
                        val fitLayers = if (layers.isNotEmpty()) layers else dualUnits.map { HighlightedCountryLayer(it.originName, it.colorHex) }.distinctBy { it.countryName }
                        val (fitLat, fitLon, fitZoom) = computeBoundingCamera(fitLayers, extraPlaces)
                        builtScenes.add(
                            AnimationScene(
                                sceneType = SceneType.COUNTRY_HIGHLIGHT,
                                placeName = fitLayers.joinToString(" ⚔ ") { it.countryName },
                                subtitle = "Both Forces Emerging & Advancing",
                                lat = fitLat,
                                lon = fitLon,
                                zoom = fitZoom,
                                tiltDegrees = inferTiltDegrees(cLower, 16f),
                                durationMs = (clauseDuration ?: 8_000L).coerceIn(1_000L, 3_600_000L),
                                transitionMs = minOf(1_500L, (clauseDuration ?: 8_000L) / 2),
                                easingCurve = inferredEasing,
                                vehicleType = marchVehicle,
                                emergeOriginFromMap = true,
                                extraHighlightCountries = fitLayers,
                                dualMarchUnits = dualUnits,
                                mapStyleOverride = clauseStyle,
                                accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                            )
                        )
                        addedNewContent = true
                        continue
                    }
                }

                // 1b. Multi-country simultaneous screen comparison ("এই দুটো মানচিত্র স্ক্রিনে দেখাও")
                if (isCompareCountriesClause(cLower, learnedRules)) {
                    val explicitInClause = extractOrderedPlaces(clause, corrections, extraPlaces)
                    val layers = collectHighlightedLayersForCompare(allPriorScenes, explicitInClause, clauseColor, inferredStyle)
                    if (layers.isNotEmpty()) {
                        val (fitLat, fitLon, fitZoom) = computeBoundingCamera(layers, extraPlaces)
                        builtScenes.add(
                            AnimationScene(
                                sceneType = SceneType.COUNTRY_HIGHLIGHT,
                                placeName = layers.joinToString(" & ") { it.countryName },
                                subtitle = "Side-by-Side Country Highlights",
                                lat = fitLat,
                                lon = fitLon,
                                zoom = fitZoom,
                                tiltDegrees = inferTiltDegrees(cLower, 12f),
                                durationMs = (clauseDuration ?: 5_000L).coerceIn(1_000L, 3_600_000L),
                                transitionMs = minOf(1_400L, (clauseDuration ?: 5_000L) / 2),
                                easingCurve = inferredEasing,
                                vehicleType = VehicleType.NONE,
                                borderDrawSpeedSlow = clauseSlowDraw,
                                extraHighlightCountries = layers,
                                mapStyleOverride = clauseStyle,
                                accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                            )
                        )
                        addedNewContent = true
                        continue
                    }
                }

                // 2. Blank / Nothing clause
                if (isBlankClause(cLower, learnedRules)) {
                    val lastValid = allPriorScenes.lastOrNull()
                    builtScenes.add(
                        AnimationScene(
                            sceneType = SceneType.BLANK_PAUSE,
                            placeName = "Pause / Blank",
                            subtitle = "Silent Interval",
                            lat = lastValid?.lat ?: 23.8103,
                            lon = lastValid?.lon ?: 90.4125,
                            zoom = lastValid?.zoom ?: 6f,
                            durationMs = (clauseDuration ?: 2_000L).coerceIn(1_000L, 3_600_000L),
                            transitionMs = 300L,
                            mapStyleOverride = clauseStyle,
                            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                        )
                    )
                    addedNewContent = true
                    continue
                }

                // 3. Title Card clause
                if (isTitleClause(cLower) && extractOrderedPlaces(clause, mutableListOf(), extraPlaces).isEmpty()) {
                    val lastValid = allPriorScenes.lastOrNull()
                    builtScenes.add(
                        AnimationScene(
                            sceneType = SceneType.TEXT_TITLE_CARD,
                            placeName = clause.take(40),
                            subtitle = "Chapter Title",
                            lat = lastValid?.lat ?: 23.8103,
                            lon = lastValid?.lon ?: 90.4125,
                            zoom = lastValid?.zoom ?: 6f,
                            tiltDegrees = 0f,
                            durationMs = (clauseDuration ?: 4_000L).coerceIn(1_000L, 3_600_000L),
                            transitionMs = 600L,
                            vehicleType = VehicleType.NONE,
                            mapStyleOverride = clauseStyle,
                            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                        )
                    )
                    addedNewContent = true
                    continue
                }

                // 4. Places / Countries / Route line / Map-Emerging Vector Army Marching
                val clausePlaces = extractOrderedPlaces(clause, corrections, extraPlaces)
                val isEmergeMarch = isEmergeMarchClause(cLower, learnedRules)

                if (clausePlaces.isNotEmpty() || isEmergeMarch) {
                    val requestedClauseDur = (clauseDuration ?: if (isEmergeMarch) 6_000L else (clausePlaces.size.coerceAtLeast(1) * 4_500L))
                        .coerceIn(1_000L, 3_600_000L)
                    val clauseTilt = inferTiltDegrees(cLower, inferredTilt)
                    val isExplicitRouteLine = isRouteLineClause(cLower, learnedRules)
                    val isDrawCountry = isDrawBorderClause(cLower, learnedRules)
                    val isOrbit = cLower.contains("orbit") || cLower.contains("360") || cLower.contains("অরবিট")
                    val marchVeh = inferExplicitVehicle(cLower, learnedRules)
                        ?: allPriorScenes.lastOrNull { it.vehicleType == VehicleType.ARMY || it.vehicleType == VehicleType.PEOPLE }?.vehicleType
                        ?: VehicleType.ARMY

                    if (isEmergeMarch && clausePlaces.size <= 1) {
                        // Contextual 1-country or zero-country marching ("এবার আমেরিকার থেকে সেনাবাহিনী উঠে হাঁটতে থাকবে")
                        val catalog = extraPlaces + WorldPlaces.allPlaces
                        val existingTail = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                        val originPlace = clausePlaces.firstOrNull() ?: existingTail?.let { tail ->
                            catalog.firstOrNull { it.nameEn.equals(tail.placeName, ignoreCase = true) }
                                ?: PlaceEntry(tail.placeName, tail.placeName, "Country", tail.lat, tail.lon, tail.zoom, "Country")
                        }
                        val counterScene = allPriorScenes.lastOrNull {
                            it.sceneType != SceneType.BLANK_PAUSE &&
                                it.sceneType != SceneType.TEXT_TITLE_CARD &&
                                originPlace != null &&
                                !it.placeName.equals(originPlace.nameEn, ignoreCase = true) &&
                                !it.placeName.contains("&") &&
                                !it.placeName.contains("⚔")
                        }
                        if (originPlace != null && counterScene != null) {
                            val counterPlace = catalog.firstOrNull { it.nameEn.equals(counterScene.placeName, ignoreCase = true) }
                                ?: PlaceEntry(counterScene.placeName, counterScene.placeName, "Country", counterScene.lat, counterScene.lon, counterScene.zoom, "Country")

                            // Ensure origin scene exists right before the march leg so MapCanvasRenderer marches from origin -> counter
                            if (existingTail == null || !existingTail.placeName.equals(originPlace.nameEn, ignoreCase = true)) {
                                builtScenes.add(
                                    AnimationScene(
                                        sceneType = if (WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                                        placeName = originPlace.nameEn,
                                        subtitle = originPlace.nameBn,
                                        lat = originPlace.lat,
                                        lon = originPlace.lon,
                                        zoom = originPlace.defaultZoom,
                                        tiltDegrees = clauseTilt,
                                        durationMs = 2_000L,
                                        transitionMs = 800L,
                                        highlightCountry = if (WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null) originPlace.nameEn else null,
                                        borderColorHex = clauseColor ?: distinctCountryColor(allPriorScenes.size),
                                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                    )
                                )
                            }
                            val priorLayers = collectHighlightedLayersForCompare(
                                baseScenesSeed + builtScenes,
                                listOf(originPlace, counterPlace),
                                null,
                                inferredStyle
                            )
                            val originColor = priorLayers.firstOrNull { it.countryName.equals(originPlace.nameEn, ignoreCase = true) }?.colorHex
                                ?: clauseColor
                                ?: distinctCountryColor(allPriorScenes.size)
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = SceneType.ROUTE_JOURNEY,
                                    placeName = counterPlace.nameEn,
                                    subtitle = "${originPlace.nameEn} Forces → ${counterPlace.nameEn}",
                                    lat = counterPlace.lat,
                                    lon = counterPlace.lon,
                                    zoom = counterPlace.defaultZoom,
                                    tiltDegrees = maxOf(22f, clauseTilt),
                                    durationMs = requestedClauseDur,
                                    transitionMs = minOf(requestedClauseDur - 200L, (requestedClauseDur * 0.85f).toLong()).coerceAtLeast(800L),
                                    transition = inferredTransition,
                                    easingCurve = inferredEasing,
                                    markerStyle = MarkerStyle.entries[(allPriorScenes.size + 1) % MarkerStyle.entries.size],
                                    vehicleType = marchVeh,
                                    emergeOriginFromMap = true,
                                    highlightCountry = if (WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null) originPlace.nameEn else null,
                                    borderColorHex = originColor,
                                    extraHighlightCountries = priorLayers,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                            addedNewContent = true
                            continue
                        } else if (originPlace != null) {
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = if (WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                                    placeName = originPlace.nameEn,
                                    subtitle = originPlace.nameBn,
                                    lat = originPlace.lat,
                                    lon = originPlace.lon,
                                    zoom = originPlace.defaultZoom,
                                    tiltDegrees = clauseTilt,
                                    durationMs = requestedClauseDur,
                                    transitionMs = minOf(1_500L, requestedClauseDur / 2),
                                    vehicleType = marchVeh,
                                    emergeOriginFromMap = true,
                                    highlightCountry = if (WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null) originPlace.nameEn else null,
                                    borderColorHex = clauseColor ?: distinctCountryColor(allPriorScenes.size),
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                            addedNewContent = true
                            continue
                        }
                    }

                    if ((isExplicitRouteLine || isEmergeMarch) && clausePlaces.size >= 2) {
                        // Direct A -> B route or marching squad animation keeping prior country colors!
                        val fromPlace = clausePlaces.first()
                        val priorLayers = collectHighlightedLayersForCompare(allPriorScenes, clausePlaces, clauseColor, inferredStyle)

                        val existingTail = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                        val needStartStop = existingTail == null || !existingTail.placeName.equals(fromPlace.nameEn, ignoreCase = true)
                        val stopsToEmit = if (needStartStop && !shouldAppendToExisting) clausePlaces else clausePlaces.drop(if (needStartStop) 0 else 1)
                        val count = stopsToEmit.size.coerceAtLeast(1)
                        val baseDur = (requestedClauseDur / count).coerceIn(1_000L, 3_600_000L)
                        val remainderMs = (requestedClauseDur - baseDur * count).coerceAtLeast(0L)

                        stopsToEmit.forEachIndexed { idx, place ->
                            val stopDur = if (idx == stopsToEmit.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                            val prevStop = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                            val vehicle = if (isEmergeMarch) marchVeh else inferVehicleForLeg(cLower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                            val type = if (idx == 0 && prevStop == null) SceneType.FLY_TO_PLACE else SceneType.ROUTE_JOURNEY
                            val forceColor = priorLayers.firstOrNull { it.countryName.equals(fromPlace.nameEn, ignoreCase = true) }?.colorHex
                                ?: clauseColor
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = type,
                                    placeName = place.nameEn,
                                    subtitle = if (isEmergeMarch) "${fromPlace.nameEn} Forces → ${place.nameEn}" else if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                                    lat = place.lat,
                                    lon = place.lon,
                                    zoom = place.defaultZoom,
                                    tiltDegrees = clauseTilt,
                                    durationMs = stopDur,
                                    transitionMs = if (isEmergeMarch) minOf(stopDur - 200L, (stopDur * 0.85f).toLong()).coerceAtLeast(800L) else minOf(1_600L, stopDur / 2),
                                    transition = inferredTransition,
                                    easingCurve = inferredEasing,
                                    markerStyle = MarkerStyle.entries[(allPriorScenes.size + idx) % MarkerStyle.entries.size],
                                    vehicleType = vehicle,
                                    emergeOriginFromMap = isEmergeMarch,
                                    highlightCountry = if (WorldAtlasData.findCountryHighlight(place.nameEn) != null) place.nameEn else null,
                                    borderColorHex = forceColor,
                                    extraHighlightCountries = priorLayers,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                        }
                        addedNewContent = true
                    } else if (clausePlaces.isNotEmpty()) {
                        val baseDur = (requestedClauseDur / clausePlaces.size).coerceIn(1_000L, 3_600_000L)
                        val remainderMs = (requestedClauseDur - baseDur * clausePlaces.size).coerceAtLeast(0L)
                        clausePlaces.forEachIndexed { idx, place ->
                            val stopDur = if (idx == clausePlaces.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                            val hasBorder = WorldAtlasData.findCountryHighlight(place.nameEn) != null
                            val isCountry = place.category == "Country" || isDrawCountry
                            val type = when {
                                isOrbit -> SceneType.ORBIT_360
                                isCountry && hasBorder -> SceneType.COUNTRY_HIGHLIGHT
                                idx > 0 || (baseScenesSeed + builtScenes).isNotEmpty() -> SceneType.ROUTE_JOURNEY
                                else -> SceneType.FLY_TO_PLACE
                            }
                            val prevStop = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                            val vehicle = inferVehicleForLeg(cLower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                            val assignedColor = clauseColor ?: if (type == SceneType.COUNTRY_HIGHLIGHT) distinctCountryColor((baseScenesSeed + builtScenes).size) else null
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = type,
                                    placeName = place.nameEn,
                                    subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                                    lat = place.lat,
                                    lon = place.lon,
                                    zoom = place.defaultZoom,
                                    bearing = if (isOrbit) 45f else 0f,
                                    tiltDegrees = if (isOrbit) maxOf(34f, clauseTilt) else clauseTilt,
                                    durationMs = stopDur,
                                    transitionMs = minOf(1_500L, stopDur / 2),
                                    transition = inferredTransition,
                                    easingCurve = inferredEasing,
                                    markerStyle = MarkerStyle.entries[(allPriorScenes.size + idx) % MarkerStyle.entries.size],
                                    vehicleType = vehicle,
                                    mapStyleOverride = clauseStyle,
                                    highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                                    borderColorHex = assignedColor,
                                    borderDrawSpeedSlow = clauseSlowDraw,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                        }
                        addedNewContent = true
                    }
                }
            }
        }

        // Single-clause non-append fallback
        if (builtScenes.isEmpty() && !addedNewContent) {
            val explicitDurationMs = extractDurationMs(lower)
            val extractedStops = extractOrderedPlaces(normalized, corrections, extraPlaces)
            val singleColor = inferColorHex(lower, learnedRules)
            val singleSlow = isSlowDrawClause(lower, learnedRules)
            val singleDraw = isDrawBorderClause(lower, learnedRules)

            if (isBlankClause(lower, learnedRules) && extractedStops.isEmpty()) {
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
                    val hasBorder = WorldAtlasData.findCountryHighlight(place.nameEn) != null
                    val type = when {
                        (place.category == "Country" || singleDraw) && hasBorder -> SceneType.COUNTRY_HIGHLIGHT
                        idx == 0 -> SceneType.FLY_TO_PLACE
                        else -> SceneType.ROUTE_JOURNEY
                    }
                    val prevStop = finalStops.getOrNull(idx - 1)
                    val vehicle = inferVehicleForLeg(lower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                    builtScenes.add(
                        AnimationScene(
                            sceneType = type,
                            placeName = place.nameEn,
                            subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                            lat = place.lat,
                            lon = place.lon,
                            zoom = place.defaultZoom,
                            bearing = if (inferredTransition == TransitionStyle.ORBIT_SWEEP) ((idx * 30f) - 20f) else 0f,
                            tiltDegrees = inferredTilt,
                            durationMs = stopDur,
                            transitionMs = minOf(1_600L, stopDur / 2),
                            transition = inferredTransition,
                            easingCurve = inferredEasing,
                            markerStyle = MarkerStyle.entries[idx % MarkerStyle.entries.size],
                            vehicleType = vehicle,
                            highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                            borderColorHex = singleColor,
                            borderDrawSpeedSlow = singleSlow,
                            accentColorHex = inferredStyle.accentHex
                        )
                    )
                }
            }
        }

        val combinedScenes = baseScenesSeed + builtScenes
        val cappedScenes = enforceOneHourCap(combinedScenes)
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

    private fun splitPromptClauses(normalized: String): List<String> = normalized
        .split(Regex("""(?i)\s*(?:তারপরে|তারপর|এরপর|\bthen\b|;|।)\s*|\s+(?=এবার\b|এখন\b)"""))
        .map { it.trim() }
        .filter { it.isNotBlank() }

    private fun isFollowUpAppendPrompt(
        lower: String,
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule>
    ): Boolean {
        if (isDualPreparationClause(lower, learnedRules)) return true
        if (isCompareCountriesClause(lower, learnedRules)) return true
        if (isEmergeMarchClause(lower, learnedRules) &&
            listOf("থেকে", "উঠে", "উঠবে", "সেও", "ওখান", "from", "walk", "march").any { lower.contains(it) }
        ) return true
        return listOf("এবার", "এখন", "তারপর", "তারপরে", "এরপর", "আরও", "next ", "now ", "also ")
            .any { lower.startsWith(it) }
    }

    private fun isFollowUpModificationClause(lower: String): Boolean {
        return listOf("এটা", "এটার", "এইটার", "আগের", "একে ", "এটার ", "কালার", "রঙ", "রং", "থাকবে", "আস্তে", "ধীরে")
            .any { lower.contains(it) }
    }

    private fun collectHighlightedLayersForCompare(
        priorScenes: List<AnimationScene>,
        explicitInClause: List<PlaceEntry>,
        overrideColor: Int?,
        style: MapStyle
    ): List<HighlightedCountryLayer> {
        val map = linkedMapOf<String, HighlightedCountryLayer>()
        // Include countries highlighted in prior scenes preserving their colors
        priorScenes.forEach { s ->
            s.extraHighlightCountries.forEach { layer ->
                if (WorldAtlasData.findCountryHighlight(layer.countryName) != null) {
                    map[layer.countryName] = layer
                }
            }
            val cName = s.highlightCountry ?: if (WorldAtlasData.findCountryHighlight(s.placeName) != null) s.placeName else null
            if (cName != null && WorldAtlasData.findCountryHighlight(cName) != null) {
                map[cName] = HighlightedCountryLayer(cName, s.borderColorHex ?: s.accentColorHex)
            }
        }
        // Add any countries explicitly named in the compare clause itself
        explicitInClause.forEach { p ->
            if (WorldAtlasData.findCountryHighlight(p.nameEn) != null && !map.containsKey(p.nameEn)) {
                map[p.nameEn] = HighlightedCountryLayer(p.nameEn, overrideColor ?: style.accentHex)
            }
        }
        val list = map.values.toList()
        return if (list.size > 4) list.takeLast(4) else list
    }

    private fun collectColorsForCountries(
        priorScenes: List<AnimationScene>,
        places: List<PlaceEntry>,
        clauseColor: Int?
    ): List<HighlightedCountryLayer> {
        val colorByCountry = mutableMapOf<String, Int>()
        priorScenes.forEach { s ->
            s.extraHighlightCountries.forEach { colorByCountry[it.countryName] = it.colorHex }
            val cName = s.highlightCountry ?: s.placeName
            if (WorldAtlasData.findCountryHighlight(cName) != null && s.borderColorHex != null) {
                colorByCountry[cName] = s.borderColorHex
            }
        }
        return places.mapNotNull { p ->
            if (WorldAtlasData.findCountryHighlight(p.nameEn) == null) null
            else HighlightedCountryLayer(p.nameEn, colorByCountry[p.nameEn] ?: clauseColor ?: 0xFF00E5FF.toInt())
        }
    }

    private fun distinctCountryColor(idx: Int): Int {
        val palette = listOf(
            0xFFFF3B30.toInt(), // Red
            0xFF2979FF.toInt(), // Blue
            0xFF00E676.toInt(), // Green
            0xFFFFD600.toInt(), // Yellow
            0xFFFF4081.toInt()  // Pink
        )
        return palette[idx % palette.size]
    }

    private fun collectDualMarchUnits(
        priorScenes: List<AnimationScene>,
        layers: List<HighlightedCountryLayer>,
        defaultVehicle: VehicleType,
        extraPlaces: List<PlaceEntry>
    ): List<MarchingUnitLayer> {
        val out = mutableListOf<MarchingUnitLayer>()
        val catalog = extraPlaces + WorldPlaces.allPlaces
        val colorByCountry = layers.associate { it.countryName.lowercase() to it.colorHex }

        // Extract actual ROUTE_JOURNEY legs from prior scenes
        for (i in priorScenes.indices) {
            val s = priorScenes[i]
            if (s.sceneType == SceneType.ROUTE_JOURNEY &&
                (s.emergeOriginFromMap || s.vehicleType == VehicleType.ARMY || s.vehicleType == VehicleType.PEOPLE)
            ) {
                val prev = priorScenes.subList(0, i)
                    .lastOrNull { it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD }
                if (prev != null && !prev.placeName.equals(s.placeName, ignoreCase = true)) {
                    val col = s.borderColorHex ?: colorByCountry[prev.placeName.lowercase()] ?: distinctCountryColor(out.size)
                    if (out.none { it.originName.equals(prev.placeName, true) && it.targetName.equals(s.placeName, true) }) {
                        out.add(
                            MarchingUnitLayer(
                                originName = prev.placeName,
                                originLat = prev.lat,
                                originLon = prev.lon,
                                targetName = s.placeName,
                                targetLat = s.lat,
                                targetLon = s.lon,
                                vehicleType = s.vehicleType,
                                colorHex = col,
                                emergeFromMap = true
                            )
                        )
                    }
                }
            }
        }

        // If fewer than 2 units and we have 2+ highlighted countries, synthesize opposing marching forces!
        if (out.size < 2 && layers.size >= 2) {
            val a = layers[0]
            val b = layers[1]
            val pA = catalog.firstOrNull { it.nameEn.equals(a.countryName, ignoreCase = true) }
            val pB = catalog.firstOrNull { it.nameEn.equals(b.countryName, ignoreCase = true) }
            if (pA != null && pB != null) {
                if (out.none { it.originName.equals(pA.nameEn, true) }) {
                    out.add(
                        MarchingUnitLayer(
                            originName = pA.nameEn,
                            originLat = pA.lat,
                            originLon = pA.lon,
                            targetName = pB.nameEn,
                            targetLat = pB.lat,
                            targetLon = pB.lon,
                            vehicleType = defaultVehicle,
                            colorHex = a.colorHex,
                            emergeFromMap = true
                        )
                    )
                }
                if (out.none { it.originName.equals(pB.nameEn, true) }) {
                    out.add(
                        MarchingUnitLayer(
                            originName = pB.nameEn,
                            originLat = pB.lat,
                            originLon = pB.lon,
                            targetName = pA.nameEn,
                            targetLat = pA.lat,
                            targetLon = pA.lon,
                            vehicleType = defaultVehicle,
                            colorHex = b.colorHex,
                            emergeFromMap = true
                        )
                    )
                }
            }
        }
        return out
    }

    private fun computeBoundingCamera(
        layers: List<HighlightedCountryLayer>,
        extraPlaces: List<PlaceEntry>
    ): Triple<Double, Double, Float> {
        val catalog = extraPlaces + WorldPlaces.allPlaces
        val coords = layers.mapNotNull { layer ->
            catalog.firstOrNull { it.nameEn.equals(layer.countryName, ignoreCase = true) }
        }
        if (coords.isEmpty()) return Triple(25.0, 60.0, 3.0f)

        val minLat = coords.minOf { it.lat }
        val maxLat = coords.maxOf { it.lat }
        val minLon = coords.minOf { it.lon }
        val maxLon = coords.maxOf { it.lon }

        val midLat = (minLat + maxLat) * 0.5
        val rawLonSpan = maxLon - minLon
        val (midLon, lonSpan) = if (rawLonSpan > 180.0 && coords.size == 2) {
            // Wrap across the Pacific for shorter distance
            var m = (minLon + 360.0 + maxLon) * 0.5
            while (m > 180.0) m -= 360.0
            m to (360.0 - rawLonSpan)
        } else {
            ((minLon + maxLon) * 0.5) to rawLonSpan
        }
        val span = maxOf(abs(maxLat - minLat), lonSpan).coerceAtLeast(8.0)

        val fitZoom = when {
            span > 130.0 -> 1.45f
            span > 95.0 -> 1.85f
            span > 65.0 -> 2.35f
            span > 40.0 -> 2.95f
            span > 22.0 -> 3.7f
            else -> 4.5f
        }
        return Triple(midLat, midLon, fitZoom)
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

    private fun hasLearnedRule(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>, tag: String): Boolean =
        rules.any { it.intentTag == tag && lower.contains(it.phrase) }

    private fun isBlankClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "BLANK_PAUSE") ||
            listOf("কিছু দেখাবে না", "কিছুই দেখাবে না", "ফাঁকা", "blank", "black screen", "nothing", "pause")
                .any { lower.contains(it) }

    private fun isTitleClause(lower: String): Boolean =
        listOf("টাইটেল", "লেখা দেখাও", "title", "chapter", "text card")
            .any { lower.contains(it) }

    private fun isDualPreparationClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "DUAL_PREPARATION_CAM") ||
            listOf(
                "প্রস্তুতি", "দুজনের", "দুই দৃশ্য", "দৃশ্যরহাটা", "দুই দেশ", "তারা কি করছে", "তারা কী করছে",
                "মুখোমুখি", "ক্যামেরা এমন", "ক্যামেরা সব", "ক্যামেরাগুলো",
                "preparation", "preparing", "both forces", "both sides", "face off", "showdown", "wide camera", "overview"
            ).any { lower.contains(it) }

    private fun isEmergeMarchClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "EMERGE_FROM_MAP") ||
            hasLearnedRule(lower, rules, "VEHICLE_ARMY") ||
            hasLearnedRule(lower, rules, "VEHICLE_PEOPLE") ||
            listOf(
                "ম্যাপ থেকে", "মানচিত্র থেকে", "মাঠ থেকে", "থেকে উঠ", "উঠে", "উঠবে", "উঠছে",
                "হাঁটতে", "হাঁটবে", "হাঁটছে", "হেঁটে", "টুক টুক", "পায়ে", "পায়ে",
                "সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "মানুষজন", "দলবল", "জনগণ", "যোদ্ধা", "ভেক্টর",
                "march", "walk", "troops", "army", "soldier", "people", "crowd", "emerge", "rise"
            ).any { lower.contains(it) }

    private fun isCompareCountriesClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "COMPARE_BOTH") ||
            listOf(
                "এই দুটো", "দুটো মানচিত্র", "দুটি মানচিত্র", "দুটো দেশ", "দুটি দেশ",
                "একসাথে দেখাও", "সবগুলো দেখাও", "এক স্ক্রিনে", "একই স্ক্রিনে",
                "show both", "both maps", "both countries", "compare"
            ).any { lower.contains(it) }

    private fun isDrawBorderClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "DRAW_COUNTRY") ||
            listOf(
                "আঁকো", "আঁক", "এঁকে", "একে", "আন্ডারলাইন", "মার্ক", "হাইলাইট",
                "বর্ডার", "সীমানা", "কালি", "মানচিত্র", "ম্যাপটা", "মাঠ দেখাও", "মাঠটা",
                "underline", "draw", "mark", "highlight", "border", "outline"
            ).any { lower.contains(it) }

    private fun isSlowDrawClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "DRAW_SLOW") ||
            listOf("আস্তে", "ধীরে", "slow", "slowly", "gradual").any { lower.contains(it) }

    private fun isRouteLineClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        listOf(
            "রেখা টানো", "রেখা টান", "দাগ টানো", "উপর দিয়ে", "উপর দিয়ে",
            "যানবাহন", "draw line", "flight path", "from "
        ).any { lower.contains(it) } ||
            inferExplicitVehicle(lower, rules) != null ||
            (lower.contains("থেকে") && (lower.contains("যা") || lower.contains("line") || lower.contains("route") || lower.contains("->")))

    private fun inferColorHex(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Int? {
        val ruleColor = rules.firstOrNull { lower.contains(it.phrase) && it.intentTag.startsWith("COLOR_") }?.intentTag
        if (ruleColor != null) {
            return when (ruleColor) {
                "COLOR_RED" -> 0xFFFF3B30.toInt()
                "COLOR_BLUE" -> 0xFF2979FF.toInt()
                "COLOR_GREEN" -> 0xFF00E676.toInt()
                "COLOR_YELLOW" -> 0xFFFFD600.toInt()
                "COLOR_PINK" -> 0xFFFF4081.toInt()
                "COLOR_ORANGE" -> 0xFFFF9100.toInt()
                "COLOR_PURPLE" -> 0xFFAA00FF.toInt()
                "COLOR_WHITE" -> 0xFFFFFFFF.toInt()
                else -> null
            }
        }
        return when {
            listOf("লাল", "red", "crimson").any { lower.contains(it) } -> 0xFFFF3B30.toInt()
            listOf("নীল", "blue", "আকাশি", "sky").any { lower.contains(it) } -> 0xFF2979FF.toInt()
            listOf("সবুজ", "green", "emerald").any { lower.contains(it) } -> 0xFF00E676.toInt()
            listOf("হলুদ", "সোনালি", "yellow", "gold").any { lower.contains(it) } -> 0xFFFFD600.toInt()
            listOf("গোলাপি", "গোলাপী", "pink", "magenta").any { lower.contains(it) } -> 0xFFFF4081.toInt()
            listOf("কমলা", "orange").any { lower.contains(it) } -> 0xFFFF9100.toInt()
            listOf("বেগুনি", "purple", "violet").any { lower.contains(it) } -> 0xFFAA00FF.toInt()
            listOf("সাদা", "white").any { lower.contains(it) } -> 0xFFFFFFFF.toInt()
            listOf("সায়ান", "cyan", "teal").any { lower.contains(it) } -> 0xFF00E5FF.toInt()
            else -> null
        }
    }

    fun snapScenesToBeats(
        scenes: List<AnimationScene>,
        beatsMs: List<Long>
    ): List<AnimationScene> {
        if (scenes.size <= 1 || beatsMs.isEmpty()) return scenes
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
        corrections: MutableList<String>,
        extraPlaces: List<PlaceEntry> = emptyList()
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
                    val rawPhrase = slice.joinToString(" ")
                    val phrase = if (windowSize == 1) stripBengaliInflection(rawPhrase) else rawPhrase
                    val matchResult = matchBestPlace(phrase, allowFuzzy = windowSize == 1 || phrase.length >= 4, extraPlaces = extraPlaces)
                    if (matchResult != null) {
                        val (place, wasCorrected) = matchResult
                        if (found.lastOrNull()?.nameEn != place.nameEn) {
                            found.add(place)
                            if (wasCorrected) {
                                corrections.add("“$rawPhrase” → ${place.nameEn}")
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

    /**
     * Strips common Bengali case suffixes ("ের", "তে", "কে", "য়ে", "য়", "ে") so inflections like
     * "জাপানের", "আফগানিস্তানে", "ঢাকায়" match "জাপান", "আফগানিস্তান", "ঢাকা" directly.
     */
    private fun stripBengaliInflection(word: String): String {
        val suffixes = listOf("ের", "তে", "কে", "য়ে", "য়", "ে", "র", "টা", "টি")
        if (word.length <= 3) return word
        for (suf in suffixes) {
            if (word.endsWith(suf) && word.length - suf.length >= 3) {
                return word.removeSuffix(suf)
            }
        }
        return word
    }

    private fun matchBestPlace(
        phrase: String,
        allowFuzzy: Boolean,
        extraPlaces: List<PlaceEntry> = emptyList()
    ): Pair<PlaceEntry, Boolean>? {
        val q = phrase.trim().lowercase()
        if (q.length < 2) return null
        val catalog = if (extraPlaces.isEmpty()) WorldPlaces.allPlaces else (extraPlaces + WorldPlaces.allPlaces)

        for (place in catalog) {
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

        for (place in catalog) {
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

    private fun inferTiltDegreesOrNull(lower: String): Float? = when {
        listOf("2d", "flat", "top-down", "ফ্ল্যাট").any { lower.contains(it) } -> 0f
        listOf("3d", "drone", "orbit", "mountain", "পাহাড়", "পাহাড়", "থ্রিডি", "ড্রোন", "অরবিট")
            .any { lower.contains(it) } -> 38f
        else -> null
    }

    private fun inferTiltDegrees(lower: String, defaultTilt: Float): Float =
        inferTiltDegreesOrNull(lower) ?: defaultTilt.coerceIn(0f, 55f)

    private fun inferEasingCurve(lower: String, defaultEasing: EasingCurve): EasingCurve = when {
        listOf("fast", "snap", "beat", "দ্রুত", "বিট").any { lower.contains(it) } -> EasingCurve.SLOW_IN_FAST_OUT
        listOf("slow", "smooth", "calm", "শান্ত", "স্লো").any { lower.contains(it) } -> EasingCurve.FAST_IN_SLOW_OUT
        listOf("linear", "constant", "সমান").any { lower.contains(it) } -> EasingCurve.LINEAR
        else -> defaultEasing
    }

    private fun inferExplicitVehicle(
        lower: String,
        rules: List<AdaptivePreferenceEngine.LearnedRule>
    ): VehicleType? {
        val ruleVeh = rules.firstOrNull { lower.contains(it.phrase) && it.intentTag.startsWith("VEHICLE_") }?.intentTag
        if (ruleVeh != null) {
            return when (ruleVeh) {
                "VEHICLE_CAR" -> VehicleType.CAR
                "VEHICLE_AIRPLANE" -> VehicleType.AIRPLANE
                "VEHICLE_SHIP" -> VehicleType.SHIP
                "VEHICLE_TRAIN" -> VehicleType.TRAIN
                "VEHICLE_DRONE" -> VehicleType.DRONE
                "VEHICLE_ARMY" -> VehicleType.ARMY
                "VEHICLE_PEOPLE" -> VehicleType.PEOPLE
                else -> null
            }
        }
        return when {
            listOf("সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "যোদ্ধা", "army", "soldier", "troops", "military", "infantry")
                .any { lower.contains(it) } -> VehicleType.ARMY
            listOf("মানুষজন", "মানুষ", "দলবল", "জনগণ", "people", "crowd", "villagers", "marchers")
                .any { lower.contains(it) } -> VehicleType.PEOPLE
            listOf("no vehicle", "none", "পিন").any { lower.contains(it) } -> VehicleType.NONE
            listOf("drone", "ড্রোন", "fpv").any { lower.contains(it) } -> VehicleType.DRONE
            listOf("train", "rail", "ট্রেন", "রেল").any { lower.contains(it) } -> VehicleType.TRAIN
            listOf("ship", "boat", "cruise", "জাহাজ", "নৌকা").any { lower.contains(it) } -> VehicleType.SHIP
            listOf("car", "bus", "drive", "road", "গাড়ি", "গাড়ি", "বাস").any { lower.contains(it) } -> VehicleType.CAR
            listOf("plane", "flight", "fly", "বিমান").any { lower.contains(it) } -> VehicleType.AIRPLANE
            else -> null
        }
    }

    private fun inferVehicleForLeg(
        lower: String,
        prevLat: Double?,
        prevLon: Double?,
        target: PlaceEntry,
        rules: List<AdaptivePreferenceEngine.LearnedRule> = emptyList()
    ): VehicleType {
        inferExplicitVehicle(lower, rules)?.let { return it }
        if (target.category == "Island") return VehicleType.SHIP
        if (prevLat != null && prevLon != null) {
            val km = haversineKm(prevLat, prevLon, target.lat, target.lon)
            return if (km < 450.0) VehicleType.CAR else VehicleType.AIRPLANE
        }
        return VehicleType.AIRPLANE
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
