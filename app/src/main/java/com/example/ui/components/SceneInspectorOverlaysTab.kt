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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StatMetric
import com.example.model.AnimationScene
import com.example.model.LaunchPattern
import com.example.model.MapCalloutOverlay
import com.example.model.MarkerStyle
import com.example.model.RangeRingOverlay
import com.example.model.SceneType
import com.example.model.StatCounterOverlay
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.DragLabelTarget
import com.example.viewmodel.PlacePickerPurpose
import com.example.viewmodel.PreviewInteractionMode

@Composable
internal fun SceneTextAndPositionTab(
    scene: AnimationScene,
    previewInteractionMode: PreviewInteractionMode,
    dragLabelTarget: DragLabelTarget,
    onUpdateScene: (AnimationScene) -> Unit,
    onSetInteractionMode: (PreviewInteractionMode) -> Unit,
    onSetDragTarget: (DragLabelTarget) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = scene.placeName,
            onValueChange = { onUpdateScene(scene.copy(placeName = it)) },
            label = { Text("Main Label / Title (মূল লেখা)") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TelemetryCyan,
                unfocusedBorderColor = StrokeSubtle
            ),
            modifier = Modifier.fillMaxWidth().testTag("scene_label_input")
        )

        OutlinedTextField(
            value = scene.subtitle,
            onValueChange = { onUpdateScene(scene.copy(subtitle = it)) },
            label = { Text("Subtitle / Description") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TelemetryCyan,
                unfocusedBorderColor = StrokeSubtle
            ),
            modifier = Modifier.fillMaxWidth()
        )

        InspectorToggleRow(
            label = "Show Place Label Box (ম্যাপ লেবেল দেখান)",
            checked = scene.showPlaceLabel,
            onToggle = { onUpdateScene(scene.copy(showPlaceLabel = !scene.showPlaceLabel)) }
        )

        // Direct Drag Mode on Preview + Offset Sliders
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
                    Text("Move Any Text (যেকোনো জায়গায় বসান)", style = MaterialTheme.typography.titleSmall)
                    val isDragging = previewInteractionMode == PreviewInteractionMode.DRAG_LABEL
                    FilterChip(
                        selected = isDragging,
                        onClick = {
                            onSetInteractionMode(
                                if (isDragging) PreviewInteractionMode.CAMERA else PreviewInteractionMode.DRAG_LABEL
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.OpenWith, "Drag on map", modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isDragging) "Done Moving" else "Drag on Map") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TelemetryCyan,
                            selectedLabelColor = StudioObsidian
                        ),
                        modifier = Modifier.testTag("toggle_drag_label_mode")
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DragLabelTarget.entries.forEach { target ->
                        FilterChip(
                            selected = dragLabelTarget == target,
                            onClick = { onSetDragTarget(target) },
                            label = { Text(target.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                val (curX, curY) = when (dragLabelTarget) {
                    DragLabelTarget.PLACE_LABEL -> scene.labelOffsetX to scene.labelOffsetY
                    DragLabelTarget.CALLOUT -> (scene.calloutOverlay?.offsetX ?: 0f) to (scene.calloutOverlay?.offsetY ?: 0f)
                    DragLabelTarget.HOOK_TITLE -> scene.hookOffsetX to scene.hookOffsetY
                    DragLabelTarget.LOWER_THIRD -> scene.lowerThirdOffsetX to scene.lowerThirdOffsetY
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("X: ${(curX * 100).toInt()}% • Y: ${(curY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                    TextButton(
                        onClick = {
                            val reset = when (dragLabelTarget) {
                                DragLabelTarget.PLACE_LABEL -> scene.copy(labelOffsetX = 0f, labelOffsetY = 0f)
                                DragLabelTarget.CALLOUT -> scene.copy(calloutOverlay = scene.calloutOverlay?.copy(offsetX = 0f, offsetY = 0f))
                                DragLabelTarget.HOOK_TITLE -> scene.copy(hookOffsetX = 0f, hookOffsetY = 0f)
                                DragLabelTarget.LOWER_THIRD -> scene.copy(lowerThirdOffsetX = 0f, lowerThirdOffsetY = 0f)
                            }
                            onUpdateScene(reset)
                        }
                    ) {
                        Icon(Icons.Default.Refresh, "Reset position", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset Pos")
                    }
                }

                Slider(
                    value = curX.coerceIn(-0.6f, 0.6f),
                    onValueChange = { nx ->
                        val next = when (dragLabelTarget) {
                            DragLabelTarget.PLACE_LABEL -> scene.copy(labelOffsetX = nx)
                            DragLabelTarget.CALLOUT -> scene.copy(calloutOverlay = scene.calloutOverlay?.copy(offsetX = nx))
                            DragLabelTarget.HOOK_TITLE -> scene.copy(hookOffsetX = nx)
                            DragLabelTarget.LOWER_THIRD -> scene.copy(lowerThirdOffsetX = nx)
                        }
                        onUpdateScene(next)
                    },
                    valueRange = -0.6f..0.6f,
                    colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                )

                Slider(
                    value = curY.coerceIn(-0.6f, 0.6f),
                    onValueChange = { ny ->
                        val next = when (dragLabelTarget) {
                            DragLabelTarget.PLACE_LABEL -> scene.copy(labelOffsetY = ny)
                            DragLabelTarget.CALLOUT -> scene.copy(calloutOverlay = scene.calloutOverlay?.copy(offsetY = ny))
                            DragLabelTarget.HOOK_TITLE -> scene.copy(hookOffsetY = ny)
                            DragLabelTarget.LOWER_THIRD -> scene.copy(lowerThirdOffsetY = ny)
                        }
                        onUpdateScene(next)
                    },
                    valueRange = -0.6f..0.6f,
                    colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
                )
            }
        }

        // Label Size & Color
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Text Size Scale (লেখার সাইজ)", style = MaterialTheme.typography.bodyMedium)
            Text("${"%.2f".format(scene.labelScale)}x", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.labelScale.coerceIn(0.6f, 2.2f),
            onValueChange = { onUpdateScene(scene.copy(labelScale = it)) },
            valueRange = 0.6f..2.2f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
        )

        Text("Label Text Color", style = MaterialTheme.typography.bodyMedium)
        val textColors = listOf(
            null to "Theme",
            0xFFFFFFFF.toInt() to "সাদা",
            0xFFFFD600.toInt() to "হলুদ",
            0xFF00E5FF.toInt() to "সায়ান",
            0xFFFF3B30.toInt() to "লাল",
            0xFF00E676.toInt() to "সবুজ",
            0xFFFF9100.toInt() to "কমলা"
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            textColors.forEach { (hex, lbl) ->
                FilterChip(
                    selected = scene.labelColorHex == hex,
                    onClick = { onUpdateScene(scene.copy(labelColorHex = hex)) },
                    leadingIcon = if (hex != null) {
                        { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(hex))) }
                    } else null,
                    label = { Text(lbl) }
                )
            }
        }

        // Pin Style & Count
        Text("Pin Style & Count (${scene.pinCount})", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MarkerStyle.entries.forEach { mStyle ->
                FilterChip(
                    selected = scene.markerStyle == mStyle,
                    onClick = { onUpdateScene(scene.copy(markerStyle = mStyle)) },
                    label = { Text(mStyle.displayName) }
                )
            }
        }
        Slider(
            value = scene.pinCount.toFloat().coerceIn(1f, 6f),
            onValueChange = { onUpdateScene(scene.copy(pinCount = it.toInt().coerceIn(1, 6))) },
            valueRange = 1f..6f,
            steps = 4,
            colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
        )

        // Hook, Lower-Third, Callout & Year Ticker Text Editors
        OutlinedTextField(
            value = scene.hookTitleText ?: "",
            onValueChange = { onUpdateScene(scene.copy(hookTitleText = it.ifBlank { null })) },
            label = { Text("Top Hook Banner Text (হুক শিরোনাম)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = scene.lowerThirdText ?: "",
            onValueChange = { onUpdateScene(scene.copy(lowerThirdText = it.ifBlank { null })) },
            label = { Text("Bottom Lower-Third Caption (সাব-টাইটেল)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = scene.calloutOverlay?.text ?: "",
            onValueChange = { txt ->
                if (txt.isBlank()) {
                    onUpdateScene(scene.copy(calloutOverlay = null))
                } else {
                    val cur = scene.calloutOverlay ?: MapCalloutOverlay(text = txt)
                    onUpdateScene(scene.copy(calloutOverlay = cur.copy(text = txt)))
                }
            },
            label = { Text("Arrow Callout Badge (তীর চিহ্নিত লেখা)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (scene.calloutOverlay != null) {
            InspectorToggleRow(
                label = "Alert / Danger Pulse Style (সতর্কতা বর্ডার)",
                checked = scene.calloutOverlay.isAlert,
                onToggle = {
                    onUpdateScene(scene.copy(calloutOverlay = scene.calloutOverlay.copy(isAlert = !scene.calloutOverlay.isAlert)))
                }
            )
        }

        // Year / Era Ticker
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = scene.startYear?.toString() ?: "",
                onValueChange = { str ->
                    val yr = str.filter { it.isDigit() }.toIntOrNull()
                    onUpdateScene(scene.copy(startYear = yr))
                },
                label = { Text("Start Year (e.g. 1971)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = scene.endYear?.toString() ?: "",
                onValueChange = { str ->
                    val yr = str.filter { it.isDigit() }.toIntOrNull()
                    onUpdateScene(scene.copy(endYear = yr))
                },
                label = { Text("End Year (e.g. 2025)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        // Live Animated KPI / Stat Counter Card
        InspectorToggleRow(
            label = "Live Animated Counter Card (লাইভ কাউন্টার)",
            checked = scene.statCounter != null,
            onToggle = {
                val next = if (scene.statCounter == null) {
                    StatCounterOverlay(
                        label = "Troops / Budget",
                        startValue = 0.0,
                        endValue = 165000.0,
                        suffix = ""
                    )
                } else null
                onUpdateScene(scene.copy(statCounter = next))
            }
        )
        scene.statCounter?.let { counter ->
            fun fmtNum(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
            var startText by remember(scene.id) { mutableStateOf(fmtNum(counter.startValue)) }
            var endText by remember(scene.id) { mutableStateOf(fmtNum(counter.endValue)) }
            LaunchedEffect(counter.startValue) {
                if (startText.toDoubleOrNull() != counter.startValue) {
                    startText = fmtNum(counter.startValue)
                }
            }
            LaunchedEffect(counter.endValue) {
                if (endText.toDoubleOrNull() != counter.endValue) {
                    endText = fmtNum(counter.endValue)
                }
            }
            OutlinedTextField(
                value = counter.label,
                onValueChange = { onUpdateScene(scene.copy(statCounter = counter.copy(label = it))) },
                label = { Text("Counter Label (যেমন: সৈন্য সংখ্যা)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { raw ->
                        startText = raw
                        val parsed = if (raw.isBlank()) 0.0 else raw.toDoubleOrNull()
                        if (parsed != null) {
                            onUpdateScene(scene.copy(statCounter = counter.copy(startValue = parsed)))
                        }
                    },
                    label = { Text("Start") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { raw ->
                        endText = raw
                        val parsed = if (raw.isBlank()) 0.0 else raw.toDoubleOrNull()
                        if (parsed != null) {
                            onUpdateScene(scene.copy(statCounter = counter.copy(endValue = parsed)))
                        }
                    },
                    label = { Text("End") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = counter.suffix,
                    onValueChange = { onUpdateScene(scene.copy(statCounter = counter.copy(suffix = it))) },
                    label = { Text("Unit (B/%)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
        }
    }
}

@Composable
internal fun SceneCompareAndTacticalTab(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit,
    onOpenPicker: (PlacePickerPurpose) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Country Comparison Controls
        Text("Country Stats / Compare (তুলনামূলক কার্ড)", style = MaterialTheme.typography.titleSmall, color = TelemetryCyan)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            scene.comparisonCountries.forEach { country ->
                FilterChip(
                    selected = true,
                    onClick = {
                        onUpdateScene(scene.copy(comparisonCountries = scene.comparisonCountries.filterNot { it == country }))
                    },
                    trailingIcon = { Icon(Icons.Default.Close, "Remove $country", modifier = Modifier.size(14.dp)) },
                    label = { Text(country) }
                )
            }
            OutlinedButton(
                onClick = { onOpenPicker(PlacePickerPurpose.ADD_COMPARE_COUNTRY) },
                border = BorderStroke(1.dp, StrokeSubtle)
            ) {
                Icon(Icons.Default.Add, "Add Compare Country", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Compare Country")
            }
        }

        if (scene.comparisonCountries.isNotEmpty() || scene.sceneType == SceneType.COUNTRY_COMPARISON) {
            val activeMetrics = scene.comparisonMetrics.ifEmpty { StatMetric.entries.toList() }
            Text("Comparison Metrics & Order (তীর দিয়ে ক্রম বদলান)", style = MaterialTheme.typography.labelMedium)
            activeMetrics.forEachIndexed { idx, metric ->
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${idx + 1}. ${metric.displayBn} (${metric.displayEn})", style = MaterialTheme.typography.labelMedium)
                        Row {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val m = activeMetrics.toMutableList()
                                        val item = m.removeAt(idx)
                                        m.add(idx - 1, item)
                                        onUpdateScene(scene.copy(comparisonMetrics = m))
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Move up", modifier = Modifier.size(14.dp)) }
                            IconButton(
                                onClick = {
                                    if (idx < activeMetrics.lastIndex) {
                                        val m = activeMetrics.toMutableList()
                                        val item = m.removeAt(idx)
                                        m.add(idx + 1, item)
                                        onUpdateScene(scene.copy(comparisonMetrics = m))
                                    }
                                },
                                enabled = idx < activeMetrics.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Move down", modifier = Modifier.size(14.dp)) }
                            IconButton(
                                onClick = {
                                    val m = activeMetrics.filterNot { it == metric }
                                    onUpdateScene(scene.copy(comparisonMetrics = m))
                                },
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Default.Close, "Remove metric", tint = BeatCoral, modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
            }
            val missing = StatMetric.entries.filterNot { activeMetrics.contains(it) }
            if (missing.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    missing.forEach { m ->
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateScene(scene.copy(comparisonMetrics = activeMetrics + m)) },
                            label = { Text("+ ${m.displayBn}") }
                        )
                    }
                }
            }
        }

        // Tactical Missile / Impact / Radar Controls
        Text("Tactical Impact & Radar Sweep", style = MaterialTheme.typography.titleSmall, color = RouteAmber)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Missile / Unit Wave Count", style = MaterialTheme.typography.bodyMedium)
            Text("${scene.missileCount}x", style = MaterialTheme.typography.labelMedium, color = BeatCoral)
        }
        Slider(
            value = scene.missileCount.toFloat().coerceIn(1f, 8f),
            onValueChange = { onUpdateScene(scene.copy(missileCount = it.toInt().coerceIn(1, 8))) },
            valueRange = 1f..8f,
            steps = 6,
            colors = SliderDefaults.colors(thumbColor = BeatCoral, activeTrackColor = BeatCoral)
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LaunchPattern.entries.forEach { pat ->
                FilterChip(
                    selected = scene.launchPattern == pat,
                    onClick = { onUpdateScene(scene.copy(launchPattern = pat)) },
                    label = { Text(pat.displayName) }
                )
            }
        }

        InspectorToggleRow(
            label = "Ground Crater & Fire Impact (গর্ত ও আগুন)",
            checked = scene.impactCraterFire,
            onToggle = { onUpdateScene(scene.copy(impactCraterFire = !scene.impactCraterFire)) }
        )
        InspectorToggleRow(
            label = "Impact Smoke Plume (ধোঁয়া)",
            checked = scene.impactSmokeEnabled,
            onToggle = { onUpdateScene(scene.copy(impactSmokeEnabled = !scene.impactSmokeEnabled)) }
        )
        InspectorToggleRow(
            label = "Camera Impact Shake (কম্পন)",
            checked = scene.impactCameraShake,
            onToggle = { onUpdateScene(scene.copy(impactCameraShake = !scene.impactCameraShake)) }
        )

        InspectorToggleRow(
            label = "Radar / Missile Range Ring (রাডার রেঞ্জ)",
            checked = scene.rangeRing != null,
            onToggle = {
                val next = if (scene.rangeRing == null) {
                    RangeRingOverlay(
                        centerName = scene.placeName,
                        centerLat = scene.lat,
                        centerLon = scene.lon,
                        radiusKm = 1200.0
                    )
                } else null
                onUpdateScene(scene.copy(rangeRing = next))
            }
        )
        if (scene.rangeRing != null) {
            val km = scene.rangeRing.radiusKm.toFloat().coerceIn(100f, 8000f)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Range Radius", style = MaterialTheme.typography.bodyMedium)
                Text("${km.toInt()} km", style = MaterialTheme.typography.labelMedium, color = BeatCoral)
            }
            Slider(
                value = km,
                onValueChange = { v ->
                    onUpdateScene(scene.copy(rangeRing = scene.rangeRing.copy(radiusKm = v.toDouble())))
                },
                valueRange = 100f..8000f,
                colors = SliderDefaults.colors(thumbColor = BeatCoral, activeTrackColor = BeatCoral)
            )
        }
    }
}

@Composable
internal fun InspectorToggleRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
