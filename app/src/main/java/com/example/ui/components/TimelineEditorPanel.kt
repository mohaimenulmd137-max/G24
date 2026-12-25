package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AnimationScene
import com.example.model.DocumentaryIconType
import com.example.model.DragOverlayTarget
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.PlacePickerPurpose
import com.example.viewmodel.PreviewInteractionMode

@Composable
fun TimelineEditorPanel(
    project: VideoProject,
    selectedSceneId: String?,
    previewInteractionMode: PreviewInteractionMode,
    dragLabelTarget: DragOverlayTarget,
    isSnappingRoad: Boolean,
    onSelectScene: (String) -> Unit,
    onAddPlaceSceneClick: (asCountryHighlight: Boolean) -> Unit,
    onAddBlankPauseClick: () -> Unit,
    onAddTitleCardClick: () -> Unit,
    onUpdateScene: (AnimationScene) -> Unit,
    onSetSceneMinSec: (sceneId: String, minutes: Int, seconds: Int) -> Unit,
    onDuplicateScene: (String) -> Unit,
    onDeleteScene: (String) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onSetInteractionMode: (PreviewInteractionMode) -> Unit,
    onSetDragTarget: (DragOverlayTarget) -> Unit,
    onOpenPickerForScene: (PlacePickerPurpose) -> Unit,
    onSnapRealRoad: (String) -> Unit,
    onCapturePreviewCamera: (String) -> Unit,
    onLoadBloc: (String, String) -> Unit,
    onApplyStyleToAll: (String) -> Unit,
    onSelectRouteStyle: (RouteStyle) -> Unit,
    onToggleRealTiles: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleCompass: () -> Unit,
    onToggleHud: () -> Unit,
    onToggleBeatPulse: () -> Unit,
    onAddPhotoPinsClick: () -> Unit = {},
    onMovePhotoPinOnMap: (DragOverlayTarget.PhotoPin) -> Unit = {},
    onAnchorPhotoPinToCamera: (sceneId: String, pinId: String) -> Unit = { _, _ -> },
    onDeletePhotoPin: (sceneId: String, pinId: String) -> Unit = { _, _ -> },
    onClearPhotoPins: (sceneId: String) -> Unit = {},
    onStartDrawZone: () -> Unit = {},
    onUndoLastZonePoint: () -> Unit = {},
    onMoveZoneLabel: (DragOverlayTarget.ZoneLabel) -> Unit = {},
    onAddIconMarker: (DocumentaryIconType) -> Unit = {},
    onMoveIconMarker: (DragOverlayTarget.IconMarker) -> Unit = {},
    onAnchorIconMarker: (sceneId: String, markerId: String) -> Unit = { _, _ -> },
    onPickCutawayImage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedIdx = project.scenes.indexOfFirst { it.id == selectedSceneId }
    val selectedScene = project.scenes.getOrNull(selectedIdx)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Manual Clip Studio (${project.scenes.size} clips)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Total: ${formatDurationHms(project.totalDurationMs)} (Max 1:00:00)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan
                )
            }
        }

        // Sequential Scene Insertion Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { onAddPlaceSceneClick(false) },
                modifier = Modifier.height(42.dp).testTag("add_place_button")
            ) {
                Icon(Icons.Default.AddLocationAlt, "Add Place Scene", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Place / Route", style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = { onAddPlaceSceneClick(true) },
                modifier = Modifier.height(42.dp).testTag("add_country_button")
            ) {
                Icon(Icons.Default.Flag, "Highlight Country", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Country", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onAddBlankPauseClick,
                border = BorderStroke(1.dp, StrokeSubtle),
                modifier = Modifier.height(42.dp).testTag("add_blank_pause_button")
            ) {
                Icon(Icons.Default.PauseCircleOutline, "Add Blank Pause", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Blank/Pause", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onAddTitleCardClick,
                border = BorderStroke(1.dp, StrokeSubtle),
                modifier = Modifier.height(42.dp).testTag("add_title_card_button")
            ) {
                Icon(Icons.Default.Title, "Add Title Card", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Title Card", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Horizontal Sequential Storyboard Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            project.scenes.forEachIndexed { idx, scene ->
                val isSelected = scene.id == selectedSceneId
                val startTime = project.sceneStartTimeMs(idx)
                Surface(
                    color = if (isSelected) StudioSurfaceElevated else StudioSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) TelemetryCyan else StrokeSubtle
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onSelectScene(scene.id) }
                        .testTag("scene_chip_$idx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        val icon = when (scene.sceneType) {
                            SceneType.BLANK_PAUSE -> Icons.Default.VisibilityOff
                            SceneType.TEXT_TITLE_CARD -> Icons.Default.Title
                            SceneType.COUNTRY_HIGHLIGHT -> Icons.Default.Flag
                            SceneType.FREEHAND_RECORDING -> Icons.Default.Videocam
                            else -> Icons.Default.Place
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = scene.placeName,
                            tint = if (isSelected) TelemetryCyan else RouteAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "${idx + 1}. ${scene.placeName}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                text = "${scene.sceneType.displayName} • ${formatDurationHms(scene.durationMs)} (@${formatDurationHms(startTime)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Selected Clip Full Manual Pro Studio Inspector
        if (selectedScene != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Clip #${selectedIdx + 1}: ${selectedScene.placeName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TelemetryCyan,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(
                                onClick = { onMoveScene(selectedIdx, -1) },
                                enabled = selectedIdx > 0,
                                modifier = Modifier.size(38.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Move earlier") }
                            IconButton(
                                onClick = { onMoveScene(selectedIdx, 1) },
                                enabled = selectedIdx < project.scenes.lastIndex,
                                modifier = Modifier.size(38.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Move later") }
                            IconButton(
                                onClick = { onDuplicateScene(selectedScene.id) },
                                modifier = Modifier.size(38.dp)
                            ) { Icon(Icons.Default.ContentCopy, "Duplicate scene") }
                            IconButton(
                                onClick = { onDeleteScene(selectedScene.id) },
                                enabled = project.scenes.size > 1,
                                modifier = Modifier.size(38.dp).testTag("delete_scene_button")
                            ) { Icon(Icons.Default.Delete, "Delete scene", tint = BeatCoral) }
                        }
                    }

                    // Scene Action Type Switcher
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SceneType.entries.forEach { sType ->
                            FilterChip(
                                selected = selectedScene.sceneType == sType,
                                onClick = { onUpdateScene(selectedScene.copy(sceneType = sType)) },
                                label = { Text(sType.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TelemetryCyan,
                                    selectedLabelColor = StudioObsidian
                                )
                            )
                        }
                    }

                    // Unified All-Effects Manual Control Center ("সব ইফেক্ট ম্যানুয়াল কন্ট্রোল")
                    ManualFxMasterDeck(
                        scene = selectedScene,
                        onUpdateScene = onUpdateScene,
                        onAddPhotoPinsClick = onAddPhotoPinsClick,
                        onMovePhotoPinOnMap = onMovePhotoPinOnMap,
                        onAnchorPhotoPinToCamera = { pinId -> onAnchorPhotoPinToCamera(selectedScene.id, pinId) },
                        onDeletePhotoPin = { pinId -> onDeletePhotoPin(selectedScene.id, pinId) },
                        onClearPhotoPins = { onClearPhotoPins(selectedScene.id) },
                        onStartDrawZone = onStartDrawZone,
                        onUndoLastZonePoint = onUndoLastZonePoint,
                        onMoveZoneLabel = onMoveZoneLabel,
                        onAddIconMarker = onAddIconMarker,
                        onMoveIconMarker = onMoveIconMarker,
                        onAnchorIconMarker = { markerId -> onAnchorIconMarker(selectedScene.id, markerId) },
                        onPickCutawayImage = onPickCutawayImage
                    )

                    // 5-Tab Full Manual Inspector (Route & Road | Time & Cam | Borders | Text & Pos | Compare)
                    SceneInspectorTabs(
                        scene = selectedScene,
                        showCoordinatesHud = project.showCoordinatesHud,
                        showCompass = project.showCompass,
                        previewInteractionMode = previewInteractionMode,
                        dragLabelTarget = dragLabelTarget,
                        isSnappingRoad = isSnappingRoad,
                        onUpdateScene = onUpdateScene,
                        onToggleHud = onToggleHud,
                        onToggleCompass = onToggleCompass,
                        onSetSceneMinSec = onSetSceneMinSec,
                        onSetInteractionMode = onSetInteractionMode,
                        onSetDragTarget = onSetDragTarget,
                        onOpenPicker = onOpenPickerForScene,
                        onSnapRealRoad = { onSnapRealRoad(selectedScene.id) },
                        onCapturePreviewCamera = { onCapturePreviewCamera(selectedScene.id) },
                        onLoadBloc = { blocId -> onLoadBloc(selectedScene.id, blocId) },
                        onApplyStyleToAll = { onApplyStyleToAll(selectedScene.id) }
                    )
                }
            }
        }

        // Global Map Layers & Overlays
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, "Global customization", tint = RouteAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Real Map & HUD Overlays", style = MaterialTheme.typography.titleSmall)
                }

                Text("Route Path Style", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RouteStyle.entries.forEach { rStyle ->
                        FilterChip(
                            selected = project.routeStyle == rStyle,
                            onClick = { onSelectRouteStyle(rStyle) },
                            label = { Text(rStyle.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TelemetryCyan,
                                selectedLabelColor = StudioObsidian
                            )
                        )
                    }
                }

                InspectorToggleRow("Real Satellite / Street Map Tiles", project.useRealMapTiles, onToggleRealTiles)
                InspectorToggleRow("Latitude / Longitude Grid", project.showGrid, onToggleGrid)
                InspectorToggleRow("Rotating Compass Rose", project.showCompass, onToggleCompass)
                InspectorToggleRow("Coordinates & HH:MM:SS HUD", project.showCoordinatesHud, onToggleHud)
                InspectorToggleRow("Audio Beat Pulse Glow", project.showBeatPulse, onToggleBeatPulse)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
