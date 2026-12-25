package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.AdaptivePreferenceEngine
import com.example.model.AspectRatioPreset
import com.example.model.DragOverlayTarget
import com.example.model.ExportResolution
import com.example.model.formatDurationHms
import com.example.ui.components.AiBrainPanel
import com.example.ui.components.AudioSyncPanel
import com.example.ui.components.ExportOptionsDialog
import com.example.ui.components.ExportProgressDialog
import com.example.ui.components.ImageExportOptionsDialog
import com.example.ui.components.ImageExportProgressDialog
import com.example.ui.components.LiveGpsPanel
import com.example.ui.components.MapPreviewViewport
import com.example.ui.components.PlaceSearchSheet
import com.example.ui.components.ProjectsSheet
import com.example.ui.components.QuickLocationSearchBar
import com.example.ui.components.ScriptStoryboardDialog
import com.example.ui.components.TeachPlaceDialog
import com.example.ui.components.TimelineEditorPanel
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.GeoMotionViewModel
import com.example.viewmodel.PlacePickerPurpose
import com.example.viewmodel.StudioTab
import kotlinx.coroutines.launch

@Composable
fun GeoMotionStudioScreen(
    viewModel: GeoMotionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val project by viewModel.project.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentTimeMs by viewModel.currentTimeMs.collectAsStateWithLifecycle()
    val selectedSceneId by viewModel.selectedSceneId.collectAsStateWithLifecycle()
    val manualCamera by viewModel.manualCamera.collectAsStateWithLifecycle()
    val promptText by viewModel.promptText.collectAsStateWithLifecycle()
    val decisionReport by viewModel.decisionReport.collectAsStateWithLifecycle()
    val audioBusy by viewModel.audioBusy.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val adaptiveMemory by viewModel.adaptiveMemory.collectAsStateWithLifecycle()
    val stepByStepMode by viewModel.stepByStepMode.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()
    val tileVersion by viewModel.tileEngine.tileVersion.collectAsStateWithLifecycle()
    val previewInteractionMode by viewModel.previewInteractionMode.collectAsStateWithLifecycle()
    val dragLabelTarget by viewModel.dragLabelTarget.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearchingOnline by viewModel.isSearchingOnline.collectAsStateWithLifecycle()
    val isSnappingRoad by viewModel.isSnappingRoad.collectAsStateWithLifecycle()
    val isRecordingVoiceover by viewModel.isRecordingVoiceover.collectAsStateWithLifecycle()
    val voiceoverElapsedSec by viewModel.voiceoverElapsedSec.collectAsStateWithLifecycle()
    val imageExportState by viewModel.imageExportState.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val isRecordingMotion by viewModel.isRecordingMotion.collectAsStateWithLifecycle()
    val recordingElapsedMs by viewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val recordedReadyClipId by viewModel.recordedReadyClipId.collectAsStateWithLifecycle()

    val isGpsTracking by viewModel.locationTracker.isTracking.collectAsStateWithLifecycle()
    val gpsStatus by viewModel.locationTracker.status.collectAsStateWithLifecycle()
    val gpsPoints by viewModel.locationTracker.points.collectAsStateWithLifecycle()
    val gpsDistanceKm by viewModel.locationTracker.totalDistanceKm.collectAsStateWithLifecycle()

    var placePickerPurpose by remember { mutableStateOf<PlacePickerPurpose?>(null) }
    var showProjectsSheet by remember { mutableStateOf(false) }
    var showExportOptions by remember { mutableStateOf(false) }
    var showImageExportDialog by remember { mutableStateOf(false) }
    var showTeachDialog by remember { mutableStateOf(false) }
    var showScriptStoryboardDialog by remember { mutableStateOf(false) }
    var pendingExportConfig by remember { mutableStateOf<Pair<Int, ExportResolution>?>(null) }
    var isListeningVoice by remember { mutableStateOf(false) }
    var pendingMicForVoiceover by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != StudioTab.AI_BRAIN) {
        viewModel.selectTab(StudioTab.AI_BRAIN)
    }

    LaunchedEffect(statusToast) {
        val msg = statusToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusToast()
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importAudioUri(uri)
    }

    val exportBrainLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBrainToUri(uri)
    }

    val importBrainLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBrainFromUri(uri)
    }

    val photoPinPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importPhotoPinsFromUris(uris)
    }

    fun launchPhotoPinPicker() {
        photoPinPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val cutawayImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importCutawayImageFromUri(uri)
    }

    fun launchCutawayImagePicker() {
        cutawayImagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val srtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importSrtFromUri(uri)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) viewModel.locationTracker.startTracking()
        else scope.launch { snackbarHostState.showSnackbar("Location permission is needed for live GPS tracking.") }
    }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        onDispose { runCatching { speechRecognizer?.destroy() } }
    }

    fun startVoiceRecognition() {
        if (speechRecognizer == null) {
            scope.launch { snackbarHostState.showSnackbar("Voice input unavailable on this device — type your prompt above!") }
            return
        }
        if (isListeningVoice) {
            isListeningVoice = false
            runCatching { speechRecognizer.stopListening() }
            return
        }
        isListeningVoice = true
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListeningVoice = false }
            override fun onError(error: Int) {
                isListeningVoice = false
                scope.launch { snackbarHostState.showSnackbar("Voice capture stopped. Try typing or speaking clearly.") }
            }
            override fun onResults(results: Bundle?) {
                isListeningVoice = false
                val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = com.example.engine.InAppDecisionEngine.chooseBestVoiceTranscript(
                    candidates = candidates,
                    extraPlaces = adaptiveMemory.learnedPlaces,
                    learnedRules = adaptiveMemory.learnedRules
                )
                if (best.isNotBlank()) viewModel.generateFromPrompt(best)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) viewModel.updatePromptText(partial)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val forVoiceover = pendingMicForVoiceover
        pendingMicForVoiceover = false
        if (granted) {
            if (forVoiceover) viewModel.toggleVoiceoverRecording() else startVoiceRecognition()
        } else {
            scope.launch { snackbarHostState.showSnackbar("Microphone permission is required for voice & voiceover.") }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pending = pendingExportConfig ?: return@rememberLauncherForActivityResult
        pendingExportConfig = null
        viewModel.exportMp4(pending.first, pending.second)
    }

    fun launchBackgroundExport(fps: Int, resolution: ExportResolution) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                pendingExportConfig = fps to resolution
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        viewModel.exportMp4(fps, resolution)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            StudioTopBar(
                projectTitle = project.title,
                aspectRatio = project.aspectRatio,
                onCycleAspectRatio = {
                    val entries = AspectRatioPreset.entries
                    val next = entries[(entries.indexOf(project.aspectRatio) + 1) % entries.size]
                    viewModel.setAspectRatio(next)
                },
                onOpenProjects = { showProjectsSheet = true },
                onCleanReset = { viewModel.resetCleanNewProject() },
                onExportClick = { showExportOptions = true }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = StudioSurface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                val tabs = listOf(
                    StudioTab.AI_BRAIN to Icons.Default.Psychology,
                    StudioTab.AUDIO_SYNC to Icons.Default.GraphicEq,
                    StudioTab.TIMELINE to Icons.Default.Timeline,
                    StudioTab.LIVE_GPS to Icons.Default.MyLocation
                )
                tabs.forEach { (tab, icon) ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StudioObsidian,
                            selectedTextColor = TelemetryCyan,
                            indicatorColor = TelemetryCyan,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name}")
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 700.dp

            Column(modifier = Modifier.fillMaxSize()) {
                QuickLocationSearchBar(
                    query = searchQuery,
                    results = searchResults,
                    isSearchingOnline = isSearchingOnline,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    onClear = { viewModel.clearSearch() },
                    onSearchOnline = { viewModel.searchOnlinePlaces() },
                    onJumpToPlace = { viewModel.jumpToSearchedPlace(it) },
                    onAddFlyScene = { viewModel.addPlaceScene(it, asCountryHighlight = false) },
                    onAddCountryScene = { viewModel.addPlaceScene(it, asCountryHighlight = true) }
                )

                if (isWide) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        Column(
                            modifier = Modifier.weight(1.1f).fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                MapPreviewViewport(
                                    project = project,
                                    renderer = viewModel.renderer,
                                    tileVersion = tileVersion,
                                    currentTimeMs = currentTimeMs,
                                    isPlaying = isPlaying,
                                    manualCamera = manualCamera,
                                    previewInteractionMode = previewInteractionMode,
                                    dragLabelTarget = dragLabelTarget,
                                    canUndo = canUndo,
                                    canRedo = canRedo,
                                    isRecordingMotion = isRecordingMotion,
                                    recordingElapsedMs = recordingElapsedMs,
                                    recordedReadyClipId = recordedReadyClipId,
                                    onUndo = { viewModel.undoLastCommand() },
                                    onRedo = { viewModel.redoLastCommand() },
                                    onSetInteractionMode = { viewModel.setPreviewInteractionMode(it) },
                                    onSetDragTarget = { viewModel.setDragLabelTarget(it) },
                                    onDragTargetPick = { x, y -> viewModel.selectDragTargetAt(x, y) },
                                    onTogglePlayPause = { viewModel.togglePlayPause() },
                                    onRestart = { viewModel.seekTo(0L); viewModel.startPlayback() },
                                    onSeekTo = { viewModel.seekTo(it) },
                                    onPanZoom = { dx, dy, zoom, w, h -> viewModel.panAndZoomCamera(dx, dy, zoom, w, h) },
                                    onMapTap = { x, y, w, h -> viewModel.onMapTapAt(x, y, w, h) },
                                    onOverlayDrag = { dx, dy, w, h -> viewModel.onOverlayDrag(dx, dy, w, h) },
                                    onFinishOverlayDrag = { viewModel.finishOverlayDragPersist() },
                                    onResetManualCamera = { viewModel.resetManualCamera() },
                                    onPinCurrentSpot = { viewModel.dropPinAtCurrentManualCamera() },
                                    onStopMotionRecording = { viewModel.stopMotionRecording() },
                                    onCancelMotionRecording = { viewModel.cancelMotionRecording() },
                                    onExportRecordedMp4 = { showExportOptions = true },
                                    onIsolateRecordedClip = { viewModel.isolateRecordedClip(it) },
                                    onDismissRecordedReady = { viewModel.dismissRecordedReadyBanner() },
                                    onAddPhotoPinsClick = { launchPhotoPinPicker() }
                                )
                            }
                            StudioModeSwitcherBar(
                                activeTab = activeTab,
                                isRecordingVoiceover = isRecordingVoiceover,
                                isRecordingMotion = isRecordingMotion,
                                recordingElapsedMs = recordingElapsedMs,
                                onSelectAiMode = { viewModel.selectTab(StudioTab.AI_BRAIN) },
                                onSelectManualMode = { viewModel.selectTab(StudioTab.TIMELINE) },
                                onToggleMotionRecording = { viewModel.toggleMotionRecording() },
                                onSelectVoiceoverMode = { viewModel.selectTab(StudioTab.AUDIO_SYNC) },
                                onOpen4kPhoto = { showImageExportDialog = true }
                            )
                        }
                        Box(modifier = Modifier.weight(0.9f).fillMaxHeight()) {
                            ActiveTabContent(
                                activeTab = activeTab,
                                viewModel = viewModel,
                                promptText = promptText,
                                isListeningVoice = isListeningVoice,
                                isRecordingVoiceover = isRecordingVoiceover,
                                voiceoverElapsedSec = voiceoverElapsedSec,
                                stepByStepMode = stepByStepMode,
                                project = project,
                                decisionReport = decisionReport,
                                adaptiveMemory = adaptiveMemory,
                                currentTimeMs = currentTimeMs,
                                audioBusy = audioBusy,
                                selectedSceneId = selectedSceneId,
                                previewInteractionMode = previewInteractionMode,
                                dragLabelTarget = dragLabelTarget,
                                isSnappingRoad = isSnappingRoad,
                                isGpsTracking = isGpsTracking,
                                gpsStatus = gpsStatus,
                                gpsPoints = gpsPoints,
                                gpsDistanceKm = gpsDistanceKm,
                                onVoiceClick = {
                                    pendingMicForVoiceover = false
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) startVoiceRecognition() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onToggleVoiceoverClick = {
                                    pendingMicForVoiceover = true
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) viewModel.toggleVoiceoverRecording() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onUploadAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onOpenPlacePicker = { purpose -> placePickerPurpose = purpose },
                                onOpenTeachDialog = { showTeachDialog = true },
                                onExportBrain = { exportBrainLauncher.launch("geomotion_brain_backup.json") },
                                onImportBrain = { importBrainLauncher.launch(arrayOf("application/json", "text/*")) },
                                onStartGps = {
                                    val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    if (hasLoc) viewModel.locationTracker.startTracking()
                                    else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                },
                                onAddPhotoPinsClick = { launchPhotoPinPicker() },
                                onOpenScriptStoryboard = { showScriptStoryboardDialog = true },
                                onImportSrtClick = {
                                    srtPickerLauncher.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream"))
                                },
                                onPickCutawayImage = { launchCutawayImagePicker() }
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        MapPreviewViewport(
                            project = project,
                            renderer = viewModel.renderer,
                            tileVersion = tileVersion,
                            currentTimeMs = currentTimeMs,
                            isPlaying = isPlaying,
                            manualCamera = manualCamera,
                            previewInteractionMode = previewInteractionMode,
                            dragLabelTarget = dragLabelTarget,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            isRecordingMotion = isRecordingMotion,
                            recordingElapsedMs = recordingElapsedMs,
                            recordedReadyClipId = recordedReadyClipId,
                            onUndo = { viewModel.undoLastCommand() },
                            onRedo = { viewModel.redoLastCommand() },
                            onSetInteractionMode = { viewModel.setPreviewInteractionMode(it) },
                            onSetDragTarget = { viewModel.setDragLabelTarget(it) },
                            onDragTargetPick = { x, y -> viewModel.selectDragTargetAt(x, y) },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onRestart = { viewModel.seekTo(0L); viewModel.startPlayback() },
                            onSeekTo = { viewModel.seekTo(it) },
                            onPanZoom = { dx, dy, zoom, w, h -> viewModel.panAndZoomCamera(dx, dy, zoom, w, h) },
                            onMapTap = { x, y, w, h -> viewModel.onMapTapAt(x, y, w, h) },
                            onOverlayDrag = { dx, dy, w, h -> viewModel.onOverlayDrag(dx, dy, w, h) },
                            onFinishOverlayDrag = { viewModel.finishOverlayDragPersist() },
                            onResetManualCamera = { viewModel.resetManualCamera() },
                            onPinCurrentSpot = { viewModel.dropPinAtCurrentManualCamera() },
                            onStopMotionRecording = { viewModel.stopMotionRecording() },
                            onCancelMotionRecording = { viewModel.cancelMotionRecording() },
                            onExportRecordedMp4 = { showExportOptions = true },
                            onIsolateRecordedClip = { viewModel.isolateRecordedClip(it) },
                            onDismissRecordedReady = { viewModel.dismissRecordedReadyBanner() },
                            onAddPhotoPinsClick = { launchPhotoPinPicker() }
                        )

                        StudioModeSwitcherBar(
                            activeTab = activeTab,
                            isRecordingVoiceover = isRecordingVoiceover,
                            isRecordingMotion = isRecordingMotion,
                            recordingElapsedMs = recordingElapsedMs,
                            onSelectAiMode = { viewModel.selectTab(StudioTab.AI_BRAIN) },
                            onSelectManualMode = { viewModel.selectTab(StudioTab.TIMELINE) },
                            onToggleMotionRecording = { viewModel.toggleMotionRecording() },
                            onSelectVoiceoverMode = { viewModel.selectTab(StudioTab.AUDIO_SYNC) },
                            onOpen4kPhoto = { showImageExportDialog = true }
                        )

                        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            ActiveTabContent(
                                activeTab = activeTab,
                                viewModel = viewModel,
                                promptText = promptText,
                                isListeningVoice = isListeningVoice,
                                isRecordingVoiceover = isRecordingVoiceover,
                                voiceoverElapsedSec = voiceoverElapsedSec,
                                stepByStepMode = stepByStepMode,
                                project = project,
                                decisionReport = decisionReport,
                                adaptiveMemory = adaptiveMemory,
                                currentTimeMs = currentTimeMs,
                                audioBusy = audioBusy,
                                selectedSceneId = selectedSceneId,
                                previewInteractionMode = previewInteractionMode,
                                dragLabelTarget = dragLabelTarget,
                                isSnappingRoad = isSnappingRoad,
                                isGpsTracking = isGpsTracking,
                                gpsStatus = gpsStatus,
                                gpsPoints = gpsPoints,
                                gpsDistanceKm = gpsDistanceKm,
                                onVoiceClick = {
                                    pendingMicForVoiceover = false
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) startVoiceRecognition() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onToggleVoiceoverClick = {
                                    pendingMicForVoiceover = true
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) viewModel.toggleVoiceoverRecording() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onUploadAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onOpenPlacePicker = { purpose -> placePickerPurpose = purpose },
                                onOpenTeachDialog = { showTeachDialog = true },
                                onExportBrain = { exportBrainLauncher.launch("geomotion_brain_backup.json") },
                                onImportBrain = { importBrainLauncher.launch(arrayOf("application/json", "text/*")) },
                                onStartGps = {
                                    val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    if (hasLoc) viewModel.locationTracker.startTracking()
                                    else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                },
                                onAddPhotoPinsClick = { launchPhotoPinPicker() },
                                onOpenScriptStoryboard = { showScriptStoryboardDialog = true },
                                onImportSrtClick = {
                                    srtPickerLauncher.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream"))
                                },
                                onPickCutawayImage = { launchCutawayImagePicker() }
                            )
                        }
                    }
                }
            }
        }
    }

    val activePicker = placePickerPurpose
    if (activePicker != null) {
        val pickerTitle = when (activePicker) {
            PlacePickerPurpose.ADD_PLACE_SCENE -> "Add Place / Route Stop"
            PlacePickerPurpose.ADD_COUNTRY_SCENE -> "Select Country to Highlight"
            PlacePickerPurpose.SET_ORIGIN -> "Select Origin (শুরুর জায়গা)"
            PlacePickerPurpose.SET_DESTINATION -> "Select Destination (গন্তব্য)"
            PlacePickerPurpose.ADD_WAYPOINT -> "Add Road Waypoint (মাঝের পয়েন্ট)"
            PlacePickerPurpose.ADD_EXTRA_COUNTRY -> "Add Country Border Layer"
            PlacePickerPurpose.ADD_COMPARE_COUNTRY -> "Add Country to Compare"
        }
        val asCountry = activePicker in listOf(
            PlacePickerPurpose.ADD_COUNTRY_SCENE,
            PlacePickerPurpose.ADD_EXTRA_COUNTRY,
            PlacePickerPurpose.ADD_COMPARE_COUNTRY
        )
        PlaceSearchSheet(
            title = pickerTitle,
            asCountryHighlight = asCountry,
            extraPlaces = adaptiveMemory.learnedPlaces,
            onDismiss = { placePickerPurpose = null },
            onSelectPlace = { viewModel.applyPlaceFromPicker(activePicker, it) },
            onAddCustomCoordinate = { name, lat, lon ->
                viewModel.addCoordinateScene(name, "Custom Coordinate", lat, lon)
            }
        )
    }

    if (showTeachDialog) {
        val (camLat, camLon) = viewModel.currentCameraCoordinates()
        TeachPlaceDialog(
            learnedPlaces = adaptiveMemory.learnedPlaces,
            learnedRules = adaptiveMemory.learnedRules,
            initialLat = camLat,
            initialLon = camLon,
            onDismiss = { showTeachDialog = false },
            onTeachPlace = { en, bn, al, lat, lon ->
                viewModel.teachCustomPlace(en, bn, al, lat, lon)
            },
            onDeletePlace = { viewModel.deleteLearnedPlace(it) },
            onTeachRule = { phrase, tag ->
                viewModel.teachCustomRule(phrase, tag)
            },
            onDeleteRule = { viewModel.deleteLearnedRule(it) }
        )
    }

    if (showScriptStoryboardDialog) {
        ScriptStoryboardDialog(
            onDismiss = { showScriptStoryboardDialog = false },
            onGenerateStoryboard = { script -> viewModel.applyScriptStoryboard(script) }
        )
    }

    if (showProjectsSheet) {
        ProjectsSheet(
            savedProjects = savedProjects,
            onDismiss = { showProjectsSheet = false },
            onLoadProject = { viewModel.loadProject(it) },
            onDeleteProject = { viewModel.deleteSavedProject(it) },
            onLoadTemplate = { title, places, style, sec ->
                viewModel.createQuickTemplate(title, places, style, sec)
            }
        )
    }

    if (showExportOptions) {
        ExportOptionsDialog(
            project = project,
            onDismiss = { showExportOptions = false },
            onStartExport = { fps, res -> launchBackgroundExport(fps, res) }
        )
    }

    ExportProgressDialog(
        state = exportState,
        onCancelExport = { viewModel.cancelExport() },
        onDismiss = { viewModel.dismissExportDialog() }
    )

    if (showImageExportDialog) {
        val selPlace = project.scenes.firstOrNull { it.id == selectedSceneId }?.placeName
        ImageExportOptionsDialog(
            project = project,
            selectedScenePlace = selPlace,
            manualCamera = manualCamera,
            extraPlaces = adaptiveMemory.learnedPlaces,
            onDismiss = { showImageExportDialog = false },
            onExportImage = { request -> viewModel.exportLocationImage(request) }
        )
    }

    ImageExportProgressDialog(
        state = imageExportState,
        onDismiss = { viewModel.dismissImageExportDialog() }
    )
}

@Composable
private fun StudioModeSwitcherBar(
    activeTab: StudioTab,
    isRecordingVoiceover: Boolean,
    isRecordingMotion: Boolean,
    recordingElapsedMs: Long,
    onSelectAiMode: () -> Unit,
    onSelectManualMode: () -> Unit,
    onToggleMotionRecording: () -> Unit,
    onSelectVoiceoverMode: () -> Unit,
    onOpen4kPhoto: () -> Unit
) {
    Surface(
        color = StudioSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val aiSelected = activeTab == StudioTab.AI_BRAIN && !isRecordingMotion
            val manualSelected = activeTab == StudioTab.TIMELINE && !isRecordingMotion
            val voiceSelected = activeTab == StudioTab.AUDIO_SYNC

            Surface(
                color = if (aiSelected) TelemetryCyan else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (aiSelected) TelemetryCyan else StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clickable { onSelectAiMode() }
                    .testTag("mode_ai_brain_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "AI Brain Auto Mode",
                        tint = if (aiSelected) StudioObsidian else TelemetryCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "AI অটো",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (aiSelected) StudioObsidian else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                color = if (manualSelected) GpsEmerald else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (manualSelected) GpsEmerald else StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clickable { onSelectManualMode() }
                    .testTag("mode_manual_studio_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Manual Effects Studio Mode",
                        tint = if (manualSelected) StudioObsidian else GpsEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ম্যানুয়াল",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (manualSelected) StudioObsidian else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Live Hand-Pan / Zoom Motion Recording Button
            Surface(
                color = if (isRecordingMotion) BeatCoral else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (isRecordingMotion) BeatCoral else BeatCoral.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clickable { onToggleMotionRecording() }
                    .testTag("mode_live_record_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = if (isRecordingMotion) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                        contentDescription = if (isRecordingMotion) "Stop live recording" else "Start live motion recording",
                        tint = if (isRecordingMotion) StudioObsidian else BeatCoral,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isRecordingMotion) formatDurationHms(recordingElapsedMs) else "লাইভ Rec",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isRecordingMotion) StudioObsidian else BeatCoral,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                color = if (isRecordingVoiceover) BeatCoral else if (voiceSelected) RouteAmber else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (voiceSelected || isRecordingVoiceover) RouteAmber else StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(42.dp)
                    .clickable { onSelectVoiceoverMode() }
                    .testTag("mode_voiceover_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Voiceover and Audio",
                        tint = if (voiceSelected || isRecordingVoiceover) StudioObsidian else RouteAmber,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Surface(
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(42.dp)
                    .clickable { onOpen4kPhoto() }
                    .testTag("mode_4k_image_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "4K Location Image Downloader",
                        tint = TelemetryCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "4K",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    projectTitle: String,
    aspectRatio: AspectRatioPreset,
    onCycleAspectRatio: () -> Unit,
    onOpenProjects: () -> Unit,
    onCleanReset: () -> Unit,
    onExportClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onOpenProjects,
                modifier = Modifier.size(40.dp).testTag("projects_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderCopy,
                    contentDescription = "Projects and templates",
                    tint = TelemetryCyan
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GeoMotion",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = projectTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onCleanReset,
                modifier = Modifier.size(38.dp).testTag("clean_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CleaningServices,
                    contentDescription = "New clean project reset",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clickable { onCycleAspectRatio() }
                    .testTag("aspect_ratio_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AspectRatio,
                        contentDescription = "Cycle video aspect ratio",
                        tint = TelemetryCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = aspectRatio.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Button(
                onClick = onExportClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TelemetryCyan,
                    contentColor = StudioObsidian
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(36.dp).testTag("export_mp4_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Export MP4 video",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Export",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ActiveTabContent(
    activeTab: StudioTab,
    viewModel: GeoMotionViewModel,
    promptText: String,
    isListeningVoice: Boolean,
    isRecordingVoiceover: Boolean,
    voiceoverElapsedSec: Int,
    stepByStepMode: Boolean,
    project: com.example.model.VideoProject,
    decisionReport: com.example.model.DecisionReport?,
    adaptiveMemory: AdaptivePreferenceEngine.AdaptiveMemorySnapshot,
    currentTimeMs: Long,
    audioBusy: Boolean,
    selectedSceneId: String?,
    previewInteractionMode: com.example.viewmodel.PreviewInteractionMode,
    dragLabelTarget: DragOverlayTarget,
    isSnappingRoad: Boolean,
    isGpsTracking: Boolean,
    gpsStatus: com.example.engine.LocationTracker.TrackingStatus,
    gpsPoints: List<com.example.model.GpsPoint>,
    gpsDistanceKm: Double,
    onVoiceClick: () -> Unit,
    onToggleVoiceoverClick: () -> Unit,
    onUploadAudio: () -> Unit,
    onOpenPlacePicker: (PlacePickerPurpose) -> Unit,
    onOpenTeachDialog: () -> Unit,
    onExportBrain: () -> Unit,
    onImportBrain: () -> Unit,
    onStartGps: () -> Unit,
    onAddPhotoPinsClick: () -> Unit,
    onOpenScriptStoryboard: () -> Unit,
    onImportSrtClick: () -> Unit,
    onPickCutawayImage: () -> Unit
) {
    when (activeTab) {
        StudioTab.AI_BRAIN -> AiBrainPanel(
            promptText = promptText,
            isListeningVoice = isListeningVoice,
            stepByStepMode = stepByStepMode,
            project = project,
            decisionReport = decisionReport,
            adaptiveMemory = adaptiveMemory,
            onPromptChange = { viewModel.updatePromptText(it) },
            onToggleStepByStep = { viewModel.toggleStepByStepMode() },
            onGenerateClick = { viewModel.generateFromPrompt() },
            onVoiceClick = onVoiceClick,
            onQuickPromptClick = { viewModel.generateFromPrompt(it) },
            onScaleDurationSeconds = { viewModel.scaleTotalDurationSeconds(it) },
            onSelectMapStyle = { viewModel.setMapStyle(it) },
            onOpenTeachDialog = onOpenTeachDialog,
            onExportBrain = onExportBrain,
            onImportBrain = onImportBrain,
            onClearMemory = { viewModel.clearLearnedMemory() },
            onCleanResetProject = { viewModel.resetCleanNewProject() },
            onOpenScriptStoryboard = onOpenScriptStoryboard
        )
        StudioTab.AUDIO_SYNC -> AudioSyncPanel(
            project = project,
            currentTimeMs = currentTimeMs,
            audioBusy = audioBusy,
            builtInPresets = viewModel.audioEngine.builtInPresets,
            onUploadAudioClick = onUploadAudio,
            onSelectBuiltIn = { viewModel.selectBuiltInAudio(it) },
            onToggleBeatSync = { viewModel.toggleBeatSync() },
            onSnapKeyframesToBeats = { viewModel.snapAllScenesToBeatsNow() },
            onMatchDurationToAudio = { viewModel.matchDurationToAudio() },
            onRemoveAudio = { viewModel.removeAudio() },
            onToggleMasterSfx = { viewModel.toggleMasterSfx() },
            onSetMasterSfxVolume = { viewModel.setMasterSfxVolume(it) },
            onSetMusicVolume = { viewModel.setMusicVolume(it) },
            isRecordingVoiceover = isRecordingVoiceover,
            voiceoverElapsedSec = voiceoverElapsedSec,
            onToggleVoiceoverRecording = onToggleVoiceoverClick,
            onSelectAmbientMood = { viewModel.setAmbientSoundMood(it) },
            onToggleAutoDuck = { viewModel.toggleAutoDuckMusic() },
            onToggleSubtitles = { viewModel.toggleShowSubtitles() },
            onImportSrtClick = onImportSrtClick,
            onGenerateSubtitlesFromText = { viewModel.generateSubtitlesFromPlainText(it) },
            onClearSubtitles = { viewModel.clearSubtitles() }
        )
        StudioTab.TIMELINE -> TimelineEditorPanel(
            project = project,
            selectedSceneId = selectedSceneId,
            previewInteractionMode = previewInteractionMode,
            dragLabelTarget = dragLabelTarget,
            isSnappingRoad = isSnappingRoad,
            onSelectScene = { viewModel.selectScene(it) },
            onAddPlaceSceneClick = { asCountry ->
                onOpenPlacePicker(if (asCountry) PlacePickerPurpose.ADD_COUNTRY_SCENE else PlacePickerPurpose.ADD_PLACE_SCENE)
            },
            onAddBlankPauseClick = { viewModel.addBlankPauseScene() },
            onAddTitleCardClick = { viewModel.addTitleCardScene() },
            onUpdateScene = { viewModel.updateScene(it) },
            onSetSceneMinSec = { id, m, s -> viewModel.setSceneDurationMinSec(id, m, s) },
            onDuplicateScene = { viewModel.duplicateScene(it) },
            onDeleteScene = { viewModel.deleteScene(it) },
            onMoveScene = { idx, delta -> viewModel.moveScene(idx, delta) },
            onSetInteractionMode = { viewModel.setPreviewInteractionMode(it) },
            onSetDragTarget = { viewModel.setDragLabelTarget(it) },
            onOpenPickerForScene = onOpenPlacePicker,
            onSnapRealRoad = { viewModel.snapSelectedSceneToRealRoad(it) },
            onCapturePreviewCamera = { viewModel.captureCurrentPreviewCameraToScene(it) },
            onLoadBloc = { scId, blocId -> viewModel.loadAllianceBlocIntoScene(scId, blocId) },
            onApplyStyleToAll = { viewModel.applyStyleAndCameraToAllScenes(it) },
            onSelectRouteStyle = { viewModel.setRouteStyle(it) },
            onToggleRealTiles = { viewModel.toggleRealMapTiles() },
            onToggleGrid = { viewModel.toggleGrid() },
            onToggleCompass = { viewModel.toggleCompass() },
            onToggleHud = { viewModel.toggleHud() },
            onToggleBeatPulse = { viewModel.toggleBeatPulse() },
            onAddPhotoPinsClick = onAddPhotoPinsClick,
            onMovePhotoPinOnMap = { viewModel.movePhotoPinOnMap(it) },
            onAnchorPhotoPinToCamera = { scId, pinId -> viewModel.anchorPhotoPinToCamera(scId, pinId) },
            onDeletePhotoPin = { scId, pinId -> viewModel.deletePhotoPin(scId, pinId) },
            onClearPhotoPins = { viewModel.clearPhotoPins(it) },
            onStartDrawZone = { viewModel.startDrawZoneMode() },
            onUndoLastZonePoint = { viewModel.undoLastZonePoint() },
            onMoveZoneLabel = { viewModel.moveZoneLabelOnMap(it) },
            onAddIconMarker = { viewModel.addIconMarker(it) },
            onMoveIconMarker = { viewModel.moveIconMarkerOnMap(it) },
            onAnchorIconMarker = { scId, markerId -> viewModel.anchorIconMarkerToCamera(scId, markerId) },
            onPickCutawayImage = onPickCutawayImage
        )
        StudioTab.LIVE_GPS -> LiveGpsPanel(
            isTracking = isGpsTracking,
            status = gpsStatus,
            points = gpsPoints,
            totalDistanceKm = gpsDistanceKm,
            onStartTrackingClick = onStartGps,
            onStopTrackingClick = { viewModel.locationTracker.stopTracking() },
            onClearTrackClick = { viewModel.locationTracker.clearTrack() },
            onConvertToVideoClick = { viewModel.convertGpsTrackToVideo() }
        )
    }
}
