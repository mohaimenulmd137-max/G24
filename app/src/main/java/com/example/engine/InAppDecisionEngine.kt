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
        "to", "then", "and", "via", "towards", "into", "from", "toward", "over", "above",
        "থেকে", "হয়ে", "হয়ে", "তারপর", "তারপরে", "এরপর", "এবং", "ও", "দিয়ে", "দিয়ে", "যাবে", "যাও", "পর্যন্ত", "আর", "দিকে"
    )

    private val multiWordPlaceTokens: Set<String> by lazy {
        WorldPlaces.allPlaces
            .flatMap { listOf(it.nameEn, it.nameBn) + it.aliases }
            .map { normalizeBengaliNukta(it.trim().lowercase()) }
            .filter { it.contains(' ') || it.contains('-') }
            .flatMap { it.split(Regex("""[\s-]+""")) }
            .filter { it.length >= 2 && it !in stopConnectors }
            .toSet()
    }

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
        "missile", "missiles", "rocket", "rockets", "warhead", "ballistic", "nuke", "nuclear", "bomb",
        "strike", "impact", "crater", "hole", "fire", "flame", "flames", "burn", "burning", "explode",
        "explosion", "blast", "sky", "air", "space", "hit", "hits", "land", "lands", "crash", "crashes",
        "capital", "territory", "ground", "soil", "after", "going",
        "আমাকে", "একটা", "একটি", "ভিডিও", "ম্যাপ", "ম্যাপটা", "মানচিত্র", "মানচিত্রটা", "মাঠ", "মাঠটা", "অ্যানিমেশন",
        "বানাও", "তৈরি", "করো", "কর", "দাও", "দিবা", "দেখাও", "দেখা", "সুন্দর", "ভালো",
        "সেকেন্ড", "সেকেন্ডে", "মিনিট", "মিনিটে", "ঘন্টা", "ঘণ্টা",
        "দ্রুত", "স্লো", "আস্তে", "ধীরে", "রাত", "ডার্ক", "স্যাটেলাইট", "ভ্রমণ", "রুট",
        "বিট", "সিঙ্ক", "অডিও", "সহ", "সাথে", "দিয়ে", "দিয়ে", "করতে", "চাই", "চাচ্ছি", "যেতে", "যাব", "যাবে",
        "যাওয়ার", "যাওয়ার", "যায়", "যায়", "যাইতেছে", "যাচ্ছে", "যাচ্ছি", "গিয়ে", "গিয়ে", "পরে", "পর", "দের", "রাজধানী",
        "যাত্রা", "শহর", "দেশ", "দেশের", "স্থান", "সব", "পৃথিবীর", "প্রথমে", "সর্বপ্রথম", "প্রথম", "হাইলাইট", "বিরতি",
        "কিছু", "দেখাবে", "দেখতে", "না", "নাই", "নেই", "ফাঁকা", "আঁকো", "আঁক", "এঁকে", "একে", "আন্ডারলাইন", "মার্ক",
        "বর্ডার", "বডার", "সীমানা", "সীমান্ত", "কালি", "রঙ", "রং", "রেখা", "টানো", "টান", "দাগ", "উপর", "উপরে", "দিকে",
        "লাল", "নীল", "সবুজ", "হলুদ", "সোনালি", "কমলা", "গোলাপি", "গোলাপী", "বেগুনি", "সাদা", "সায়ান",
        "দুটো", "দুটি", "দুই", "একসাথে", "একই", "স্ক্রিনে", "স্কিনে", "আমি", "আমরা", "তুমি", "সে", "সেও", "তারা", "তাদের",
        "এবার", "এখন", "এটা", "এটার", "এই", "ওই", "ওখান", "ওখানে", "সেখান", "সেখানে", "থাকবে", "হোক", "যাই", "তবে", "কোনো", "কোন",
        "এ", "তে", "এর", "কে", "র", "চলো", "নিয়ে", "নিয়ে", "ঘুরে", "আসি", "আসুন", "শুধু", "খালি",
        "লাগাও", "লাগবে", "লাগবেনা", "লাগতেছে", "দরকার", "কখনো", "কিন্তু", "তবুও", "তাও", "একদম", "একেবারে",
        "করবে", "দিবে", "দেবে", "দিও", "বলিনি",
        "সোজা", "সুজা", "টুক", "টুকর", "পায়ে", "পায়ে", "হাঁটতে", "হাঁটবে", "হাঁটছে", "হেঁটে", "হাঁটা",
        "উঠবে", "উঠে", "উঠছে", "দাঁড়াবে", "সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "দল", "দলবল", "মানুষ", "মানুষজন", "জনগণ", "যোদ্ধা", "ভেক্টর",
        "প্রস্তুতি", "দুজনের", "দৃশ্য", "দৃশ্যটা", "দৃশ্যরহাটা", "ক্যামেরা", "ক্যামেরাগুলো", "কেমন", "ভাবে", "রাখো", "রাখ", "বোঝা", "কী", "কি", "করছে",
        "বলল", "বললেই", "বলে", "ঠিক", "যাইহোক", "এমন", "যেন", "হচ্ছে", "হয়ে", "হয়ে", "হয়", "হয়", "হলো", "উল্টো", "পাল্টা", "মুখোমুখি",
        "মিসাইল", "মিসাইলডা", "মিসাইলটা", "রকেট", "রকেটটা", "ক্ষেপণাস্ত্র", "ক্ষেপনাস্ত্র", "বোমা",
        "আকাশ", "আকাশে", "আকাশপথ", "আকাশপথে", "পথ", "পথে", "পড়বে", "পড়বে", "পড়ে", "পড়ে", "পড়লো", "পড়লো",
        "ভূখণ্ড", "ভূখণ্ডে", "ভূখন্ড", "ভূখন্ডে", "মাটি", "মাটিতে", "জমিন", "জমিনে", "এলাকা", "এলাকায়", "জায়গায়", "জায়গায়",
        "গর্ত", "আগুন", "আগুনে", "জ্বলবে", "জ্বলে", "ধরে", "ধরবে", "বিস্ফোরণ", "আঘাত", "হামলা", "উড়ে", "উড়ে", "উড়বে", "উড়বে",
        "নিক্ষেপ", "ছোড়া", "ছোঁড়া", "ছাড়া", "ছাড়া", "ছাড়াই", "ছাড়াই", "ধ্বংস", "ক্ষতি", "ধসে", "বাজে", "বিভিন্ন", "তো", "বা", "নাকি",
        "বিমান", "প্লেন", "ফ্লাইট", "উড়োজাহাজ", "উড়োজাহাজ", "হেলিকপ্টার", "চপার", "গাড়ি", "গাড়ি", "বাস", "ট্রাক", "বাইক",
        "ট্রেন", "রেল", "মেট্রো", "জাহাজ", "নৌকা", "বোট", "লঞ্চ", "স্টিমার", "ড্রোন", "থ্রিডি",
        "plane", "flight", "helicopter", "chopper", "car", "bus", "train", "ship", "boat", "3d", "flat"
    )

    private val countryCapitalNames = mapOf(
        "Bangladesh" to "Dhaka",
        "India" to "New Delhi",
        "Pakistan" to "Islamabad",
        "Nepal" to "Kathmandu",
        "Bhutan" to "Thimphu",
        "Sri Lanka" to "Colombo",
        "South Korea" to "Seoul",
        "Japan" to "Tokyo",
        "China" to "Beijing",
        "Taiwan" to "Taipei",
        "Thailand" to "Bangkok",
        "Malaysia" to "Kuala Lumpur",
        "Indonesia" to "Jakarta",
        "Vietnam" to "Hanoi",
        "Philippines" to "Manila",
        "Saudi Arabia" to "Riyadh",
        "UAE" to "Abu Dhabi",
        "Qatar" to "Doha",
        "Oman" to "Muscat",
        "Kuwait" to "Kuwait City",
        "Turkey" to "Ankara",
        "Iran" to "Tehran",
        "Iraq" to "Baghdad",
        "Egypt" to "Cairo",
        "United Kingdom" to "London",
        "France" to "Paris",
        "Germany" to "Berlin",
        "Italy" to "Rome",
        "Spain" to "Madrid",
        "Portugal" to "Lisbon",
        "Netherlands" to "Amsterdam",
        "Austria" to "Vienna",
        "Czechia" to "Prague",
        "Greece" to "Athens",
        "Sweden" to "Stockholm",
        "Norway" to "Oslo",
        "Iceland" to "Reykjavik",
        "Russia" to "Moscow",
        "Kenya" to "Nairobi",
        "Ethiopia" to "Addis Ababa",
        "United States" to "Washington D.C.",
        "Mexico" to "Mexico City",
        "Argentina" to "Buenos Aires"
    )

    fun analyzeAndBuildProject(
        rawPrompt: String,
        currentProject: VideoProject,
        audioTrack: AudioTrackInfo? = currentProject.audioTrack,
        learnedMemory: AdaptivePreferenceEngine.AdaptiveMemorySnapshot? = null,
        appendMode: Boolean = false
    ): GenerationResult {
        val normalized = normalizeBengaliInput(rawPrompt.trim())
        val lower = normalized.lowercase()
        val learnedRules = learnedMemory?.learnedRules ?: emptyList()

        val defaultStyle = learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredStyle ?: currentProject.mapStyle
        val inferredStyle = inferMapStyle(lower, defaultStyle)
        val inferredAspect = inferAspectRatio(lower, currentProject.aspectRatio)
        val (inferredTransition, moodLabel, beatSyncRequested) = inferMoodAndMotion(lower)
        val inferredTilt = inferTiltDegrees(lower, learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredTiltDegrees ?: 24f)
        val inferredEasing = inferEasingCurve(lower, learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredEasing ?: EasingCurve.CINEMATIC_EASE)
        val extraPlaces = learnedMemory?.learnedPlaces ?: emptyList()

        val corrections = mutableListOf<String>()

        // Split sequential clauses ("যাওয়ার পরে", "তারপর", "এরপর", "then", ";", "।", or mid-sentence "এবার"/"এখন")
        val clauses = splitPromptClauses(normalized)

        // Check whether this single-clause prompt is a conversational follow-up modification on the existing timeline
        val isReferentialModifyOnly = currentProject.scenes.isNotEmpty() &&
            clauses.size == 1 &&
            !isDualPreparationClause(lower, learnedRules) &&
            !isCompareCountriesClause(lower, learnedRules) &&
            !isEmergeMarchClause(lower, learnedRules) &&
            !isMissileClause(lower, learnedRules) &&
            !isBlankClause(lower, learnedRules) &&
            !isTitleClause(lower) &&
            extractOrderedPlaces(clauses.first(), mutableListOf(), extraPlaces).isEmpty() &&
            (appendMode || isFollowUpModificationClause(lower))

        if (isReferentialModifyOnly) {
            val cLower = clauses.first().lowercase()
            val modDur = extractDurationMs(cLower)
            val modColor = inferColorHex(cLower, learnedRules)
            val modSlow = isSlowDrawClause(cLower, learnedRules)
            val modNegatedBorder = hasNegatedBorder(cLower)
            val modDraw = isDrawBorderClause(cLower, learnedRules)
            val modVehicle = inferExplicitVehicle(cLower, learnedRules)
            val modTilt = inferTiltDegreesOrNull(cLower)
            val modStyle = inferMapStyleOrNull(cLower)

            val lastIdx = currentProject.scenes.lastIndex
            val last = currentProject.scenes[lastIdx]
            val wantsBorderUpdate = !modNegatedBorder && (modDraw || modColor != null)
            val updatedLast = last.copy(
                durationMs = modDur ?: last.durationMs,
                transitionMs = minOf(last.transitionMs, modDur ?: last.durationMs),
                sceneType = when {
                    modNegatedBorder && last.sceneType == SceneType.COUNTRY_HIGHLIGHT -> SceneType.FLY_TO_PLACE
                    wantsBorderUpdate && WorldAtlasData.findCountryHighlight(last.highlightCountry ?: last.placeName) != null ->
                        SceneType.COUNTRY_HIGHLIGHT
                    else -> last.sceneType
                },
                highlightCountry = if (modNegatedBorder) null else (
                    last.highlightCountry ?: if (wantsBorderUpdate && WorldAtlasData.findCountryHighlight(last.placeName) != null) last.placeName else null
                ),
                borderColorHex = if (modNegatedBorder) null else (modColor ?: last.borderColorHex),
                extraHighlightCountries = if (modNegatedBorder) emptyList() else last.extraHighlightCountries,
                borderDrawSpeedSlow = if (modNegatedBorder) false else (modSlow || last.borderDrawSpeedSlow),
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

                // 4. Places / Countries / Ballistic Missile Strike / Map-Emerging Vector Army Marching
                val rawClausePlaces = extractOrderedPlaces(clause, corrections, extraPlaces)
                val clausePlaces = resolveCapitalIfRequested(cLower, rawClausePlaces, extraPlaces)
                val isMissile = isMissileClause(cLower, learnedRules)
                val isEmergeMarch = !isMissile && isEmergeMarchClause(cLower, learnedRules)

                if (isMissile && clausePlaces.isNotEmpty()) {
                    val missileDrawBorder = !hasNegatedBorder(cLower) && (isDrawBorderClause(cLower, learnedRules) || clauseColor != null)
                    val missileBuilt = buildMissileScenes(
                        places = clausePlaces,
                        allPriorScenes = allPriorScenes,
                        requestedDurationMs = clauseDuration,
                        clauseTilt = inferTiltDegrees(cLower, inferredTilt),
                        clauseColor = clauseColor,
                        clauseStyle = clauseStyle,
                        inferredStyle = inferredStyle,
                        inferredTransition = inferredTransition,
                        inferredEasing = inferredEasing,
                        drawBorder = missileDrawBorder
                    )
                    builtScenes.addAll(missileBuilt)
                    addedNewContent = true
                    continue
                }

                if (clausePlaces.isNotEmpty() || isEmergeMarch) {
                    val requestedClauseDur = (clauseDuration ?: if (isEmergeMarch) 6_000L else (clausePlaces.size.coerceAtLeast(1) * 4_500L))
                        .coerceIn(1_000L, 3_600_000L)
                    val clauseTilt = inferTiltDegrees(cLower, inferredTilt)
                    val isExplicitRouteLine = isRouteLineClause(cLower, learnedRules)
                    val isNegatedCountryBorder = hasNegatedBorder(cLower)
                    val isDrawCountry = isDrawBorderClause(cLower, learnedRules)
                    val wantsCountryBorder = !isNegatedCountryBorder && (isDrawCountry || clauseColor != null)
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
                            val priorOriginHighlight = allPriorScenes.any {
                                it.highlightCountry?.equals(originPlace.nameEn, ignoreCase = true) == true ||
                                    (it.sceneType == SceneType.COUNTRY_HIGHLIGHT && it.placeName.equals(originPlace.nameEn, ignoreCase = true))
                            }
                            val keepOriginBorder = !isNegatedCountryBorder && (wantsCountryBorder || priorOriginHighlight) &&
                                WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null
                            if (existingTail == null || !existingTail.placeName.equals(originPlace.nameEn, ignoreCase = true)) {
                                builtScenes.add(
                                    AnimationScene(
                                        sceneType = if (keepOriginBorder) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                                        placeName = originPlace.nameEn,
                                        subtitle = originPlace.nameBn,
                                        lat = originPlace.lat,
                                        lon = originPlace.lon,
                                        zoom = originPlace.defaultZoom,
                                        tiltDegrees = clauseTilt,
                                        durationMs = 2_000L,
                                        transitionMs = 800L,
                                        highlightCountry = if (keepOriginBorder) originPlace.nameEn else null,
                                        borderColorHex = if (keepOriginBorder) (clauseColor ?: distinctCountryColor(allPriorScenes.size)) else null,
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
                                    highlightCountry = if (keepOriginBorder) originPlace.nameEn else null,
                                    borderColorHex = if (keepOriginBorder || priorLayers.isNotEmpty()) originColor else null,
                                    extraHighlightCountries = priorLayers,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                            addedNewContent = true
                            continue
                        } else if (originPlace != null) {
                            val drawSingleOrigin = wantsCountryBorder && WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = if (drawSingleOrigin) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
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
                                    highlightCountry = if (drawSingleOrigin) originPlace.nameEn else null,
                                    borderColorHex = if (drawSingleOrigin) (clauseColor ?: distinctCountryColor(allPriorScenes.size)) else null,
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
                                    highlightCountry = if (wantsCountryBorder && WorldAtlasData.findCountryHighlight(place.nameEn) != null) place.nameEn else null,
                                    borderColorHex = if (isNegatedCountryBorder) null else forceColor,
                                    extraHighlightCountries = if (isEmergeMarch) priorLayers else emptyList(),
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
                            val type = when {
                                isOrbit -> SceneType.ORBIT_360
                                wantsCountryBorder && hasBorder -> SceneType.COUNTRY_HIGHLIGHT
                                idx > 0 || (baseScenesSeed + builtScenes).isNotEmpty() -> SceneType.ROUTE_JOURNEY
                                else -> SceneType.FLY_TO_PLACE
                            }
                            val prevStop = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                            val vehicle = inferVehicleForLeg(cLower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                            val assignedColor = if (isNegatedCountryBorder) null else (
                                clauseColor ?: if (type == SceneType.COUNTRY_HIGHLIGHT) distinctCountryColor((baseScenesSeed + builtScenes).size) else null
                            )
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
                                    borderDrawSpeedSlow = if (isNegatedCountryBorder) false else clauseSlowDraw,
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
            val rawExtracted = extractOrderedPlaces(normalized, corrections, extraPlaces)
            val extractedStops = resolveCapitalIfRequested(lower, rawExtracted, extraPlaces)
            val singleColor = inferColorHex(lower, learnedRules)
            val singleSlow = isSlowDrawClause(lower, learnedRules)
            val singleNegatedBorder = hasNegatedBorder(lower)
            val singleDraw = isDrawBorderClause(lower, learnedRules)
            val singleWantsBorder = !singleNegatedBorder && (singleDraw || singleColor != null)
            val singleMissile = isMissileClause(lower, learnedRules)
            val singleEmergeMarch = !singleMissile && isEmergeMarchClause(lower, learnedRules)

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
            } else if (singleMissile && extractedStops.isNotEmpty()) {
                builtScenes.addAll(
                    buildMissileScenes(
                        places = extractedStops,
                        allPriorScenes = emptyList(),
                        requestedDurationMs = explicitDurationMs,
                        clauseTilt = inferredTilt,
                        clauseColor = singleColor,
                        clauseStyle = null,
                        inferredStyle = inferredStyle,
                        inferredTransition = inferredTransition,
                        inferredEasing = inferredEasing,
                        drawBorder = singleWantsBorder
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
                        singleEmergeMarch && idx > 0 -> SceneType.ROUTE_JOURNEY
                        singleWantsBorder && hasBorder -> SceneType.COUNTRY_HIGHLIGHT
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
                            transitionMs = if (singleEmergeMarch && type == SceneType.ROUTE_JOURNEY) {
                                minOf(stopDur - 200L, (stopDur * 0.85f).toLong()).coerceAtLeast(800L)
                            } else {
                                minOf(1_600L, stopDur / 2)
                            },
                            transition = inferredTransition,
                            easingCurve = inferredEasing,
                            markerStyle = MarkerStyle.entries[idx % MarkerStyle.entries.size],
                            vehicleType = vehicle,
                            emergeOriginFromMap = singleEmergeMarch && type == SceneType.ROUTE_JOURNEY,
                            highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                            borderColorHex = if (singleNegatedBorder) null else (
                                singleColor ?: if (type == SceneType.COUNTRY_HIGHLIGHT) distinctCountryColor(idx) else null
                            ),
                            borderDrawSpeedSlow = if (singleNegatedBorder) false else singleSlow,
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
        .split(Regex("""(?i)\s*(?:যাওয়ার পরে|যাওয়ার পর|যাওয়ার পরে|যাওয়ার পর|তারপরে|তারপর|এরপর|\bthen\b|;|।)\s*|\s+(?=এবার\b|এখন\b)"""))
        .map { it.trim() }
        .filter { it.isNotBlank() }

    private fun isFollowUpAppendPrompt(
        lower: String,
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule>
    ): Boolean {
        if (isDualPreparationClause(lower, learnedRules)) return true
        if (isCompareCountriesClause(lower, learnedRules)) return true
        return listOf("এবার", "এখন", "তারপর", "তারপরে", "এরপর", "আরও", "next ", "now ", "also ")
            .any { lower.startsWith(it) }
    }

    private fun isFollowUpModificationClause(lower: String): Boolean {
        return listOf(
            "এটা", "এটার", "এইটার", "আগের", "একে ", "এটার ", "কালার", "রঙ", "রং",
            "থাকবে", "আস্তে", "ধীরে", "বর্ডার", "বডার", "সীমানা"
        ).any { lower.contains(it) }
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

    private fun isMissileClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "VEHICLE_MISSILE") ||
            hasLearnedRule(lower, rules, "MISSILE_IMPACT") ||
            listOf(
                "মিসাইল", "রকেট", "ক্ষেপণাস্ত্র", "ক্ষেপনাস্ত্র", "বোমা",
                "missile", "rocket", "ballistic", "warhead", "icbm", "nuke"
            ).any { lower.contains(it) } ||
            listOf("গর্ত", "বিস্ফোরণ", "crater", "explosion", "detonate").any { lower.contains(it) }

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

    private fun containsWord(lower: String, word: String): Boolean =
        Regex("""(?<!\p{L})${Regex.escape(word)}(?!\p{L})""").containsMatchIn(lower)

    private fun hasNegatedBorder(lower: String): Boolean {
        val exactNegations = listOf(
            "বর্ডার না", "বর্ডার লাগবে না", "বর্ডার লাগবেনা", "বর্ডার ছাড়া", "বর্ডার ছাড়া", "বর্ডার ছাড়াই", "বর্ডার ছাড়াই",
            "বর্ডার দিবা না", "বর্ডার দিবে না", "বর্ডার দেবে না", "বর্ডার দেবা না", "বর্ডার দিও না",
            "বর্ডার আঁকবে না", "বর্ডার আঁকতে বলিনি", "বর্ডার চাই না", "বর্ডার চায় না",
            "বর্ডার দরকার নেই", "বর্ডার দরকার নাই", "বর্ডার নেই", "বর্ডার নাই", "কোনো বর্ডার না", "কোন বর্ডার না",
            "বডার না", "বডার লাগবে না", "বডার ছাড়া", "বডার ছাড়া",
            "সীমানা না", "সীমানা লাগবে না", "সীমানা ছাড়া", "সীমানা ছাড়া",
            "হাইলাইট না", "হাইলাইট ছাড়া", "হাইলাইট ছাড়া", "হাইলাইট লাগবে না",
            "আঁকতে বলিনি", "আঁকতে বলি নি", "আঁকবে না", "আঁকবা না", "আঁকতে হবে না",
            "no border", "without border", "don't draw", "do not draw", "no highlight", "no outline"
        )
        if (exactNegations.any { lower.contains(it) }) return true
        return Regex("""(?:বর্ডার|বডার|সীমানা|হাইলাইট)\s+(?:টানবে|আঁকবে|আঁকতে|দিবে|দেবে|লাগবে|দরকার|চাই|ছাড়া|ছাড়া)?\s*(?:না|নাই|নেই|বলিনি)""")
            .containsMatchIn(lower)
    }

    private fun isDrawBorderClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean {
        if (hasNegatedBorder(lower)) return false
        if (hasLearnedRule(lower, rules, "DRAW_COUNTRY")) return true
        val phraseMatches = listOf(
            "আঁকো", "আঁকবো", "আঁকব", "আঁকতে", "এঁকে", "আন্ডারলাইন", "হাইলাইট",
            "বর্ডার", "বডার", "সীমানা", "কালি", "মানচিত্র", "ম্যাপটা", "ম্যাপে দাগ", "মাঠ দেখাও", "মাঠটা",
            "underline", "highlight", "border", "outline"
        ).any { lower.contains(it) }
        if (phraseMatches) return true
        val wordMatches = listOf("একে", "আঁক", "মার্ক", "রঙ", "রং", "draw", "mark")
        return wordMatches.any { containsWord(lower, it) }
    }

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

        val multiPlaceTokens = multiWordPlaceTokens
        val extraMultiTokens = if (extraPlaces.isEmpty()) emptySet() else extraPlaces
            .flatMap { listOf(it.nameEn, it.nameBn) + it.aliases }
            .map { normalizeBengaliNukta(it.trim().lowercase()) }
            .filter { it.contains(' ') || it.contains('-') }
            .flatMap { it.split(Regex("""[\s-]+""")) }
            .filter { it.length >= 2 && it !in stopConnectors }
            .toSet()

        val filteredTokens = rawTokens.filter { tok ->
            val lower = normalizeBengaliNukta(tok.lowercase())
            !lower.matches(Regex("""^\d+(?:\.\d+)?[smh]?$""")) &&
                (lower !in noiseWords || lower in multiPlaceTokens || lower in extraMultiTokens)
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
                    val phraseCandidates = if (windowSize == 1) {
                        bengaliWordCandidates(rawPhrase)
                    } else {
                        val prefix = slice.dropLast(1).joinToString(" ")
                        bengaliWordCandidates(slice.last()).map { "$prefix $it" }
                    }
                    var matchResult: Pair<PlaceEntry, Boolean>? = null
                    for (candPhrase in phraseCandidates) {
                        matchResult = matchBestPlace(
                            phrase = candPhrase,
                            allowFuzzy = windowSize == 1 || candPhrase.length >= 4,
                            extraPlaces = extraPlaces
                        )
                        if (matchResult != null && !matchResult.second) break
                        if (matchResult != null) break
                    }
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

    private fun resolveCapitalIfRequested(
        clauseLower: String,
        places: List<PlaceEntry>,
        extraPlaces: List<PlaceEntry>
    ): List<PlaceEntry> {
        if (!clauseLower.contains("রাজধানী") && !clauseLower.contains("capital")) return places
        val catalog = extraPlaces + WorldPlaces.allPlaces
        return places.map { place ->
            if (place.category == "Country") {
                val capName = countryCapitalNames[place.nameEn]
                val capEntry = if (capName != null) {
                    catalog.firstOrNull { it.nameEn.equals(capName, ignoreCase = true) }
                } else {
                    catalog.firstOrNull { it.country.equals(place.nameEn, ignoreCase = true) && it.category == "Capital" }
                }
                capEntry ?: place
            } else {
                place
            }
        }
    }

    private fun buildMissileScenes(
        places: List<PlaceEntry>,
        allPriorScenes: List<AnimationScene>,
        requestedDurationMs: Long?,
        clauseTilt: Float,
        clauseColor: Int?,
        clauseStyle: MapStyle?,
        inferredStyle: MapStyle,
        inferredTransition: TransitionStyle,
        inferredEasing: EasingCurve,
        drawBorder: Boolean = false
    ): List<AnimationScene> {
        val out = mutableListOf<AnimationScene>()
        val existingTail = allPriorScenes.lastOrNull {
            it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD
        }

        if (places.size >= 2) {
            val origin = places.first()
            val waypoint = if (places.size >= 3) places[1] else null
            val target = places.last()

            val totalDur = (requestedDurationMs ?: 8_500L).coerceIn(2_000L, 3_600_000L)
            val needOriginScene = existingTail == null || !existingTail.placeName.equals(origin.nameEn, ignoreCase = true)
            val originDur = if (needOriginScene) (totalDur * 0.24f).toLong().coerceIn(1_000L, 3_000L) else 0L
            val impactDur = (totalDur - originDur).coerceAtLeast(1_000L)

            if (needOriginScene) {
                val hasOriginBorder = drawBorder && WorldAtlasData.findCountryHighlight(origin.nameEn) != null
                out.add(
                    AnimationScene(
                        sceneType = if (hasOriginBorder) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                        placeName = origin.nameEn,
                        subtitle = "${origin.nameBn} • Launch Site",
                        lat = origin.lat,
                        lon = origin.lon,
                        zoom = origin.defaultZoom,
                        tiltDegrees = maxOf(20f, clauseTilt),
                        durationMs = originDur,
                        transitionMs = minOf(800L, originDur / 2),
                        highlightCountry = if (hasOriginBorder) origin.nameEn else null,
                        borderColorHex = if (hasOriginBorder) (clauseColor ?: distinctCountryColor(allPriorScenes.size)) else null,
                        mapStyleOverride = clauseStyle,
                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                    )
                )
            }

            val layers = if (drawBorder) {
                collectColorsForCountries(
                    priorScenes = allPriorScenes + out,
                    places = listOfNotNull(origin, target),
                    clauseColor = clauseColor
                )
            } else {
                allPriorScenes.flatMap { s ->
                    val own = s.highlightCountry?.let { c ->
                        listOf(HighlightedCountryLayer(c, s.borderColorHex ?: s.accentColorHex))
                    } ?: emptyList()
                    s.extraHighlightCountries + own
                }.distinctBy { it.countryName }
            }
            val hasTargetBorder = drawBorder && WorldAtlasData.findCountryHighlight(target.nameEn) != null
            val subtitleText = if (waypoint != null) {
                "Missile: ${origin.nameEn} ✈ ${waypoint.nameEn} → ${target.nameEn} Impact"
            } else {
                "Missile: ${origin.nameEn} → ${target.nameEn} Impact"
            }

            out.add(
                AnimationScene(
                    sceneType = SceneType.ROUTE_JOURNEY,
                    placeName = target.nameEn,
                    subtitle = subtitleText,
                    lat = target.lat,
                    lon = target.lon,
                    zoom = target.defaultZoom,
                    tiltDegrees = maxOf(28f, clauseTilt),
                    durationMs = impactDur,
                    transitionMs = (impactDur * 0.78f).toLong().coerceIn(1_000L, 6_000L),
                    transition = inferredTransition,
                    easingCurve = inferredEasing,
                    markerStyle = MarkerStyle.TARGET_RETICLE,
                    vehicleType = VehicleType.MISSILE,
                    impactCraterFire = true,
                    waypointLat = waypoint?.lat,
                    waypointLon = waypoint?.lon,
                    highlightCountry = if (hasTargetBorder) target.nameEn else null,
                    borderColorHex = clauseColor ?: 0xFFFF6D00.toInt(),
                    extraHighlightCountries = layers,
                    mapStyleOverride = clauseStyle,
                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                )
            )
        } else if (places.size == 1) {
            val target = places.first()
            val dur = (requestedDurationMs ?: 6_000L).coerceIn(1_000L, 3_600_000L)
            val hasTargetBorder = drawBorder && WorldAtlasData.findCountryHighlight(target.nameEn) != null
            val hasPriorOrigin = existingTail != null && !existingTail.placeName.equals(target.nameEn, ignoreCase = true)
            out.add(
                AnimationScene(
                    sceneType = if (hasPriorOrigin) SceneType.ROUTE_JOURNEY else if (hasTargetBorder) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                    placeName = target.nameEn,
                    subtitle = if (hasPriorOrigin) "Missile: ${existingTail!!.placeName} → ${target.nameEn} Impact" else "Missile Impact • ${target.nameBn}",
                    lat = target.lat,
                    lon = target.lon,
                    zoom = target.defaultZoom,
                    tiltDegrees = maxOf(28f, clauseTilt),
                    durationMs = dur,
                    transitionMs = (dur * 0.76f).toLong().coerceIn(1_000L, 5_500L),
                    transition = inferredTransition,
                    easingCurve = inferredEasing,
                    markerStyle = MarkerStyle.TARGET_RETICLE,
                    vehicleType = VehicleType.MISSILE,
                    impactCraterFire = true,
                    highlightCountry = if (hasTargetBorder) target.nameEn else null,
                    borderColorHex = clauseColor ?: 0xFFFF6D00.toInt(),
                    mapStyleOverride = clauseStyle,
                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                )
            )
        }
        return out
    }

    /**
     * Generates exact & inflection-stripped Bengali candidates (checking single-char endings like "ে"
     * before "তে" so "কুয়েতে" -> "কুয়েত" and "ভারতে" -> "ভারত" match cleanly).
     */
    private fun bengaliWordCandidates(word: String): List<String> {
        val norm = normalizeBengaliNukta(word)
        val candidates = linkedSetOf(norm)
        val suffixes = listOf("ের", "কে", "য়ে", "য়", "ে", "র", "তে", "টা", "টি", "গুলো", "গুলি", "দের")
        for (suf in suffixes) {
            if (norm.endsWith(suf) && norm.length - suf.length >= 3) {
                candidates.add(norm.removeSuffix(suf))
            }
        }
        return candidates.toList()
    }

    private fun matchBestPlace(
        phrase: String,
        allowFuzzy: Boolean,
        extraPlaces: List<PlaceEntry> = emptyList()
    ): Pair<PlaceEntry, Boolean>? {
        val q = normalizeBengaliNukta(phrase.trim().lowercase())
        if (q.length < 2 || q in noiseWords || q in stopConnectors) return null
        val catalog = if (extraPlaces.isEmpty()) WorldPlaces.allPlaces else (extraPlaces + WorldPlaces.allPlaces)

        for (place in catalog) {
            val en = place.nameEn.lowercase()
            val bn = normalizeBengaliNukta(place.nameBn.lowercase())
            if (en == q || bn == q) {
                return place to false
            }
            if (place.aliases.any { normalizeBengaliNukta(it.lowercase()) == q }) {
                val isTypoLike = q != en && q != bn
                return place to isTypoLike
            }
        }

        if (!allowFuzzy || q.length < 3) return null

        val isAsciiQuery = q.all { it.code < 128 }
        val qPhonetic = if (isAsciiQuery) phoneticSkeleton(q) else ""
        var bestPlace: PlaceEntry? = null
        var bestScore = Int.MAX_VALUE

        for (place in catalog) {
            val candidates = listOf(place.nameEn.lowercase(), normalizeBengaliNukta(place.nameBn.lowercase())) +
                place.aliases.map { normalizeBengaliNukta(it.lowercase()) }

            for (cand in candidates) {
                if (cand.length < 3) continue
                val isAsciiCand = cand.all { it.code < 128 }
                if (isAsciiQuery != isAsciiCand) continue

                val dist = WorldPlaces.editDistance(q, cand)
                val maxAllowed = if (isAsciiQuery) {
                    when {
                        q.length <= 4 -> 1
                        q.length <= 8 -> 2
                        else -> 3
                    }
                } else {
                    // Strict fuzzy guard for Bengali/non-ASCII words so ordinary Bengali words never falsely match cities
                    if (q.length < 4 || cand.length < 4 || q[0] != cand[0]) 0
                    else if (q.length >= 7) 2 else 1
                }
                if (maxAllowed > 0 && dist <= maxAllowed && dist < bestScore) {
                    bestScore = dist
                    bestPlace = place
                } else if (isAsciiQuery && qPhonetic.length >= 3 && qPhonetic == phoneticSkeleton(cand)) {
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
                "VEHICLE_MISSILE" -> VehicleType.MISSILE
                else -> null
            }
        }
        return when {
            listOf("মিসাইল", "রকেট", "ক্ষেপণাস্ত্র", "ক্ষেপনাস্ত্র", "missile", "rocket", "ballistic", "warhead")
                .any { lower.contains(it) } -> VehicleType.MISSILE
            listOf("সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "যোদ্ধা", "army", "soldier", "troops", "military", "infantry")
                .any { lower.contains(it) } -> VehicleType.ARMY
            listOf("মানুষজন", "মানুষ", "দলবল", "জনগণ", "people", "crowd", "villagers", "marchers")
                .any { lower.contains(it) } -> VehicleType.PEOPLE
            listOf("no vehicle", "none", "পিন").any { lower.contains(it) } -> VehicleType.NONE
            listOf("drone", "ড্রোন", "fpv", "হেলিকপ্টার", "helicopter", "চপার", "chopper").any { lower.contains(it) } -> VehicleType.DRONE
            listOf("train", "rail", "ট্রেন", "রেল", "মেট্রো").any { lower.contains(it) } -> VehicleType.TRAIN
            listOf("ship", "boat", "cruise", "জাহাজ", "নৌকা", "বোট", "লঞ্চ", "স্টিমার").any { lower.contains(it) } -> VehicleType.SHIP
            listOf("car", "bus", "drive", "road", "গাড়ি", "গাড়ি", "বাস", "ট্রাক", "বাইক").any { lower.contains(it) } -> VehicleType.CAR
            listOf("plane", "flight", "fly", "বিমান", "প্লেন", "ফ্লাইট", "উড়োজাহাজ", "উড়োজাহাজ").any { lower.contains(it) } -> VehicleType.AIRPLANE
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

    /**
     * Scores multiple SpeechRecognizer hypotheses and selects the transcript that cleanly resolves
     * to real geographic places, durations, vehicles, and explicit scene commands while respecting
     * SpeechRecognizer acoustic ordering on ties.
     */
    fun chooseBestVoiceTranscript(
        candidates: List<String>,
        extraPlaces: List<PlaceEntry> = emptyList(),
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule> = emptyList()
    ): String {
        val cleanCandidates = candidates.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanCandidates.isEmpty()) return ""
        if (cleanCandidates.size == 1) return cleanCandidates.first()

        var bestCandidate = cleanCandidates.first()
        var bestScore = Int.MIN_VALUE

        cleanCandidates.forEachIndexed { idx, raw ->
            val norm = normalizeBengaliInput(raw)
            val lower = norm.lowercase()
            val corrections = mutableListOf<String>()
            val places = extractOrderedPlaces(norm, corrections, extraPlaces)
            var score = -(idx * 3)

            if (places.isNotEmpty()) {
                val exactBonus = (places.size - corrections.size).coerceAtLeast(0) * 25
                val fuzzyBonus = corrections.size.coerceAtMost(places.size) * 12
                score += 15 + exactBonus + fuzzyBonus
            }
            if (extractDurationMs(lower) != null) score += 12
            if (inferExplicitVehicle(lower, learnedRules) != null) score += 10
            if (isMissileClause(lower, learnedRules)) score += 10
            if (isEmergeMarchClause(lower, learnedRules)) score += 10
            if (isDualPreparationClause(lower, learnedRules)) score += 10
            if (isCompareCountriesClause(lower, learnedRules)) score += 10
            if (isDrawBorderClause(lower, learnedRules)) score += 10
            if (hasNegatedBorder(lower)) score += 8
            if (inferColorHex(lower, learnedRules) != null) score += 8
            if (inferMapStyleOrNull(lower) != null) score += 6
            if (lower.contains("রাজধানী") || lower.contains("capital")) score += 8

            if (score > bestScore) {
                bestScore = score
                bestCandidate = raw
            }
        }
        return bestCandidate
    }

    private fun normalizeBengaliNukta(text: String): String = text
        .replace("\u09AF\u09BC", "\u09DF") // য + ় -> য়
        .replace("\u09A1\u09BC", "\u09DC") // ড + ় -> ড়
        .replace("\u09A2\u09BC", "\u09DD") // ঢ + ় -> ঢ়

    private fun convertSpokenBengaliNumbers(text: String): String {
        val numberWords = mapOf(
            "এক" to "1",
            "দুই" to "2", "দুটো" to "2", "দুটি" to "2",
            "তিন" to "3",
            "চার" to "4",
            "পাঁচ" to "5", "পাঁচটা" to "5",
            "ছয়" to "6", "ছয়" to "6",
            "সাত" to "7",
            "আট" to "8",
            "নয়" to "9", "নয়" to "9",
            "দশ" to "10",
            "এগারো" to "11",
            "বারো" to "12",
            "পনেরো" to "15", "পনের" to "15",
            "বিশ" to "20", "কুড়ি" to "20", "কুড়ি" to "20",
            "পঁচিশ" to "25",
            "ত্রিশ" to "30",
            "চল্লিশ" to "40",
            "পঞ্চাশ" to "50",
            "ষাট" to "60"
        )
        var out = text
            .replace(Regex("""(?:দেড়|দেড়)\s*(মিনিট|মিনিটে)"""), "1.5 $1")
            .replace(Regex("""(?:আধা|অর্ধেক)\s*(মিনিট|মিনিটে)"""), "30 সেকেন্ড")
        val wordsAlternation = numberWords.keys.joinToString("|") { Regex.escape(it) }
        val regex = Regex(
            """(?<!\p{L})($wordsAlternation)\s+(সেকেন্ডে?|মিনিটে?|ঘণ্টা|ঘন্টা|seconds?|secs?|minutes?|mins?|hours?|hrs?)(?!\p{L})""",
            RegexOption.IGNORE_CASE
        )
        out = regex.replace(out) { m ->
            val num = numberWords[m.groupValues[1].lowercase()] ?: m.groupValues[1]
            "$num ${m.groupValues[2]}"
        }
        return out
    }

    private fun normalizeBengaliInput(text: String): String {
        val nuktaFixed = normalizeBengaliNukta(text)
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(nuktaFixed.length)
        for (ch in nuktaFixed) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return convertSpokenBengaliNumbers(sb.toString())
    }
}
