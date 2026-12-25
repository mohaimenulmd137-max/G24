package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.SubtitleAndStoryboardEngine
import com.example.model.AnimationScene
import com.example.model.CustomPolygonZone
import com.example.model.CutawayLayoutStyle
import com.example.model.DocumentaryIconType
import com.example.model.DragOverlayTarget
import com.example.model.MapIconMarker
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import kotlin.math.roundToInt

private val ZONE_SWATCHES = listOf(
    0xFF38BDF8.toInt() to "Ice",
    0xFFFF3B30.toInt() to "Alert",
    0xFF00E5FF.toInt() to "Cyan",
    0xFFFFB300.toInt() to "Amber",
    0xFF34D399.toInt() to "Emerald",
    0xFFB388FF.toInt() to "Violet"
)

@Composable
internal fun DocumentaryProStudioSection(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit,
    onStartDrawZone: () -> Unit = {},
    onUndoLastZonePoint: () -> Unit = {},
    onMoveZoneLabel: (DragOverlayTarget.ZoneLabel) -> Unit = {},
    onAddIconMarker: (DocumentaryIconType) -> Unit = {},
    onMoveIconMarker: (DragOverlayTarget.IconMarker) -> Unit = {},
    onAnchorIconMarker: (markerId: String) -> Unit = {},
    onPickCutawayImage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Custom Shaded Polygon Zone Highlight
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Layers, "Custom area zone highlight", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "কাস্টম এলাকা / জোন হাইলাইট (${scene.customZones.size})",
                style = MaterialTheme.typography.labelMedium,
                color = TelemetryCyan
            )
        }
        Text(
            text = "ম্যাপে ট্যাপ করে পার্মাফ্রস্ট, তুন্দ্রা বা যেকোনো এলাকা আলাদা রঙে শেড করুন।",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStartDrawZone,
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("start_draw_zone_button")
            ) {
                Icon(Icons.Default.Draw, "Draw zone on map", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ম্যাপে এলাকা আঁকুন", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (scene.customZones.isNotEmpty()) {
                OutlinedButton(
                    onClick = onUndoLastZonePoint,
                    border = BorderStroke(1.dp, RouteAmber.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(44.dp).testTag("undo_zone_point_button")
                ) {
                    Icon(Icons.Default.Undo, "Undo last zone point", tint = RouteAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পয়েন্ট বাদ", style = MaterialTheme.typography.labelSmall, color = RouteAmber)
                }
            }
        }

        // One-Tap Russia / Arctic Preset Zones
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SuggestionChip(
                onClick = {
                    onUpdateScene(scene.copy(customZones = scene.customZones + SubtitleAndStoryboardEngine.russiaPermafrostZonePreset()))
                },
                label = { Text("+ পার্মাফ্রস্ট ৬৫%", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("preset_zone_permafrost")
            )
            SuggestionChip(
                onClick = {
                    onUpdateScene(scene.copy(customZones = scene.customZones + SubtitleAndStoryboardEngine.arcticTundraZonePreset()))
                },
                label = { Text("+ আর্কটিক তুন্দ্রা", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("preset_zone_tundra")
            )
            SuggestionChip(
                onClick = {
                    onUpdateScene(scene.copy(customZones = scene.customZones + SubtitleAndStoryboardEngine.yamalPeninsulaZonePreset()))
                },
                label = { Text("+ ইয়ামাল উপদ্বীপ", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("preset_zone_yamal")
            )
        }

        scene.customZones.forEachIndexed { idx, zone ->
            CustomZoneItemCard(
                index = idx,
                zone = zone,
                onUpdate = { next ->
                    onUpdateScene(scene.copy(customZones = scene.customZones.mapIndexed { i, z -> if (i == idx) next else z }))
                },
                onMoveLabel = {
                    onMoveZoneLabel(DragOverlayTarget.ZoneLabel(idx, zone.name.ifBlank { "Zone ${idx + 1}" }))
                },
                onDelete = {
                    onUpdateScene(scene.copy(customZones = scene.customZones.filterIndexed { i, _ -> i != idx }))
                }
            )
        }

        HorizontalDivider(color = StrokeSubtle)

        // 2. Documentary Icon Pack
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, "Documentary icon pack", tint = RouteAmber, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "ডকুমেন্টারি আইকন প্যাক (${scene.iconMarkers.size})",
                style = MaterialTheme.typography.labelMedium,
                color = RouteAmber
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DocumentaryIconType.entries.forEach { iconType ->
                FilterChip(
                    selected = false,
                    onClick = { onAddIconMarker(iconType) },
                    label = { Text("+ ${iconType.bengaliName}", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioSurfaceElevated,
                        labelColor = Color(iconType.defaultColorHex)
                    ),
                    modifier = Modifier.testTag("add_icon_${iconType.name}")
                )
            }
        }

        scene.iconMarkers.forEachIndexed { idx, marker ->
            IconMarkerItemCard(
                index = idx,
                marker = marker,
                onUpdate = { next ->
                    onUpdateScene(scene.copy(iconMarkers = scene.iconMarkers.mapIndexed { i, m -> if (i == idx) next else m }))
                },
                onMoveOnMap = {
                    onMoveIconMarker(DragOverlayTarget.IconMarker(idx, marker.label.ifBlank { marker.iconType.bengaliName }))
                },
                onAnchorHere = { onAnchorIconMarker(marker.id) },
                onDelete = {
                    onUpdateScene(scene.copy(iconMarkers = scene.iconMarkers.filterIndexed { i, _ -> i != idx }))
                }
            )
        }

        HorizontalDivider(color = StrokeSubtle)

        // 3. Full-Screen / Side-Panel Cutaway Image Card
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Panorama, "Full-screen image cutaway card", tint = GpsEmerald, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "বড় ছবি কার্ড / ইনফোগ্রাফিক (B-Roll)",
                style = MaterialTheme.typography.labelMedium,
                color = GpsEmerald
            )
        }
        OutlinedButton(
            onClick = onPickCutawayImage,
            border = BorderStroke(1.dp, GpsEmerald.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("pick_cutaway_image_button")
        ) {
            Icon(Icons.Default.AddPhotoAlternate, "Pick cutaway image", tint = GpsEmerald, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (scene.cutawayCard == null) "+ বড় ছবি বা ডায়াগ্রাম বাছাই করুন" else "ছবি পরিবর্তন করুন",
                style = MaterialTheme.typography.labelSmall,
                color = GpsEmerald
            )
        }

        scene.cutawayCard?.let { card ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
                border = BorderStroke(1.dp, GpsEmerald.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CutawayLayoutStyle.entries.forEach { layout ->
                            FilterChip(
                                selected = card.layoutStyle == layout,
                                onClick = { onUpdateScene(scene.copy(cutawayCard = card.copy(layoutStyle = layout))) },
                                label = { Text(layout.bengaliName, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GpsEmerald,
                                    selectedLabelColor = StudioObsidian
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = card.title,
                        onValueChange = { onUpdateScene(scene.copy(cutawayCard = card.copy(title = it.take(40)))) },
                        label = { Text("শিরোনাম (যেমন: পার্মাফ্রস্ট কী?)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card.bodyText,
                        onValueChange = { onUpdateScene(scene.copy(cutawayCard = card.copy(bodyText = it.take(72)))) },
                        label = { Text("সংক্ষিপ্ত ব্যাখ্যা") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "শুরু: ${(card.startFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(68.dp)
                        )
                        Slider(
                            value = card.startFraction,
                            onValueChange = {
                                val nextStart = it.coerceIn(0f, (card.endFraction - 0.1f).coerceAtLeast(0f))
                                onUpdateScene(scene.copy(cutawayCard = card.copy(startFraction = nextStart)))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "শেষ: ${(card.endFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(68.dp)
                        )
                        Slider(
                            value = card.endFraction,
                            onValueChange = {
                                val nextEnd = it.coerceIn((card.startFraction + 0.1f).coerceAtMost(1f), 1f)
                                onUpdateScene(scene.copy(cutawayCard = card.copy(endFraction = nextEnd)))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = { onUpdateScene(scene.copy(cutawayCard = null)) },
                        border = BorderStroke(1.dp, BeatCoral.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text("বড় ছবি কার্ড মুছুন", color = BeatCoral, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomZoneItemCard(
    index: Int,
    zone: CustomPolygonZone,
    onUpdate: (CustomPolygonZone) -> Unit,
    onMoveLabel: () -> Unit,
    onDelete: () -> Unit
) {
    val swatchColor = Color(zone.strokeColorHex)
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, swatchColor.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = zone.name,
                    onValueChange = { onUpdate(zone.copy(name = it.take(32))) },
                    label = { Text("এলাকার নাম (${zone.points.size} পয়েন্ট)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, "Delete zone ${index + 1}", tint = BeatCoral, modifier = Modifier.size(20.dp))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ZONE_SWATCHES.forEach { (hex, label) ->
                    val selected = zone.strokeColorHex == hex
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onUpdate(zone.copy(fillColorHex = hex, strokeColorHex = hex)) }
                            .testTag("zone_color_${index}_$label")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (selected) 22.dp else 18.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else StrokeSubtle, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = false,
                    onClick = onMoveLabel,
                    leadingIcon = { Icon(Icons.Default.OpenWith, "Move zone label", modifier = Modifier.size(14.dp)) },
                    label = { Text("নাম সরান", style = MaterialTheme.typography.labelSmall) }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "গাঢ়তা: ${(zone.fillAlpha * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(72.dp)
                )
                Slider(
                    value = zone.fillAlpha,
                    onValueChange = { onUpdate(zone.copy(fillAlpha = it.coerceIn(0.05f, 0.70f))) },
                    valueRange = 0.05f..0.70f,
                    colors = SliderDefaults.colors(thumbColor = swatchColor, activeTrackColor = swatchColor),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun IconMarkerItemCard(
    index: Int,
    marker: MapIconMarker,
    onUpdate: (MapIconMarker) -> Unit,
    onMoveOnMap: () -> Unit,
    onAnchorHere: () -> Unit,
    onDelete: () -> Unit
) {
    val c = Color(marker.colorHex)
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = marker.label,
                    onValueChange = { onUpdate(marker.copy(label = it.take(32))) },
                    label = { Text(marker.iconType.bengaliName) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, "Delete icon marker ${index + 1}", tint = BeatCoral, modifier = Modifier.size(20.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = onMoveOnMap,
                    leadingIcon = { Icon(Icons.Default.OpenWith, "Move icon", modifier = Modifier.size(14.dp)) },
                    label = { Text("ম্যাপে সরান", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = false,
                    onClick = onAnchorHere,
                    leadingIcon = { Icon(Icons.Default.MyLocation, "Anchor icon to camera", modifier = Modifier.size(14.dp)) },
                    label = { Text("এখানে পিন", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = marker.showPulseRing,
                    onClick = { onUpdate(marker.copy(showPulseRing = !marker.showPulseRing)) },
                    label = { Text("পালস রিং", style = MaterialTheme.typography.labelSmall) }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "আকার: ${(marker.sizeScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(72.dp)
                )
                Slider(
                    value = marker.sizeScale,
                    onValueChange = { onUpdate(marker.copy(sizeScale = it.coerceIn(0.55f, 2.2f))) },
                    valueRange = 0.55f..2.2f,
                    colors = SliderDefaults.colors(thumbColor = c, activeTrackColor = c),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
