package com.example

import com.example.engine.InAppDecisionEngine
import com.example.model.AspectRatioPreset
import com.example.model.MapStyle
import com.example.model.SceneType
import com.example.model.VideoProject
import org.junit.Assert.assertEquals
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

        assertEquals(SceneType.COUNTRY_HIGHLIGHT, scenes[0].sceneType)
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
}
