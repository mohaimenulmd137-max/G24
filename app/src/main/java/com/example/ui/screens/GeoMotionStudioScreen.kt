package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Timeline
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AspectRatioPreset
import com.example.ui.components.AiBrainPanel
import com.example.ui.components.AudioSyncPanel
import com.example.ui.components.ExportProgressDialog
import com.example.ui.components.LiveGpsPanel
import com.example.ui.components.MapPreviewViewport
import com.example.ui.components.PlaceSearchSheet
import com.example.ui.components.ProjectsSheet
import com.example.ui.components.TimelineEditorPanel
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.GeoMotionViewModel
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
    val selectedKeyframeId by viewModel.selectedKeyframeId.collectAsStateWithLifecycle()
    val manualCamera by viewModel.manualCamera.collectAsStateWithLifecycle()
    val promptText by viewModel.promptText.collectAsStateWithLifecycle()
    val decisionReport by viewModel.decisionReport.collectAsStateWithLifecycle()
    val audioBusy by viewModel.audioBusy.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()

    val isGpsTracking by viewModel.locationTracker.isTracking.collectAsStateWithLifecycle()
    val gpsStatus by viewModel.locationTracker.status.collectAsStateWithLifecycle()
    val gpsPoints by viewModel.locationTracker.points.collectAsStateWithLifecycle()
    val gpsDistanceKm by viewModel.locationTracker.totalDistanceKm.collectAsStateWithLifecycle()

    var showPlaceSearch by remember { mutableStateOf(false) }
    var showProjectsSheet by remember { mutableStateOf(false) }
    var isListeningVoice by remember { mutableStateOf(false) }

    // Back button behavior for secondary tabs
    BackHandler(enabled = activeTab != StudioTab.AI_BRAIN) {
        viewModel.selectTab(StudioTab.AI_BRAIN)
    }

    LaunchedEffect(statusToast) {
        val msg = statusToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusToast()
    }

    // Audio Picker (SAF OpenDocument - zero storage permissions required)
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioUri(uri)
        }
    }

    // Location Permission Launcher for Live GPS Tracking
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.locationTracker.startTracking()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Location permission is needed for real-time GPS tracking.")
            }
        }
    }

    // Speech Recognizer for in-app Voice Input
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    fun startVoiceRecognition() {
        if (speechRecognizer == null) {
            scope.launch {
                snackbarHostState.showSnackbar("Voice input unavailable on this device — type your prompt above!")
            }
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
                scope.launch {
                    snackbarHostState.showSnackbar("Voice capture stopped. Try typing or speaking clearly.")
                }
            }
            override fun onResults(results: Bundle?) {
                isListeningVoice = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    viewModel.generateFromPrompt(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    viewModel.updatePromptText(partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecognition()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is required for voice commands.")
            }
        }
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
                onExportClick = { viewModel.exportMp4() }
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

            if (isWide) {
                // Expanded Tablet / Foldable Side-by-Side Studio Layout
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        MapPreviewViewport(
                            project = project,
                            renderer = viewModel.renderer,
                            currentTimeMs = currentTimeMs,
                            isPlaying = isPlaying,
                            manualCamera = manualCamera,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onRestart = { viewModel.seekTo(0L); viewModel.startPlayback() },
                            onSeekTo = { viewModel.seekTo(it) },
                            onPanZoom = { dx, dy, zoom, w, h -> viewModel.panAndZoomCamera(dx, dy, zoom, w, h) },
                            onResetManualCamera = { viewModel.resetManualCamera() },
                            onPinCurrentSpot = { viewModel.dropPinAtCurrentManualCamera() }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                    ) {
                        ActiveTabContent(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            promptText = promptText,
                            isListeningVoice = isListeningVoice,
                            project = project,
                            decisionReport = decisionReport,
                            currentTimeMs = currentTimeMs,
                            audioBusy = audioBusy,
                            selectedKeyframeId = selectedKeyframeId,
                            isGpsTracking = isGpsTracking,
                            gpsStatus = gpsStatus,
                            gpsPoints = gpsPoints,
                            gpsDistanceKm = gpsDistanceKm,
                            onVoiceClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) startVoiceRecognition()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onUploadAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            onOpenPlaceSearch = { showPlaceSearch = true },
                            onStartGps = {
                                val hasLoc = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasLoc) viewModel.locationTracker.startTracking()
                                else locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        )
                    }
                }
            } else {
                // Handheld Mobile Vertical Studio Layout
                Column(modifier = Modifier.fillMaxSize()) {
                    MapPreviewViewport(
                        project = project,
                        renderer = viewModel.renderer,
                        currentTimeMs = currentTimeMs,
                        isPlaying = isPlaying,
                        manualCamera = manualCamera,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onRestart = { viewModel.seekTo(0L); viewModel.startPlayback() },
                        onSeekTo = { viewModel.seekTo(it) },
                        onPanZoom = { dx, dy, zoom, w, h -> viewModel.panAndZoomCamera(dx, dy, zoom, w, h) },
                        onResetManualCamera = { viewModel.resetManualCamera() },
                        onPinCurrentSpot = { viewModel.dropPinAtCurrentManualCamera() }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        ActiveTabContent(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            promptText = promptText,
                            isListeningVoice = isListeningVoice,
                            project = project,
                            decisionReport = decisionReport,
                            currentTimeMs = currentTimeMs,
                            audioBusy = audioBusy,
                            selectedKeyframeId = selectedKeyframeId,
                            isGpsTracking = isGpsTracking,
                            gpsStatus = gpsStatus,
                            gpsPoints = gpsPoints,
                            gpsDistanceKm = gpsDistanceKm,
                            onVoiceClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) startVoiceRecognition()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onUploadAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            onOpenPlaceSearch = { showPlaceSearch = true },
                            onStartGps = {
                                val hasLoc = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasLoc) viewModel.locationTracker.startTracking()
                                else locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showPlaceSearch) {
        PlaceSearchSheet(
            onDismiss = { showPlaceSearch = false },
            onSelectPlace = { viewModel.addPlaceKeyframe(it) },
            onAddCustomCoordinate = { name, lat, lon ->
                viewModel.addCoordinateKeyframe(name, "Custom Coordinate", lat, lon)
            }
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

    ExportProgressDialog(
        state = exportState,
        onDismiss = { viewModel.dismissExportDialog() }
    )
}

@Composable
private fun StudioTopBar(
    projectTitle: String,
    aspectRatio: AspectRatioPreset,
    onCycleAspectRatio: () -> Unit,
    onOpenProjects: () -> Unit,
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onOpenProjects,
                    modifier = Modifier.size(44.dp).testTag("projects_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderCopy,
                        contentDescription = "Projects and templates",
                        tint = TelemetryCyan
                    )
                }
                Column(modifier = Modifier.padding(end = 6.dp)) {
                    Text(
                        text = "GeoMotion",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = projectTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AspectRatio,
                            contentDescription = "Cycle video aspect ratio",
                            tint = TelemetryCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = aspectRatio.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Button(
                    onClick = onExportClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TelemetryCyan,
                        contentColor = StudioObsidian
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("export_mp4_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Export MP4 video",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Export", style = MaterialTheme.typography.labelMedium)
                }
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
    project: com.example.model.VideoProject,
    decisionReport: com.example.model.DecisionReport?,
    currentTimeMs: Long,
    audioBusy: Boolean,
    selectedKeyframeId: String?,
    isGpsTracking: Boolean,
    gpsStatus: com.example.engine.LocationTracker.TrackingStatus,
    gpsPoints: List<com.example.model.GpsPoint>,
    gpsDistanceKm: Double,
    onVoiceClick: () -> Unit,
    onUploadAudio: () -> Unit,
    onOpenPlaceSearch: () -> Unit,
    onStartGps: () -> Unit
) {
    when (activeTab) {
        StudioTab.AI_BRAIN -> AiBrainPanel(
            promptText = promptText,
            isListeningVoice = isListeningVoice,
            project = project,
            decisionReport = decisionReport,
            onPromptChange = { viewModel.updatePromptText(it) },
            onGenerateClick = { viewModel.generateFromPrompt() },
            onVoiceClick = onVoiceClick,
            onQuickPromptClick = { viewModel.generateFromPrompt(it) },
            onDurationChangeSec = { viewModel.setDurationSeconds(it) },
            onSelectMapStyle = { viewModel.setMapStyle(it) }
        )
        StudioTab.AUDIO_SYNC -> AudioSyncPanel(
            project = project,
            currentTimeMs = currentTimeMs,
            audioBusy = audioBusy,
            builtInPresets = viewModel.audioEngine.builtInPresets,
            onUploadAudioClick = onUploadAudio,
            onSelectBuiltIn = { viewModel.selectBuiltInAudio(it) },
            onToggleBeatSync = { viewModel.toggleBeatSync() },
            onSnapKeyframesToBeats = { viewModel.snapAllKeyframesToBeatsNow() },
            onMatchDurationToAudio = { viewModel.matchDurationToAudio() },
            onRemoveAudio = { viewModel.removeAudio() }
        )
        StudioTab.TIMELINE -> TimelineEditorPanel(
            project = project,
            selectedKeyframeId = selectedKeyframeId,
            onSelectKeyframe = { viewModel.selectKeyframe(it) },
            onAddPlaceClick = onOpenPlaceSearch,
            onUpdateKeyframe = { viewModel.updateKeyframe(it) },
            onDeleteKeyframe = { viewModel.deleteKeyframe(it) },
            onMoveKeyframe = { idx, delta -> viewModel.moveKeyframe(idx, delta) },
            onSelectMapStyle = { viewModel.setMapStyle(it) },
            onSelectRouteStyle = { viewModel.setRouteStyle(it) },
            onToggleGrid = { viewModel.toggleGrid() },
            onToggleCompass = { viewModel.toggleCompass() },
            onToggleHud = { viewModel.toggleHud() },
            onToggleBeatPulse = { viewModel.toggleBeatPulse() }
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
