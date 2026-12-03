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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import kotlinx.coroutines.launch
import com.example.engine.AdaptivePreferenceEngine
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
    title: String = "Search Any Place on Earth",
    asCountryHighlight: Boolean,
    extraPlaces: List<PlaceEntry> = emptyList(),
    onDismiss: () -> Unit,
    onSelectPlace: (PlaceEntry) -> Unit,
    onAddCustomCoordinate: (name: String, lat: Double, lon: Double) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var customLat by remember { mutableStateOf("") }
    var customLon by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var showCustomCoord by remember { mutableStateOf(false) }
    var onlineResults by remember { mutableStateOf<List<PlaceEntry>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    val sheetScope = androidx.compose.runtime.rememberCoroutineScope()

    val localResults = remember(query, asCountryHighlight, extraPlaces) {
        val base = WorldPlaces.searchPlaces(query, limit = 40, extraPlaces = extraPlaces)
        if (asCountryHighlight && query.isBlank()) {
            base.filter { it.category == "Country" } + base.filter { it.category != "Country" }
        } else {
            base
        }
    }
    val results = remember(localResults, onlineResults) {
        (localResults + onlineResults).distinctBy {
            "${it.nameEn.lowercase()}_${"%.2f".format(it.lat)}_${"%.2f".format(it.lon)}"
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
                    text = if (asCountryHighlight && title == "Search Any Place on Earth") "Select Country to Highlight" else title,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            if (it.isBlank()) onlineResults = emptyList()
                        },
                        placeholder = { Text("Search city, country, landmark...") },
                        leadingIcon = { Icon(Icons.Default.Search, "Search places") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("place_search_field")
                    )
                    if (query.trim().length >= 2) {
                        OutlinedButton(
                            onClick = {
                                if (!isSearchingOnline) {
                                    isSearchingOnline = true
                                    sheetScope.launch {
                                        onlineResults = com.example.engine.GeoNetworkHelper.searchOnlinePlaces(query, limit = 10)
                                        isSearchingOnline = false
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, TelemetryCyan)
                        ) {
                            Text(if (isSearchingOnline) "..." else "Online", color = TelemetryCyan)
                        }
                    }
                }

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
            val pxW = ((project.aspectRatio.widthPx * selectedRes.scaleFactor).toInt() / 16) * 16
            val pxH = ((project.aspectRatio.heightPx * selectedRes.scaleFactor).toInt() / 16) * 16
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Total Duration: ${formatDurationHms(project.totalDurationMs)} • ${project.scenes.size} scenes • ${project.aspectRatio.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TelemetryCyan
                )
                Text("Resolution (${pxW}×${pxH} px)", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExportResolution.entries.forEach { res ->
                        val chipTitle = if (res == ExportResolution.UHD_4K) "4K UHD" else res.label.substringBefore(" ")
                        FilterChip(
                            selected = selectedRes == res,
                            onClick = { selectedRes = res },
                            label = { Text(chipTitle) }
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
                if (selectedRes == ExportResolution.UHD_4K) {
                    Text(
                        text = "4K Ultra HD (${pxW}×${pxH}) sharpens tiles, labels & borders. Falls back cleanly to 1080p if device encoder lacks 4K.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan
                    )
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
                        Surface(
                            color = StudioSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StrokeSubtle)
                        ) {
                            Text(
                                text = "Background Export Active: আপনি অ্যাপ মিনিমাইজ করলেও নোটিফিকেশনে ভিডিও রেন্ডার হতে থাকবে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = GpsEmerald,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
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

@Composable
fun TeachPlaceDialog(
    learnedPlaces: List<PlaceEntry>,
    learnedRules: List<AdaptivePreferenceEngine.LearnedRule>,
    initialLat: Double,
    initialLon: Double,
    onDismiss: () -> Unit,
    onTeachPlace: (nameEn: String, nameBn: String, aliasesCsv: String, lat: Double, lon: Double) -> Unit,
    onDeletePlace: (String) -> Unit,
    onTeachRule: (phrase: String, intentTag: String) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var nameEn by remember { mutableStateOf("") }
    var nameBn by remember { mutableStateOf("") }
    var aliases by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("%.5f".format(initialLat)) }
    var lonText by remember { mutableStateOf("%.5f".format(initialLon)) }

    var rulePhrase by remember { mutableStateOf("") }
    var selectedIntentTag by remember { mutableStateOf("COLOR_RED") }

    val intentOptions = remember {
        listOf(
            "COLOR_RED" to "লাল রঙ (Red)",
            "COLOR_BLUE" to "নীল রঙ (Blue)",
            "COLOR_GREEN" to "সবুজ রঙ (Green)",
            "COLOR_YELLOW" to "হলুদ রঙ (Yellow)",
            "COLOR_PINK" to "গোলাপি রঙ (Pink)",
            "COLOR_ORANGE" to "কমলা রঙ (Orange)",
            "COLOR_PURPLE" to "বেগুনি রঙ (Purple)",
            "COLOR_WHITE" to "সাদা রঙ (White)",
            "DRAW_COUNTRY" to "দেশ আঁকো/আন্ডারলাইন",
            "DRAW_SLOW" to "আস্তে আঁকো (Slow)",
            "COMPARE_BOTH" to "দুটো একসাথে দেখাও",
            "VEHICLE_AIRPLANE" to "বিমান (Airplane)",
            "VEHICLE_CAR" to "গাড়ি (Car)",
            "VEHICLE_SHIP" to "জাহাজ (Ship)",
            "VEHICLE_TRAIN" to "ট্রেন (Train)",
            "VEHICLE_DRONE" to "ড্রোন (Drone)",
            "VEHICLE_ARMY" to "সেনাবাহিনী (Army Squad)",
            "VEHICLE_PEOPLE" to "মানুষজন / দলবল (People)",
            "VEHICLE_MISSILE" to "মিসাইল / রকেট (Missile)",
            "VEHICLE_TANK" to "ট্যাংক (Tank)",
            "VEHICLE_SUBMARINE" to "সাবমেরিন (Submarine)",
            "VEHICLE_SATELLITE" to "স্যাটেলাইট (Satellite)",
            "MISSILE_IMPACT" to "ভূখণ্ডে গর্ত ও আগুন (Impact)",
            "EMERGE_FROM_MAP" to "ম্যাপ থেকে উঠে হাঁটবে",
            "DUAL_PREPARATION_CAM" to "দুজনের প্রস্তুতি একসাথে দেখাও",
            "BLANK_PAUSE" to "কিছু দেখাবে না (Pause)"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Train GeoMotion Brain (অ্যাপকে শেখান)", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Place / Alias (স্থান)") },
                        modifier = Modifier.weight(1f).testTag("teach_tab_place")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Command / Color (নিয়ম)") },
                        modifier = Modifier.weight(1f).testTag("teach_tab_rule")
                    )
                }

                if (selectedTab == 0) {
                    Text(
                        text = "নতুন গ্রাম, বাজার, দর্শনীয় স্থান বা নিজের পছন্দের ডাকনাম/বানান শেখালে অ্যাপ অফলাইনেই চিরদিনের জন্য মনে রাখবে।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text("English Name (যেমন: My Village)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("teach_place_en_input")
                    )
                    OutlinedTextField(
                        value = nameBn,
                        onValueChange = { nameBn = it },
                        label = { Text("বাংলা নাম (যেমন: আমার গ্রাম)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("teach_place_bn_input")
                    )
                    OutlinedTextField(
                        value = aliases,
                        onValueChange = { aliases = it },
                        label = { Text("Aliases / বানান (কমা দিয়ে, যেমন: gram, বাড়ি)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("teach_place_aliases_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text("Latitude") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lonText,
                            onValueChange = { lonText = it },
                            label = { Text("Longitude") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (learnedPlaces.isNotEmpty()) {
                        HorizontalDivider(color = StrokeSubtle)
                        Text(
                            text = "শেখানো স্থানসমূহ (${learnedPlaces.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            color = TelemetryCyan
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(learnedPlaces) { item ->
                                Surface(
                                    color = StudioObsidian,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${item.nameEn} (${item.nameBn})", style = MaterialTheme.typography.labelMedium)
                                            if (item.aliases.isNotEmpty()) {
                                                Text(
                                                    text = item.aliases.joinToString(", "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeletePlace(item.nameEn) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, "Delete taught place", tint = BeatCoral, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "নিজের মুখের যেকোনো শব্দ বা আঞ্চলিক ভাষা শেখান (যেমন: 'টকটকে লাল' -> লাল রঙ, 'দুটি একসাথে' -> দুটো একসাথে দেখাও)।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rulePhrase,
                        onValueChange = { rulePhrase = it },
                        label = { Text("Command / Word (যেমন: টকটকে লাল)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("teach_rule_phrase_input")
                    )
                    Text(
                        text = "এই কথা বললে অ্যাপ কী বুঝবে? (Select Action)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        intentOptions.forEach { (tag, label) ->
                            FilterChip(
                                selected = selectedIntentTag == tag,
                                onClick = { selectedIntentTag = tag },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (learnedRules.isNotEmpty()) {
                        HorizontalDivider(color = StrokeSubtle)
                        Text(
                            text = "শেখানো নিয়মসমূহ (${learnedRules.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            color = GpsEmerald
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 130.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(learnedRules) { rule ->
                                val tagLabel = intentOptions.firstOrNull { it.first == rule.intentTag }?.second ?: rule.intentTag
                                Surface(
                                    color = StudioObsidian,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("\"${rule.phrase}\"", style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = "-> $tagLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TelemetryCyan
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteRule(rule.phrase) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, "Delete taught rule", tint = BeatCoral, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTab == 0) {
                        val lat = latText.toDoubleOrNull() ?: initialLat
                        val lon = lonText.toDoubleOrNull() ?: initialLon
                        if (nameEn.isNotBlank() || nameBn.isNotBlank()) {
                            onTeachPlace(
                                nameEn.ifBlank { nameBn },
                                nameBn.ifBlank { nameEn },
                                aliases,
                                lat,
                                lon
                            )
                            onDismiss()
                        }
                    } else {
                        if (rulePhrase.isNotBlank()) {
                            onTeachRule(rulePhrase, selectedIntentTag)
                            rulePhrase = ""
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian),
                modifier = Modifier.testTag("teach_save_button")
            ) {
                Text(if (selectedTab == 0) "Save & Teach" else "Add Rule (শেখান)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

