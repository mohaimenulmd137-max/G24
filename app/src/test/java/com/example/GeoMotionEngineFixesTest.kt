package com.example

import com.example.engine.MapCanvasRenderer
import com.example.engine.SoundEffectsEngine
import com.example.model.AnimationScene
import com.example.model.LaunchPattern
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        val delayedScene = earlyScene.copy(
            actionStartFraction = 0.40f,
            actionEndFraction = 1.0f
        )

        val earlySchedules = SoundEffectsEngine.computeMissileSchedules(earlyScene, sceneStartMs = 0L)
        val delayedSchedules = SoundEffectsEngine.computeMissileSchedules(delayedScene, sceneStartMs = 0L)

        assertEquals(20, earlySchedules.size)
        assertEquals(20, delayedSchedules.size)

        // Delayed scene shifts first missile launch cleanly to ~40% of 5000ms = 2000ms
        assertEquals(0L, earlySchedules.first().launchTimeMs)
        assertEquals(2_000L, delayedSchedules.first().launchTimeMs)
        assertTrue(delayedSchedules.last().impactTimeMs > earlySchedules.last().impactTimeMs)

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
        assertEquals(SfxStyle.AUTO, scene.sfxStyleOverride)
        assertEquals(0.0f, scene.actionStartFraction, 0.001f)
        assertEquals(0.88f, scene.actionEndFraction, 0.001f)

        val project = VideoProject()
        assertTrue(project.sfxEnabled)
        assertTrue(project.sfxVolume > 0.5f)
        assertTrue(project.musicVolume > 0.4f)
    }
}
