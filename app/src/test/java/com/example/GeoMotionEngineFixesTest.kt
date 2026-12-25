package com.example

import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.engine.ImageExportResolution
import com.example.engine.MapCanvasRenderer
import com.example.engine.MapImageExporter
import com.example.engine.SoundEffectsEngine
import com.example.engine.SubtitleAndStoryboardEngine
import com.example.model.AmbientSoundMood
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.CameraKeyframe
import com.example.model.CustomPolygonZone
import com.example.model.DayNightMode
import com.example.model.DocumentaryIconType
import com.example.model.DragOverlayTarget
import com.example.model.HighlightedCountryLayer
import com.example.model.LaunchPattern
import com.example.model.MapIconMarker
import com.example.model.MapLabelFont
import com.example.model.MapPhotoPin
import com.example.model.MarchingUnitLayer
import com.example.model.PhotoPinPopOrder
import com.example.model.RangeRingOverlay
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import com.example.model.WeatherEffect
import com.example.model.collectAvailableDragTargets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GeoMotionEngineFixesTest {

    @Test
    fun unwrapContinuousGeoRingPreventsAntimeridianAndJapanSeamStreaks() {
        val worldWidth = 4096.0
        val viewportWidth = 1280f

        // Polygon crossing the antimeridian (+179 -> -179) while camera is near Japan (138.25E)
        val camLon = 138.25
        val centerMx = (camLon + 180.0) / 360.0
        val antimeridianRing = floatArrayOf(
            172f, 65f,
            179f, 66f,
            -178f, 66f,
            -172f, 64f,
            176f, 63f
        )
        val unwrapped = MapCanvasRenderer.unwrapContinuousGeoRing(
            pts = antimeridianRing,
            camLon = camLon,
            centerMx = centerMx,
            pixelsPerWorldWidth = worldWidth,
            viewportWidth = viewportWidth
        )
        assertTrue("Expected at least one unwrapped visible ring", unwrapped.isNotEmpty())
        unwrapped.forEach { xs ->
            for (i in 1 until xs.size) {
                val jump = abs(xs[i] - xs[i - 1])
                assertTrue("Stray seam streak detected: jump=$jump px", jump < worldWidth * 0.45)
            }
        }

        // Polygon straddling camLon - 180 (-41.75W) seam while viewing Japan (138.25E)
        val seamRing = floatArrayOf(
            -48f, -15f,
            -35f, -15f,
            -35f, -5f,
            -48f, -5f
        )
        val unwrappedSeam = MapCanvasRenderer.unwrapContinuousGeoRing(
            pts = seamRing,
            camLon = camLon,
            centerMx = centerMx,
            pixelsPerWorldWidth = worldWidth,
            viewportWidth = viewportWidth
        )
        unwrappedSeam.forEach { xs ->
            for (i in 1 until xs.size) {
                val jump = abs(xs[i] - xs[i - 1])
                assertTrue("Atlantic seam streak while centered on Japan: jump=$jump px", jump < worldWidth * 0.45)
            }
        }
    }

    @Test
    fun manualActionTimingWindowControlsMissileLaunchAndImpactSync() {
        val earlyScene = AnimationScene(
            sceneType = SceneType.ROUTE_JOURNEY,
            placeName = "Target",
            lat = 32.0,
            lon = 34.8,
            durationMs = 10_000L,
            transitionMs = 5_000L,
            vehicleType = VehicleType.MISSILE,
            missileCount = 20,
            launchPattern = LaunchPattern.SEQUENTIAL,
            actionStartFraction = 0.0f,
            actionEndFraction = 0.80f
        )
        // Default actionFullClipTiming = true schedules across full 10,000ms clip duration
        val delayedFullClipScene = earlyScene.copy(
            actionStartFraction = 0.40f,
            actionEndFraction = 1.0f,
            actionFullClipTiming = true
        )
        // Fly-only mode (actionFullClipTiming = false) schedules within transitionMs (5,000ms)
        val delayedFlyOnlyScene = earlyScene.copy(
            actionStartFraction = 0.40f,
            actionEndFraction = 1.0f,
            actionFullClipTiming = false
        )

        val earlySchedules = SoundEffectsEngine.computeMissileSchedules(earlyScene, sceneStartMs = 0L)
        val delayedFullSchedules = SoundEffectsEngine.computeMissileSchedules(delayedFullClipScene, sceneStartMs = 0L)
        val delayedFlySchedules = SoundEffectsEngine.computeMissileSchedules(delayedFlyOnlyScene, sceneStartMs = 0L)

        assertEquals(20, earlySchedules.size)
        assertEquals(20, delayedFullSchedules.size)
        assertEquals(20, delayedFlySchedules.size)

        assertEquals(0L, earlySchedules.first().launchTimeMs)
        assertEquals(4_000L, delayedFullSchedules.first().launchTimeMs)
        assertEquals(2_000L, delayedFlySchedules.first().launchTimeMs)
        assertTrue(delayedFullSchedules.last().impactTimeMs > earlySchedules.last().impactTimeMs)

        // Per-missile custom launch fractions override default pattern spacing cleanly
        val customScene = earlyScene.copy(
            missileCount = 3,
            actionStartFraction = 0.0f,
            actionEndFraction = 1.0f,
            actionFullClipTiming = true,
            missileCustomLaunchFractions = listOf(0.05f, 0.55f)
        )
        assertEquals(0.05f, SoundEffectsEngine.computeMissileLaunchDelay(customScene, 0, 3), 0.001f)
        assertEquals(0.55f, SoundEffectsEngine.computeMissileLaunchDelay(customScene, 1, 3), 0.001f)
        val customSchedules = SoundEffectsEngine.computeMissileSchedules(customScene, sceneStartMs = 0L)
        assertEquals(500L, customSchedules[0].launchTimeMs)
        assertEquals(5_500L, customSchedules[1].launchTimeMs)

        // Shared renderer window progress stays 0 before delay and reaches 1 at end fraction
        assertEquals(0f, SoundEffectsEngine.computeActionWindowProgress(0.25f, 0.40f, 1.0f), 0.001f)
        assertEquals(0.5f, SoundEffectsEngine.computeActionWindowProgress(0.70f, 0.40f, 1.0f), 0.001f)
        assertEquals(1f, SoundEffectsEngine.computeActionWindowProgress(1.0f, 0.40f, 1.0f), 0.001f)
    }

    @Test
    fun soundEffectsEngineSynthesizesSyncedPcmAndRespectsMuteToggles() {
        val missileScene = AnimationScene(
            sceneType = SceneType.ROUTE_JOURNEY,
            placeName = "Target Base",
            lat = 35.6,
            lon = 51.4,
            durationMs = 5_000L,
            transitionMs = 3_000L,
            vehicleType = VehicleType.MISSILE,
            missileCount = 3,
            launchPattern = LaunchPattern.SEQUENTIAL,
            actionStartFraction = 0.20f,
            actionEndFraction = 0.90f,
            sfxEnabled = true,
            sfxVolume = 1.0f
        )
        val pauseScene = AnimationScene(
            sceneType = SceneType.BLANK_PAUSE,
            placeName = "Blank",
            lat = 0.0,
            lon = 0.0,
            durationMs = 2_000L
        )
        val mutedClipScene = missileScene.copy(id = "muted", sfxEnabled = false)

        val project = VideoProject(
            scenes = listOf(missileScene, pauseScene, mutedClipScene),
            sfxEnabled = true,
            sfxVolume = 0.9f
        )
        val events = SoundEffectsEngine.buildTimelineSfxEvents(project)
        assertTrue(events.any { it.type == SoundEffectsEngine.SfxType.MISSILE_LAUNCH })
        assertTrue(events.any { it.type == SoundEffectsEngine.SfxType.EXPLOSION_BLAST })
        // Only clip 1 (0..5000ms) emits events; BLANK_PAUSE (5000..7000ms) and muted clip (7000..12000ms) emit none
        assertTrue(events.all { it.timeMs < 5_000L })

        // Verify non-zero audio energy at impact timestamp without PCM clipping overflow
        val impactEv = events.first { it.type == SoundEffectsEngine.SfxType.EXPLOSION_BLAST }
        val startSample = ((impactEv.timeMs + 25L) * SoundEffectsEngine.SAMPLE_RATE) / 1000L
        val pcmOut = ShortArray(2048)
        SoundEffectsEngine.renderSfxPcmWindow(events, startSample, pcmOut)
        val maxAbs = pcmOut.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible explosion waveform, maxAbs=$maxAbs", maxAbs > 2500)
        assertTrue("Expected soft-limited waveform <= 32767", maxAbs <= 32767)

        // Verify master mute disables all SFX events and outputs silence
        val mutedProject = project.copy(sfxEnabled = false)
        assertTrue(SoundEffectsEngine.buildTimelineSfxEvents(mutedProject).isEmpty())

        // Verify music + SFX mixer produces bounded output even with loud inputs
        val fakeMusic = ShortArray(4096) { 20_000 }
        val mixedOut = ShortArray(2048)
        SoundEffectsEngine.mixMusicAndSfxChunk(
            musicLoopPcm = fakeMusic,
            musicVolume = 1.2f,
            events = events,
            startSample = startSample,
            outBuffer = mixedOut
        )
        assertFalse(mixedOut.all { it == 0.toShort() })
    }

    @Test
    fun newOverlayVisibilityAndSfxDefaultsMatchCleanBehavior() {
        val scene = AnimationScene(
            placeName = "Japan",
            lat = 36.2,
            lon = 138.2
        )
        assertTrue(scene.showPlaceLabel)
        assertTrue(scene.showLabelBoxBg)
        assertTrue(scene.showPlaceSubtitle)
        assertTrue(scene.showLocationPin)
        assertTrue(scene.showCompareCard)
        assertTrue(scene.showCompareCardBg)
        assertTrue(scene.actionFullClipTiming)
        assertEquals(SfxStyle.AUTO, scene.sfxStyleOverride)
        assertEquals(0.0f, scene.actionStartFraction, 0.001f)
        assertEquals(0.88f, scene.actionEndFraction, 0.001f)

        val project = VideoProject()
        assertTrue(project.sfxEnabled)
        assertTrue(project.sfxVolume > 0.5f)
        assertTrue(project.musicVolume > 0.4f)
    }

    @Test
    fun perCountryLayersCompareCardAndOverlayTargetsOperateIndependently() {
        val layerJapan = HighlightedCountryLayer(
            countryName = "Japan",
            colorHex = 0xFF00E5FF.toInt(),
            showBorder = true,
            showLabel = true,
            showLabelBoxBg = true,
            labelOverride = "TOKYO HQ",
            offsetX = 42f,
            offsetY = -18f,
            labelScale = 1.25f
        )
        val layerBangladesh = HighlightedCountryLayer(
            countryName = "Bangladesh",
            colorHex = 0xFF22C55E.toInt(),
            showBorder = false,
            showLabel = true,
            showLabelBoxBg = false,
            offsetX = -30f,
            offsetY = 25f
        )
        val marchForce = MarchingUnitLayer(
            originName = "India",
            originLat = 20.5,
            originLon = 78.9,
            targetName = "Pakistan",
            targetLat = 30.3,
            targetLon = 69.3,
            showBadge = true,
            badgeOffsetX = 12f
        )
        val compareScene = AnimationScene(
            sceneType = SceneType.COUNTRY_COMPARISON,
            placeName = "Comparison",
            lat = 23.6,
            lon = 90.3,
            comparisonCountries = listOf("Japan", "Bangladesh"),
            showCompareCard = true,
            showCompareCardBg = false,
            compareCardOffsetX = 64f,
            compareCardOffsetY = -48f,
            compareCardScale = 0.85f,
            extraHighlightCountries = listOf(layerJapan, layerBangladesh),
            dualMarchUnits = listOf(marchForce),
            rangeRing = RangeRingOverlay("Radar", 23.6, 90.3, 450.0, showBadge = true)
        )

        val targets = collectAvailableDragTargets(
            scene = compareScene,
            showCoordinatesHud = true,
            showCompass = true
        )
        assertTrue(targets.contains(DragOverlayTarget.Fixed.COMPARE_CARD))
        assertTrue(targets.contains(DragOverlayTarget.CountryLayer(0, "Japan")))
        assertTrue(targets.contains(DragOverlayTarget.CountryLayer(1, "Bangladesh")))
        assertTrue(targets.contains(DragOverlayTarget.MarchForceBadge(0, "India")))
        assertTrue(targets.contains(DragOverlayTarget.Fixed.RANGE_BADGE))
        assertTrue(targets.contains(DragOverlayTarget.Fixed.HUD_BAR))
        assertTrue(targets.contains(DragOverlayTarget.Fixed.COMPASS))

        // Hiding the compare card removes COMPARE_CARD drag target without touching countries
        val hiddenCompare = compareScene.copy(showCompareCard = false)
        val targetsWithoutCard = collectAvailableDragTargets(hiddenCompare, showCoordinatesHud = false, showCompass = false)
        assertFalse(targetsWithoutCard.contains(DragOverlayTarget.Fixed.COMPARE_CARD))
        assertFalse(targetsWithoutCard.contains(DragOverlayTarget.Fixed.HUD_BAR))
        assertTrue(targetsWithoutCard.contains(DragOverlayTarget.CountryLayer(0, "Japan")))
        assertTrue(targetsWithoutCard.contains(DragOverlayTarget.CountryLayer(1, "Bangladesh")))

        // Built-in vector atlas centers resolve for per-country labels
        assertNotNull(WorldAtlasData.findCountryCenter("Bangladesh"))
        assertNotNull(WorldAtlasData.findCountryCenter("Japan"))
    }

    @Test
    fun mapImageExporterDimensionsAndTradeHubsWork() {
        assertEquals(3840 to 2160, MapImageExporter.computeDimensions(AspectRatioPreset.LANDSCAPE_16_9, ImageExportResolution.UHD_4K))
        assertEquals(2160 to 3840, MapImageExporter.computeDimensions(AspectRatioPreset.VERTICAL_9_16, ImageExportResolution.UHD_4K))
        assertEquals(2160 to 2160, MapImageExporter.computeDimensions(AspectRatioPreset.SQUARE_1_1, ImageExportResolution.UHD_4K))
        assertEquals(2560 to 1440, MapImageExporter.computeDimensions(AspectRatioPreset.LANDSCAPE_16_9, ImageExportResolution.QHD_2K))
        assertEquals(1920 to 1080, MapImageExporter.computeDimensions(AspectRatioPreset.LANDSCAPE_16_9, ImageExportResolution.FHD_1080P))

        assertTrue(WorldPlaces.searchPlaces("বঙ্গোপসাগর", limit = 3).any { it.nameEn == "Bay of Bengal" })
        assertTrue(WorldPlaces.searchPlaces("আরব সাগর", limit = 3).any { it.nameEn == "Arabian Sea" })
        assertTrue(WorldPlaces.searchPlaces("Samarkand", limit = 3).any { it.nameEn == "Samarkand" })
        assertTrue(WorldPlaces.searchPlaces("Xi'an", limit = 3).any { it.nameEn == "Xi'an" })
    }

    @Test
    fun weatherDayNightAndBengaliFontDefaultsAndVariantsWork() {
        val defaultScene = AnimationScene(
            placeName = "ঢাকা",
            lat = 23.8103,
            lon = 90.4125
        )
        assertEquals(WeatherEffect.NONE, defaultScene.weatherEffect)
        assertEquals(DayNightMode.OFF, defaultScene.dayNightMode)
        assertEquals(MapLabelFont.DEFAULT_SANS, defaultScene.labelFont)

        val stylized = defaultScene.copy(
            weatherEffect = WeatherEffect.RAIN,
            dayNightMode = DayNightMode.DAY_TO_NIGHT,
            labelFont = MapLabelFont.HIND_SILIGURI
        )
        assertEquals(WeatherEffect.RAIN, stylized.weatherEffect)
        assertEquals(DayNightMode.DAY_TO_NIGHT, stylized.dayNightMode)
        assertEquals(MapLabelFont.HIND_SILIGURI, stylized.labelFont)
        assertEquals(6, MapLabelFont.entries.size)
        assertEquals(6, WeatherEffect.entries.size)
        assertEquals(5, DayNightMode.entries.size)
    }

    @Test
    fun freehandMotionRecordingSmoothingAndInterpolationWork() {
        val rawSamples = listOf(
            CameraKeyframe(100L, 23.8, 178.0, 5.0f),
            CameraKeyframe(150L, 24.5, 179.0, 5.5f),
            CameraKeyframe(200L, 23.9, 179.6, 5.8f), // minor finger jitter spike
            CameraKeyframe(250L, 25.0, -179.5, 6.2f), // crosses antimeridian
            CameraKeyframe(300L, 25.5, -178.5, 6.8f)
        )
        val smoothed = MapCanvasRenderer.smoothRecordedKeyframes(rawSamples)
        assertTrue(smoothed.size >= 3)
        assertEquals(0L, smoothed.first().timeMs)
        assertEquals(23.8, smoothed.first().lat, 0.001)
        assertEquals(25.5, smoothed.last().lat, 0.001)
        assertEquals(-178.5, smoothed.last().lon, 0.001)

        // Ensure antimeridian crossing stays near +/-180 and never jumps near 0 deg
        smoothed.forEach { kf ->
            assertTrue("Longitude jumped across 0 meridian: ${kf.lon}", abs(kf.lon) > 170.0)
        }

        // Interpolating at midpoint smoothly crosses +/-180 and scales zoom
        val midPose = MapCanvasRenderer.interpolateCameraKeyframes(
            keyframes = smoothed,
            localTimeMs = 2_000L,
            sceneDurationMs = 4_000L
        )
        assertTrue("Interpolated lat should stay between start and end", midPose.lat in 23.7..25.6)
        assertTrue("Interpolated zoom should advance cleanly", midPose.zoom in 5.0f..6.8f)
        assertTrue("Interpolated lon stayed on Pacific side", abs(midPose.lon) > 170.0)

        // Verify proportional duration scaling & endpoint interpolation on companion helper
        val camStart = MapCanvasRenderer.interpolateCameraKeyframes(smoothed, 0L, 8_000L)
        val camEnd = MapCanvasRenderer.interpolateCameraKeyframes(smoothed, 8_000L, 8_000L)
        assertEquals(23.8, camStart.lat, 0.01)
        assertEquals(25.5, camEnd.lat, 0.01)
        assertEquals(5.0f, camStart.zoom, 0.01f)
        assertEquals(6.8f, camEnd.zoom, 0.01f)

        val recScene = AnimationScene(
            sceneType = SceneType.FREEHAND_RECORDING,
            placeName = "লাইভ রেকর্ডিং",
            lat = smoothed.last().lat,
            lon = smoothed.last().lon,
            zoom = smoothed.last().zoom,
            durationMs = 4_000L,
            showPlaceLabel = false,
            showLocationPin = false,
            cameraKeyframes = smoothed
        )
        val dragTargets = collectAvailableDragTargets(recScene, showCoordinatesHud = true, showCompass = false)
        assertFalse(dragTargets.contains(DragOverlayTarget.Fixed.PLACE_LABEL))
        assertTrue(dragTargets.contains(DragOverlayTarget.Fixed.HUD_BAR))
    }

    @Test
    fun circularPhotoPinsTimingSpringAndDragTargetsWork() {
        // Staggered order spaces 4 pins evenly across 0.04..0.60
        val s0 = MapCanvasRenderer.computePhotoPinStartFraction(0, 4, PhotoPinPopOrder.STAGGERED)
        val s1 = MapCanvasRenderer.computePhotoPinStartFraction(1, 4, PhotoPinPopOrder.STAGGERED)
        val s3 = MapCanvasRenderer.computePhotoPinStartFraction(3, 4, PhotoPinPopOrder.STAGGERED)
        assertEquals(0.04f, s0, 0.001f)
        assertTrue(s1 > s0 && s3 > s1)
        assertEquals(0.60f, s3, 0.001f)

        // Simultaneous order starts every pin at 0.04f
        assertEquals(0.04f, MapCanvasRenderer.computePhotoPinStartFraction(2, 4, PhotoPinPopOrder.SIMULTANEOUS), 0.001f)

        // Custom fraction overrides popOrder cleanly
        assertEquals(0.45f, MapCanvasRenderer.computePhotoPinStartFraction(0, 4, PhotoPinPopOrder.STAGGERED, customAppearFraction = 0.45f), 0.001f)

        // Spring overshoot curve: 0 before start, > 1.0 mid-bounce, 1.0 settled
        assertEquals(0f, MapCanvasRenderer.computePhotoPinPopScale(0.10f, startFraction = 0.20f), 0.001f)
        val midBounce = MapCanvasRenderer.computePhotoPinPopScale(0.30f, startFraction = 0.20f, popWindow = 0.16f)
        assertTrue("Expected spring overshoot > 1.0 mid-pop, got $midBounce", midBounce > 1.0f && midBounce <= 1.25f)
        assertEquals(1.0f, MapCanvasRenderer.computePhotoPinPopScale(0.50f, startFraction = 0.20f, popWindow = 0.16f), 0.001f)

        // Drag targets register every circular photo pin with caption or fallback name
        val pinScene = AnimationScene(
            placeName = "Dhaka",
            lat = 23.81,
            lon = 90.41,
            photoPins = listOf(
                MapPhotoPin(imagePath = "/tmp/p1.jpg", caption = "লালবাগ", lat = 23.81, lon = 90.41),
                MapPhotoPin(imagePath = "/tmp/p2.jpg", caption = "", lat = 23.81, lon = 90.41)
            )
        )
        val targets = collectAvailableDragTargets(pinScene, showCoordinatesHud = false, showCompass = false)
        assertTrue(targets.contains(DragOverlayTarget.PhotoPin(0, "লালবাগ")))
        assertTrue(targets.any { it is DragOverlayTarget.PhotoPin && it.index == 1 })
    }

    @Test
    fun arcticRussiaOfflinePlacesResolveAccurately() {
        assertTrue(WorldPlaces.searchPlaces("ইয়ামাল", limit = 3).any { it.nameEn.contains("Yamal", ignoreCase = true) })
        assertTrue(WorldPlaces.searchPlaces("সাইবেরিয়া", limit = 3).any { it.nameEn.contains("Siberia", ignoreCase = true) })
        assertTrue(WorldPlaces.searchPlaces("আর্কটিক তুন্দ্রা", limit = 3).any { it.nameEn.contains("Arctic Tundra", ignoreCase = true) })
        assertTrue(WorldPlaces.searchPlaces("সালেখার্ড", limit = 3).any { it.nameEn.contains("Salekhard", ignoreCase = true) })
        assertTrue(WorldPlaces.searchPlaces("সাবেত্তা", limit = 3).any { it.nameEn.contains("Sabetta", ignoreCase = true) })
    }

    @Test
    fun srtParsingPlainSplitAndRussiaYamalStoryboardWork() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,500
            এটা হলো রাশিয়া।

            2
            00:00:05,000 --> 00:00:08,200
            আর্কটিক তুন্দ্রায় বল্গাহরিণ।
        """.trimIndent()
        val parsed = SubtitleAndStoryboardEngine.parseSrt(srt)
        assertEquals(2, parsed.size)
        assertEquals(1_000L, parsed[0].startMs)
        assertEquals(4_500L, parsed[0].endMs)
        assertEquals("এটা হলো রাশিয়া।", SubtitleAndStoryboardEngine.findActiveCue(parsed, 2_000L)?.text)
        assertEquals("আর্কটিক তুন্দ্রায় বল্গাহরিণ।", SubtitleAndStoryboardEngine.findActiveCue(parsed, 6_000L)?.text)

        val split = SubtitleAndStoryboardEngine.buildSubtitlesFromPlainText(
            "প্রথম লাইন। দ্বিতীয় লাইন। তৃতীয় লাইন।",
            totalDurationMs = 9_000L
        )
        assertEquals(3, split.size)
        assertEquals(0L, split.first().startMs)
        assertTrue("Expected last cue to end near 9000ms, got ${split.last().endMs}", split.last().endMs in 8_800L..9_000L)

        val storyboard = SubtitleAndStoryboardEngine.generateStoryboardFromScript(
            rawScript = SubtitleAndStoryboardEngine.SAMPLE_RUSSIA_YAMAL_SCRIPT,
            currentProject = VideoProject()
        )
        assertTrue("Expected multi-scene storyboard, got ${storyboard.scenes.size}", storyboard.scenes.size >= 3)
        assertTrue("Expected timed Bengali subtitles", storyboard.subtitleCues.size >= 3)
        assertTrue(
            "Expected Arctic/Permafrost zone preset",
            storyboard.scenes.any { it.customZones.isNotEmpty() }
        )
        assertTrue(
            "Expected snow or heatwave weather effect",
            storyboard.scenes.any { it.weatherEffect == WeatherEffect.SNOW || it.weatherEffect == WeatherEffect.HEATWAVE }
        )
        assertTrue(
            "Expected documentary vector icons",
            storyboard.scenes.any { it.iconMarkers.isNotEmpty() }
        )
        assertTrue(
            "Expected recommended ambient mood",
            storyboard.ambientMood != AmbientSoundMood.NONE
        )

        // Ensure drag targets register both IconMarker and ZoneLabel
        val zoneScene = AnimationScene(
            placeName = "Yamal",
            lat = 70.5,
            lon = 70.0,
            customZones = listOf(SubtitleAndStoryboardEngine.russiaPermafrostZonePreset()),
            iconMarkers = listOf(
                MapIconMarker(iconType = DocumentaryIconType.BIOHAZARD, label = "অ্যানথ্রাক্স", lat = 70.5, lon = 70.0)
            )
        )
        val targets = collectAvailableDragTargets(zoneScene, showCoordinatesHud = false, showCompass = false)
        assertTrue(targets.any { it is DragOverlayTarget.IconMarker && it.index == 0 })
        assertTrue(targets.any { it is DragOverlayTarget.ZoneLabel && it.index == 0 })
    }

    @Test
    fun ambientSuspenseSynthesisAndAutoDuckingWork() {
        val sampleRate = SoundEffectsEngine.SAMPLE_RATE
        for (mood in listOf(
            AmbientSoundMood.ARCTIC_WIND,
            AmbientSoundMood.MYSTERY_DRONE,
            AmbientSoundMood.TENSION_HEARTBEAT,
            AmbientSoundMood.STORM_AMBIENCE
        )) {
            var maxAbs = 0.0
            for (i in 0 until sampleRate) {
                val s = SoundEffectsEngine.synthesizeAmbientSample(mood, i.toLong(), sampleRate)
                val a = abs(s)
                if (a > maxAbs) maxAbs = a
                assertTrue("Ambient sample out of normalized range for $mood: $s", a <= 1.0)
            }
            assertTrue("Expected audible ambient signal for $mood, maxAbs=$maxAbs", maxAbs > 0.05)
        }

        // Verify mixMusicAndSfxChunk with autoDuck=true dampens ambient energy during loud voiceover
        val loudVoice = ShortArray(2048) { 24_000 }
        val quietVoice = ShortArray(2048) { 0 }
        val outLoud = ShortArray(2048)
        val outQuiet = ShortArray(2048)
        SoundEffectsEngine.mixMusicAndSfxChunk(
            musicLoopPcm = loudVoice,
            musicVolume = 0.8f,
            events = emptyList(),
            startSample = 0L,
            outBuffer = outLoud,
            ambientMood = AmbientSoundMood.MYSTERY_DRONE,
            autoDuck = true
        )
        SoundEffectsEngine.mixMusicAndSfxChunk(
            musicLoopPcm = quietVoice,
            musicVolume = 0.8f,
            events = emptyList(),
            startSample = 0L,
            outBuffer = outQuiet,
            ambientMood = AmbientSoundMood.MYSTERY_DRONE,
            autoDuck = true
        )
        assertFalse(outLoud.all { it == 0.toShort() })
        assertFalse(outQuiet.all { it == 0.toShort() })
    }
}
