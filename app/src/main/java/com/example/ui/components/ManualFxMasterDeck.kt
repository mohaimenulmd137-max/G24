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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnimationScene
import com.example.model.DayNightMode
import com.example.model.DocumentaryIconType
import com.example.model.DragOverlayTarget
import com.example.model.LaunchPattern
import com.example.model.MapCalloutOverlay
import com.example.model.MapLabelFont
import com.example.model.RangeRingOverlay
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.StatCounterOverlay
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.VehicleType
import com.example.model.WeatherEffect
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan

/**
 * Unified All-Effects Manual Control Center ("সব ইফেক্ট ম্যানুয়াল কন্ট্রোল").
 * Gives creators 100% manual control over every animation, vehicle, camera style,
 * documentary overlay, missile wave, radar range, and SFX without typing any prompt.
 */
@Composable
fun ManualFxMasterDeck(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit,
    onAddPhotoPinsClick: () -> Unit = {},
    onMovePhotoPinOnMap: (DragOverlayTarget.PhotoPin) -> Unit = {},
    onAnchorPhotoPinToCamera: (pinId: String) -> Unit = {},
    onDeletePhotoPin: (pinId: String) -> Unit = {},
    onClearPhotoPins: () -> Unit = {},
    onStartDrawZone: () -> Unit = {},
    onUndoLastZonePoint: () -> Unit = {},
    onMoveZoneLabel: (DragOverlayTarget.ZoneLabel) -> Unit = {},
    onAddIconMarker: (DocumentaryIconType) -> Unit = {},
    onMoveIconMarker: (DragOverlayTarget.IconMarker) -> Unit = {},
    onAnchorIconMarker: (markerId: String) -> Unit = {},
    onPickCutawayImage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("manual_fx_deck_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesomeMotion,
                        contentDescription = "All Manual Animation Effects",
                        tint = TelemetryCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "All Manual Effects Studio (সব ইফেক্ট ম্যানুয়াল)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TelemetryCyan
                        )
                        Text(
                            text = "সব অ্যানিমেশন ও ইফেক্ট নিজে হাতে অন/অফ ও কাস্টমাইজ করুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand or collapse FX studio"
                )
            }

            if (!expanded) return@Column

            // 1. One-Tap Manual FX Combos (Apply complete effect bundles manually)
            Text("Quick Manual FX Presets (১ ক্লিকে ইফেক্ট সেট)", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SuggestionChip(
                    onClick = {
                        onUpdateScene(
                            scene.copy(
                                sceneType = SceneType.ROUTE_JOURNEY,
                                vehicleType = VehicleType.SHIP,
                                trailLineStyle = TrailLineStyle.FLOW_ARROW,
                                trailDirection = TrailDirection.ROUND_TRIP,
                                kenBurnsDrift = true,
                                cinematicFrame = true,
                                lowerThirdText = scene.lowerThirdText ?: "${scene.placeName} • Trade Corridor"
                            )
                        )
                    },
                    label = { Text("বাণিজ্য রুট + Flow Arrow") },
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = StudioSurfaceElevated),
                    modifier = Modifier.testTag("fx_preset_trade")
                )
                SuggestionChip(
                    onClick = {
                        onUpdateScene(
                            scene.copy(
                                sceneType = SceneType.COUNTRY_HIGHLIGHT,
                                countryPopOut3D = true,
                                cinematicFrame = true,
                                kenBurnsDrift = true,
                                tiltDegrees = maxOf(34f, scene.tiltDegrees),
                                dimSurroundings = true,
                                highlightCountry = scene.highlightCountry ?: scene.placeName
                            )
                        )
                    },
                    label = { Text("3D পপ-আউট + সিনেমা + স্পটলাইট") },
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = StudioSurfaceElevated),
                    modifier = Modifier.testTag("fx_preset_3d_doc")
                )
                SuggestionChip(
                    onClick = {
                        onUpdateScene(
                            scene.copy(
                                sceneType = SceneType.ROUTE_JOURNEY,
                                vehicleType = VehicleType.MISSILE,
                                missileCount = 5,
                                launchPattern = LaunchPattern.SEQUENTIAL,
                                impactCraterFire = true,
                                impactSmokeEnabled = true,
                                impactCameraShake = true,
                                tiltDegrees = maxOf(28f, scene.tiltDegrees)
                            )
                        )
                    },
                    label = { Text("মিসাইল হামলা + বিস্ফোরণ") },
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = StudioSurfaceElevated),
                    modifier = Modifier.testTag("fx_preset_missile")
                )
                SuggestionChip(
                    onClick = {
                        onUpdateScene(
                            scene.copy(
                                vehicleType = VehicleType.SATELLITE,
                                rangeRing = scene.rangeRing ?: RangeRingOverlay(
                                    centerName = scene.placeName,
                                    centerLat = scene.lat,
                                    centerLon = scene.lon,
                                    radiusKm = 1800.0
                                ),
                                statCounter = scene.statCounter ?: StatCounterOverlay(
                                    label = "Live Metric",
                                    startValue = 0.0,
                                    endValue = 100.0,
                                    suffix = "%"
                                )
                            )
                        )
                    },
                    label = { Text("গোয়েন্দা স্যাটেলাইট + রাডার + লাইভ সংখ্যা") },
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = StudioSurfaceElevated),
                    modifier = Modifier.testTag("fx_preset_spy_stat")
                )
                SuggestionChip(
                    onClick = {
                        onUpdateScene(
                            scene.copy(
                                vehicleType = VehicleType.ARMY,
                                emergeOriginFromMap = true,
                                trailLineStyle = TrailLineStyle.SOLID
                            )
                        )
                    },
                    label = { Text("ম্যাপ থেকে উঠে সেনা মার্চ") },
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = StudioSurfaceElevated),
                    modifier = Modifier.testTag("fx_preset_army")
                )
            }

            HorizontalDivider(color = StrokeSubtle)

            // 2. All Documentary & Cinematic Switches
            Text("Documentary & Pro Effects (ডকুমেন্টারি ও প্রো ইফেক্ট)", style = MaterialTheme.typography.labelMedium, color = GpsEmerald)
            InspectorToggleRow(
                label = "3D Country Pop-Out (থ্রিডি ভাসমান দেশ)",
                checked = scene.countryPopOut3D,
                onToggle = {
                    val next = !scene.countryPopOut3D
                    onUpdateScene(
                        scene.copy(
                            countryPopOut3D = next,
                            highlightCountry = if (next) (scene.highlightCountry ?: scene.placeName) else scene.highlightCountry
                        )
                    )
                }
            )
            InspectorToggleRow(
                label = "Cinema Letterbox Black Bars (সিনেমা ফ্রেম)",
                checked = scene.cinematicFrame,
                onToggle = { onUpdateScene(scene.copy(cinematicFrame = !scene.cinematicFrame)) }
            )
            InspectorToggleRow(
                label = "Ken Burns Slow Smooth Zoom (ধীরে স্মুথ জুম)",
                checked = scene.kenBurnsDrift,
                onToggle = { onUpdateScene(scene.copy(kenBurnsDrift = !scene.kenBurnsDrift)) }
            )
            InspectorToggleRow(
                label = "Spotlight Dim Surroundings (চারপাশ অন্ধকার)",
                checked = scene.dimSurroundings,
                onToggle = { onUpdateScene(scene.copy(dimSurroundings = !scene.dimSurroundings)) }
            )
            InspectorToggleRow(
                label = "Follow Action Camera (যানবাহনের সাথে ক্যামেরা)",
                checked = scene.followActionCamera,
                onToggle = { onUpdateScene(scene.copy(followActionCamera = !scene.followActionCamera)) }
            )
            InspectorToggleRow(
                label = "Emerge From Map (মাটি ভেদ করে উঠে হাঁটা)",
                checked = scene.emergeOriginFromMap,
                onToggle = { onUpdateScene(scene.copy(emergeOriginFromMap = !scene.emergeOriginFromMap)) }
            )

            HorizontalDivider(color = StrokeSubtle)

            // 2b. Weather (Moving Clouds, Rain, Storm) & Day-Night Sun/Shadow Lighting
            WeatherAndLightingPickerSection(
                scene = scene,
                onUpdateScene = onUpdateScene
            )

            HorizontalDivider(color = StrokeSubtle)

            // 2c. Multi-Font Bengali Label Typography Picker
            BengaliFontPickerSection(
                scene = scene,
                onUpdateScene = onUpdateScene
            )

            HorizontalDivider(color = StrokeSubtle)

            // 3. Vehicle & Trail Path Controls
            Text("Vehicle / Force (যানবাহন / বাহিনী)", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VehicleType.entries.forEach { vt ->
                    FilterChip(
                        selected = scene.vehicleType == vt,
                        onClick = { onUpdateScene(scene.copy(vehicleType = vt)) },
                        label = { Text("${vt.displayName} (${vt.bengaliName})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TelemetryCyan,
                            selectedLabelColor = StudioObsidian
                        )
                    )
                }
            }

            Text("Trail / Corridor Style & Direction (পথের ধরন)", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrailLineStyle.entries.forEach { ts ->
                    FilterChip(
                        selected = scene.trailLineStyle == ts,
                        onClick = { onUpdateScene(scene.copy(trailLineStyle = ts)) },
                        label = { Text(ts.displayName, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                TrailDirection.entries.forEach { td ->
                    FilterChip(
                        selected = scene.trailDirection == td,
                        onClick = { onUpdateScene(scene.copy(trailDirection = td)) },
                        label = { Text(td.displayName, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RouteAmber,
                            selectedLabelColor = StudioObsidian
                        )
                    )
                }
            }

            HorizontalDivider(color = StrokeSubtle)

            // 4. Live Counter, Radar Range, Year Ticker & Alert Callout Toggles + Custom Inputs
            Surface(
                color = StudioObsidian,
                border = BorderStroke(1.dp, StrokeSubtle),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val hasCounter = scene.statCounter != null
                    InspectorToggleRow(
                        label = "Live Stat Counter (লাইভ সংখ্যা কাউন্টার)",
                        checked = hasCounter,
                        onToggle = {
                            onUpdateScene(
                                scene.copy(
                                    statCounter = if (!hasCounter) StatCounterOverlay("Live Metric", 0.0, 100.0, "%") else null
                                )
                            )
                        }
                    )
                    if (scene.statCounter != null) {
                        val sc = scene.statCounter
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = sc.label,
                                onValueChange = { onUpdateScene(scene.copy(statCounter = sc.copy(label = it))) },
                                label = { Text("Label") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = sc.endValue.toInt().toString(),
                                onValueChange = {
                                    val v = it.toDoubleOrNull() ?: sc.endValue
                                    onUpdateScene(scene.copy(statCounter = sc.copy(endValue = v)))
                                },
                                label = { Text("Target") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = sc.suffix,
                                onValueChange = { onUpdateScene(scene.copy(statCounter = sc.copy(suffix = it))) },
                                label = { Text("Unit") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                        }
                    }

                    val hasRadar = scene.rangeRing != null
                    InspectorToggleRow(
                        label = "Radar Range Circle (রাডার/রেঞ্জ বৃত্ত)",
                        checked = hasRadar,
                        onToggle = {
                            onUpdateScene(
                                scene.copy(
                                    rangeRing = if (!hasRadar) RangeRingOverlay(
                                        centerName = scene.placeName,
                                        centerLat = scene.lat,
                                        centerLon = scene.lon,
                                        radiusKm = 1500.0
                                    ) else null
                                )
                            )
                        }
                    )
                    if (scene.rangeRing != null) {
                        val rr = scene.rangeRing
                        Text("Radius: ${rr.radiusKm.toInt()} km", style = MaterialTheme.typography.labelSmall, color = BeatCoral)
                        Slider(
                            value = rr.radiusKm.toFloat().coerceIn(100f, 8000f),
                            onValueChange = { onUpdateScene(scene.copy(rangeRing = rr.copy(radiusKm = it.toDouble()))) },
                            valueRange = 100f..8000f,
                            colors = SliderDefaults.colors(thumbColor = BeatCoral, activeTrackColor = BeatCoral)
                        )
                    }

                    val hasYear = scene.startYear != null
                    InspectorToggleRow(
                        label = "Year Timeline Ticker (সাল গণনা)",
                        checked = hasYear,
                        onToggle = {
                            onUpdateScene(
                                scene.copy(
                                    startYear = if (!hasYear) 1971 else null,
                                    endYear = if (!hasYear) 2025 else null
                                )
                            )
                        }
                    )
                    if (scene.startYear != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = scene.startYear.toString(),
                                onValueChange = {
                                    it.toIntOrNull()?.let { y -> onUpdateScene(scene.copy(startYear = y)) }
                                },
                                label = { Text("Start Year") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = (scene.endYear ?: scene.startYear).toString(),
                                onValueChange = {
                                    it.toIntOrNull()?.let { y -> onUpdateScene(scene.copy(endYear = y)) }
                                },
                                label = { Text("End Year") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val hasCallout = scene.calloutOverlay != null
                    InspectorToggleRow(
                        label = "Arrow Callout / Alert Pin (তীর ও সতর্কতা)",
                        checked = hasCallout,
                        onToggle = {
                            onUpdateScene(
                                scene.copy(
                                    calloutOverlay = if (!hasCallout) MapCalloutOverlay(
                                        text = "${scene.placeName} Focus",
                                        targetLat = scene.lat,
                                        targetLon = scene.lon,
                                        isAlert = false
                                    ) else null
                                )
                            )
                        }
                    )
                    if (scene.calloutOverlay != null) {
                        val co = scene.calloutOverlay
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = co.text,
                                onValueChange = { onUpdateScene(scene.copy(calloutOverlay = co.copy(text = it))) },
                                label = { Text("Callout Text") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = co.isAlert,
                                onClick = { onUpdateScene(scene.copy(calloutOverlay = co.copy(isAlert = !co.isAlert))) },
                                label = { Text("Alert") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeatCoral,
                                    selectedLabelColor = StudioObsidian
                                )
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = StrokeSubtle)

            // 4b. Circular Photo Pop-Up Pins (ফটো পিন • গোল ছবি পপ-আপ)
            PhotoPinsControlSection(
                scene = scene,
                onUpdateScene = onUpdateScene,
                onAddPhotosClick = onAddPhotoPinsClick,
                onMovePinOnMap = onMovePhotoPinOnMap,
                onAnchorPinToCamera = onAnchorPhotoPinToCamera,
                onDeletePin = onDeletePhotoPin,
                onClearAllPins = onClearPhotoPins
            )

            HorizontalDivider(color = StrokeSubtle)

            // 4c. Documentary Pro Studio (Zones, 10 Vector Icons, Cutaway B-Roll Image Card)
            DocumentaryProStudioSection(
                scene = scene,
                onUpdateScene = onUpdateScene,
                onStartDrawZone = onStartDrawZone,
                onUndoLastZonePoint = onUndoLastZonePoint,
                onMoveZoneLabel = onMoveZoneLabel,
                onAddIconMarker = onAddIconMarker,
                onMoveIconMarker = onMoveIconMarker,
                onAnchorIconMarker = onAnchorIconMarker,
                onPickCutawayImage = onPickCutawayImage
            )

            HorizontalDivider(color = StrokeSubtle)

            // 5. Clip Sound VFX Selector right in Manual Studio
            Text("Clip Sound VFX (ক্লিপের সাউন্ড ইফেক্ট)", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SfxStyle.entries.forEach { sfx ->
                    FilterChip(
                        selected = scene.sfxStyleOverride == sfx,
                        onClick = { onUpdateScene(scene.copy(sfxStyleOverride = sfx, sfxEnabled = sfx != SfxStyle.QUIET)) },
                        label = { Text(sfx.bengaliName, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RouteAmber,
                            selectedLabelColor = StudioObsidian
                        )
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onUpdateScene(
                        scene.copy(
                            countryPopOut3D = false,
                            cinematicFrame = false,
                            kenBurnsDrift = false,
                            dimSurroundings = false,
                            followActionCamera = false,
                            emergeOriginFromMap = false,
                            impactCraterFire = false,
                            impactSmokeEnabled = false,
                            impactCameraShake = false,
                            weatherEffect = WeatherEffect.NONE,
                            dayNightMode = DayNightMode.OFF,
                            statCounter = null,
                            rangeRing = null,
                            calloutOverlay = null,
                            startYear = null,
                            endYear = null,
                            hookTitleText = null,
                            lowerThirdText = null,
                            customZones = emptyList(),
                            iconMarkers = emptyList(),
                            cutawayCard = null
                        )
                    )
                },
                border = BorderStroke(1.dp, BeatCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(40.dp).testTag("clear_all_fx_button")
            ) {
                Text("Reset All Effects on This Clip", color = BeatCoral, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun WeatherAndLightingPickerSection(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Cloud, "Weather effects", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Weather Atmosphere (মেঘ ও বৃষ্টি ইফেক্ট)", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeatherEffect.entries.forEach { wf ->
                FilterChip(
                    selected = scene.weatherEffect == wf,
                    onClick = { onUpdateScene(scene.copy(weatherEffect = wf)) },
                    label = { Text("${wf.bengaliName} (${wf.displayName})", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TelemetryCyan,
                        selectedLabelColor = StudioObsidian
                    ),
                    modifier = Modifier.testTag("weather_chip_${wf.name}")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.WbTwilight, "Day-Night lighting", tint = RouteAmber, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Day-Night Sun & Shadow (দিন-রাতের আলো)", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DayNightMode.entries.forEach { dn ->
                FilterChip(
                    selected = scene.dayNightMode == dn,
                    onClick = { onUpdateScene(scene.copy(dayNightMode = dn)) },
                    label = { Text(dn.bengaliName, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RouteAmber,
                        selectedLabelColor = StudioObsidian
                    ),
                    modifier = Modifier.testTag("day_night_chip_${dn.name}")
                )
            }
        }
    }
}

@Composable
internal fun BengaliFontPickerSection(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.FontDownload, "Bengali label font picker", tint = GpsEmerald, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Map Label Bengali Font (বাংলা ফন্ট বাছাই)", style = MaterialTheme.typography.labelMedium, color = GpsEmerald)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapLabelFont.entries.forEach { fontOption ->
                val composeFamily = remember(fontOption) { fontOption.toComposeFontFamily() }
                FilterChip(
                    selected = scene.labelFont == fontOption,
                    onClick = { onUpdateScene(scene.copy(labelFont = fontOption)) },
                    label = {
                        Text(
                            text = fontOption.bengaliName,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = composeFamily)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GpsEmerald,
                        selectedLabelColor = StudioObsidian
                    ),
                    modifier = Modifier.testTag("label_font_chip_${fontOption.name}")
                )
            }
        }
    }
}

internal fun MapLabelFont.toComposeFontFamily(): FontFamily = when (this) {
    MapLabelFont.DEFAULT_SANS -> FontFamily.SansSerif
    MapLabelFont.NOTO_SANS_BENGALI -> FontFamily(Font(R.font.noto_sans_bengali))
    MapLabelFont.NOTO_SERIF_BENGALI -> FontFamily(Font(R.font.noto_serif_bengali))
    MapLabelFont.HIND_SILIGURI -> FontFamily(Font(R.font.hind_siliguri))
    MapLabelFont.ATMA -> FontFamily(Font(R.font.atma))
    MapLabelFont.MINA -> FontFamily(Font(R.font.mina))
}
