package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlaceEntry
import com.example.data.WorldPlaces
import com.example.model.ExportResolution
import com.example.model.ExportUiState
import com.example.model.MapStyle
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceSearchSheet(
    asCountryHighlight: Boolean,
    onDismiss: () -> Unit,
    onSelectPlace: (PlaceEntry) -> Unit,
    onAddCustomCoordinate: (name: String, lat: Double, lon: Double) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var customLat by remember { mutableStateOf("") }
    var customLon by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var showCustomCoord by remember { mutableStateOf(false) }

    val results = remember(query, asCountryHighlight) {
        val base = WorldPlaces.searchPlaces(query, limit = 40)
        if (asCountryHighlight && query.isBlank()) {
            base.filter { it.category == "Country" } + base.filter { it.category != "Country" }
        } else {
            base
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (asCountryHighlight) "Select Country to Highlight" else "Search Any Place on Earth",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = { showCustomCoord = !showCustomCoord }) {
                    Text(if (showCustomCoord) "Search List" else "Enter Lat/Lon")
                }
            }

            if (showCustomCoord) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Place Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customLat,
                        onValueChange = { customLat = it },
                        label = { Text("Latitude (-85..85)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customLon,
                        onValueChange = { customLon = it },
                        label = { Text("Longitude (-180..180)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val lat = customLat.toDoubleOrNull()
                        val lon = customLon.toDoubleOrNull()
                        if (lat != null && lon != null && lat in -85.0..85.0 && lon in -180.0..180.0) {
                            onAddCustomCoordinate(customName.ifBlank { "Custom Pin" }, lat, lon)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Add Coordinate Scene")
                }
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search city, country, landmark (বাংলা বা English)...") },
                    leadingIcon = { Icon(Icons.Default.Search, "Search places") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("place_search_field")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(results) { place ->
                        Surface(
                            color = StudioSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPlace(place)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${place.nameEn} (${place.nameBn})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${place.country} • ${place.category} • ${"%.2f".format(place.lat)}°, ${"%.2f".format(place.lon)}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = "Add ${place.nameEn}",
                                    tint = TelemetryCyan
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ExportOptionsDialog(
    project: VideoProject,
    onDismiss: () -> Unit,
    onStartExport: (fps: Int, resolution: ExportResolution) -> Unit
) {
    var selectedRes by remember { mutableStateOf(ExportResolution.HD_720P) }
    var selectedFps by remember { mutableIntStateOf(if (project.totalDurationMs > 300_000L) 15 else 24) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Export MP4 Settings", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Total Duration: ${formatDurationHms(project.totalDurationMs)} • ${project.scenes.size} scenes • ${project.aspectRatio.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TelemetryCyan
                )
                Text("Resolution", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = selectedRes == res,
                            onClick = { selectedRes = res },
                            label = { Text(res.label.substringBefore(" ")) }
                        )
                    }
                }
                Text("Frame Rate (FPS)", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 24, 30).forEach { fps ->
                        FilterChip(
                            selected = selectedFps == fps,
                            onClick = { selectedFps = fps },
                            label = { Text("$fps FPS") }
                        )
                    }
                }
                if (project.totalDurationMs > 300_000L) {
                    Text(
                        text = "Tip: 15 FPS & 540p renders long 5m–60m videos much faster.",
                        style = MaterialTheme.typography.labelSmall,
                        color = RouteAmber
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onStartExport(selectedFps, selectedRes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian)
            ) {
                Text("Start Render")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ExportProgressDialog(
    state: ExportUiState,
    onCancelExport: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state is ExportUiState.Idle) return
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = {
            if (state !is ExportUiState.Exporting) onDismiss()
        },
        containerColor = StudioSurface,
        title = {
            Text(
                text = when (state) {
                    is ExportUiState.Exporting -> "Exporting MP4 Video..."
                    is ExportUiState.Success -> "Video Exported!"
                    is ExportUiState.Error -> "Export Failed"
                    ExportUiState.Idle -> ""
                },
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            when (state) {
                is ExportUiState.Exporting -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            color = TelemetryCyan,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text(
                            text = "${(state.progress * 100).toInt()}% • ${state.stageLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TelemetryCyan
                        )
                    }
                }
                is ExportUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, "Export success", tint = GpsEmerald)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Saved to Movies/GeoMotion (${"%.2f".format(state.fileSizeMb)} MB • ${formatDurationHms(state.durationMs)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GpsEmerald
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.mediaUriString != null) {
                                Button(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, Uri.parse(state.mediaUriString))
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share GeoMotion Video"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Icon(Icons.Default.Share, "Share video", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share")
                                }

                                OutlinedButton(
                                    onClick = {
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(state.mediaUriString), "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(viewIntent) }
                                    },
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Icon(Icons.Default.PlayCircle, "Play exported video", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play")
                                }
                            }
                        }
                    }
                }
                is ExportUiState.Error -> Text(state.message, color = BeatCoral)
                ExportUiState.Idle -> {}
            }
        },
        confirmButton = {
            if (state is ExportUiState.Exporting) {
                TextButton(onClick = onCancelExport) { Text("Cancel Export", color = BeatCoral) }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsSheet(
    savedProjects: List<VideoProject>,
    onDismiss: () -> Unit,
    onLoadProject: (VideoProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onLoadTemplate: (title: String, places: List<String>, style: MapStyle, durationSec: Int) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Projects & Starter Templates", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
            }

            Text("One-Tap Templates", style = MaterialTheme.typography.labelMedium, color = RouteAmber)

            val templates = listOf(
                Triple("Bangladesh Satellite Tour", listOf("Bangladesh", "Dhaka", "Sylhet", "Sajek Valley", "Cox's Bazar"), MapStyle.SATELLITE_HYBRID),
                Triple("Global Capitals Dark Fly-Over", listOf("Dhaka", "Dubai", "Istanbul", "London", "New York"), MapStyle.TACTICAL_DARK),
                Triple("Asia Street & Heritage", listOf("Dhaka", "Singapore", "Tokyo", "Seoul"), MapStyle.REAL_STREET_OSM)
            )
            templates.forEach { (title, places, style) ->
                Surface(
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StrokeSubtle),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onLoadTemplate(title, places, style, 20)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Public, title, tint = TelemetryCyan)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleSmall)
                            Text(places.joinToString(" → "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            HorizontalDivider(color = StrokeSubtle)

            Text("Saved Drafts (${savedProjects.size})", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(savedProjects) { proj ->
                    Surface(
                        color = StudioObsidian,
                        border = BorderStroke(1.dp, StrokeSubtle),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLoadProject(proj)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.FolderOpen, proj.title, tint = RouteAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(proj.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        text = "${proj.scenes.size} scenes • ${formatDurationHms(proj.totalDurationMs)} • ${proj.mapStyle.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Default.DeleteOutline, "Delete project", tint = BeatCoral)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
