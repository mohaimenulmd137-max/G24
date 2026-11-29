package com.example

import com.example.engine.InAppDecisionEngine
import com.example.model.AspectRatioPreset
import com.example.model.MapStyle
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
        val stops = result.project.keyframes.map { it.placeName }
        assertEquals(listOf("Dhaka", "Cox's Bazar"), stops)
        assertEquals(20_000L, result.project.totalDurationMs)
        assertEquals(MapStyle.TACTICAL_DARK, result.project.mapStyle)
        assertTrue(result.report.correctionsApplied.isNotEmpty())
    }

    @Test
    fun detectsVerticalReelsAndMultipleInternationalStops() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "tokiyo to londn then newyork reels neon 25s",
            currentProject = base
        )
        val stops = result.project.keyframes.map { it.placeName }
        assertEquals(listOf("Tokyo", "London", "New York"), stops)
        assertEquals(AspectRatioPreset.VERTICAL_9_16, result.project.aspectRatio)
        assertEquals(MapStyle.NEON_CYBER, result.project.mapStyle)
        assertEquals(25_000L, result.project.totalDurationMs)
    }

    @Test
    fun handlesVaguePromptWithCuratedFallback() {
        val base = VideoProject()
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = "সুন্দর একটা বাংলাদেশ ভ্রমণ ভিডিও বানাও",
            currentProject = base
        )
        assertTrue(result.project.keyframes.size >= 3)
        assertEquals("Dhaka", result.project.keyframes.first().placeName)
    }
}
