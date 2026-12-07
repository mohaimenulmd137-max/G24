package com.example

import com.example.data.CountryStatsCatalog
import com.example.data.PlaceEntry
import com.example.data.StatMetric
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.engine.AdaptivePreferenceEngine
import com.example.engine.InAppDecisionEngine
import com.example.model.ActionSpeed
import com.example.model.AspectRatioPreset
import com.example.model.CameraFocusMode
import com.example.model.HighlightStyle
import com.example.model.LaunchPattern
import com.example.model.MapStyle
import com.example.model.SceneType
import com.example.model.TimelineCommandAction
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppDecisionEngineTest {

    @Test
    fun correctsMisspelledPlacesAndExtractsBengaliDuration() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "dhka থেকে কক্সবজার ২০ সেকেন্ড বিট সিঙ্ক ডার্ক",
            currentProject = base
        )
        val stops = result.project.scenes.map { it.placeName }
        assertEquals(listOf("Dhaka", "Cox's Bazar"), stops)
        assertEquals(20_000L, result.project.totalDurationMs)
        assertEquals(MapStyle.TACTICAL_DARK, result.project.mapStyle)
        assertTrue(result.report.correctionsApplied.isNotEmpty())
    }

    @Test
    fun detectsVerticalReelsAndMultipleInternationalStops() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "tokiyo -> londn -> newyork reels satellite 25s",
            currentProject = base
        )
        val stops = result.project.scenes.map { it.placeName }
        assertEquals(listOf("Tokyo", "London", "New York"), stops)
        assertEquals(AspectRatioPreset.VERTICAL_9_16, result.project.aspectRatio)
        assertEquals(MapStyle.SATELLITE_HYBRID, result.project.mapStyle)
        assertEquals(25_000L, result.project.totalDurationMs)
    }

    @Test
    fun buildsSequentialScenesWithExactMinSecAndBlankPause() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "প্রথমে বাংলাদেশ ৫ মিনিট ২ সেকেন্ড তারপর ২ সেকেন্ড কিছু দেখাবে না তারপর ঢাকা থেকে দুবাই স্যাটেলাইট ১০ সেকেন্ড",
            currentProject = base
        )
        val scenes = result.project.scenes
        assertEquals(4, scenes.size)

        assertEquals(SceneType.FLY_TO_PLACE, scenes[0].sceneType)
        assertEquals(null, scenes[0].highlightCountry)
        assertEquals("Bangladesh", scenes[0].placeName)
        assertEquals(302_000L, scenes[0].durationMs)

        assertEquals(SceneType.BLANK_PAUSE, scenes[1].sceneType)
        assertEquals(2_000L, scenes[1].durationMs)

        assertEquals("Dhaka", scenes[2].placeName)
        assertEquals(5_000L, scenes[2].durationMs)
        assertEquals(MapStyle.SATELLITE_HYBRID, scenes[2].mapStyleOverride)

        assertEquals("Dubai", scenes[3].placeName)
        assertEquals(5_000L, scenes[3].durationMs)
        assertEquals(314_000L, result.project.totalDurationMs)
    }

    @Test
    fun enforcesOneHourMaximumDurationCap() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ ২ ঘন্টা",
            currentProject = base
        )
        assertEquals(3_600_000L, result.project.totalDurationMs)
    }

    @Test
    fun handlesVaguePromptWithCuratedFallback() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "সুন্দর একটা বাংলাদেশ ভ্রমণ ভিডিও বানাও",
            currentProject = base
        )
        assertTrue(result.project.scenes.size >= 3)
        assertEquals("Bangladesh", result.project.scenes.first().placeName)
        assertTrue(result.project.scenes.any { it.placeName == "Dhaka" })
    }

    @Test
    fun infersVehicleTypes3dTiltAndGlobalCountryHighlight() {
        val base = VideoProject()
        val carRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে গাজীপুর গাড়ি 3d ১০ সেকেন্ড",
            currentProject = base
        )
        assertEquals(VehicleType.CAR, carRes.project.scenes.last().vehicleType)
        assertTrue(carRes.project.scenes.last().tiltDegrees >= 35f)

        val planeRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "Dhaka to Japan বিমান ১২ সেকেন্ড",
            currentProject = base
        )
        assertEquals(VehicleType.AIRPLANE, planeRes.project.scenes.last().vehicleType)
        assertEquals(SceneType.ROUTE_JOURNEY, planeRes.project.scenes.last().sceneType)
        assertEquals(null, planeRes.project.scenes.last().highlightCountry)

        val borderPlaneRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "Dhaka to Japan বর্ডার হাইলাইট বিমান ১২ সেকেন্ড",
            currentProject = base
        )
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, borderPlaneRes.project.scenes.last().sceneType)
        assertEquals("Japan", borderPlaneRes.project.scenes.last().highlightCountry)
    }

    @Test
    fun recognizesUserTaughtCustomPlaceFromAdaptiveMemory() {
        val customVillage = PlaceEntry(
            nameEn = "Bhabanipur",
            nameBn = "ভবানীপুর",
            country = "Learned Place",
            lat = 24.4512,
            lon = 89.7011,
            defaultZoom = 13f,
            category = "Taught",
            aliases = listOf("amar gram", "আমার গ্রাম")
        )
        val mem = AdaptivePreferenceEngine.AdaptiveMemorySnapshot(
            learnedPlaces = listOf(customVillage),
            preferredStyle = MapStyle.TACTICAL_DARK,
            preferredTiltDegrees = 32f,
            experienceCount = 5
        )
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে আমার গ্রাম ১০ সেকেন্ড",
            currentProject = VideoProject(),
            learnedMemory = mem
        )
        assertEquals(listOf("Dhaka", "Bhabanipur"), result.project.scenes.map { it.placeName })
        assertEquals(MapStyle.TACTICAL_DARK, result.project.mapStyle)
    }

    @Test
    fun everyCountryInWorldPlacesHasHighlightPolygonBorder() {
        val countries = WorldPlaces.allPlaces.filter { it.category == "Country" }
        assertTrue("Expected at least 120 countries in WorldPlaces", countries.size >= 120)
        val missing = countries.filter { WorldAtlasData.findCountryHighlight(it.nameEn) == null }
        assertTrue(
            "Missing country border polygons for: ${missing.joinToString { it.nameEn }}",
            missing.isEmpty()
        )
    }

    @Test
    fun allInOnePromptDrawsRedJapanSlowBlueAfghanistanCompareAndPlaneRoute() {
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান লাল কালি দিয়ে আস্তে আস্তে আঁকো ১০ সেকেন্ড তারপর আফগানিস্তান নীল ৩ সেকেন্ড তারপর এই দুটো মানচিত্র দেখাও তারপর জাপান থেকে আফগানিস্তান বিমান যাবে",
            currentProject = VideoProject()
        )
        val scenes = result.project.scenes
        assertTrue("Expected >= 4 scenes, got ${scenes.size}", scenes.size >= 4)

        val japanScene = scenes[0]
        assertEquals("Japan", japanScene.placeName)
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, japanScene.sceneType)
        assertEquals(0xFFFF3B30.toInt(), japanScene.borderColorHex)
        assertTrue(japanScene.borderDrawSpeedSlow)
        assertEquals(10_000L, japanScene.durationMs)

        val afghanScene = scenes[1]
        assertEquals("Afghanistan", afghanScene.placeName)
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, afghanScene.sceneType)
        assertEquals(0xFF2979FF.toInt(), afghanScene.borderColorHex)
        assertEquals(3_000L, afghanScene.durationMs)

        val compareScene = scenes[2]
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, compareScene.sceneType)
        assertEquals(2, compareScene.extraHighlightCountries.size)
        assertTrue(compareScene.extraHighlightCountries.any { it.countryName == "Japan" && it.colorHex == 0xFFFF3B30.toInt() })
        assertTrue(compareScene.extraHighlightCountries.any { it.countryName == "Afghanistan" && it.colorHex == 0xFF2979FF.toInt() })

        val routeScene = scenes.last()
        assertEquals("Afghanistan", routeScene.placeName)
        assertEquals(VehicleType.AIRPLANE, routeScene.vehicleType)
    }

    @Test
    fun stepByStepConversationalFollowUpsBuildAndModifyTimeline() {
        val step1 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "আমি জাপানে যেতে চাই জাপানের ম্যাপটা লাল কালি দিয়ে আস্তে আস্তে এঁকে দিবা",
            currentProject = VideoProject()
        ).project
        assertEquals(1, step1.scenes.size)
        assertEquals("Japan", step1.scenes[0].placeName)
        assertEquals(0xFFFF3B30.toInt(), step1.scenes[0].borderColorHex)
        assertTrue(step1.scenes[0].borderDrawSpeedSlow)

        // Follow-up modification: update duration of Japan scene to 1 minute
        val step2 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এটা ১ মিনিট থাকবে",
            currentProject = step1
        ).project
        assertEquals(1, step2.scenes.size)
        assertEquals(60_000L, step2.scenes[0].durationMs)

        // Follow-up append: now Afghanistan blue 3 seconds
        val step3 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এবার আফগানিস্তান নীল ৩ সেকেন্ড",
            currentProject = step2
        ).project
        assertEquals(2, step3.scenes.size)
        assertEquals("Afghanistan", step3.scenes[1].placeName)
        assertEquals(0xFF2979FF.toInt(), step3.scenes[1].borderColorHex)
        assertEquals(3_000L, step3.scenes[1].durationMs)

        // Follow-up append: show both maps simultaneously
        val step4 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এই দুটো মানচিত্র স্ক্রিনে দেখাও",
            currentProject = step3
        ).project
        assertEquals(3, step4.scenes.size)
        assertEquals(2, step4.scenes[2].extraHighlightCountries.size)
    }

    @Test
    fun recognizesUserTaughtCommandAndColorRules() {
        val mem = AdaptivePreferenceEngine.AdaptiveMemorySnapshot(
            learnedRules = listOf(
                AdaptivePreferenceEngine.LearnedRule("রক্তবর্ণ", "COLOR_RED"),
                AdaptivePreferenceEngine.LearnedRule("একসাথে আনো", "COMPARE_BOTH")
            ),
            experienceCount = 2
        )
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান রক্তবর্ণ ৫ সেকেন্ড তারপর আফগানিস্তান নীল ৫ সেকেন্ড তারপর একসাথে আনো",
            currentProject = VideoProject(),
            learnedMemory = mem
        )
        assertNotNull(result.project.scenes.firstOrNull())
        assertEquals(0xFFFF3B30.toInt(), result.project.scenes[0].borderColorHex)
        assertTrue(result.project.scenes.last().extraHighlightCountries.size == 2)
    }

    @Test
    fun secondLearningAllInOneIndiaAndUsaArmiesEmergeWalkAndDualPreparationCamera() {
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ভারত তুমি ভারতের মানচিত্র দেখাও তারপর ভারতের মানচিত্র থেকে কিছু সেনাবাহিনী তারা ওখান থেকে সোজা আমেরিকার দিকে টুক টুক পায়ে হাঁটতে থাকবে তারপর আমেরিকার মাঠ দেখাও তারপর আমেরিকার থেকে ঠিক সেনাবাহিনী উঠে হাঁটতে থাকবে তারপর এই দুই দৃশ্যটা ক্যামেরা এমনভাবে রাখো দুজনের প্রস্তুতি বোঝা যায়",
            currentProject = VideoProject()
        )
        val scenes = result.project.scenes
        assertTrue("Expected >= 5 scenes, got ${scenes.size}", scenes.size >= 5)

        // 1. India Highlight
        assertEquals("India", scenes[0].placeName)
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, scenes[0].sceneType)

        // 2. India Army emerges from map & walks toward United States
        val indiaMarch = scenes[1]
        assertEquals("United States", indiaMarch.placeName)
        assertEquals(SceneType.ROUTE_JOURNEY, indiaMarch.sceneType)
        assertEquals(VehicleType.ARMY, indiaMarch.vehicleType)
        assertTrue(indiaMarch.emergeOriginFromMap)

        // 3. United States Highlight (even with voice-typo "মাঠ" instead of "ম্যাপ")
        assertEquals("United States", scenes[2].placeName)
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, scenes[2].sceneType)

        // 4. USA Army emerges from map & walks back toward India
        val usaMarch = scenes[3]
        assertEquals("India", usaMarch.placeName)
        assertEquals(SceneType.ROUTE_JOURNEY, usaMarch.sceneType)
        assertEquals(VehicleType.ARMY, usaMarch.vehicleType)
        assertTrue(usaMarch.emergeOriginFromMap)

        // 5. Dual Preparation Overview Camera framing BOTH countries & BOTH marching squads
        val dualOverview = scenes.last()
        assertEquals(2, dualOverview.extraHighlightCountries.size)
        assertEquals(2, dualOverview.dualMarchUnits.size)
        assertTrue(dualOverview.dualMarchUnits.any { it.originName == "India" && it.targetName == "United States" && it.emergeFromMap })
        assertTrue(dualOverview.dualMarchUnits.any { it.originName == "United States" && it.targetName == "India" && it.emergeFromMap })
        assertTrue("Wide camera zoom expected <= 2.2f, got ${dualOverview.zoom}", dualOverview.zoom <= 2.2f)
    }

    @Test
    fun secondLearningStepByStepPeopleCrowdAndDualOverviewWorks() {
        val s1 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ভারতের মানচিত্র দেখাও",
            currentProject = VideoProject()
        ).project

        val s2 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এবার ভারতের মানচিত্র থেকে দলবল মানুষজন সোজা আমেরিকার দিকে হাঁটতে থাকবে",
            currentProject = s1
        ).project
        assertEquals(VehicleType.PEOPLE, s2.scenes.last().vehicleType)
        assertTrue(s2.scenes.last().emergeOriginFromMap)

        val s3 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এবার আমেরিকার ম্যাপ দেখাও",
            currentProject = s2
        ).project

        val s4 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এবার আমেরিকার থেকে মানুষজন উঠে হাঁটতে থাকবে",
            currentProject = s3
        ).project
        assertEquals("India", s4.scenes.last().placeName)
        assertEquals(VehicleType.PEOPLE, s4.scenes.last().vehicleType)

        val s5 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "দুজনের প্রস্তুতি দেখাও তারা কি করছে",
            currentProject = s4
        ).project
        val dual = s5.scenes.last()
        assertEquals(2, dual.dualMarchUnits.size)
        assertTrue(dual.dualMarchUnits.all { it.vehicleType == VehicleType.PEOPLE })
    }

    @Test
    fun strictPromptFidelityResolvesKuwaitAndKoreaCapitalWithoutExtraStops() {
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "আমরা প্রথমে কুয়েতে যাব কুয়েতে যাওয়ার পরে কুরিয়ার দের রাজধানী লাল কালি দিয়ে",
            currentProject = VideoProject()
        )
        val stops = result.project.scenes.map { it.placeName }
        assertEquals(listOf("Kuwait", "Seoul"), stops)
        assertEquals(0xFFFF3B30.toInt(), result.project.scenes[1].borderColorHex)
    }

    @Test
    fun thirdLearningTwoCountryMissileStrikeSetsCraterAndFire() {
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান থেকে মিসাইল আমেরিকায় পড়ে গর্ত হয়ে আগুন ধরে যাবে",
            currentProject = VideoProject()
        )
        val scenes = result.project.scenes
        assertEquals(listOf("Japan", "United States"), scenes.map { it.placeName })
        assertEquals(VehicleType.MISSILE, scenes.last().vehicleType)
        assertTrue(scenes.last().impactCraterFire)
    }

    @Test
    fun thirdLearningThreeCountryMissileFlyoverArcsOverMiddleCountryToImpactTarget() {
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান থেকে একটা মিসাইল রকেট আকাশ পথ দিয়ে উপর দিয়ে আমেরিকায় পড়বে তো ঠিক ওই মিসাইলডা আফ্রিকায় পড়ে ভূখণ্ডে গর্ত হয়ে যাবে বা আগুন ধরে যাবে",
            currentProject = VideoProject()
        )
        val scenes = result.project.scenes
        assertEquals(listOf("Japan", "Africa"), scenes.map { it.placeName })
        val impact = scenes.last()
        assertEquals(SceneType.ROUTE_JOURNEY, impact.sceneType)
        assertEquals(VehicleType.MISSILE, impact.vehicleType)
        assertTrue(impact.impactCraterFire)
        val usa = WorldPlaces.allPlaces.first { it.nameEn == "United States" }
        assertNotNull(impact.waypointLat)
        assertNotNull(impact.waypointLon)
        assertEquals(usa.lat, impact.waypointLat!!, 0.01)
        assertEquals(usa.lon, impact.waypointLon!!, 0.01)
    }

    @Test
    fun plainCountryNavigationDoesNotDrawUnrequestedBorder() {
        listOf(
            "বাংলাদেশ",
            "বাংলাদেশে যাব",
            "বাংলাদেশ দেখাও",
            "বাংলাদেশ একেবারে সুন্দর দেখাও"
        ).forEach { prompt ->
            val res = InAppDecisionEngine.analyzeAndBuildProject(prompt, VideoProject())
            val first = res.project.scenes.first()
            assertEquals("Failed for prompt: $prompt", "Bangladesh", first.placeName)
            assertEquals("Unexpected border sceneType for prompt: $prompt", SceneType.FLY_TO_PLACE, first.sceneType)
            assertEquals("Unexpected highlightCountry for prompt: $prompt", null, first.highlightCountry)
        }
    }

    @Test
    fun negatedBorderCommandSuppressesBorderEvenWithMapKeywordsAndFollowUpRemovesBorder() {
        val direct = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশের মানচিত্র দেখাও বর্ডার লাগবে না",
            currentProject = VideoProject()
        )
        val first = direct.project.scenes.first()
        assertEquals("Bangladesh", first.placeName)
        assertEquals(SceneType.FLY_TO_PLACE, first.sceneType)
        assertEquals(null, first.highlightCountry)
        assertEquals(null, first.borderColorHex)

        // Follow-up removal after explicit border highlight
        val drawn = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ বর্ডার আঁকো",
            currentProject = VideoProject()
        ).project
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, drawn.scenes.first().sceneType)
        assertEquals("Bangladesh", drawn.scenes.first().highlightCountry)

        val removed = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বর্ডার লাগবে না",
            currentProject = drawn
        ).project
        assertEquals(SceneType.FLY_TO_PLACE, removed.scenes.first().sceneType)
        assertEquals(null, removed.scenes.first().highlightCountry)
    }

    @Test
    fun convertsSpokenBengaliNumbersAndSpacedVoiceParticles() {
        val res = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলা দেশ এ পাঁচ সেকেন্ড যাব",
            currentProject = VideoProject()
        )
        val scene = res.project.scenes.first()
        assertEquals("Bangladesh", scene.placeName)
        assertEquals(5_000L, scene.durationMs)
        assertEquals(SceneType.FLY_TO_PLACE, scene.sceneType)
        assertEquals(null, scene.highlightCountry)

        val halfMin = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে দুবাই দেড় মিনিট হেলিকপ্টার",
            currentProject = VideoProject()
        )
        assertEquals(listOf("Dhaka", "Dubai"), halfMin.project.scenes.map { it.placeName })
        assertEquals(90_000L, halfMin.project.totalDurationMs)
        assertEquals(VehicleType.DRONE, halfMin.project.scenes.last().vehicleType)
    }

    @Test
    fun chooseBestVoiceTranscriptSelectsAccurateGeographicAndCommandHypothesis() {
        val chosen = InAppDecisionEngine.chooseBestVoiceTranscript(
            candidates = listOf(
                "বাংলার দেশ এই যাচ্ছি",
                "বাংলাদেশ এ দশ সেকেন্ড যাব",
                "বাংলা"
            )
        )
        assertEquals("বাংলাদেশ এ দশ সেকেন্ড যাব", chosen)

        val built = InAppDecisionEngine.analyzeAndBuildProject(chosen, VideoProject())
        assertEquals("Bangladesh", built.project.scenes.first().placeName)
        assertEquals(10_000L, built.project.scenes.first().durationMs)
        assertEquals(null, built.project.scenes.first().highlightCountry)
    }

    @Test
    fun system1TrailPathUnderstandsStylesDirectionsSpeedsAndVehicles() {
        val dashedShip = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে লন্ডন ড্যাশড বাণিজ্যপথ জাহাজ দিয়ে ধীরে যাবে",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals("London", dashedShip.placeName)
        assertEquals(VehicleType.SHIP, dashedShip.vehicleType)
        assertEquals(TrailLineStyle.DASHED, dashedShip.trailLineStyle)
        assertEquals(ActionSpeed.SLOW, dashedShip.actionSpeed)

        val glowingRoundTrip = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান থেকে দুবাই গ্লোইং ট্রেইল উভয় দিক যাতায়াত দ্রুত বিমান",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals("Dubai", glowingRoundTrip.placeName)
        assertEquals(VehicleType.AIRPLANE, glowingRoundTrip.vehicleType)
        assertEquals(TrailLineStyle.GLOWING, glowingRoundTrip.trailLineStyle)
        assertEquals(TrailDirection.ROUND_TRIP, glowingRoundTrip.trailDirection)
        assertEquals(ActionSpeed.FAST, glowingRoundTrip.actionSpeed)

        val solidReturnTrain = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "দিল্লি থেকে ঢাকা সলিড লাইন ফিরে আসা ট্রেন",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals(VehicleType.TRAIN, solidReturnTrain.vehicleType)
        assertEquals(TrailLineStyle.SOLID, solidReturnTrain.trailLineStyle)
        assertEquals(TrailDirection.RETURN, solidReturnTrain.trailDirection)
    }

    @Test
    fun system2CameraFocusZoomInResetDimAndFollowWorkAccurately() {
        val spotlightFocus = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাকি সব ম্যাপ অন্ধকার করে বাংলাদেশে জুম ইন ফোকাস করো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("Bangladesh", spotlightFocus.placeName)
        assertEquals(CameraFocusMode.ZOOM_IN, spotlightFocus.cameraFocusMode)
        assertTrue(spotlightFocus.dimSurroundings)
        assertTrue(spotlightFocus.zoom >= 8.0f)

        val resetView = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "পুরো ম্যাপ দেখাও রিসেট",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(CameraFocusMode.ZOOM_OUT_RESET, resetView.cameraFocusMode)
        assertTrue(resetView.zoom <= 2.6f)
        assertFalse(resetView.dimSurroundings)

        val followPlane = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে টোকিও বিমান ফলো করো ক্যামেরা সাথে সাথে যাবে",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertTrue(followPlane.followActionCamera)
        assertEquals(CameraFocusMode.FOLLOW_ACTION, followPlane.cameraFocusMode)
    }

    @Test
    fun system3HighlightRegionAndSystem4BorderWidthPinsWorkCleanly() {
        val thickGlowBorder = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশে মোটা লাল গ্লো বর্ডার দাও এবং ৫টা পিন দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("Bangladesh", thickGlowBorder.placeName)
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, thickGlowBorder.sceneType)
        assertEquals(0xFFFF3B30.toInt(), thickGlowBorder.borderColorHex)
        assertTrue(thickGlowBorder.borderWidthPx >= 8.0f)
        assertEquals(HighlightStyle.GLOW, thickGlowBorder.highlightStyle)
        assertEquals(5, thickGlowBorder.pinCount)

        val thinSolidBorder = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান চিকন নীল সলিড বর্ডার",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(0xFF2979FF.toInt(), thinSolidBorder.borderColorHex)
        assertTrue(thinSolidBorder.borderWidthPx <= 3.0f)
        assertEquals(HighlightStyle.SOLID, thinSolidBorder.highlightStyle)
    }

    @Test
    fun system5MissileSalvoCountPatternInvertedOrderAndCompoundZoomWork() {
        val compound = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ থেকে ইন্ডিয়ায় ১০টা মিসাইল মেরে আগুন ধরিয়ে দাও এবং জায়গাটায় জুম করো",
            currentProject = VideoProject()
        )
        val scenes = compound.project.scenes
        assertTrue("Expected at least 3 scenes (origin, missile strike, zoom), got ${scenes.size}", scenes.size >= 3)
        assertEquals("Bangladesh", scenes[0].placeName)
        val strike = scenes[1]
        assertEquals("India", strike.placeName)
        assertEquals(VehicleType.MISSILE, strike.vehicleType)
        assertEquals(10, strike.missileCount)
        assertTrue(strike.impactCraterFire)
        assertTrue(strike.impactSmokeEnabled)
        assertTrue(strike.impactCameraShake)

        val zoomScene = scenes[2]
        assertEquals("India", zoomScene.placeName)
        assertEquals(CameraFocusMode.ZOOM_IN, zoomScene.cameraFocusMode)
        assertTrue(zoomScene.zoom > strike.zoom)

        // Inverted Bengali order + Simultaneous salvo + Swarm count
        val invertedSimultaneous = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ইন্ডিয়ায় বাংলাদেশ থেকে একসাথে পাঁচটা মিসাইল হামলা",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(listOf("Bangladesh", "India"), invertedSimultaneous.map { it.placeName })
        assertEquals(5, invertedSimultaneous.last().missileCount)
        assertEquals(LaunchPattern.SIMULTANEOUS, invertedSimultaneous.last().launchPattern)

        val swarm = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ইরান থেকে ইসরায়েলে মিসাইল বৃষ্টি ঝাঁক",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals("Israel", swarm.placeName)
        assertEquals(12, swarm.missileCount)
        assertEquals(LaunchPattern.SEQUENTIAL, swarm.launchPattern)
    }

    @Test
    fun cleanAndUndoVoiceCommandsReturnProperTimelineActions() {
        val initial = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "প্রথমে ঢাকা তারপর কক্সবাজার শেষে সিলেট",
            currentProject = VideoProject()
        ).project
        assertEquals(3, initial.scenes.size)

        val undoRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "আগের ধাপ বাতিল করো",
            currentProject = initial
        )
        assertEquals(TimelineCommandAction.UNDO_LAST, undoRes.report.commandAction)
        assertEquals(2, undoRes.project.scenes.size)

        val clearRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "সব মুছে ফেলো পরিষ্কার করো",
            currentProject = initial
        )
        assertEquals(TimelineCommandAction.CLEAR_ALL, clearRes.report.commandAction)
        assertTrue(clearRes.project.scenes.isEmpty())
    }

    @Test
    fun countryComparisonExtractsAllSixMetricsInExactUserOrderWithCustomDuration() {
        val allSix = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ এবং ভারতের তুলনামূলক দেখাও তাদের সেনাবাহিনীর সংখ্যা বন্দুক জনসংখ্যা অর্থনৈতিক অবস্থা মিসাইল আয়তন",
            currentProject = VideoProject()
        ).project.scenes.first()

        assertEquals(SceneType.COUNTRY_COMPARISON, allSix.sceneType)
        assertEquals(listOf("Bangladesh", "India"), allSix.comparisonCountries)
        assertEquals(
            listOf(
                StatMetric.TROOPS,
                StatMetric.WEAPONS,
                StatMetric.POPULATION,
                StatMetric.ECONOMY,
                StatMetric.MISSILES,
                StatMetric.AREA
            ),
            allSix.comparisonMetrics
        )
        assertTrue("Expected unhurried default pacing >= 20s for 6 metrics, got ${allSix.durationMs}", allSix.durationMs >= 20_000L)

        // Custom metric order requested by user MUST be preserved: AREA -> ECONOMY -> TROOPS
        val customOrder = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ ও ভারতের আয়তন অর্থনীতি ও সেনাবাহিনী তুলনা দেখাও ১ মিনিট",
            currentProject = VideoProject()
        ).project.scenes.first()

        assertEquals(SceneType.COUNTRY_COMPARISON, customOrder.sceneType)
        assertEquals(listOf("Bangladesh", "India"), customOrder.comparisonCountries)
        assertEquals(
            listOf(StatMetric.AREA, StatMetric.ECONOMY, StatMetric.TROOPS),
            customOrder.comparisonMetrics
        )
        assertEquals(60_000L, customOrder.durationMs)
    }

    @Test
    fun singleCountryStatsAndSequentialTimedComparisonsAndFollowUpReorderWork() {
        // Single country stats
        val singleStats = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশের অর্থনৈতিক অবস্থা ও সেনাবাহিনীর সংখ্যা দেখাও ১০ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(SceneType.COUNTRY_COMPARISON, singleStats.sceneType)
        assertEquals(listOf("Bangladesh"), singleStats.comparisonCountries)
        assertEquals(listOf(StatMetric.ECONOMY, StatMetric.TROOPS), singleStats.comparisonMetrics)
        assertEquals(10_000L, singleStats.durationMs)

        // Sequential per-metric timing inheriting countries from previous clause
        val sequential = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "প্রথমে বাংলাদেশ ও ভারতের আয়তন ৫ সেকেন্ড তারপর সেনাবাহিনী ১০ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(2, sequential.size)
        assertEquals(SceneType.COUNTRY_COMPARISON, sequential[0].sceneType)
        assertEquals(listOf("Bangladesh", "India"), sequential[0].comparisonCountries)
        assertEquals(listOf(StatMetric.AREA), sequential[0].comparisonMetrics)
        assertEquals(5_000L, sequential[0].durationMs)

        assertEquals(SceneType.COUNTRY_COMPARISON, sequential[1].sceneType)
        assertEquals(listOf("Bangladesh", "India"), sequential[1].comparisonCountries)
        assertEquals(listOf(StatMetric.TROOPS), sequential[1].comparisonMetrics)
        assertEquals(10_000L, sequential[1].durationMs)

        // Conversational follow-up: bring AREA first and update duration
        val baseCompare = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান এবং দক্ষিণ কোরিয়ার তুলনা দেখাও",
            currentProject = VideoProject()
        ).project
        val reordered = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "আয়তন আগে দেখাও ১২ সেকেন্ড",
            currentProject = baseCompare
        ).project.scenes.first()
        assertEquals(SceneType.COUNTRY_COMPARISON, reordered.sceneType)
        assertEquals(StatMetric.AREA, reordered.comparisonMetrics.first())
        assertEquals(6, reordered.comparisonMetrics.size)
        assertEquals(12_000L, reordered.durationMs)

        // Verify fallback offline stats work for every country in WorldPlaces
        val allCountries = WorldPlaces.allPlaces.filter { it.category == "Country" }
        assertTrue(allCountries.all { CountryStatsCatalog.getProfile(it.nameEn).population > 0L })
    }

    @Test
    fun youtubeFeature1YearTickerRangeAndLockedYearWorkAcrossPrompts() {
        val rangeScene = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "১৯৪৭ থেকে ২০২৫ সাল পর্যন্ত দেখাও বাংলাদেশের মানচিত্রে",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("Bangladesh", rangeScene.placeName)
        assertEquals(1947, rangeScene.startYear)
        assertEquals(2025, rangeScene.endYear)

        val standaloneRange = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "১৯৪৭ থেকে ২০২৫ সাল পর্যন্ত দেখাও",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(1, standaloneRange.size)
        assertEquals(1947, standaloneRange.first().startYear)
        assertEquals(2025, standaloneRange.first().endYear)

        val lockedYear = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "১৯৭১ সালে থামো বাংলাদেশের মানচিত্রে",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(1971, lockedYear.startYear)
        assertEquals(null, lockedYear.endYear)
    }

    @Test
    fun youtubeFeature2MapCalloutArrowAndAlertBadgeResolveChokepointsAndText() {
        val nav = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ দেখাও",
            currentProject = VideoProject()
        ).project
        val withCallout = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এখানে তীর দিয়ে লেখো: প্রধান নৌঘাঁটি",
            currentProject = nav
        ).project.scenes.first()
        assertEquals("Bangladesh", withCallout.placeName)
        assertNotNull(withCallout.calloutOverlay)
        assertEquals("প্রধান নৌঘাঁটি", withCallout.calloutOverlay!!.text)
        assertFalse(withCallout.calloutOverlay!!.isAlert)

        val hormuzAlert = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "লাল সতর্কতা চিহ্ন দাও: হরমুজ প্রণালী অবরোধ",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("Strait of Hormuz", hormuzAlert.placeName)
        assertNotNull(hormuzAlert.calloutOverlay)
        assertTrue(hormuzAlert.calloutOverlay!!.isAlert)
        assertEquals("হরমুজ প্রণালী অবরোধ", hormuzAlert.calloutOverlay!!.text)
        assertEquals(0xFFFF3B30.toInt(), hormuzAlert.calloutOverlay!!.colorHex)
    }

    @Test
    fun youtubeFeature3MissileRangeAndRadarCircleFramesWideWithoutLaunchingMissile() {
        val radar = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "তেহরান থেকে ২০০০ কিলোমিটার মিসাইল রেঞ্জ দেখাও এবং এখানে তীর দিয়ে লেখো: প্রধান ক্ষেপণাস্ত্র ঘাঁটি ১০ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(1, radar.size)
        val scene = radar.first()
        assertEquals("Tehran", scene.placeName)
        assertEquals(VehicleType.NONE, scene.vehicleType)
        assertFalse(scene.impactCraterFire)
        assertNotNull(scene.rangeRing)
        assertEquals(2000.0, scene.rangeRing!!.radiusKm, 0.1)
        assertTrue(scene.rangeRing!!.showRadarSweep)
        assertTrue("Expected wide framing zoom <= 4.5f for 2000 km ring, got ${scene.zoom}", scene.zoom <= 4.5f)
        assertNotNull(scene.calloutOverlay)
        assertEquals("প্রধান ক্ষেপণাস্ত্র ঘাঁটি", scene.calloutOverlay!!.text)
        assertEquals(10_000L, scene.durationMs)
    }

    @Test
    fun youtubeFeature4AllAlliancesHaveZeroMissingMembersAndHighlightCompleteBlocs() {
        // Every member of every geopolitical bloc must resolve in both WorldPlaces and WorldAtlasData
        for (bloc in com.example.data.GeopoliticalBlocsCatalog.allBlocs) {
            assertTrue("Expected non-empty bloc ${bloc.id}", bloc.members.isNotEmpty())
            for (member in bloc.members) {
                assertTrue(
                    "Member '$member' in bloc ${bloc.id} missing from WorldPlaces",
                    WorldPlaces.allPlaces.any { it.nameEn.equals(member, ignoreCase = true) }
                )
                assertTrue(
                    "Member '$member' in bloc ${bloc.id} missing polygon from WorldAtlasData",
                    WorldAtlasData.findCountryHighlight(member) != null
                )
            }
        }

        val nato = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ন্যাটো (NATO) দেশগুলো নীল করো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, nato.sceneType)
        assertEquals(32, nato.extraHighlightCountries.size)
        assertTrue(nato.extraHighlightCountries.all { it.colorHex == 0xFF2979FF.toInt() })
        assertNotNull(nato.blocBadgeTitle)

        val dualBlocs = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ন্যাটো নীল আর ব্রিকস লাল দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertTrue(dualBlocs.extraHighlightCountries.any { it.countryName == "United States" && it.colorHex == 0xFF2979FF.toInt() })
        assertTrue(dualBlocs.extraHighlightCountries.any { it.countryName == "Brazil" && it.colorHex == 0xFFFF3B30.toInt() })
    }

    @Test
    fun youtubeFeature5IntroHookTitleCardAndLowerThirdSubtitleWorkCleanly() {
        val hookCard = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "শিরোনাম দাও: এশিয়ার নতুন পরাশক্তি কে? ৫ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(1, hookCard.size)
        assertEquals(SceneType.TEXT_TITLE_CARD, hookCard.first().sceneType)
        assertEquals("এশিয়ার নতুন পরাশক্তি কে?", hookCard.first().hookTitleText)
        assertEquals(5_000L, hookCard.first().durationMs)

        val titleWithConj = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "শিরোনাম দাও: বাংলাদেশ ও ভারতের ভবিষ্যৎ",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(1, titleWithConj.size)
        assertEquals(SceneType.TEXT_TITLE_CARD, titleWithConj.first().sceneType)
        assertEquals("বাংলাদেশ ও ভারতের ভবিষ্যৎ", titleWithConj.first().hookTitleText)

        val combined = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "শিরোনাম দাও: হরমুজ সংকট তারপর তেহরান থেকে ২০০০ কিমি রেঞ্জ দেখাও এবং নিচে সাবটাইটেল দাও: বিশ্বে তেলের বাজারে অস্থিরতা",
            currentProject = VideoProject()
        ).project.scenes
        assertEquals(2, combined.size)
        assertEquals(SceneType.TEXT_TITLE_CARD, combined[0].sceneType)
        assertEquals("হরমুজ সংকট", combined[0].hookTitleText)
        assertEquals("Tehran", combined[1].placeName)
        assertNotNull(combined[1].rangeRing)
        assertEquals("বিশ্বে তেলের বাজারে অস্থিরতা", combined[1].lowerThirdText)
    }

    @Test
    fun fuzzySttAndDistinctAllianceColorsWorkForNatoAndBlocs() {
        val natoFuzzy = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "নেতাদের জোটভুক্ত দেশগুলো দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, natoFuzzy.sceneType)
        assertEquals(32, natoFuzzy.extraHighlightCountries.size)
        assertTrue(
            "Expected per-country distinct colors when no single color specified",
            natoFuzzy.extraHighlightCountries.map { it.colorHex }.distinct().size >= 5
        )
        assertFalse(natoFuzzy.dimSurroundings)
        assertNotNull(natoFuzzy.blocBadgeTitle)

        val natoTypo = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "নাটো দেশগুলো দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(32, natoTypo.extraHighlightCountries.size)
        assertTrue(natoTypo.extraHighlightCountries.map { it.colorHex }.distinct().size >= 5)

        val natoUniformGreen = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ন্যাটো দেশগুলো সবুজ করো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertTrue(natoUniformGreen.extraHighlightCountries.all { it.colorHex == 0xFF00E676.toInt() })
    }

    @Test
    fun allianceSubsetMarkingAndBlackoutSpotlightWorkCleanly() {
        val threeNamed = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ন্যাটোর ৩টা দেশ আমেরিকা ফ্রান্স জার্মানি মার্ক করো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(3, threeNamed.extraHighlightCountries.size)
        assertEquals(
            setOf("United States", "France", "Germany"),
            threeNamed.extraHighlightCountries.map { it.countryName }.toSet()
        )
        assertEquals(3, threeNamed.extraHighlightCountries.map { it.colorHex }.distinct().size)
        assertFalse(threeNamed.dimSurroundings)

        val threeBlackoutStt = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ন্যাটোর ৩টা দেশ মার করো বাকিগুলো কালো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(3, threeBlackoutStt.extraHighlightCountries.size)
        assertTrue(threeBlackoutStt.dimSurroundings)
        assertEquals(3, threeBlackoutStt.extraHighlightCountries.map { it.colorHex }.distinct().size)
        assertTrue(threeBlackoutStt.extraHighlightCountries.none { it.colorHex == 0xFF000000.toInt() })

        val fourSubset = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ন্যাটোর ৪টা দেশ দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(4, fourSubset.extraHighlightCountries.size)
        assertEquals(4, fourSubset.extraHighlightCountries.map { it.colorHex }.distinct().size)
    }

    @Test
    fun arbitraryCountriesDistinctMarkAndOnlyTheseSpotlightWork() {
        val threeBlackout = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ ভারত পাকিস্তান তিনটা দেশকে মার করো বাকিগুলো কালো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(3, threeBlackout.extraHighlightCountries.size)
        assertTrue(threeBlackout.dimSurroundings)
        assertEquals(
            setOf("Bangladesh", "India", "Pakistan"),
            threeBlackout.extraHighlightCountries.map { it.countryName }.toSet()
        )
        assertEquals(3, threeBlackout.extraHighlightCountries.map { it.colorHex }.distinct().size)

        val onlyTheseProject = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ আর জাপান দেখাও শুধু এই দুটো বাকিগুলো না",
            currentProject = VideoProject()
        ).project
        val onlyTheseTwo = onlyTheseProject.scenes.first()
        assertEquals(2, onlyTheseTwo.extraHighlightCountries.size)
        assertTrue(onlyTheseTwo.dimSurroundings)
        assertEquals(
            setOf("Bangladesh", "Japan"),
            onlyTheseTwo.extraHighlightCountries.map { it.countryName }.toSet()
        )
        assertEquals(2, onlyTheseTwo.extraHighlightCountries.map { it.colorHex }.distinct().size)
        assertNotNull(onlyTheseTwo.highlightCountry)
    }

    @Test
    fun customFractionalDurationsAndAllCameraAnglesWork() {
        val twoHalfMin = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ সাড়ে ২ মিনিট দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(150_000L, twoHalfMin.durationMs)

        val araiMin = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান আড়াই মিনিট দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(150_000L, araiMin.durationMs)

        val tenSec = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা ১০ সেকেন্ডের ফোকাস করো",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(10_000L, tenSec.durationMs)

        val angleLeft = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ ৪৫ ডিগ্রি অ্যাঙ্গেল বাম দিক থেকে দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(45f, angleLeft.tiltDegrees, 0.1f)
        assertEquals(-42f, angleLeft.bearing, 0.1f)

        val rotateRight90 = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ভারত ডান দিকে ৯০ ডিগ্রি ঘোরাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(90f, rotateRight90.bearing, 0.1f)

        val topFlat = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ভারত উপর থেকে ফ্ল্যাট দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(0f, topFlat.tiltDegrees, 0.1f)

        val orbitAny = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "টোকিও যেকোনো দিক থেকে ৩৬০ ডিগ্রি অরবিট দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals(SceneType.ORBIT_360, orbitAny.sceneType)
        assertEquals(32f, orbitAny.bearing, 0.1f)
    }

    @Test
    fun uhd4kExportResolutionProducesExpectedDimensions() {
        val scale = com.example.model.ExportResolution.UHD_4K.scaleFactor
        assertEquals(3.0f, scale, 0.001f)

        val w169 = ((com.example.model.AspectRatioPreset.LANDSCAPE_16_9.widthPx * scale).toInt() / 16) * 16
        val h169 = ((com.example.model.AspectRatioPreset.LANDSCAPE_16_9.heightPx * scale).toInt() / 16) * 16
        assertEquals(3840, w169)
        assertEquals(2160, h169)

        val w916 = ((com.example.model.AspectRatioPreset.VERTICAL_9_16.widthPx * scale).toInt() / 16) * 16
        val h916 = ((com.example.model.AspectRatioPreset.VERTICAL_9_16.heightPx * scale).toInt() / 16) * 16
        assertEquals(2160, w916)
        assertEquals(3840, h916)

        val w11 = ((com.example.model.AspectRatioPreset.SQUARE_1_1.widthPx * scale).toInt() / 16) * 16
        val h11 = ((com.example.model.AspectRatioPreset.SQUARE_1_1.heightPx * scale).toInt() / 16) * 16
        assertEquals(2160, w11)
        assertEquals(2160, h11)
    }

    @Test
    fun voxDocumentaryAnimationsFlowArrowVehicles3DPopOutCinemaAndCounterWork() {
        val tankFlow = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে চট্টগ্রাম ট্যাংক ফ্লো অ্যারো ৮ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals(VehicleType.TANK, tankFlow.vehicleType)
        assertEquals(TrailLineStyle.FLOW_ARROW, tankFlow.trailLineStyle)

        val subRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে জাপান সাবমেরিন ৬ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals(VehicleType.SUBMARINE, subRes.vehicleType)

        val satRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "জাপান থেকে আমেরিকা গোয়েন্দা স্যাটেলাইট পাঠাও ৫ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals(VehicleType.SATELLITE, satRes.vehicleType)

        val popOutCinema = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ থ্রিডি ভাসিয়ে দেখাও সিনেমা মোড স্লো জুম ১০ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("Bangladesh", popOutCinema.placeName)
        assertEquals(SceneType.COUNTRY_HIGHLIGHT, popOutCinema.sceneType)
        assertTrue(popOutCinema.countryPopOut3D)
        assertTrue(popOutCinema.cinematicFrame)
        assertTrue(popOutCinema.kenBurnsDrift)

        val counterScene = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ভারত দেখাও এবং কাউন্টার দেখাও: সৈন্য সংখ্যা ০ থেকে ১৬৫০০০ ৮ সেকেন্ড",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("India", counterScene.placeName)
        assertNotNull(counterScene.statCounter)
        assertEquals("সৈন্য সংখ্যা", counterScene.statCounter?.label)
        assertEquals(0.0, counterScene.statCounter?.startValue ?: -1.0, 0.01)
        assertEquals(165000.0, counterScene.statCounter?.endValue ?: -1.0, 0.01)

        val followUpCinema = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "এখানে সিনেমা মোড দাও",
            currentProject = VideoProject(scenes = listOf(tankFlow))
        ).project.scenes.last()
        assertTrue(followUpCinema.cinematicFrame)
    }

    @Test
    fun expandedNaturalBengaliAndSttVoicePhrasesTriggerAnimations() {
        val smooth3dMap = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বাংলাদেশ থ্রিডি ম্যাপ খুব সুন্দর ভাবে ইসমতলে ধীরে ধীরে ক্যামেরা জুম সিনেমা দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("Bangladesh", smooth3dMap.placeName)
        assertTrue(smooth3dMap.countryPopOut3D)
        assertTrue(smooth3dMap.kenBurnsDrift)
        assertTrue(smooth3dMap.cinematicFrame)

        val liveCountNoExplicitRange = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ভারতের লাইভ সংখ্যা দেখাও",
            currentProject = VideoProject()
        ).project.scenes.first()
        assertEquals("India", liveCountNoExplicitRange.placeName)
        assertNotNull(liveCountNoExplicitRange.statCounter)

        val tankAttack = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "ঢাকা থেকে চট্টগ্রাম ট্যাঙ্ক বহর তীরের মত এগোবে",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals(VehicleType.TANK, tankAttack.vehicleType)
        assertEquals(TrailLineStyle.FLOW_ARROW, tankAttack.trailLineStyle)

        val subUnder = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "চট্টগ্রাম থেকে জাপান ডুবোজাহাজ পানির নিচ দিয়ে যাবে",
            currentProject = VideoProject()
        ).project.scenes.last()
        assertEquals(VehicleType.SUBMARINE, subUnder.vehicleType)
    }

    @Test
    fun educationalTradeCoastalNarrationAndVoiceRankingWork() {
        val redSeaPrompt = "লোহিত সাগরের উপকূল ঘেঁষে গড়ে ওঠা এই অঞ্চল ছিল পূর্ব ও পশ্চিমের বাণিজ্য পথের এক গুরুত্বপূর্ণ সংযোগস্থল"
        val redSeaRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = redSeaPrompt,
            currentProject = VideoProject()
        )
        val redSeaScenes = redSeaRes.project.scenes
        assertTrue("Expected multi-stop Red Sea trade corridor >= 3 stops, got ${redSeaScenes.size}", redSeaScenes.size >= 3)
        assertTrue("Expected Red Sea in corridor stops", redSeaScenes.any { it.placeName == "Red Sea" })
        val redSeaLast = redSeaScenes.last()
        assertEquals(VehicleType.SHIP, redSeaLast.vehicleType)
        assertEquals(TrailLineStyle.FLOW_ARROW, redSeaLast.trailLineStyle)
        assertEquals(TrailDirection.ROUND_TRIP, redSeaLast.trailDirection)
        assertTrue(redSeaLast.kenBurnsDrift)
        assertFalse(redSeaLast.lowerThirdText.isNullOrBlank())

        val silkRoadRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "রেশম পথের বাণিজ্য রুট দেখাও চীন থেকে ভেনিস",
            currentProject = VideoProject()
        ).project.scenes
        assertTrue("Expected Silk Road corridor >= 3 stops", silkRoadRes.size >= 3)
        assertTrue(silkRoadRes.any { it.placeName == "Samarkand" || it.placeName == "Istanbul" || it.placeName == "Venice" })
        assertEquals(TrailLineStyle.FLOW_ARROW, silkRoadRes.last().trailLineStyle)

        val bayOfBengalRes = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "বঙ্গোপসাগরের উপকূল হয়ে চট্টগ্রাম থেকে মালাক্কা প্রণালী বাণিজ্য পথ দেখাও",
            currentProject = VideoProject()
        ).project.scenes
        assertTrue("Expected Bay of Bengal maritime stops", bayOfBengalRes.any { it.placeName == "Bay of Bengal" || it.placeName == "Chattogram" })
        assertEquals(VehicleType.SHIP, bayOfBengalRes.last().vehicleType)
        assertEquals(TrailLineStyle.FLOW_ARROW, bayOfBengalRes.last().trailLineStyle)

        val bestTranscript = InAppDecisionEngine.chooseBestVoiceTranscript(
            candidates = listOf(
                "লোহিত সাগর উপকূলে বসবাস",
                redSeaPrompt,
                "বাণিজ্য পথ"
            )
        )
        assertEquals(redSeaPrompt, bestTranscript)
    }
}
