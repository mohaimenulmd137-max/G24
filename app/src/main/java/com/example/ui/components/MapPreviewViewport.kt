package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.engine.MapCanvasRenderer
import com.example.model.DragOverlayTarget
import com.example.model.VideoProject
import com.example.model.collectAvailableDragTargets
import com.example.model.formatDurationHms
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.PreviewInteractionMode

@Composable
fun MapPreviewViewport(
    project: VideoProject,
    renderer: MapCanvasRenderer,
    tileVersion: Long,
    currentTimeMs: Long,
    isPlaying: Boolean,
    manualCamera: MapCanvasRenderer.CameraState?,
    previewInteractionMode: PreviewInteractionMode,
    dragLabelTarget: DragOverlayTarget,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSetInteractionMode: (PreviewInteractionMode) -> Unit,
    onSetDragTarget: (DragOverlayTarget) -> Unit,
    onDragTargetPick: (x: Float, y: Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPanZoom: (dx: Float, dy: Float, zoom: Float, width: Float, height: Float) -> Unit,
    onMapTap: (x: Float, y: Float, width: Float, height: Float) -> Unit,
    onOverlayDrag: (dx: Float, dy: Float, width: Float, height: Float) -> Unit,
    onFinishOverlayDrag: () -> Unit,
    onResetManualCamera: () -> Unit,
    onPinCurrentSpot: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioObsidian)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetRatio = project.aspectRatio.ratio
            val containerRatio = maxWidth / maxHeight
            val frameModifier = if (containerRatio > targetRatio) {
                Modifier
                    .height(maxHeight)
                    .aspectRatio(targetRatio)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(targetRatio)
            }

            Box(
                modifier = frameModifier
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        width = if (previewInteractionMode == PreviewInteractionMode.CAMERA) 1.5.dp else 2.dp,
                        color = when (previewInteractionMode) {
                            PreviewInteractionMode.CAMERA -> StrokeSubtle
                            PreviewInteractionMode.DRAW_ROAD_WAYPOINTS -> RouteAmber
                            PreviewInteractionMode.DRAG_LABEL -> TelemetryCyan
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(previewInteractionMode) {
                        when (previewInteractionMode) {
                            PreviewInteractionMode.CAMERA -> {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    onPanZoom(
                                        pan.x,
                                        pan.y,
                                        zoom,
                                        canvasSize.width.toFloat(),
                                        canvasSize.height.toFloat()
                                    )
                                }
                            }
                            PreviewInteractionMode.DRAW_ROAD_WAYPOINTS -> {
                                detectTapGestures { offset ->
                                    onMapTap(
                                        offset.x,
                                        offset.y,
                                        canvasSize.width.toFloat(),
                                        canvasSize.height.toFloat()
                                    )
                                }
                            }
                            PreviewInteractionMode.DRAG_LABEL -> {
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        onDragTargetPick(startOffset.x, startOffset.y)
                                    },
                                    onDragEnd = { onFinishOverlayDrag() },
                                    onDragCancel = { onFinishOverlayDrag() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onOverlayDrag(
                                            dragAmount.x,
                                            dragAmount.y,
                                            canvasSize.width.toFloat(),
                                            canvasSize.height.toFloat()
                                        )
                                    }
                                )
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val tv = tileVersion
                    drawIntoCanvas { canvas ->
                        renderer.renderFrame(
                            canvas = canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            project = project,
                            timeMs = currentTimeMs,
                            manualCameraOverride = manualCamera,
                            isExportMode = false,
                            activeDragTarget = dragLabelTarget,
                            showDragSelectionHighlight = previewInteractionMode == PreviewInteractionMode.DRAG_LABEL
                        )
                    }
                }

                // Interactive Mode Hint Pill
                if (previewInteractionMode != PreviewInteractionMode.CAMERA) {
                    Surface(
                        color = StudioObsidian.copy(alpha = 0.86f),
                        border = BorderStroke(
                            1.dp,
                            if (previewInteractionMode == PreviewInteractionMode.DRAW_ROAD_WAYPOINTS) RouteAmber else TelemetryCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = if (previewInteractionMode == PreviewInteractionMode.DRAW_ROAD_WAYPOINTS) {
                                "Tap map to plot road points • Done -> Camera"
                            } else {
                                "Drag screen to move ${dragLabelTarget.label}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (manualCamera != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onPinCurrentSpot,
                            modifier = Modifier.testTag("pin_manual_spot_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLocationAlt,
                                contentDescription = "Add current map spot as scene",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Add Scene", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = onResetManualCamera,
                            modifier = Modifier.testTag("reset_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Return to timeline camera",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Preview Mode Switcher + Pinned Clearly Visible Undo / Redo Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewInteractionMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        PreviewInteractionMode.CAMERA -> Icons.Default.PanTool
                        PreviewInteractionMode.DRAW_ROAD_WAYPOINTS -> Icons.Default.AddRoad
                        PreviewInteractionMode.DRAG_LABEL -> Icons.Default.OpenWith
                    }
                    FilterChip(
                        selected = previewInteractionMode == mode,
                        onClick = { onSetInteractionMode(mode) },
                        leadingIcon = { Icon(icon, mode.label, modifier = Modifier.size(14.dp)) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (mode == PreviewInteractionMode.DRAW_ROAD_WAYPOINTS) RouteAmber else TelemetryCyan,
                            selectedLabelColor = StudioObsidian
                        ),
                        modifier = Modifier.height(32.dp).testTag("preview_mode_${mode.name}")
                    )
                }
                if (previewInteractionMode == PreviewInteractionMode.DRAG_LABEL) {
                    val activeScene = renderer.findSceneAt(project, currentTimeMs).second
                    val targets = collectAvailableDragTargets(
                        scene = activeScene,
                        showCoordinatesHud = project.showCoordinatesHud,
                        showCompass = project.showCompass
                    )
                    targets.forEach { t ->
                        FilterChip(
                            selected = dragLabelTarget == t,
                            onClick = { onSetDragTarget(t) },
                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
            }

            // Always-Visible Undo & Redo Buttons
            Surface(
                color = if (canUndo) StudioSurfaceElevated else StudioSurface,
                border = BorderStroke(
                    1.dp,
                    if (canUndo) TelemetryCyan.copy(alpha = 0.7f) else StrokeSubtle
                ),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .height(32.dp)
                    .clickable(enabled = canUndo) { onUndo() }
                    .testTag("undo_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo last action",
                        tint = if (canUndo) TelemetryCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Undo",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canUndo) TelemetryCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }

            Surface(
                color = if (canRedo) StudioSurfaceElevated else StudioSurface,
                border = BorderStroke(
                    1.dp,
                    if (canRedo) RouteAmber.copy(alpha = 0.7f) else StrokeSubtle
                ),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .height(32.dp)
                    .clickable(enabled = canRedo) { onRedo() }
                    .testTag("redo_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo last action",
                        tint = if (canRedo) RouteAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Redo",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canRedo) RouteAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StrokeSubtle, RoundedCornerShape(14.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = TelemetryCyan
                    )
                }

                IconButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("restart_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Restart preview",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val duration = project.totalDurationMs.coerceAtLeast(1000L).toFloat()
                Slider(
                    value = currentTimeMs.toFloat().coerceIn(0f, duration),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..duration,
                    colors = SliderDefaults.colors(
                        thumbColor = TelemetryCyan,
                        activeTrackColor = TelemetryCyan,
                        inactiveTrackColor = StudioSurfaceElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timeline_scrubber")
                )

                Spacer(Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    if (project.audioTrack != null && project.beatSyncEnabled) {
                        val cam = renderer.computeCameraAt(project, currentTimeMs)
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (cam.beatEnergy > 0.25f) BeatCoral else Color(0xFF475569)
                                )
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = formatDurationHms(currentTimeMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan
                    )
                    Text(
                        text = "/${formatDurationHms(project.totalDurationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
