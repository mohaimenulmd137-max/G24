package com.example.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.ExifInterface
import android.media.MediaRecorder
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GeopoliticalBlocsCatalog
import com.example.data.PlaceEntry
import com.example.data.ProjectStorage
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.engine.AdaptivePreferenceEngine
import com.example.engine.AudioSyncEngine
import com.example.engine.GeoNetworkHelper
import com.example.engine.ImageExportRequest
import com.example.engine.ImageExportUiState
import com.example.engine.InAppDecisionEngine
import com.example.engine.LocationTracker
import com.example.engine.MapCanvasRenderer
import com.example.engine.MapImageExporter
import com.example.engine.RealMapTileEngine
import com.example.engine.SoundEffectsEngine
import com.example.engine.SubtitleAndStoryboardEngine
import com.example.model.AmbientSoundMood
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.CameraKeyframe
import com.example.model.CustomPolygonZone
import com.example.model.CutawayImageCard
import com.example.model.DecisionReport
import com.example.model.DocumentaryIconType
import com.example.model.DragOverlayTarget
import com.example.model.ExportResolution
import com.example.model.ExportUiState
import com.example.model.HighlightedCountryLayer
import com.example.model.MapIconMarker
import com.example.model.MapPhotoPin
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.PhotoPinPopOrder
import com.example.model.RouteStyle
import com.example.model.RouteWaypoint
import com.example.model.SceneType
import com.example.model.TimelineCommandAction
import com.example.model.TrailLineStyle
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import com.example.service.ExportForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

enum class StudioTab(val label: String, val subLabel: String) {
    AI_BRAIN("AI Brain", "সহজ অটো"),
    AUDIO_SYNC("Audio Sync", "অডিও ও ছন্দ"),
    TIMELINE("Scenes", "সিন ও সময়"),
    LIVE_GPS("Live GPS", "লাইভ ট্র্যাক")
}

enum class PreviewInteractionMode(val label: String, val labelBn: String) {
    CAMERA("Camera", "ক্যামেরা"),
    DRAW_ROAD_WAYPOINTS("Draw Road", "রাস্তা আঁকুন"),
    DRAW_ZONE("Draw Zone", "এলাকা আঁকুন"),
    DRAG_LABEL("Drag Text", "লেখা সরান")
}

enum class PlacePickerPurpose {
    ADD_PLACE_SCENE,
    ADD_COUNTRY_SCENE,
    SET_ORIGIN,
    SET_DESTINATION,
    ADD_WAYPOINT,
    ADD_EXTRA_COUNTRY,
    ADD_COMPARE_COUNTRY
}

class GeoMotionViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = ProjectStorage(application)
    val adaptiveEngine = AdaptivePreferenceEngine(application)
    val adaptiveMemory: StateFlow<AdaptivePreferenceEngine.AdaptiveMemorySnapshot> = adaptiveEngine.snapshot
    val tileEngine = RealMapTileEngine(application)
    val audioEngine = AudioSyncEngine(application)
    val imageExporter = MapImageExporter(application, tileEngine)
    val soundEffectsEngine = SoundEffectsEngine()
    val locationTracker = LocationTracker(application)
    val renderer = MapCanvasRenderer(tileEngine, application)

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

    private val _isRecordingVoiceover = MutableStateFlow(false)
    val isRecordingVoiceover: StateFlow<Boolean> = _isRecordingVoiceover.asStateFlow()

    private val _voiceoverElapsedSec = MutableStateFlow(0)
    val voiceoverElapsedSec: StateFlow<Int> = _voiceoverElapsedSec.asStateFlow()

    private val _imageExportState = MutableStateFlow<ImageExportUiState>(ImageExportUiState.Idle)
    val imageExportState: StateFlow<ImageExportUiState> = _imageExportState.asStateFlow()

    val exportState: StateFlow<ExportUiState> = ExportForegroundService.exportState

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _stepByStepMode = MutableStateFlow(false)
    val stepByStepMode: StateFlow<Boolean> = _stepByStepMode.asStateFlow()

    private val _previewInteractionMode = MutableStateFlow(PreviewInteractionMode.CAMERA)
    val previewInteractionMode: StateFlow<PreviewInteractionMode> = _previewInteractionMode.asStateFlow()

    private val _dragLabelTarget = MutableStateFlow<DragOverlayTarget>(DragOverlayTarget.Fixed.PLACE_LABEL)
    val dragLabelTarget: StateFlow<DragOverlayTarget> = _dragLabelTarget.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PlaceEntry>>(emptyList())
    val searchResults: StateFlow<List<PlaceEntry>> = _searchResults.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _isSnappingRoad = MutableStateFlow(false)
    val isSnappingRoad: StateFlow<Boolean> = _isSnappingRoad.asStateFlow()

    private val _isRecordingMotion = MutableStateFlow(false)
    val isRecordingMotion: StateFlow<Boolean> = _isRecordingMotion.asStateFlow()

    private val _recordingElapsedMs = MutableStateFlow(0L)
    val recordingElapsedMs: StateFlow<Long> = _recordingElapsedMs.asStateFlow()

    private val _recordedReadyClipId = MutableStateFlow<String?>(null)
    val recordedReadyClipId: StateFlow<String?> = _recordedReadyClipId.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()
    private var lastEditSnapshotMs = 0L
    private var lastEditSceneId: String? = null
    private var overlayDragSnapshotPending = false
    private var isStarterDemoProject = false
    private var playbackJob: Job? = null
    private var voiceoverRecordJob: Job? = null
    private var motionRecordJob: Job? = null
    private var motionRecordStartClockMs = 0L
    private val recordedMotionSamples = mutableListOf<CameraKeyframe>()
    @Volatile
    private var voiceoverStopSignal = false

    init {
        viewModelScope.launch(Dispatchers.IO) {
            WorldAtlasData.loadHighResBorders(application)
        }
        viewModelScope.launch {
            val saved = storage.loadProjects()
            _savedProjects.value = saved
            if (saved.isNotEmpty() && saved.first().scenes.isNotEmpty()) {
                val latest = saved.first()
                _project.value = latest
                _selectedSceneId.value = latest.scenes.firstOrNull()?.id
                audioEngine.prepareAudio(latest.audioTrack, latest.musicVolume)
                soundEffectsEngine.updateProject(latest)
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
                isStarterDemoProject = true
                audioEngine.prepareAudio(defaultBeat, starter.musicVolume)
                soundEffectsEngine.updateProject(starter)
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

    private fun syncHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun pushUndoSnapshot(snapshot: VideoProject, clearRedo: Boolean = true) {
        isStarterDemoProject = false
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= 25) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        if (clearRedo) {
            redoStack.clear()
        }
        syncHistoryFlags()
    }

    fun undoLastCommand() {
        pausePlayback()
        _manualCamera.value = null
        lastEditSnapshotMs = 0L
        lastEditSceneId = null
        if (undoStack.isNotEmpty()) {
            val current = _project.value
            if (redoStack.size >= 25) redoStack.removeFirst()
            redoStack.addLast(current)
            val restored = undoStack.removeLast()
            _project.value = restored
            val keepSel = restored.scenes.firstOrNull { it.id == _selectedSceneId.value }?.id
            _selectedSceneId.value = keepSel ?: restored.scenes.firstOrNull()?.id
            _currentTimeMs.value = _currentTimeMs.value.coerceIn(0L, restored.totalDurationMs)
            audioEngine.prepareAudio(restored.audioTrack, restored.musicVolume)
            soundEffectsEngine.updateProject(restored)
            persistCurrentProject()
            syncHistoryFlags()
            _statusToast.value = "আগের ধাপে ফিরে যাওয়া হয়েছে (Undo)"
        } else if (_project.value.scenes.size > 1) {
            val current = _project.value
            if (redoStack.size >= 25) redoStack.removeFirst()
            redoStack.addLast(current)
            val popped = current.scenes.dropLast(1)
            _project.value = current.copy(scenes = popped, lastModifiedMs = System.currentTimeMillis())
            _selectedSceneId.value = popped.lastOrNull()?.id
            _currentTimeMs.value = _currentTimeMs.value.coerceIn(0L, _project.value.totalDurationMs)
            soundEffectsEngine.updateProject(_project.value)
            persistCurrentProject()
            syncHistoryFlags()
            _statusToast.value = "সর্বশেষ দৃশ্য বাতিল করা হয়েছে (Undo)"
        } else {
            syncHistoryFlags()
            _statusToast.value = "বাতিল করার মতো কোনো আগের ধাপ নেই"
        }
    }

    fun redoLastCommand() {
        pausePlayback()
        _manualCamera.value = null
        lastEditSnapshotMs = 0L
        lastEditSceneId = null
        if (redoStack.isNotEmpty()) {
            val current = _project.value
            if (undoStack.size >= 25) undoStack.removeFirst()
            undoStack.addLast(current)
            val restored = redoStack.removeLast()
            _project.value = restored
            val keepSel = restored.scenes.firstOrNull { it.id == _selectedSceneId.value }?.id
            _selectedSceneId.value = keepSel ?: restored.scenes.firstOrNull()?.id
            _currentTimeMs.value = _currentTimeMs.value.coerceIn(0L, restored.totalDurationMs)
            audioEngine.prepareAudio(restored.audioTrack, restored.musicVolume)
            soundEffectsEngine.updateProject(restored)
            persistCurrentProject()
            syncHistoryFlags()
            _statusToast.value = "পুনরায় করা হয়েছে (Redo)"
        } else {
            syncHistoryFlags()
            _statusToast.value = "আবার করার মতো কোনো ধাপ নেই"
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
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
        _statusToast.value = "ম্যাপ পরিষ্কার করা হয়েছে"
    }

    fun resetCleanNewProject() {
        pausePlayback()
        _manualCamera.value = null
        _previewInteractionMode.value = PreviewInteractionMode.CAMERA
        ExportForegroundService.dismissState()
        val prev = _project.value
        if (prev.scenes.isNotEmpty()) {
            pushUndoSnapshot(prev)
        }
        _promptText.value = ""
        _decisionReport.value = null
        _currentTimeMs.value = 0L
        _selectedSceneId.value = null
        val fresh = VideoProject(
            title = "New GeoMotion Video",
            mapStyle = prev.mapStyle,
            aspectRatio = prev.aspectRatio,
            routeStyle = prev.routeStyle,
            useRealMapTiles = true,
            scenes = emptyList(),
            audioTrack = prev.audioTrack,
            sfxEnabled = prev.sfxEnabled,
            sfxVolume = prev.sfxVolume,
            musicVolume = prev.musicVolume
        )
        _project.value = fresh
        soundEffectsEngine.updateProject(fresh)
        audioEngine.prepareAudio(fresh.audioTrack, fresh.musicVolume)
        persistCurrentProject()
        _statusToast.value = "নতুন পরিষ্কার প্রজেক্ট তৈরি হয়েছে"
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
                audioEngine.prepareAudio(result.project.audioTrack, result.project.musicVolume)
                soundEffectsEngine.updateProject(result.project)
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
        audioEngine.prepareAudio(_project.value.audioTrack, _project.value.musicVolume)
        audioEngine.playFrom(_currentTimeMs.value)
        soundEffectsEngine.start(_project.value, _currentTimeMs.value)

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
                    soundEffectsEngine.seekTo(0L)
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
        soundEffectsEngine.pause()
    }

    fun seekTo(timeMs: Long) {
        _manualCamera.value = null
        val clamped = timeMs.coerceIn(0L, _project.value.totalDurationMs)
        _currentTimeMs.value = clamped
        audioEngine.seekTo(clamped)
        soundEffectsEngine.seekTo(clamped)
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
        if (_isRecordingMotion.value) {
            val elapsed = (SystemClock.elapsedRealtime() - motionRecordStartClockMs).coerceAtLeast(0L)
            recordedMotionSamples.add(
                CameraKeyframe(
                    timeMs = elapsed,
                    lat = newLat,
                    lon = newLon,
                    zoom = newZoom,
                    bearing = cur.bearing,
                    tiltDegrees = cur.tiltDegrees
                )
            )
            _recordingElapsedMs.value = elapsed
        }
    }

    fun toggleMotionRecording() {
        if (_isRecordingMotion.value) {
            stopMotionRecording()
        } else {
            startMotionRecording()
        }
    }

    fun startMotionRecording() {
        if (_isRecordingMotion.value) return
        pausePlayback()
        _recordedReadyClipId.value = null
        _previewInteractionMode.value = PreviewInteractionMode.CAMERA

        val startCam = _manualCamera.value ?: renderer.computeCameraAt(_project.value, _currentTimeMs.value)
        _manualCamera.value = startCam
        recordedMotionSamples.clear()
        recordedMotionSamples.add(
            CameraKeyframe(
                timeMs = 0L,
                lat = startCam.lat,
                lon = startCam.lon,
                zoom = startCam.zoom,
                bearing = startCam.bearing,
                tiltDegrees = startCam.tiltDegrees
            )
        )
        motionRecordStartClockMs = SystemClock.elapsedRealtime()
        _recordingElapsedMs.value = 0L
        _isRecordingMotion.value = true

        motionRecordJob?.cancel()
        motionRecordJob = viewModelScope.launch {
            while (_isRecordingMotion.value) {
                delay(50L)
                val elapsed = (SystemClock.elapsedRealtime() - motionRecordStartClockMs).coerceAtLeast(0L)
                val cam = _manualCamera.value ?: startCam
                val lastT = recordedMotionSamples.lastOrNull()?.timeMs ?: -1L
                if (elapsed > lastT) {
                    recordedMotionSamples.add(
                        CameraKeyframe(
                            timeMs = elapsed,
                            lat = cam.lat,
                            lon = cam.lon,
                            zoom = cam.zoom,
                            bearing = cam.bearing,
                            tiltDegrees = cam.tiltDegrees
                        )
                    )
                }
                _recordingElapsedMs.value = elapsed
                if (elapsed >= 600_000L) {
                    stopMotionRecording()
                    break
                }
            }
        }
        _statusToast.value = "লাইভ রেকর্ডিং শুরু! হাত দিয়ে ম্যাপ জুম ও ঘোরান"
    }

    fun stopMotionRecording() {
        if (!_isRecordingMotion.value) return
        _isRecordingMotion.value = false
        motionRecordJob?.cancel()
        motionRecordJob = null

        val rawElapsed = (SystemClock.elapsedRealtime() - motionRecordStartClockMs).coerceAtLeast(0L)
        val endCam = _manualCamera.value ?: renderer.computeCameraAt(_project.value, _currentTimeMs.value)
        val finalDurationMs = rawElapsed.coerceIn(2_000L, 600_000L)

        val lastT = recordedMotionSamples.lastOrNull()?.timeMs ?: 0L
        val terminalT = maxOf(lastT + 1L, finalDurationMs)
        recordedMotionSamples.add(
            CameraKeyframe(
                timeMs = terminalT,
                lat = endCam.lat,
                lon = endCam.lon,
                zoom = endCam.zoom,
                bearing = endCam.bearing,
                tiltDegrees = endCam.tiltDegrees
            )
        )

        val smoothed = MapCanvasRenderer.smoothRecordedKeyframes(recordedMotionSamples.toList())
        recordedMotionSamples.clear()
        _recordingElapsedMs.value = 0L

        val current = _project.value
        val replaceStarter = isStarterDemoProject || current.scenes.isEmpty()
        val remainingBudget = if (replaceStarter) {
            3_600_000L
        } else {
            (3_600_000L - current.scenes.sumOf { it.durationMs }).coerceAtLeast(0L)
        }
        if (remainingBudget < 1_000L) {
            _manualCamera.value = null
            _statusToast.value = "সর্বোচ্চ ১ ঘন্টা (60:00) ভিডিও সীমা পূর্ণ হয়েছে"
            return
        }

        if (!replaceStarter) {
            pushUndoSnapshot(current)
        }
        isStarterDemoProject = false

        val cappedDur = finalDurationMs.coerceAtMost(remainingBudget)
        val recordedScene = AnimationScene(
            sceneType = SceneType.FREEHAND_RECORDING,
            placeName = "লাইভ রেকর্ডিং (${formatDurationHms(cappedDur)})",
            subtitle = "Hand Camera • ${smoothed.size} keyframes",
            lat = endCam.lat,
            lon = endCam.lon,
            zoom = endCam.zoom,
            bearing = endCam.bearing,
            tiltDegrees = endCam.tiltDegrees,
            durationMs = cappedDur,
            transitionMs = minOf(1_200L, cappedDur),
            showPlaceLabel = false,
            showLocationPin = false,
            accentColorHex = current.mapStyle.accentHex,
            cameraKeyframes = smoothed
        )

        val newScenes = if (replaceStarter) listOf(recordedScene) else current.scenes + recordedScene
        val newTitle = if (replaceStarter) recordedScene.placeName else current.title
        _project.value = current.copy(
            title = newTitle,
            scenes = newScenes,
            lastModifiedMs = System.currentTimeMillis()
        )
        _manualCamera.value = null
        _selectedSceneId.value = recordedScene.id
        val startMs = if (replaceStarter) 0L else _project.value.sceneStartTimeMs(newScenes.lastIndex)
        _currentTimeMs.value = startMs
        _recordedReadyClipId.value = recordedScene.id
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
        startPlayback()
        _statusToast.value = "লাইভ রেকর্ডিং তৈরি! প্লে হচ্ছে — Export MP4 দিয়ে ডাউনলোড করুন"
    }

    fun cancelMotionRecording() {
        if (!_isRecordingMotion.value) return
        _isRecordingMotion.value = false
        motionRecordJob?.cancel()
        motionRecordJob = null
        recordedMotionSamples.clear()
        _recordingElapsedMs.value = 0L
        _manualCamera.value = null
        _statusToast.value = "লাইভ রেকর্ডিং বাতিল করা হয়েছে"
    }

    fun isolateRecordedClip(clipId: String) {
        val current = _project.value
        val target = current.scenes.firstOrNull { it.id == clipId } ?: return
        pausePlayback()
        pushUndoSnapshot(current)
        _manualCamera.value = null
        _project.value = current.copy(
            title = target.placeName,
            scenes = listOf(target),
            lastModifiedMs = System.currentTimeMillis()
        )
        _selectedSceneId.value = target.id
        _currentTimeMs.value = 0L
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
        startPlayback()
        _statusToast.value = "এখন শুধু এই লাইভ রেকর্ডিংটি Export MP4 করলে ডাউনলোড হবে"
    }

    fun dismissRecordedReadyBanner() {
        _recordedReadyClipId.value = null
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

    fun setPreviewInteractionMode(mode: PreviewInteractionMode) {
        _previewInteractionMode.value = mode
        if (mode == PreviewInteractionMode.DRAG_LABEL) {
            pausePlayback()
        }
    }

    fun setDragLabelTarget(target: DragOverlayTarget) {
        _dragLabelTarget.value = target
    }

    fun selectDragTargetAt(tapX: Float, tapY: Float) {
        val hit = renderer.hitTestOverlay(tapX, tapY)
        if (hit != null) {
            _dragLabelTarget.value = hit
        }
        overlayDragSnapshotPending = true
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        val extra = adaptiveEngine.snapshot.value.learnedPlaces
        val local = WorldPlaces.searchPlaces(query, limit = 18, extraPlaces = extra)
        _searchResults.value = local
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun searchOnlinePlaces(customQuery: String = _searchQuery.value) {
        val q = customQuery.trim()
        if (q.length < 2) {
            _statusToast.value = "কমপক্ষে ২ অক্ষর লিখে সার্চ করুন"
            return
        }
        viewModelScope.launch {
            _isSearchingOnline.value = true
            try {
                val online = GeoNetworkHelper.searchOnlinePlaces(q, limit = 10)
                val extra = adaptiveEngine.snapshot.value.learnedPlaces
                val local = WorldPlaces.searchPlaces(q, limit = 10, extraPlaces = extra)
                val merged = (local + online).distinctBy { "${it.nameEn.lowercase()}_${"%.2f".format(it.lat)}_${"%.2f".format(it.lon)}" }
                _searchResults.value = merged
                if (online.isEmpty() && local.isEmpty()) {
                    _statusToast.value = "অনলাইন/অফলাইন কোথাও পাওয়া যায়নি (ইন্টারনেট চেক করুন)"
                } else if (online.isEmpty()) {
                    _statusToast.value = "অফলাইন ডেটা থেকে দেখানো হচ্ছে (অনলাইন সংযোগ নেই)"
                }
            } finally {
                _isSearchingOnline.value = false
            }
        }
    }

    fun jumpToSearchedPlace(place: PlaceEntry) {
        pausePlayback()
        _manualCamera.value = MapCanvasRenderer.CameraState(
            lat = place.lat,
            lon = place.lon,
            zoom = place.defaultZoom.coerceIn(2f, 16f),
            bearing = 0f,
            tiltDegrees = 20f,
            activeSceneIndex = 0,
            sceneProgress = 0f,
            beatEnergy = 0f
        )
        _statusToast.value = "${place.nameEn} ম্যাপে দেখানো হচ্ছে — +Add চাপলে ভিডিওতে যুক্ত হবে"
    }

    fun onMapTapAt(tapX: Float, tapY: Float, viewportWidth: Float, viewportHeight: Float) {
        val mode = _previewInteractionMode.value
        if (mode != PreviewInteractionMode.DRAW_ROAD_WAYPOINTS && mode != PreviewInteractionMode.DRAW_ZONE) return
        val latLon = renderer.screenToLatLon(
            project = _project.value,
            timeMs = _currentTimeMs.value,
            manualCameraOverride = _manualCamera.value,
            width = viewportWidth,
            height = viewportHeight,
            tapX = tapX,
            tapY = tapY
        ) ?: return
        val scenes = _project.value.scenes
        if (scenes.isEmpty()) return
        val scene = scenes.firstOrNull { it.id == _selectedSceneId.value } ?: scenes.first()
        val sceneIdx = scenes.indexOfFirst { it.id == scene.id }

        if (mode == PreviewInteractionMode.DRAW_ZONE) {
            val pt = RouteWaypoint(
                name = "Z${(scene.customZones.lastOrNull()?.points?.size ?: 0) + 1}",
                lat = latLon.first,
                lon = latLon.second
            )
            val nextZones = if (scene.customZones.isEmpty()) {
                listOf(
                    CustomPolygonZone(
                        name = "নতুন এলাকা",
                        points = listOf(pt)
                    )
                )
            } else {
                scene.customZones.dropLast(1) + scene.customZones.last().let { last ->
                    last.copy(points = last.points + pt)
                }
            }
            val ptCount = nextZones.last().points.size
            updateScene(scene.copy(customZones = nextZones))
            _statusToast.value = if (ptCount < 3) {
                "জোনের পয়েন্ট #$ptCount যুক্ত হয়েছে — আরও ${3 - ptCount}টি ট্যাপ করুন"
            } else {
                "জোনের পয়েন্ট #$ptCount যুক্ত হয়েছে (মোট এলাকা তৈরি!)"
            }
            return
        }

        if (sceneIdx == 0 && scene.originLat == null) {
            updateScene(
                scene.copy(
                    sceneType = SceneType.ROUTE_JOURNEY,
                    originName = "Start Point",
                    originLat = latLon.first,
                    originLon = latLon.second
                )
            )
            _statusToast.value = "রাস্তার শুরুর পয়েন্ট সেট হয়েছে! আরও ট্যাপ করে পথ আঁকুন"
        } else {
            val nextPts = scene.routeWaypoints + RouteWaypoint(
                name = "Pt ${scene.routeWaypoints.size + 1}",
                lat = latLon.first,
                lon = latLon.second
            )
            updateScene(
                scene.copy(
                    sceneType = SceneType.ROUTE_JOURNEY,
                    routeWaypoints = nextPts
                )
            )
            _statusToast.value = "রাস্তার পয়েন্ট #${nextPts.size} যুক্ত হয়েছে"
        }
    }

    fun onOverlayDrag(dxPx: Float, dyPx: Float, viewportWidth: Float, viewportHeight: Float) {
        if (_previewInteractionMode.value != PreviewInteractionMode.DRAG_LABEL) return
        if (viewportWidth <= 1f || viewportHeight <= 1f) return
        val scenes = _project.value.scenes
        val scene = scenes.firstOrNull { it.id == _selectedSceneId.value }
            ?: renderer.findSceneAt(_project.value, _currentTimeMs.value).second
            ?: return

        val ndx = dxPx / viewportWidth
        val ndy = dyPx / viewportHeight

        val updated = when (val target = _dragLabelTarget.value) {
            is DragOverlayTarget.Fixed -> when (target) {
                DragOverlayTarget.Fixed.PLACE_LABEL -> scene.copy(
                    labelOffsetX = (scene.labelOffsetX + ndx).coerceIn(-0.85f, 0.85f),
                    labelOffsetY = (scene.labelOffsetY + ndy).coerceIn(-0.85f, 0.85f)
                )
                DragOverlayTarget.Fixed.COMPARE_CARD -> scene.copy(
                    compareCardOffsetX = (scene.compareCardOffsetX + ndx).coerceIn(-0.65f, 0.65f),
                    compareCardOffsetY = (scene.compareCardOffsetY + ndy).coerceIn(-0.75f, 0.55f)
                )
                DragOverlayTarget.Fixed.CALLOUT -> {
                    val cur = scene.calloutOverlay ?: return
                    scene.copy(
                        calloutOverlay = cur.copy(
                            offsetX = (cur.offsetX + ndx).coerceIn(-0.85f, 0.85f),
                            offsetY = (cur.offsetY + ndy).coerceIn(-0.85f, 0.85f)
                        )
                    )
                }
                DragOverlayTarget.Fixed.HOOK_TITLE -> scene.copy(
                    hookOffsetX = (scene.hookOffsetX + ndx).coerceIn(-0.6f, 0.6f),
                    hookOffsetY = (scene.hookOffsetY + ndy).coerceIn(-0.4f, 0.75f)
                )
                DragOverlayTarget.Fixed.LOWER_THIRD -> scene.copy(
                    lowerThirdOffsetX = (scene.lowerThirdOffsetX + ndx).coerceIn(-0.6f, 0.6f),
                    lowerThirdOffsetY = (scene.lowerThirdOffsetY + ndy).coerceIn(-0.75f, 0.35f)
                )
                DragOverlayTarget.Fixed.STAT_COUNTER -> scene.copy(
                    counterOffsetX = (scene.counterOffsetX + ndx).coerceIn(-0.75f, 0.65f),
                    counterOffsetY = (scene.counterOffsetY + ndy).coerceIn(-0.45f, 0.65f)
                )
                DragOverlayTarget.Fixed.YEAR_TICKER -> scene.copy(
                    yearTickerOffsetX = (scene.yearTickerOffsetX + ndx).coerceIn(-0.65f, 0.75f),
                    yearTickerOffsetY = (scene.yearTickerOffsetY + ndy).coerceIn(-0.45f, 0.75f)
                )
                DragOverlayTarget.Fixed.BLOC_BADGE -> scene.copy(
                    blocOffsetX = (scene.blocOffsetX + ndx).coerceIn(-0.65f, 0.75f),
                    blocOffsetY = (scene.blocOffsetY + ndy).coerceIn(-0.45f, 0.75f)
                )
                DragOverlayTarget.Fixed.RANGE_BADGE -> {
                    val cur = scene.rangeRing ?: return
                    scene.copy(
                        rangeRing = cur.copy(
                            badgeOffsetX = (cur.badgeOffsetX + ndx).coerceIn(-0.75f, 0.75f),
                            badgeOffsetY = (cur.badgeOffsetY + ndy).coerceIn(-0.75f, 0.75f)
                        )
                    )
                }
                DragOverlayTarget.Fixed.HUD_BAR -> scene.copy(
                    hudOffsetX = (scene.hudOffsetX + ndx).coerceIn(-0.65f, 0.65f),
                    hudOffsetY = (scene.hudOffsetY + ndy).coerceIn(-0.80f, 0.25f)
                )
                DragOverlayTarget.Fixed.COMPASS -> scene.copy(
                    compassOffsetX = (scene.compassOffsetX + ndx).coerceIn(-0.85f, 0.25f),
                    compassOffsetY = (scene.compassOffsetY + ndy).coerceIn(-0.25f, 0.85f)
                )
            }
            is DragOverlayTarget.CountryLayer -> {
                val list = scene.extraHighlightCountries.toMutableList()
                val idx = target.index
                if (idx !in list.indices) return
                val cur = list[idx]
                list[idx] = cur.copy(
                    showLabel = true,
                    offsetX = (cur.offsetX + ndx).coerceIn(-0.85f, 0.85f),
                    offsetY = (cur.offsetY + ndy).coerceIn(-0.85f, 0.85f)
                )
                scene.copy(extraHighlightCountries = list)
            }
            is DragOverlayTarget.MarchForceBadge -> {
                val list = scene.dualMarchUnits.toMutableList()
                val idx = target.index
                if (idx !in list.indices) return
                val cur = list[idx]
                list[idx] = cur.copy(
                    showBadge = true,
                    badgeOffsetX = (cur.badgeOffsetX + ndx).coerceIn(-0.85f, 0.85f),
                    badgeOffsetY = (cur.badgeOffsetY + ndy).coerceIn(-0.85f, 0.85f)
                )
                scene.copy(dualMarchUnits = list)
            }
            is DragOverlayTarget.PhotoPin -> {
                val list = scene.photoPins.toMutableList()
                val idx = target.index
                if (idx !in list.indices) return
                val cur = list[idx]
                list[idx] = cur.copy(
                    offsetX = (cur.offsetX + ndx).coerceIn(-0.85f, 0.85f),
                    offsetY = (cur.offsetY + ndy).coerceIn(-0.85f, 0.85f)
                )
                scene.copy(photoPins = list)
            }
            is DragOverlayTarget.IconMarker -> {
                val list = scene.iconMarkers.toMutableList()
                val idx = target.index
                if (idx !in list.indices) return
                val cur = list[idx]
                list[idx] = cur.copy(
                    offsetX = (cur.offsetX + ndx).coerceIn(-0.85f, 0.85f),
                    offsetY = (cur.offsetY + ndy).coerceIn(-0.85f, 0.85f)
                )
                scene.copy(iconMarkers = list)
            }
            is DragOverlayTarget.ZoneLabel -> {
                val list = scene.customZones.toMutableList()
                val idx = target.index
                if (idx !in list.indices) return
                val cur = list[idx]
                list[idx] = cur.copy(
                    labelOffsetX = (cur.labelOffsetX + ndx).coerceIn(-0.85f, 0.85f),
                    labelOffsetY = (cur.labelOffsetY + ndy).coerceIn(-0.85f, 0.85f)
                )
                scene.copy(customZones = list)
            }
        }
        if (overlayDragSnapshotPending) {
            pushUndoSnapshot(_project.value)
            overlayDragSnapshotPending = false
        }
        val list = scenes.map { if (it.id == updated.id) updated else it }
        _project.value = _project.value.copy(scenes = list)
    }

    fun finishOverlayDragPersist() {
        overlayDragSnapshotPending = false
        persistCurrentProject()
    }

    fun snapSelectedSceneToRealRoad(sceneId: String? = _selectedSceneId.value) {
        val scenes = _project.value.scenes
        val idx = scenes.indexOfFirst { it.id == sceneId }.takeIf { it >= 0 } ?: return
        val scene = scenes[idx]
        val prev = if (idx > 0) scenes.subList(0, idx).lastOrNull {
            it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD
        } else null

        val startLat = scene.originLat ?: prev?.lat
        val startLon = scene.originLon ?: prev?.lon
        if (startLat == null || startLon == null) {
            _statusToast.value = "আগে 'From (শুরুর জায়গা)' সেট করুন!"
            return
        }
        val stops = buildList {
            add(startLat to startLon)
            scene.routeWaypoints.forEach { add(it.lat to it.lon) }
            add(scene.lat to scene.lon)
        }
        viewModelScope.launch {
            _isSnappingRoad.value = true
            try {
                val snapped = GeoNetworkHelper.fetchDrivingRouteWaypoints(stops)
                if (snapped.isNotEmpty()) {
                    pushUndoSnapshot(_project.value)
                    updateScene(
                        scene.copy(
                            sceneType = SceneType.ROUTE_JOURNEY,
                            routeWaypoints = snapped,
                            trailLineStyle = TrailLineStyle.SOLID
                        )
                    )
                    _statusToast.value = "আসল সড়কপথ (${snapped.size} পয়েন্ট) যুক্ত হয়েছে!"
                } else {
                    _statusToast.value = "সড়ক রুট পাওয়া যায়নি (অফলাইন বা সমুদ্রপথ — ম্যাপে ট্যাপ করে হাতে রাস্তা আঁকুন)"
                }
            } finally {
                _isSnappingRoad.value = false
            }
        }
    }

    fun captureCurrentPreviewCameraToScene(sceneId: String) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        val cam = _manualCamera.value ?: renderer.computeCameraAt(_project.value, _currentTimeMs.value)
        pushUndoSnapshot(_project.value)
        updateScene(
            scene.copy(
                zoom = cam.zoom.coerceIn(1.5f, 17f),
                bearing = cam.bearing,
                tiltDegrees = cam.tiltDegrees.coerceIn(0f, 55f)
            )
        )
        _manualCamera.value = null
        _statusToast.value = "প্রিভিউ ক্যামেরা অ্যাঙ্গেল ও জুম এই ক্লিপে সেভ হয়েছে!"
    }

    fun applyStyleAndCameraToAllScenes(sourceSceneId: String) {
        val current = _project.value
        val src = current.scenes.firstOrNull { it.id == sourceSceneId } ?: return
        if (current.scenes.size <= 1) return
        pushUndoSnapshot(current)
        val updated = current.scenes.map { sc ->
            sc.copy(
                zoom = src.zoom,
                bearing = src.bearing,
                tiltDegrees = src.tiltDegrees,
                mapStyleOverride = src.mapStyleOverride,
                borderWidthPx = src.borderWidthPx,
                borderColorHex = src.borderColorHex,
                borderDrawSpeedSlow = src.borderDrawSpeedSlow,
                highlightStyle = src.highlightStyle,
                dimSurroundings = src.dimSurroundings,
                iconScale = src.iconScale,
                labelScale = src.labelScale,
                labelColorHex = src.labelColorHex,
                showPlaceLabel = src.showPlaceLabel,
                showLabelBoxBg = src.showLabelBoxBg,
                showPlaceSubtitle = src.showPlaceSubtitle,
                showLocationPin = src.showLocationPin,
                trailLineStyle = src.trailLineStyle,
                actionSpeed = src.actionSpeed,
                countryPopOut3D = src.countryPopOut3D,
                kenBurnsDrift = src.kenBurnsDrift,
                cinematicFrame = src.cinematicFrame,
                sfxEnabled = src.sfxEnabled,
                sfxVolume = src.sfxVolume,
                sfxStyleOverride = src.sfxStyleOverride,
                weatherEffect = src.weatherEffect,
                dayNightMode = src.dayNightMode,
                labelFont = src.labelFont
            )
        }
        _project.value = current.copy(scenes = updated, lastModifiedMs = System.currentTimeMillis())
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
        _statusToast.value = "সব ক্লিপে একই স্টাইল ও ক্যামেরা সেটিংস প্রয়োগ করা হয়েছে!"
    }

    fun loadAllianceBlocIntoScene(sceneId: String, blocId: String, colorHex: Int? = null) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        val bloc = GeopoliticalBlocsCatalog.allBlocs.firstOrNull { it.id == blocId } ?: return
        val chosenColor = colorHex ?: bloc.defaultColorHex
        val layers = bloc.members.map { HighlightedCountryLayer(it, chosenColor) }
        pushUndoSnapshot(_project.value)
        updateScene(
            scene.copy(
                sceneType = SceneType.COUNTRY_HIGHLIGHT,
                placeName = bloc.displayNameEn,
                subtitle = "${bloc.displayNameBn} (${bloc.members.size} countries)",
                highlightCountry = bloc.members.firstOrNull(),
                extraHighlightCountries = layers,
                blocBadgeTitle = bloc.displayNameBn,
                borderColorHex = chosenColor,
                zoom = if (bloc.id in listOf("NATO", "BRICS", "OIC", "G20", "QUAD")) 2.2f else 3.8f
            )
        )
        _statusToast.value = "${bloc.displayNameBn} (${bloc.members.size}টি দেশ) লোড হয়েছে!"
    }

    fun applyPlaceFromPicker(purpose: PlacePickerPurpose, place: PlaceEntry) {
        val selected = _project.value.scenes.firstOrNull { it.id == _selectedSceneId.value }
        when (purpose) {
            PlacePickerPurpose.ADD_PLACE_SCENE -> addPlaceScene(place, asCountryHighlight = false)
            PlacePickerPurpose.ADD_COUNTRY_SCENE -> addPlaceScene(place, asCountryHighlight = true)
            PlacePickerPurpose.SET_ORIGIN -> if (selected != null) {
                pushUndoSnapshot(_project.value)
                updateScene(
                    selected.copy(
                        sceneType = SceneType.ROUTE_JOURNEY,
                        originName = place.nameEn,
                        originLat = place.lat,
                        originLon = place.lon
                    )
                )
            }
            PlacePickerPurpose.SET_DESTINATION -> if (selected != null) {
                pushUndoSnapshot(_project.value)
                updateScene(
                    selected.copy(
                        placeName = place.nameEn,
                        subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                        lat = place.lat,
                        lon = place.lon
                    )
                )
            }
            PlacePickerPurpose.ADD_WAYPOINT -> if (selected != null) {
                pushUndoSnapshot(_project.value)
                updateScene(
                    selected.copy(
                        sceneType = SceneType.ROUTE_JOURNEY,
                        routeWaypoints = selected.routeWaypoints + RouteWaypoint(place.nameEn, place.lat, place.lon)
                    )
                )
            }
            PlacePickerPurpose.ADD_EXTRA_COUNTRY -> if (selected != null) {
                val palette = listOf(0xFFFF3B30.toInt(), 0xFF2979FF.toInt(), 0xFF00E676.toInt(), 0xFFFFD600.toInt(), 0xFFFF9100.toInt(), 0xFFE040FB.toInt())
                val color = palette[selected.extraHighlightCountries.size % palette.size]
                if (selected.extraHighlightCountries.none { it.countryName.equals(place.nameEn, ignoreCase = true) }) {
                    pushUndoSnapshot(_project.value)
                    updateScene(
                        selected.copy(
                            extraHighlightCountries = selected.extraHighlightCountries + HighlightedCountryLayer(place.nameEn, color)
                        )
                    )
                }
            }
            PlacePickerPurpose.ADD_COMPARE_COUNTRY -> if (selected != null) {
                if (selected.comparisonCountries.none { it.equals(place.nameEn, ignoreCase = true) }) {
                    pushUndoSnapshot(_project.value)
                    updateScene(
                        selected.copy(
                            sceneType = SceneType.COUNTRY_COMPARISON,
                            comparisonCountries = (selected.comparisonCountries + place.nameEn).take(4)
                        )
                    )
                }
            }
        }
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

        val now = System.currentTimeMillis()
        if (now - lastEditSnapshotMs > 650L || lastEditSceneId != clean.id) {
            pushUndoSnapshot(current)
            lastEditSnapshotMs = now
            lastEditSceneId = clean.id
        }

        val list = current.scenes.map { if (it.id == clean.id) clean else it }
        _project.value = current.copy(scenes = list, lastModifiedMs = now)
        soundEffectsEngine.updateProject(_project.value)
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
        pushUndoSnapshot(_project.value)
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
        pushUndoSnapshot(current)
        val ratio = targetMs.toDouble() / curTotal
        val scaled = current.scenes.map { s ->
            val d = (s.durationMs * ratio).toLong().coerceAtLeast(1_000L)
            s.copy(durationMs = d, transitionMs = minOf(s.transitionMs, d))
        }
        _project.value = current.copy(scenes = scaled, lastModifiedMs = System.currentTimeMillis())
        if (_currentTimeMs.value > _project.value.totalDurationMs) _currentTimeMs.value = 0L
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
    }

    fun setMapStyle(style: MapStyle) {
        pushUndoSnapshot(_project.value)
        val updatedScenes = _project.value.scenes.map { it.copy(accentColorHex = style.accentHex) }
        _project.value = _project.value.copy(
            mapStyle = style,
            scenes = updatedScenes,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(aspectRatio = preset, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun setRouteStyle(routeStyle: RouteStyle) {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(routeStyle = routeStyle, lastModifiedMs = System.currentTimeMillis())
        persistCurrentProject()
    }

    fun toggleRealMapTiles() {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(useRealMapTiles = !_project.value.useRealMapTiles)
        persistCurrentProject()
    }

    fun toggleGrid() {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(showGrid = !_project.value.showGrid)
        persistCurrentProject()
    }

    fun toggleCompass() {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(showCompass = !_project.value.showCompass)
        persistCurrentProject()
    }

    fun toggleHud() {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(showCoordinatesHud = !_project.value.showCoordinatesHud)
        persistCurrentProject()
    }

    fun toggleBeatPulse() {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(showBeatPulse = !_project.value.showBeatPulse)
        persistCurrentProject()
    }

    fun toggleMasterSfx() {
        _project.value = _project.value.copy(
            sfxEnabled = !_project.value.sfxEnabled,
            lastModifiedMs = System.currentTimeMillis()
        )
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
    }

    fun setMasterSfxVolume(vol: Float) {
        val safe = vol.coerceIn(0f, 1.5f)
        _project.value = _project.value.copy(
            sfxVolume = safe,
            lastModifiedMs = System.currentTimeMillis()
        )
        soundEffectsEngine.updateProject(_project.value)
        persistCurrentProject()
    }

    fun setMusicVolume(vol: Float) {
        val safe = vol.coerceIn(0f, 1.5f)
        _project.value = _project.value.copy(
            musicVolume = safe,
            lastModifiedMs = System.currentTimeMillis()
        )
        audioEngine.setVolume(safe)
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
                audioEngine.prepareAudio(track, _project.value.musicVolume)
                soundEffectsEngine.updateProject(_project.value)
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
                audioEngine.prepareAudio(track, _project.value.musicVolume)
                soundEffectsEngine.updateProject(_project.value)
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

    fun exportLocationImage(request: ImageExportRequest) {
        if (_imageExportState.value is ImageExportUiState.Rendering) return
        pausePlayback()
        _imageExportState.value = ImageExportUiState.Rendering(0.05f, "Starting 4K renderer...")
        viewModelScope.launch {
            try {
                val result = imageExporter.exportHighResImage(
                    baseProject = _project.value,
                    timeMs = _currentTimeMs.value,
                    request = request,
                    activeManualCamera = _manualCamera.value,
                    onProgress = { progress, stage ->
                        _imageExportState.value = ImageExportUiState.Rendering(progress, stage)
                    }
                )
                _imageExportState.value = result
            } catch (oom: OutOfMemoryError) {
                _imageExportState.value = ImageExportUiState.Error("Memory limit reached at high resolution — try 2K QHD or JPEG.")
            } catch (e: Exception) {
                _imageExportState.value = ImageExportUiState.Error("Image export failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun dismissImageExportDialog() {
        if (_imageExportState.value !is ImageExportUiState.Rendering) {
            _imageExportState.value = ImageExportUiState.Idle
        }
    }

    @SuppressLint("MissingPermission")
    fun toggleVoiceoverRecording() {
        if (_isRecordingVoiceover.value) {
            voiceoverStopSignal = true
            return
        }
        pausePlayback()
        val sampleRate = 22050
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder?.release() }
            _statusToast.value = "মাইক্রোফোন চালু করা যায়নি — পারমিশন চেক করুন"
            return
        }

        voiceoverStopSignal = false
        _isRecordingVoiceover.value = true
        _voiceoverElapsedSec.value = 0

        voiceoverRecordJob = viewModelScope.launch(Dispatchers.IO) {
            val collected = ArrayList<Short>(sampleRate * 15)
            val chunk = ShortArray(minBuf / 2)
            val startMs = System.currentTimeMillis()
            try {
                recorder.startRecording()
                while (!voiceoverStopSignal) {
                    val read = recorder.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        for (i in 0 until read) {
                            collected.add(chunk[i])
                        }
                    }
                    val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                    _voiceoverElapsedSec.value = elapsedSec
                    if (elapsedSec >= 900) {
                        voiceoverStopSignal = true
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }

            if (collected.size < sampleRate / 2) {
                launch(Dispatchers.Main) {
                    _isRecordingVoiceover.value = false
                    _voiceoverElapsedSec.value = 0
                    _statusToast.value = "ভয়েসওভার খুব ছোট ছিল — আবার চেষ্টা করুন"
                }
                return@launch
            }

            launch(Dispatchers.Main) {
                _audioBusy.value = true
                _isRecordingVoiceover.value = false
            }
            val pcmArray = ShortArray(collected.size) { collected[it] }
            val secLabel = _voiceoverElapsedSec.value.coerceAtLeast(1)
            val track = audioEngine.saveVoiceoverPcmToWav(
                pcmSamples = pcmArray,
                sampleRate = sampleRate,
                displayName = "Voiceover (${secLabel}s Narration)"
            )
            launch(Dispatchers.Main) {
                _project.value = _project.value.copy(
                    audioTrack = track,
                    musicVolume = 1.0f,
                    lastModifiedMs = System.currentTimeMillis()
                )
                audioEngine.prepareAudio(track, 1.0f)
                soundEffectsEngine.updateProject(_project.value)
                persistCurrentProject()
                _audioBusy.value = false
                _statusToast.value = "ভয়েসওভার সেভ ও টাইমলাইনে যুক্ত হয়েছে (${secLabel}s)!"
            }
        }
    }

    fun loadProject(project: VideoProject) {
        pausePlayback()
        _manualCamera.value = null
        _project.value = project
        _selectedSceneId.value = project.scenes.firstOrNull()?.id
        _currentTimeMs.value = 0L
        audioEngine.prepareAudio(project.audioTrack, project.musicVolume)
        soundEffectsEngine.updateProject(project)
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
        audioEngine.prepareAudio(fresh.audioTrack, fresh.musicVolume)
        soundEffectsEngine.updateProject(fresh)
        persistCurrentProject()
        startPlayback()
    }

    fun importPhotoPinsFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val maxPinsPerScene = 12
        val maxImportBatch = 8
        val selectedUris = uris.take(maxImportBatch)
        val app = getApplication<Application>()

        viewModelScope.launch {
            val savedPaths = withContext(Dispatchers.IO) {
                val dir = File(app.filesDir, "photo_pins").apply { mkdirs() }
                selectedUris.mapNotNull { uri -> copyAndDownscalePhotoPin(app, uri, dir, maxDim = 512) }
            }
            if (savedPaths.isEmpty()) {
                _statusToast.value = "ছবিগুলো পড়া যায়নি, অন্য ছবি নির্বাচন করুন।"
                return@launch
            }

            pausePlayback()
            pushUndoSnapshot(_project.value)

            val currentProj = _project.value
            val (camLat, camLon) = currentCameraCoordinates()
            val curZoom = _manualCamera.value?.zoom ?: 4.2f

            val baseScene = currentProj.scenes.firstOrNull { it.id == _selectedSceneId.value }
                ?: currentProj.scenes.firstOrNull()
                ?: AnimationScene(
                    sceneType = SceneType.FLY_TO_PLACE,
                    placeName = "Photo Map",
                    subtitle = "ছবি পপ-আপ সিন",
                    lat = camLat,
                    lon = camLon,
                    zoom = curZoom,
                    durationMs = 6_000L,
                    transitionMs = 1_000L,
                    accentColorHex = currentProj.mapStyle.accentHex
                )

            val existingPins = baseScene.photoPins
            val remainingSlots = (maxPinsPerScene - existingPins.size).coerceAtLeast(0)
            if (remainingSlots == 0) {
                _statusToast.value = "এই সিনে সর্বোচ্চ $maxPinsPerScene টি ফটো পিন থাকতে পারে।"
                return@launch
            }

            val anchorLat = if (_manualCamera.value != null) camLat else baseScene.lat
            val anchorLon = if (_manualCamera.value != null) camLon else baseScene.lon
            val palette = listOf(
                0xFF00E5FF.toInt(),
                0xFFFF5E7E.toInt(),
                0xFFFFB300.toInt(),
                0xFF00E676.toInt(),
                0xFFFFFFFF.toInt(),
                0xFFB388FF.toInt()
            )
            val pathsToAdd = savedPaths.take(remainingSlots)
            val totalAfter = pathsToAdd.size

            val newPins = pathsToAdd.mapIndexed { idx, path ->
                val (ox, oy) = computeInitialPhotoPinOffset(idx, totalAfter, existingPins.size)
                MapPhotoPin(
                    imagePath = path,
                    caption = "",
                    lat = anchorLat,
                    lon = anchorLon,
                    offsetX = ox,
                    offsetY = oy,
                    sizeScale = if (totalAfter >= 4) 0.92f else 1.0f,
                    borderColorHex = palette[(existingPins.size + idx) % palette.size],
                    showLeaderLine = true
                )
            }

            val updatedScene = baseScene.copy(photoPins = existingPins + newPins)
            val nextScenes = if (currentProj.scenes.any { it.id == baseScene.id }) {
                currentProj.scenes.map { if (it.id == baseScene.id) updatedScene else it }
            } else {
                listOf(updatedScene)
            }

            _project.value = currentProj.copy(scenes = nextScenes)
            _selectedSceneId.value = updatedScene.id
            val firstNewIdx = existingPins.size
            _dragLabelTarget.value = DragOverlayTarget.PhotoPin(firstNewIdx, "ছবি ${firstNewIdx + 1}")
            _manualCamera.value = null
            persistCurrentProject()
            _statusToast.value = "${newPins.size}টি গোল ফটো পিন যুক্ত হয়েছে! 'Drag Text' দিয়ে ম্যাপে সরান।"
        }
    }

    fun deletePhotoPin(sceneId: String, pinId: String) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        val nextPins = scene.photoPins.filterNot { it.id == pinId }
        if (nextPins.size == scene.photoPins.size) return
        // Do not unlink the JPEG file here so Undo restores the photo cleanly.
        updateScene(scene.copy(photoPins = nextPins))
        val activeTarget = _dragLabelTarget.value
        if (activeTarget is DragOverlayTarget.PhotoPin && activeTarget.index >= nextPins.size) {
            _dragLabelTarget.value = if (nextPins.isNotEmpty()) {
                val lastIdx = nextPins.lastIndex
                DragOverlayTarget.PhotoPin(lastIdx, nextPins[lastIdx].caption.ifBlank { "ছবি ${lastIdx + 1}" })
            } else {
                DragOverlayTarget.Fixed.PLACE_LABEL
            }
        }
        _statusToast.value = "ফটো পিন মুছে ফেলা হয়েছে।"
    }

    fun anchorPhotoPinToCamera(sceneId: String, pinId: String) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        val (camLat, camLon) = currentCameraCoordinates()
        val nextPins = scene.photoPins.map { pin ->
            if (pin.id == pinId) {
                pin.copy(lat = camLat, lon = camLon, offsetX = 0f, offsetY = -0.10f)
            } else {
                pin
            }
        }
        updateScene(scene.copy(photoPins = nextPins))
        _statusToast.value = "ফটো পিন বর্তমান ক্যামেরার স্থানে পিন করা হয়েছে!"
    }

    fun clearPhotoPins(sceneId: String) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        if (scene.photoPins.isEmpty()) return
        updateScene(scene.copy(photoPins = emptyList()))
        if (_dragLabelTarget.value is DragOverlayTarget.PhotoPin) {
            _dragLabelTarget.value = DragOverlayTarget.Fixed.PLACE_LABEL
        }
        _statusToast.value = "সব ফটো পিন মুছে ফেলা হয়েছে।"
    }

    fun movePhotoPinOnMap(target: DragOverlayTarget.PhotoPin) {
        _previewInteractionMode.value = PreviewInteractionMode.DRAG_LABEL
        _dragLabelTarget.value = target
        _statusToast.value = "আঙুল দিয়ে '${target.label}' ম্যাপে টেনে সরান!"
    }

    private fun computeInitialPhotoPinOffset(batchIdx: Int, batchCount: Int, existingCount: Int): Pair<Float, Float> {
        if (batchCount == 1 && existingCount == 0) return 0f to -0.10f
        if (batchCount == 2 && existingCount == 0) {
            return if (batchIdx == 0) (-0.15f to -0.09f) else (0.15f to -0.09f)
        }
        val ringBoost = if (existingCount > 0) (existingCount % 3) * 0.04f else 0f
        val startDeg = -155.0
        val endDeg = -25.0
        val t = if (batchCount <= 1) 0.5 else batchIdx.toDouble() / (batchCount - 1).toDouble()
        val angleRad = Math.toRadians(startDeg + (endDeg - startDeg) * t)
        val rx = 0.24f + ringBoost
        val ry = 0.17f + ringBoost * 0.7f
        val ox = (cos(angleRad) * rx).toFloat().coerceIn(-0.42f, 0.42f)
        val oy = (sin(angleRad) * ry - 0.02f).toFloat().coerceIn(-0.36f, 0.20f)
        return ox to oy
    }

    private fun copyAndDownscalePhotoPin(
        app: Application,
        uri: Uri,
        targetDir: File,
        maxDim: Int
    ): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            app.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decoded = app.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )
            } ?: return null

            val rotationDeg = readExifRotationDegrees(app, uri)
            val oriented = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val largest = maxOf(oriented.width, oriented.height)
            val finalBmp = if (largest > maxDim) {
                val scale = maxDim.toFloat() / largest.toFloat()
                val nw = (oriented.width * scale).toInt().coerceAtLeast(1)
                val nh = (oriented.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(oriented, nw, nh, true).also {
                    if (it !== oriented) oriented.recycle()
                }
            } else {
                oriented
            }

            val outFile = File(targetDir, "pin_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            finalBmp.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    private fun readExifRotationDegrees(app: Application, uri: Uri): Float {
        return runCatching {
            app.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    // ---------------- Documentary Studio Controls (Zones, Icons, Cutaways, Script, Subtitles, Ambient Audio) ----------------

    fun startDrawZoneMode() {
        val scene = _project.value.scenes.firstOrNull { it.id == _selectedSceneId.value }
            ?: _project.value.scenes.firstOrNull()
        if (scene != null && scene.customZones.isNotEmpty() && scene.customZones.last().points.size >= 3) {
            updateScene(scene.copy(customZones = scene.customZones + CustomPolygonZone(name = "এলাকা ${scene.customZones.size + 1}")))
        }
        _previewInteractionMode.value = PreviewInteractionMode.DRAW_ZONE
        _statusToast.value = "ম্যাপে ৩+ জায়গায় ট্যাপ করে এলাকা আঁকুন — শেষ হলে Camera চাপুন।"
    }

    fun undoLastZonePoint() {
        val scene = _project.value.scenes.firstOrNull { it.id == _selectedSceneId.value } ?: return
        if (scene.customZones.isEmpty()) return
        val last = scene.customZones.last()
        val nextZones = if (last.points.size <= 1) {
            scene.customZones.dropLast(1)
        } else {
            scene.customZones.dropLast(1) + last.copy(points = last.points.dropLast(1))
        }
        updateScene(scene.copy(customZones = nextZones))
        _statusToast.value = "জোনের শেষ পয়েন্ট সরানো হয়েছে।"
    }

    fun moveZoneLabelOnMap(target: DragOverlayTarget.ZoneLabel) {
        _previewInteractionMode.value = PreviewInteractionMode.DRAG_LABEL
        _dragLabelTarget.value = target
        _statusToast.value = "আঙুল দিয়ে '${target.label}' লেবেল ম্যাপে সরান!"
    }

    fun addIconMarker(iconType: DocumentaryIconType) {
        val scene = _project.value.scenes.firstOrNull { it.id == _selectedSceneId.value }
            ?: _project.value.scenes.firstOrNull()
            ?: return
        val (camLat, camLon) = currentCameraCoordinates()
        val anchorLat = if (_manualCamera.value != null) camLat else scene.lat
        val anchorLon = if (_manualCamera.value != null) camLon else scene.lon
        val idx = scene.iconMarkers.size
        val ox = ((idx % 3) - 1) * 0.14f
        val oy = -0.06f - (idx / 3) * 0.12f
        val marker = MapIconMarker(
            iconType = iconType,
            label = iconType.bengaliName,
            lat = anchorLat,
            lon = anchorLon,
            offsetX = ox.coerceIn(-0.42f, 0.42f),
            offsetY = oy.coerceIn(-0.38f, 0.25f)
        )
        val nextList = scene.iconMarkers + marker
        updateScene(scene.copy(iconMarkers = nextList))
        _dragLabelTarget.value = DragOverlayTarget.IconMarker(nextList.lastIndex, marker.label)
        _statusToast.value = "${iconType.bengaliName} আইকন যুক্ত হয়েছে! 'Drag Text' দিয়ে সরান।"
    }

    fun moveIconMarkerOnMap(target: DragOverlayTarget.IconMarker) {
        _previewInteractionMode.value = PreviewInteractionMode.DRAG_LABEL
        _dragLabelTarget.value = target
        _statusToast.value = "আঙুল দিয়ে '${target.label}' আইকন ম্যাপে সরান!"
    }

    fun anchorIconMarkerToCamera(sceneId: String, markerId: String) {
        val scene = _project.value.scenes.firstOrNull { it.id == sceneId } ?: return
        val (camLat, camLon) = currentCameraCoordinates()
        val nextMarkers = scene.iconMarkers.map { marker ->
            if (marker.id == markerId) {
                marker.copy(lat = camLat, lon = camLon, offsetX = 0f, offsetY = -0.05f)
            } else marker
        }
        updateScene(scene.copy(iconMarkers = nextMarkers))
        _statusToast.value = "আইকন বর্তমান ক্যামেরার স্থানে পিন করা হয়েছে!"
    }

    fun importCutawayImageFromUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                val dir = File(app.filesDir, "cutaways").apply { mkdirs() }
                copyAndDownscalePhotoPin(app, uri, dir, maxDim = 1080)
            }
            if (savedPath == null) {
                _statusToast.value = "কাটঅ্যাওয়ে ছবিটি পড়া যায়নি, অন্য ছবি নির্বাচন করুন।"
                return@launch
            }
            val scene = _project.value.scenes.firstOrNull { it.id == _selectedSceneId.value }
                ?: _project.value.scenes.firstOrNull()
                ?: return@launch
            val existing = scene.cutawayCard
            val card = (existing ?: CutawayImageCard(
                imagePath = savedPath,
                title = scene.placeName,
                bodyText = ""
            )).copy(imagePath = savedPath)
            updateScene(scene.copy(cutawayCard = card))
            _statusToast.value = "কাটঅ্যাওয়ে / বি-রোল ছবি যুক্ত হয়েছে!"
        }
    }

    fun applyScriptStoryboard(rawScript: String) {
        val result = SubtitleAndStoryboardEngine.generateStoryboardFromScript(
            rawScript = rawScript,
            currentProject = _project.value
        )
        if (result.scenes.isEmpty()) {
            _statusToast.value = "স্ক্রিপ্ট থেকে কোনো সিন তৈরি করা যায়নি — আরও বিস্তারিত লিখুন।"
            return
        }
        pausePlayback()
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(
            title = result.projectTitle,
            scenes = result.scenes,
            subtitleCues = result.subtitleCues,
            showSubtitles = result.subtitleCues.isNotEmpty(),
            ambientSoundMood = result.ambientMood,
            autoDuckMusic = true,
            lastModifiedMs = System.currentTimeMillis()
        )
        _selectedSceneId.value = result.scenes.first().id
        _currentTimeMs.value = 0L
        _manualCamera.value = null
        _activeTab.value = StudioTab.TIMELINE
        persistCurrentProject()
        _statusToast.value = "${result.scenes.size}টি ডকুমেন্টারি সিন ও ${result.subtitleCues.size}টি বাংলা সাবটাইটেল তৈরি হয়েছে!"
    }

    fun setAmbientSoundMood(mood: AmbientSoundMood) {
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(
            ambientSoundMood = mood,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
        _statusToast.value = "অ্যাম্বিয়েন্ট সাউন্ড: ${mood.bengaliName}"
    }

    fun toggleAutoDuckMusic() {
        pushUndoSnapshot(_project.value)
        val next = !_project.value.autoDuckMusic
        _project.value = _project.value.copy(
            autoDuckMusic = next,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
    }

    fun toggleShowSubtitles() {
        pushUndoSnapshot(_project.value)
        val next = !_project.value.showSubtitles
        _project.value = _project.value.copy(
            showSubtitles = next,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
    }

    fun importSrtFromUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val cues = withContext(Dispatchers.IO) {
                runCatching {
                    val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    SubtitleAndStoryboardEngine.parseSrt(text)
                }.getOrDefault(emptyList())
            }
            if (cues.isEmpty()) {
                _statusToast.value = "SRT ফাইলে কোনো বৈধ সাবটাইটেল পাওয়া যায়নি।"
                return@launch
            }
            pushUndoSnapshot(_project.value)
            _project.value = _project.value.copy(
                subtitleCues = cues,
                showSubtitles = true,
                lastModifiedMs = System.currentTimeMillis()
            )
            persistCurrentProject()
            _statusToast.value = "${cues.size}টি বাংলা সাবটাইটেল ইমপোর্ট হয়েছে!"
        }
    }

    fun generateSubtitlesFromPlainText(rawText: String) {
        val cues = SubtitleAndStoryboardEngine.buildSubtitlesFromPlainText(
            rawText = rawText,
            totalDurationMs = _project.value.totalDurationMs
        )
        if (cues.isEmpty()) {
            _statusToast.value = "সাবটাইটেল তৈরির জন্য অন্তত একটি লাইন লিখুন।"
            return
        }
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(
            subtitleCues = cues,
            showSubtitles = true,
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
        _statusToast.value = "${cues.size}টি সাবটাইটেল লাইন টাইমলাইনে ভাগ করা হয়েছে!"
    }

    fun clearSubtitles() {
        if (_project.value.subtitleCues.isEmpty()) return
        pushUndoSnapshot(_project.value)
        _project.value = _project.value.copy(
            subtitleCues = emptyList(),
            lastModifiedMs = System.currentTimeMillis()
        )
        persistCurrentProject()
        _statusToast.value = "সব সাবটাইটেল মুছে ফেলা হয়েছে।"
    }

    private fun persistCurrentProject() {
        soundEffectsEngine.updateProject(_project.value)
        storage.saveProject(_project.value)
        _savedProjects.value = storage.loadProjects()
    }

    override fun onCleared() {
        super.onCleared()
        voiceoverStopSignal = true
        voiceoverRecordJob?.cancel()
        motionRecordJob?.cancel()
        audioEngine.stopAndRelease()
        soundEffectsEngine.stopAndRelease()
        locationTracker.stopTracking()
    }
}
