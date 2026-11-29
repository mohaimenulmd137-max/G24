package com.example.model

import java.util.UUID

enum class MapStyle(
    val displayName: String,
    val bengaliName: String,
    val oceanTopHex: Int,
    val oceanBottomHex: Int,
    val landFillHex: Int,
    val landStrokeHex: Int,
    val gridHex: Int,
    val routeHex: Int,
    val labelBgHex: Int,
    val labelTextHex: Int,
    val accentHex: Int
) {
    TACTICAL_DARK(
        displayName = "Tactical Dark",
        bengaliName = "ডার্ক ট্যাকটিক্যাল",
        oceanTopHex = 0xFF070C16.toInt(),
        oceanBottomHex = 0xFF0C1728.toInt(),
        landFillHex = 0xFF182235.toInt(),
        landStrokeHex = 0xFF00E5FF.toInt(),
        gridHex = 0x2238BDF8,
        routeHex = 0xFFFFB300.toInt(),
        labelBgHex = 0xD90E1726.toInt(),
        labelTextHex = 0xFFF1F5F9.toInt(),
        accentHex = 0xFF00E5FF.toInt()
    ),
    SATELLITE_TOPO(
        displayName = "Satellite Topo",
        bengaliName = "স্যাটেলাইট টপো",
        oceanTopHex = 0xFF061B2E.toInt(),
        oceanBottomHex = 0xFF0B2F4A.toInt(),
        landFillHex = 0xFF1A3A2E.toInt(),
        landStrokeHex = 0xFF4ADE80.toInt(),
        gridHex = 0x2086EFAC,
        routeHex = 0xFFFACC15.toInt(),
        labelBgHex = 0xD90A1F18.toInt(),
        labelTextHex = 0xFFECFDF5.toInt(),
        accentHex = 0xFF34D399.toInt()
    ),
    BLUEPRINT_PRO(
        displayName = "Blueprint Pro",
        bengaliName = "ব্লুপ্রিন্ট প্রো",
        oceanTopHex = 0xFF0A2463.toInt(),
        oceanBottomHex = 0xFF11358A.toInt(),
        landFillHex = 0xFF1D4ED8.toInt(),
        landStrokeHex = 0xFF93C5FD.toInt(),
        gridHex = 0x33FFFFFF,
        routeHex = 0xFF38BDF8.toInt(),
        labelBgHex = 0xD90B1E4E.toInt(),
        labelTextHex = 0xFFFFFFFF.toInt(),
        accentHex = 0xFF60A5FA.toInt()
    ),
    VINTAGE_ATLAS(
        displayName = "Vintage Atlas",
        bengaliName = "ভিন্টেজ অ্যাটলাস",
        oceanTopHex = 0xFF283B42.toInt(),
        oceanBottomHex = 0xFF1D2D33.toInt(),
        landFillHex = 0xFFD9C5A0.toInt(),
        landStrokeHex = 0xFF6B4F35.toInt(),
        gridHex = 0x26E2D1B3,
        routeHex = 0xFFD9483B.toInt(),
        labelBgHex = 0xE62A1F16.toInt(),
        labelTextHex = 0xFFFDF6E3.toInt(),
        accentHex = 0xFFE07A5F.toInt()
    ),
    NEON_CYBER(
        displayName = "Neon Cyber",
        bengaliName = "নিওন সাইবার",
        oceanTopHex = 0xFF05020A.toInt(),
        oceanBottomHex = 0xFF120624.toInt(),
        landFillHex = 0xFF1B0B33.toInt(),
        landStrokeHex = 0xFFE879F9.toInt(),
        gridHex = 0x26C084FC,
        routeHex = 0xFF22D3EE.toInt(),
        labelBgHex = 0xD9150529.toInt(),
        labelTextHex = 0xFFFAE8FF.toInt(),
        accentHex = 0xFFF472B6.toInt()
    )
}

enum class AspectRatioPreset(
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
    val ratio: Float
) {
    LANDSCAPE_16_9("16:9", 1280, 720, 16f / 9f),
    VERTICAL_9_16("9:16", 720, 1280, 9f / 16f),
    SQUARE_1_1("1:1", 720, 720, 1f)
}

enum class TransitionStyle(val displayName: String) {
    CINEMATIC_ARC("Cinematic Arc"),
    SMOOTH_GLIDE("Smooth Glide"),
    BEAT_SNAP("Beat Snap"),
    ORBIT_SWEEP("Orbit Sweep")
}

enum class MarkerStyle(val displayName: String) {
    PULSE_PIN("Pulse Pin"),
    RADAR_RING("Radar Ring"),
    TARGET_RETICLE("Target Reticle"),
    BADGE_FLAG("Location Badge")
}

enum class RouteStyle(val displayName: String) {
    GREAT_CIRCLE_ARC("Flight Arc"),
    DASHED_TELEMETRY("Dashed Path"),
    GLOWING_TRAIL("Neon Trail"),
    NONE("No Route")
}

data class MapKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val placeName: String,
    val subtitle: String = "",
    val lat: Double,
    val lon: Double,
    val zoom: Float = 9f,
    val bearing: Float = 0f,
    val timeMs: Long = 0L,
    val holdMs: Long = 1200L,
    val transition: TransitionStyle = TransitionStyle.CINEMATIC_ARC,
    val markerStyle: MarkerStyle = MarkerStyle.PULSE_PIN,
    val accentColorHex: Int = 0xFF00E5FF.toInt()
)

data class GpsPoint(
    val lat: Double,
    val lon: Double,
    val speedKmh: Float = 0f,
    val bearing: Float = 0f,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AudioTrackInfo(
    val id: String,
    val displayName: String,
    val localFilePath: String,
    val sourceUriString: String? = null,
    val durationMs: Long,
    val bpm: Int,
    val waveformBins: List<Float>,
    val beatTimestampsMs: List<Long>,
    val isBuiltIn: Boolean = false
)

data class DecisionReport(
    val originalPrompt: String,
    val understoodSummary: String,
    val correctionsApplied: List<String>,
    val detectedMood: String,
    val stopCount: Int
)

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New GeoMotion Video",
    val totalDurationMs: Long = 16_000L,
    val mapStyle: MapStyle = MapStyle.TACTICAL_DARK,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val routeStyle: RouteStyle = RouteStyle.GREAT_CIRCLE_ARC,
    val showGrid: Boolean = true,
    val showCompass: Boolean = true,
    val showCoordinatesHud: Boolean = true,
    val showBeatPulse: Boolean = true,
    val beatSyncEnabled: Boolean = true,
    val keyframes: List<MapKeyframe> = emptyList(),
    val audioTrack: AudioTrackInfo? = null,
    val gpsTrack: List<GpsPoint> = emptyList(),
    val lastModifiedMs: Long = System.currentTimeMillis()
)

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: Float, val stageLabel: String) : ExportUiState
    data class Success(
        val filePath: String,
        val mediaUriString: String?,
        val fileSizeMb: Float,
        val durationMs: Long
    ) : ExportUiState
    data class Error(val message: String) : ExportUiState
}
