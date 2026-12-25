package com.example.model

import com.example.data.StatMetric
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
    SATELLITE_HYBRID(
        displayName = "Real Satellite",
        bengaliName = "রিয়েল স্যাটেলাইট",
        oceanTopHex = 0xFF041322.toInt(),
        oceanBottomHex = 0xFF08253F.toInt(),
        landFillHex = 0xFF173328.toInt(),
        landStrokeHex = 0xFF34D399.toInt(),
        gridHex = 0x1AFFFFFF,
        routeHex = 0xFFFFB300.toInt(),
        labelBgHex = 0xD909131F.toInt(),
        labelTextHex = 0xFFFFFFFF.toInt(),
        accentHex = 0xFF00E5FF.toInt()
    ),
    TACTICAL_DARK(
        displayName = "Dark GeoLayers",
        bengaliName = "ডার্ক জিও-লেয়ার",
        oceanTopHex = 0xFF070C16.toInt(),
        oceanBottomHex = 0xFF0C1728.toInt(),
        landFillHex = 0xFF182235.toInt(),
        landStrokeHex = 0xFF00E5FF.toInt(),
        gridHex = 0x2038BDF8,
        routeHex = 0xFFFFB300.toInt(),
        labelBgHex = 0xD90E1726.toInt(),
        labelTextHex = 0xFFF1F5F9.toInt(),
        accentHex = 0xFF00E5FF.toInt()
    ),
    REAL_STREET_OSM(
        displayName = "Real Street Map",
        bengaliName = "রিয়েল স্ট্রিট ম্যাপ",
        oceanTopHex = 0xFF1F4E78.toInt(),
        oceanBottomHex = 0xFF2B6CB0.toInt(),
        landFillHex = 0xFFE8E4D8.toInt(),
        landStrokeHex = 0xFF475569.toInt(),
        gridHex = 0x18000000,
        routeHex = 0xFFE11D48.toInt(),
        labelBgHex = 0xE60F172A.toInt(),
        labelTextHex = 0xFFF8FAFC.toInt(),
        accentHex = 0xFFFFB300.toInt()
    ),
    TERRAIN_TOPO(
        displayName = "Terrain Topo",
        bengaliName = "টপোগ্রাফিক ম্যাপ",
        oceanTopHex = 0xFF0B253A.toInt(),
        oceanBottomHex = 0xFF133B5C.toInt(),
        landFillHex = 0xFF2B4A3A.toInt(),
        landStrokeHex = 0xFF86EFAC.toInt(),
        gridHex = 0x2086EFAC,
        routeHex = 0xFFFACC15.toInt(),
        labelBgHex = 0xD90A1922.toInt(),
        labelTextHex = 0xFFECFDF5.toInt(),
        accentHex = 0xFF4ADE80.toInt()
    ),
    VOYAGER_CLEAN(
        displayName = "Editorial Atlas",
        bengaliName = "এডিটোরিয়াল অ্যাটলাস",
        oceanTopHex = 0xFF283B42.toInt(),
        oceanBottomHex = 0xFF1D2D33.toInt(),
        landFillHex = 0xFFD9C5A0.toInt(),
        landStrokeHex = 0xFF6B4F35.toInt(),
        gridHex = 0x20000000,
        routeHex = 0xFFD9483B.toInt(),
        labelBgHex = 0xE61E293B.toInt(),
        labelTextHex = 0xFFFFFFFF.toInt(),
        accentHex = 0xFFE07A5F.toInt()
    )
}

enum class SceneType(val displayName: String, val bengaliName: String) {
    FLY_TO_PLACE("Fly & Zoom", "ফ্লাই ও জুম"),
    COUNTRY_HIGHLIGHT("Highlight Country", "দেশ হাইলাইট"),
    COUNTRY_COMPARISON("Country Stats / Compare", "তুলনা ও তথ্য"),
    ROUTE_JOURNEY("Route Arc", "রুট অ্যানিমেশন"),
    ORBIT_360("360° Orbit", "৩৬০° অরবিট"),
    FREEHAND_RECORDING("Live Recording", "লাইভ রেকর্ডিং"),
    TEXT_TITLE_CARD("Title Card", "টাইটেল কার্ড"),
    BLANK_PAUSE("Blank / Nothing", "কিছু দেখাবে না")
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

enum class ExportResolution(val label: String, val scaleFactor: Float) {
    FAST_540P("540p Fast (1hr Ready)", 0.75f),
    HD_720P("720p HD (Balanced)", 1.0f),
    FHD_1080P("1080p Full HD", 1.5f),
    UHD_4K("4K Ultra HD (2160p)", 3.0f)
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

enum class VehicleType(val displayName: String, val bengaliName: String) {
    NONE("None", "কোনোটি নয়"),
    AIRPLANE("Airplane", "বিমান"),
    CAR("Car", "গাড়ি"),
    SHIP("Ship", "জাহাজ"),
    TRAIN("Train", "ট্রেন"),
    DRONE("Drone", "ড্রোন"),
    ARMY("Army Squad", "সেনাবাহিনী"),
    PEOPLE("People Group", "দলবল / মানুষ"),
    MISSILE("Missile / Rocket", "মিসাইল / রকেট"),
    TANK("Tank", "ট্যাংক"),
    SUBMARINE("Submarine", "সাবমেরিন"),
    SATELLITE("Satellite", "স্যাটেলাইট")
}

enum class EasingCurve(val displayName: String) {
    CINEMATIC_EASE("Cinematic Smooth"),
    SLOW_IN_FAST_OUT("Slow-In Boost"),
    FAST_IN_SLOW_OUT("Soft Landing"),
    LINEAR("Constant Speed")
}

enum class TrailLineStyle(val displayName: String) {
    CURVED("Curved Arc"),
    SOLID("Solid Line"),
    DASHED("Dashed Path"),
    GLOWING("Glowing Neon"),
    FLOW_ARROW("Flow Arrow (তীর পথ)")
}

enum class TrailDirection(val displayName: String) {
    FORWARD("One-Way (A→B)"),
    RETURN("Return (B→A)"),
    ROUND_TRIP("Round Trip (A⇄B)")
}

enum class HighlightStyle(val displayName: String) {
    PULSE("Pulse Highlight"),
    GLOW("Neon Glow"),
    SOLID("Solid Fill")
}

enum class CameraFocusMode(val displayName: String) {
    AUTO("Auto Framing"),
    ZOOM_IN("Zoom In Focus"),
    ZOOM_OUT_RESET("Zoom Out / Full Map"),
    FOLLOW_ACTION("Follow Action")
}

enum class LaunchPattern(val displayName: String) {
    SINGLE("Single"),
    SEQUENTIAL("Sequential / Wave"),
    SIMULTANEOUS("Simultaneous Volley")
}

enum class ActionSpeed(val multiplier: Float, val displayName: String) {
    SLOW(0.62f, "Slow"),
    NORMAL(1.0f, "Normal"),
    FAST(1.55f, "Fast")
}

enum class TimelineCommandAction {
    BUILD_OR_UPDATE,
    UNDO_LAST,
    CLEAR_ALL
}

enum class SfxStyle(val displayName: String, val bengaliName: String) {
    AUTO("Auto (Smart)", "অটো সাউন্ড"),
    BORDER_DRAW("Border Draw", "সীমানা আঁকা"),
    MISSILE_STRIKE("Missile & Blast", "মিসাইল ও বিস্ফোরণ"),
    JET_FLYBY("Jet / Flight", "বিমান / ড্রোন"),
    TANK_ARMOR("Tank / Convoy", "ট্যাংক / গাড়ি"),
    SUBMARINE_SONAR("Submarine Sonar", "সাবমেরিন সোনার"),
    SATELLITE_SCAN("Satellite Radar", "স্যাটেলাইট স্ক্যান"),
    ARMY_MARCH("Army March", "সেনা পদধ্বনি"),
    QUIET("Mute Clip", "নিঃশব্দ")
}

enum class WeatherEffect(val displayName: String, val bengaliName: String) {
    NONE("Clear", "স্বাভাবিক"),
    CLOUDS("Moving Clouds", "চলমান মেঘ"),
    RAIN("Rain", "বৃষ্টি"),
    STORM("Storm & Rain", "ঝড় ও মেঘ-বৃষ্টি"),
    SNOW("Snowfall", "তুষারপাত"),
    HEATWAVE("Heatwave", "তাপপ্রবাহ")
}

enum class AmbientSoundMood(val displayName: String, val bengaliName: String) {
    NONE("None", "নেই"),
    ARCTIC_WIND("Arctic Wind", "আর্কটিক ঝড়ো বাতাস"),
    MYSTERY_DRONE("Mystery Drone", "রহস্যময় ড্রোন"),
    TENSION_HEARTBEAT("Tension Pulse", "উত্তেজনার হার্টবিট"),
    STORM_AMBIENCE("Storm Rumble", "মেঘ-বজ্রপাত আবহ")
}

enum class DocumentaryIconType(val displayName: String, val bengaliName: String, val defaultColorHex: Int) {
    BIOHAZARD("Biohazard", "অ্যানথ্রাক্স / জীবাণু", 0xFFFF3B30.toInt()),
    NUCLEAR("Nuclear", "পারমাণবিক", 0xFFFFB300.toInt()),
    GAS_FLAME("Natural Gas", "প্রাকৃতিক গ্যাস", 0xFF00E5FF.toInt()),
    THERMOMETER("Heat / Temp", "তাপমাত্রা", 0xFFFF5E3A.toInt()),
    REINDEER("Reindeer", "বল্গাহরিণ", 0xFF34D399.toInt()),
    SNOWFLAKE("Permafrost Ice", "বরফ / পার্মাফ্রস্ট", 0xFF7DD3FC.toInt()),
    WARNING("Danger Alert", "সতর্কতা", 0xFFFACC15.toInt()),
    LAB_CROSS("Medical / Lab", "চিকিৎসা / গবেষণা", 0xFFFB7185.toInt()),
    OIL_DROP("Oil Reserve", "তেল ভান্ডার", 0xFFF59E0B.toInt()),
    SHIELD("Military", "নিরাপত্তা / সেনা", 0xFF60A5FA.toInt())
}

enum class CutawayLayoutStyle(val displayName: String, val bengaliName: String) {
    FULL_SCREEN("Full Screen", "পুরো স্ক্রিন"),
    CENTER_CARD("Center Card", "মাঝখানে কার্ড"),
    SPLIT_RIGHT("Side Panel", "ডান পাশে স্লাইড")
}

enum class DayNightMode(val displayName: String, val bengaliName: String) {
    OFF("Neutral", "স্বাভাবিক আলো"),
    DAYLIGHT("Bright Sun", "উজ্জ্বল সূর্য"),
    GOLDEN_SUNSET("Sunset Glow", "গোধূলি সূর্যাস্ত"),
    DAY_TO_NIGHT("Day ↔ Night Sweep", "দিন-রাত সূর্য/ছায়া"),
    NIGHT_SHADOW("Night Glow", "রাতের ছায়া")
}

enum class MapLabelFont(val displayName: String, val bengaliName: String) {
    DEFAULT_SANS("System Bold", "ডিফল্ট বোল্ড"),
    NOTO_SANS_BENGALI("Noto Sans BN", "নোটো আধুনিক"),
    NOTO_SERIF_BENGALI("Noto Serif BN", "নোটো শেরিফ (বই)"),
    HIND_SILIGURI("Hind Siliguri", "হিন্দ শিলিগুড়ি"),
    ATMA("Atma", "আত্মা (হাতের লেখা)"),
    MINA("Mina", "মিনা (ডিজাইন)")
}

enum class PhotoPinPopOrder(val displayName: String, val bengaliName: String) {
    STAGGERED("One by One", "একে একে পপ-আপ"),
    SIMULTANEOUS("All Together", "একসাথে সব")
}

sealed interface DragOverlayTarget {
    val label: String

    enum class Fixed(override val label: String) : DragOverlayTarget {
        PLACE_LABEL("Main Place"),
        COMPARE_CARD("Compare Card"),
        CALLOUT("Callout"),
        HOOK_TITLE("Hook Title"),
        LOWER_THIRD("Lower-Third"),
        STAT_COUNTER("Counter"),
        YEAR_TICKER("Year Ticker"),
        BLOC_BADGE("Bloc Badge"),
        RANGE_BADGE("Range Badge"),
        HUD_BAR("HUD Bar"),
        COMPASS("Compass")
    }

    data class CountryLayer(val index: Int, val countryName: String) : DragOverlayTarget {
        override val label: String get() = countryName
    }

    data class MarchForceBadge(val index: Int, val forceName: String) : DragOverlayTarget {
        override val label: String get() = "$forceName Force"
    }

    data class PhotoPin(val index: Int, val pinLabel: String) : DragOverlayTarget {
        override val label: String get() = pinLabel
    }

    data class IconMarker(val index: Int, val markerLabel: String) : DragOverlayTarget {
        override val label: String get() = markerLabel
    }

    data class ZoneLabel(val index: Int, val zoneLabel: String) : DragOverlayTarget {
        override val label: String get() = zoneLabel
    }
}

data class HighlightedCountryLayer(
    val countryName: String,
    val colorHex: Int,
    val showBorder: Boolean = true,
    val showLabel: Boolean = true,
    val showLabelBoxBg: Boolean = true,
    val labelOverride: String? = null,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val labelScale: Float = 1.0f
)

data class MarchingUnitLayer(
    val originName: String,
    val originLat: Double,
    val originLon: Double,
    val targetName: String,
    val targetLat: Double,
    val targetLon: Double,
    val vehicleType: VehicleType = VehicleType.ARMY,
    val colorHex: Int = 0xFFFF3B30.toInt(),
    val unitCount: Int = 5,
    val emergeFromMap: Boolean = true,
    val showBadge: Boolean = true,
    val showBadgeBoxBg: Boolean = true,
    val badgeOffsetX: Float = 0f,
    val badgeOffsetY: Float = 0f,
    val badgeScale: Float = 1.0f
)

data class RouteWaypoint(
    val name: String = "",
    val lat: Double,
    val lon: Double
)

data class MapCalloutOverlay(
    val text: String,
    val targetLat: Double? = null,
    val targetLon: Double? = null,
    val isAlert: Boolean = false,
    val colorHex: Int = 0xFFFF3B30.toInt(),
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val textScale: Float = 1.0f
)

data class RangeRingOverlay(
    val centerName: String,
    val centerLat: Double,
    val centerLon: Double,
    val radiusKm: Double,
    val colorHex: Int = 0xFFFF3B30.toInt(),
    val showRadarSweep: Boolean = true,
    val showBadge: Boolean = true,
    val showBadgeBg: Boolean = true,
    val badgeOffsetX: Float = 0f,
    val badgeOffsetY: Float = 0f
)

data class StatCounterOverlay(
    val label: String,
    val startValue: Double = 0.0,
    val endValue: Double = 100.0,
    val suffix: String = "",
    val colorHex: Int = 0xFF00E5FF.toInt()
)

data class CameraKeyframe(
    val timeMs: Long,
    val lat: Double,
    val lon: Double,
    val zoom: Float,
    val bearing: Float = 0f,
    val tiltDegrees: Float = 24f
)

data class MapPhotoPin(
    val id: String = UUID.randomUUID().toString(),
    val imagePath: String,
    val caption: String = "",
    val lat: Double,
    val lon: Double,
    val offsetX: Float = 0f,
    val offsetY: Float = -0.10f,
    val sizeScale: Float = 1.0f,
    val borderColorHex: Int = 0xFF00E5FF.toInt(),
    val showLeaderLine: Boolean = true,
    val customAppearFraction: Float? = null
)

data class CustomPolygonZone(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Custom Zone",
    val points: List<RouteWaypoint> = emptyList(),
    val fillColorHex: Int = 0xFF38BDF8.toInt(),
    val strokeColorHex: Int = 0xFF00E5FF.toInt(),
    val fillAlpha: Float = 0.28f,
    val showLabel: Boolean = true,
    val labelOffsetX: Float = 0f,
    val labelOffsetY: Float = 0f
)

data class MapIconMarker(
    val id: String = UUID.randomUUID().toString(),
    val iconType: DocumentaryIconType = DocumentaryIconType.WARNING,
    val label: String = "",
    val lat: Double,
    val lon: Double,
    val offsetX: Float = 0f,
    val offsetY: Float = -0.06f,
    val sizeScale: Float = 1.0f,
    val colorHex: Int = 0xFFFFB300.toInt(),
    val showPulseRing: Boolean = true
)

data class CutawayImageCard(
    val id: String = UUID.randomUUID().toString(),
    val imagePath: String,
    val title: String = "",
    val bodyText: String = "",
    val startFraction: Float = 0.15f,
    val endFraction: Float = 0.85f,
    val layoutStyle: CutawayLayoutStyle = CutawayLayoutStyle.CENTER_CARD
)

data class SubtitleCue(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class AnimationScene(
    val id: String = UUID.randomUUID().toString(),
    val sceneType: SceneType = SceneType.FLY_TO_PLACE,
    val placeName: String,
    val subtitle: String = "",
    val lat: Double,
    val lon: Double,
    val zoom: Float = 9f,
    val bearing: Float = 0f,
    val tiltDegrees: Float = 24f, // 0° flat 2D up to 55° 3D oblique horizon
    val durationMs: Long = 4_000L, // 1_000L (1s) up to 3_600_000L (60 min)
    val transitionMs: Long = 1_500L,
    val transition: TransitionStyle = TransitionStyle.CINEMATIC_ARC,
    val easingCurve: EasingCurve = EasingCurve.CINEMATIC_EASE,
    val markerStyle: MarkerStyle = MarkerStyle.PULSE_PIN,
    val vehicleType: VehicleType = VehicleType.AIRPLANE,
    val showCalloutDistance: Boolean = true,
    val mapStyleOverride: MapStyle? = null,
    val highlightCountry: String? = null,
    val borderColorHex: Int? = null,
    val borderDrawSpeedSlow: Boolean = false,
    val emergeOriginFromMap: Boolean = false,
    val impactCraterFire: Boolean = false,
    val waypointLat: Double? = null,
    val waypointLon: Double? = null,
    val extraHighlightCountries: List<HighlightedCountryLayer> = emptyList(),
    val dualMarchUnits: List<MarchingUnitLayer> = emptyList(),
    val accentColorHex: Int = 0xFF00E5FF.toInt(),
    // 5-System Fine Controls
    val borderWidthPx: Float = 4.6f,
    val pinCount: Int = 1,
    val dimSurroundings: Boolean = false,
    val followActionCamera: Boolean = false,
    val cameraFocusMode: CameraFocusMode = CameraFocusMode.AUTO,
    val trailLineStyle: TrailLineStyle = TrailLineStyle.CURVED,
    val trailDirection: TrailDirection = TrailDirection.FORWARD,
    val highlightStyle: HighlightStyle = HighlightStyle.PULSE,
    val actionSpeed: ActionSpeed = ActionSpeed.NORMAL,
    val missileCount: Int = 1,
    val launchPattern: LaunchPattern = LaunchPattern.SEQUENTIAL,
    val impactSmokeEnabled: Boolean = false,
    val impactCameraShake: Boolean = false,
    // Country Comparison & Stats Feature
    val comparisonCountries: List<String> = emptyList(),
    val comparisonMetrics: List<StatMetric> = emptyList(),
    val showCompareCard: Boolean = true,
    val showCompareCardBg: Boolean = true,
    val compareCardOffsetX: Float = 0f,
    val compareCardOffsetY: Float = 0f,
    val compareCardScale: Float = 1.0f,
    // YouTube Pro Overlays (Year Ticker, Callout/Alert, Missile Range/Radar, Alliance Blocs, Hook & Lower-Third)
    val startYear: Int? = null,
    val endYear: Int? = null,
    val calloutOverlay: MapCalloutOverlay? = null,
    val rangeRing: RangeRingOverlay? = null,
    val blocBadgeTitle: String? = null,
    val hookTitleText: String? = null,
    val lowerThirdText: String? = null,
    // Manual Studio Controls: Custom Origin, Road Waypoints, Icon/Text Sizing & Free Label Positioning
    val originName: String? = null,
    val originLat: Double? = null,
    val originLon: Double? = null,
    val routeWaypoints: List<RouteWaypoint> = emptyList(),
    val iconScale: Float = 1.0f,
    val labelScale: Float = 1.0f,
    val labelOffsetX: Float = 0f,
    val labelOffsetY: Float = 0f,
    val labelColorHex: Int? = null,
    val showPlaceLabel: Boolean = true,
    val showLabelBoxBg: Boolean = true,
    val showPlaceSubtitle: Boolean = true,
    val showLocationPin: Boolean = true,
    val hookOffsetX: Float = 0f,
    val hookOffsetY: Float = 0f,
    val lowerThirdOffsetX: Float = 0f,
    val lowerThirdOffsetY: Float = 0f,
    val counterOffsetX: Float = 0f,
    val counterOffsetY: Float = 0f,
    val yearTickerOffsetX: Float = 0f,
    val yearTickerOffsetY: Float = 0f,
    val blocOffsetX: Float = 0f,
    val blocOffsetY: Float = 0f,
    val hudOffsetX: Float = 0f,
    val hudOffsetY: Float = 0f,
    val compassOffsetX: Float = 0f,
    val compassOffsetY: Float = 0f,
    // Manual Per-Action & Per-Missile Start/End Timing (0.0 .. 1.0 of full clip duration or transition)
    val actionStartFraction: Float = 0.0f,
    val actionEndFraction: Float = 0.88f,
    val actionFullClipTiming: Boolean = true,
    val missileCustomLaunchFractions: List<Float> = emptyList(),
    // Per-Clip Sound VFX Overrides
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 1.0f,
    val sfxStyleOverride: SfxStyle = SfxStyle.AUTO,
    // Documentary Pro Animation Effects
    val countryPopOut3D: Boolean = false,
    val kenBurnsDrift: Boolean = false,
    val cinematicFrame: Boolean = false,
    val statCounter: StatCounterOverlay? = null,
    // Weather, Day-Night Lighting & Bengali Label Typography
    val weatherEffect: WeatherEffect = WeatherEffect.NONE,
    val dayNightMode: DayNightMode = DayNightMode.OFF,
    val labelFont: MapLabelFont = MapLabelFont.DEFAULT_SANS,
    // Hand-Recorded Freehand Camera Path Keyframes
    val cameraKeyframes: List<CameraKeyframe> = emptyList(),
    // Circular Pop-up Photo Pins ("ছোট ছোট গোল ছবি পপ-আপ")
    val photoPins: List<MapPhotoPin> = emptyList(),
    val photoPinPopOrder: PhotoPinPopOrder = PhotoPinPopOrder.STAGGERED,
    // Custom Shaded Polygon Regions (e.g., Permafrost 65%, Arctic Tundra, Yamal Zone)
    val customZones: List<CustomPolygonZone> = emptyList(),
    // Documentary Vector Icon Markers (Biohazard, Nuclear, Gas, Thermometer, Reindeer...)
    val iconMarkers: List<MapIconMarker> = emptyList(),
    // Full-Screen / Side-Panel Infographic Image Cutaway Card
    val cutawayCard: CutawayImageCard? = null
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
    val stopCount: Int,
    val commandAction: TimelineCommandAction = TimelineCommandAction.BUILD_OR_UPDATE
)

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New GeoMotion Video",
    val mapStyle: MapStyle = MapStyle.SATELLITE_HYBRID,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val routeStyle: RouteStyle = RouteStyle.GREAT_CIRCLE_ARC,
    val showGrid: Boolean = false,
    val showCompass: Boolean = true,
    val showCoordinatesHud: Boolean = true,
    val showBeatPulse: Boolean = true,
    val beatSyncEnabled: Boolean = true,
    val useRealMapTiles: Boolean = true,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.70f,
    val autoDuckMusic: Boolean = true,
    val ambientSoundMood: AmbientSoundMood = AmbientSoundMood.NONE,
    val showSubtitles: Boolean = true,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val scenes: List<AnimationScene> = emptyList(),
    val audioTrack: AudioTrackInfo? = null,
    val gpsTrack: List<GpsPoint> = emptyList(),
    val lastModifiedMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() = scenes.sumOf { it.durationMs }.coerceIn(1_000L, 3_600_000L)

    fun sceneStartTimeMs(index: Int): Long {
        if (index <= 0) return 0L
        var sum = 0L
        for (i in 0 until minOf(index, scenes.size)) {
            sum += scenes[i].durationMs
        }
        return sum
    }
}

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

fun formatDurationHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}

fun collectAvailableDragTargets(
    scene: AnimationScene?,
    showCoordinatesHud: Boolean = true,
    showCompass: Boolean = true
): List<DragOverlayTarget> = buildList {
    if (scene != null) {
        val primaryPinShown = scene.sceneType != SceneType.TEXT_TITLE_CARD &&
            scene.sceneType != SceneType.COUNTRY_COMPARISON &&
            scene.dualMarchUnits.isEmpty() &&
            scene.blocBadgeTitle == null &&
            (scene.sceneType != SceneType.FREEHAND_RECORDING || scene.showPlaceLabel || scene.showLocationPin)
        if (primaryPinShown && scene.showPlaceLabel) {
            add(DragOverlayTarget.Fixed.PLACE_LABEL)
        }
        scene.extraHighlightCountries.forEachIndexed { idx, layer ->
            val alreadyPrimary = primaryPinShown && scene.showPlaceLabel &&
                layer.countryName.equals(scene.placeName, ignoreCase = true) &&
                layer.offsetX == 0f && layer.offsetY == 0f && layer.labelOverride == null
            if (layer.showLabel && !alreadyPrimary) {
                add(DragOverlayTarget.CountryLayer(idx, layer.countryName))
            }
        }
        scene.dualMarchUnits.forEachIndexed { idx, unit ->
            if (unit.showBadge) {
                add(DragOverlayTarget.MarchForceBadge(idx, unit.originName))
            }
        }
        if (scene.sceneType == SceneType.COUNTRY_COMPARISON &&
            scene.comparisonCountries.isNotEmpty() &&
            scene.showCompareCard
        ) {
            add(DragOverlayTarget.Fixed.COMPARE_CARD)
        }
        if (scene.calloutOverlay != null) add(DragOverlayTarget.Fixed.CALLOUT)
        if (scene.hookTitleText != null) add(DragOverlayTarget.Fixed.HOOK_TITLE)
        if (scene.lowerThirdText != null) add(DragOverlayTarget.Fixed.LOWER_THIRD)
        if (scene.statCounter != null) add(DragOverlayTarget.Fixed.STAT_COUNTER)
        if (scene.startYear != null) add(DragOverlayTarget.Fixed.YEAR_TICKER)
        if (scene.blocBadgeTitle != null) add(DragOverlayTarget.Fixed.BLOC_BADGE)
        if (scene.rangeRing?.showBadge == true) add(DragOverlayTarget.Fixed.RANGE_BADGE)
        scene.photoPins.forEachIndexed { idx, pin ->
            add(DragOverlayTarget.PhotoPin(idx, pin.caption.ifBlank { "Photo ${idx + 1}" }))
        }
        scene.iconMarkers.forEachIndexed { idx, marker ->
            add(DragOverlayTarget.IconMarker(idx, marker.label.ifBlank { marker.iconType.bengaliName }))
        }
        scene.customZones.forEachIndexed { idx, zone ->
            if (zone.showLabel && zone.points.size >= 3) {
                add(DragOverlayTarget.ZoneLabel(idx, zone.name.ifBlank { "Zone ${idx + 1}" }))
            }
        }
    }
    if (showCoordinatesHud) add(DragOverlayTarget.Fixed.HUD_BAR)
    if (showCompass) add(DragOverlayTarget.Fixed.COMPASS)
    if (isEmpty()) {
        add(DragOverlayTarget.Fixed.PLACE_LABEL)
    }
}

