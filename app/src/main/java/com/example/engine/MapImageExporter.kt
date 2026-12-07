package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.WorldAtlasData
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.MapStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.VehicleType
import com.example.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ImageExportResolution(
    val label: String,
    val bengaliLabel: String,
    val longEdgePx: Int
) {
    FHD_1080P("1080p Full HD", "১০৮০পি ফুল এইচডি", 1920),
    QHD_2K("2K QHD", "২কে হাই-রেজোলিউশন", 2560),
    UHD_4K("4K Ultra HD", "৪কে আল্ট্রা এইচডি (3840px)", 3840)
}

enum class ImageExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    PNG("PNG (Lossless Sharp)", "png", "image/png"),
    JPEG("JPEG (96% Ultra)", "jpg", "image/jpeg")
}

data class ImageExportRequest(
    val captureCurrentTimeline: Boolean = true,
    val placeName: String = "GeoMotion Location",
    val subtitle: String = "",
    val lat: Double = 23.8103,
    val lon: Double = 90.4125,
    val zoom: Float = 8.0f,
    val tiltDegrees: Float = 24f,
    val bearing: Float = 0f,
    val mapStyle: MapStyle = MapStyle.SATELLITE_HYBRID,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val resolution: ImageExportResolution = ImageExportResolution.UHD_4K,
    val format: ImageExportFormat = ImageExportFormat.PNG,
    val highlightCountry: String? = null,
    val showPlaceLabel: Boolean = true,
    val showCompass: Boolean = true,
    val showCoordinatesHud: Boolean = true,
    val showGrid: Boolean = false,
    val cinematicFrame: Boolean = false,
    val useRealMapTiles: Boolean = true,
    val tileDetailBoost: Int = 2,
    val customOverlayTitle: String = ""
)

sealed interface ImageExportUiState {
    data object Idle : ImageExportUiState
    data class Rendering(val progress: Float, val stageLabel: String) : ImageExportUiState
    data class Success(
        val filePath: String,
        val mediaUriString: String?,
        val widthPx: Int,
        val heightPx: Int,
        val fileSizeMb: Float,
        val locationTitle: String,
        val mimeType: String
    ) : ImageExportUiState
    data class Error(val message: String) : ImageExportUiState
}

/**
 * Renders ultra-high-resolution (up to 4K 3840x2160) custom location or timeline map snapshots
 * with real preloaded Satellite/Street/Dark tiles, 3D tilt, borders, and telemetry HUD,
 * saving directly to Pictures/GeoMotion in the device Gallery.
 */
class MapImageExporter(
    private val context: Context,
    private val tileEngine: RealMapTileEngine
) {
    suspend fun exportHighResImage(
        baseProject: VideoProject,
        timeMs: Long,
        request: ImageExportRequest,
        activeManualCamera: MapCanvasRenderer.CameraState? = null,
        onProgress: (Float, String) -> Unit
    ): ImageExportUiState.Success = withContext(Dispatchers.Default) {
        val (widthPx, heightPx) = computeDimensions(request.aspectRatio, request.resolution)
        onProgress(0.10f, "Preparing ${widthPx}x${heightPx} canvas...")

        val renderProject: VideoProject
        val renderTimeMs: Long

        if (request.captureCurrentTimeline && baseProject.scenes.isNotEmpty()) {
            renderProject = baseProject.copy(
                mapStyle = request.mapStyle,
                aspectRatio = request.aspectRatio,
                showCompass = request.showCompass,
                showCoordinatesHud = request.showCoordinatesHud,
                showGrid = request.showGrid,
                useRealMapTiles = request.useRealMapTiles,
                scenes = baseProject.scenes.map { sc ->
                    sc.copy(
                        showPlaceLabel = request.showPlaceLabel,
                        cinematicFrame = sc.cinematicFrame || request.cinematicFrame,
                        hookTitleText = request.customOverlayTitle.takeIf { it.isNotBlank() } ?: sc.hookTitleText
                    )
                }
            )
            renderTimeMs = timeMs.coerceIn(0L, renderProject.totalDurationMs)
        } else {
            val countryMatch = request.highlightCountry?.takeIf { WorldAtlasData.findCountryHighlight(it) != null }
                ?: WorldAtlasData.findCountryHighlight(request.placeName)?.let { request.placeName }
            val singleScene = AnimationScene(
                sceneType = if (countryMatch != null) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                placeName = request.placeName.ifBlank { "Location Snapshot" },
                subtitle = request.subtitle,
                lat = request.lat,
                lon = request.lon,
                zoom = request.zoom.coerceIn(1.2f, 17f),
                bearing = request.bearing,
                tiltDegrees = request.tiltDegrees.coerceIn(0f, 55f),
                durationMs = 4_000L,
                transitionMs = 0L,
                vehicleType = VehicleType.NONE,
                highlightCountry = countryMatch,
                borderColorHex = if (countryMatch != null) request.mapStyle.accentHex else null,
                showPlaceLabel = request.showPlaceLabel,
                cinematicFrame = request.cinematicFrame,
                hookTitleText = request.customOverlayTitle.takeIf { it.isNotBlank() },
                accentColorHex = request.mapStyle.accentHex
            )
            renderProject = VideoProject(
                title = request.placeName,
                mapStyle = request.mapStyle,
                aspectRatio = request.aspectRatio,
                routeStyle = RouteStyle.NONE,
                showGrid = request.showGrid,
                showCompass = request.showCompass,
                showCoordinatesHud = request.showCoordinatesHud,
                showBeatPulse = false,
                useRealMapTiles = request.useRealMapTiles,
                scenes = listOf(singleScene)
            )
            renderTimeMs = 4_000L
        }

        val manualCamOverride = when {
            !request.captureCurrentTimeline || baseProject.scenes.isEmpty() -> MapCanvasRenderer.CameraState(
                lat = request.lat,
                lon = request.lon,
                zoom = request.zoom.coerceIn(1.2f, 17f),
                bearing = request.bearing,
                tiltDegrees = request.tiltDegrees.coerceIn(0f, 55f),
                activeSceneIndex = 0,
                sceneProgress = 1f,
                beatEnergy = 0f
            )
            activeManualCamera != null -> activeManualCamera
            else -> null
        }

        val tilePreloadProject = if (manualCamOverride != null && renderProject.scenes.isNotEmpty()) {
            renderProject.copy(
                scenes = renderProject.scenes.map { sc ->
                    sc.copy(
                        lat = manualCamOverride.lat,
                        lon = manualCamOverride.lon,
                        zoom = manualCamOverride.zoom,
                        tiltDegrees = manualCamOverride.tiltDegrees,
                        bearing = manualCamOverride.bearing
                    )
                }
            )
        } else {
            renderProject
        }

        if (tilePreloadProject.useRealMapTiles) {
            onProgress(0.22f, "Downloading ultra-sharp ${request.resolution.label} map tiles...")
            tileEngine.preloadProjectTiles(
                project = tilePreloadProject,
                onProgress = { p, msg ->
                    onProgress(0.22f + p * 3.5f, msg)
                },
                tileZoomBoost = request.tileDetailBoost.coerceIn(1, 2),
                targetWidth = widthPx.toFloat(),
                targetHeight = heightPx.toFloat()
            )
        }

        onProgress(0.75f, "Rendering ${widthPx}x${heightPx} frame...")
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val renderer = MapCanvasRenderer(tileEngine, context)

            renderer.renderFrame(
                canvas = canvas,
                width = widthPx.toFloat(),
                height = heightPx.toFloat(),
                project = renderProject,
                timeMs = renderTimeMs,
                manualCameraOverride = manualCamOverride,
                isExportMode = true
            )

            onProgress(0.90f, "Saving ${request.format.extension.uppercase()} to Gallery...")
            val safeTitle = request.placeName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "GeoMotion" }
            val fileName = "${safeTitle}_${widthPx}x${heightPx}_${System.currentTimeMillis()}.${request.format.extension}"
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cacheFile = File(exportDir, fileName)

            val compressFmt = if (request.format == ImageExportFormat.PNG) {
                Bitmap.CompressFormat.PNG
            } else {
                Bitmap.CompressFormat.JPEG
            }
            val quality = if (request.format == ImageExportFormat.PNG) 100 else 96

            withContext(Dispatchers.IO) {
                FileOutputStream(cacheFile).use { out ->
                    bitmap.compress(compressFmt, quality, out)
                }
            }

            val galleryUri = withContext(Dispatchers.IO) {
                saveImageToGallery(cacheFile, fileName, request.format.mimeType)
            }
            val shareUri = galleryUri ?: runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            }.getOrNull()

            val fileSizeMb = cacheFile.length() / (1024f * 1024f)
            onProgress(1f, "Saved ${widthPx}x${heightPx}!")

            ImageExportUiState.Success(
                filePath = cacheFile.absolutePath,
                mediaUriString = shareUri?.toString(),
                widthPx = widthPx,
                heightPx = heightPx,
                fileSizeMb = fileSizeMb,
                locationTitle = request.placeName,
                mimeType = request.format.mimeType
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun saveImageToGallery(sourceFile: File, displayName: String, mimeType: String): Uri? {
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GeoMotion")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    companion object {
        fun computeDimensions(
            aspectRatio: AspectRatioPreset,
            resolution: ImageExportResolution
        ): Pair<Int, Int> {
            val longEdge = resolution.longEdgePx
            return when (aspectRatio) {
                AspectRatioPreset.LANDSCAPE_16_9 -> longEdge to ((longEdge * 9) / 16)
                AspectRatioPreset.VERTICAL_9_16 -> ((longEdge * 9) / 16) to longEdge
                AspectRatioPreset.SQUARE_1_1 -> when (resolution) {
                    ImageExportResolution.FHD_1080P -> 1080 to 1080
                    ImageExportResolution.QHD_2K -> 1440 to 1440
                    ImageExportResolution.UHD_4K -> 2160 to 2160
                }
            }
        }
    }
}
