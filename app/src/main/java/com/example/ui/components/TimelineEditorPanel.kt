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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.MapKeyframe
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.TransitionStyle
import com.example.model.VideoProject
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
    selectedKeyframeId: String?,
    onSelectKeyframe: (String) -> Unit,
    onAddPlaceClick: () -> Unit,
    onUpdateKeyframe: (MapKeyframe) -> Unit,
    onDeleteKeyframe: (String) -> Unit,
    onMoveKeyframe: (Int, Int) -> Unit,
    onSelectMapStyle: (MapStyle) -> Unit,
    onSelectRouteStyle: (RouteStyle) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleCompass: () -> Unit,
    onToggleHud: () -> Unit,
    onToggleBeatPulse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIdx = project.keyframes.indexOfFirst { it.id == selectedKeyframeId }
    val selectedKf = project.keyframes.getOrNull(selectedIdx)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Keyframe Strip Header + Add Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Keyframes (${project.keyframes.size} stops)",
                style = MaterialTheme.typography.titleSmall
            )
            Button(
                onClick = onAddPlaceClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TelemetryCyan,
                    contentColor = StudioObsidian
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(40.dp).testTag("add_place_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AddLocationAlt,
                    contentDescription = "Add new place keyframe",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Add Place", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Horizontal Keyframe Timeline Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            project.keyframes.forEachIndexed { idx, kf ->
                val isSelected = kf.id == selectedKeyframeId
                Surface(
                    color = if (isSelected) StudioSurfaceElevated else StudioSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) TelemetryCyan else StrokeSubtle
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onSelectKeyframe(kf.id) }
                        .testTag("keyframe_chip_$idx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = kf.placeName,
                            tint = if (isSelected) TelemetryCyan else RouteAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "${idx + 1}. ${kf.placeName}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                text = "@ ${"%.1f".format(kf.timeMs / 1000f)}s • Z${kf.zoom.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Selected Keyframe Full Customization Inspector
        if (selectedKf != null) {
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
                            text = "Edit Stop #${selectedIdx + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TelemetryCyan
                        )
                        Row {
                            IconButton(
                                onClick = { onMoveKeyframe(selectedIdx, -1) },
                                enabled = selectedIdx > 0,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Move earlier")
                            }
                            IconButton(
                                onClick = { onMoveKeyframe(selectedIdx, 1) },
                                enabled = selectedIdx < project.keyframes.lastIndex,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, "Move later")
                            }
                            IconButton(
                                onClick = { onDeleteKeyframe(selectedKf.id) },
                                enabled = project.keyframes.size > 1,
                                modifier = Modifier.size(44.dp).testTag("delete_keyframe_button")
                            ) {
                                Icon(Icons.Default.Delete, "Delete stop", tint = BeatCoral)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = selectedKf.placeName,
                        onValueChange = { onUpdateKeyframe(selectedKf.copy(placeName = it)) },
                        label = { Text("Label Title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TelemetryCyan,
                            unfocusedBorderColor = StrokeSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = selectedKf.subtitle,
                        onValueChange = { onUpdateKeyframe(selectedKf.copy(subtitle = it)) },
                        label = { Text("Subtitle / Country Tag") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TelemetryCyan,
                            unfocusedBorderColor = StrokeSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Zoom Depth
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Camera Zoom", style = MaterialTheme.typography.bodyMedium)
                        Text("${"%.1f".format(selectedKf.zoom)}x", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                    }
                    Slider(
                        value = selectedKf.zoom.coerceIn(2f, 24f),
                        onValueChange = { onUpdateKeyframe(selectedKf.copy(zoom = it)) },
                        valueRange = 2f..24f,
                        colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                    )

                    // Camera Bearing / Rotation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Camera Orbit Rotation", style = MaterialTheme.typography.bodyMedium)
                        Text("${selectedKf.bearing.toInt()}°", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                    }
                    Slider(
                        value = selectedKf.bearing.coerceIn(-90f, 90f),
                        onValueChange = { onUpdateKeyframe(selectedKf.copy(bearing = it)) },
                        valueRange = -90f..90f,
                        colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
                    )

                    // Transition Curve
                    Text("Camera Transition", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransitionStyle.entries.forEach { tStyle ->
                            FilterChip(
                                selected = selectedKf.transition == tStyle,
                                onClick = { onUpdateKeyframe(selectedKf.copy(transition = tStyle)) },
                                label = { Text(tStyle.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TelemetryCyan,
                                    selectedLabelColor = StudioObsidian
                                )
                            )
                        }
                    }

                    // Marker Pin Style
                    Text("Pin Marker Style", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarkerStyle.entries.forEach { mStyle ->
                            FilterChip(
                                selected = selectedKf.markerStyle == mStyle,
                                onClick = { onUpdateKeyframe(selectedKf.copy(markerStyle = mStyle)) },
                                label = { Text(mStyle.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RouteAmber,
                                    selectedLabelColor = StudioObsidian
                                )
                            )
                        }
                    }
                }
            }
        }

        // Global Map & Route & HUD Customization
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
                    Text("Route & Overlay Layers", style = MaterialTheme.typography.titleSmall)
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

                HudToggleRow("Latitude / Longitude Grid", project.showGrid, onToggleGrid)
                HudToggleRow("Rotating Compass Rose", project.showCompass, onToggleCompass)
                HudToggleRow("Live Coordinates & Timecode HUD", project.showCoordinatesHud, onToggleHud)
                HudToggleRow("Audio Beat Pulse Glow", project.showBeatPulse, onToggleBeatPulse)
            }
        }

        Spacer(Modifier.height(16.dp))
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
