package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlaceEntry
import com.example.data.ProjectStorage
import com.example.data.WorldPlaces
import com.example.engine.AudioSyncEngine
import com.example.engine.InAppDecisionEngine
import com.example.engine.LocationTracker
import com.example.engine.MapCanvasRenderer
import com.example.engine.Mp4VideoExporter
import com.example.model.AspectRatioPreset
import com.example.model.DecisionReport
import com.example.model.ExportUiState
import com.example.model.MapKeyframe
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

enum class StudioTab(val label: String, val subLabel: String) {
    AI_BRAIN("AI Brain", "সহজ অটো"),
    AUDIO_SYNC("Audio Sync", "অডিও ও ছন্দ"),
    TIMELINE("Timeline", "কাস্টম এডিট"),
    LIVE_GPS("Live GPS", "লাইভ ট্র্যাক")
}

class GeoMotionViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = ProjectStorage(application)
    val audioEngine = AudioSyncEngine(application)
    val locationTracker = LocationTracker(application)
    private val exporter = Mp4VideoExporter(application)
    val renderer = MapCanvasRenderer()

    private val _project = MutableStateFlow(VideoProject())
    val project: StateFlow<VideoProject> = _project.asStateFlow()

    private val _savedProjects = MutableStateFlow<List<VideoProject>>(emptyList())
    val savedProjects: StateFlow<List<VideoProject>> = _savedProjects.asStateFlow()

    private val _activeTab = MutableStateFlow(StudioTab.AI_BRAIN)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTimeMs = MutableStateFlow(0L)
    val currentTimeMs: StateFlow<Long> = _currentTimeMs.asStateFlow()

    private val _selectedKeyframeId = MutableStateFlow<String?>(null)
    val selectedKeyframeId: StateFlow<String?> = _selectedKeyframeId.asStateFlow()

    private val _manualCamera = MutableStateFlow<MapCanvasRenderer.CameraState?>(null)
    val manualCamera: StateFlow<MapCanvasRenderer.CameraState?> = _manualCamera.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _decisionReport = MutableStateFlow<DecisionReport?>(null)
    val decisionReport: StateFlow<DecisionReport?> = _decisionReport.asStateFlow()

    private val _audioBusy = MutableStateFlow(false)
    val audioBusy: StateFlow<Boolean> = _audioBusy.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private var playbackJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = storage.loadProjects()
            _savedProjects.value = saved
            if (saved.isNotEmpty()) {
                val latest = saved.first()
                _project.value = latest
                _selectedKeyframeId.value = latest.keyframes.firstOrNull()?.id
                audioEngine.prepareAudio(latest.audioTrack)
            } else {
                // Bootstrap a ready-to-preview Bangladesh Expedition with built-in beat sync
                val defaultBeat = audioEngine.loadBuiltInTrack(audioEngine.builtInPresets.first())
                val starterStops = listOf("Dhaka", "Cox's Bazar", "Saint Martin's Island").map { name ->
                    WorldPlaces.allPlaces.first { it.nameEn == name }
                }
                val keyframes = InAppDecisionEngine.buildChoreographedKeyframes(
                    stops = starterStops,
                    totalDurationMs = 15_000L,
                    transition = TransitionStyle.CINEMATIC_ARC,
                    accentHex = MapStyle.TACTICAL_DARK.accentHex,
                    audioTrack = defaultBeat
                )
                val starter = VideoProject(
                    title = "Dhaka → Cox's Bazar → Saint Martin",
                    totalDurationMs = 15_000L,
                    mapStyle = MapStyle.TACTICAL_DARK,
                    aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
                    routeStyle = RouteStyle.GREAT_CIRCLE_ARC,
                    keyframes = keyframes,
                    audioTrack = defaultBeat
                )
                _project.value = starter
                _selectedKeyframeId.value = keyframes.firstOrNull()?.id
                audioEngine.prepareAudio(defaultBeat)
                persistCurrentProject()
            }
        }

        // Mirror real-time GPS points into active project
        viewModelScope.launch {
            locationTracker.points.collect { pts ->
                if (pts.isNotEmpty()) {
                    _project.value = _project.value.copy(gpsTrack = pts)
                    val last = pts.last()
                    if (!_isPlaying.value && _activeTab.value == StudioTab.LIVE_GPS) {
                        _manualCamera.value = MapCanvasRenderer.CameraState(
                            lat = last.lat,
                            lon = last.lon,
                            zoom = 15f,
                            bearing = last.bearing,
                            activeKeyframeIndex = 0,
                            segmentProgress = 0f,
                            beatEnergy = 0f
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
    }

    fun updatePromptText(text: String) {
        _promptText.value = text
    }

    fun clearStatusToast() {
        _statusToast.value = null
    }

    fun generateFromPrompt(input: String = _promptText.value) {
        val text = input.trim()
        if (text.isEmpty()) {
            _statusToast.value = "লিখুন বা ভয়েস দিন (যেমন: ঢাকা থেকে কক্সবাজার ২০ সেকেন্ড)"
            return
        }
        _promptText.value = text
        pausePlayback()
        _manualCamera.value = null

        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = text,
            currentProject = _project.value,
            audioTrack = _project.value.audioTrack
        )
        _project.value = result.project
        _decisionReport.value = result.report
        _selectedKeyframeId.value = result.project.keyframes.firstOrNull()?.id
        _currentTimeMs.value = 0L
        audioEngine.prepareAudio(result.project.audioTrack)
        persistCurrentProject()
        startPlayback()
    }

    fun togglePlayPause() {
        if (_isPlaying.value) pausePlayback() else startPlayback()
    }

    fun startPlayback() {
        if (_project.value.keyframes.isEmpty()) return
        _manualCamera.value = null
        _isPlaying.value = true
        audioEngine.prepareAudio(_project.value.audioTrack)
        audioEngine.playFrom(_currentTimeMs.value)

        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (_isPlaying.value) {
                delay(16L)
                val now = System.currentTimeMillis()
                val delta = (now - lastTick).coerceIn(0L, 100L)
                lastTick = now
                val dur = _project.value.totalDurationMs.coerceAtLeast(1000L)
                val next = _currentTimeMs.value + delta
                if (next >= dur) {
                    _currentTimeMs.value = 0L
                    audioEngine.seekTo(0L)
                } else {
                    _currentTimeMs.value = next
                }
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        audioEngine.pause()
    }

    fun seekTo(timeMs: Long) {
        _manualCamera.value = null
        val clamped = timeMs.coerceIn(0L, _project.value.totalDurationMs)
        _currentTimeMs.value = clamped
        audioEngine.seekTo(clamped)
    }

    fun panAndZoomCamera(dxPx: Float, dyPx: Float, zoomFactor: Float, viewportWidth: Float, viewportHeight: Float) {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return
        if (_isPlaying.value) pausePlayback()

        val cur = _manualCamera.value ?: renderer.computeCameraAt(_project.value, _currentTimeMs.value)
        val newZoom = (cur.zoom + ln(zoomFactor.toDouble()).toFloat() * 3.2f).coerceIn(1.2f, 32f)
        val pixelsPerWorld = maxOf(viewportWidth, viewportHeight) * (1.25f.pow(cur.zoom - 1f))

        val dLon = (-dxPx / pixelsPerWorld) * 360.0
        val centerMy = (1.0 - ln(tan(Math.toRadians(cur.lat.coerceIn(-85.0, 85.0))) + 1.0 / cos(Math.toRadians(cur.lat.coerceIn(-85.0, 85.0)))) / PI) / 2.0
        val newMy = (centerMy - dyPx / pixelsPerWorld).coerceIn(0.02, 0.98)
        val n = PI * (1.0 - 2.0 * newMy)
        val newLat = Math.toDegrees(atan(sinh(n))).coerceIn(-82.0, 82.0)
        var newLon = cur.lon + dLon
        if (newLon > 180.0) newLon -= 360.0
        if (newLon < -180.0) newLon += 360.0

        _manualCamera.value = cur.copy(lat = newLat, lon = newLon, zoom = newZoom)
    }

    fun resetManualCamera() {
        _manualCamera.value = null
    }

    fun dropPinAtCurrentManualCamera(label: String? = null) {
        val cam = _manualCamera.value ?: renderer.computeCameraAt(_project.value, _currentTimeMs.value)
        val name = label?.takeIf { it.isNotBlank() } ?: "Custom Pin (${_project.value.keyframes.size + 1})"
        addCoordinateKeyframe(name, "Custom Map Point", cam.lat, cam.lon, cam.zoom)
        _manualCamera.value = null
    }

    fun addPlaceKeyframe(place: PlaceEntry) {
        addCoordinateKeyframe(
            name = place.nameEn,
            subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
            lat = place.lat,
            lon = place.lon,
            zoom = place.defaultZoom
        )
    }

    fun addCoordinateKeyframe(
        name: String,
        subtitle: String,
        lat: Double,
        lon: Double,
        zoom: Float = 12.5f
    ) {
        val current = _project.value
        val existing = current.keyframes
        val newId = UUID.randomUUID().toString()
        val newList = if (existing.isEmpty()) {
            listOf(
                MapKeyframe(
                    id = newId,
                    placeName = name,
                    subtitle = subtitle,
                    lat = lat,
                    lon = lon,
                    zoom = zoom,
                    timeMs = 0L,
                    accentColorHex = current.mapStyle.accentHex
                )
            )
        } else {
            val appended = existing + MapKeyframe(
                id = newId,
                placeName = name,
                subtitle = subtitle,
                lat = lat,
                lon = lon,
                zoom = zoom,
                timeMs = current.totalDurationMs,
                accentColorHex = current.mapStyle.accentHex
            )
            redistributeTimes(appended, current.totalDurationMs)
        }

        val synced = maybeSnapToBeats(newList, current)
        _project.value = current.copy(keyframes = synced, lastModifiedMs = System.currentTimeMillis())
        _selectedKeyframeId.value = newId
        persistCurrentProject()
    }

    fun selectKeyframe(id: String) {
        _selectedKeyframeId.value = id
        val kf = _project.value.keyframes.firstOrNull { it.id == id } ?: return
        seekTo(kf.timeMs)
    }

    fun updateKeyframe(updated: MapKeyframe) {
        val current = _project.value
        val updatedList = current.keyframes
            .map { if (it.id == updated.id) updated else it }
            .sortedBy { it.timeMs }
        _project.value = current.copy(keyframes = updatedList, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun deleteKeyframe(id: String) {
        val current = _project.value
        val remaining = current.keyframes.filterNot { it.id == id }
        val redistributed = redistributeTimes(remaining, current.totalDurationMs)
        _project.value = current.copy(keyframes = redistributed, lastModifiedMs = System.currentTimeMillis())
        if (_selectedKeyframeId.value == id) {
            _selectedKeyframeId.value = redistributed.firstOrNull()?.id
        }
        persistCurrentProject()
    }

    fun moveKeyframe(index: Int, delta: Int) {
        val list = _project.value.keyframes.toMutableList()
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        val redistributed = redistributeTimes(list, _project.value.totalDurationMs)
        val synced = maybeSnapToBeats(redistributed, _project.value)
        _project.value = _project.value.copy(keyframes = synced, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun setDurationSeconds(seconds: Int) {
        val clampedMs = (seconds.coerceIn(5, 120)) * 1000L
        val current = _project.value
        val scaled = redistributeTimes(current.keyframes, clampedMs)
        val updated = current.copy(
            totalDurationMs = clampedMs,
            keyframes = if (current.beatSyncEnabled && current.audioTrack != null) {
                InAppDecisionEngine.snapKeyframesToBeats(scaled, current.audioTrack.beatTimestampsMs, clampedMs)
            } else scaled,
            lastModifiedMs = System.currentTimeMillis()
        )
        _project.value = updated
        if (_currentTimeMs.value > clampedMs) _currentTimeMs.value = 0L
        persistCurrentProject()
    }

    fun setMapStyle(style: MapStyle) {
        val updatedKfs = _project.value.keyframes.map { it.copy(accentColorHex = style.accentHex) }
        _project.value = _project.value.copy(
            mapStyle = style,
            keyframes = updatedKfs,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        _project.value = _project.value.copy(aspectRatio = preset, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun setRouteStyle(routeStyle: RouteStyle) {
        _project.value = _project.value.copy(routeStyle = routeStyle, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun toggleGrid() {
        _project.value = _project.value.copy(showGrid = !_project.value.showGrid)
        persistCurrentProject()
    }

    fun toggleCompass() {
        _project.value = _project.value.copy(showCompass = !_project.value.showCompass)
        persistCurrentProject()
    }

    fun toggleHud() {
        _project.value = _project.value.copy(showCoordinatesHud = !_project.value.showCoordinatesHud)
        persistCurrentProject()
    }

    fun toggleBeatPulse() {
        _project.value = _project.value.copy(showBeatPulse = !_project.value.showBeatPulse)
        persistCurrentProject()
    }

    fun toggleBeatSync() {
        val next = !_project.value.beatSyncEnabled
        val current = _project.value.copy(beatSyncEnabled = next)
        val updatedKfs = if (next && current.audioTrack != null) {
            InAppDecisionEngine.snapKeyframesToBeats(
                current.keyframes,
                current.audioTrack.beatTimestampsMs,
                current.totalDurationMs
            )
        } else {
            redistributeTimes(current.keyframes, current.totalDurationMs)
        }
        _project.value = current.copy(keyframes = updatedKfs, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun snapAllKeyframesToBeatsNow() {
        val track = _project.value.audioTrack
        if (track == null) {
            _statusToast.value = "আগে একটি অডিও সিলেক্ট বা আপলোড করুন"
            return
        }
        val evenlySpaced = redistributeTimes(_project.value.keyframes, _project.value.totalDurationMs)
        val snapped = InAppDecisionEngine.snapKeyframesToBeats(
            evenlySpaced,
            track.beatTimestampsMs,
            _project.value.totalDurationMs
        )
        _project.value = _project.value.copy(
            beatSyncEnabled = true,
            keyframes = snapped,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
        _statusToast.value = "Keyframes synced to ${track.bpm} BPM beats!"
    }

    fun matchDurationToAudio() {
        val track = _project.value.audioTrack ?: return
        setDurationSeconds((track.durationMs / 1000L).toInt().coerceIn(5, 120))
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            _audioBusy.value = true
            try {
                pausePlayback()
                val track = audioEngine.importAudioFromUri(uri)
                val targetDur = track.durationMs.coerceIn(8_000L, 90_000L)
                val kfs = redistributeTimes(_project.value.keyframes, targetDur)
                val synced = if (_project.value.beatSyncEnabled) {
                    InAppDecisionEngine.snapKeyframesToBeats(kfs, track.beatTimestampsMs, targetDur)
                } else kfs

                _project.value = _project.value.copy(
                    audioTrack = track,
                    totalDurationMs = targetDur,
                    keyframes = synced,
                    lastModifiedMs = System.currentTimeMillis()
                )
                audioEngine.prepareAudio(track)
                _currentTimeMs.value = 0L
                persistCurrentProject()
                _statusToast.value = "Audio synced: ${track.bpm} BPM • ${track.beatTimestampsMs.size} beats detected"
            } catch (e: Exception) {
                _statusToast.value = "Audio import failed: ${e.localizedMessage ?: "Unsupported format"}"
            } finally {
                _audioBusy.value = false
            }
        }
    }

    fun selectBuiltInAudio(preset: AudioSyncEngine.BuiltInPreset) {
        viewModelScope.launch {
            _audioBusy.value = true
            try {
                pausePlayback()
                val track = audioEngine.loadBuiltInTrack(preset)
                val kfs = if (_project.value.beatSyncEnabled) {
                    InAppDecisionEngine.snapKeyframesToBeats(
                        redistributeTimes(_project.value.keyframes, _project.value.totalDurationMs),
                        track.beatTimestampsMs,
                        _project.value.totalDurationMs
                    )
                } else _project.value.keyframes

                _project.value = _project.value.copy(
                    audioTrack = track,
                    keyframes = kfs,
                    lastModifiedMs = System.currentTimeMillis()
                )
                audioEngine.prepareAudio(track)
                persistCurrentProject()
                _statusToast.value = "Loaded ${preset.title}"
            } finally {
                _audioBusy.value = false
            }
        }
    }

    fun removeAudio() {
        pausePlayback()
        audioEngine.stopAndRelease()
        _project.value = _project.value.copy(audioTrack = null, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun convertGpsTrackToVideo() {
        val current = _project.value
        val kfs = locationTracker.convertTrackToKeyframes(
            totalDurationMs = current.totalDurationMs,
            accentHex = current.mapStyle.accentHex
        )
        if (kfs.isEmpty()) {
            _statusToast.value = "No GPS points recorded yet. Start tracking outdoors first!"
            return
        }
        val synced = maybeSnapToBeats(kfs, current)
        _project.value = current.copy(
            title = "Live GPS Expedition",
            routeStyle = RouteStyle.GLOWING_TRAIL,
            keyframes = synced,
            lastModifiedMs = System.currentTimeMillis()
        )
        _manualCamera.value = null
        _currentTimeMs.value = 0L
        _selectedKeyframeId.value = synced.firstOrNull()?.id
        persistCurrentProject()
        startPlayback()
    }

    fun exportMp4() {
        if (_exportState.value is ExportUiState.Exporting) return
        pausePlayback()
        _manualCamera.value = null
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0.02f, "Preparing GeoMotion renderer...")
            try {
                val out = exporter.exportProjectToMp4(_project.value) { progress, stage ->
                    _exportState.value = ExportUiState.Exporting(progress, stage)
                }
                _exportState.value = ExportUiState.Success(
                    filePath = out.cacheFilePath,
                    mediaUriString = out.shareUri.toString(),
                    fileSizeMb = out.fileSizeMb,
                    durationMs = out.durationMs
                )
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(e.localizedMessage ?: "Video export failed.")
            }
        }
    }

    fun dismissExportDialog() {
        _exportState.value = ExportUiState.Idle
    }

    fun loadProject(project: VideoProject) {
        pausePlayback()
        _manualCamera.value = null
        _project.value = project
        _selectedKeyframeId.value = project.keyframes.firstOrNull()?.id
        _currentTimeMs.value = 0L
        audioEngine.prepareAudio(project.audioTrack)
    }

    fun deleteSavedProject(id: String) {
        storage.deleteProject(id)
        _savedProjects.value = storage.loadProjects()
    }

    fun createQuickTemplate(title: String, placeNames: List<String>, style: MapStyle, durationSec: Int) {
        pausePlayback()
        _manualCamera.value = null
        val stops = placeNames.mapNotNull { name ->
            WorldPlaces.allPlaces.firstOrNull { it.nameEn == name }
        }
        val durMs = durationSec * 1000L
        val kfs = InAppDecisionEngine.buildChoreographedKeyframes(
            stops = stops,
            totalDurationMs = durMs,
            transition = TransitionStyle.CINEMATIC_ARC,
            accentHex = style.accentHex,
            audioTrack = _project.value.audioTrack
        )
        val fresh = VideoProject(
            title = title,
            totalDurationMs = durMs,
            mapStyle = style,
            aspectRatio = _project.value.aspectRatio,
            routeStyle = RouteStyle.GREAT_CIRCLE_ARC,
            keyframes = kfs,
            audioTrack = _project.value.audioTrack
        )
        _project.value = fresh
        _selectedKeyframeId.value = kfs.firstOrNull()?.id
        _currentTimeMs.value = 0L
        persistCurrentProject()
        startPlayback()
    }

    private fun redistributeTimes(keyframes: List<MapKeyframe>, totalDurationMs: Long): List<MapKeyframe> {
        if (keyframes.isEmpty()) return emptyList()
        if (keyframes.size == 1) return listOf(keyframes.first().copy(timeMs = 0L))
        val span = (totalDurationMs * 0.85).toLong().coerceAtLeast(1000L)
        return keyframes.mapIndexed { idx, kf ->
            val t = ((idx.toDouble() / (keyframes.size - 1)) * span).toLong()
            kf.copy(timeMs = t)
        }
    }

    private fun maybeSnapToBeats(keyframes: List<MapKeyframe>, project: VideoProject): List<MapKeyframe> {
        val track = project.audioTrack
        return if (project.beatSyncEnabled && track != null && track.beatTimestampsMs.isNotEmpty()) {
            InAppDecisionEngine.snapKeyframesToBeats(keyframes, track.beatTimestampsMs, project.totalDurationMs)
        } else {
            keyframes
        }
    }

    private fun persistCurrentProject() {
        storage.saveProject(_project.value)
        _savedProjects.value = storage.loadProjects()
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stopAndRelease()
        locationTracker.stopTracking()
    }
}
