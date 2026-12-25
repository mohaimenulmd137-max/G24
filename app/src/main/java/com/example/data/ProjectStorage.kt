package com.example.data

import android.content.Context
import com.example.model.ActionSpeed
import com.example.model.AmbientSoundMood
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.CameraFocusMode
import com.example.model.CameraKeyframe
import com.example.model.CustomPolygonZone
import com.example.model.CutawayImageCard
import com.example.model.CutawayLayoutStyle
import com.example.model.DayNightMode
import com.example.model.DocumentaryIconType
import com.example.model.EasingCurve
import com.example.model.GpsPoint
import com.example.model.HighlightStyle
import com.example.model.HighlightedCountryLayer
import com.example.model.LaunchPattern
import com.example.model.MapCalloutOverlay
import com.example.model.MapIconMarker
import com.example.model.MapLabelFont
import com.example.model.MapPhotoPin
import com.example.model.MapStyle
import com.example.model.MarchingUnitLayer
import com.example.model.MarkerStyle
import com.example.model.PhotoPinPopOrder
import com.example.model.RangeRingOverlay
import com.example.model.RouteStyle
import com.example.model.RouteWaypoint
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.StatCounterOverlay
import com.example.model.SubtitleCue
import com.example.data.StatMetric
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.TransitionStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import com.example.model.WeatherEffect
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ProjectStorage(private val context: Context) {

    private val storageFile = File(context.filesDir, "geomotion_projects_v2.json")

    fun loadProjects(): List<VideoProject> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(storageFile.readText())
            (0 until arr.length()).map { idx -> parseProject(arr.getJSONObject(idx)) }
        }.getOrElse { emptyList() }
    }

    fun saveProject(project: VideoProject) {
        val current = loadProjects().toMutableList()
        val existingIdx = current.indexOfFirst { it.id == project.id }
        if (existingIdx >= 0) current[existingIdx] = project else current.add(0, project)
        writeAll(current.take(25))
    }

    fun deleteProject(projectId: String) {
        writeAll(loadProjects().filterNot { it.id == projectId })
    }

    private fun writeAll(projects: List<VideoProject>) {
        val arr = JSONArray()
        projects.forEach { arr.put(serializeProject(it)) }
        storageFile.writeText(arr.toString())
    }

    private fun serializeProject(p: VideoProject): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("title", p.title)
        put("mapStyle", p.mapStyle.name)
        put("aspectRatio", p.aspectRatio.name)
        put("routeStyle", p.routeStyle.name)
        put("showGrid", p.showGrid)
        put("showCompass", p.showCompass)
        put("showCoordinatesHud", p.showCoordinatesHud)
        put("showBeatPulse", p.showBeatPulse)
        put("beatSyncEnabled", p.beatSyncEnabled)
        put("useRealMapTiles", p.useRealMapTiles)
        put("sfxEnabled", p.sfxEnabled)
        put("sfxVolume", p.sfxVolume.toDouble())
        put("musicVolume", p.musicVolume.toDouble())
        put("autoDuckMusic", p.autoDuckMusic)
        put("ambientSoundMood", p.ambientSoundMood.name)
        put("showSubtitles", p.showSubtitles)
        if (p.subtitleCues.isNotEmpty()) {
            val subArr = JSONArray()
            p.subtitleCues.forEach { cue ->
                subArr.put(JSONObject().apply {
                    put("id", cue.id)
                    put("startMs", cue.startMs)
                    put("endMs", cue.endMs)
                    put("text", cue.text)
                })
            }
            put("subtitleCues", subArr)
        }
        put("lastModifiedMs", p.lastModifiedMs)

        val scArr = JSONArray()
        p.scenes.forEach { s ->
            scArr.put(JSONObject().apply {
                put("id", s.id)
                put("sceneType", s.sceneType.name)
                put("placeName", s.placeName)
                put("subtitle", s.subtitle)
                put("lat", s.lat)
                put("lon", s.lon)
                put("zoom", s.zoom.toDouble())
                put("bearing", s.bearing.toDouble())
                put("tiltDegrees", s.tiltDegrees.toDouble())
                put("durationMs", s.durationMs)
                put("transitionMs", s.transitionMs)
                put("transition", s.transition.name)
                put("easingCurve", s.easingCurve.name)
                put("markerStyle", s.markerStyle.name)
                put("vehicleType", s.vehicleType.name)
                put("showCalloutDistance", s.showCalloutDistance)
                put("mapStyleOverride", s.mapStyleOverride?.name ?: "")
                put("highlightCountry", s.highlightCountry ?: "")
                if (s.borderColorHex != null) put("borderColorHex", s.borderColorHex)
                put("borderDrawSpeedSlow", s.borderDrawSpeedSlow)
                put("emergeOriginFromMap", s.emergeOriginFromMap)
                put("impactCraterFire", s.impactCraterFire)
                if (s.waypointLat != null && s.waypointLon != null) {
                    put("waypointLat", s.waypointLat)
                    put("waypointLon", s.waypointLon)
                }
                val extraArr = JSONArray()
                s.extraHighlightCountries.forEach { layer ->
                    extraArr.put(JSONObject().apply {
                        put("countryName", layer.countryName)
                        put("colorHex", layer.colorHex)
                        put("showBorder", layer.showBorder)
                        put("showLabel", layer.showLabel)
                        put("showLabelBoxBg", layer.showLabelBoxBg)
                        if (layer.labelOverride != null) put("labelOverride", layer.labelOverride)
                        put("offsetX", layer.offsetX.toDouble())
                        put("offsetY", layer.offsetY.toDouble())
                        put("labelScale", layer.labelScale.toDouble())
                    })
                }
                put("extraHighlightCountries", extraArr)
                val marchArr = JSONArray()
                s.dualMarchUnits.forEach { u ->
                    marchArr.put(JSONObject().apply {
                        put("originName", u.originName)
                        put("originLat", u.originLat)
                        put("originLon", u.originLon)
                        put("targetName", u.targetName)
                        put("targetLat", u.targetLat)
                        put("targetLon", u.targetLon)
                        put("vehicleType", u.vehicleType.name)
                        put("colorHex", u.colorHex)
                        put("unitCount", u.unitCount)
                        put("emergeFromMap", u.emergeFromMap)
                        put("showBadge", u.showBadge)
                        put("showBadgeBoxBg", u.showBadgeBoxBg)
                        put("badgeOffsetX", u.badgeOffsetX.toDouble())
                        put("badgeOffsetY", u.badgeOffsetY.toDouble())
                        put("badgeScale", u.badgeScale.toDouble())
                    })
                }
                put("dualMarchUnits", marchArr)
                put("accentColorHex", s.accentColorHex)
                put("borderWidthPx", s.borderWidthPx.toDouble())
                put("pinCount", s.pinCount)
                put("dimSurroundings", s.dimSurroundings)
                put("followActionCamera", s.followActionCamera)
                put("cameraFocusMode", s.cameraFocusMode.name)
                put("trailLineStyle", s.trailLineStyle.name)
                put("trailDirection", s.trailDirection.name)
                put("highlightStyle", s.highlightStyle.name)
                put("actionSpeed", s.actionSpeed.name)
                put("missileCount", s.missileCount)
                put("launchPattern", s.launchPattern.name)
                put("impactSmokeEnabled", s.impactSmokeEnabled)
                put("impactCameraShake", s.impactCameraShake)
                put("comparisonCountries", JSONArray(s.comparisonCountries))
                put("comparisonMetrics", JSONArray(s.comparisonMetrics.map { it.name }))
                put("showCompareCard", s.showCompareCard)
                put("showCompareCardBg", s.showCompareCardBg)
                put("compareCardOffsetX", s.compareCardOffsetX.toDouble())
                put("compareCardOffsetY", s.compareCardOffsetY.toDouble())
                put("compareCardScale", s.compareCardScale.toDouble())
                if (s.startYear != null) put("startYear", s.startYear)
                if (s.endYear != null) put("endYear", s.endYear)
                s.calloutOverlay?.let { c ->
                    put("calloutOverlay", JSONObject().apply {
                        put("text", c.text)
                        if (c.targetLat != null) put("targetLat", c.targetLat)
                        if (c.targetLon != null) put("targetLon", c.targetLon)
                        put("isAlert", c.isAlert)
                        put("colorHex", c.colorHex)
                        put("offsetX", c.offsetX.toDouble())
                        put("offsetY", c.offsetY.toDouble())
                        put("textScale", c.textScale.toDouble())
                    })
                }
                s.rangeRing?.let { r ->
                    put("rangeRing", JSONObject().apply {
                        put("centerName", r.centerName)
                        put("centerLat", r.centerLat)
                        put("centerLon", r.centerLon)
                        put("radiusKm", r.radiusKm)
                        put("colorHex", r.colorHex)
                        put("showRadarSweep", r.showRadarSweep)
                        put("showBadge", r.showBadge)
                        put("showBadgeBg", r.showBadgeBg)
                        put("badgeOffsetX", r.badgeOffsetX.toDouble())
                        put("badgeOffsetY", r.badgeOffsetY.toDouble())
                    })
                }
                if (s.blocBadgeTitle != null) put("blocBadgeTitle", s.blocBadgeTitle)
                if (s.hookTitleText != null) put("hookTitleText", s.hookTitleText)
                if (s.lowerThirdText != null) put("lowerThirdText", s.lowerThirdText)
                if (s.originName != null) put("originName", s.originName)
                if (s.originLat != null && s.originLon != null) {
                    put("originLat", s.originLat)
                    put("originLon", s.originLon)
                }
                val wpArr = JSONArray()
                s.routeWaypoints.forEach { wp ->
                    wpArr.put(JSONObject().apply {
                        put("name", wp.name)
                        put("lat", wp.lat)
                        put("lon", wp.lon)
                    })
                }
                put("routeWaypoints", wpArr)
                put("iconScale", s.iconScale.toDouble())
                put("labelScale", s.labelScale.toDouble())
                put("labelOffsetX", s.labelOffsetX.toDouble())
                put("labelOffsetY", s.labelOffsetY.toDouble())
                if (s.labelColorHex != null) put("labelColorHex", s.labelColorHex)
                put("showPlaceLabel", s.showPlaceLabel)
                put("showLabelBoxBg", s.showLabelBoxBg)
                put("showPlaceSubtitle", s.showPlaceSubtitle)
                put("showLocationPin", s.showLocationPin)
                put("hookOffsetX", s.hookOffsetX.toDouble())
                put("hookOffsetY", s.hookOffsetY.toDouble())
                put("lowerThirdOffsetX", s.lowerThirdOffsetX.toDouble())
                put("lowerThirdOffsetY", s.lowerThirdOffsetY.toDouble())
                put("counterOffsetX", s.counterOffsetX.toDouble())
                put("counterOffsetY", s.counterOffsetY.toDouble())
                put("yearTickerOffsetX", s.yearTickerOffsetX.toDouble())
                put("yearTickerOffsetY", s.yearTickerOffsetY.toDouble())
                put("blocOffsetX", s.blocOffsetX.toDouble())
                put("blocOffsetY", s.blocOffsetY.toDouble())
                put("hudOffsetX", s.hudOffsetX.toDouble())
                put("hudOffsetY", s.hudOffsetY.toDouble())
                put("compassOffsetX", s.compassOffsetX.toDouble())
                put("compassOffsetY", s.compassOffsetY.toDouble())
                put("actionStartFraction", s.actionStartFraction.toDouble())
                put("actionEndFraction", s.actionEndFraction.toDouble())
                put("actionFullClipTiming", s.actionFullClipTiming)
                put("missileCustomLaunchFractions", JSONArray(s.missileCustomLaunchFractions.map { it.toDouble() }))
                put("sfxEnabled", s.sfxEnabled)
                put("sfxVolume", s.sfxVolume.toDouble())
                put("sfxStyleOverride", s.sfxStyleOverride.name)
                put("countryPopOut3D", s.countryPopOut3D)
                put("kenBurnsDrift", s.kenBurnsDrift)
                put("cinematicFrame", s.cinematicFrame)
                s.statCounter?.let { sc ->
                    put("statCounter", JSONObject().apply {
                        put("label", sc.label)
                        put("startValue", sc.startValue)
                        put("endValue", sc.endValue)
                        put("suffix", sc.suffix)
                        put("colorHex", sc.colorHex)
                    })
                }
                put("weatherEffect", s.weatherEffect.name)
                put("dayNightMode", s.dayNightMode.name)
                put("labelFont", s.labelFont.name)
                if (s.cameraKeyframes.isNotEmpty()) {
                    val kfArr = JSONArray()
                    s.cameraKeyframes.forEach { kf ->
                        kfArr.put(JSONObject().apply {
                            put("t", kf.timeMs)
                            put("lat", kf.lat)
                            put("lon", kf.lon)
                            put("z", kf.zoom.toDouble())
                            put("b", kf.bearing.toDouble())
                            put("tilt", kf.tiltDegrees.toDouble())
                        })
                    }
                    put("cameraKeyframes", kfArr)
                }
                put("photoPinPopOrder", s.photoPinPopOrder.name)
                if (s.photoPins.isNotEmpty()) {
                    val ppArr = JSONArray()
                    s.photoPins.forEach { pin ->
                        ppArr.put(JSONObject().apply {
                            put("id", pin.id)
                            put("imagePath", pin.imagePath)
                            put("caption", pin.caption)
                            put("lat", pin.lat)
                            put("lon", pin.lon)
                            put("offsetX", pin.offsetX.toDouble())
                            put("offsetY", pin.offsetY.toDouble())
                            put("sizeScale", pin.sizeScale.toDouble())
                            put("borderColorHex", pin.borderColorHex)
                            put("showLeaderLine", pin.showLeaderLine)
                            if (pin.customAppearFraction != null) {
                                put("customAppearFraction", pin.customAppearFraction.toDouble())
                            }
                        })
                    }
                    put("photoPins", ppArr)
                }
                if (s.customZones.isNotEmpty()) {
                    val czArr = JSONArray()
                    s.customZones.forEach { zone ->
                        czArr.put(JSONObject().apply {
                            put("id", zone.id)
                            put("name", zone.name)
                            put("fillColorHex", zone.fillColorHex)
                            put("strokeColorHex", zone.strokeColorHex)
                            put("fillAlpha", zone.fillAlpha.toDouble())
                            put("showLabel", zone.showLabel)
                            put("labelOffsetX", zone.labelOffsetX.toDouble())
                            put("labelOffsetY", zone.labelOffsetY.toDouble())
                            val ptArr = JSONArray()
                            zone.points.forEach { pt ->
                                ptArr.put(JSONObject().apply {
                                    put("lat", pt.lat)
                                    put("lon", pt.lon)
                                    put("name", pt.name)
                                })
                            }
                            put("points", ptArr)
                        })
                    }
                    put("customZones", czArr)
                }
                if (s.iconMarkers.isNotEmpty()) {
                    val imArr = JSONArray()
                    s.iconMarkers.forEach { m ->
                        imArr.put(JSONObject().apply {
                            put("id", m.id)
                            put("iconType", m.iconType.name)
                            put("label", m.label)
                            put("lat", m.lat)
                            put("lon", m.lon)
                            put("offsetX", m.offsetX.toDouble())
                            put("offsetY", m.offsetY.toDouble())
                            put("sizeScale", m.sizeScale.toDouble())
                            put("colorHex", m.colorHex)
                            put("showPulseRing", m.showPulseRing)
                        })
                    }
                    put("iconMarkers", imArr)
                }
                s.cutawayCard?.let { card ->
                    put("cutawayCard", JSONObject().apply {
                        put("id", card.id)
                        put("imagePath", card.imagePath)
                        put("title", card.title)
                        put("bodyText", card.bodyText)
                        put("startFraction", card.startFraction.toDouble())
                        put("endFraction", card.endFraction.toDouble())
                        put("layoutStyle", card.layoutStyle.name)
                    })
                }
            })
        }
        put("scenes", scArr)

        p.audioTrack?.let { a ->
            put("audioTrack", JSONObject().apply {
                put("id", a.id)
                put("displayName", a.displayName)
                put("localFilePath", a.localFilePath)
                put("sourceUriString", a.sourceUriString ?: "")
                put("durationMs", a.durationMs)
                put("bpm", a.bpm)
                put("isBuiltIn", a.isBuiltIn)
                put("waveformBins", JSONArray(a.waveformBins.map { it.toDouble() }))
                put("beatTimestampsMs", JSONArray(a.beatTimestampsMs))
            })
        }

        val gpsArr = JSONArray()
        p.gpsTrack.forEach { g ->
            gpsArr.put(JSONObject().apply {
                put("lat", g.lat)
                put("lon", g.lon)
                put("speedKmh", g.speedKmh.toDouble())
                put("bearing", g.bearing.toDouble())
                put("timestampMs", g.timestampMs)
            })
        }
        put("gpsTrack", gpsArr)
    }

    private fun parseProject(obj: JSONObject): VideoProject {
        val scenes = mutableListOf<AnimationScene>()
        val scArr = obj.optJSONArray("scenes") ?: JSONArray()
        for (i in 0 until scArr.length()) {
            val s = scArr.getJSONObject(i)
            val overrideStr = s.optString("mapStyleOverride", "")
            val overrideStyle = if (overrideStr.isNotBlank()) {
                runCatching { MapStyle.valueOf(overrideStr) }.getOrNull()
            } else null

            val extraArr = s.optJSONArray("extraHighlightCountries") ?: JSONArray()
            val extraLayers = (0 until extraArr.length()).mapNotNull { j ->
                val objLayer = extraArr.optJSONObject(j) ?: return@mapNotNull null
                val cname = objLayer.optString("countryName", "").ifBlank { return@mapNotNull null }
                HighlightedCountryLayer(
                    countryName = cname,
                    colorHex = objLayer.optInt("colorHex", 0xFF00E5FF.toInt()),
                    showBorder = objLayer.optBoolean("showBorder", true),
                    showLabel = objLayer.optBoolean("showLabel", true),
                    showLabelBoxBg = objLayer.optBoolean("showLabelBoxBg", true),
                    labelOverride = objLayer.optString("labelOverride", "").ifBlank { null },
                    offsetX = objLayer.optDouble("offsetX", 0.0).toFloat(),
                    offsetY = objLayer.optDouble("offsetY", 0.0).toFloat(),
                    labelScale = objLayer.optDouble("labelScale", 1.0).toFloat().coerceIn(0.6f, 2.0f)
                )
            }
            val hasBorderColor = s.has("borderColorHex")
            val marchArr = s.optJSONArray("dualMarchUnits") ?: JSONArray()
            val marchUnits = (0 until marchArr.length()).mapNotNull { j ->
                val mu = marchArr.optJSONObject(j) ?: return@mapNotNull null
                val oName = mu.optString("originName", "").ifBlank { return@mapNotNull null }
                val tName = mu.optString("targetName", "").ifBlank { return@mapNotNull null }
                MarchingUnitLayer(
                    originName = oName,
                    originLat = mu.optDouble("originLat", 0.0),
                    originLon = mu.optDouble("originLon", 0.0),
                    targetName = tName,
                    targetLat = mu.optDouble("targetLat", 0.0),
                    targetLon = mu.optDouble("targetLon", 0.0),
                    vehicleType = runCatching { VehicleType.valueOf(mu.optString("vehicleType", VehicleType.ARMY.name)) }
                        .getOrDefault(VehicleType.ARMY),
                    colorHex = mu.optInt("colorHex", 0xFFFF3B30.toInt()),
                    unitCount = mu.optInt("unitCount", 5),
                    emergeFromMap = mu.optBoolean("emergeFromMap", true),
                    showBadge = mu.optBoolean("showBadge", true),
                    showBadgeBoxBg = mu.optBoolean("showBadgeBoxBg", true),
                    badgeOffsetX = mu.optDouble("badgeOffsetX", 0.0).toFloat(),
                    badgeOffsetY = mu.optDouble("badgeOffsetY", 0.0).toFloat(),
                    badgeScale = mu.optDouble("badgeScale", 1.0).toFloat().coerceIn(0.6f, 2.0f)
                )
            }

            scenes.add(
                AnimationScene(
                    id = s.getString("id"),
                    sceneType = runCatching { SceneType.valueOf(s.getString("sceneType")) }
                        .getOrDefault(SceneType.FLY_TO_PLACE),
                    placeName = s.getString("placeName"),
                    subtitle = s.optString("subtitle", ""),
                    lat = s.getDouble("lat"),
                    lon = s.getDouble("lon"),
                    zoom = s.optDouble("zoom", 10.0).toFloat(),
                    bearing = s.optDouble("bearing", 0.0).toFloat(),
                    tiltDegrees = s.optDouble("tiltDegrees", 24.0).toFloat().coerceIn(0f, 55f),
                    durationMs = s.optLong("durationMs", 4_000L),
                    transitionMs = s.optLong("transitionMs", 1_500L),
                    transition = runCatching { TransitionStyle.valueOf(s.getString("transition")) }
                        .getOrDefault(TransitionStyle.CINEMATIC_ARC),
                    easingCurve = runCatching { EasingCurve.valueOf(s.optString("easingCurve", EasingCurve.CINEMATIC_EASE.name)) }
                        .getOrDefault(EasingCurve.CINEMATIC_EASE),
                    markerStyle = runCatching { MarkerStyle.valueOf(s.getString("markerStyle")) }
                        .getOrDefault(MarkerStyle.PULSE_PIN),
                    vehicleType = runCatching { VehicleType.valueOf(s.optString("vehicleType", VehicleType.AIRPLANE.name)) }
                        .getOrDefault(VehicleType.AIRPLANE),
                    showCalloutDistance = s.optBoolean("showCalloutDistance", true),
                    mapStyleOverride = overrideStyle,
                    highlightCountry = s.optString("highlightCountry", "").ifBlank { null },
                    borderColorHex = if (hasBorderColor) s.optInt("borderColorHex") else null,
                    borderDrawSpeedSlow = s.optBoolean("borderDrawSpeedSlow", false),
                    emergeOriginFromMap = s.optBoolean("emergeOriginFromMap", false),
                    impactCraterFire = s.optBoolean("impactCraterFire", false),
                    waypointLat = if (s.has("waypointLat")) s.optDouble("waypointLat") else null,
                    waypointLon = if (s.has("waypointLon")) s.optDouble("waypointLon") else null,
                    extraHighlightCountries = extraLayers,
                    dualMarchUnits = marchUnits,
                    accentColorHex = s.optInt("accentColorHex", 0xFF00E5FF.toInt()),
                    borderWidthPx = s.optDouble("borderWidthPx", 4.6).toFloat(),
                    pinCount = s.optInt("pinCount", 1).coerceIn(1, 12),
                    dimSurroundings = s.optBoolean("dimSurroundings", false),
                    followActionCamera = s.optBoolean("followActionCamera", false),
                    cameraFocusMode = runCatching { CameraFocusMode.valueOf(s.optString("cameraFocusMode", CameraFocusMode.AUTO.name)) }
                        .getOrDefault(CameraFocusMode.AUTO),
                    trailLineStyle = runCatching { TrailLineStyle.valueOf(s.optString("trailLineStyle", TrailLineStyle.CURVED.name)) }
                        .getOrDefault(TrailLineStyle.CURVED),
                    trailDirection = runCatching { TrailDirection.valueOf(s.optString("trailDirection", TrailDirection.FORWARD.name)) }
                        .getOrDefault(TrailDirection.FORWARD),
                    highlightStyle = runCatching { HighlightStyle.valueOf(s.optString("highlightStyle", HighlightStyle.PULSE.name)) }
                        .getOrDefault(HighlightStyle.PULSE),
                    actionSpeed = runCatching { ActionSpeed.valueOf(s.optString("actionSpeed", ActionSpeed.NORMAL.name)) }
                        .getOrDefault(ActionSpeed.NORMAL),
                    missileCount = s.optInt("missileCount", 1).coerceIn(1, 30),
                    launchPattern = runCatching { LaunchPattern.valueOf(s.optString("launchPattern", LaunchPattern.SEQUENTIAL.name)) }
                        .getOrDefault(LaunchPattern.SEQUENTIAL),
                    impactSmokeEnabled = s.optBoolean("impactSmokeEnabled", false),
                    impactCameraShake = s.optBoolean("impactCameraShake", false),
                    comparisonCountries = (s.optJSONArray("comparisonCountries") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx -> arr.optString(idx, "").ifBlank { null } }
                    },
                    comparisonMetrics = (s.optJSONArray("comparisonMetrics") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx ->
                            runCatching { StatMetric.valueOf(arr.optString(idx, "")) }.getOrNull()
                        }
                    },
                    showCompareCard = s.optBoolean("showCompareCard", true),
                    showCompareCardBg = s.optBoolean("showCompareCardBg", true),
                    compareCardOffsetX = s.optDouble("compareCardOffsetX", 0.0).toFloat(),
                    compareCardOffsetY = s.optDouble("compareCardOffsetY", 0.0).toFloat(),
                    compareCardScale = s.optDouble("compareCardScale", 1.0).toFloat().coerceIn(0.6f, 1.5f),
                    startYear = if (s.has("startYear")) s.optInt("startYear") else null,
                    endYear = if (s.has("endYear")) s.optInt("endYear") else null,
                    calloutOverlay = s.optJSONObject("calloutOverlay")?.let { c ->
                        val txt = c.optString("text", "").ifBlank { return@let null }
                        MapCalloutOverlay(
                            text = txt,
                            targetLat = if (c.has("targetLat")) c.optDouble("targetLat") else null,
                            targetLon = if (c.has("targetLon")) c.optDouble("targetLon") else null,
                            isAlert = c.optBoolean("isAlert", false),
                            colorHex = c.optInt("colorHex", 0xFFFF3B30.toInt()),
                            offsetX = c.optDouble("offsetX", 0.0).toFloat(),
                            offsetY = c.optDouble("offsetY", 0.0).toFloat(),
                            textScale = c.optDouble("textScale", 1.0).toFloat().coerceIn(0.6f, 2.0f)
                        )
                    },
                    rangeRing = s.optJSONObject("rangeRing")?.let { r ->
                        RangeRingOverlay(
                            centerName = r.optString("centerName", ""),
                            centerLat = r.optDouble("centerLat", 0.0),
                            centerLon = r.optDouble("centerLon", 0.0),
                            radiusKm = r.optDouble("radiusKm", 1500.0),
                            colorHex = r.optInt("colorHex", 0xFFFF3B30.toInt()),
                            showRadarSweep = r.optBoolean("showRadarSweep", true),
                            showBadge = r.optBoolean("showBadge", true),
                            showBadgeBg = r.optBoolean("showBadgeBg", true),
                            badgeOffsetX = r.optDouble("badgeOffsetX", 0.0).toFloat(),
                            badgeOffsetY = r.optDouble("badgeOffsetY", 0.0).toFloat()
                        )
                    },
                    blocBadgeTitle = s.optString("blocBadgeTitle", "").ifBlank { null },
                    hookTitleText = s.optString("hookTitleText", "").ifBlank { null },
                    lowerThirdText = s.optString("lowerThirdText", "").ifBlank { null },
                    originName = s.optString("originName", "").ifBlank { null },
                    originLat = if (s.has("originLat")) s.optDouble("originLat") else null,
                    originLon = if (s.has("originLon")) s.optDouble("originLon") else null,
                    routeWaypoints = (s.optJSONArray("routeWaypoints") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx ->
                            val wp = arr.optJSONObject(idx) ?: return@mapNotNull null
                            RouteWaypoint(
                                name = wp.optString("name", ""),
                                lat = wp.optDouble("lat", 0.0),
                                lon = wp.optDouble("lon", 0.0)
                            )
                        }
                    },
                    iconScale = s.optDouble("iconScale", 1.0).toFloat().coerceIn(0.5f, 2.5f),
                    labelScale = s.optDouble("labelScale", 1.0).toFloat().coerceIn(0.6f, 2.0f),
                    labelOffsetX = s.optDouble("labelOffsetX", 0.0).toFloat(),
                    labelOffsetY = s.optDouble("labelOffsetY", 0.0).toFloat(),
                    labelColorHex = if (s.has("labelColorHex")) s.optInt("labelColorHex") else null,
                    showPlaceLabel = s.optBoolean("showPlaceLabel", true),
                    showLabelBoxBg = s.optBoolean("showLabelBoxBg", true),
                    showPlaceSubtitle = s.optBoolean("showPlaceSubtitle", true),
                    showLocationPin = s.optBoolean("showLocationPin", true),
                    hookOffsetX = s.optDouble("hookOffsetX", 0.0).toFloat(),
                    hookOffsetY = s.optDouble("hookOffsetY", 0.0).toFloat(),
                    lowerThirdOffsetX = s.optDouble("lowerThirdOffsetX", 0.0).toFloat(),
                    lowerThirdOffsetY = s.optDouble("lowerThirdOffsetY", 0.0).toFloat(),
                    counterOffsetX = s.optDouble("counterOffsetX", 0.0).toFloat(),
                    counterOffsetY = s.optDouble("counterOffsetY", 0.0).toFloat(),
                    yearTickerOffsetX = s.optDouble("yearTickerOffsetX", 0.0).toFloat(),
                    yearTickerOffsetY = s.optDouble("yearTickerOffsetY", 0.0).toFloat(),
                    blocOffsetX = s.optDouble("blocOffsetX", 0.0).toFloat(),
                    blocOffsetY = s.optDouble("blocOffsetY", 0.0).toFloat(),
                    hudOffsetX = s.optDouble("hudOffsetX", 0.0).toFloat(),
                    hudOffsetY = s.optDouble("hudOffsetY", 0.0).toFloat(),
                    compassOffsetX = s.optDouble("compassOffsetX", 0.0).toFloat(),
                    compassOffsetY = s.optDouble("compassOffsetY", 0.0).toFloat(),
                    actionStartFraction = s.optDouble("actionStartFraction", 0.0).toFloat().coerceIn(0f, 0.88f),
                    actionEndFraction = s.optDouble("actionEndFraction", 0.88).toFloat().coerceIn(0.10f, 1.0f),
                    actionFullClipTiming = s.optBoolean("actionFullClipTiming", true),
                    missileCustomLaunchFractions = (s.optJSONArray("missileCustomLaunchFractions") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).map { idx -> arr.optDouble(idx, 0.0).toFloat().coerceIn(0f, 0.85f) }
                    },
                    sfxEnabled = s.optBoolean("sfxEnabled", true),
                    sfxVolume = s.optDouble("sfxVolume", 1.0).toFloat().coerceIn(0f, 1.5f),
                    sfxStyleOverride = runCatching {
                        SfxStyle.valueOf(s.optString("sfxStyleOverride", SfxStyle.AUTO.name))
                    }.getOrDefault(SfxStyle.AUTO),
                    countryPopOut3D = s.optBoolean("countryPopOut3D", false),
                    kenBurnsDrift = s.optBoolean("kenBurnsDrift", false),
                    cinematicFrame = s.optBoolean("cinematicFrame", false),
                    statCounter = s.optJSONObject("statCounter")?.let { sc ->
                        val lbl = sc.optString("label", "").ifBlank { return@let null }
                        StatCounterOverlay(
                            label = lbl,
                            startValue = sc.optDouble("startValue", 0.0),
                            endValue = sc.optDouble("endValue", 100.0),
                            suffix = sc.optString("suffix", ""),
                            colorHex = sc.optInt("colorHex", 0xFF00E5FF.toInt())
                        )
                    },
                    weatherEffect = runCatching {
                        WeatherEffect.valueOf(s.optString("weatherEffect", WeatherEffect.NONE.name))
                    }.getOrDefault(WeatherEffect.NONE),
                    dayNightMode = runCatching {
                        DayNightMode.valueOf(s.optString("dayNightMode", DayNightMode.OFF.name))
                    }.getOrDefault(DayNightMode.OFF),
                    labelFont = runCatching {
                        MapLabelFont.valueOf(s.optString("labelFont", MapLabelFont.DEFAULT_SANS.name))
                    }.getOrDefault(MapLabelFont.DEFAULT_SANS),
                    cameraKeyframes = (s.optJSONArray("cameraKeyframes") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx ->
                            val kf = arr.optJSONObject(idx) ?: return@mapNotNull null
                            CameraKeyframe(
                                timeMs = kf.optLong("t", 0L).coerceAtLeast(0L),
                                lat = kf.optDouble("lat", 0.0).coerceIn(-85.0, 85.0),
                                lon = kf.optDouble("lon", 0.0).coerceIn(-180.0, 180.0),
                                zoom = kf.optDouble("z", 6.0).toFloat().coerceIn(1.2f, 17.5f),
                                bearing = kf.optDouble("b", 0.0).toFloat(),
                                tiltDegrees = kf.optDouble("tilt", 24.0).toFloat().coerceIn(0f, 55f)
                            )
                        }
                    },
                    photoPinPopOrder = runCatching {
                        PhotoPinPopOrder.valueOf(s.optString("photoPinPopOrder", PhotoPinPopOrder.STAGGERED.name))
                    }.getOrDefault(PhotoPinPopOrder.STAGGERED),
                    photoPins = (s.optJSONArray("photoPins") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx ->
                            val pp = arr.optJSONObject(idx) ?: return@mapNotNull null
                            val imgPath = pp.optString("imagePath", "").ifBlank { return@mapNotNull null }
                            MapPhotoPin(
                                id = pp.optString("id", java.util.UUID.randomUUID().toString()),
                                imagePath = imgPath,
                                caption = pp.optString("caption", ""),
                                lat = pp.optDouble("lat", 0.0).coerceIn(-85.0, 85.0),
                                lon = pp.optDouble("lon", 0.0).coerceIn(-180.0, 180.0),
                                offsetX = pp.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.85f, 0.85f),
                                offsetY = pp.optDouble("offsetY", -0.10).toFloat().coerceIn(-0.85f, 0.85f),
                                sizeScale = pp.optDouble("sizeScale", 1.0).toFloat().coerceIn(0.55f, 2.0f),
                                borderColorHex = pp.optInt("borderColorHex", 0xFF00E5FF.toInt()),
                                showLeaderLine = pp.optBoolean("showLeaderLine", true),
                                customAppearFraction = if (pp.has("customAppearFraction")) {
                                    pp.optDouble("customAppearFraction", 0.0).toFloat().coerceIn(0f, 0.88f)
                                } else null
                            )
                        }
                    },
                    customZones = (s.optJSONArray("customZones") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx ->
                            val zo = arr.optJSONObject(idx) ?: return@mapNotNull null
                            val ptArr = zo.optJSONArray("points") ?: JSONArray()
                            val pts = (0 until ptArr.length()).mapNotNull { k ->
                                val p = ptArr.optJSONObject(k) ?: return@mapNotNull null
                                RouteWaypoint(
                                    name = p.optString("name", ""),
                                    lat = p.optDouble("lat", 0.0).coerceIn(-85.0, 85.0),
                                    lon = p.optDouble("lon", 0.0).coerceIn(-180.0, 180.0)
                                )
                            }
                            if (pts.isEmpty()) return@mapNotNull null
                            CustomPolygonZone(
                                id = zo.optString("id", java.util.UUID.randomUUID().toString()),
                                name = zo.optString("name", "Zone ${idx + 1}"),
                                points = pts,
                                fillColorHex = zo.optInt("fillColorHex", 0xFF38BDF8.toInt()),
                                strokeColorHex = zo.optInt("strokeColorHex", 0xFF00E5FF.toInt()),
                                fillAlpha = zo.optDouble("fillAlpha", 0.28).toFloat().coerceIn(0.05f, 0.75f),
                                showLabel = zo.optBoolean("showLabel", true),
                                labelOffsetX = zo.optDouble("labelOffsetX", 0.0).toFloat().coerceIn(-0.85f, 0.85f),
                                labelOffsetY = zo.optDouble("labelOffsetY", 0.0).toFloat().coerceIn(-0.85f, 0.85f)
                            )
                        }
                    },
                    iconMarkers = (s.optJSONArray("iconMarkers") ?: JSONArray()).let { arr ->
                        (0 until arr.length()).mapNotNull { idx ->
                            val mo = arr.optJSONObject(idx) ?: return@mapNotNull null
                            val iconType = runCatching {
                                DocumentaryIconType.valueOf(mo.optString("iconType", DocumentaryIconType.WARNING.name))
                            }.getOrDefault(DocumentaryIconType.WARNING)
                            MapIconMarker(
                                id = mo.optString("id", java.util.UUID.randomUUID().toString()),
                                iconType = iconType,
                                label = mo.optString("label", ""),
                                lat = mo.optDouble("lat", 0.0).coerceIn(-85.0, 85.0),
                                lon = mo.optDouble("lon", 0.0).coerceIn(-180.0, 180.0),
                                offsetX = mo.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.85f, 0.85f),
                                offsetY = mo.optDouble("offsetY", -0.06).toFloat().coerceIn(-0.85f, 0.85f),
                                sizeScale = mo.optDouble("sizeScale", 1.0).toFloat().coerceIn(0.55f, 2.2f),
                                colorHex = mo.optInt("colorHex", iconType.defaultColorHex),
                                showPulseRing = mo.optBoolean("showPulseRing", true)
                            )
                        }
                    },
                    cutawayCard = s.optJSONObject("cutawayCard")?.let { co ->
                        val imgPath = co.optString("imagePath", "").ifBlank { return@let null }
                        CutawayImageCard(
                            id = co.optString("id", java.util.UUID.randomUUID().toString()),
                            imagePath = imgPath,
                            title = co.optString("title", ""),
                            bodyText = co.optString("bodyText", ""),
                            startFraction = co.optDouble("startFraction", 0.15).toFloat().coerceIn(0f, 0.85f),
                            endFraction = co.optDouble("endFraction", 0.85).toFloat().coerceIn(0.15f, 1.0f),
                            layoutStyle = runCatching {
                                CutawayLayoutStyle.valueOf(co.optString("layoutStyle", CutawayLayoutStyle.CENTER_CARD.name))
                            }.getOrDefault(CutawayLayoutStyle.CENTER_CARD)
                        )
                    }
                )
            )
        }

        val audioObj = obj.optJSONObject("audioTrack")
        val audioTrack = if (audioObj != null && File(audioObj.optString("localFilePath")).exists()) {
            val binsArr = audioObj.optJSONArray("waveformBins") ?: JSONArray()
            val beatsArr = audioObj.optJSONArray("beatTimestampsMs") ?: JSONArray()
            AudioTrackInfo(
                id = audioObj.getString("id"),
                displayName = audioObj.getString("displayName"),
                localFilePath = audioObj.getString("localFilePath"),
                sourceUriString = audioObj.optString("sourceUriString").ifBlank { null },
                durationMs = audioObj.getLong("durationMs"),
                bpm = audioObj.optInt("bpm", 110),
                waveformBins = (0 until binsArr.length()).map { binsArr.getDouble(it).toFloat() },
                beatTimestampsMs = (0 until beatsArr.length()).map { beatsArr.getLong(it) },
                isBuiltIn = audioObj.optBoolean("isBuiltIn", false)
            )
        } else null

        val gpsArr = obj.optJSONArray("gpsTrack") ?: JSONArray()
        val gpsList = (0 until gpsArr.length()).map { i ->
            val g = gpsArr.getJSONObject(i)
            GpsPoint(
                lat = g.getDouble("lat"),
                lon = g.getDouble("lon"),
                speedKmh = g.optDouble("speedKmh", 0.0).toFloat(),
                bearing = g.optDouble("bearing", 0.0).toFloat(),
                timestampMs = g.optLong("timestampMs", 0L)
            )
        }

        return VideoProject(
            id = obj.getString("id"),
            title = obj.optString("title", "GeoMotion Video"),
            mapStyle = runCatching { MapStyle.valueOf(obj.optString("mapStyle")) }
                .getOrDefault(MapStyle.SATELLITE_HYBRID),
            aspectRatio = runCatching { AspectRatioPreset.valueOf(obj.optString("aspectRatio")) }
                .getOrDefault(AspectRatioPreset.LANDSCAPE_16_9),
            routeStyle = runCatching { RouteStyle.valueOf(obj.optString("routeStyle")) }
                .getOrDefault(RouteStyle.GREAT_CIRCLE_ARC),
            showGrid = obj.optBoolean("showGrid", false),
            showCompass = obj.optBoolean("showCompass", true),
            showCoordinatesHud = obj.optBoolean("showCoordinatesHud", true),
            showBeatPulse = obj.optBoolean("showBeatPulse", true),
            beatSyncEnabled = obj.optBoolean("beatSyncEnabled", true),
            useRealMapTiles = obj.optBoolean("useRealMapTiles", true),
            sfxEnabled = obj.optBoolean("sfxEnabled", true),
            sfxVolume = obj.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1.5f),
            musicVolume = obj.optDouble("musicVolume", 0.70).toFloat().coerceIn(0f, 1.5f),
            autoDuckMusic = obj.optBoolean("autoDuckMusic", true),
            ambientSoundMood = runCatching {
                AmbientSoundMood.valueOf(obj.optString("ambientSoundMood", AmbientSoundMood.NONE.name))
            }.getOrDefault(AmbientSoundMood.NONE),
            showSubtitles = obj.optBoolean("showSubtitles", true),
            subtitleCues = (obj.optJSONArray("subtitleCues") ?: JSONArray()).let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val so = arr.optJSONObject(i) ?: return@mapNotNull null
                    val txt = so.optString("text", "").ifBlank { return@mapNotNull null }
                    SubtitleCue(
                        id = so.optString("id", java.util.UUID.randomUUID().toString()),
                        startMs = so.optLong("startMs", 0L).coerceAtLeast(0L),
                        endMs = so.optLong("endMs", 1_000L).coerceAtLeast(100L),
                        text = txt
                    )
                }
            },
            scenes = scenes,
            audioTrack = audioTrack,
            gpsTrack = gpsList,
            lastModifiedMs = obj.optLong("lastModifiedMs", System.currentTimeMillis())
        )
    }
}
