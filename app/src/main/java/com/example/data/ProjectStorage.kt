package com.example.data

import android.content.Context
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.GpsPoint
import com.example.model.MapKeyframe
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Pure local JSON storage in app's internal filesDir for offline project drafts.
 */
class ProjectStorage(private val context: Context) {

    private val storageFile = File(context.filesDir, "geomotion_projects.json")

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
        if (existingIdx >= 0) {
            current[existingIdx] = project
        } else {
            current.add(0, project)
        }
        writeAll(current.take(25))
    }

    fun deleteProject(projectId: String) {
        val updated = loadProjects().filterNot { it.id == projectId }
        writeAll(updated)
    }

    private fun writeAll(projects: List<VideoProject>) {
        val arr = JSONArray()
        projects.forEach { arr.put(serializeProject(it)) }
        storageFile.writeText(arr.toString())
    }

    private fun serializeProject(p: VideoProject): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("title", p.title)
        put("totalDurationMs", p.totalDurationMs)
        put("mapStyle", p.mapStyle.name)
        put("aspectRatio", p.aspectRatio.name)
        put("routeStyle", p.routeStyle.name)
        put("showGrid", p.showGrid)
        put("showCompass", p.showCompass)
        put("showCoordinatesHud", p.showCoordinatesHud)
        put("showBeatPulse", p.showBeatPulse)
        put("beatSyncEnabled", p.beatSyncEnabled)
        put("lastModifiedMs", p.lastModifiedMs)

        val kfArr = JSONArray()
        p.keyframes.forEach { kf ->
            kfArr.put(JSONObject().apply {
                put("id", kf.id)
                put("placeName", kf.placeName)
                put("subtitle", kf.subtitle)
                put("lat", kf.lat)
                put("lon", kf.lon)
                put("zoom", kf.zoom.toDouble())
                put("bearing", kf.bearing.toDouble())
                put("timeMs", kf.timeMs)
                put("holdMs", kf.holdMs)
                put("transition", kf.transition.name)
                put("markerStyle", kf.markerStyle.name)
                put("accentColorHex", kf.accentColorHex)
            })
        }
        put("keyframes", kfArr)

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
        val kfs = mutableListOf<MapKeyframe>()
        val kfArr = obj.optJSONArray("keyframes") ?: JSONArray()
        for (i in 0 until kfArr.length()) {
            val k = kfArr.getJSONObject(i)
            kfs.add(
                MapKeyframe(
                    id = k.getString("id"),
                    placeName = k.getString("placeName"),
                    subtitle = k.optString("subtitle", ""),
                    lat = k.getDouble("lat"),
                    lon = k.getDouble("lon"),
                    zoom = k.optDouble("zoom", 10.0).toFloat(),
                    bearing = k.optDouble("bearing", 0.0).toFloat(),
                    timeMs = k.optLong("timeMs", 0L),
                    holdMs = k.optLong("holdMs", 1000L),
                    transition = runCatching { TransitionStyle.valueOf(k.getString("transition")) }
                        .getOrDefault(TransitionStyle.CINEMATIC_ARC),
                    markerStyle = runCatching { MarkerStyle.valueOf(k.getString("markerStyle")) }
                        .getOrDefault(MarkerStyle.PULSE_PIN),
                    accentColorHex = k.optInt("accentColorHex", 0xFF00E5FF.toInt())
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
            totalDurationMs = obj.optLong("totalDurationMs", 16_000L),
            mapStyle = runCatching { MapStyle.valueOf(obj.optString("mapStyle")) }
                .getOrDefault(MapStyle.TACTICAL_DARK),
            aspectRatio = runCatching { AspectRatioPreset.valueOf(obj.optString("aspectRatio")) }
                .getOrDefault(AspectRatioPreset.LANDSCAPE_16_9),
            routeStyle = runCatching { RouteStyle.valueOf(obj.optString("routeStyle")) }
                .getOrDefault(RouteStyle.GREAT_CIRCLE_ARC),
            showGrid = obj.optBoolean("showGrid", true),
            showCompass = obj.optBoolean("showCompass", true),
            showCoordinatesHud = obj.optBoolean("showCoordinatesHud", true),
            showBeatPulse = obj.optBoolean("showBeatPulse", true),
            beatSyncEnabled = obj.optBoolean("beatSyncEnabled", true),
            keyframes = kfs,
            audioTrack = audioTrack,
            gpsTrack = gpsList,
            lastModifiedMs = obj.optLong("lastModifiedMs", System.currentTimeMillis())
        )
    }
}
