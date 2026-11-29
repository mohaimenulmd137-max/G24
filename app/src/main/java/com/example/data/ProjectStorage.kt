package com.example.data

import android.content.Context
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.GpsPoint
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TransitionStyle
import com.example.model.VideoProject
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
                put("durationMs", s.durationMs)
                put("transitionMs", s.transitionMs)
                put("transition", s.transition.name)
                put("markerStyle", s.markerStyle.name)
                put("mapStyleOverride", s.mapStyleOverride?.name ?: "")
                put("highlightCountry", s.highlightCountry ?: "")
                put("accentColorHex", s.accentColorHex)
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
                    durationMs = s.optLong("durationMs", 4_000L),
                    transitionMs = s.optLong("transitionMs", 1_500L),
                    transition = runCatching { TransitionStyle.valueOf(s.getString("transition")) }
                        .getOrDefault(TransitionStyle.CINEMATIC_ARC),
                    markerStyle = runCatching { MarkerStyle.valueOf(s.getString("markerStyle")) }
                        .getOrDefault(MarkerStyle.PULSE_PIN),
                    mapStyleOverride = overrideStyle,
                    highlightCountry = s.optString("highlightCountry", "").ifBlank { null },
                    accentColorHex = s.optInt("accentColorHex", 0xFF00E5FF.toInt())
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
            scenes = scenes,
            audioTrack = audioTrack,
            gpsTrack = gpsList,
            lastModifiedMs = obj.optLong("lastModifiedMs", System.currentTimeMillis())
        )
    }
}
