package com.example

import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.model.AnimationScene
import com.example.model.MapCalloutOverlay
import com.example.model.RouteWaypoint
import com.example.model.SceneType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExampleUnitTest {

    @Test
    fun bundledHighResWorldBordersAssetLoadsAndResolvesAllCountries() {
        val candidates = listOf(
            File("src/main/assets/world_borders_50m.bin"),
            File("app/src/main/assets/world_borders_50m.bin")
        )
        val binFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected bundled world_borders_50m.bin asset to exist", binFile != null)

        binFile!!.inputStream().use { stream ->
            WorldAtlasData.loadHighResBordersFromStream(stream)
        }

        val bdRings = WorldAtlasData.findCountryRings("Bangladesh")
        assertTrue("Bangladesh rings should be loaded", bdRings.isNotEmpty())
        assertTrue("Bangladesh outer ring should be high-res (>=500 pts)", bdRings.first().size / 2 >= 500)

        val indiaRings = WorldAtlasData.findCountryRings("India")
        assertTrue("India outer ring should be high-res (>=1000 pts)", indiaRings.isNotEmpty() && indiaRings.first().size / 2 >= 1000)

        val usaRings = WorldAtlasData.findCountryRings("United States")
        assertTrue("USA multi-polygon islands should all load", usaRings.size >= 10)
        assertTrue("USA alias should resolve", WorldAtlasData.findCountryRings("USA").isNotEmpty())
        assertTrue("UAE alias should resolve", WorldAtlasData.findCountryRings("UAE").isNotEmpty())
        assertTrue("DR Congo alias should resolve", WorldAtlasData.findCountryRings("DR Congo").isNotEmpty())
        assertTrue("Japan multi-island rings should load", WorldAtlasData.findCountryRings("Japan").size >= 4)
    }

    @Test
    fun manualRouteWaypointsAndLabelOffsetDefaultsAreConsistent() {
        val scene = AnimationScene(
            sceneType = SceneType.ROUTE_JOURNEY,
            placeName = "Chattogram",
            lat = 22.3569,
            lon = 91.7832,
            originName = "Dhaka",
            originLat = 23.8103,
            originLon = 90.4125,
            routeWaypoints = listOf(
                RouteWaypoint("Cumilla", 23.4607, 91.1809),
                RouteWaypoint("Feni", 23.0159, 91.3976)
            ),
            iconScale = 1.6f,
            labelScale = 1.4f,
            labelOffsetX = 0.2f,
            labelOffsetY = -0.15f,
            showPlaceLabel = false,
            calloutOverlay = MapCalloutOverlay("Test", offsetX = 0.1f, offsetY = -0.2f, textScale = 1.2f)
        )
        assertEquals("Dhaka", scene.originName)
        assertEquals(2, scene.routeWaypoints.size)
        assertEquals(1.6f, scene.iconScale, 0.001f)
        assertEquals(1.4f, scene.labelScale, 0.001f)
        assertEquals(0.2f, scene.labelOffsetX, 0.001f)
        assertEquals(-0.15f, scene.labelOffsetY, 0.001f)
        assertFalse(scene.showPlaceLabel)
        assertEquals(0.1f, scene.calloutOverlay!!.offsetX, 0.001f)
    }

    @Test
    fun offlineGazetteerSearchFindsBengaliAndEnglishPlaces() {
        val dhakaMatches = WorldPlaces.searchPlaces("ঢাকা", limit = 10)
        assertTrue(dhakaMatches.any { it.nameEn == "Dhaka" })

        val hormuzMatches = WorldPlaces.searchPlaces("Hormuz", limit = 10)
        assertTrue(hormuzMatches.any { it.nameEn.contains("Hormuz", ignoreCase = true) })
    }

    @Test
    fun documentaryAnimationModelsPreserve3DPopOutCounterAndFlowArrow() {
        val counter = com.example.model.StatCounterOverlay(
            label = "Defense Budget",
            startValue = 10.0,
            endValue = 85.0,
            suffix = "B"
        )
        val scene = AnimationScene(
            sceneType = SceneType.COUNTRY_HIGHLIGHT,
            placeName = "Bangladesh",
            lat = 23.8,
            lon = 90.4,
            vehicleType = com.example.model.VehicleType.TANK,
            trailLineStyle = com.example.model.TrailLineStyle.FLOW_ARROW,
            countryPopOut3D = true,
            kenBurnsDrift = true,
            cinematicFrame = true,
            statCounter = counter
        )
        assertTrue(scene.countryPopOut3D)
        assertTrue(scene.kenBurnsDrift)
        assertTrue(scene.cinematicFrame)
        assertEquals(com.example.model.VehicleType.TANK, scene.vehicleType)
        assertEquals(com.example.model.TrailLineStyle.FLOW_ARROW, scene.trailLineStyle)
        assertEquals(85.0, scene.statCounter?.endValue ?: 0.0, 0.01)
    }
}
