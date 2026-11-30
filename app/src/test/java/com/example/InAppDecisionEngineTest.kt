package com.example

import com.example.data.PlaceEntry
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.engine.AdaptivePreferenceEngine
import com.example.engine.InAppDecisionEngine
import com.example.model.AspectRatioPreset
import com.example.model.MapStyle
import com.example.model.SceneType
import com.example.model.VehicleType
import com.example.model.VideoProject
import org.junit.Assert.assertEquals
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
}
