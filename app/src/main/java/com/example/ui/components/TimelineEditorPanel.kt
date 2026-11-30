package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AnimationScene
import com.example.model.EasingCurve
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TransitionStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan

@Composable
fun TimelineEditorPanel(
    project: VideoProject,
    selectedSceneId: String?,
    onSelectScene: (String) -> Unit,
    onAddPlaceSceneClick: (asCountryHighlight: Boolean) -> Unit,
    onAddBlankPauseClick: () -> Unit,
    onAddTitleCardClick: () -> Unit,
    onUpdateScene: (AnimationScene) -> Unit,
    onSetSceneMinSec: (sceneId: String, minutes: Int, seconds: Int) -> Unit,
    onDuplicateScene: (String) -> Unit,
    onDeleteScene: (String) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onSelectRouteStyle: (RouteStyle) -> Unit,
    onToggleRealTiles: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleCompass: () -> Unit,
    onToggleHud: () -> Unit,
    onToggleBeatPulse: () -> Unit,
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
        // Sequential Scene Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Scene Sequence (${project.scenes.size} steps)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Total: ${formatDurationHms(project.totalDurationMs)} (Max 1:00:00)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan
                )
            }
        }

        // One-Tap Sequential Scene Insertion Bar ("একটার পর একটা সিন যোগ করুন")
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

        // Selected Scene Inspector
        if (selectedScene != null) {
            val durSecTotal = (selectedScene.durationMs / 1000L).toInt()
            val curMin = durSecTotal / 60
            val curSec = durSecTotal % 60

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
                            text = "Scene #${selectedIdx + 1} Settings",
                            style = MaterialTheme.typography.titleSmall,
                            color = TelemetryCyan
                        )
                        Row {
                            IconButton(
                                onClick = { onMoveScene(selectedIdx, -1) },
                                enabled = selectedIdx > 0,
                                modifier = Modifier.size(40.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Move earlier") }
                            IconButton(
                                onClick = { onMoveScene(selectedIdx, 1) },
                                enabled = selectedIdx < project.scenes.lastIndex,
                                modifier = Modifier.size(40.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Move later") }
                            IconButton(
                                onClick = { onDuplicateScene(selectedScene.id) },
                                modifier = Modifier.size(40.dp)
                            ) { Icon(Icons.Default.ContentCopy, "Duplicate scene") }
                            IconButton(
                                onClick = { onDeleteScene(selectedScene.id) },
                                enabled = project.scenes.size > 1,
                                modifier = Modifier.size(40.dp).testTag("delete_scene_button")
                            ) { Icon(Icons.Default.Delete, "Delete scene", tint = BeatCoral) }
                        }
                    }

                    // Exact Scene Duration (Minutes + Seconds)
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
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Scene Duration (মিনিট ও সেকেন্ড)", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${curMin}m ${curSec}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RouteAmber
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MinSecStepper(
                                    label = "Minutes",
                                    value = curMin,
                                    onDecrement = { onSetSceneMinSec(selectedScene.id, (curMin - 1).coerceAtLeast(0), curSec) },
                                    onIncrement = { onSetSceneMinSec(selectedScene.id, (curMin + 1).coerceAtMost(60), curSec) },
                                    modifier = Modifier.weight(1f)
                                )
                                MinSecStepper(
                                    label = "Seconds",
                                    value = curSec,
                                    onDecrement = {
                                        val nextSec = if (curSec > 0) curSec - 1 else 0
                                        onSetSceneMinSec(selectedScene.id, curMin, nextSec.coerceAtLeast(if (curMin == 0) 1 else 0))
                                    },
                                    onIncrement = {
                                        if (curSec < 59) onSetSceneMinSec(selectedScene.id, curMin, curSec + 1)
                                        else onSetSceneMinSec(selectedScene.id, (curMin + 1).coerceAtMost(60), 0)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Quick timing presets matching e.g. 1s, 2s, 5s, 30s, 5m 2s
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val presets = listOf(
                                    Triple(0, 1, "1s"),
                                    Triple(0, 2, "2s"),
                                    Triple(0, 5, "5s"),
                                    Triple(0, 15, "15s"),
                                    Triple(1, 0, "1m"),
                                    Triple(5, 2, "5m 2s"),
                                    Triple(10, 0, "10m")
                                )
                                presets.forEach { (m, s, lbl) ->
                                    FilterChip(
                                        selected = curMin == m && curSec == s,
                                        onClick = { onSetSceneMinSec(selectedScene.id, m, s) },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }

                    // Scene Action Type Switcher
                    Text("Scene Type (কি দেখাবে)", style = MaterialTheme.typography.bodyMedium)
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

                    if (selectedScene.sceneType != SceneType.BLANK_PAUSE) {
                        OutlinedTextField(
                            value = selectedScene.placeName,
                            onValueChange = { onUpdateScene(selectedScene.copy(placeName = it)) },
                            label = { Text("Label / Title") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TelemetryCyan,
                                unfocusedBorderColor = StrokeSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = selectedScene.subtitle,
                            onValueChange = { onUpdateScene(selectedScene.copy(subtitle = it)) },
                            label = { Text("Subtitle / Description") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TelemetryCyan,
                                unfocusedBorderColor = StrokeSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (selectedScene.sceneType != SceneType.BLANK_PAUSE &&
                        selectedScene.sceneType != SceneType.TEXT_TITLE_CARD
                    ) {
                        // Per-Scene Map Style Override
                        Text("Scene Map Style", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedScene.mapStyleOverride == null,
                                onClick = { onUpdateScene(selectedScene.copy(mapStyleOverride = null)) },
                                label = { Text("Project Default") }
                            )
                            MapStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = selectedScene.mapStyleOverride == style,
                                    onClick = { onUpdateScene(selectedScene.copy(mapStyleOverride = style)) },
                                    label = { Text(style.displayName) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Map Zoom Level", style = MaterialTheme.typography.bodyMedium)
                            Text("Z${"%.1f".format(selectedScene.zoom)}", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                        }
                        Slider(
                            value = selectedScene.zoom.coerceIn(1.5f, 17f),
                            onValueChange = { onUpdateScene(selectedScene.copy(zoom = it)) },
                            valueRange = 1.5f..17f,
                            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Camera Bearing", style = MaterialTheme.typography.bodyMedium)
                            Text("${selectedScene.bearing.toInt()}°", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                        }
                        Slider(
                            value = selectedScene.bearing.coerceIn(-90f, 90f),
                            onValueChange = { onUpdateScene(selectedScene.copy(bearing = it)) },
                            valueRange = -90f..90f,
                            colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("3D Camera Tilt (থ্রিডি অ্যাঙ্গেল)", style = MaterialTheme.typography.bodyMedium)
                            Text("${selectedScene.tiltDegrees.toInt()}°", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                        }
                        Slider(
                            value = selectedScene.tiltDegrees.coerceIn(0f, 55f),
                            onValueChange = { onUpdateScene(selectedScene.copy(tiltDegrees = it)) },
                            valueRange = 0f..55f,
                            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                        )

                        Text("Route Vehicle (গাড়ি / বিমান / জাহাজ)", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VehicleType.entries.forEach { vType ->
                                FilterChip(
                                    selected = selectedScene.vehicleType == vType,
                                    onClick = { onUpdateScene(selectedScene.copy(vehicleType = vType)) },
                                    label = { Text("${vType.displayName} (${vType.bengaliName})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RouteAmber,
                                        selectedLabelColor = StudioObsidian
                                    )
                                )
                            }
                        }

                        Text("Speed Curve (গতির ছন্দ)", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EasingCurve.entries.forEach { curve ->
                                FilterChip(
                                    selected = selectedScene.easingCurve == curve,
                                    onClick = { onUpdateScene(selectedScene.copy(easingCurve = curve)) },
                                    label = { Text(curve.displayName) }
                                )
                            }
                        }

                        Text("Transition Curve", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TransitionStyle.entries.forEach { tStyle ->
                                FilterChip(
                                    selected = selectedScene.transition == tStyle,
                                    onClick = { onUpdateScene(selectedScene.copy(transition = tStyle)) },
                                    label = { Text(tStyle.displayName) }
                                )
                            }
                        }

                        Text("Pin Style", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MarkerStyle.entries.forEach { mStyle ->
                                FilterChip(
                                    selected = selectedScene.markerStyle == mStyle,
                                    onClick = { onUpdateScene(selectedScene.copy(markerStyle = mStyle)) },
                                    label = { Text(mStyle.displayName) }
                                )
                            }
                        }

                        HudToggleRow(
                            label = "Show Route Distance Badge (km)",
                            checked = selectedScene.showCalloutDistance,
                            onToggle = {
                                onUpdateScene(selectedScene.copy(showCalloutDistance = !selectedScene.showCalloutDistance))
                            }
                        )

                        Text("Border / Underline Ink Color (আন্ডারলাইন রঙ)", style = MaterialTheme.typography.bodyMedium)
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
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            inkOptions.forEach { (hex, label) ->
                                val isSel = selectedScene.borderColorHex == hex
                                FilterChip(
                                    selected = isSel,
                                    onClick = { onUpdateScene(selectedScene.copy(borderColorHex = hex)) },
                                    leadingIcon = if (hex != null) {
                                        {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                            )
                                        }
                                    } else null,
                                    label = { Text(label) }
                                )
                            }
                        }

                        HudToggleRow(
                            label = "Slow Animated Border Draw (আস্তে আঁকবে)",
                            checked = selectedScene.borderDrawSpeedSlow,
                            onToggle = {
                                onUpdateScene(selectedScene.copy(borderDrawSpeedSlow = !selectedScene.borderDrawSpeedSlow))
                            }
                        )

                        HudToggleRow(
                            label = "Rise From Country Map (ম্যাপ থেকে উঠে হাঁটবে)",
                            checked = selectedScene.emergeOriginFromMap,
                            onToggle = {
                                onUpdateScene(selectedScene.copy(emergeOriginFromMap = !selectedScene.emergeOriginFromMap))
                            }
                        )

                        HudToggleRow(
                            label = "Ground Crater & Fire Impact (গর্ত ও আগুন)",
                            checked = selectedScene.impactCraterFire,
                            onToggle = {
                                onUpdateScene(selectedScene.copy(impactCraterFire = !selectedScene.impactCraterFire))
                            }
                        )
                    }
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

                HudToggleRow("Real Satellite / Street Map Tiles", project.useRealMapTiles, onToggleRealTiles)
                HudToggleRow("Latitude / Longitude Grid", project.showGrid, onToggleGrid)
                HudToggleRow("Rotating Compass Rose", project.showCompass, onToggleCompass)
                HudToggleRow("Coordinates & HH:MM:SS HUD", project.showCoordinatesHud, onToggleHud)
                HudToggleRow("Audio Beat Pulse Glow", project.showBeatPulse, onToggleBeatPulse)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MinSecStepper(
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

@Composable
private fun HudToggleRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
