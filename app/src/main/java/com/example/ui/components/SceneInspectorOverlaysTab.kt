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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.engine.SoundEffectsEngine
import com.example.model.AnimationScene
import com.example.model.DragOverlayTarget
import com.example.model.LaunchPattern
import com.example.model.MapCalloutOverlay
import com.example.model.MarkerStyle
import com.example.model.RangeRingOverlay
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.StatCounterOverlay
import com.example.model.collectAvailableDragTargets
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.PlacePickerPurpose
import com.example.viewmodel.PreviewInteractionMode

@Composable
internal fun MissileAndActionTimingSection(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit
) {
    Surface(
        color = StudioObsidian,
        border = BorderStroke(1.dp, StrokeSubtle),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val baseMs = if (scene.actionFullClipTiming) {
            scene.durationMs.coerceAtLeast(300L)
        } else {
            scene.transitionMs.coerceIn(300L, scene.durationMs)
        }
        val baseSec = baseMs / 1000f
        val startFrac = scene.actionStartFraction.coerceIn(0f, 0.85f)
        val endFrac = scene.actionEndFraction.coerceIn((startFrac + 0.08f).coerceAtMost(1f), 1.0f)

        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Action & Missile Timing (মিসাইল ও অ্যাকশন সময়)",
                    style = MaterialTheme.typography.titleSmall,
                    color = RouteAmber,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onUpdateScene(
                            scene.copy(
                                actionStartFraction = 0.0f,
                                actionEndFraction = 0.88f,
                                actionFullClipTiming = true,
                                missileCustomLaunchFractions = emptyList()
                            )
                        )
                    }
                ) { Text("Reset", style = MaterialTheme.typography.labelSmall) }
            }

            // Full clip duration vs transition-only toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = scene.actionFullClipTiming,
                    onClick = { onUpdateScene(scene.copy(actionFullClipTiming = true)) },
                    label = { Text("Full Clip (${"%.1f".format(scene.durationMs / 1000f)}s)", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f).testTag("timing_scope_full_clip")
                )
                FilterChip(
                    selected = !scene.actionFullClipTiming,
                    onClick = { onUpdateScene(scene.copy(actionFullClipTiming = false)) },
                    label = { Text("Fly Only (${"%.1f".format(scene.transitionMs / 1000f)}s)", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f).testTag("timing_scope_fly_only")
                )
            }

            // Quick timing presets
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("Instant (0→90%)", 0.0f, 0.90f),
                    Triple("Mid Clip (35→92%)", 0.35f, 0.92f),
                    Triple("Late Impact (60→100%)", 0.60f, 1.0f)
                ).forEach { (lbl, s, e) ->
                    FilterChip(
                        selected = kotlin.math.abs(startFrac - s) < 0.04f && kotlin.math.abs(endFrac - e) < 0.04f,
                        onClick = { onUpdateScene(scene.copy(actionStartFraction = s, actionEndFraction = e)) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Start / Launch Delay (কখন শুরু হবে)", style = MaterialTheme.typography.labelMedium)
                Text("${(startFrac * 100).toInt()}% (${"%.1f".format(baseSec * startFrac)}s)", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
            }
            Slider(
                value = startFrac,
                onValueChange = { v ->
                    val s = v.coerceIn(0f, 0.85f)
                    val e = maxOf(endFrac, (s + 0.08f).coerceAtMost(1.0f))
                    onUpdateScene(scene.copy(actionStartFraction = s, actionEndFraction = e))
                },
                valueRange = 0f..0.85f,
                colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan),
                modifier = Modifier.testTag("action_start_slider")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Finish / Impact Time (কখন আঘাত করবে)", style = MaterialTheme.typography.labelMedium)
                Text("${(endFrac * 100).toInt()}% (${"%.1f".format(baseSec * endFrac)}s)", style = MaterialTheme.typography.labelSmall, color = BeatCoral)
            }
            Slider(
                value = endFrac,
                onValueChange = { v ->
                    val e = v.coerceIn(0.12f, 1.0f)
                    val s = minOf(startFrac, (e - 0.08f).coerceAtLeast(0f))
                    onUpdateScene(scene.copy(actionStartFraction = s, actionEndFraction = e))
                },
                valueRange = 0.12f..1.0f,
                colors = SliderDefaults.colors(thumbColor = BeatCoral, activeTrackColor = BeatCoral),
                modifier = Modifier.testTag("action_end_slider")
            )

            // Individual Per-Missile Launch Timing (when wave has multiple missiles)
            if (scene.missileCount > 1) {
                HorizontalDivider(color = StrokeSubtle)
                val editableCount = minOf(scene.missileCount, 12)
                val windowSpanSec = baseSec * (endFrac - startFrac).coerceAtLeast(0.08f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Per-Missile Launch Delay (${scene.missileCount}টি মিসাইল)", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                    if (scene.missileCustomLaunchFractions.isNotEmpty()) {
                        TextButton(onClick = { onUpdateScene(scene.copy(missileCustomLaunchFractions = emptyList())) }) {
                            Text("Auto Wave", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                for (mIdx in 0 until editableCount) {
                    val curDelay = SoundEffectsEngine.computeMissileLaunchDelay(scene, mIdx, scene.missileCount)
                    val launchAtSec = baseSec * startFrac + windowSpanSec * curDelay
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Missile #${mIdx + 1}", style = MaterialTheme.typography.labelSmall)
                        Text("${"%.1f".format(launchAtSec)}s (${(curDelay * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = RouteAmber)
                    }
                    Slider(
                        value = curDelay.coerceIn(0f, 0.72f),
                        onValueChange = { newVal ->
                            val nextList = MutableList(editableCount) { idx ->
                                scene.missileCustomLaunchFractions.getOrNull(idx)
                                    ?: SoundEffectsEngine.computeMissileLaunchDelay(scene.copy(missileCustomLaunchFractions = emptyList()), idx, scene.missileCount)
                            }
                            nextList[mIdx] = newVal.coerceIn(0f, 0.72f)
                            onUpdateScene(scene.copy(missileCustomLaunchFractions = nextList))
                        },
                        valueRange = 0f..0.72f,
                        colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber),
                        modifier = Modifier.testTag("missile_delay_slider_$mIdx")
                    )
                }
            }
        }
    }
}

@Composable
internal fun SceneTextAndPositionTab(
    scene: AnimationScene,
    showCoordinatesHud: Boolean,
    showCompass: Boolean,
    previewInteractionMode: PreviewInteractionMode,
    dragLabelTarget: DragOverlayTarget,
    onUpdateScene: (AnimationScene) -> Unit,
    onToggleHud: () -> Unit,
    onToggleCompass: () -> Unit,
    onSetInteractionMode: (PreviewInteractionMode) -> Unit,
    onSetDragTarget: (DragOverlayTarget) -> Unit
) {
    val countryPalette = listOf(
        0xFFFF3B30.toInt() to "লাল",
        0xFF2979FF.toInt() to "নীল",
        0xFF00E676.toInt() to "সবুজ",
        0xFFFFD600.toInt() to "হলুদ",
        0xFFFF9100.toInt() to "কমলা",
        0xFFE040FB.toInt() to "বেগুনি",
        0xFFFFFFFF.toInt() to "সাদা"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick 1-Tap Hide / Delete Bar for EVERYTHING on Screen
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeleteOutline, "Delete or hide screen labels", tint = BeatCoral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hide / Delete Anything (যেকোনো লেখা, বক্স, কার্ড ডিলিট/লুকান)", style = MaterialTheme.typography.labelMedium, color = BeatCoral)
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = scene.showPlaceLabel,
                        onClick = { onUpdateScene(scene.copy(showPlaceLabel = !scene.showPlaceLabel)) },
                        label = { Text("Place Text (${if (scene.showPlaceLabel) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_place_label_chip")
                    )
                    FilterChip(
                        selected = scene.showLabelBoxBg,
                        onClick = { onUpdateScene(scene.copy(showLabelBoxBg = !scene.showLabelBoxBg)) },
                        label = { Text("Black Box (${if (scene.showLabelBoxBg) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_label_box_chip")
                    )
                    FilterChip(
                        selected = scene.showPlaceSubtitle,
                        onClick = { onUpdateScene(scene.copy(showPlaceSubtitle = !scene.showPlaceSubtitle)) },
                        label = { Text("Subtitle (${if (scene.showPlaceSubtitle) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_subtitle_chip")
                    )
                    FilterChip(
                        selected = scene.showLocationPin,
                        onClick = { onUpdateScene(scene.copy(showLocationPin = !scene.showLocationPin)) },
                        label = { Text("Pin (${if (scene.showLocationPin) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_pin_chip")
                    )
                    FilterChip(
                        selected = showCoordinatesHud,
                        onClick = onToggleHud,
                        label = { Text("Bottom HUD (${if (showCoordinatesHud) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_bottom_hud_chip")
                    )
                    FilterChip(
                        selected = showCompass,
                        onClick = onToggleCompass,
                        label = { Text("Compass (${if (showCompass) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_compass_chip")
                    )
                    if (scene.comparisonCountries.isNotEmpty() || scene.sceneType == SceneType.COUNTRY_COMPARISON) {
                        FilterChip(
                            selected = scene.showCompareCard,
                            onClick = { onUpdateScene(scene.copy(showCompareCard = !scene.showCompareCard)) },
                            label = { Text("Compare Card (${if (scene.showCompareCard) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("toggle_compare_card_chip")
                        )
                        FilterChip(
                            selected = scene.showCompareCardBg,
                            onClick = { onUpdateScene(scene.copy(showCompareCardBg = !scene.showCompareCardBg)) },
                            label = { Text("Compare Box (${if (scene.showCompareCardBg) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("toggle_compare_box_chip")
                        )
                    }
                    if (scene.rangeRing != null) {
                        FilterChip(
                            selected = scene.rangeRing.showBadge,
                            onClick = { onUpdateScene(scene.copy(rangeRing = scene.rangeRing.copy(showBadge = !scene.rangeRing.showBadge))) },
                            label = { Text("Range Text", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // 1-Tap Delete chips for every overlay, extra country, and march force badge
                val hasDeletableItems = scene.hookTitleText != null ||
                    scene.lowerThirdText != null ||
                    scene.calloutOverlay != null ||
                    scene.startYear != null ||
                    scene.endYear != null ||
                    scene.blocBadgeTitle != null ||
                    scene.statCounter != null ||
                    scene.rangeRing != null ||
                    scene.extraHighlightCountries.isNotEmpty() ||
                    scene.dualMarchUnits.isNotEmpty()

                if (hasDeletableItems) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (scene.hookTitleText != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(hookTitleText = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Hook", modifier = Modifier.size(14.dp)) },
                                label = { Text("Hook Title", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (scene.lowerThirdText != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(lowerThirdText = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Lower-Third", modifier = Modifier.size(14.dp)) },
                                label = { Text("Lower-Third", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (scene.calloutOverlay != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(calloutOverlay = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Callout", modifier = Modifier.size(14.dp)) },
                                label = { Text("Arrow Callout", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (scene.startYear != null || scene.endYear != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(startYear = null, endYear = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Year Ticker", modifier = Modifier.size(14.dp)) },
                                label = { Text("Year Ticker", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (scene.blocBadgeTitle != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(blocBadgeTitle = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Bloc Badge", modifier = Modifier.size(14.dp)) },
                                label = { Text("Bloc Badge", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (scene.statCounter != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(statCounter = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Counter", modifier = Modifier.size(14.dp)) },
                                label = { Text("Stat Counter", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (scene.rangeRing != null) {
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateScene(scene.copy(rangeRing = null)) },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete Range Ring", modifier = Modifier.size(14.dp)) },
                                label = { Text("Range Ring", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        scene.extraHighlightCountries.forEachIndexed { idx, layer ->
                            FilterChip(
                                selected = true,
                                onClick = {
                                    val clearedPrimary = if (scene.highlightCountry.equals(layer.countryName, ignoreCase = true)) null else scene.highlightCountry
                                    onUpdateScene(
                                        scene.copy(
                                            highlightCountry = clearedPrimary,
                                            extraHighlightCountries = scene.extraHighlightCountries.filterIndexed { i, _ -> i != idx }
                                        )
                                    )
                                },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete ${layer.countryName}", modifier = Modifier.size(14.dp)) },
                                label = { Text(layer.labelOverride ?: layer.countryName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        scene.dualMarchUnits.forEachIndexed { idx, unit ->
                            FilterChip(
                                selected = true,
                                onClick = {
                                    onUpdateScene(scene.copy(dualMarchUnits = scene.dualMarchUnits.filterIndexed { i, _ -> i != idx }))
                                },
                                trailingIcon = { Icon(Icons.Default.Close, "Delete ${unit.originName}", modifier = Modifier.size(14.dp)) },
                                label = { Text("${unit.originName} Force", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Universal Element Selector: Drag, Edit, Resize, Hide/Delete ANY Country, Card, Badge, HUD, or Compass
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
                    Text("Move & Edit Any Item (যেকোনো দেশ/কার্ড/বাটন সরান)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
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

                // All selectable items in scene (including hidden ones so user can unhide/delete/move them!)
                val allSelectableTargets = buildList {
                    add(DragOverlayTarget.Fixed.PLACE_LABEL)
                    scene.extraHighlightCountries.forEachIndexed { idx, layer ->
                        add(DragOverlayTarget.CountryLayer(idx, layer.countryName))
                    }
                    scene.dualMarchUnits.forEachIndexed { idx, unit ->
                        add(DragOverlayTarget.MarchForceBadge(idx, unit.originName))
                    }
                    if (scene.comparisonCountries.isNotEmpty() || scene.sceneType == SceneType.COUNTRY_COMPARISON) {
                        add(DragOverlayTarget.Fixed.COMPARE_CARD)
                    }
                    if (scene.calloutOverlay != null) add(DragOverlayTarget.Fixed.CALLOUT)
                    if (scene.hookTitleText != null) add(DragOverlayTarget.Fixed.HOOK_TITLE)
                    if (scene.lowerThirdText != null) add(DragOverlayTarget.Fixed.LOWER_THIRD)
                    if (scene.statCounter != null) add(DragOverlayTarget.Fixed.STAT_COUNTER)
                    if (scene.startYear != null) add(DragOverlayTarget.Fixed.YEAR_TICKER)
                    if (scene.blocBadgeTitle != null) add(DragOverlayTarget.Fixed.BLOC_BADGE)
                    if (scene.rangeRing != null) add(DragOverlayTarget.Fixed.RANGE_BADGE)
                    add(DragOverlayTarget.Fixed.HUD_BAR)
                    add(DragOverlayTarget.Fixed.COMPASS)
                }.ifEmpty { collectAvailableDragTargets(scene, showCoordinatesHud, showCompass) }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allSelectableTargets.forEach { target ->
                        FilterChip(
                            selected = dragLabelTarget == target,
                            onClick = { onSetDragTarget(target) },
                            label = { Text(target.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RouteAmber,
                                selectedLabelColor = StudioObsidian
                            )
                        )
                    }
                }

                val (curX, curY) = when (val t = dragLabelTarget) {
                    is DragOverlayTarget.Fixed -> when (t) {
                        DragOverlayTarget.Fixed.PLACE_LABEL -> scene.labelOffsetX to scene.labelOffsetY
                        DragOverlayTarget.Fixed.COMPARE_CARD -> scene.compareCardOffsetX to scene.compareCardOffsetY
                        DragOverlayTarget.Fixed.CALLOUT -> (scene.calloutOverlay?.offsetX ?: 0f) to (scene.calloutOverlay?.offsetY ?: 0f)
                        DragOverlayTarget.Fixed.HOOK_TITLE -> scene.hookOffsetX to scene.hookOffsetY
                        DragOverlayTarget.Fixed.LOWER_THIRD -> scene.lowerThirdOffsetX to scene.lowerThirdOffsetY
                        DragOverlayTarget.Fixed.STAT_COUNTER -> scene.counterOffsetX to scene.counterOffsetY
                        DragOverlayTarget.Fixed.YEAR_TICKER -> scene.yearTickerOffsetX to scene.yearTickerOffsetY
                        DragOverlayTarget.Fixed.BLOC_BADGE -> scene.blocOffsetX to scene.blocOffsetY
                        DragOverlayTarget.Fixed.RANGE_BADGE -> (scene.rangeRing?.badgeOffsetX ?: 0f) to (scene.rangeRing?.badgeOffsetY ?: 0f)
                        DragOverlayTarget.Fixed.HUD_BAR -> scene.hudOffsetX to scene.hudOffsetY
                        DragOverlayTarget.Fixed.COMPASS -> scene.compassOffsetX to scene.compassOffsetY
                    }
                    is DragOverlayTarget.CountryLayer -> {
                        val layer = scene.extraHighlightCountries.getOrNull(t.index)
                        (layer?.offsetX ?: 0f) to (layer?.offsetY ?: 0f)
                    }
                    is DragOverlayTarget.MarchForceBadge -> {
                        val unit = scene.dualMarchUnits.getOrNull(t.index)
                        (unit?.badgeOffsetX ?: 0f) to (unit?.badgeOffsetY ?: 0f)
                    }
                    is DragOverlayTarget.PhotoPin -> {
                        val pin = scene.photoPins.getOrNull(t.index)
                        (pin?.offsetX ?: 0f) to (pin?.offsetY ?: 0f)
                    }
                    is DragOverlayTarget.IconMarker -> {
                        val marker = scene.iconMarkers.getOrNull(t.index)
                        (marker?.offsetX ?: 0f) to (marker?.offsetY ?: 0f)
                    }
                    is DragOverlayTarget.ZoneLabel -> {
                        val zone = scene.customZones.getOrNull(t.index)
                        (zone?.labelOffsetX ?: 0f) to (zone?.labelOffsetY ?: 0f)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${dragLabelTarget.label} • X:${(curX * 100).toInt()}% Y:${(curY * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan
                    )
                    TextButton(
                        onClick = {
                            val reset = when (val t = dragLabelTarget) {
                                is DragOverlayTarget.Fixed -> when (t) {
                                    DragOverlayTarget.Fixed.PLACE_LABEL -> scene.copy(labelOffsetX = 0f, labelOffsetY = 0f)
                                    DragOverlayTarget.Fixed.COMPARE_CARD -> scene.copy(compareCardOffsetX = 0f, compareCardOffsetY = 0f)
                                    DragOverlayTarget.Fixed.CALLOUT -> scene.copy(calloutOverlay = scene.calloutOverlay?.copy(offsetX = 0f, offsetY = 0f))
                                    DragOverlayTarget.Fixed.HOOK_TITLE -> scene.copy(hookOffsetX = 0f, hookOffsetY = 0f)
                                    DragOverlayTarget.Fixed.LOWER_THIRD -> scene.copy(lowerThirdOffsetX = 0f, lowerThirdOffsetY = 0f)
                                    DragOverlayTarget.Fixed.STAT_COUNTER -> scene.copy(counterOffsetX = 0f, counterOffsetY = 0f)
                                    DragOverlayTarget.Fixed.YEAR_TICKER -> scene.copy(yearTickerOffsetX = 0f, yearTickerOffsetY = 0f)
                                    DragOverlayTarget.Fixed.BLOC_BADGE -> scene.copy(blocOffsetX = 0f, blocOffsetY = 0f)
                                    DragOverlayTarget.Fixed.RANGE_BADGE -> scene.copy(rangeRing = scene.rangeRing?.copy(badgeOffsetX = 0f, badgeOffsetY = 0f))
                                    DragOverlayTarget.Fixed.HUD_BAR -> scene.copy(hudOffsetX = 0f, hudOffsetY = 0f)
                                    DragOverlayTarget.Fixed.COMPASS -> scene.copy(compassOffsetX = 0f, compassOffsetY = 0f)
                                }
                                is DragOverlayTarget.CountryLayer -> scene.copy(
                                    extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(offsetX = 0f, offsetY = 0f) else it
                                    }
                                )
                                is DragOverlayTarget.MarchForceBadge -> scene.copy(
                                    dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(badgeOffsetX = 0f, badgeOffsetY = 0f) else it
                                    }
                                )
                                is DragOverlayTarget.PhotoPin -> scene.copy(
                                    photoPins = scene.photoPins.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(offsetX = 0f, offsetY = -0.10f) else it
                                    }
                                )
                                is DragOverlayTarget.IconMarker -> scene.copy(
                                    iconMarkers = scene.iconMarkers.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(offsetX = 0f, offsetY = -0.05f) else it
                                    }
                                )
                                is DragOverlayTarget.ZoneLabel -> scene.copy(
                                    customZones = scene.customZones.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(labelOffsetX = 0f, labelOffsetY = 0f) else it
                                    }
                                )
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
                    value = curX.coerceIn(-0.85f, 0.85f),
                    onValueChange = { nx ->
                        val next = when (val t = dragLabelTarget) {
                            is DragOverlayTarget.Fixed -> when (t) {
                                DragOverlayTarget.Fixed.PLACE_LABEL -> scene.copy(labelOffsetX = nx)
                                DragOverlayTarget.Fixed.COMPARE_CARD -> scene.copy(compareCardOffsetX = nx)
                                DragOverlayTarget.Fixed.CALLOUT -> scene.copy(calloutOverlay = scene.calloutOverlay?.copy(offsetX = nx))
                                DragOverlayTarget.Fixed.HOOK_TITLE -> scene.copy(hookOffsetX = nx)
                                DragOverlayTarget.Fixed.LOWER_THIRD -> scene.copy(lowerThirdOffsetX = nx)
                                DragOverlayTarget.Fixed.STAT_COUNTER -> scene.copy(counterOffsetX = nx)
                                DragOverlayTarget.Fixed.YEAR_TICKER -> scene.copy(yearTickerOffsetX = nx)
                                DragOverlayTarget.Fixed.BLOC_BADGE -> scene.copy(blocOffsetX = nx)
                                DragOverlayTarget.Fixed.RANGE_BADGE -> scene.copy(rangeRing = scene.rangeRing?.copy(badgeOffsetX = nx))
                                DragOverlayTarget.Fixed.HUD_BAR -> scene.copy(hudOffsetX = nx)
                                DragOverlayTarget.Fixed.COMPASS -> scene.copy(compassOffsetX = nx)
                            }
                            is DragOverlayTarget.CountryLayer -> scene.copy(
                                extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(showLabel = true, offsetX = nx) else it
                                }
                            )
                            is DragOverlayTarget.MarchForceBadge -> scene.copy(
                                dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(showBadge = true, badgeOffsetX = nx) else it
                                }
                            )
                            is DragOverlayTarget.PhotoPin -> scene.copy(
                                photoPins = scene.photoPins.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(offsetX = nx) else it
                                }
                            )
                            is DragOverlayTarget.IconMarker -> scene.copy(
                                iconMarkers = scene.iconMarkers.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(offsetX = nx) else it
                                }
                            )
                            is DragOverlayTarget.ZoneLabel -> scene.copy(
                                customZones = scene.customZones.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(labelOffsetX = nx) else it
                                }
                            )
                        }
                        onUpdateScene(next)
                    },
                    valueRange = -0.85f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan),
                    modifier = Modifier.testTag("overlay_offset_x_slider")
                )

                Slider(
                    value = curY.coerceIn(-0.85f, 0.85f),
                    onValueChange = { ny ->
                        val next = when (val t = dragLabelTarget) {
                            is DragOverlayTarget.Fixed -> when (t) {
                                DragOverlayTarget.Fixed.PLACE_LABEL -> scene.copy(labelOffsetY = ny)
                                DragOverlayTarget.Fixed.COMPARE_CARD -> scene.copy(compareCardOffsetY = ny)
                                DragOverlayTarget.Fixed.CALLOUT -> scene.copy(calloutOverlay = scene.calloutOverlay?.copy(offsetY = ny))
                                DragOverlayTarget.Fixed.HOOK_TITLE -> scene.copy(hookOffsetY = ny)
                                DragOverlayTarget.Fixed.LOWER_THIRD -> scene.copy(lowerThirdOffsetY = ny)
                                DragOverlayTarget.Fixed.STAT_COUNTER -> scene.copy(counterOffsetY = ny)
                                DragOverlayTarget.Fixed.YEAR_TICKER -> scene.copy(yearTickerOffsetY = ny)
                                DragOverlayTarget.Fixed.BLOC_BADGE -> scene.copy(blocOffsetY = ny)
                                DragOverlayTarget.Fixed.RANGE_BADGE -> scene.copy(rangeRing = scene.rangeRing?.copy(badgeOffsetY = ny))
                                DragOverlayTarget.Fixed.HUD_BAR -> scene.copy(hudOffsetY = ny)
                                DragOverlayTarget.Fixed.COMPASS -> scene.copy(compassOffsetY = ny)
                            }
                            is DragOverlayTarget.CountryLayer -> scene.copy(
                                extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(showLabel = true, offsetY = ny) else it
                                }
                            )
                            is DragOverlayTarget.MarchForceBadge -> scene.copy(
                                dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(showBadge = true, badgeOffsetY = ny) else it
                                }
                            )
                            is DragOverlayTarget.PhotoPin -> scene.copy(
                                photoPins = scene.photoPins.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(offsetY = ny) else it
                                }
                            )
                            is DragOverlayTarget.IconMarker -> scene.copy(
                                iconMarkers = scene.iconMarkers.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(offsetY = ny) else it
                                }
                            )
                            is DragOverlayTarget.ZoneLabel -> scene.copy(
                                customZones = scene.customZones.mapIndexed { i, it ->
                                    if (i == t.index) it.copy(labelOffsetY = ny) else it
                                }
                            )
                        }
                        onUpdateScene(next)
                    },
                    valueRange = -0.85f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber),
                    modifier = Modifier.testTag("overlay_offset_y_slider")
                )

                // Per-Selected-Element Independent Text, Size, Box BG, Color & Delete Controls
                when (val t = dragLabelTarget) {
                    is DragOverlayTarget.CountryLayer -> {
                        val layer = scene.extraHighlightCountries.getOrNull(t.index)
                        if (layer != null) {
                            HorizontalDivider(color = StrokeSubtle)
                            OutlinedTextField(
                                value = layer.labelOverride ?: "",
                                onValueChange = { txt ->
                                    val updated = scene.extraHighlightCountries.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(labelOverride = txt.ifBlank { null }) else it
                                    }
                                    onUpdateScene(scene.copy(extraHighlightCountries = updated))
                                },
                                label = { Text("${layer.countryName} Custom Label (নিজের নাম লিখুন)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("country_label_override_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = layer.showLabel,
                                    onClick = {
                                        onUpdateScene(scene.copy(extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                            if (i == t.index) it.copy(showLabel = !it.showLabel) else it
                                        }))
                                    },
                                    label = { Text("Label", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = layer.showBorder,
                                    onClick = {
                                        onUpdateScene(scene.copy(extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                            if (i == t.index) it.copy(showBorder = !it.showBorder) else it
                                        }))
                                    },
                                    label = { Text("Border", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = layer.showLabelBoxBg,
                                    onClick = {
                                        onUpdateScene(scene.copy(extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                            if (i == t.index) it.copy(showLabelBoxBg = !it.showLabelBoxBg) else it
                                        }))
                                    },
                                    label = { Text("Box BG", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onUpdateScene(scene.copy(extraHighlightCountries = scene.extraHighlightCountries.filterIndexed { i, _ -> i != t.index }))
                                        onSetDragTarget(DragOverlayTarget.Fixed.PLACE_LABEL)
                                    },
                                    trailingIcon = { Icon(Icons.Default.Close, "Delete country", modifier = Modifier.size(13.dp)) },
                                    label = { Text("Delete", style = MaterialTheme.typography.labelSmall, color = BeatCoral) }
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${layer.countryName} Label Size", style = MaterialTheme.typography.labelMedium)
                                Text("${"%.2f".format(layer.labelScale)}x", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                            }
                            Slider(
                                value = layer.labelScale.coerceIn(0.55f, 2.2f),
                                onValueChange = { sc ->
                                    onUpdateScene(scene.copy(extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(labelScale = sc) else it
                                    }))
                                },
                                valueRange = 0.55f..2.2f
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                countryPalette.forEach { (hex, cLbl) ->
                                    FilterChip(
                                        selected = layer.colorHex == hex,
                                        onClick = {
                                            onUpdateScene(scene.copy(extraHighlightCountries = scene.extraHighlightCountries.mapIndexed { i, it ->
                                                if (i == t.index) it.copy(colorHex = hex) else it
                                            }))
                                        },
                                        leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(hex))) },
                                        label = { Text(cLbl, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                    is DragOverlayTarget.MarchForceBadge -> {
                        val unit = scene.dualMarchUnits.getOrNull(t.index)
                        if (unit != null) {
                            HorizontalDivider(color = StrokeSubtle)
                            OutlinedTextField(
                                value = unit.originName,
                                onValueChange = { txt ->
                                    onUpdateScene(scene.copy(dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(originName = txt) else it
                                    }))
                                },
                                label = { Text("Force Badge Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = unit.showBadge,
                                    onClick = {
                                        onUpdateScene(scene.copy(dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                            if (i == t.index) it.copy(showBadge = !it.showBadge) else it
                                        }))
                                    },
                                    label = { Text("Badge", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = unit.showBadgeBoxBg,
                                    onClick = {
                                        onUpdateScene(scene.copy(dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                            if (i == t.index) it.copy(showBadgeBoxBg = !it.showBadgeBoxBg) else it
                                        }))
                                    },
                                    label = { Text("Box BG", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onUpdateScene(scene.copy(dualMarchUnits = scene.dualMarchUnits.filterIndexed { i, _ -> i != t.index }))
                                        onSetDragTarget(DragOverlayTarget.Fixed.PLACE_LABEL)
                                    },
                                    trailingIcon = { Icon(Icons.Default.Close, "Delete force", modifier = Modifier.size(13.dp)) },
                                    label = { Text("Delete", style = MaterialTheme.typography.labelSmall, color = BeatCoral) }
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Badge Size", style = MaterialTheme.typography.labelMedium)
                                Text("${"%.2f".format(unit.badgeScale)}x", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                            }
                            Slider(
                                value = unit.badgeScale.coerceIn(0.6f, 2.0f),
                                onValueChange = { sc ->
                                    onUpdateScene(scene.copy(dualMarchUnits = scene.dualMarchUnits.mapIndexed { i, it ->
                                        if (i == t.index) it.copy(badgeScale = sc) else it
                                    }))
                                },
                                valueRange = 0.6f..2.0f
                            )
                        }
                    }
                    DragOverlayTarget.Fixed.COMPARE_CARD -> {
                        HorizontalDivider(color = StrokeSubtle)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Compare Card Size (কার্ডের সাইজ)", style = MaterialTheme.typography.labelMedium)
                            Text("${"%.2f".format(scene.compareCardScale)}x", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        }
                        Slider(
                            value = scene.compareCardScale.coerceIn(0.6f, 1.45f),
                            onValueChange = { onUpdateScene(scene.copy(compareCardScale = it)) },
                            valueRange = 0.6f..1.45f
                        )
                    }
                    else -> Unit
                }
            }
        }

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

        // Global Label Size & Color
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Main Text Size Scale (লেখার সাইজ)", style = MaterialTheme.typography.bodyMedium)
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

        BengaliFontPickerSection(scene = scene, onUpdateScene = onUpdateScene)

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
    onOpenPicker: (PlacePickerPurpose) -> Unit,
    onMoveTargetOnMap: (DragOverlayTarget) -> Unit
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
            // Comparison Card Visibility, Background Box, Size, & Move Controls
            Surface(
                color = StudioObsidian,
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Comparison Card Layout (কার্ড সরান/সাইজ/ডিলিট)", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                onUpdateScene(
                                    scene.copy(
                                        compareCardOffsetX = 0f,
                                        compareCardOffsetY = 0f,
                                        compareCardScale = 1.0f
                                    )
                                )
                            }
                        ) { Text("Reset", style = MaterialTheme.typography.labelSmall) }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = scene.showCompareCard,
                            onClick = { onUpdateScene(scene.copy(showCompareCard = !scene.showCompareCard)) },
                            label = { Text(if (scene.showCompareCard) "Card: ON" else "Card: Hidden", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("compare_card_visibility_chip")
                        )
                        FilterChip(
                            selected = scene.showCompareCardBg,
                            onClick = { onUpdateScene(scene.copy(showCompareCardBg = !scene.showCompareCardBg)) },
                            label = { Text(if (scene.showCompareCardBg) "Box BG: ON" else "Box BG: OFF", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("compare_card_bg_chip")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onMoveTargetOnMap(DragOverlayTarget.Fixed.COMPARE_CARD) },
                            leadingIcon = { Icon(Icons.Default.OpenWith, "Move Compare Card on Map", modifier = Modifier.size(14.dp)) },
                            label = { Text("Move Card on Map", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("move_compare_card_button")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Card Size (কার্ডের সাইজ)", style = MaterialTheme.typography.labelMedium)
                        Text("${"%.2f".format(scene.compareCardScale)}x", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                    }
                    Slider(
                        value = scene.compareCardScale.coerceIn(0.6f, 1.45f),
                        onValueChange = { onUpdateScene(scene.copy(compareCardScale = it)) },
                        valueRange = 0.6f..1.45f,
                        modifier = Modifier.testTag("compare_card_scale_slider")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Card Position X / Y", style = MaterialTheme.typography.labelMedium)
                        Text("X:${(scene.compareCardOffsetX * 100).toInt()}% Y:${(scene.compareCardOffsetY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = RouteAmber)
                    }
                    Slider(
                        value = scene.compareCardOffsetX.coerceIn(-0.65f, 0.65f),
                        onValueChange = { onUpdateScene(scene.copy(compareCardOffsetX = it)) },
                        valueRange = -0.65f..0.65f,
                        colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                    )
                    Slider(
                        value = scene.compareCardOffsetY.coerceIn(-0.75f, 0.55f),
                        onValueChange = { onUpdateScene(scene.copy(compareCardOffsetY = it)) },
                        valueRange = -0.75f..0.55f,
                        colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
                    )
                }
            }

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
            Text("Missile / Unit Wave Count (মিসাইল সংখ্যা)", style = MaterialTheme.typography.bodyMedium)
            Text("${scene.missileCount}x", style = MaterialTheme.typography.labelMedium, color = BeatCoral)
        }
        Slider(
            value = scene.missileCount.toFloat().coerceIn(1f, 30f),
            onValueChange = { onUpdateScene(scene.copy(missileCount = it.toInt().coerceIn(1, 30))) },
            valueRange = 1f..30f,
            colors = SliderDefaults.colors(thumbColor = BeatCoral, activeTrackColor = BeatCoral),
            modifier = Modifier.testTag("missile_count_slider")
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

        // Direct Manual Missile & Action Timing Controls right inside Compare/Tactical tab!
        MissileAndActionTimingSection(scene = scene, onUpdateScene = onUpdateScene)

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
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = scene.rangeRing.showBadge,
                    onClick = { onUpdateScene(scene.copy(rangeRing = scene.rangeRing.copy(showBadge = !scene.rangeRing.showBadge))) },
                    label = { Text("KM Badge", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = scene.rangeRing.showBadgeBg,
                    onClick = { onUpdateScene(scene.copy(rangeRing = scene.rangeRing.copy(showBadgeBg = !scene.rangeRing.showBadgeBg))) },
                    label = { Text("Badge Box", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = false,
                    onClick = { onMoveTargetOnMap(DragOverlayTarget.Fixed.RANGE_BADGE) },
                    leadingIcon = { Icon(Icons.Default.OpenWith, "Move Range Badge", modifier = Modifier.size(14.dp)) },
                    label = { Text("Move Badge", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        HorizontalDivider(color = StrokeSubtle)

        // Per-Clip Sound VFX Control
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, "Clip action sound VFX", tint = TelemetryCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clip Action Sound VFX (ক্লিপ সাউন্ড ও স্টাইল)", style = MaterialTheme.typography.titleSmall, color = TelemetryCyan)
        }
        InspectorToggleRow(
            label = "Enable Sound Effects for This Clip",
            checked = scene.sfxEnabled,
            onToggle = { onUpdateScene(scene.copy(sfxEnabled = !scene.sfxEnabled)) }
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Clip SFX Volume", style = MaterialTheme.typography.bodyMedium)
            Text("${(scene.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Slider(
            value = scene.sfxVolume.coerceIn(0f, 1.5f),
            onValueChange = { onUpdateScene(scene.copy(sfxVolume = it)) },
            enabled = scene.sfxEnabled,
            valueRange = 0f..1.5f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan),
            modifier = Modifier.testTag("clip_sfx_volume_slider")
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SfxStyle.entries.forEach { sStyle ->
                FilterChip(
                    selected = scene.sfxStyleOverride == sStyle,
                    onClick = { onUpdateScene(scene.copy(sfxStyleOverride = sStyle)) },
                    label = { Text(sStyle.displayName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("clip_sfx_style_${sStyle.name}")
                )
            }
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
