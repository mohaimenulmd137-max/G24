package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GeopoliticalBlocsCatalog
import com.example.model.ActionSpeed
import com.example.model.AnimationScene
import com.example.model.CameraFocusMode
import com.example.model.DragOverlayTarget
import com.example.model.EasingCurve
import com.example.model.HighlightStyle
import com.example.model.MapStyle
import com.example.model.SceneType
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.TransitionStyle
import com.example.model.VehicleType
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
fun SceneInspectorTabs(
    scene: AnimationScene,
    showCoordinatesHud: Boolean,
    showCompass: Boolean,
    previewInteractionMode: PreviewInteractionMode,
    dragLabelTarget: DragOverlayTarget,
    isSnappingRoad: Boolean,
    onUpdateScene: (AnimationScene) -> Unit,
    onToggleHud: () -> Unit,
    onToggleCompass: () -> Unit,
    onSetSceneMinSec: (sceneId: String, minutes: Int, seconds: Int) -> Unit,
    onSetInteractionMode: (PreviewInteractionMode) -> Unit,
    onSetDragTarget: (DragOverlayTarget) -> Unit,
    onOpenPicker: (PlacePickerPurpose) -> Unit,
    onSnapRealRoad: () -> Unit,
    onCapturePreviewCamera: () -> Unit,
    onLoadBloc: (blocId: String) -> Unit,
    onApplyStyleToAll: () -> Unit
) {
    var activeInspectorTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Route & Road",
        "Time & Cam",
        "Borders",
        "Text & Pos",
        "Compare"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tabs.forEachIndexed { idx, title ->
            FilterChip(
                selected = activeInspectorTab == idx,
                onClick = { activeInspectorTab = idx },
                label = { Text(title, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TelemetryCyan,
                    selectedLabelColor = StudioObsidian
                ),
                modifier = Modifier.testTag("inspector_tab_$idx")
            )
        }
    }

    HorizontalDivider(color = StrokeSubtle)

    when (activeInspectorTab) {
        0 -> RouteAndRoadTab(
            scene = scene,
            previewInteractionMode = previewInteractionMode,
            isSnappingRoad = isSnappingRoad,
            onUpdateScene = onUpdateScene,
            onSetInteractionMode = onSetInteractionMode,
            onOpenPicker = onOpenPicker,
            onSnapRealRoad = onSnapRealRoad
        )
        1 -> TimeAndCameraTab(
            scene = scene,
            onUpdateScene = onUpdateScene,
            onSetSceneMinSec = onSetSceneMinSec,
            onCapturePreviewCamera = onCapturePreviewCamera
        )
        2 -> BordersAndBlocsTab(
            scene = scene,
            onUpdateScene = onUpdateScene,
            onOpenPicker = onOpenPicker,
            onLoadBloc = onLoadBloc,
            onMoveCountryOnMap = { idx, name ->
                onSetDragTarget(DragOverlayTarget.CountryLayer(idx, name))
                onSetInteractionMode(PreviewInteractionMode.DRAG_LABEL)
                activeInspectorTab = 3
            }
        )
        3 -> SceneTextAndPositionTab(
            scene = scene,
            showCoordinatesHud = showCoordinatesHud,
            showCompass = showCompass,
            previewInteractionMode = previewInteractionMode,
            dragLabelTarget = dragLabelTarget,
            onUpdateScene = onUpdateScene,
            onToggleHud = onToggleHud,
            onToggleCompass = onToggleCompass,
            onSetInteractionMode = onSetInteractionMode,
            onSetDragTarget = onSetDragTarget
        )
        4 -> SceneCompareAndTacticalTab(
            scene = scene,
            onUpdateScene = onUpdateScene,
            onOpenPicker = onOpenPicker,
            onMoveTargetOnMap = { target ->
                onSetDragTarget(target)
                onSetInteractionMode(PreviewInteractionMode.DRAG_LABEL)
            }
        )
    }

    HorizontalDivider(color = StrokeSubtle)

    OutlinedButton(
        onClick = onApplyStyleToAll,
        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
        modifier = Modifier.fillMaxWidth().testTag("apply_to_all_clips_button")
    ) {
        Icon(Icons.Default.DoneAll, "Apply style to all clips", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Apply Style, Size & Camera to All Clips (সব ক্লিপে প্রয়োগ)")
    }
}

@Composable
private fun RouteAndRoadTab(
    scene: AnimationScene,
    previewInteractionMode: PreviewInteractionMode,
    isSnappingRoad: Boolean,
    onUpdateScene: (AnimationScene) -> Unit,
    onSetInteractionMode: (PreviewInteractionMode) -> Unit,
    onOpenPicker: (PlacePickerPurpose) -> Unit,
    onSnapRealRoad: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // From (Origin) -> To (Destination)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = StudioObsidian,
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("From (শুরুর দেশ/স্থান)", style = MaterialTheme.typography.labelSmall, color = RouteAmber)
                    Text(scene.originName ?: "Auto (Previous Clip)", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    Row {
                        TextButton(onClick = { onOpenPicker(PlacePickerPurpose.SET_ORIGIN) }) { Text("Pick") }
                        if (scene.originLat != null) {
                            TextButton(
                                onClick = { onUpdateScene(scene.copy(originName = null, originLat = null, originLon = null)) }
                            ) { Text("Clear", color = BeatCoral) }
                        }
                    }
                }
            }

            Surface(
                color = StudioObsidian,
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("To (গন্তব্য)", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                    Text(scene.placeName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    TextButton(onClick = { onOpenPicker(PlacePickerPurpose.SET_DESTINATION) }) {
                        Icon(Icons.Default.EditLocationAlt, "Change target", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Change")
                    }
                }
            }
        }

        // Custom Travel Road Waypoints & Real-Road Snapping
        Surface(
            color = StudioObsidian,
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Road Waypoints (${scene.routeWaypoints.size} pts)", style = MaterialTheme.typography.titleSmall)
                    if (scene.routeWaypoints.isNotEmpty()) {
                        TextButton(onClick = { onUpdateScene(scene.copy(routeWaypoints = emptyList())) }) {
                            Text("Clear Road", color = BeatCoral)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isDraw = previewInteractionMode == PreviewInteractionMode.DRAW_ROAD_WAYPOINTS
                    FilledTonalButton(
                        onClick = {
                            onSetInteractionMode(
                                if (isDraw) PreviewInteractionMode.CAMERA else PreviewInteractionMode.DRAW_ROAD_WAYPOINTS
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("toggle_draw_road_mode")
                    ) {
                        Icon(Icons.Default.AddRoad, "Draw road on map", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isDraw) "Drawing..." else "Tap Map Road", style = MaterialTheme.typography.labelSmall)
                    }

                    FilledTonalButton(
                        onClick = onSnapRealRoad,
                        enabled = !isSnappingRoad,
                        modifier = Modifier.weight(1f).testTag("snap_real_road_button")
                    ) {
                        if (isSnappingRoad) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.AutoFixHigh, "Snap to driving highway", modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Snap Road", style = MaterialTheme.typography.labelSmall)
                    }

                    OutlinedButton(
                        onClick = { onOpenPicker(PlacePickerPurpose.ADD_WAYPOINT) },
                        border = BorderStroke(1.dp, StrokeSubtle)
                    ) {
                        Icon(Icons.Default.Add, "Add via stop", modifier = Modifier.size(15.dp))
                        Text("Via", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (scene.routeWaypoints.isNotEmpty() && scene.routeWaypoints.size <= 10) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        scene.routeWaypoints.forEachIndexed { idx, wp ->
                            FilterChip(
                                selected = true,
                                onClick = {
                                    val updated = scene.routeWaypoints.filterIndexed { i, _ -> i != idx }
                                    onUpdateScene(scene.copy(routeWaypoints = updated))
                                },
                                trailingIcon = { Icon(Icons.Default.Close, "Remove point", modifier = Modifier.size(12.dp)) },
                                label = { Text(wp.name.ifBlank { "#${idx + 1}" }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        Text("Vehicle / Object (গাড়ি / বিমান / সেনাবাহিনী)", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VehicleType.entries.forEach { vType ->
                FilterChip(
                    selected = scene.vehicleType == vType,
                    onClick = { onUpdateScene(scene.copy(vehicleType = vType)) },
                    label = { Text("${vType.displayName} (${vType.bengaliName})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RouteAmber,
                        selectedLabelColor = StudioObsidian
                    )
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Vehicle / Marker Size (আকার)", style = MaterialTheme.typography.bodyMedium)
            Text("${"%.2f".format(scene.iconScale)}x", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.iconScale.coerceIn(0.5f, 2.5f),
            onValueChange = { onUpdateScene(scene.copy(iconScale = it)) },
            valueRange = 0.5f..2.5f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrailLineStyle.entries.forEach { ls ->
                FilterChip(
                    selected = scene.trailLineStyle == ls,
                    onClick = { onUpdateScene(scene.copy(trailLineStyle = ls)) },
                    label = { Text(ls.displayName) }
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrailDirection.entries.forEach { dir ->
                FilterChip(
                    selected = scene.trailDirection == dir,
                    onClick = { onUpdateScene(scene.copy(trailDirection = dir)) },
                    label = { Text(dir.displayName) }
                )
            }
            ActionSpeed.entries.forEach { sp ->
                FilterChip(
                    selected = scene.actionSpeed == sp,
                    onClick = { onUpdateScene(scene.copy(actionSpeed = sp)) },
                    label = { Text(sp.displayName) }
                )
            }
        }

        InspectorToggleRow("Show Route Distance Badge (km)", scene.showCalloutDistance) {
            onUpdateScene(scene.copy(showCalloutDistance = !scene.showCalloutDistance))
        }
        InspectorToggleRow("Rise From Country Map (ম্যাপ থেকে উঠে হাঁটবে)", scene.emergeOriginFromMap) {
            onUpdateScene(scene.copy(emergeOriginFromMap = !scene.emergeOriginFromMap))
        }
    }
}

@Composable
private fun TimeAndCameraTab(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit,
    onSetSceneMinSec: (sceneId: String, minutes: Int, seconds: Int) -> Unit,
    onCapturePreviewCamera: () -> Unit
) {
    val durSecTotal = (scene.durationMs / 1000L).toInt()
    val curMin = durSecTotal / 60
    val curSec = durSecTotal % 60

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = StudioObsidian,
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Clip Duration (কতক্ষণ থাকবে)", style = MaterialTheme.typography.bodyMedium)
                    Text("${curMin}m ${curSec}s", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClipMinSecStepper(
                        label = "Minutes",
                        value = curMin,
                        onDecrement = { onSetSceneMinSec(scene.id, (curMin - 1).coerceAtLeast(0), curSec) },
                        onIncrement = { onSetSceneMinSec(scene.id, (curMin + 1).coerceAtMost(60), curSec) },
                        modifier = Modifier.weight(1f)
                    )
                    ClipMinSecStepper(
                        label = "Seconds",
                        value = curSec,
                        onDecrement = {
                            val nextSec = if (curSec > 0) curSec - 1 else 0
                            onSetSceneMinSec(scene.id, curMin, nextSec.coerceAtLeast(if (curMin == 0) 1 else 0))
                        },
                        onIncrement = {
                            if (curSec < 59) onSetSceneMinSec(scene.id, curMin, curSec + 1)
                            else onSetSceneMinSec(scene.id, (curMin + 1).coerceAtMost(60), 0)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to 2, 0 to 5, 0 to 10, 0 to 15, 0 to 30, 1 to 0, 5 to 0).forEach { (m, s) ->
                        val lbl = if (m > 0) "${m}m" else "${s}s"
                        FilterChip(selected = curMin == m && curSec == s, onClick = { onSetSceneMinSec(scene.id, m, s) }, label = { Text(lbl) })
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Transition Fly Time", style = MaterialTheme.typography.bodyMedium)
            Text("${"%.1f".format(scene.transitionMs / 1000f)}s", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.transitionMs.toFloat().coerceIn(250f, 6000f),
            onValueChange = { onUpdateScene(scene.copy(transitionMs = it.toLong())) },
            valueRange = 250f..6000f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
        )

        // Manual Action / Missile Launch Delay & Impact Timing Window (shared with Compare tab)
        MissileAndActionTimingSection(scene = scene, onUpdateScene = onUpdateScene)

        FilledTonalButton(onClick = onCapturePreviewCamera, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.CameraAlt, "Save current map view camera", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save Current Preview Zoom & Angle to Clip")
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Map Zoom Level", style = MaterialTheme.typography.bodyMedium)
            Text("Z${"%.1f".format(scene.zoom)}", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.zoom.coerceIn(1.5f, 17f),
            onValueChange = { onUpdateScene(scene.copy(zoom = it)) },
            valueRange = 1.5f..17f
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Camera Rotation (360° Bearing)", style = MaterialTheme.typography.bodyMedium)
            Text("${scene.bearing.toInt()}°", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
        }
        Slider(
            value = scene.bearing.coerceIn(-180f, 180f),
            onValueChange = { onUpdateScene(scene.copy(bearing = it)) },
            valueRange = -180f..180f,
            colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("3D Camera Tilt (থ্রিডি অ্যাঙ্গেল)", style = MaterialTheme.typography.bodyMedium)
            Text("${scene.tiltDegrees.toInt()}°", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.tiltDegrees.coerceIn(0f, 55f),
            onValueChange = { onUpdateScene(scene.copy(tiltDegrees = it)) },
            valueRange = 0f..55f
        )

        InspectorToggleRow("Follow Moving Action Camera", scene.followActionCamera) {
            onUpdateScene(scene.copy(followActionCamera = !scene.followActionCamera))
        }
        InspectorToggleRow("Slow Documentary Zoom Drift (স্লো ড্রিফট)", scene.kenBurnsDrift) {
            onUpdateScene(scene.copy(kenBurnsDrift = !scene.kenBurnsDrift))
        }
        InspectorToggleRow("Cinema Letterbox Frame (সিনেমা ফ্রেম)", scene.cinematicFrame) {
            onUpdateScene(scene.copy(cinematicFrame = !scene.cinematicFrame))
        }

        Text("Camera Framing & Map Style", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CameraFocusMode.entries.forEach { fm ->
                FilterChip(selected = scene.cameraFocusMode == fm, onClick = { onUpdateScene(scene.copy(cameraFocusMode = fm)) }, label = { Text(fm.displayName) })
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EasingCurve.entries.forEach { curve ->
                FilterChip(selected = scene.easingCurve == curve, onClick = { onUpdateScene(scene.copy(easingCurve = curve)) }, label = { Text(curve.displayName) })
            }
            TransitionStyle.entries.forEach { ts ->
                FilterChip(selected = scene.transition == ts, onClick = { onUpdateScene(scene.copy(transition = ts)) }, label = { Text(ts.displayName) })
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = scene.mapStyleOverride == null, onClick = { onUpdateScene(scene.copy(mapStyleOverride = null)) }, label = { Text("Project Style") })
            MapStyle.entries.forEach { st ->
                FilterChip(selected = scene.mapStyleOverride == st, onClick = { onUpdateScene(scene.copy(mapStyleOverride = st)) }, label = { Text(st.displayName) })
            }
        }
    }
}

@Composable
private fun BordersAndBlocsTab(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit,
    onOpenPicker: (PlacePickerPurpose) -> Unit,
    onLoadBloc: (blocId: String) -> Unit,
    onMoveCountryOnMap: (idx: Int, countryName: String) -> Unit
) {
    val inkOptions = listOf(
        null to "Auto",
        0xFFFF3B30.toInt() to "লাল",
        0xFF2979FF.toInt() to "নীল",
        0xFF00E676.toInt() to "সবুজ",
        0xFFFFD600.toInt() to "হলুদ",
        0xFFFF4081.toInt() to "গোলাপি",
        0xFFFF9100.toInt() to "কমলা",
        0xFFFFFFFF.toInt() to "সাদা"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Border Line Thickness (বর্ডারের পুরুত্ব)", style = MaterialTheme.typography.bodyMedium)
            Text("${"%.1f".format(scene.borderWidthPx)}px", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.borderWidthPx.coerceIn(1.5f, 14f),
            onValueChange = { onUpdateScene(scene.copy(borderWidthPx = it)) },
            valueRange = 1.5f..14f
        )

        Text("Primary Border Color", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            inkOptions.forEach { (hex, label) ->
                FilterChip(
                    selected = scene.borderColorHex == hex,
                    onClick = { onUpdateScene(scene.copy(borderColorHex = hex)) },
                    leadingIcon = if (hex != null) {
                        { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(hex))) }
                    } else null,
                    label = { Text(label) }
                )
            }
        }

        if (scene.highlightCountry != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Primary Highlight: ${scene.highlightCountry}", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                TextButton(onClick = { onUpdateScene(scene.copy(highlightCountry = null)) }) {
                    Text("Clear Primary", color = BeatCoral)
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HighlightStyle.entries.forEach { hs ->
                FilterChip(selected = scene.highlightStyle == hs, onClick = { onUpdateScene(scene.copy(highlightStyle = hs)) }, label = { Text(hs.displayName) })
            }
        }

        InspectorToggleRow("Slow Animated Border Draw (আস্তে আঁকবে)", scene.borderDrawSpeedSlow) {
            onUpdateScene(scene.copy(borderDrawSpeedSlow = !scene.borderDrawSpeedSlow))
        }
        InspectorToggleRow("Spotlight Dim Surroundings (বাকিগুলো কালো)", scene.dimSurroundings) {
            onUpdateScene(scene.copy(dimSurroundings = !scene.dimSurroundings))
        }
        InspectorToggleRow("3D Country Pop-Out / Lift (থ্রিডি ভেসে উঠবে)", scene.countryPopOut3D) {
            onUpdateScene(scene.copy(countryPopOut3D = !scene.countryPopOut3D))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Countries (${scene.extraHighlightCountries.size}) — আলাদা সরান/ডিলিট", style = MaterialTheme.typography.titleSmall, color = TelemetryCyan)
            OutlinedButton(
                onClick = { onOpenPicker(PlacePickerPurpose.ADD_EXTRA_COUNTRY) },
                border = BorderStroke(1.dp, StrokeSubtle)
            ) {
                Icon(Icons.Default.Add, "Add country highlight", modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Country")
            }
        }

        scene.extraHighlightCountries.forEachIndexed { idx, layer ->
            Surface(
                color = StudioObsidian,
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(layer.colorHex)))
                            Spacer(Modifier.width(6.dp))
                            Text(layer.labelOverride?.takeIf { it.isNotBlank() } ?: layer.countryName, style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(
                            onClick = {
                                val removedPrimary = if (scene.highlightCountry.equals(layer.countryName, ignoreCase = true)) null else scene.highlightCountry
                                onUpdateScene(
                                    scene.copy(
                                        highlightCountry = removedPrimary,
                                        extraHighlightCountries = scene.extraHighlightCountries.filterIndexed { i, _ -> i != idx }
                                    )
                                )
                            },
                            modifier = Modifier.size(34.dp).testTag("delete_country_layer_$idx")
                        ) {
                            Icon(Icons.Default.Close, "Remove ${layer.countryName}", tint = BeatCoral, modifier = Modifier.size(16.dp))
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = true,
                            onClick = {
                                val nextColor = when (layer.colorHex) {
                                    0xFFFF3B30.toInt() -> 0xFF2979FF.toInt()
                                    0xFF2979FF.toInt() -> 0xFF00E676.toInt()
                                    0xFF00E676.toInt() -> 0xFFFFD600.toInt()
                                    0xFFFFD600.toInt() -> 0xFFFF9100.toInt()
                                    0xFFFF9100.toInt() -> 0xFFE040FB.toInt()
                                    else -> 0xFFFF3B30.toInt()
                                }
                                val updated = scene.extraHighlightCountries.mapIndexed { i, it ->
                                    if (i == idx) it.copy(colorHex = nextColor) else it
                                }
                                onUpdateScene(scene.copy(extraHighlightCountries = updated))
                            },
                            label = { Text("Color", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = layer.showBorder,
                            onClick = {
                                val updated = scene.extraHighlightCountries.mapIndexed { i, it ->
                                    if (i == idx) it.copy(showBorder = !it.showBorder) else it
                                }
                                onUpdateScene(scene.copy(extraHighlightCountries = updated))
                            },
                            label = { Text("Border", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = layer.showLabel,
                            onClick = {
                                val updated = scene.extraHighlightCountries.mapIndexed { i, it ->
                                    if (i == idx) it.copy(showLabel = !it.showLabel) else it
                                }
                                onUpdateScene(scene.copy(extraHighlightCountries = updated))
                            },
                            label = { Text("Label", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = layer.showLabelBoxBg,
                            onClick = {
                                val updated = scene.extraHighlightCountries.mapIndexed { i, it ->
                                    if (i == idx) it.copy(showLabelBoxBg = !it.showLabelBoxBg) else it
                                }
                                onUpdateScene(scene.copy(extraHighlightCountries = updated))
                            },
                            label = { Text("Box", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onMoveCountryOnMap(idx, layer.countryName) },
                            leadingIcon = { Icon(Icons.Default.OpenWith, "Move ${layer.countryName}", modifier = Modifier.size(13.dp)) },
                            label = { Text("Move/Edit", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        Text("Load Alliance Bloc (এক ক্লিকে জোটের দেশ)", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GeopoliticalBlocsCatalog.allBlocs.take(8).forEach { bloc ->
                FilterChip(
                    selected = scene.blocBadgeTitle == bloc.displayNameBn,
                    onClick = { onLoadBloc(bloc.id) },
                    label = { Text(bloc.displayNameEn) }
                )
            }
        }
    }
}

@Composable
private fun ClipMinSecStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        border = BorderStroke(1.dp, StrokeSubtle),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Remove, "Decrease $label", modifier = Modifier.size(16.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$value", style = MaterialTheme.typography.titleSmall, color = TelemetryCyan)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onIncrement, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Add, "Increase $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}
