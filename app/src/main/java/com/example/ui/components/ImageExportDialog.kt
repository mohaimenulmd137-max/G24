package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlaceEntry
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.engine.ImageExportFormat
import com.example.engine.ImageExportRequest
import com.example.engine.ImageExportResolution
import com.example.engine.ImageExportUiState
import com.example.engine.MapCanvasRenderer
import com.example.engine.MapImageExporter
import com.example.model.AspectRatioPreset
import com.example.model.MapStyle
import com.example.model.VideoProject
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan

@Composable
fun ImageExportOptionsDialog(
    project: VideoProject,
    selectedScenePlace: String?,
    manualCamera: MapCanvasRenderer.CameraState?,
    extraPlaces: List<PlaceEntry>,
    onDismiss: () -> Unit,
    onExportImage: (ImageExportRequest) -> Unit
) {
    val activeScene = project.scenes.firstOrNull { it.placeName == selectedScenePlace } ?: project.scenes.firstOrNull()

    var captureCurrentTimeline by remember { mutableStateOf(true) }
    var locationSearch by remember { mutableStateOf("") }
    var chosenPlaceName by remember { mutableStateOf(activeScene?.placeName ?: "Dhaka") }
    var chosenSubtitle by remember { mutableStateOf(activeScene?.subtitle ?: "GeoMotion 4K Map") }
    var chosenLat by remember { mutableStateOf((manualCamera?.lat ?: activeScene?.lat ?: 23.8103).toString()) }
    var chosenLon by remember { mutableStateOf((manualCamera?.lon ?: activeScene?.lon ?: 90.4125).toString()) }
    var chosenZoom by remember { mutableFloatStateOf(manualCamera?.zoom ?: activeScene?.zoom ?: 7.5f) }
    var chosenTilt by remember { mutableFloatStateOf(manualCamera?.tiltDegrees ?: activeScene?.tiltDegrees ?: 22f) }
    var chosenBearing by remember { mutableFloatStateOf(manualCamera?.bearing ?: activeScene?.bearing ?: 0f) }

    var resolution by remember { mutableStateOf(ImageExportResolution.UHD_4K) }
    var format by remember { mutableStateOf(ImageExportFormat.PNG) }
    var aspectRatio by remember { mutableStateOf(project.aspectRatio) }
    var mapStyle by remember { mutableStateOf(project.mapStyle) }
    var showPlaceLabel by remember { mutableStateOf(true) }
    var highlightCountry by remember { mutableStateOf(activeScene?.highlightCountry) }
    var showCompass by remember { mutableStateOf(project.showCompass) }
    var showHud by remember { mutableStateOf(project.showCoordinatesHud) }
    var showGrid by remember { mutableStateOf(project.showGrid) }
    var cinemaFrame by remember { mutableStateOf(activeScene?.cinematicFrame ?: false) }
    var customOverlayTitle by remember { mutableStateOf("") }

    val matchingPlaces = remember(locationSearch, extraPlaces) {
        if (locationSearch.isBlank()) {
            WorldPlaces.searchPlaces("", limit = 8, extraPlaces = extraPlaces)
        } else {
            WorldPlaces.searchPlaces(locationSearch, limit = 10, extraPlaces = extraPlaces)
        }
    }

    val (outW, outH) = MapImageExporter.computeDimensions(aspectRatio, resolution)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CameraAlt, "Download High-Res Location Image", tint = TelemetryCyan)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("4K Location Image Studio", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "যেকোনো লোকেশন বা ম্যাপের হাই-রেজোলিউশন ছবি ডাউনলোড",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Source Mode (ছবির উৎস)", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = captureCurrentTimeline,
                        onClick = { captureCurrentTimeline = true },
                        label = { Text("Current Map Preview") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TelemetryCyan,
                            selectedLabelColor = StudioObsidian
                        ),
                        modifier = Modifier.weight(1f).testTag("img_source_current_chip")
                    )
                    FilterChip(
                        selected = !captureCurrentTimeline,
                        onClick = { captureCurrentTimeline = false },
                        label = { Text("Pick Any Location") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GpsEmerald,
                            selectedLabelColor = StudioObsidian
                        ),
                        modifier = Modifier.weight(1f).testTag("img_source_custom_chip")
                    )
                }

                if (!captureCurrentTimeline) {
                    OutlinedTextField(
                        value = locationSearch,
                        onValueChange = { locationSearch = it },
                        label = { Text("Search Place / Country / Sea (e.g., Red Sea, Dhaka, Tokyo)") },
                        leadingIcon = { Icon(Icons.Default.Search, "Search location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("img_location_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingPlaces.forEach { place ->
                            val picked = chosenPlaceName.equals(place.nameEn, ignoreCase = true)
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    chosenPlaceName = place.nameEn
                                    chosenSubtitle = "${place.nameBn} • ${place.country}"
                                    chosenLat = "%.4f".format(place.lat)
                                    chosenLon = "%.4f".format(place.lon)
                                    chosenZoom = place.defaultZoom
                                    highlightCountry = WorldAtlasData.findCountryHighlight(place.nameEn)?.let { place.nameEn }
                                },
                                label = { Text("${place.nameEn} (${place.nameBn})", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = chosenLat,
                            onValueChange = { chosenLat = it },
                            label = { Text("Lat") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = chosenLon,
                            onValueChange = { chosenLon = it },
                            label = { Text("Lon") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Zoom: ${"%.1f".format(chosenZoom)} • 3D Tilt: ${chosenTilt.toInt()}°", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = chosenZoom,
                        onValueChange = { chosenZoom = it },
                        valueRange = 1.5f..16.5f,
                        colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                    )
                    Slider(
                        value = chosenTilt,
                        onValueChange = { chosenTilt = it },
                        valueRange = 0f..55f,
                        colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber)
                    )
                }

                HorizontalDivider(color = StrokeSubtle)

                Text("Resolution (রেজোলিউশন: ${outW}×${outH})", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImageExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = resolution == res,
                            onClick = { resolution = res },
                            label = { Text(res.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TelemetryCyan,
                                selectedLabelColor = StudioObsidian
                            ),
                            modifier = Modifier.testTag("img_res_${res.name}")
                        )
                    }
                }

                Text("Aspect Ratio & Format (অনুপাত ও ফরম্যাট)", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AspectRatioPreset.entries.forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            onClick = { aspectRatio = ratio },
                            label = { Text(ratio.label) }
                        )
                    }
                    ImageExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt.extension.uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GpsEmerald,
                                selectedLabelColor = StudioObsidian
                            ),
                            modifier = Modifier.testTag("img_fmt_${fmt.name}")
                        )
                    }
                }

                Text("Map Layer Style (ম্যাপ স্টাইল)", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapStyle.entries.forEach { st ->
                        FilterChip(
                            selected = mapStyle == st,
                            onClick = { mapStyle = st },
                            label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = customOverlayTitle,
                    onValueChange = { customOverlayTitle = it },
                    label = { Text("Optional Banner Title (ঐচ্ছিক শিরোনাম)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ImageToggleRow("Place Labels & Pins", showPlaceLabel) { showPlaceLabel = it }
                ImageToggleRow("Cinema Letterbox Frame", cinemaFrame) { cinemaFrame = it }
                ImageToggleRow("Compass Rose", showCompass) { showCompass = it }
                ImageToggleRow("GPS Coordinates HUD", showHud) { showHud = it }
                ImageToggleRow("Lat/Lon Grid Lines", showGrid) { showGrid = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val latVal = chosenLat.toDoubleOrNull()?.coerceIn(-85.0, 85.0) ?: (activeScene?.lat ?: 23.8103)
                    val lonVal = chosenLon.toDoubleOrNull()?.coerceIn(-180.0, 180.0) ?: (activeScene?.lon ?: 90.4125)
                    onExportImage(
                        ImageExportRequest(
                            captureCurrentTimeline = captureCurrentTimeline,
                            placeName = if (captureCurrentTimeline) (activeScene?.placeName ?: project.title) else chosenPlaceName,
                            subtitle = if (captureCurrentTimeline) (activeScene?.subtitle.orEmpty()) else chosenSubtitle,
                            lat = latVal,
                            lon = lonVal,
                            zoom = chosenZoom,
                            tiltDegrees = chosenTilt,
                            bearing = chosenBearing,
                            mapStyle = mapStyle,
                            aspectRatio = aspectRatio,
                            resolution = resolution,
                            format = format,
                            highlightCountry = highlightCountry,
                            showPlaceLabel = showPlaceLabel,
                            showCompass = showCompass,
                            showCoordinatesHud = showHud,
                            showGrid = showGrid,
                            cinematicFrame = cinemaFrame,
                            useRealMapTiles = project.useRealMapTiles,
                            tileDetailBoost = if (resolution == ImageExportResolution.UHD_4K) 2 else 1,
                            customOverlayTitle = customOverlayTitle.trim()
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian),
                modifier = Modifier.testTag("confirm_image_export_button")
            ) {
                Icon(Icons.Default.Download, "Download High-Res Image", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download ${resolution.label}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ImageToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = StudioObsidian,
                checkedTrackColor = TelemetryCyan
            )
        )
    }
}

@Composable
fun ImageExportProgressDialog(
    state: ImageExportUiState,
    onDismiss: () -> Unit
) {
    if (state is ImageExportUiState.Idle) return
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { if (state !is ImageExportUiState.Rendering) onDismiss() },
        containerColor = StudioSurface,
        title = {
            Text(
                text = when (state) {
                    is ImageExportUiState.Rendering -> "Generating High-Res Map Image..."
                    is ImageExportUiState.Success -> "Saved 4K Image to Gallery!"
                    is ImageExportUiState.Error -> "Image Export Failed"
                    ImageExportUiState.Idle -> ""
                },
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            when (state) {
                is ImageExportUiState.Rendering -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            color = TelemetryCyan,
                            trackColor = StudioSurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(state.stageLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is ImageExportUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, "Image saved", tint = GpsEmerald)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${state.locationTitle} • ${state.widthPx}×${state.heightPx} (${"%.2f".format(state.fileSizeMb)} MB)",
                                color = GpsEmerald,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Surface(
                            color = StudioObsidian,
                            border = BorderStroke(1.dp, StrokeSubtle),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pictures/GeoMotion গ্যালারিতে হাই-রেজোলিউশন ছবি সেভ হয়েছে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        if (state.mediaUriString != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = state.mimeType
                                            putExtra(Intent.EXTRA_STREAM, Uri.parse(state.mediaUriString))
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Map Image"))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Default.Share, "Share image", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(state.mediaUriString), state.mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(viewIntent) }
                                    },
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Default.Image, "Open gallery image", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("View")
                                }
                            }
                        }
                    }
                }
                is ImageExportUiState.Error -> Text(state.message, color = BeatCoral)
                ImageExportUiState.Idle -> {}
            }
        },
        confirmButton = {
            if (state !is ImageExportUiState.Rendering) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
