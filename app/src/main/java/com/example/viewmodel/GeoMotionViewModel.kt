package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlaceEntry
import com.example.data.ProjectStorage
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.engine.AdaptivePreferenceEngine
import com.example.engine.AudioSyncEngine
import com.example.engine.InAppDecisionEngine
import com.example.engine.LocationTracker
import com.example.engine.MapCanvasRenderer
import com.example.engine.RealMapTileEngine
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.DecisionReport
import com.example.model.ExportResolution
import com.example.model.ExportUiState
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TimelineCommandAction
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import com.example.service.ExportForegroundService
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
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

enum class StudioTab(val label: String, val subLabel: String) {
    AI_BRAIN("AI Brain", "সহজ অটো"),
    AUDIO_SYNC("Audio Sync", "অডিও ও ছন্দ"),
    TIMELINE("Scenes", "সিন ও সময়"),
    LIVE_GPS("Live GPS", "লাইভ ট্র্যাক")
}

class GeoMotionViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = ProjectStorage(application)
    val adaptiveEngine = AdaptivePreferenceEngine(application)
    val adaptiveMemory: StateFlow<AdaptivePreferenceEngine.AdaptiveMemorySnapshot> = adaptiveEngine.snapshot
    val tileEngine = RealMapTileEngine(application)
    val audioEngine = AudioSyncEngine(application)
    val locationTracker = LocationTracker(application)
    val renderer = MapCanvasRenderer(tileEngine)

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

    private val _selectedSceneId = MutableStateFlow<String?>(null)
    val selectedSceneId: StateFlow<String?> = _selectedSceneId.asStateFlow()

    private val _manualCamera = MutableStateFlow<MapCanvasRenderer.CameraState?>(null)
    val manualCamera: StateFlow<MapCanvasRenderer.CameraState?> = _manualCamera.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _decisionReport = MutableStateFlow<DecisionReport?>(null)
    val decisionReport: StateFlow<DecisionReport?> = _decisionReport.asStateFlow()

    private val _audioBusy = MutableStateFlow(false)
    val audioBusy: StateFlow<Boolean> = _audioBusy.asStateFlow()

    val exportState: StateFlow<ExportUiState> = ExportForegroundService.exportState

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _stepByStepMode = MutableStateFlow(false)
    val stepByStepMode: StateFlow<Boolean> = _stepByStepMode.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private var playbackJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = storage.loadProjects()
            _savedProjects.value = saved
            if (saved.isNotEmpty() && saved.first().scenes.isNotEmpty()) {
                val latest = saved.first()
                _project.value = latest
                _selectedSceneId.value = latest.scenes.firstOrNull()?.id
                audioEngine.prepareAudio(latest.audioTrack)
            } else {
                val defaultBeat = audioEngine.loadBuiltInTrack(audioEngine.builtInPresets.first())
                val bd = WorldPlaces.allPlaces.first { it.nameEn == "Bangladesh" }
                val dhaka = WorldPlaces.allPlaces.first { it.nameEn == "Dhaka" }
                val coxs = WorldPlaces.allPlaces.first { it.nameEn == "Cox's Bazar" }

                val starterScenes = listOf(
                    AnimationScene(
                        sceneType = SceneType.COUNTRY_HIGHLIGHT,
                        placeName = bd.nameEn,
                        subtitle = "${bd.nameBn} • Country Overview",
                        lat = bd.lat,
                        lon = bd.lon,
                        zoom = 6.8f,
                        durationMs = 5_000L,
                        transitionMs = 1_400L,
                        highlightCountry = "Bangladesh",
                        accentColorHex = MapStyle.SATELLITE_HYBRID.accentHex
                    ),
                    AnimationScene(
                        sceneType = SceneType.FLY_TO_PLACE,
                        placeName = dhaka.nameEn,
                        subtitle = "${dhaka.nameBn} • Capital City",
                        lat = dhaka.lat,
                        lon = dhaka.lon,
                        zoom = 11.5f,
                        durationMs = 4_500L,
                        transitionMs = 1_500L,
                        accentColorHex = MapStyle.SATELLITE_HYBRID.accentHex
                    ),
                    AnimationScene(
                        sceneType = SceneType.ROUTE_JOURNEY,
                        placeName = coxs.nameEn,
                        subtitle = "${coxs.nameBn} • World's Longest Beach",
                        lat = coxs.lat,
                        lon = coxs.lon,
                        zoom = 12f,
                        durationMs = 5_000L,
                        transitionMs = 1_800L,
                        accentColorHex = MapStyle.SATELLITE_HYBRID.accentHex
                    )
                )

                val starter = VideoProject(
                    title = "Bangladesh → Dhaka → Cox's Bazar",
                    mapStyle = MapStyle.SATELLITE_HYBRID,
                    aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
                    routeStyle = RouteStyle.GREAT_CIRCLE_ARC,
                    useRealMapTiles = true,
                    scenes = starterScenes,
                    audioTrack = defaultBeat
                )
                _project.value = starter
                _selectedSceneId.value = starterScenes.first().id
                audioEngine.prepareAudio(defaultBeat)
                persistCurrentProject()
            }
        }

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
                            activeSceneIndex = 0,
                            sceneProgress = 0f,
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

    fun toggleStepByStepMode() {
        _stepByStepMode.value = !_stepByStepMode.value
    }

    private fun pushUndoSnapshot(snapshot: VideoProject) {
        if (undoStack.size >= 20) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
    }

    fun undoLastCommand() {
        pausePlayback()
        _manualCamera.value = null
        if (undoStack.isNotEmpty()) {
            val restored = undoStack.removeLast()
            _project.value = restored
            _selectedSceneId.value = restored.scenes.firstOrNull()?.id
            _currentTimeMs.value = 0L
            audioEngine.prepareAudio(restored.audioTrack)
            persistCurrentProject()
            _statusToast.value = "আগের ধাপে ফিরে যাওয়া হয়েছে (Undo)"
        } else if (_project.value.scenes.size > 1) {
            val popped = _project.value.scenes.dropLast(1)
            _project.value = _project.value.copy(scenes = popped, lastModifiedMs = System.currentTimeMillis())
            _selectedSceneId.value = popped.lastOrNull()?.id
            _currentTimeMs.value = 0L
            persistCurrentProject()
            _statusToast.value = "সর্বশেষ দৃশ্য বাতিল করা হয়েছে"
        } else {
            _statusToast.value = "বাতিল করার মতো কোনো আগের ধাপ নেই"
        }
    }

    fun clearAllScenes() {
        pausePlayback()
        _manualCamera.value = null
        if (_project.value.scenes.isNotEmpty()) {
            pushUndoSnapshot(_project.value)
        }
        _project.value = _project.value.copy(
            title = "New GeoMotion Video",
            scenes = emptyList(),
            lastModifiedMs = System.currentTimeMillis()
        )
        _selectedSceneId.value = null
        _currentTimeMs.value = 0L
        persistCurrentProject()
        _statusToast.value = "ম্যাপ পরিষ্কার করা হয়েছে"
    }

    fun generateFromPrompt(input: String = _promptText.value) {
        val text = input.trim()
        if (text.isEmpty()) {
            _statusToast.value = "লিখুন বা ভয়েস দিন (যেমন: জাপান লাল কালি দিয়ে আঁকো ১০ সেকেন্ড)"
            return
        }
        _promptText.value = text
        pausePlayback()
        _manualCamera.value = null

        val previousProject = _project.value
        val prevCount = previousProject.scenes.size
        val result = InAppDecisionEngine.analyzeAndBuildProject(
            rawPrompt = text,
            currentProject = previousProject,
            audioTrack = previousProject.audioTrack,
            learnedMemory = adaptiveEngine.snapshot.value,
            appendMode = _stepByStepMode.value
        )
        _decisionReport.value = result.report

        when (result.report.commandAction) {
            TimelineCommandAction.UNDO_LAST -> {
                undoLastCommand()
                return
            }
            TimelineCommandAction.CLEAR_ALL -> {
                if (previousProject.scenes.isNotEmpty()) {
                    pushUndoSnapshot(previousProject)
                }
                _project.value = result.project
                _selectedSceneId.value = null
                _currentTimeMs.value = 0L
                persistCurrentProject()
                _statusToast.value = "ম্যাপ ও টাইমলাইন পরিষ্কার করা হয়েছে"
                return
            }
            TimelineCommandAction.BUILD_OR_UPDATE -> {
                if (previousProject.scenes.isNotEmpty()) {
                    pushUndoSnapshot(previousProject)
                }
                _project.value = result.project
                val targetSceneIdx = if (result.project.scenes.size > prevCount && prevCount > 0) {
                    prevCount
                } else {
                    0
                }
                _selectedSceneId.value = result.project.scenes.getOrNull(targetSceneIdx)?.id
                _currentTimeMs.value = if (targetSceneIdx > 0 && targetSceneIdx < result.project.scenes.size) {
                    result.project.sceneStartTimeMs(targetSceneIdx)
                } else 0L
                audioEngine.prepareAudio(result.project.audioTrack)
                persistCurrentProject()
                if (result.project.scenes.isNotEmpty()) {
                    startPlayback()
                }
            }
        }
    }

    fun togglePlayPause() {
        if (_isPlaying.value) pausePlayback() else startPlayback()
    }

    fun startPlayback() {
        if (_project.value.scenes.isEmpty()) return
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
        val newZoom = (cur.zoom + ln(zoomFactor.toDouble()).toFloat() * 1.6f).coerceIn(1.2f, 17.5f)
        val pixelsPerWorld = (maxOf(viewportWidth, viewportHeight) * 0.62) * 2.0.pow((cur.zoom - 1f).toDouble())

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
        val name = label?.takeIf { it.isNotBlank() } ?: "Custom Pin (${_project.value.scenes.size + 1})"
        addCoordinateScene(name, "Custom Map Point", cam.lat, cam.lon, cam.zoom, cam.tiltDegrees)
        _manualCamera.value = null
    }

    fun currentCameraCoordinates(): Pair<Double, Double> {
        val cam = _manualCamera.value ?: renderer.computeCameraAt(_project.value, _currentTimeMs.value)
        return cam.lat to cam.lon
    }

    fun teachCustomPlace(
        nameEn: String,
        nameBn: String,
        aliasesCsv: String,
        lat: Double,
        lon: Double
    ) {
        adaptiveEngine.teachCustomPlace(
            nameEn = nameEn,
            nameBn = nameBn,
            aliasesCsv = aliasesCsv,
            lat = lat,
            lon = lon,
            defaultZoom = 12.5f
        )
        _statusToast.value = "শেখানো হয়েছে: $nameEn (${nameBn.ifBlank { nameEn }}) — এখন প্রম্পট বা সার্চে কাজ করবে!"
    }

    fun deleteLearnedPlace(nameEn: String) {
        adaptiveEngine.deleteLearnedPlace(nameEn)
    }

    fun teachCustomRule(phrase: String, intentTag: String) {
        adaptiveEngine.teachCustomRule(phrase, intentTag)
        _statusToast.value = "নতুন নিয়ম শেখানো হয়েছে: \"$phrase\""
    }

    fun deleteLearnedRule(phrase: String) {
        adaptiveEngine.deleteLearnedRule(phrase)
    }

    fun exportBrainToUri(uri: Uri) {
        runCatching {
            val json = adaptiveEngine.exportMemoryJson()
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
            _statusToast.value = "Brain Backup সেভ করা হয়েছে! যেকোনো ফোনে Import করতে পারবেন।"
        }.onFailure {
            _statusToast.value = "Brain export failed: ${it.localizedMessage}"
        }
    }

    fun importBrainFromUri(uri: Uri) {
        runCatching {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().readText()
            } ?: ""
            if (adaptiveEngine.importMemoryJson(text)) {
                _statusToast.value = "Brain Backup সফলভাবে লোড হয়েছে!"
            } else {
                _statusToast.value = "ফাইলটি সঠিক Brain JSON নয়।"
            }
        }.onFailure {
            _statusToast.value = "Brain import failed: ${it.localizedMessage}"
        }
    }

    fun clearLearnedMemory() {
        adaptiveEngine.clearAllMemory()
        _statusToast.value = "শেখানো স্থান ও নিয়ম রিসেট করা হয়েছে।"
    }

    fun addPlaceScene(place: PlaceEntry, asCountryHighlight: Boolean = false) {
        val isCountry = asCountryHighlight && WorldAtlasData.findCountryHighlight(place.nameEn) != null
        val sceneType = when {
            isCountry -> SceneType.COUNTRY_HIGHLIGHT
            _project.value.scenes.isEmpty() -> SceneType.FLY_TO_PLACE
            else -> SceneType.ROUTE_JOURNEY
        }
        addSceneInternal(
            AnimationScene(
                sceneType = sceneType,
                placeName = place.nameEn,
                subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                lat = place.lat,
                lon = place.lon,
                zoom = place.defaultZoom,
                tiltDegrees = 24f,
                durationMs = 4_000L,
                transitionMs = 1_500L,
                highlightCountry = if (isCountry) place.nameEn else null,
                accentColorHex = _project.value.mapStyle.accentHex
            )
        )
    }

    fun addCoordinateScene(
        name: String,
        subtitle: String,
        lat: Double,
        lon: Double,
        zoom: Float = 12f,
        tiltDegrees: Float = 24f
    ) {
        addSceneInternal(
            AnimationScene(
                sceneType = if (_project.value.scenes.isEmpty()) SceneType.FLY_TO_PLACE else SceneType.ROUTE_JOURNEY,
                placeName = name,
                subtitle = subtitle,
                lat = lat,
                lon = lon,
                zoom = zoom,
                tiltDegrees = tiltDegrees,
                durationMs = 4_000L,
                transitionMs = 1_500L,
                accentColorHex = _project.value.mapStyle.accentHex
            )
        )
    }

    fun addBlankPauseScene(durationSec: Int = 2) {
        val last = _project.value.scenes.lastOrNull()
        addSceneInternal(
            AnimationScene(
                sceneType = SceneType.BLANK_PAUSE,
                placeName = "Blank / Pause",
                subtitle = "Clean Black Interval",
                lat = last?.lat ?: 23.8103,
                lon = last?.lon ?: 90.4125,
                zoom = last?.zoom ?: 6f,
                durationMs = (durationSec.coerceAtLeast(1) * 1000L),
                transitionMs = 300L,
                accentColorHex = _project.value.mapStyle.accentHex
            )
        )
    }

    fun addTitleCardScene(title: String = "Chapter Title", subtitle: String = "Next Destination", durationSec: Int = 3) {
        val last = _project.value.scenes.lastOrNull()
        addSceneInternal(
            AnimationScene(
                sceneType = SceneType.TEXT_TITLE_CARD,
                placeName = title,
                subtitle = subtitle,
                lat = last?.lat ?: 23.8103,
                lon = last?.lon ?: 90.4125,
                zoom = last?.zoom ?: 6f,
                durationMs = (durationSec.coerceAtLeast(1) * 1000L),
                transitionMs = 450L,
                accentColorHex = _project.value.mapStyle.accentHex
            )
        )
    }

    private fun addSceneInternal(newScene: AnimationScene) {
        val current = _project.value
        val remainingBudget = (3_600_000L - current.scenes.sumOf { it.durationMs }).coerceAtLeast(0L)
        if (remainingBudget < 1_000L) {
            _statusToast.value = "সর্বোচ্চ ১ ঘন্টা (60:00) ভিডিও সীমা পূর্ণ হয়েছে"
            return
        }
        pushUndoSnapshot(current)
        val cappedScene = newScene.copy(durationMs = newScene.durationMs.coerceAtMost(remainingBudget))
        val selectedIdx = current.scenes.indexOfFirst { it.id == _selectedSceneId.value }
        val mutable = current.scenes.toMutableList()
        if (selectedIdx >= 0 && selectedIdx < mutable.size) {
            mutable.add(selectedIdx + 1, cappedScene)
        } else {
            mutable.add(cappedScene)
        }
        _project.value = current.copy(scenes = mutable, lastModifiedMs = System.currentTimeMillis())
        _selectedSceneId.value = cappedScene.id
        persistCurrentProject()
    }

    fun selectScene(id: String) {
        _selectedSceneId.value = id
        val idx = _project.value.scenes.indexOfFirst { it.id == id }
        if (idx >= 0) {
            seekTo(_project.value.sceneStartTimeMs(idx))
        }
    }

    fun updateScene(updated: AnimationScene) {
        val current = _project.value
        val otherSum = current.scenes.filterNot { it.id == updated.id }.sumOf { it.durationMs }
        val maxAllowed = (3_600_000L - otherSum).coerceAtLeast(1_000L)
        val safeDuration = updated.durationMs.coerceIn(1_000L, maxAllowed)
        val safeTrans = updated.transitionMs.coerceIn(250L, safeDuration)
        val clean = updated.copy(durationMs = safeDuration, transitionMs = safeTrans)

        val list = current.scenes.map { if (it.id == clean.id) clean else it }
        _project.value = current.copy(scenes = list, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun setSceneDurationMinSec(sceneId: String, minutes: Int, seconds: Int) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        val totalMs = ((minutes.coerceIn(0, 60) * 60L) + seconds.coerceIn(0, 59)) * 1_000L
        updateScene(scene.copy(durationMs = totalMs.coerceAtLeast(1_000L)))
    }

    fun duplicateScene(sceneId: String) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        addSceneInternal(scene.copy(id = UUID.randomUUID().toString()))
    }

    fun deleteScene(id: String) {
        val current = _project.value
        if (current.scenes.size <= 1) return
        pushUndoSnapshot(current)
        val remaining = current.scenes.filterNot { it.id == id }
        _project.value = current.copy(scenes = remaining, lastModifiedMs = System.currentTimeMillis())
        if (_selectedSceneId.value == id) {
            _selectedSceneId.value = remaining.firstOrNull()?.id
        }
        persistCurrentProject()
    }

    fun moveScene(index: Int, delta: Int) {
        val list = _project.value.scenes.toMutableList()
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        _project.value = _project.value.copy(scenes = list, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun scaleTotalDurationSeconds(targetSeconds: Int) {
        val targetMs = (targetSeconds.coerceIn(1, 3600)) * 1000L
        val current = _project.value
        val curTotal = current.totalDurationMs.coerceAtLeast(1000L)
        if (current.scenes.isEmpty()) return
        val ratio = targetMs.toDouble() / curTotal
        val scaled = current.scenes.map { s ->
            val d = (s.durationMs * ratio).toLong().coerceAtLeast(1_000L)
            s.copy(durationMs = d, transitionMs = minOf(s.transitionMs, d))
        }
        _project.value = current.copy(scenes = scaled, lastModifiedMs = System.currentTimeMillis())
        if (_currentTimeMs.value > _project.value.totalDurationMs) _currentTimeMs.value = 0L
        persistCurrentProject()
    }

    fun setMapStyle(style: MapStyle) {
        val updatedScenes = _project.value.scenes.map { it.copy(accentColorHex = style.accentHex) }
        _project.value = _project.value.copy(
            mapStyle = style,
            scenes = updatedScenes,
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

    fun toggleRealMapTiles() {
        _project.value = _project.value.copy(useRealMapTiles = !_project.value.useRealMapTiles)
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
        val updatedScenes = if (next && current.audioTrack != null) {
            InAppDecisionEngine.snapScenesToBeats(current.scenes, current.audioTrack.beatTimestampsMs)
        } else current.scenes
        _project.value = current.copy(scenes = updatedScenes, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun snapAllScenesToBeatsNow() {
        val track = _project.value.audioTrack
        if (track == null) {
            _statusToast.value = "আগে একটি অডিও সিলেক্ট বা আপলোড করুন"
            return
        }
        val snapped = InAppDecisionEngine.snapScenesToBeats(_project.value.scenes, track.beatTimestampsMs)
        _project.value = _project.value.copy(
            beatSyncEnabled = true,
            scenes = snapped,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
        _statusToast.value = "Scenes synced to ${track.bpm} BPM beats!"
    }

    fun matchDurationToAudio() {
        val track = _project.value.audioTrack ?: return
        scaleTotalDurationSeconds((track.durationMs / 1000L).toInt().coerceIn(2, 3600))
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            _audioBusy.value = true
            try {
                pausePlayback()
                val track = audioEngine.importAudioFromUri(uri)
                val synced = if (_project.value.beatSyncEnabled) {
                    InAppDecisionEngine.snapScenesToBeats(_project.value.scenes, track.beatTimestampsMs)
                } else _project.value.scenes

                _project.value = _project.value.copy(
                    audioTrack = track,
                    scenes = synced,
                    lastModifiedMs = System.currentTimeMillis()
                )
                audioEngine.prepareAudio(track)
                _currentTimeMs.value = 0L
                persistCurrentProject()
                _statusToast.value = "Audio synced: ${track.bpm} BPM • ${track.beatTimestampsMs.size} beats"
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
                val synced = if (_project.value.beatSyncEnabled) {
                    InAppDecisionEngine.snapScenesToBeats(_project.value.scenes, track.beatTimestampsMs)
                } else _project.value.scenes

                _project.value = _project.value.copy(
                    audioTrack = track,
                    scenes = synced,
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
        val scenes = locationTracker.convertTrackToScenes(current.mapStyle.accentHex)
        if (scenes.isEmpty()) {
            _statusToast.value = "No GPS points recorded yet. Start tracking outdoors first!"
            return
        }
        _project.value = current.copy(
            title = "Live GPS Expedition",
            routeStyle = RouteStyle.GLOWING_TRAIL,
            scenes = scenes,
            lastModifiedMs = System.currentTimeMillis()
        )
        _manualCamera.value = null
        _currentTimeMs.value = 0L
        _selectedSceneId.value = scenes.firstOrNull()?.id
        persistCurrentProject()
        startPlayback()
    }

    fun exportMp4(fps: Int = 24, resolution: ExportResolution = ExportResolution.HD_720P) {
        if (exportState.value is ExportUiState.Exporting) return
        pausePlayback()
        _manualCamera.value = null
        persistCurrentProject()
        ExportForegroundService.startExport(getApplication(), _project.value, fps, resolution)
    }

    fun cancelExport() {
        ExportForegroundService.cancelExport(getApplication())
        _statusToast.value = "Video export cancelled."
    }

    fun dismissExportDialog() {
        ExportForegroundService.dismissState()
    }

    fun loadProject(project: VideoProject) {
        pausePlayback()
        _manualCamera.value = null
        _project.value = project
        _selectedSceneId.value = project.scenes.firstOrNull()?.id
        _currentTimeMs.value = 0L
        audioEngine.prepareAudio(project.audioTrack)
    }

    fun deleteSavedProject(id: String) {
        storage.deleteProject(id)
        _savedProjects.value = storage.loadProjects()
    }

    fun createQuickTemplate(title: String, placeNames: List<String>, style: MapStyle, totalSec: Int) {
        pausePlayback()
        _manualCamera.value = null
        val stops = placeNames.mapNotNull { name -> WorldPlaces.allPlaces.firstOrNull { it.nameEn == name } }
        val perSceneMs = ((totalSec * 1000L) / stops.size.coerceAtLeast(1)).coerceAtLeast(1_000L)
        val scenes = stops.mapIndexed { idx, p ->
            val isCountry = p.category == "Country" && WorldAtlasData.findCountryHighlight(p.nameEn) != null
            AnimationScene(
                sceneType = when {
                    isCountry -> SceneType.COUNTRY_HIGHLIGHT
                    idx == 0 -> SceneType.FLY_TO_PLACE
                    else -> SceneType.ROUTE_JOURNEY
                },
                placeName = p.nameEn,
                subtitle = "${p.nameBn} • ${p.country}",
                lat = p.lat,
                lon = p.lon,
                zoom = p.defaultZoom,
                durationMs = perSceneMs,
                transitionMs = minOf(1_500L, perSceneMs / 2),
                highlightCountry = if (isCountry) p.nameEn else null,
                accentColorHex = style.accentHex
            )
        }
        val fresh = VideoProject(
            title = title,
            mapStyle = style,
            aspectRatio = _project.value.aspectRatio,
            routeStyle = RouteStyle.GREAT_CIRCLE_ARC,
            useRealMapTiles = true,
            scenes = scenes,
            audioTrack = _project.value.audioTrack
        )
        _project.value = fresh
        _selectedSceneId.value = scenes.firstOrNull()?.id
        _currentTimeMs.value = 0L
        persistCurrentProject()
        startPlayback()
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
