package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.CountryStatsCatalog
import com.example.data.StatMetric
import com.example.data.WorldAtlasData
import com.example.model.ActionSpeed
import com.example.model.AnimationScene
import com.example.model.CameraFocusMode
import com.example.model.CameraKeyframe
import com.example.model.DayNightMode
import com.example.model.DragOverlayTarget
import com.example.model.EasingCurve
import com.example.model.GpsPoint
import com.example.model.HighlightStyle
import com.example.model.HighlightedCountryLayer
import com.example.model.LaunchPattern
import com.example.model.MapCalloutOverlay
import com.example.model.MapLabelFont
import com.example.model.MapPhotoPin
import com.example.model.MapStyle
import com.example.model.MarchingUnitLayer
import com.example.model.MarkerStyle
import com.example.model.PhotoPinPopOrder
import com.example.model.RangeRingOverlay
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.StatCounterOverlay
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.TransitionStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import com.example.model.WeatherEffect
import com.example.model.formatDurationHms
import java.io.File
import java.util.EnumMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Renders REAL public Slippy Map Tiles (Satellite, Dark Matter, OSM Street, Terrain Topo)
 * with 3D perspective camera tilt, GeoLayers-3 country highlight border reveals,
 * animated route vehicles (Plane/Car/Ship/Train/Drone), distance callouts,
 * title cards, blank pauses, and HUD telemetry.
 */
class MapCanvasRenderer(
    private val tileEngine: RealMapTileEngine? = null,
    private val context: Context? = null
) {

    data class CameraState(
        val lat: Double,
        val lon: Double,
        val zoom: Float,
        val bearing: Float,
        val tiltDegrees: Float = 0f,
        val activeSceneIndex: Int,
        val sceneProgress: Float,
        val beatEnergy: Float
    )

    private val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val landFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val landGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val routeGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val defaultLabelTypeface: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = defaultLabelTypeface
    }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
    }
    private val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val photoShaderMatrix = Matrix()
    private data class CachedPhotoPin(val bitmap: Bitmap, val shader: BitmapShader)
    private val photoPinCache = object : LinkedHashMap<String, CachedPhotoPin>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedPhotoPin>?): Boolean = size > 32
    }
    private val cutawayBitmapCache = object : LinkedHashMap<String, Bitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 8
    }
    private val loadedFontCache = EnumMap<MapLabelFont, Typeface>(MapLabelFont::class.java)

    private fun getCachedPhotoPin(path: String): CachedPhotoPin? {
        photoPinCache[path]?.let { cached ->
            if (!cached.bitmap.isRecycled) return cached
            photoPinCache.remove(path)
        }
        val f = File(path)
        if (!f.exists() || !f.isFile) return null
        val bmp = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull() ?: return null
        val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val entry = CachedPhotoPin(bmp, shader)
        photoPinCache[path] = entry
        return entry
    }

    private fun getCachedCutawayBitmap(path: String): Bitmap? {
        cutawayBitmapCache[path]?.let { cached ->
            if (!cached.isRecycled) return cached
            cutawayBitmapCache.remove(path)
        }
        val f = File(path)
        if (!f.exists() || !f.isFile) return null
        val bmp = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1080 || bounds.outHeight / sample > 1080) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull() ?: return null
        cutawayBitmapCache[path] = bmp
        return bmp
    }

    private fun resolveTypeface(font: MapLabelFont): Typeface {
        loadedFontCache[font]?.let { return it }
        val ctx = context
        val resolved = if (ctx != null && font != MapLabelFont.DEFAULT_SANS) {
            val resId = when (font) {
                MapLabelFont.DEFAULT_SANS -> 0
                MapLabelFont.NOTO_SANS_BENGALI -> R.font.noto_sans_bengali
                MapLabelFont.NOTO_SERIF_BENGALI -> R.font.noto_serif_bengali
                MapLabelFont.HIND_SILIGURI -> R.font.hind_siliguri
                MapLabelFont.ATMA -> R.font.atma
                MapLabelFont.MINA -> R.font.mina
            }
            if (resId != 0) {
                runCatching { ResourcesCompat.getFont(ctx, resId) }.getOrNull() ?: defaultLabelTypeface
            } else {
                defaultLabelTypeface
            }
        } else {
            defaultLabelTypeface
        }
        loadedFontCache[font] = resolved
        return resolved
    }

    data class OverlayHitBox(
        val target: DragOverlayTarget,
        val rect: RectF
    )

    private val overlayHitBoxes = mutableListOf<OverlayHitBox>()

    private fun recordHitBox(target: DragOverlayTarget, rect: RectF, matrix: Matrix? = null) {
        val mapped = RectF(rect)
        matrix?.mapRect(mapped)
        overlayHitBoxes.add(OverlayHitBox(target, mapped))
    }

    fun hitTestOverlay(tapX: Float, tapY: Float, slopPx: Float = 26f): DragOverlayTarget? {
        for (i in overlayHitBoxes.lastIndex downTo 0) {
            val box = overlayHitBoxes[i]
            val r = box.rect
            if (tapX >= r.left - slopPx && tapX <= r.right + slopPx &&
                tapY >= r.top - slopPx && tapY <= r.bottom + slopPx
            ) {
                return box.target
            }
        }
        return null
    }

    private fun drawDragSelectionOutline(canvas: Canvas, activeTarget: DragOverlayTarget?, uiScale: Float) {
        if (activeTarget == null) return
        val box = overlayHitBoxes.lastOrNull { it.target == activeTarget } ?: return
        val pad = 5f * uiScale
        val r = RectF(box.rect.left - pad, box.rect.top - pad, box.rect.right + pad, box.rect.bottom + pad)
        strokePaint.color = 0xFF00E5FF.toInt()
        strokePaint.strokeWidth = 2.2f * uiScale
        strokePaint.pathEffect = DashPathEffect(floatArrayOf(8f * uiScale, 6f * uiScale), 0f)
        canvas.drawRoundRect(r, 10f * uiScale, 10f * uiScale, strokePaint)
        strokePaint.pathEffect = null

        val cornerR = 4f * uiScale
        fillPaint.color = 0xFF00E5FF.toInt()
        canvas.drawCircle(r.left, r.top, cornerR, fillPaint)
        canvas.drawCircle(r.right, r.top, cornerR, fillPaint)
        canvas.drawCircle(r.left, r.bottom, cornerR, fillPaint)
        canvas.drawCircle(r.right, r.bottom, cornerR, fillPaint)
    }

    private val reusablePath = Path()
    private val partialPath = Path()
    private val pathMeasure = PathMeasure()
    private val camera3d = Camera()
    private val matrix3d = Matrix()
    private val srcRect = Rect()
    private val dstRect = RectF()

    fun findSceneAt(project: VideoProject, timeMs: Long): Triple<Int, AnimationScene?, Long> {
        val scenes = project.scenes
        if (scenes.isEmpty()) return Triple(0, null, 0L)
        var acc = 0L
        for (i in scenes.indices) {
            val s = scenes[i]
            if (timeMs < acc + s.durationMs || i == scenes.lastIndex) {
                return Triple(i, s, (timeMs - acc).coerceIn(0L, s.durationMs))
            }
            acc += s.durationMs
        }
        return Triple(scenes.lastIndex, scenes.last(), scenes.last().durationMs)
    }

    fun computeCameraAt(
        project: VideoProject,
        timeMs: Long,
        manualCameraOverride: CameraState? = null
    ): CameraState {
        val beatEnergy = computeBeatEnergy(project, timeMs)
        if (manualCameraOverride != null) {
            return manualCameraOverride.copy(beatEnergy = beatEnergy)
        }

        val scenes = project.scenes
        if (scenes.isEmpty()) {
            return CameraState(23.8103, 90.4125, 2.6f, 0f, 8f, 0, 0f, beatEnergy)
        }

        val (idx, active, localTimeMs) = findSceneAt(project, timeMs)
        if (active == null) {
            return CameraState(23.8103, 90.4125, 2.6f, 0f, 8f, 0, 0f, beatEnergy)
        }

        val sceneProgress = (localTimeMs.toFloat() / active.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

        // Direct smooth interpolation along user-recorded freehand camera keyframes
        if (active.cameraKeyframes.isNotEmpty() &&
            (active.sceneType == SceneType.FREEHAND_RECORDING || active.cameraKeyframes.size >= 2)
        ) {
            val pose = interpolateCameraKeyframes(
                keyframes = active.cameraKeyframes,
                localTimeMs = localTimeMs,
                sceneDurationMs = active.durationMs
            )
            val kenBurnsExtra = if (active.kenBurnsDrift) easeInOutCubic(sceneProgress) * 0.45f else 0f
            val beatZoomKick = if (project.showBeatPulse) beatEnergy * 0.20f else 0f
            return CameraState(
                lat = pose.lat.coerceIn(-85.0, 85.0),
                lon = pose.lon,
                zoom = (pose.zoom + kenBurnsExtra + beatZoomKick).coerceIn(1.2f, 17.5f),
                bearing = pose.bearing,
                tiltDegrees = pose.tiltDegrees.coerceIn(0f, 55f),
                activeSceneIndex = idx,
                sceneProgress = sceneProgress,
                beatEnergy = beatEnergy
            )
        }

        val prev = if (idx > 0) {
            scenes.subList(0, idx).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE } ?: active
        } else {
            active.copy(zoom = (active.zoom - 3.5f).coerceAtLeast(2.0f), tiltDegrees = 0f)
        }
        val transDur = active.transitionMs.coerceIn(250L, active.durationMs)
        val rawTransT = (localTimeMs.toFloat() / transDur).coerceIn(0f, 1f)
        val actionBaseMs = if (active.actionFullClipTiming) active.durationMs.coerceAtLeast(300L) else transDur
        val rawActionT = (localTimeMs.toFloat() / actionBaseMs).coerceIn(0f, 1f)

        val transitionBase = when (active.transition) {
            TransitionStyle.BEAT_SNAP -> easeOutExpo(rawTransT)
            TransitionStyle.SMOOTH_GLIDE -> easeInOutCubic(rawTransT)
            TransitionStyle.CINEMATIC_ARC, TransitionStyle.ORBIT_SWEEP -> easeInOutQuint(rawTransT)
        }
        val rawEased = applyEasingCurve(active.easingCurve, rawTransT, transitionBase)
        val timedActionT = SoundEffectsEngine.computeActionWindowProgress(
            rawProgress = rawActionT,
            actionStartFraction = active.actionStartFraction,
            actionEndFraction = active.actionEndFraction
        )
        val speedScaledT = (timedActionT * active.actionSpeed.multiplier).coerceIn(0f, 1f)

        // If emerging from the origin map, linger slightly near origin while squad rises up, then pan smoothly
        val easedT = if (active.emergeOriginFromMap && active.sceneType == SceneType.ROUTE_JOURNEY) {
            if (speedScaledT < 0.24f) {
                easeInOutCubic(speedScaledT / 0.24f) * 0.08f
            } else {
                0.08f + easeInOutCubic(((speedScaledT - 0.24f) / 0.76f).coerceIn(0f, 1f)) * 0.92f
            }
        } else {
            rawEased
        }

        val originLat = active.originLat ?: prev.lat
        val originLon = active.originLon ?: prev.lon
        val lat: Double
        val lon: Double
        val wpLat = active.waypointLat
        val wpLon = active.waypointLon
        val hasRoadWaypoints = active.routeWaypoints.isNotEmpty()
        val hasCustomOrigin = active.originLat != null && active.originLon != null
        val followActive = (active.followActionCamera || active.cameraFocusMode == CameraFocusMode.FOLLOW_ACTION) &&
            active.sceneType == SceneType.ROUTE_JOURNEY && (idx > 0 || hasCustomOrigin)

        if (active.vehicleType == VehicleType.MISSILE && wpLat != null && wpLon != null && active.sceneType == SceneType.ROUTE_JOURNEY) {
            val flightT = (speedScaledT / 0.76f).coerceIn(0f, 1f)
            if (flightT < 0.5f) {
                val subT = easeInOutCubic(flightT * 2f)
                lat = lerp(originLat, wpLat, subT.toDouble())
                lon = lerpShortestLon(originLon, wpLon, subT.toDouble())
            } else {
                val subT = easeInOutCubic(((flightT - 0.5f) * 2f).coerceIn(0f, 1f))
                lat = lerp(wpLat, active.lat, subT.toDouble())
                lon = lerpShortestLon(wpLon, active.lon, subT.toDouble())
            }
        } else if (followActive) {
            val followT = when (active.trailDirection) {
                TrailDirection.FORWARD -> speedScaledT
                TrailDirection.RETURN -> 1f - speedScaledT
                TrailDirection.ROUND_TRIP -> if (speedScaledT <= 0.5f) speedScaledT * 2f else (1f - speedScaledT) * 2f
            }
            val safeCap = if (active.vehicleType == VehicleType.ARMY || active.vehicleType == VehicleType.PEOPLE) 0.78f else 1f
            val moveT = (followT * safeCap).coerceIn(0f, 1f)
            if (hasRoadWaypoints) {
                val nodes = buildList {
                    add(originLat to originLon)
                    active.routeWaypoints.forEach { add(it.lat to it.lon) }
                    add(active.lat to active.lon)
                }
                val segCount = (nodes.size - 1).coerceAtLeast(1)
                val scaled = moveT * segCount
                val segIdx = scaled.toInt().coerceIn(0, segCount - 1)
                val segT = (scaled - segIdx).coerceIn(0f, 1f)
                lat = lerp(nodes[segIdx].first, nodes[segIdx + 1].first, segT.toDouble())
                lon = lerpShortestLon(nodes[segIdx].second, nodes[segIdx + 1].second, segT.toDouble())
            } else {
                lat = lerp(originLat, active.lat, moveT.toDouble())
                lon = lerpShortestLon(originLon, active.lon, moveT.toDouble())
            }
        } else {
            lat = lerp(originLat, active.lat, easedT.toDouble())
            lon = lerpShortestLon(originLon, active.lon, easedT.toDouble())
        }

        val distKm = InAppDecisionEngine.haversineKm(originLat, originLon, active.lat, active.lon)
        val dipDepth = when {
            active.sceneType == SceneType.BLANK_PAUSE || active.sceneType == SceneType.TEXT_TITLE_CARD -> 0f
            active.sceneType == SceneType.COUNTRY_COMPARISON -> 0.45f
            active.cameraFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> 0.5f
            active.vehicleType == VehicleType.MISSILE -> 3.8f
            active.transition == TransitionStyle.CINEMATIC_ARC ->
                (ln(distKm.coerceAtLeast(10.0)) * 0.75).toFloat().coerceIn(0.4f, 5.5f)
            active.transition == TransitionStyle.BEAT_SNAP -> 1.4f
            else -> 0.4f
        }
        val arcDip = sin(easedT * PI).toFloat() * dipDepth
        val baseZoom = lerp(prev.zoom.toDouble(), active.zoom.toDouble(), easedT.toDouble()).toFloat()
        val slowPushZoom = when {
            active.sceneType == SceneType.BLANK_PAUSE -> 0f
            active.sceneType == SceneType.COUNTRY_COMPARISON -> sceneProgress * 0.18f
            active.cameraFocusMode == CameraFocusMode.ZOOM_IN -> sceneProgress * 0.85f
            active.cameraFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> -sceneProgress * 0.25f
            else -> sceneProgress * 0.45f
        }
        val kenBurnsExtra = if (active.kenBurnsDrift && active.sceneType != SceneType.BLANK_PAUSE) {
            easeInOutCubic(sceneProgress) * 0.65f
        } else 0f
        val beatZoomKick = if (project.showBeatPulse) beatEnergy * 0.25f else 0f
        val zoom = (baseZoom - arcDip + slowPushZoom + kenBurnsExtra + beatZoomKick).coerceIn(1.2f, 17.5f)

        val orbitExtra = when {
            active.sceneType == SceneType.ORBIT_360 -> sceneProgress * 360f
            active.transition == TransitionStyle.ORBIT_SWEEP -> sceneProgress * 35f
            active.kenBurnsDrift -> easeInOutCubic(sceneProgress) * 6f
            else -> 0f
        }
        val bearing = lerp(prev.bearing.toDouble(), active.bearing.toDouble(), easedT.toDouble()).toFloat() + orbitExtra
        val tilt = lerp(prev.tiltDegrees.toDouble(), active.tiltDegrees.toDouble(), easedT.toDouble())
            .toFloat()
            .coerceIn(0f, 55f)

        // Camera tremor shake during missile detonation impact
        val shakeActive = (active.impactCameraShake || active.impactCraterFire || active.vehicleType == VehicleType.MISSILE) &&
            speedScaledT in 0.72f..0.94f
        val shakeGain = if (active.impactCameraShake) 0.95f else 0.45f
        val impactShake = if (shakeActive) {
            sin((timeMs / 24.0)).toFloat() * shakeGain * (1f - (speedScaledT - 0.72f) / 0.22f)
        } else 0f

        return CameraState(lat + impactShake, lon + impactShake * 0.85f, zoom, bearing, tilt, idx, sceneProgress, beatEnergy)
    }

    fun renderFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: VideoProject,
        timeMs: Long,
        manualCameraOverride: CameraState? = null,
        isExportMode: Boolean = false,
        activeDragTarget: DragOverlayTarget? = null,
        showDragSelectionHighlight: Boolean = false
    ) {
        if (!isExportMode) {
            overlayHitBoxes.clear()
        }
        val (sceneIdx, activeScene, localTimeMs) = findSceneAt(project, timeMs)
        val activeStyle = activeScene?.mapStyleOverride ?: project.mapStyle
        textPaint.typeface = resolveTypeface(activeScene?.labelFont ?: MapLabelFont.DEFAULT_SANS)

        val uiScale = (minOf(width, height) / 720f).coerceIn(0.85f, 3.2f)

        // Handle BLANK_PAUSE ("কিছু দেখাবে না") cleanly!
        if (manualCameraOverride == null && activeScene?.sceneType == SceneType.BLANK_PAUSE) {
            canvas.drawColor(0xFF000000.toInt())
            if (!isExportMode) {
                // In studio preview only, show a subtle non-exported guide text so editor knows why screen is blank
                monoPaint.textSize = 18f * uiScale
                monoPaint.color = 0x6694A3B8
                val msg = "BLANK / PAUSE (${formatDurationHms(activeScene.durationMs - localTimeMs)} left)"
                val tw = monoPaint.measureText(msg)
                canvas.drawText(msg, (width - tw) * 0.5f, height * 0.5f, monoPaint)
            }
            return
        }

        val cam = computeCameraAt(project, timeMs, manualCameraOverride)

        // 1. Ocean Base Background
        oceanPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            activeStyle.oceanTopHex, activeStyle.oceanBottomHex, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, oceanPaint)

        // Standard Web Mercator World Pixel Size aligned with Slippy Map Tiles
        val pixelsPerWorldWidth = (maxOf(width, height) * 0.62) * 2.0.pow((cam.zoom - 1f).toDouble())
        val centerMx = lonToMercatorX(cam.lon)
        val centerMy = latToMercatorY(cam.lat)

        fun projectX(lon: Double): Float {
            var dx = lonToMercatorX(lon) - centerMx
            if (dx > 0.5) dx -= 1.0
            if (dx < -0.5) dx += 1.0
            return width * 0.5f + (dx * pixelsPerWorldWidth).toFloat()
        }

        fun projectY(lat: Double): Float {
            val dy = latToMercatorY(lat) - centerMy
            return height * 0.5f + (dy * pixelsPerWorldWidth).toFloat()
        }

        canvas.save()
        val mapToScreenMatrix = buildMapToScreenMatrix(width, height, cam, camera3d, matrix3d)
        if (!mapToScreenMatrix.isIdentity) {
            canvas.concat(mapToScreenMatrix)
        }

        // 2. Vector Continents Base (Instant zero-latency underlay when offline or before tiles load)
        drawVectorBaseLayer(canvas, width, activeStyle, cam, pixelsPerWorldWidth, centerMx, ::projectY)

        // 3. REAL Map Tiles Layer (Satellite / Dark Matter / OSM Street / Topo)
        if (project.useRealMapTiles && tileEngine != null) {
            drawRealMapTiles(
                canvas = canvas,
                width = width,
                height = height,
                style = activeStyle,
                cam = cam,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                centerMx = centerMx,
                centerMy = centerMy
            )
        }

        // 4. Optional Graticule Grid
        if (project.showGrid) {
            drawGraticule(canvas, width, height, activeStyle, cam, ::projectX, ::projectY)
        }

        // 5a. Spotlight Dimming UNDERNEATH highlighted countries ("বাকিগুলো কালো হয়ে যাবে, শুধু নির্দিষ্ট দেশ ফোকাস")
        if (activeScene != null && activeScene.dimSurroundings) {
            drawSpotlightDimOverlay(
                canvas = canvas,
                width = width,
                height = height,
                activeScene = activeScene,
                camLon = cam.lon,
                centerMx = centerMx,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                progress = cam.sceneProgress,
                projectX = ::projectX,
                projectY = ::projectY
            )
        }

        // 5b. Country Highlight Polygon Glow + Animated Border Reveal (Natural Earth 10M Multi-Polygon!)
        if (activeScene != null) {
            val drawHighlight = activeScene.sceneType == SceneType.COUNTRY_HIGHLIGHT ||
                activeScene.sceneType == SceneType.COUNTRY_COMPARISON ||
                activeScene.highlightCountry != null ||
                activeScene.extraHighlightCountries.isNotEmpty()
            if (drawHighlight) {
                val borderTimedProgress = SoundEffectsEngine.computeActionWindowProgress(
                    rawProgress = cam.sceneProgress,
                    actionStartFraction = activeScene.actionStartFraction,
                    actionEndFraction = activeScene.actionEndFraction
                )
                activeScene.extraHighlightCountries.forEach { layer ->
                    if (!layer.showBorder) return@forEach
                    val rings = WorldAtlasData.findCountryRings(layer.countryName)
                    if (rings.isNotEmpty()) {
                        drawCountryHighlight(
                            canvas = canvas,
                            width = width,
                            rings = rings,
                            accentHex = layer.colorHex,
                            progress = borderTimedProgress,
                            camLon = cam.lon,
                            centerMx = centerMx,
                            pixelsPerWorldWidth = pixelsPerWorldWidth,
                            slowDraw = activeScene.borderDrawSpeedSlow,
                            strokeWidthPx = activeScene.borderWidthPx * uiScale,
                            highlightStyle = activeScene.highlightStyle,
                            popOut3D = activeScene.countryPopOut3D,
                            uiScale = uiScale,
                            projectY = ::projectY
                        )
                    }
                }
                val primaryName = activeScene.highlightCountry
                    ?: if (activeScene.sceneType == SceneType.COUNTRY_HIGHLIGHT) activeScene.placeName else null
                if (primaryName != null && activeScene.extraHighlightCountries.none { it.countryName.equals(primaryName, ignoreCase = true) }) {
                    val rings = WorldAtlasData.findCountryRings(primaryName)
                    if (rings.isNotEmpty()) {
                        val cHex = activeScene.borderColorHex ?: activeScene.accentColorHex
                        drawCountryHighlight(
                            canvas = canvas,
                            width = width,
                            rings = rings,
                            accentHex = cHex,
                            progress = borderTimedProgress,
                            camLon = cam.lon,
                            centerMx = centerMx,
                            pixelsPerWorldWidth = pixelsPerWorldWidth,
                            slowDraw = activeScene.borderDrawSpeedSlow,
                            strokeWidthPx = activeScene.borderWidthPx * uiScale,
                            highlightStyle = activeScene.highlightStyle,
                            popOut3D = activeScene.countryPopOut3D,
                            uiScale = uiScale,
                            projectY = ::projectY
                        )
                    }
                }
            }
        }

        // 5c. Missile Range & Radar Sweep Overlay (True Geodesic Radius Ring)
        if (activeScene?.rangeRing != null) {
            drawRangeRingOverlay(
                canvas = canvas,
                ring = activeScene.rangeRing,
                progress = cam.sceneProgress,
                timeMs = timeMs,
                centerMx = centerMx,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                width = width,
                height = height,
                uiScale = uiScale,
                recordMatrix = if (isExportMode) null else mapToScreenMatrix,
                projectY = ::projectY
            )
        }

        // 6. Live GPS Breadcrumb Path
        if (project.gpsTrack.size >= 2) {
            drawGpsTrack(canvas, project.gpsTrack, width, centerMx, pixelsPerWorldWidth, uiScale, ::projectY)
        }

        // 7. Animated Route Arc + Multi-Waypoint Road Path + Moving Vehicle / Marching Squad / Missile Salvo
        var legDistanceKm: Double? = null
        if (project.routeStyle != RouteStyle.NONE && activeScene?.sceneType == SceneType.ROUTE_JOURNEY) {
            val prevScene = if (sceneIdx > 0) {
                project.scenes.subList(0, sceneIdx)
                    .lastOrNull { it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD }
            } else null
            val effectiveFrom: AnimationScene? = when {
                activeScene.originLat != null && activeScene.originLon != null -> activeScene.copy(
                    placeName = activeScene.originName ?: "Origin",
                    lat = activeScene.originLat,
                    lon = activeScene.originLon
                )
                else -> prevScene
            }
            if (effectiveFrom != null) {
                legDistanceKm = if (activeScene.routeWaypoints.isNotEmpty()) {
                    var sum = 0.0
                    var curLat = effectiveFrom.lat
                    var curLon = effectiveFrom.lon
                    activeScene.routeWaypoints.forEach { wp ->
                        sum += InAppDecisionEngine.haversineKm(curLat, curLon, wp.lat, wp.lon)
                        curLat = wp.lat
                        curLon = wp.lon
                    }
                    sum + InAppDecisionEngine.haversineKm(curLat, curLon, activeScene.lat, activeScene.lon)
                } else {
                    InAppDecisionEngine.haversineKm(effectiveFrom.lat, effectiveFrom.lon, activeScene.lat, activeScene.lon)
                }
                val actionBaseMs = if (activeScene.actionFullClipTiming) {
                    activeScene.durationMs.coerceAtLeast(300L)
                } else {
                    activeScene.transitionMs.coerceIn(300L, activeScene.durationMs)
                }
                val rawActionProgress = (localTimeMs.toFloat() / actionBaseMs).coerceIn(0f, 1f)
                val transProgress = SoundEffectsEngine.computeActionWindowProgress(
                    rawProgress = rawActionProgress,
                    actionStartFraction = activeScene.actionStartFraction,
                    actionEndFraction = activeScene.actionEndFraction
                )
                drawSingleAnimatedRoute(
                    canvas = canvas,
                    style = activeStyle,
                    routeStyle = project.routeStyle,
                    from = effectiveFrom,
                    to = activeScene,
                    progress = transProgress,
                    timeMs = timeMs,
                    beatEnergy = cam.beatEnergy,
                    pixelsPerWorldWidth = pixelsPerWorldWidth,
                    centerMx = centerMx,
                    width = width,
                    uiScale = uiScale,
                    projectY = ::projectY
                )
            }
        }

        // 7b. Dual / Concurrent Map-Emerging & Marching Forces ("দুজনের প্রস্তুতি একসাথে দেখাও")
        if (activeScene != null && activeScene.dualMarchUnits.isNotEmpty()) {
            drawDualMarchingUnits(
                canvas = canvas,
                style = activeStyle,
                units = activeScene.dualMarchUnits,
                sceneProgress = cam.sceneProgress,
                timeMs = timeMs,
                beatEnergy = cam.beatEnergy,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                centerMx = centerMx,
                width = width,
                height = height,
                uiScale = uiScale,
                recordMatrix = if (isExportMode) null else mapToScreenMatrix,
                projectX = ::projectX,
                projectY = ::projectY
            )
        }

        // 8. Active Destination Pin & GeoLayers Callout (skip midpoint pin if dual overview, bloc highlight, or comparison HUD is shown)
        val primaryPinShown = activeScene != null &&
            activeScene.sceneType != SceneType.TEXT_TITLE_CARD &&
            activeScene.sceneType != SceneType.COUNTRY_COMPARISON &&
            activeScene.dualMarchUnits.isEmpty() &&
            activeScene.blocBadgeTitle == null &&
            (activeScene.sceneType != SceneType.FREEHAND_RECORDING || activeScene.showPlaceLabel || activeScene.showLocationPin)

        if (primaryPinShown) {
            if (activeScene.impactCraterFire && (sceneIdx == 0 || activeScene.sceneType != SceneType.ROUTE_JOURNEY)) {
                val impactT = ((cam.sceneProgress - 0.25f) / 0.35f).coerceIn(0f, 1f)
                if (impactT > 0.01f) {
                    drawImpactCraterAndFire(
                        canvas = canvas,
                        x = projectX(activeScene.lon),
                        y = projectY(activeScene.lat),
                        impactT = impactT,
                        timeMs = timeMs,
                        smokeEnabled = activeScene.impactSmokeEnabled || activeScene.impactCraterFire,
                        uiScale = uiScale * activeScene.iconScale.coerceIn(0.5f, 2.5f)
                    )
                }
            }
            val appear = (localTimeMs / 450f).coerceIn(0f, 1f)
            drawScenePinAndLabel(
                canvas = canvas,
                width = width,
                height = height,
                style = activeStyle,
                scene = activeScene,
                appearProgress = appear,
                timeMs = timeMs,
                beatEnergy = cam.beatEnergy,
                legDistanceKm = legDistanceKm,
                uiScale = uiScale,
                recordMatrix = if (isExportMode) null else mapToScreenMatrix,
                projectX = ::projectX,
                projectY = ::projectY
            )
            if (activeScene.sceneType != SceneType.ROUTE_JOURNEY &&
                activeScene.vehicleType in setOf(VehicleType.TANK, VehicleType.SUBMARINE, VehicleType.SATELLITE, VehicleType.DRONE)
            ) {
                val px = projectX(activeScene.lon)
                val py = projectY(activeScene.lat)
                val orbitRad = 36f * uiScale * activeScene.iconScale.coerceIn(0.6f, 2.0f)
                val theta = Math.toRadians((cam.sceneProgress * 360.0) % 360.0)
                val vx = px + (cos(theta) * orbitRad).toFloat()
                val vy = py + (sin(theta) * orbitRad * 0.65).toFloat()
                val tangentDeg = Math.toDegrees(theta + Math.PI / 2.0).toFloat()
                drawRouteVehicle(
                    canvas = canvas,
                    x = vx,
                    y = vy,
                    angleDeg = tangentDeg,
                    vehicle = activeScene.vehicleType,
                    style = activeStyle,
                    teamColorHex = activeScene.borderColorHex ?: activeStyle.accentHex,
                    beatEnergy = cam.beatEnergy,
                    timeMs = timeMs,
                    uiScale = uiScale * activeScene.iconScale.coerceIn(0.5f, 2.2f)
                )
            }
        }

        // 8c. Independent Per-Country Highlight Labels (so EVERY added country can be moved, edited, resized & deleted)
        if (activeScene != null &&
            activeScene.extraHighlightCountries.isNotEmpty() &&
            activeScene.sceneType != SceneType.TEXT_TITLE_CARD &&
            activeScene.dualMarchUnits.isEmpty()
        ) {
            val appear = (localTimeMs / 420f).coerceIn(0f, 1f)
            drawExtraCountryLabels(
                canvas = canvas,
                width = width,
                height = height,
                style = activeStyle,
                scene = activeScene,
                primaryPinShown = primaryPinShown,
                appearProgress = appear,
                uiScale = uiScale,
                recordMatrix = if (isExportMode) null else mapToScreenMatrix,
                projectX = ::projectX,
                projectY = ::projectY
            )
        }

        // 8d-map. Custom Shaded Polygon Zones (e.g., 65% Permafrost Belt, Arctic Tundra, Yamal Zone)
        val zoneLabelAnchors: List<Pair<Int, FloatArray>>? = activeScene?.takeIf {
            it.customZones.isNotEmpty() && it.sceneType != SceneType.TEXT_TITLE_CARD
        }?.let { sc ->
            val anchors = mutableListOf<Pair<Int, FloatArray>>()
            sc.customZones.forEachIndexed { idx, zone ->
                if (zone.points.size >= 3) {
                    val zonePath = Path()
                    var sumX = 0f
                    var sumY = 0f
                    zone.points.forEachIndexed { pi, pt ->
                        val px = projectX(pt.lon)
                        val py = projectY(pt.lat)
                        sumX += px
                        sumY += py
                        if (pi == 0) zonePath.moveTo(px, py) else zonePath.lineTo(px, py)
                    }
                    zonePath.close()
                    val cx = sumX / zone.points.size
                    val cy = sumY / zone.points.size
                    val fillAlphaInt = (zone.fillAlpha.coerceIn(0.05f, 0.75f) * 255f).toInt()
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = null
                    fillPaint.color = (fillAlphaInt shl 24) or (zone.fillColorHex and 0x00FFFFFF)
                    canvas.drawPath(zonePath, fillPaint)

                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(10f * uiScale, 6f * uiScale), (timeMs / 45f) % 16f)
                    strokePaint.strokeWidth = 2.6f * uiScale
                    strokePaint.color = zone.strokeColorHex
                    canvas.drawPath(zonePath, strokePaint)
                    strokePaint.pathEffect = null

                    if (zone.showLabel) {
                        val pts = floatArrayOf(cx, cy)
                        mapToScreenMatrix.mapPoints(pts)
                        anchors.add(idx to pts)
                    }
                } else if (zone.points.isNotEmpty()) {
                    // In-progress drawing preview dots & line segments
                    strokePaint.pathEffect = null
                    strokePaint.strokeWidth = 2.4f * uiScale
                    strokePaint.color = zone.strokeColorHex
                    val draftPath = Path()
                    zone.points.forEachIndexed { pi, pt ->
                        val px = projectX(pt.lon)
                        val py = projectY(pt.lat)
                        if (pi == 0) draftPath.moveTo(px, py) else draftPath.lineTo(px, py)
                        fillPaint.style = Paint.Style.FILL
                        fillPaint.color = zone.strokeColorHex
                        canvas.drawCircle(px, py, 5.5f * uiScale, fillPaint)
                    }
                    if (zone.points.size >= 2) canvas.drawPath(draftPath, strokePaint)
                }
            }
            anchors
        }

        // Compute exact screen-space anchor for Callout / Alert Arrow before restoring canvas
        val calloutScreenPos: FloatArray? = activeScene?.calloutOverlay?.let { co ->
            val targetLon = co.targetLon ?: activeScene.lon
            val targetLat = co.targetLat ?: activeScene.lat
            floatArrayOf(projectX(targetLon), projectY(targetLat)).also { pts ->
                mapToScreenMatrix.mapPoints(pts)
            }
        }

        // Compute exact screen-space anchors for Circular Photo Pop-up Pins before restoring canvas
        val photoPinScreenPositions: List<FloatArray>? = activeScene?.takeIf {
            it.photoPins.isNotEmpty() && it.sceneType != SceneType.TEXT_TITLE_CARD
        }?.photoPins?.map { pin ->
            floatArrayOf(projectX(pin.lon), projectY(pin.lat)).also { pts ->
                mapToScreenMatrix.mapPoints(pts)
            }
        }

        // Compute exact screen-space anchors for Documentary Vector Icon Markers
        val iconMarkerScreenPositions: List<FloatArray>? = activeScene?.takeIf {
            it.iconMarkers.isNotEmpty() && it.sceneType != SceneType.TEXT_TITLE_CARD
        }?.iconMarkers?.map { marker ->
            floatArrayOf(projectX(marker.lon), projectY(marker.lat)).also { pts ->
                mapToScreenMatrix.mapPoints(pts)
            }
        }

        canvas.restore()

        // 8b. Atmospheric Horizon Haze when tilted in 3D
        if (cam.tiltDegrees > 12f) {
            val hazeAlpha = ((cam.tiltDegrees - 12f) / 43f * 130f).toInt().coerceIn(20, 140)
            oceanPaint.shader = LinearGradient(
                0f, 0f, 0f, height * 0.28f,
                (activeStyle.oceanTopHex and 0x00FFFFFF) or (hazeAlpha shl 24),
                0x00000000,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height * 0.28f, oceanPaint)
        }

        // 8c. Day-Night Sun / Shadow & Terminator Lighting Effect
        if (activeScene != null && activeScene.dayNightMode != DayNightMode.OFF) {
            drawDayNightLightingOverlay(
                canvas = canvas,
                width = width,
                height = height,
                mode = activeScene.dayNightMode,
                progress = cam.sceneProgress,
                timeMs = timeMs,
                uiScale = uiScale
            )
        }

        // 8d. Animated Moving Clouds, Rain & Storm Weather Overlays
        if (activeScene != null && activeScene.weatherEffect != WeatherEffect.NONE) {
            drawWeatherOverlay(
                canvas = canvas,
                width = width,
                height = height,
                weather = activeScene.weatherEffect,
                timeMs = timeMs,
                uiScale = uiScale
            )
        }

        // 9. Title Card Overlay (for TEXT_TITLE_CARD scenes)
        if (manualCameraOverride == null && activeScene?.sceneType == SceneType.TEXT_TITLE_CARD) {
            drawTitleCardOverlay(canvas, width, height, activeStyle, activeScene, localTimeMs, uiScale)
        }

        // 9b. Country Comparison & Single-Country Statistics Overlay (for COUNTRY_COMPARISON scenes)
        if (manualCameraOverride == null &&
            activeScene?.sceneType == SceneType.COUNTRY_COMPARISON &&
            activeScene.comparisonCountries.isNotEmpty() &&
            activeScene.showCompareCard
        ) {
            drawCountryComparisonOverlay(
                canvas = canvas,
                width = width,
                height = height,
                style = activeStyle,
                scene = activeScene,
                progress = cam.sceneProgress,
                uiScale = uiScale,
                recordBounds = !isExportMode
            )
        }

        // 9c. Map Callout Leader Arrow & Alert Badge Overlay
        if (activeScene?.calloutOverlay != null &&
            calloutScreenPos != null &&
            activeScene.sceneType != SceneType.TEXT_TITLE_CARD
        ) {
            drawMapCalloutOverlay(
                canvas = canvas,
                width = width,
                height = height,
                style = activeStyle,
                callout = activeScene.calloutOverlay,
                anchorX = calloutScreenPos[0],
                anchorY = calloutScreenPos[1],
                progress = cam.sceneProgress,
                timeMs = timeMs,
                uiScale = uiScale,
                recordBounds = !isExportMode
            )
        }

        // 9c-2. Circular Photo Pop-up Callout Bubbles (GeoLayers / Johnny Harris Documentary Style)
        if (activeScene != null && photoPinScreenPositions != null && activeScene.photoPins.isNotEmpty()) {
            drawPhotoPinsOverlay(
                canvas = canvas,
                width = width,
                height = height,
                style = activeStyle,
                scene = activeScene,
                anchors = photoPinScreenPositions,
                progress = cam.sceneProgress,
                timeMs = timeMs,
                uiScale = uiScale,
                recordBounds = !isExportMode
            )
        }

        // 9c-3. Custom Zone Region Labels (screen-space upright & draggable)
        if (activeScene != null && !zoneLabelAnchors.isNullOrEmpty()) {
            val zTypeface = resolveTypeface(activeScene.labelFont)
            zoneLabelAnchors.forEach { (idx, anchor) ->
                val zone = activeScene.customZones.getOrNull(idx) ?: return@forEach
                val lx = (anchor[0] + zone.labelOffsetX * width).coerceIn(48f * uiScale, width - 48f * uiScale)
                val ly = (anchor[1] + zone.labelOffsetY * height).coerceIn(36f * uiScale, height - 36f * uiScale)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = zTypeface
                    textSize = 12.5f * uiScale
                    color = 0xFFFFFFFF.toInt()
                    textAlign = Paint.Align.CENTER
                }
                val tw = tp.measureText(zone.name)
                val padX = 11f * uiScale
                val padY = 5.5f * uiScale
                val pill = RectF(lx - tw * 0.5f - padX, ly - tp.textSize * 0.8f - padY, lx + tw * 0.5f + padX, ly + tp.descent() + padY)
                fillPaint.style = Paint.Style.FILL
                fillPaint.shader = null
                fillPaint.color = 0xCC091322.toInt()
                canvas.drawRoundRect(pill, 9f * uiScale, 9f * uiScale, fillPaint)
                strokePaint.pathEffect = null
                strokePaint.strokeWidth = 1.6f * uiScale
                strokePaint.color = zone.strokeColorHex
                canvas.drawRoundRect(pill, 9f * uiScale, 9f * uiScale, strokePaint)
                canvas.drawText(zone.name, lx, ly, tp)
                if (!isExportMode) {
                    recordHitBox(DragOverlayTarget.ZoneLabel(idx, zone.name.ifBlank { "Zone ${idx + 1}" }), pill)
                }
            }
        }

        // 9c-4. Documentary Vector Icon Markers (Biohazard, Nuclear, Gas, Thermometer, Reindeer...)
        if (activeScene != null && iconMarkerScreenPositions != null && activeScene.iconMarkers.isNotEmpty()) {
            val mTypeface = resolveTypeface(activeScene.labelFont)
            activeScene.iconMarkers.forEachIndexed { idx, marker ->
                val anchor = iconMarkerScreenPositions.getOrNull(idx) ?: return@forEachIndexed
                val startFrac = (0.06f + idx * 0.12f).coerceAtMost(0.65f)
                val popScale = if (!isExportMode && cam.sceneProgress <= 0.01f) 1f else computePhotoPinPopScale(cam.sceneProgress, startFrac, 0.16f)
                if (popScale <= 0.01f) return@forEachIndexed
                val cx = (anchor[0] + marker.offsetX * width).coerceIn(32f * uiScale, width - 32f * uiScale)
                val cy = (anchor[1] + marker.offsetY * height).coerceIn(32f * uiScale, height - 32f * uiScale)
                val radius = (22f * uiScale * marker.sizeScale.coerceIn(0.55f, 2.2f) * popScale)

                if (marker.showPulseRing) {
                    val pulse = ((timeMs / 1200f + idx * 0.35f) % 1f)
                    strokePaint.pathEffect = null
                    strokePaint.strokeWidth = 2.2f * uiScale
                    val pAlpha = ((1f - pulse) * 165f).toInt().coerceIn(0, 165)
                    strokePaint.color = (pAlpha shl 24) or (marker.colorHex and 0x00FFFFFF)
                    canvas.drawCircle(cx, cy, radius * (1.0f + pulse * 0.72f), strokePaint)
                }

                fillPaint.style = Paint.Style.FILL
                fillPaint.shader = null
                fillPaint.color = 0xE6080E1A.toInt()
                canvas.drawCircle(cx, cy, radius, fillPaint)
                strokePaint.strokeWidth = 2.4f * uiScale
                strokePaint.color = marker.colorHex
                canvas.drawCircle(cx, cy, radius, strokePaint)

                canvas.save()
                canvas.translate(cx, cy)
                DocumentaryOverlayRenderer.drawIconSymbol(canvas, marker.iconType, radius * 0.72f, marker.colorHex)
                canvas.restore()

                var hitBottom = cy + radius
                if (marker.label.isNotBlank()) {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = mTypeface
                        textSize = 10.5f * uiScale
                        color = 0xFFFFFFFF.toInt()
                        textAlign = Paint.Align.CENTER
                    }
                    val tw = tp.measureText(marker.label)
                    val pyTop = cy + radius + 3f * uiScale
                    val pill = RectF(cx - tw * 0.5f - 7f * uiScale, pyTop, cx + tw * 0.5f + 7f * uiScale, pyTop + tp.textSize + 6f * uiScale)
                    fillPaint.color = 0xCC091322.toInt()
                    canvas.drawRoundRect(pill, 6f * uiScale, 6f * uiScale, fillPaint)
                    canvas.drawText(marker.label, cx, pyTop + tp.textSize + 1f * uiScale, tp)
                    hitBottom = pill.bottom
                }
                if (!isExportMode) {
                    recordHitBox(
                        DragOverlayTarget.IconMarker(idx, marker.label.ifBlank { marker.iconType.bengaliName }),
                        RectF(cx - radius, cy - radius, cx + radius, hitBottom)
                    )
                }
            }
        }

        // 9d. YouTube Pro Documentary Overlays: Year Ticker, Alliance Bloc Pill, Hook Banner & Lower-Third
        if (activeScene != null) {
            if (activeScene.startYear != null) {
                drawYearTickerOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    style = activeStyle,
                    startYear = activeScene.startYear,
                    endYear = activeScene.endYear,
                    offsetX = activeScene.yearTickerOffsetX,
                    offsetY = activeScene.yearTickerOffsetY,
                    progress = cam.sceneProgress,
                    uiScale = uiScale,
                    recordBounds = !isExportMode
                )
            }
            if (activeScene.blocBadgeTitle != null && activeScene.sceneType != SceneType.TEXT_TITLE_CARD) {
                drawBlocBadgeOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    style = activeStyle,
                    badgeTitle = activeScene.blocBadgeTitle,
                    hasYearTickerAbove = activeScene.startYear != null,
                    offsetX = activeScene.blocOffsetX,
                    offsetY = activeScene.blocOffsetY,
                    progress = cam.sceneProgress,
                    uiScale = uiScale,
                    recordBounds = !isExportMode
                )
            }
            if (activeScene.hookTitleText != null && activeScene.sceneType != SceneType.TEXT_TITLE_CARD) {
                drawHookBannerOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    style = activeStyle,
                    hookText = activeScene.hookTitleText,
                    hasTopLeftBadges = activeScene.startYear != null || activeScene.blocBadgeTitle != null,
                    offsetX = activeScene.hookOffsetX,
                    offsetY = activeScene.hookOffsetY,
                    textScale = activeScene.labelScale,
                    progress = cam.sceneProgress,
                    uiScale = uiScale,
                    recordBounds = !isExportMode
                )
            }
            if (activeScene.lowerThirdText != null &&
                activeScene.sceneType != SceneType.TEXT_TITLE_CARD &&
                activeScene.sceneType != SceneType.COUNTRY_COMPARISON
            ) {
                drawLowerThirdOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    style = activeStyle,
                    captionText = activeScene.lowerThirdText,
                    offsetX = activeScene.lowerThirdOffsetX,
                    offsetY = activeScene.lowerThirdOffsetY,
                    textScale = activeScene.labelScale,
                    progress = cam.sceneProgress,
                    uiScale = uiScale,
                    recordBounds = !isExportMode
                )
            }
            if (activeScene.statCounter != null && activeScene.sceneType != SceneType.TEXT_TITLE_CARD) {
                drawStatCounterOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    style = activeStyle,
                    counter = activeScene.statCounter,
                    offsetX = activeScene.counterOffsetX,
                    offsetY = activeScene.counterOffsetY,
                    progress = cam.sceneProgress,
                    uiScale = uiScale,
                    recordBounds = !isExportMode
                )
            }
            // 9e. Full-Screen / Side-Panel Infographic Image Cutaway Card
            activeScene.cutawayCard?.let { card ->
                val bmp = getCachedCutawayBitmap(card.imagePath)
                DocumentaryOverlayRenderer.drawCutawayCardOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    card = card,
                    bitmap = bmp,
                    sceneProgress = cam.sceneProgress,
                    isPreviewIdle = !isExportMode && cam.sceneProgress <= 0.01f,
                    uiScale = uiScale,
                    typeface = resolveTypeface(activeScene.labelFont)
                )
            }
            if (activeScene.cinematicFrame && activeScene.sceneType != SceneType.BLANK_PAUSE) {
                drawCinematicFrameOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    progress = cam.sceneProgress,
                    uiScale = uiScale
                )
            }
        }

        // 9f. Timed Bengali Subtitles Overlay
        if (project.showSubtitles && project.subtitleCues.isNotEmpty()) {
            val activeCue = SubtitleAndStoryboardEngine.findActiveCue(project.subtitleCues, timeMs)
            if (activeCue != null) {
                val activeFont = activeScene?.labelFont ?: MapLabelFont.DEFAULT_SANS
                DocumentaryOverlayRenderer.drawSubtitleOverlay(
                    canvas = canvas,
                    width = width,
                    height = height,
                    cue = activeCue,
                    cinematicFrame = activeScene?.cinematicFrame == true,
                    uiScale = uiScale,
                    typeface = resolveTypeface(activeFont)
                )
            }
        }

        // 10. Beat-Reactive Edge Pulse
        if (project.showBeatPulse && cam.beatEnergy > 0.05f) {
            strokePaint.color = (activeStyle.accentHex and 0x00FFFFFF) or ((cam.beatEnergy * 95).toInt() shl 24)
            strokePaint.strokeWidth = (6f + cam.beatEnergy * 8f) * uiScale
            canvas.drawRect(0f, 0f, width, height, strokePaint)
        }

        // 11. GeoLayers Pro HUD Overlay
        drawHudOverlay(canvas, width, height, project, activeScene, activeStyle, cam, timeMs, uiScale, recordBounds = !isExportMode)

        // 12. Visual Drag Target Highlight Box in Studio Preview
        if (!isExportMode && showDragSelectionHighlight) {
            drawDragSelectionOutline(canvas, activeDragTarget, uiScale)
        }
    }

    private fun drawRealMapTiles(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        cam: CameraState,
        pixelsPerWorldWidth: Double,
        centerMx: Double,
        centerMy: Double
    ) {
        val engine = tileEngine ?: return
        val tileZBoost = if (maxOf(width, height) >= 2200f) 1 else 0
        val tileZ = (floor(cam.zoom.toDouble()).toInt() + tileZBoost).coerceIn(1, 17)

        fun renderTileLevel(zl: Int, drawLabels: Boolean, maxSpan: Int) {
            val n = 1 shl zl
            val bounds = computeVisibleTileBounds(width, height, cam, zl, maxSpanPerAxis = maxSpan)
            for (tx in bounds.minTx..bounds.maxTx) {
                for (ty in bounds.minTy..bounds.maxTy) {
                    val leftFrac = tx.toDouble() / n
                    val topFrac = ty.toDouble() / n
                    val rightFrac = (tx + 1).toDouble() / n
                    val bottomFrac = (ty + 1).toDouble() / n

                    val screenL = (width * 0.5 + (leftFrac - centerMx) * pixelsPerWorldWidth).toFloat()
                    val screenT = (height * 0.5 + (topFrac - centerMy) * pixelsPerWorldWidth).toFloat()
                    val screenR = (width * 0.5 + (rightFrac - centerMx) * pixelsPerWorldWidth).toFloat()
                    val screenB = (height * 0.5 + (bottomFrac - centerMy) * pixelsPerWorldWidth).toFloat()
                    dstRect.set(screenL - 0.8f, screenT - 0.8f, screenR + 0.8f, screenB + 0.8f)

                    val wrappedTx = ((tx % n) + n) % n
                    drawSingleTileLookup(canvas, engine.getTileOrParent(style, zl, wrappedTx, ty, false), zl, wrappedTx, ty)
                    if (drawLabels && style == MapStyle.SATELLITE_HYBRID) {
                        drawSingleTileLookup(canvas, engine.getTileOrParent(style, zl, wrappedTx, ty, true), zl, wrappedTx, ty)
                    }
                }
            }
        }

        // 1. Coarse full-viewport base pass first so tilted horizon & rotated corners are NEVER blank
        if (tileZ >= 3) {
            val coarseZ = (tileZ - 2).coerceIn(1, 15)
            renderTileLevel(coarseZ, drawLabels = false, maxSpan = 22)
        }
        // 2. Crisp detail pass on top
        renderTileLevel(tileZ, drawLabels = true, maxSpan = 28)
    }

    private fun drawSingleTileLookup(
        canvas: Canvas,
        lookup: RealMapTileEngine.TileLookupResult?,
        targetZ: Int,
        targetX: Int,
        targetY: Int
    ) {
        if (lookup == null) return
        val bmp = lookup.bitmap
        if (lookup.isExactZoom) {
            srcRect.set(0, 0, bmp.width, bmp.height)
            canvas.drawBitmap(bmp, srcRect, dstRect, tilePaint)
        } else {
            val zDiff = targetZ - lookup.sourceZ
            val divisor = 1 shl zDiff
            val subX = targetX - (lookup.sourceX shl zDiff)
            val subY = targetY - (lookup.sourceY shl zDiff)
            val sw = bmp.width.toFloat() / divisor
            val sh = bmp.height.toFloat() / divisor
            srcRect.set(
                (subX * sw).toInt(),
                (subY * sh).toInt(),
                ((subX + 1) * sw).toInt(),
                ((subY + 1) * sh).toInt()
            )
            canvas.drawBitmap(bmp, srcRect, dstRect, tilePaint)
        }
    }

    private fun drawVectorBaseLayer(
        canvas: Canvas,
        width: Float,
        style: MapStyle,
        cam: CameraState,
        pixelsPerWorldWidth: Double,
        centerMx: Double,
        projectY: (Double) -> Float
    ) {
        landFillPaint.color = style.landFillHex
        landGlowPaint.color = style.landStrokeHex
        landGlowPaint.strokeWidth = 1.4f

        for (poly in WorldAtlasData.landPolygons) {
            reusablePath.reset()
            val pts = poly.points
            if (pts.size < 6) continue
            appendContinuousGeoRing(
                path = reusablePath,
                pts = pts,
                camLon = cam.lon,
                centerMx = centerMx,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                viewportWidth = width,
                closeRing = true,
                projectY = projectY
            )
            canvas.drawPath(reusablePath, landFillPaint)
            canvas.drawPath(reusablePath, landGlowPaint)
        }
    }

    private fun drawCountryHighlight(
        canvas: Canvas,
        width: Float,
        rings: List<FloatArray>,
        accentHex: Int,
        progress: Float,
        camLon: Double,
        centerMx: Double,
        pixelsPerWorldWidth: Double,
        slowDraw: Boolean = false,
        strokeWidthPx: Float = 4.6f,
        highlightStyle: HighlightStyle = HighlightStyle.PULSE,
        popOut3D: Boolean = false,
        uiScale: Float = 1f,
        projectY: (Double) -> Float
    ) {
        reusablePath.reset()
        reusablePath.fillType = Path.FillType.EVEN_ODD
        for (pts in rings) {
            if (pts.size < 6) continue
            appendContinuousGeoRing(
                path = reusablePath,
                pts = pts,
                camLon = camLon,
                centerMx = centerMx,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                viewportWidth = width,
                closeRing = true,
                projectY = projectY
            )
        }

        val liftT = if (popOut3D) easeOutExpo(((progress - 0.04f) / 0.35f).coerceIn(0f, 1f)) else 0f
        if (popOut3D && liftT > 0.02f) {
            canvas.save()
            canvas.translate(8f * uiScale * liftT, 14f * uiScale * liftT)
            fillPaint.color = ((150 * liftT).toInt().coerceIn(0, 165) shl 24) or 0x00020612
            canvas.drawPath(reusablePath, fillPaint)
            canvas.restore()
        }

        canvas.save()
        if (popOut3D && liftT > 0.02f) {
            canvas.translate(-2f * uiScale * liftT, -11f * uiScale * liftT)
        }

        val revealWindow = if (slowDraw) 0.78f else 0.38f
        val revealT = (progress / revealWindow).coerceIn(0f, 1f)
        val fillFade = ((progress - 0.08f) / 0.32f).coerceIn(0f, 1f)
        val fillAlpha = when {
            popOut3D -> (128 * fillFade).toInt().coerceIn(0, 150)
            highlightStyle == HighlightStyle.SOLID -> (96 * fillFade).toInt().coerceIn(0, 120)
            highlightStyle == HighlightStyle.GLOW -> ((76 + (sin(progress * PI * 3) * 18).toInt()) * fillFade).toInt().coerceIn(0, 110)
            else -> ((58 + (sin(progress * PI * 4) * 22).toInt()) * fillFade).toInt().coerceIn(0, 102)
        }
        if (fillAlpha > 0) {
            fillPaint.color = (accentHex and 0x00FFFFFF) or (fillAlpha shl 24)
            canvas.drawPath(reusablePath, fillPaint)
        }

        // Animated progressive border/underline draw across ALL polygon contours (mainland + islands)
        pathMeasure.setPath(reusablePath, false)
        partialPath.reset()
        var primaryTipX = 0f
        var primaryTipY = 0f
        var hasPrimaryTip = false
        var contourCount = 0
        do {
            val cLen = pathMeasure.length
            if (cLen > 1f) {
                val drawDist = cLen * revealT
                if (drawDist > 0.5f) {
                    pathMeasure.getSegment(0f, drawDist, partialPath, true)
                    if (contourCount == 0 && revealT in 0.02f..0.99f) {
                        val pos = FloatArray(2)
                        pathMeasure.getPosTan(drawDist, pos, null)
                        primaryTipX = pos[0]
                        primaryTipY = pos[1]
                        hasPrimaryTip = true
                    }
                }
                contourCount++
            }
        } while (pathMeasure.nextContour())

        if (!partialPath.isEmpty) {
            if (highlightStyle == HighlightStyle.GLOW || popOut3D) {
                strokePaint.color = (accentHex and 0x00FFFFFF) or 0x44000000
                strokePaint.strokeWidth = (strokeWidthPx * 3.8f).coerceAtLeast(14f * uiScale)
                canvas.drawPath(partialPath, strokePaint)
                strokePaint.color = (accentHex and 0x00FFFFFF) or 0x88000000.toInt()
                strokePaint.strokeWidth = (strokeWidthPx * 2.1f).coerceAtLeast(9f * uiScale)
                canvas.drawPath(partialPath, strokePaint)
            } else {
                strokePaint.color = (accentHex and 0x00FFFFFF) or 0x66000000
                strokePaint.strokeWidth = (strokeWidthPx * 2.3f).coerceAtLeast(9f * uiScale)
                canvas.drawPath(partialPath, strokePaint)
            }

            strokePaint.color = if (highlightStyle == HighlightStyle.GLOW || popOut3D) 0xFFFFFFFF.toInt() else accentHex
            strokePaint.strokeWidth = strokeWidthPx.coerceIn(2.2f * uiScale, 12f * uiScale)
            canvas.drawPath(partialPath, strokePaint)
            if (highlightStyle == HighlightStyle.GLOW || popOut3D) {
                strokePaint.color = accentHex
                strokePaint.strokeWidth = (strokeWidthPx * 1.15f).coerceIn(2.5f * uiScale, 13f * uiScale)
                canvas.drawPath(partialPath, strokePaint)
            }
        }

        if (hasPrimaryTip) {
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(primaryTipX, primaryTipY, 5.5f * uiScale, fillPaint)
            fillPaint.color = (accentHex and 0x00FFFFFF) or 0x88000000.toInt()
            canvas.drawCircle(primaryTipX, primaryTipY, 11f * uiScale, fillPaint)
        }
        canvas.restore()
    }

    /**
     * Spotlights the focused country or circular region cleanly while darkening the surrounding map.
     * Uses continuous ring unwrapping + INVERSE_EVEN_ODD so borders never streak across the screen.
     */
    private fun drawSpotlightDimOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        activeScene: AnimationScene,
        camLon: Double,
        centerMx: Double,
        pixelsPerWorldWidth: Double,
        progress: Float,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        val fade = (progress / 0.25f).coerceIn(0f, 1f)
        val dimAlpha = (212 * fade).toInt().coerceIn(0, 218)
        if (dimAlpha <= 0) return

        reusablePath.reset()
        val targetCountry = activeScene.highlightCountry ?: activeScene.placeName
        var addedAny = false
        if (activeScene.extraHighlightCountries.isNotEmpty()) {
            activeScene.extraHighlightCountries.forEach { layer ->
                WorldAtlasData.findCountryRings(layer.countryName).forEach { p ->
                    if (p.size >= 6) {
                        appendContinuousGeoRing(
                            path = reusablePath,
                            pts = p,
                            camLon = camLon,
                            centerMx = centerMx,
                            pixelsPerWorldWidth = pixelsPerWorldWidth,
                            viewportWidth = width,
                            closeRing = true,
                            projectY = projectY
                        )
                        addedAny = true
                    }
                }
            }
        } else {
            WorldAtlasData.findCountryRings(targetCountry).forEach { poly ->
                if (poly.size >= 6) {
                    appendContinuousGeoRing(
                        path = reusablePath,
                        pts = poly,
                        camLon = camLon,
                        centerMx = centerMx,
                        pixelsPerWorldWidth = pixelsPerWorldWidth,
                        viewportWidth = width,
                        closeRing = true,
                        projectY = projectY
                    )
                    addedAny = true
                }
            }
        }
        if (!addedAny) {
            val sx = projectX(activeScene.lon)
            val sy = projectY(activeScene.lat)
            val radius = (minOf(width, height) * 0.22f).coerceIn(70f, 680f)
            reusablePath.addCircle(sx, sy, radius, Path.Direction.CW)
        }

        reusablePath.fillType = Path.FillType.INVERSE_EVEN_ODD
        fillPaint.color = (dimAlpha shl 24) or 0x0002050E
        canvas.drawPath(reusablePath, fillPaint)
        reusablePath.fillType = Path.FillType.WINDING
    }

    /**
     * Draws a true spherical-Earth geodesic Range & Radar Sweep circle around [ring]
     * with continuous antimeridian unwrapping so it never streaks horizontally.
     */
    private fun drawRangeRingOverlay(
        canvas: Canvas,
        ring: RangeRingOverlay,
        progress: Float,
        timeMs: Long,
        centerMx: Double,
        pixelsPerWorldWidth: Double,
        width: Float,
        height: Float,
        uiScale: Float = 1f,
        recordMatrix: Matrix? = null,
        projectY: (Double) -> Float
    ) {
        val expandT = easeInOutCubic((progress / 0.34f).coerceIn(0f, 1f))
        if (expandT <= 0.02f) return

        val currentRadiusKm = ring.radiusKm * expandT
        val earthR = 6371.0
        val lat1 = Math.toRadians(ring.centerLat)
        val lon1 = Math.toRadians(ring.centerLon)
        val cx = projectWrappedX(ring.centerLon, centerMx, pixelsPerWorldWidth, width)
        val cy = projectY(ring.centerLat)

        fun continuousRingPoint(lat2Rad: Double, lon2Rad: Double): Pair<Float, Float> {
            val lat2Deg = Math.toDegrees(lat2Rad)
            val lon2Deg = Math.toDegrees(lon2Rad)
            val dx = shortestLonDeltaNorm(ring.centerLon, lon2Deg) * pixelsPerWorldWidth
            return (cx + dx.toFloat()) to projectY(lat2Deg)
        }

        fun buildRingPath(radiusKm: Double): Pair<Path, Pair<Float, Float>> {
            val d = (radiusKm / earthR).coerceIn(0.001, PI * 0.85)
            val p = Path()
            var topX = cx
            var topY = cy
            val segments = 72
            for (i in 0..segments) {
                val brng = 2.0 * PI * i / segments
                val sinLat2 = sin(lat1) * cos(d) + cos(lat1) * sin(d) * cos(brng)
                val lat2 = asin(sinLat2.coerceIn(-1.0, 1.0))
                val lon2 = lon1 + atan2(
                    sin(brng) * sin(d) * cos(lat1),
                    cos(d) - sin(lat1) * sin(lat2)
                )
                val (px, py) = continuousRingPoint(lat2, lon2)
                if (i == 0) {
                    p.moveTo(px, py)
                    topX = px
                    topY = py
                } else {
                    p.lineTo(px, py)
                }
            }
            p.close()
            return p to (topX to topY)
        }

        val (outerPath, topEdge) = buildRingPath(currentRadiusKm)
        val (innerPath, _) = buildRingPath(currentRadiusKm * 0.5)

        // Subtle translucent threat/coverage zone fill
        fillPaint.color = (ring.colorHex and 0x00FFFFFF) or 0x24000000
        canvas.drawPath(outerPath, fillPaint)

        // Rotating radar sweep sector inside the geodesic circle
        if (ring.showRadarSweep && expandT > 0.3f) {
            val sweepAngle = ((timeMs % 2800L) / 2800.0) * 2.0 * PI
            val wedgeSpread = 0.52 // ~30 deg wedge
            val d = (currentRadiusKm / earthR).coerceIn(0.001, PI * 0.85)
            val wedge = Path().apply {
                moveTo(cx, cy)
                for (s in 0..10) {
                    val b = sweepAngle - wedgeSpread * (1.0 - s / 10.0)
                    val lat2 = asin((sin(lat1) * cos(d) + cos(lat1) * sin(d) * cos(b)).coerceIn(-1.0, 1.0))
                    val lon2 = lon1 + atan2(sin(b) * sin(d) * cos(lat1), cos(d) - sin(lat1) * sin(lat2))
                    val (wx, wy) = continuousRingPoint(lat2, lon2)
                    lineTo(wx, wy)
                }
                close()
            }
            fillPaint.color = (ring.colorHex and 0x00FFFFFF) or 0x44000000
            canvas.drawPath(wedge, fillPaint)
        }

        // Concentric 50% inner dashed range ring
        strokePaint.color = (ring.colorHex and 0x00FFFFFF) or 0x88000000.toInt()
        strokePaint.strokeWidth = 2.0f * uiScale
        strokePaint.pathEffect = DashPathEffect(floatArrayOf(10f * uiScale, 8f * uiScale), 0f)
        canvas.drawPath(innerPath, strokePaint)
        strokePaint.pathEffect = null

        // Outer neon glow & main crisp circumference ring
        strokePaint.color = (ring.colorHex and 0x00FFFFFF) or 0x55000000
        strokePaint.strokeWidth = 10f * uiScale
        canvas.drawPath(outerPath, strokePaint)

        strokePaint.color = ring.colorHex
        strokePaint.strokeWidth = 3.2f * uiScale
        canvas.drawPath(outerPath, strokePaint)

        // Radius range badge at top perimeter (movable & hideable)
        if (ring.showBadge && expandT > 0.45f) {
            val badge = "${currentRadiusKm.roundToInt()} KM RANGE"
            monoPaint.textSize = 14f * uiScale
            val tw = monoPaint.measureText(badge)
            val padX = 10f * uiScale
            val boxW = tw + padX * 2f
            val boxH = 24f * uiScale
            val bx = (topEdge.first - boxW * 0.5f + ring.badgeOffsetX * width)
                .coerceIn(8f * uiScale, (width - boxW - 8f * uiScale).coerceAtLeast(8f * uiScale))
            val by = (topEdge.second - 28f * uiScale + ring.badgeOffsetY * height)
                .coerceIn(8f * uiScale, (height - boxH - 8f * uiScale).coerceAtLeast(8f * uiScale))
            val boxRect = RectF(bx, by, bx + boxW, by + boxH)
            if (ring.showBadgeBg) {
                fillPaint.color = 0xE609131F.toInt()
                canvas.drawRoundRect(boxRect, 8f * uiScale, 8f * uiScale, fillPaint)
                strokePaint.color = ring.colorHex
                strokePaint.strokeWidth = 1.6f * uiScale
                canvas.drawRoundRect(boxRect, 8f * uiScale, 8f * uiScale, strokePaint)
            } else {
                monoPaint.setShadowLayer(4f * uiScale, 0f, 1.5f * uiScale, 0xE6000000.toInt())
            }
            monoPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawText(badge, bx + padX, by + 17f * uiScale, monoPaint)
            if (!ring.showBadgeBg) monoPaint.clearShadowLayer()
            if (recordMatrix != null) {
                recordHitBox(DragOverlayTarget.Fixed.RANGE_BADGE, boxRect, recordMatrix)
            }
        }
    }

    private fun drawGraticule(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        cam: CameraState,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        gridPaint.color = style.gridHex
        gridPaint.strokeWidth = 1f
        val stepDeg = when {
            cam.zoom < 3f -> 30
            cam.zoom < 7f -> 15
            cam.zoom < 12f -> 5
            else -> 1
        }
        for (lon in -180..180 step stepDeg) {
            val x = projectX(lon.toDouble())
            if (x in -50f..(width + 50f)) canvas.drawLine(x, 0f, x, height, gridPaint)
        }
        for (lat in -75..75 step stepDeg) {
            val y = projectY(lat.toDouble())
            if (y in -50f..(height + 50f)) canvas.drawLine(0f, y, width, y, gridPaint)
        }
    }

    private fun drawGpsTrack(
        canvas: Canvas,
        points: List<GpsPoint>,
        width: Float,
        centerMx: Double,
        pixelsPerWorldWidth: Double,
        uiScale: Float = 1f,
        projectY: (Double) -> Float
    ) {
        reusablePath.reset()
        var prevLon = points.first().lon
        var curX = projectWrappedX(prevLon, centerMx, pixelsPerWorldWidth, width)
        reusablePath.moveTo(curX, projectY(points.first().lat))
        for (idx in 1 until points.size) {
            val pt = points[idx]
            curX += (shortestLonDeltaNorm(prevLon, pt.lon) * pixelsPerWorldWidth).toFloat()
            prevLon = pt.lon
            reusablePath.lineTo(curX, projectY(pt.lat))
        }
        routeGlowPaint.color = 0x5500E676
        routeGlowPaint.strokeWidth = 10f * uiScale
        canvas.drawPath(reusablePath, routeGlowPaint)

        routePaint.color = 0xFF00E676.toInt()
        routePaint.strokeWidth = 4f * uiScale
        routePaint.pathEffect = null
        canvas.drawPath(reusablePath, routePaint)

        val last = points.last()
        fillPaint.color = 0xFF00E676.toInt()
        canvas.drawCircle(curX, projectY(last.lat), 8f * uiScale, fillPaint)
    }

    private fun appendContinuousGeoRing(
        path: Path,
        pts: FloatArray,
        camLon: Double,
        centerMx: Double,
        pixelsPerWorldWidth: Double,
        viewportWidth: Float,
        closeRing: Boolean,
        projectY: (Double) -> Float
    ) {
        val ringsPx = unwrapContinuousGeoRing(
            pts = pts,
            camLon = camLon,
            centerMx = centerMx,
            pixelsPerWorldWidth = pixelsPerWorldWidth,
            viewportWidth = viewportWidth
        )
        for (pxArr in ringsPx) {
            val vertCount = pxArr.size
            for (v in 0 until vertCount) {
                val py = projectY(pts[v * 2 + 1].toDouble())
                val px = pxArr[v]
                if (v == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            if (closeRing) path.close()
        }
    }

    private fun drawSingleAnimatedRoute(
        canvas: Canvas,
        style: MapStyle,
        routeStyle: RouteStyle,
        from: AnimationScene,
        to: AnimationScene,
        progress: Float,
        timeMs: Long,
        beatEnergy: Float,
        pixelsPerWorldWidth: Double,
        centerMx: Double,
        width: Float,
        uiScale: Float = 1f,
        projectY: (Double) -> Float
    ) {
        if (progress <= 0.01f) return
        val rawX1 = projectWrappedX(from.lon, centerMx, pixelsPerWorldWidth, width)
        val rawY1 = projectY(from.lat)
        val targetDeltaX = shortestLonDeltaNorm(from.lon, to.lon) * pixelsPerWorldWidth
        val rawX2 = rawX1 + targetDeltaX.toFloat()
        val rawY2 = projectY(to.lat)

        val isMissile = to.vehicleType == VehicleType.MISSILE
        if (isMissile) {
            drawMissileSalvoRoutes(
                canvas = canvas,
                style = style,
                from = from,
                to = to,
                x1 = rawX1,
                y1 = rawY1,
                x2 = rawX2,
                y2 = rawY2,
                progress = progress,
                timeMs = timeMs,
                beatEnergy = beatEnergy,
                pixelsPerWorldWidth = pixelsPerWorldWidth,
                uiScale = uiScale,
                projectY = projectY
            )
            return
        }

        // Direction handling for non-missile routes (FORWARD, RETURN, ROUND_TRIP)
        val speedProgress = (progress * to.actionSpeed.multiplier).coerceIn(0f, 1f)
        val (x1, y1, x2, y2, dirProgress) = when (to.trailDirection) {
            TrailDirection.FORWARD -> QuintentRoute(rawX1, rawY1, rawX2, rawY2, speedProgress)
            TrailDirection.RETURN -> QuintentRoute(rawX2, rawY2, rawX1, rawY1, speedProgress)
            TrailDirection.ROUND_TRIP -> {
                if (speedProgress <= 0.5f) {
                    QuintentRoute(rawX1, rawY1, rawX2, rawY2, (speedProgress * 2f).coerceIn(0f, 1f))
                } else {
                    QuintentRoute(rawX2, rawY2, rawX1, rawY1, ((speedProgress - 0.5f) * 2f).coerceIn(0f, 1f))
                }
            }
        }

        val isGroundMarch = to.vehicleType == VehicleType.ARMY || to.vehicleType == VehicleType.PEOPLE
        val emergeMode = to.emergeOriginFromMap || isGroundMarch

        val iconScale = to.iconScale.coerceIn(0.5f, 2.5f)
        val scaledUi = uiScale * iconScale

        // Support multi-waypoint custom road / travel routes ("এদেশের এই রোডে এইভাবে যাবে")
        if (to.routeWaypoints.isNotEmpty()) {
            val effectivePathColor = to.borderColorHex ?: style.routeHex
            val baseNodes = buildList {
                add(from.lat to from.lon)
                to.routeWaypoints.forEach { add(it.lat to it.lon) }
                add(to.lat to to.lon)
            }
            val orderedNodes = when (to.trailDirection) {
                TrailDirection.FORWARD -> baseNodes
                TrailDirection.RETURN -> baseNodes.reversed()
                TrailDirection.ROUND_TRIP -> if (speedProgress <= 0.5f) baseNodes else baseNodes.reversed()
            }
            val dirProgress = if (to.trailDirection == TrailDirection.ROUND_TRIP) {
                if (speedProgress <= 0.5f) (speedProgress * 2f).coerceIn(0f, 1f)
                else ((speedProgress - 0.5f) * 2f).coerceIn(0f, 1f)
            } else speedProgress

            val emergeMode = to.emergeOriginFromMap || isGroundMarch
            val riseT = if (emergeMode) (dirProgress / 0.24f).coerceIn(0f, 1f) else 1f
            val rawAdvanceT = if (emergeMode) ((dirProgress - 0.18f) / 0.82f).coerceIn(0f, 1f) else dirProgress
            val safeCap = if (isGroundMarch) 0.78f else 1.0f
            val walkT = (rawAdvanceT * safeCap).coerceIn(0f, safeCap)

            // Convert nodes preserving shortest longitude wrap continuity
            val screenPts = ArrayList<Pair<Float, Float>>(orderedNodes.size)
            var prevLon = orderedNodes.first().second
            var curX = projectWrappedX(prevLon, centerMx, pixelsPerWorldWidth, width)
            screenPts.add(curX to projectY(orderedNodes.first().first))
            for (i in 1 until orderedNodes.size) {
                val nLat = orderedNodes[i].first
                val nLon = orderedNodes[i].second
                curX += (shortestLonDeltaNorm(prevLon, nLon) * pixelsPerWorldWidth).toFloat()
                prevLon = nLon
                screenPts.add(curX to projectY(nLat))
            }

            if (emergeMode && dirProgress < 0.36f) {
                drawMapEmergePortal(canvas, screenPts.first().first, screenPts.first().second, to.borderColorHex ?: style.accentHex, riseT, scaledUi)
            }

            val fullRoutePath = Path()
            fullRoutePath.moveTo(screenPts[0].first, screenPts[0].second)
            if (to.trailLineStyle == TrailLineStyle.SOLID || screenPts.size <= 2) {
                for (i in 1 until screenPts.size) {
                    fullRoutePath.lineTo(screenPts[i].first, screenPts[i].second)
                }
            } else {
                for (i in 1 until screenPts.size - 1) {
                    val midPx = (screenPts[i].first + screenPts[i + 1].first) * 0.5f
                    val midPy = (screenPts[i].second + screenPts[i + 1].second) * 0.5f
                    fullRoutePath.quadTo(screenPts[i].first, screenPts[i].second, midPx, midPy)
                }
                fullRoutePath.lineTo(screenPts.last().first, screenPts.last().second)
            }

            // Faint preview guide of full road ahead
            strokePaint.color = (effectivePathColor and 0x00FFFFFF) or 0x3A000000
            strokePaint.strokeWidth = 2.6f * uiScale
            strokePaint.pathEffect = DashPathEffect(floatArrayOf(6f * uiScale, 8f * uiScale), 0f)
            canvas.drawPath(fullRoutePath, strokePaint)
            strokePaint.pathEffect = null

            pathMeasure.setPath(fullRoutePath, false)
            val totalLen = pathMeasure.length
            partialPath.reset()
            if (walkT > 0.01f && totalLen > 0f) {
                pathMeasure.getSegment(0f, totalLen * walkT, partialPath, true)
                val isFlowArrow = to.trailLineStyle == TrailLineStyle.FLOW_ARROW
                val isGlow = to.trailLineStyle == TrailLineStyle.GLOWING || routeStyle == RouteStyle.GLOWING_TRAIL || isFlowArrow
                if (isFlowArrow) {
                    drawFlowArrowPath(canvas, partialPath, totalLen * walkT, effectivePathColor, timeMs, scaledUi)
                } else {
                    if (isGlow) {
                        routeGlowPaint.color = (effectivePathColor and 0x00FFFFFF) or 0x44000000
                        routeGlowPaint.strokeWidth = (20f + beatEnergy * 6f) * uiScale
                        canvas.drawPath(partialPath, routeGlowPaint)
                    }
                    routeGlowPaint.color = (effectivePathColor and 0x00FFFFFF) or ((110 + beatEnergy * 90).toInt() shl 24)
                    routeGlowPaint.strokeWidth = ((if (isGlow) 13f else 10f) + beatEnergy * 5f) * uiScale
                    canvas.drawPath(partialPath, routeGlowPaint)

                    routePaint.color = if (isGlow) 0xFFFFFFFF.toInt() else effectivePathColor
                    routePaint.strokeWidth = (if (isGroundMarch) 4f else if (isGlow) 3.4f else 4.8f) * uiScale
                    val useDashed = to.trailLineStyle == TrailLineStyle.DASHED ||
                        (to.trailLineStyle != TrailLineStyle.SOLID && (routeStyle == RouteStyle.DASHED_TELEMETRY || isGroundMarch))
                    routePaint.pathEffect = if (useDashed) {
                        DashPathEffect(floatArrayOf(12f * uiScale, 10f * uiScale), -(timeMs / (22f / to.actionSpeed.multiplier)) * uiScale)
                    } else null
                    canvas.drawPath(partialPath, routePaint)
                    if (isGlow) {
                        routePaint.color = effectivePathColor
                        routePaint.strokeWidth = 5.4f * uiScale
                        routePaint.pathEffect = null
                        canvas.drawPath(partialPath, routePaint)
                    }
                    routePaint.pathEffect = null
                }
            }

            // Waypoint junction markers along the road
            for (idx in 1 until screenPts.lastIndex) {
                val (wx, wy) = screenPts[idx]
                fillPaint.color = effectivePathColor
                canvas.drawCircle(wx, wy, 4.5f * uiScale, fillPaint)
                fillPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(wx, wy, 2.0f * uiScale, fillPaint)
            }

            val headPos = floatArrayOf(screenPts.first().first, screenPts.first().second)
            val tanVec = floatArrayOf(1f, 0f)
            if (totalLen > 0f) {
                pathMeasure.getPosTan((totalLen * walkT).coerceIn(0f, totalLen), headPos, tanVec)
            }
            val angleDeg = Math.toDegrees(atan2(tanVec[1].toDouble(), tanVec[0].toDouble())).toFloat()

            if (isGroundMarch || dirProgress < 0.99f) {
                val strideAdjustedTime = (timeMs * to.actionSpeed.multiplier).toLong()
                drawRouteVehicle(
                    canvas = canvas,
                    x = headPos[0],
                    y = headPos[1],
                    angleDeg = angleDeg,
                    vehicle = to.vehicleType,
                    style = style,
                    teamColorHex = to.borderColorHex ?: style.accentHex,
                    riseProgress = riseT,
                    isWalking = walkT > 0.01f && rawAdvanceT < 0.94f,
                    beatEnergy = beatEnergy,
                    timeMs = strideAdjustedTime,
                    uiScale = scaledUi
                )
            }
            return
        }

        val riseT = if (emergeMode) (dirProgress / 0.24f).coerceIn(0f, 1f) else 1f
        val rawAdvanceT = if (emergeMode) ((dirProgress - 0.18f) / 0.82f).coerceIn(0f, 1f) else dirProgress
        // Safe Zone Stop for marching squads: halt at 78% standoff BEFORE entering destination country!
        val safeCap = if (isGroundMarch) 0.78f else 1.0f
        val walkT = (rawAdvanceT * safeCap).coerceIn(0f, safeCap)

        // Expanding spawn portal ring on the origin country map while squad rises up
        if (emergeMode && dirProgress < 0.36f) {
            drawMapEmergePortal(canvas, x1, y1, to.borderColorHex ?: style.accentHex, riseT, scaledUi)
        }

        val midX = (x1 + x2) * 0.5f
        val midY = (y1 + y2) * 0.5f
        val distPx = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
        val isAerial = to.vehicleType == VehicleType.AIRPLANE || to.vehicleType == VehicleType.DRONE
        val baseCurveLift = when {
            isAerial -> (distPx * 0.25f).coerceIn(22f * uiScale, 200f * uiScale)
            isGroundMarch -> (distPx * 0.04f).coerceIn(4f * uiScale, 28f * uiScale)
            else -> (distPx * 0.08f).coerceIn(8f * uiScale, 55f * uiScale)
        }
        val curveLift = when (to.trailLineStyle) {
            TrailLineStyle.SOLID -> baseCurveLift * 0.25f
            TrailLineStyle.CURVED -> (baseCurveLift * 1.15f).coerceAtLeast(18f * uiScale)
            TrailLineStyle.FLOW_ARROW -> (baseCurveLift * 0.95f).coerceAtLeast(14f * uiScale)
            TrailLineStyle.DASHED, TrailLineStyle.GLOWING -> baseCurveLift
        }

        val ctrlX = midX
        val ctrlY = midY - curveLift

        // Draw subtle ground shadow line for aerial routes
        if (isAerial) {
            strokePaint.color = 0x44000000
            strokePaint.strokeWidth = 3f * uiScale
            canvas.drawLine(
                x1,
                y1,
                lerp(x1.toDouble(), x2.toDouble(), walkT.toDouble()).toFloat(),
                lerp(y1.toDouble(), y2.toDouble(), walkT.toDouble()).toFloat(),
                strokePaint
            )
        }

        val effectivePathColor = to.borderColorHex ?: style.routeHex
        reusablePath.reset()
        val steps = 40
        val activeSteps = (steps * walkT).toInt().coerceAtLeast(1)
        var headX = x1
        var headY = y1
        var prevHeadX = x1
        var prevHeadY = y1

        for (s in 0..activeSteps) {
            val t = s.toFloat() / steps
            val inv = 1f - t
            val px = inv * inv * x1 + 2f * inv * t * ctrlX + t * t * x2
            val py = inv * inv * y1 + 2f * inv * t * ctrlY + t * t * y2
            if (s == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
            prevHeadX = headX
            prevHeadY = headY
            headX = px
            headY = py
        }

        if (walkT > 0.01f) {
            if (to.trailLineStyle == TrailLineStyle.FLOW_ARROW) {
                pathMeasure.setPath(reusablePath, false)
                drawFlowArrowPath(canvas, reusablePath, pathMeasure.length, effectivePathColor, timeMs, scaledUi)
            } else {
                val isGlow = to.trailLineStyle == TrailLineStyle.GLOWING || routeStyle == RouteStyle.GLOWING_TRAIL
                if (isGlow) {
                    routeGlowPaint.color = (effectivePathColor and 0x00FFFFFF) or 0x44000000
                    routeGlowPaint.strokeWidth = (20f + beatEnergy * 6f) * uiScale
                    canvas.drawPath(reusablePath, routeGlowPaint)
                }
                routeGlowPaint.color = (effectivePathColor and 0x00FFFFFF) or ((110 + beatEnergy * 90).toInt() shl 24)
                routeGlowPaint.strokeWidth = ((if (isGlow) 13f else 10f) + beatEnergy * 5f) * uiScale
                canvas.drawPath(reusablePath, routeGlowPaint)

                routePaint.color = if (isGlow) 0xFFFFFFFF.toInt() else effectivePathColor
                routePaint.strokeWidth = (if (isGroundMarch) 4f else if (isGlow) 3.4f else 4.5f) * uiScale
                val useDashed = to.trailLineStyle == TrailLineStyle.DASHED ||
                    (to.trailLineStyle != TrailLineStyle.SOLID && (routeStyle == RouteStyle.DASHED_TELEMETRY || isGroundMarch))
                routePaint.pathEffect = if (useDashed) {
                    DashPathEffect(floatArrayOf(12f * uiScale, 10f * uiScale), -(timeMs / (22f / to.actionSpeed.multiplier)) * uiScale)
                } else null
                canvas.drawPath(reusablePath, routePaint)
                if (isGlow) {
                    routePaint.color = effectivePathColor
                    routePaint.strokeWidth = 5.4f * uiScale
                    routePaint.pathEffect = null
                    canvas.drawPath(reusablePath, routePaint)
                }
                routePaint.pathEffect = null
            }
        }

        // Draw Safe Zone Hold Barrier marker so squad stops cleanly outside target country!
        if (isGroundMarch && walkT >= 0.35f) {
            val invS = 1f - safeCap
            val stopX = invS * invS * x1 + 2f * invS * safeCap * ctrlX + safeCap * safeCap * x2
            val stopY = invS * invS * y1 + 2f * invS * safeCap * ctrlY + safeCap * safeCap * y2
            val stopAngle = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            drawSafeZoneHoldMarker(canvas, stopX, stopY, stopAngle, to.borderColorHex ?: style.accentHex, scaledUi)
        }

        val angleDeg = if (walkT <= 0.02f) {
            Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
        } else {
            Math.toDegrees(atan2((headY - prevHeadY).toDouble(), (headX - prevHeadX).toDouble())).toFloat()
        }

        if (isGroundMarch || dirProgress < 0.99f) {
            val strideAdjustedTime = (timeMs * to.actionSpeed.multiplier).toLong()
            drawRouteVehicle(
                canvas = canvas,
                x = if (walkT <= 0.01f) x1 else headX,
                y = if (walkT <= 0.01f) y1 else headY,
                angleDeg = angleDeg,
                vehicle = to.vehicleType,
                style = style,
                teamColorHex = to.borderColorHex ?: style.accentHex,
                riseProgress = riseT,
                isWalking = walkT > 0.01f && rawAdvanceT < 0.94f,
                beatEnergy = beatEnergy,
                timeMs = strideAdjustedTime,
                uiScale = scaledUi
            )
        }
    }

    private data class QuintentRoute(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val t: Float
    )

    private fun drawMissileSalvoRoutes(
        canvas: Canvas,
        style: MapStyle,
        from: AnimationScene,
        to: AnimationScene,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        progress: Float,
        timeMs: Long,
        beatEnergy: Float,
        pixelsPerWorldWidth: Double,
        uiScale: Float = 1f,
        projectY: (Double) -> Float
    ) {
        val count = to.missileCount.coerceIn(1, 30)
        val speedScaled = (progress * to.actionSpeed.multiplier).coerceIn(0f, 1f)
        val distPx = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
        val baseLift = (distPx * 0.42f).coerceIn(48f, 320f)
        val wpLat = to.waypointLat
        val wpLon = to.waypointLon

        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val perpX = -dy / len
        val perpY = dx / len
        val effectivePathColor = to.borderColorHex ?: 0xFFFF6D00.toInt()

        for (k in 0 until count) {
            val centerOffset = if (count == 1) 0f else (k - (count - 1) * 0.5f) / ((count - 1) * 0.5f)
            val startDelay = SoundEffectsEngine.computeMissileLaunchDelay(to, k, count)
            val flightWindow = (0.76f - startDelay * 0.35f).coerceIn(0.28f, 0.76f)
            val localProg = ((speedScaled - startDelay) / (1f - startDelay).coerceAtLeast(0.12f)).coerceIn(0f, 1f)
            if (localProg <= 0.01f) continue
            val flightT = (localProg / flightWindow).coerceIn(0f, 1f)

            val arcSpread = centerOffset * (distPx * 0.12f).coerceIn(18f, 95f)
            val targetSpreadX = if (count == 1) 0f else cos(k * 2.15f) * 22f * (0.4f + abs(centerOffset) * 0.6f)
            val targetSpreadY = if (count == 1) 0f else sin(k * 2.15f) * 14f * (0.4f + abs(centerOffset) * 0.6f)
            val endX = x2 + targetSpreadX
            val endY = y2 + targetSpreadY

            val (ctrlX, ctrlY) = if (wpLat != null && wpLon != null) {
                val wpX = x1 + (shortestLonDeltaNorm(from.lon, wpLon) * pixelsPerWorldWidth).toFloat()
                val wpY = projectY(wpLat) - baseLift
                ((2f * wpX - 0.5f * (x1 + endX)) + perpX * arcSpread) to
                    ((2f * wpY - 0.5f * (y1 + endY)) + perpY * arcSpread)
            } else {
                ((x1 + endX) * 0.5f + perpX * arcSpread) to
                    ((y1 + endY) * 0.5f - baseLift - abs(centerOffset) * 24f + perpY * arcSpread * 0.5f)
            }

            // Ground shadow for lead missile
            if (k == 0) {
                strokePaint.color = 0x3A000000
                strokePaint.strokeWidth = 3f
                canvas.drawLine(
                    x1,
                    y1,
                    lerp(x1.toDouble(), endX.toDouble(), flightT.toDouble()).toFloat(),
                    lerp(y1.toDouble(), endY.toDouble(), flightT.toDouble()).toFloat(),
                    strokePaint
                )
            }

            reusablePath.reset()
            val steps = if (count > 10) 24 else 36
            val activeSteps = (steps * flightT).toInt().coerceAtLeast(1)
            var headX = x1
            var headY = y1
            var prevHeadX = x1
            var prevHeadY = y1

            for (s in 0..activeSteps) {
                val t = s.toFloat() / steps
                val inv = 1f - t
                val px = inv * inv * x1 + 2f * inv * t * ctrlX + t * t * endX
                val py = inv * inv * y1 + 2f * inv * t * ctrlY + t * t * endY
                if (s == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                prevHeadX = headX
                prevHeadY = headY
                headX = px
                headY = py
            }

            if (flightT > 0.01f) {
                routeGlowPaint.color = (effectivePathColor and 0x00FFFFFF) or ((if (count > 8) 72 else 110 + (beatEnergy * 80).toInt()) shl 24)
                routeGlowPaint.strokeWidth = (if (count > 8) 8f else 12f) * uiScale
                canvas.drawPath(reusablePath, routeGlowPaint)

                routePaint.color = 0xFFFFD600.toInt()
                routePaint.strokeWidth = (if (count > 8) 2.5f else 4.0f) * uiScale
                routePaint.pathEffect = null
                canvas.drawPath(reusablePath, routePaint)

                // Exhaust smoke puffs along missile trajectory
                if (to.impactSmokeEnabled && localProg < 0.92f) {
                    for (sp in 1..3) {
                        val st = (flightT - sp * 0.07f).coerceAtLeast(0f)
                        val invS = 1f - st
                        val sx = invS * invS * x1 + 2f * invS * st * ctrlX + st * st * endX
                        val sy = invS * invS * y1 + 2f * invS * st * ctrlY + st * st * endY
                        fillPaint.color = 0x5594A3B8
                        canvas.drawCircle(sx, sy, (4f + sp * 2.5f) * uiScale, fillPaint)
                    }
                }
            }

            val angleDeg = if (flightT <= 0.02f) {
                Math.toDegrees(atan2((endY - y1).toDouble(), (endX - x1).toDouble())).toFloat()
            } else {
                Math.toDegrees(atan2((headY - prevHeadY).toDouble(), (headX - prevHeadX).toDouble())).toFloat()
            }

            if (flightT < 0.99f) {
                drawRouteVehicle(
                    canvas = canvas,
                    x = if (flightT <= 0.01f) x1 else headX,
                    y = if (flightT <= 0.01f) y1 else headY,
                    angleDeg = angleDeg,
                    vehicle = VehicleType.MISSILE,
                    style = style,
                    teamColorHex = effectivePathColor,
                    riseProgress = if (count > 10) 0.78f else 1f,
                    isWalking = true,
                    beatEnergy = beatEnergy,
                    timeMs = timeMs + k * 70L,
                    uiScale = uiScale * to.iconScale.coerceIn(0.5f, 2.5f)
                )
            }
            if (flightT >= 0.96f || (to.impactCraterFire && localProg >= flightWindow)) {
                val impactT = ((localProg - flightWindow * 0.95f) / (1f - flightWindow * 0.95f).coerceAtLeast(0.08f)).coerceIn(0f, 1f)
                // Draw full crater & flames for first 8 missiles cleanly without overdraw clutter
                if (k < 8 || k % 3 == 0) {
                    drawImpactCraterAndFire(
                        canvas = canvas,
                        x = endX,
                        y = endY,
                        impactT = impactT,
                        timeMs = timeMs + k * 90L,
                        smokeEnabled = to.impactSmokeEnabled || to.impactCraterFire,
                        uiScale = uiScale * to.iconScale.coerceIn(0.5f, 2.5f)
                    )
                }
            }
        }
    }

    private fun drawDualMarchingUnits(
        canvas: Canvas,
        style: MapStyle,
        units: List<MarchingUnitLayer>,
        sceneProgress: Float,
        timeMs: Long,
        beatEnergy: Float,
        pixelsPerWorldWidth: Double,
        centerMx: Double,
        width: Float,
        height: Float,
        uiScale: Float = 1f,
        recordMatrix: Matrix? = null,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        units.forEachIndexed { idx, u ->
            val stagger = (idx * 0.08f).coerceAtMost(0.24f)
            val localP = ((sceneProgress - stagger) / (1f - stagger)).coerceIn(0f, 1f)
            val riseT = if (u.emergeFromMap) (localP / 0.25f).coerceIn(0f, 1f) else 1f
            val rawWalkT = if (u.emergeFromMap) ((localP - 0.18f) / 0.82f).coerceIn(0f, 1f) else localP
            // Safe Zone Stop: each opposing force halts at 41% standoff so neither invades the other country!
            val safeCap = 0.41f
            val walkT = (rawWalkT * safeCap).coerceIn(0f, safeCap)

            val x1 = projectWrappedX(u.originLon, centerMx, pixelsPerWorldWidth, width)
            val y1 = projectY(u.originLat)
            val deltaX = shortestLonDeltaNorm(u.originLon, u.targetLon) * pixelsPerWorldWidth
            val x2 = x1 + deltaX.toFloat()
            val y2 = projectY(u.targetLat)

            // Draw origin force label badge & spawn ripple
            drawCountryForceBadge(
                canvas = canvas,
                x = x1,
                y = y1,
                unitIndex = idx,
                unit = u,
                style = style,
                width = width,
                height = height,
                uiScale = uiScale,
                recordMatrix = recordMatrix
            )
            if (u.emergeFromMap && localP < 0.40f) {
                drawMapEmergePortal(canvas, x1, y1, u.colorHex, riseT, uiScale)
            }

            // Slight curved ground path
            val distPx = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
            val ctrlX = (x1 + x2) * 0.5f
            val ctrlY = (y1 + y2) * 0.5f - (distPx * 0.05f).coerceIn(6f * uiScale, 36f * uiScale) + (if (idx % 2 == 1) 18f * uiScale else -10f * uiScale)

            // Draw faint full planned route line up to Safe Zone perimeter
            val invS = 1f - safeCap
            val safeEndX = invS * invS * x1 + 2f * invS * safeCap * ctrlX + safeCap * safeCap * x2
            val safeEndY = invS * invS * y1 + 2f * invS * safeCap * ctrlY + safeCap * safeCap * y2

            reusablePath.reset()
            reusablePath.moveTo(x1, y1)
            reusablePath.quadTo((x1 + safeEndX) * 0.5f, (y1 + safeEndY) * 0.5f - 8f * uiScale, safeEndX, safeEndY)
            strokePaint.color = (u.colorHex and 0x00FFFFFF) or 0x44000000
            strokePaint.strokeWidth = 2.4f * uiScale
            strokePaint.pathEffect = DashPathEffect(floatArrayOf(8f * uiScale, 10f * uiScale), 0f)
            canvas.drawPath(reusablePath, strokePaint)
            strokePaint.pathEffect = null

            val routeAngle = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            drawSafeZoneHoldMarker(canvas, safeEndX, safeEndY, routeAngle, u.colorHex, uiScale)

            // Draw active marched path up to walkT
            val steps = 32
            val activeSteps = (steps * walkT).toInt().coerceAtLeast(1)
            reusablePath.reset()
            var headX = x1
            var headY = y1
            var prevX = x1
            var prevY = y1
            for (s in 0..activeSteps) {
                val t = s.toFloat() / steps
                val inv = 1f - t
                val px = inv * inv * x1 + 2f * inv * t * ctrlX + t * t * x2
                val py = inv * inv * y1 + 2f * inv * t * ctrlY + t * t * y2
                if (s == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                prevX = headX
                prevY = headY
                headX = px
                headY = py
            }
            if (walkT > 0.01f) {
                routeGlowPaint.color = (u.colorHex and 0x00FFFFFF) or 0x66000000
                routeGlowPaint.strokeWidth = 9f * uiScale
                canvas.drawPath(reusablePath, routeGlowPaint)

                routePaint.color = u.colorHex
                routePaint.strokeWidth = 3.8f * uiScale
                routePaint.pathEffect = DashPathEffect(floatArrayOf(12f * uiScale, 8f * uiScale), -(timeMs / 24f) * uiScale)
                canvas.drawPath(reusablePath, routePaint)
                routePaint.pathEffect = null
            }

            val angleDeg = if (walkT <= 0.02f) {
                routeAngle
            } else {
                Math.toDegrees(atan2((headY - prevY).toDouble(), (headX - prevX).toDouble())).toFloat()
            }

            drawRouteVehicle(
                canvas = canvas,
                x = if (walkT <= 0.01f) x1 else headX,
                y = if (walkT <= 0.01f) y1 else headY,
                angleDeg = angleDeg,
                vehicle = u.vehicleType,
                style = style,
                teamColorHex = u.colorHex,
                riseProgress = riseT,
                isWalking = walkT > 0.01f && rawWalkT < 0.94f,
                beatEnergy = beatEnergy,
                timeMs = timeMs + idx * 170L,
                uiScale = uiScale
            )
        }
    }

    private fun drawSafeZoneHoldMarker(canvas: Canvas, x: Float, y: Float, angleDeg: Float, colorHex: Int, uiScale: Float = 1f) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        strokePaint.color = (colorHex and 0x00FFFFFF) or 0xAA000000.toInt()
        strokePaint.strokeWidth = 2.6f * uiScale
        canvas.drawLine(0f, -20f * uiScale, 0f, 20f * uiScale, strokePaint)
        strokePaint.color = 0xCCFFFFFF.toInt()
        strokePaint.strokeWidth = 1.4f * uiScale
        canvas.drawLine(0f, -15f * uiScale, 0f, 15f * uiScale, strokePaint)
        canvas.restore()
    }

    private fun drawMapEmergePortal(canvas: Canvas, x: Float, y: Float, colorHex: Int, riseT: Float, uiScale: Float = 1f) {
        val alpha = ((1f - riseT * 0.65f) * 210f).toInt().coerceIn(0, 220)
        val r = (10f + riseT * 26f) * uiScale
        strokePaint.color = (colorHex and 0x00FFFFFF) or (alpha shl 24)
        strokePaint.strokeWidth = 3f * uiScale
        canvas.drawOval(RectF(x - r, y - r * 0.55f, x + r, y + r * 0.55f), strokePaint)
        strokePaint.color = 0xAAFFFFFF.toInt()
        strokePaint.strokeWidth = 1.6f * uiScale
        canvas.drawOval(RectF(x - r * 0.6f, y - r * 0.33f, x + r * 0.6f, y + r * 0.33f), strokePaint)
    }

    private fun drawCountryForceBadge(
        canvas: Canvas,
        x: Float,
        y: Float,
        unitIndex: Int,
        unit: MarchingUnitLayer,
        style: MapStyle,
        width: Float,
        height: Float,
        uiScale: Float = 1f,
        recordMatrix: Matrix? = null
    ) {
        fillPaint.color = unit.colorHex
        canvas.drawCircle(x, y, 6f * uiScale, fillPaint)
        fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(x, y, 2.5f * uiScale, fillPaint)

        if (!unit.showBadge) return

        val bScale = uiScale * unit.badgeScale.coerceIn(0.6f, 2.0f)
        monoPaint.textSize = 16f * bScale
        val pad = 18f * bScale
        val tw = monoPaint.measureText(unit.originName) + pad
        val bx = x - tw * 0.5f + unit.badgeOffsetX * width
        val by = y + 14f * uiScale + unit.badgeOffsetY * height
        val rect = RectF(bx, by, bx + tw, by + 24f * bScale)

        if (abs(unit.badgeOffsetX) > 0.015f || abs(unit.badgeOffsetY) > 0.015f) {
            val attachX = x.coerceIn(rect.left, rect.right)
            val attachY = y.coerceIn(rect.top, rect.bottom)
            strokePaint.color = (unit.colorHex and 0x00FFFFFF) or 0xBB000000.toInt()
            strokePaint.strokeWidth = 1.6f * uiScale
            canvas.drawLine(x, y, attachX, attachY, strokePaint)
        }

        if (unit.showBadgeBoxBg) {
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(rect, 8f * bScale, 8f * bScale, fillPaint)
            strokePaint.color = unit.colorHex
            strokePaint.strokeWidth = 1.5f * uiScale
            canvas.drawRoundRect(rect, 8f * bScale, 8f * bScale, strokePaint)
        } else {
            monoPaint.setShadowLayer(4f * bScale, 0f, 1.5f * bScale, 0xE6000000.toInt())
        }
        monoPaint.color = if (unit.showBadgeBoxBg) 0xFFFFFFFF.toInt() else unit.colorHex
        canvas.drawText(unit.originName, bx + 9f * bScale, by + 17f * bScale, monoPaint)
        if (!unit.showBadgeBoxBg) monoPaint.clearShadowLayer()

        if (recordMatrix != null) {
            recordHitBox(DragOverlayTarget.MarchForceBadge(unitIndex, unit.originName), rect, recordMatrix)
        }
    }

    private fun drawRouteVehicle(
        canvas: Canvas,
        x: Float,
        y: Float,
        angleDeg: Float,
        vehicle: VehicleType,
        style: MapStyle,
        teamColorHex: Int = style.accentHex,
        riseProgress: Float = 1f,
        isWalking: Boolean = true,
        beatEnergy: Float,
        timeMs: Long,
        uiScale: Float = 1f
    ) {
        if (vehicle == VehicleType.NONE) {
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(x, y, (6.5f + beatEnergy * 3f) * uiScale, fillPaint)
            return
        }

        if (vehicle == VehicleType.ARMY || vehicle == VehicleType.PEOPLE) {
            drawVectorMarchingSquad(
                canvas = canvas,
                x = x,
                y = y,
                angleDeg = angleDeg,
                isArmy = vehicle == VehicleType.ARMY,
                teamColorHex = teamColorHex,
                riseProgress = riseProgress,
                isWalking = isWalking,
                beatEnergy = beatEnergy,
                timeMs = timeMs,
                uiScale = uiScale
            )
            return
        }

        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        val scale = (1.0f + beatEnergy * 0.16f) * riseProgress.coerceIn(0.2f, 1f) * uiScale
        canvas.scale(scale, scale)

        when (vehicle) {
            VehicleType.AIRPLANE -> {
                // Drop shadow
                fillPaint.color = 0x55000000
                canvas.drawCircle(-4f, 10f, 9f, fillPaint)
                // Sleek jet silhouette pointing +X
                reusablePath.reset()
                reusablePath.moveTo(16f, 0f)
                reusablePath.lineTo(4f, -3f)
                reusablePath.lineTo(-5f, -15f)
                reusablePath.lineTo(-8f, -15f)
                reusablePath.lineTo(-3f, -3f)
                reusablePath.lineTo(-12f, -2.5f)
                reusablePath.lineTo(-16f, -7f)
                reusablePath.lineTo(-18f, -7f)
                reusablePath.lineTo(-15f, 0f)
                reusablePath.lineTo(-18f, 7f)
                reusablePath.lineTo(-16f, 7f)
                reusablePath.lineTo(-12f, 2.5f)
                reusablePath.lineTo(-3f, 3f)
                reusablePath.lineTo(-8f, 15f)
                reusablePath.lineTo(-5f, 15f)
                reusablePath.lineTo(4f, 3f)
                reusablePath.close()
                fillPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawPath(reusablePath, fillPaint)
                strokePaint.color = style.accentHex
                strokePaint.strokeWidth = 1.4f
                canvas.drawPath(reusablePath, strokePaint)
            }
            VehicleType.CAR -> {
                fillPaint.color = style.accentHex
                canvas.drawRoundRect(RectF(-12f, -6.5f, 12f, 6.5f), 4f, 4f, fillPaint)
                fillPaint.color = 0xFF0F172A.toInt()
                canvas.drawRoundRect(RectF(-5f, -4.5f, 6f, 4.5f), 2f, 2f, fillPaint)
                fillPaint.color = 0xFFFFF59D.toInt()
                canvas.drawCircle(11f, -3.5f, 2f, fillPaint)
                canvas.drawCircle(11f, 3.5f, 2f, fillPaint)
            }
            VehicleType.SHIP -> {
                reusablePath.reset()
                reusablePath.moveTo(15f, 0f)
                reusablePath.lineTo(4f, -6.5f)
                reusablePath.lineTo(-13f, -5.5f)
                reusablePath.lineTo(-13f, 5.5f)
                reusablePath.lineTo(4f, 6.5f)
                reusablePath.close()
                fillPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawPath(reusablePath, fillPaint)
                fillPaint.color = style.routeHex
                canvas.drawRect(-7f, -3f, 3f, 3f, fillPaint)
            }
            VehicleType.TRAIN -> {
                fillPaint.color = style.routeHex
                canvas.drawRoundRect(RectF(-15f, -5f, 13f, 5f), 3f, 3f, fillPaint)
                fillPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawRect(5f, -3.5f, 10f, 3.5f, fillPaint)
                canvas.drawRect(-10f, -3f, 1f, 3f, fillPaint)
            }
            VehicleType.DRONE -> {
                strokePaint.color = 0xFFFFFFFF.toInt()
                strokePaint.strokeWidth = 2.4f
                canvas.drawLine(-9f, -9f, 9f, 9f, strokePaint)
                canvas.drawLine(-9f, 9f, 9f, -9f, strokePaint)
                val rotorSpin = ((timeMs % 200L) / 200f) * 3f
                strokePaint.color = style.accentHex
                strokePaint.strokeWidth = 1.6f
                listOf(-9f to -9f, 9f to -9f, -9f to 9f, 9f to 9f).forEach { (rx, ry) ->
                    canvas.drawCircle(rx, ry, 4.5f + rotorSpin * 0.4f, strokePaint)
                }
                fillPaint.color = style.routeHex
                canvas.drawCircle(0f, 0f, 4f, fillPaint)
            }
            VehicleType.MISSILE -> {
                val flicker = (sin(timeMs / 45.0).toFloat() * 0.25f + 1.0f)
                // Exhaust fire plume behind missile (-X)
                fillPaint.color = 0xCCFF6D00.toInt()
                reusablePath.reset()
                reusablePath.moveTo(-12f, -4.5f)
                reusablePath.lineTo(-28f * flicker, 0f)
                reusablePath.lineTo(-12f, 4.5f)
                reusablePath.close()
                canvas.drawPath(reusablePath, fillPaint)

                fillPaint.color = 0xFFFFEA00.toInt()
                reusablePath.reset()
                reusablePath.moveTo(-12f, -2.5f)
                reusablePath.lineTo(-21f * flicker, 0f)
                reusablePath.lineTo(-12f, 2.5f)
                reusablePath.close()
                canvas.drawPath(reusablePath, fillPaint)

                // Tail stabilizer fins
                fillPaint.color = 0xFFD32F2F.toInt()
                reusablePath.reset()
                reusablePath.moveTo(-6f, -3.5f)
                reusablePath.lineTo(-14f, -10f)
                reusablePath.lineTo(-12f, -3.5f)
                reusablePath.close()
                canvas.drawPath(reusablePath, fillPaint)

                reusablePath.reset()
                reusablePath.moveTo(-6f, 3.5f)
                reusablePath.lineTo(-14f, 10f)
                reusablePath.lineTo(-12f, 3.5f)
                reusablePath.close()
                canvas.drawPath(reusablePath, fillPaint)

                // Rocket body fuselage
                fillPaint.color = 0xFFF8FAFC.toInt()
                canvas.drawRoundRect(RectF(-12f, -4f, 8f, 4f), 2f, 2f, fillPaint)
                // Red warhead nose cone pointing +X
                fillPaint.color = 0xFFFF3B30.toInt()
                reusablePath.reset()
                reusablePath.moveTo(8f, -4f)
                reusablePath.lineTo(19f, 0f)
                reusablePath.lineTo(8f, 4f)
                reusablePath.close()
                canvas.drawPath(reusablePath, fillPaint)
            }
            VehicleType.TANK -> {
                // Shadow & twin armored caterpillar treads
                fillPaint.color = 0x66000000
                canvas.drawRoundRect(RectF(-15f, -10f, 15f, 12f), 3f, 3f, fillPaint)
                fillPaint.color = 0xFF1E293B.toInt()
                canvas.drawRoundRect(RectF(-15f, -11f, 13f, -6.5f), 2f, 2f, fillPaint)
                canvas.drawRoundRect(RectF(-15f, 6.5f, 13f, 11f), 2f, 2f, fillPaint)
                // Olive/team armored hull
                fillPaint.color = 0xFF4D7C0F.toInt()
                canvas.drawRoundRect(RectF(-13f, -7.5f, 11f, 7.5f), 3f, 3f, fillPaint)
                // Main gun barrel extending forward (+X)
                fillPaint.color = 0xFFCBD5E1.toInt()
                canvas.drawRect(3f, -1.6f, 22f, 1.6f, fillPaint)
                fillPaint.color = teamColorHex
                canvas.drawCircle(0f, 0f, 6f, fillPaint)
                fillPaint.color = 0xFF0F172A.toInt()
                canvas.drawCircle(-1f, 0f, 2.2f, fillPaint)
            }
            VehicleType.SUBMARINE -> {
                // Sonar ripple rings behind submarine
                val sonarR = 14f + ((timeMs % 900L) / 900f) * 14f
                strokePaint.color = (teamColorHex and 0x00FFFFFF) or 0x66000000
                strokePaint.strokeWidth = 1.3f
                canvas.drawCircle(0f, 0f, sonarR, strokePaint)
                // Streamlined stealth sub hull
                fillPaint.color = 0xFF0F172A.toInt()
                canvas.drawOval(RectF(-18f, -6f, 18f, 6f), fillPaint)
                strokePaint.color = teamColorHex
                strokePaint.strokeWidth = 1.6f
                canvas.drawOval(RectF(-18f, -6f, 18f, 6f), strokePaint)
                // Tail hydroplanes & conning tower sail
                fillPaint.color = 0xFF334155.toInt()
                canvas.drawRect(-16f, -9f, -12f, 9f, fillPaint)
                fillPaint.color = teamColorHex
                canvas.drawRoundRect(RectF(-3f, -3f, 7f, 3f), 2f, 2f, fillPaint)
            }
            VehicleType.SATELLITE -> {
                // Orbit scanning cone pulsing below
                val scanAlpha = (45 + (sin(timeMs / 180.0) * 25).toInt()).coerceIn(20, 80)
                fillPaint.color = (teamColorHex and 0x00FFFFFF) or (scanAlpha shl 24)
                reusablePath.reset()
                reusablePath.moveTo(0f, 0f)
                reusablePath.lineTo(14f, -16f)
                reusablePath.lineTo(14f, 16f)
                reusablePath.close()
                canvas.drawPath(reusablePath, fillPaint)
                // Twin blue solar array wings
                fillPaint.color = 0xFF1D4ED8.toInt()
                canvas.drawRect(-5f, -18f, 5f, -5f, fillPaint)
                canvas.drawRect(-5f, 5f, 5f, 18f, fillPaint)
                strokePaint.color = 0xFF93C5FD.toInt()
                strokePaint.strokeWidth = 1.1f
                canvas.drawRect(-5f, -18f, 5f, -5f, strokePaint)
                canvas.drawRect(-5f, 5f, 5f, 18f, strokePaint)
                // Gold foil satellite bus & dish
                fillPaint.color = 0xFFFACC15.toInt()
                canvas.drawRoundRect(RectF(-6f, -4.5f, 6f, 4.5f), 2f, 2f, fillPaint)
                fillPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(6f, 0f, 3f, fillPaint)
            }
            VehicleType.NONE, VehicleType.ARMY, VehicleType.PEOPLE -> {}
        }
        canvas.restore()
    }

    /**
     * Vox / Kings & Generals style bold animated corridor ribbon arrow with sliding chevron pulses
     * and crisp arrowhead along any route path.
     */
    private fun drawFlowArrowPath(
        canvas: Canvas,
        path: Path,
        drawnLength: Float,
        colorHex: Int,
        timeMs: Long,
        uiScale: Float
    ) {
        if (drawnLength < 8f) return
        // Outer glow + bold ribbon corridor
        routeGlowPaint.color = (colorHex and 0x00FFFFFF) or 0x44000000
        routeGlowPaint.strokeWidth = 22f * uiScale
        canvas.drawPath(path, routeGlowPaint)

        routePaint.color = (colorHex and 0x00FFFFFF) or 0xCC000000.toInt()
        routePaint.strokeWidth = 12f * uiScale
        routePaint.pathEffect = null
        canvas.drawPath(path, routePaint)

        // Bright center stripe
        routePaint.color = 0xFFFFFFFF.toInt()
        routePaint.strokeWidth = 3.2f * uiScale
        routePaint.pathEffect = DashPathEffect(floatArrayOf(18f * uiScale, 14f * uiScale), -(timeMs / 16f) * uiScale)
        canvas.drawPath(path, routePaint)
        routePaint.pathEffect = null

        // Bold arrowhead at the leading edge
        pathMeasure.setPath(path, false)
        val pos = FloatArray(2)
        val tan = FloatArray(2)
        if (pathMeasure.getPosTan(pathMeasure.length.coerceAtLeast(1f), pos, tan)) {
            val angleDeg = Math.toDegrees(atan2(tan[1].toDouble(), tan[0].toDouble())).toFloat()
            canvas.save()
            canvas.translate(pos[0], pos[1])
            canvas.rotate(angleDeg)
            val s = 15f * uiScale
            reusablePath.reset()
            reusablePath.moveTo(s * 1.1f, 0f)
            reusablePath.lineTo(-s * 0.7f, -s * 0.8f)
            reusablePath.lineTo(-s * 0.35f, 0f)
            reusablePath.lineTo(-s * 0.7f, s * 0.8f)
            reusablePath.close()
            fillPaint.color = colorHex
            canvas.drawPath(reusablePath, fillPaint)
            strokePaint.color = 0xFFFFFFFF.toInt()
            strokePaint.strokeWidth = 1.8f * uiScale
            canvas.drawPath(reusablePath, strokePaint)
            canvas.restore()
        }
    }

    /**
     * Draws an impact crater pit, blast cracks, shockwave flash, and animated burning flames & smoke
     * when a missile or rocket strikes terrain ("ভূখণ্ডে গর্ত হয়ে যাবে বা আগুন ধরে যাবে").
     */
    private fun drawImpactCraterAndFire(
        canvas: Canvas,
        x: Float,
        y: Float,
        impactT: Float,
        timeMs: Long,
        smokeEnabled: Boolean = true,
        uiScale: Float = 1f
    ) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(uiScale, uiScale)
        val grow = easeOutBack((impactT * 2.5f).coerceIn(0f, 1f))
        val craterR = 26f * grow

        // 1. Expanding golden-white detonation shockwave ring
        if (impactT < 0.55f) {
            val waveP = (impactT / 0.55f).coerceIn(0f, 1f)
            val waveR = 14f + waveP * 76f
            val alpha = ((1f - waveP) * 230f).toInt().coerceIn(0, 230)
            strokePaint.color = 0x00FF9100 or (alpha shl 24)
            strokePaint.strokeWidth = 5f * (1f - waveP * 0.6f)
            canvas.drawOval(RectF(-waveR, -waveR * 0.62f, waveR, waveR * 0.62f), strokePaint)
        }

        // 2. Scorched earth outer ring + jagged terrain crater pit
        fillPaint.color = 0xCC3E2723.toInt()
        canvas.drawOval(RectF(-craterR * 1.45f, -craterR * 0.9f, craterR * 1.45f, craterR * 0.9f), fillPaint)

        // Radial fracture cracks around crater
        strokePaint.color = 0xFF1A0F0A.toInt()
        strokePaint.strokeWidth = 2.4f
        for (k in 0 until 8) {
            val ang = k * (PI / 4.0) + 0.2
            val r1 = craterR * 0.7f
            val r2 = craterR * (1.4f + (k % 2) * 0.35f)
            canvas.drawLine(
                (cos(ang) * r1).toFloat(),
                (sin(ang) * r1 * 0.62).toFloat(),
                (cos(ang) * r2).toFloat(),
                (sin(ang) * r2 * 0.62).toFloat(),
                strokePaint
            )
        }

        // Deep burnt crater pit
        fillPaint.color = 0xFF140B08.toInt()
        canvas.drawOval(RectF(-craterR, -craterR * 0.6f, craterR, craterR * 0.6f), fillPaint)
        strokePaint.color = 0xFFFF6D00.toInt()
        strokePaint.strokeWidth = 2.2f
        canvas.drawOval(RectF(-craterR, -craterR * 0.6f, craterR, craterR * 0.6f), strokePaint)

        // 3. Animated drifting smoke puffs
        if (smokeEnabled) {
            for (s in 0 until 5) {
                val phase = ((timeMs / 900.0) + s * 0.2) % 1.0
                val sx = sin(phase * 6.0 + s).toFloat() * 14f
                val sy = -16f - phase.toFloat() * 50f
                val sAlpha = ((1.0 - phase) * 160.0).toInt().coerceIn(0, 160)
                fillPaint.color = 0x00475569 or (sAlpha shl 24)
                canvas.drawCircle(sx, sy, 9f + phase.toFloat() * 15f, fillPaint)
            }
        }

        // 4. Multi-layered flickering flames ("আগুন ধরে যাবে")
        val f1 = sin(timeMs / 85.0).toFloat() * 4f
        val f2 = cos(timeMs / 65.0).toFloat() * 3.5f

        // Outer crimson flame
        fillPaint.color = 0xE6FF3B30.toInt()
        reusablePath.reset()
        reusablePath.moveTo(-18f * grow, 0f)
        reusablePath.quadTo(-16f, -24f - f1, -4f, -40f * grow - f2)
        reusablePath.quadTo(6f, -52f * grow + f1, 12f, -28f * grow - f2)
        reusablePath.quadTo(22f, -18f, 18f * grow, 0f)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)

        // Middle bright orange flame
        fillPaint.color = 0xF2FF9100.toInt()
        reusablePath.reset()
        reusablePath.moveTo(-12f * grow, 0f)
        reusablePath.quadTo(-8f, -22f + f2, f1 * 0.5f, -34f * grow + f1)
        reusablePath.quadTo(12f, -18f, 12f * grow, 0f)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)

        // Inner hot yellow-white core
        fillPaint.color = 0xFFFFEA00.toInt()
        reusablePath.reset()
        reusablePath.moveTo(-6f * grow, 0f)
        reusablePath.quadTo(-3f, -14f - f1, 0f, -22f * grow + f2)
        reusablePath.quadTo(6f, -12f, 6f * grow, 0f)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)
        canvas.restore()
    }

    /**
     * Draws an animated vector squad of soldiers or people rising upright out of the map
     * and marching step-by-step ("টুক টুক পায়ে হাঁটা") in formation toward the target.
     */
    private fun drawVectorMarchingSquad(
        canvas: Canvas,
        x: Float,
        y: Float,
        angleDeg: Float,
        isArmy: Boolean,
        teamColorHex: Int,
        riseProgress: Float,
        isWalking: Boolean,
        beatEnergy: Float,
        timeMs: Long,
        uiScale: Float = 1f
    ) {
        val dirRad = Math.toRadians(angleDeg.toDouble())
        val facingSign = if (cos(dirRad) >= 0) 1f else -1f
        val riseEased = easeOutBack(riseProgress.coerceIn(0f, 1f))
        val popScale = (0.12f + riseEased * 0.92f) * (1f + beatEnergy * 0.1f) * uiScale

        // Squad halo ring on map ground
        fillPaint.color = (teamColorHex and 0x00FFFFFF) or 0x33000000
        canvas.drawOval(RectF(x - 26f * uiScale, y - 10f * uiScale, x + 26f * uiScale, y + 10f * uiScale), fillPaint)

        // 5-figure formation offsets (dx relative to squad center, dy depth offset)
        val formation = listOf(
            Triple(-16f * facingSign * uiScale, -6f * uiScale, 0.86f),
            Triple(-14f * facingSign * uiScale, 7f * uiScale, 0.92f),
            Triple(-2f * facingSign * uiScale, -8f * uiScale, 0.92f),
            Triple(0f, 6f * uiScale, 0.98f),
            Triple(12f * facingSign * uiScale, 0f, 1.08f) // Squad leader in front
        )

        formation.forEachIndexed { idx, (ox, oy, fScale) ->
            val fx = x + ox
            val fy = y + oy
            val strideSpeed = if (isWalking) (timeMs / 115.0) + idx * 1.35 else 0.0
            val bob = if (isWalking) -abs(sin(strideSpeed)).toFloat() * 3.8f else 0f
            val legSwing = if (isWalking) sin(strideSpeed).toFloat() * 5.8f else 0f
            val armSwing = -legSwing * 0.7f

            canvas.save()
            canvas.translate(fx, fy + bob)
            // Anchor rise from the feet upward out of the map
            canvas.scale(popScale * fScale * facingSign, popScale * fScale)

            // Ground shadow
            fillPaint.color = 0x55000000
            canvas.drawOval(RectF(-6f, -2f - bob * 0.4f, 6f, 2f - bob * 0.4f), fillPaint)

            // Back leg & Front leg (walking "টুক টুক" stride)
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = 2.8f
            strokePaint.color = 0xFF1E293B.toInt()
            canvas.drawLine(-1f, -9f, -1f - legSwing, 0f, strokePaint)
            strokePaint.color = if (isArmy) 0xFF334155.toInt() else 0xFF475569.toInt()
            canvas.drawLine(1f, -9f, 1f + legSwing, 0f, strokePaint)

            // Torso / Uniform
            val bodyColor = if (isArmy) teamColorHex else blendTeamColor(teamColorHex, idx)
            fillPaint.color = bodyColor
            canvas.drawRoundRect(RectF(-4.2f, -18f, 4.2f, -8.5f), 2.5f, 2.5f, fillPaint)
            strokePaint.color = 0xFFFFFFFF.toInt()
            strokePaint.strokeWidth = 1.0f
            canvas.drawRoundRect(RectF(-4.2f, -18f, 4.2f, -8.5f), 2.5f, 2.5f, strokePaint)

            // Arm & Equipment (Rifle/Flag for Army, swinging arm for People)
            strokePaint.color = 0xFFE2E8F0.toInt()
            strokePaint.strokeWidth = 2.0f
            if (isArmy) {
                canvas.drawLine(1f, -16f, 6f, -13f + armSwing * 0.25f, strokePaint)
                // Tactical rifle / standard silhouette
                strokePaint.color = 0xFFFFFFFF.toInt()
                strokePaint.strokeWidth = 1.8f
                canvas.drawLine(3f, -13f, 11f, -17f, strokePaint)
                if (idx == formation.lastIndex) {
                    // Leader carries a glowing team flag!
                    strokePaint.color = 0xFFFFFFFF.toInt()
                    strokePaint.strokeWidth = 1.6f
                    canvas.drawLine(4f, -14f, 4f, -31f, strokePaint)
                    fillPaint.color = teamColorHex
                    reusablePath.reset()
                    reusablePath.moveTo(4f, -31f)
                    reusablePath.lineTo(15f, -27.5f)
                    reusablePath.lineTo(4f, -24f)
                    reusablePath.close()
                    canvas.drawPath(reusablePath, fillPaint)
                }
            } else {
                canvas.drawLine(0f, -16f, armSwing * 0.7f, -10f, strokePaint)
            }

            // Head
            fillPaint.color = 0xFFFFE0B2.toInt()
            canvas.drawCircle(0.5f, -22f, 3.6f, fillPaint)

            // Military Helmet for Army
            if (isArmy) {
                fillPaint.color = teamColorHex
                canvas.drawArc(RectF(-3.8f, -26.4f, 4.8f, -19.5f), 180f, 180f, true, fillPaint)
                strokePaint.color = 0xFFFFFFFF.toInt()
                strokePaint.strokeWidth = 1f
                canvas.drawArc(RectF(-3.8f, -26.4f, 4.8f, -19.5f), 180f, 180f, true, strokePaint)
            }

            canvas.restore()
        }
    }

    private fun blendTeamColor(baseHex: Int, idx: Int): Int {
        return when (idx % 3) {
            0 -> baseHex
            1 -> 0xFF38BDF8.toInt()
            else -> 0xFFFBBF24.toInt()
        }
    }

    private fun easeOutBack(t: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val x = t - 1f
        return (1f + c3 * x * x * x + c1 * x * x).coerceAtLeast(0f)
    }

    private fun shortestLonDeltaNorm(lonA: Double, lonB: Double): Double {
        var d = (lonB - lonA) / 360.0
        while (d > 0.5) d -= 1.0
        while (d < -0.5) d += 1.0
        return d
    }

    private fun lerpShortestLon(lonA: Double, lonB: Double, t: Double): Double {
        var delta = lonB - lonA
        while (delta > 180.0) delta -= 360.0
        while (delta < -180.0) delta += 360.0
        var res = lonA + delta * t
        while (res > 180.0) res -= 360.0
        while (res < -180.0) res += 360.0
        return res
    }

    private fun projectWrappedX(
        lon: Double,
        centerMx: Double,
        pixelsPerWorldWidth: Double,
        width: Float
    ): Float {
        var dx = lonToMercatorX(lon) - centerMx
        if (dx > 0.5) dx -= 1.0
        if (dx < -0.5) dx += 1.0
        return width * 0.5f + (dx * pixelsPerWorldWidth).toFloat()
    }

    private fun drawScenePinAndLabel(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        scene: AnimationScene,
        appearProgress: Float,
        timeMs: Long,
        beatEnergy: Float,
        legDistanceKm: Double?,
        uiScale: Float = 1f,
        recordMatrix: Matrix? = null,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        val x = projectX(scene.lon)
        val y = projectY(scene.lat)
        val effectiveAccent = scene.borderColorHex ?: style.accentHex
        val pinUiScale = uiScale * scene.iconScale.coerceIn(0.5f, 2.5f)
        val pulseRadius = (18f + ((timeMs % 1200L) / 1200f) * 24f + beatEnergy * 10f) * pinUiScale

        if (scene.showLocationPin) {
            strokePaint.color = (effectiveAccent and 0x00FFFFFF) or ((190 * appearProgress).toInt() shl 24)
            strokePaint.strokeWidth = (if (scene.borderColorHex != null) 3.4f else 2.6f) * pinUiScale
            when (scene.markerStyle) {
                MarkerStyle.PULSE_PIN, MarkerStyle.RADAR_RING -> {
                    canvas.drawCircle(x, y, pulseRadius, strokePaint)
                    canvas.drawCircle(x, y, pulseRadius * 0.55f, strokePaint)
                }
                MarkerStyle.TARGET_RETICLE -> {
                    val r = (20f + beatEnergy * 6f) * pinUiScale
                    canvas.drawCircle(x, y, r, strokePaint)
                    canvas.drawLine(x - r - 8f * pinUiScale, y, x - r + 5f * pinUiScale, y, strokePaint)
                    canvas.drawLine(x + r - 5f * pinUiScale, y, x + r + 8f * pinUiScale, y, strokePaint)
                    canvas.drawLine(x, y - r - 8f * pinUiScale, x, y - r + 5f * pinUiScale, strokePaint)
                    canvas.drawLine(x, y + r - 5f * pinUiScale, x, y + r + 8f * pinUiScale, strokePaint)
                }
                MarkerStyle.BADGE_FLAG -> {
                    canvas.drawLine(x, y, x, y - 26f * pinUiScale, strokePaint)
                }
            }

            fillPaint.color = effectiveAccent
            canvas.drawCircle(x, y, 7.5f * appearProgress * pinUiScale, fillPaint)
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(x, y, 3.2f * appearProgress * pinUiScale, fillPaint)

            // Multi-pin cluster rendering when pinCount > 1 ("৩টা পিন", "৫টা পিন")
            val extraPins = scene.pinCount.coerceIn(1, 20)
            if (extraPins > 1) {
                monoPaint.textSize = 11f * pinUiScale
                for (pIdx in 1..extraPins) {
                    val angle = (pIdx - 1) * (2.0 * PI / extraPins) - PI / 2.0
                    val ringDist = (26f + ((pIdx - 1) / 8) * 18f) * pinUiScale
                    val px = x + (cos(angle) * ringDist).toFloat()
                    val py = y + (sin(angle) * ringDist * 0.72).toFloat()

                    strokePaint.color = 0xAAFFFFFF.toInt()
                    strokePaint.strokeWidth = 1.6f * pinUiScale
                    canvas.drawLine(px, py, px, py - 12f * appearProgress * pinUiScale, strokePaint)

                    fillPaint.color = effectiveAccent
                    canvas.drawCircle(px, py - 15f * appearProgress * pinUiScale, 9.5f * appearProgress * pinUiScale, fillPaint)
                    strokePaint.color = 0xFFFFFFFF.toInt()
                    strokePaint.strokeWidth = 1.4f * pinUiScale
                    canvas.drawCircle(px, py - 15f * appearProgress * pinUiScale, 9.5f * appearProgress * pinUiScale, strokePaint)

                    monoPaint.color = 0xFFFFFFFF.toInt()
                    val numStr = pIdx.toString()
                    val nw = monoPaint.measureText(numStr)
                    canvas.drawText(numStr, px - nw * 0.5f, py - 11.5f * appearProgress * pinUiScale, monoPaint)
                }
            }
        }

        if (!scene.showPlaceLabel) return

        val lblScale = uiScale * scene.labelScale.coerceIn(0.6f, 2.0f)
        val lblColor = scene.labelColorHex ?: effectiveAccent
        textPaint.textSize = 24f * lblScale
        monoPaint.textSize = 15f * lblScale
        val title = scene.placeName
        val sub = if (scene.showPlaceSubtitle) {
            val baseSub = scene.subtitle.ifBlank { "${"%.2f".format(scene.lat)}°, ${"%.2f".format(scene.lon)}°" }
            val distSuffix = if (scene.showCalloutDistance && legDistanceKm != null && legDistanceKm >= 1.0) {
                val vLabel = if (scene.vehicleType != VehicleType.NONE) " • ${scene.vehicleType.displayName}" else ""
                " • ${legDistanceKm.roundToInt()} km$vLabel"
            } else ""
            baseSub + distSuffix
        } else ""

        val titleW = textPaint.measureText(title)
        val subW = if (sub.isNotEmpty()) monoPaint.measureText(sub) else 0f
        val boxW = maxOf(titleW, subW) + 28f * lblScale
        val boxH = if (sub.isNotEmpty()) 54f * lblScale else 36f * lblScale
        val boxLeft = x + 16f * lblScale + scene.labelOffsetX * width
        val boxTop = y - (if (sub.isNotEmpty()) 62f else 44f) * lblScale + scene.labelOffsetY * height

        // Draw clean leader connector if user manually dragged/positioned the label away from pin
        if (scene.showLocationPin && (abs(scene.labelOffsetX) > 0.015f || abs(scene.labelOffsetY) > 0.015f)) {
            val attachX = (x).coerceIn(boxLeft, boxLeft + boxW)
            val attachY = (y).coerceIn(boxTop, boxTop + boxH)
            strokePaint.color = (lblColor and 0x00FFFFFF) or 0xCC000000.toInt()
            strokePaint.strokeWidth = 2.0f * uiScale
            canvas.drawLine(x, y, attachX, attachY, strokePaint)
        }

        if (scene.showLabelBoxBg) {
            fillPaint.color = style.labelBgHex
            fillPaint.alpha = (230 * appearProgress).toInt()
            val rect = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)
            canvas.drawRoundRect(rect, 12f * lblScale, 12f * lblScale, fillPaint)
            fillPaint.alpha = 255

            strokePaint.color = lblColor
            strokePaint.strokeWidth = (if (scene.borderColorHex != null || scene.labelColorHex != null) 2.4f else 1.8f) * uiScale
            canvas.drawRoundRect(rect, 12f * lblScale, 12f * lblScale, strokePaint)
        } else {
            textPaint.setShadowLayer(5f * lblScale, 0f, 1.5f * lblScale, 0xE6000000.toInt())
            monoPaint.setShadowLayer(4f * lblScale, 0f, 1f * lblScale, 0xE6000000.toInt())
        }

        textPaint.color = if (scene.showLabelBoxBg) style.labelTextHex else (scene.labelColorHex ?: style.labelTextHex)
        canvas.drawText(title, boxLeft + 14f * lblScale, boxTop + 26f * lblScale, textPaint)

        if (scene.borderColorHex != null && scene.highlightCountry == null && scene.showLabelBoxBg) {
            strokePaint.color = lblColor
            strokePaint.strokeWidth = 3.0f * uiScale
            canvas.drawLine(boxLeft + 14f * lblScale, boxTop + 30f * lblScale, boxLeft + 14f * lblScale + titleW * appearProgress, boxTop + 30f * lblScale, strokePaint)
        }

        if (sub.isNotEmpty()) {
            monoPaint.color = lblColor
            canvas.drawText(sub, boxLeft + 14f * lblScale, boxTop + 45f * lblScale, monoPaint)
        }
        if (!scene.showLabelBoxBg) {
            textPaint.clearShadowLayer()
            monoPaint.clearShadowLayer()
        }
        val labelBounds = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)
        if (recordMatrix != null) {
            recordHitBox(DragOverlayTarget.Fixed.PLACE_LABEL, labelBounds, recordMatrix)
        }
    }

    private fun drawExtraCountryLabels(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        scene: AnimationScene,
        primaryPinShown: Boolean,
        appearProgress: Float,
        uiScale: Float = 1f,
        recordMatrix: Matrix? = null,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        scene.extraHighlightCountries.forEachIndexed { idx, layer ->
            if (!layer.showLabel) return@forEachIndexed
            if (primaryPinShown && scene.showPlaceLabel &&
                layer.countryName.equals(scene.placeName, ignoreCase = true) &&
                layer.offsetX == 0f && layer.offsetY == 0f && layer.labelOverride == null
            ) {
                return@forEachIndexed
            }
            val center = WorldAtlasData.findCountryCenter(layer.countryName) ?: return@forEachIndexed
            val cx = projectX(center.first)
            val cy = projectY(center.second)

            val lblScale = uiScale * layer.labelScale.coerceIn(0.55f, 2.2f)
            val displayText = layer.labelOverride?.takeIf { it.isNotBlank() } ?: layer.countryName
            textPaint.textSize = 18f * lblScale
            val tw = textPaint.measureText(displayText)
            val padX = 12f * lblScale
            val boxW = tw + padX * 2f
            val boxH = 30f * lblScale
            val boxLeft = cx - boxW * 0.5f + layer.offsetX * width
            val boxTop = cy - boxH * 0.5f + layer.offsetY * height
            val boxRect = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)

            fillPaint.color = layer.colorHex
            fillPaint.alpha = (230 * appearProgress).toInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, 4.5f * lblScale, fillPaint)
            fillPaint.alpha = 255
            if (abs(layer.offsetX) > 0.015f || abs(layer.offsetY) > 0.015f) {
                val attachX = cx.coerceIn(boxRect.left, boxRect.right)
                val attachY = cy.coerceIn(boxRect.top, boxRect.bottom)
                strokePaint.color = (layer.colorHex and 0x00FFFFFF) or 0xCC000000.toInt()
                strokePaint.strokeWidth = 1.8f * uiScale
                canvas.drawLine(cx, cy, attachX, attachY, strokePaint)
            }

            if (layer.showLabelBoxBg) {
                fillPaint.color = style.labelBgHex
                fillPaint.alpha = (224 * appearProgress).toInt().coerceIn(0, 255)
                canvas.drawRoundRect(boxRect, 9f * lblScale, 9f * lblScale, fillPaint)
                fillPaint.alpha = 255

                strokePaint.color = layer.colorHex
                strokePaint.strokeWidth = 1.8f * uiScale
                canvas.drawRoundRect(boxRect, 9f * lblScale, 9f * lblScale, strokePaint)
            } else {
                textPaint.setShadowLayer(5f * lblScale, 0f, 1.5f * lblScale, 0xE6000000.toInt())
            }

            textPaint.color = if (layer.showLabelBoxBg) 0xFFFFFFFF.toInt() else layer.colorHex
            textPaint.alpha = (255 * appearProgress).toInt().coerceIn(0, 255)
            canvas.drawText(displayText, boxLeft + padX, boxTop + 21f * lblScale, textPaint)
            textPaint.alpha = 255
            if (!layer.showLabelBoxBg) textPaint.clearShadowLayer()

            if (recordMatrix != null) {
                recordHitBox(DragOverlayTarget.CountryLayer(idx, layer.countryName), boxRect, recordMatrix)
            }
        }
    }

    private fun drawPhotoPinsOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        scene: AnimationScene,
        anchors: List<FloatArray>,
        progress: Float,
        timeMs: Long,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val count = scene.photoPins.size
        val baseRadius = (minOf(width, height) * 0.068f).coerceIn(22f * uiScale, 86f * uiScale)
        val effectiveProgress = if (!recordBounds) progress else maxOf(progress, 0.99f)

        scene.photoPins.forEachIndexed { idx, pin ->
            val anchor = anchors.getOrNull(idx) ?: return@forEachIndexed
            val anchorX = anchor[0]
            val anchorY = anchor[1]

            // Skip completely off-screen anchors when bubble offset wouldn't bring them in view
            val bubbleCx = anchorX + pin.offsetX * width
            val rawBubbleCy = anchorY + pin.offsetY * height
            val margin = baseRadius * 3.5f
            if (bubbleCx < -margin || bubbleCx > width + margin ||
                rawBubbleCy < -margin || rawBubbleCy > height + margin
            ) {
                return@forEachIndexed
            }

            // In studio editor preview (when scrubbing or paused at t=0), keep pins visible
            // when progress is 0 so users immediately see where their newly picked photos sit!
            val animProgress = if (recordBounds && progress <= 0.01f) 1.0f else effectiveProgress
            val startFrac = computePhotoPinStartFraction(
                index = idx,
                totalCount = count,
                popOrder = scene.photoPinPopOrder,
                customAppearFraction = pin.customAppearFraction
            )
            val popScale = computePhotoPinPopScale(
                sceneProgress = animProgress,
                startFraction = startFrac,
                popWindow = 0.16f
            )
            if (popScale <= 0.02f) return@forEachIndexed

            val alphaInt = ((popScale.coerceIn(0f, 1f)) * 255f).toInt().coerceIn(0, 255)
            val radius = (baseRadius * pin.sizeScale.coerceIn(0.55f, 2.0f) * popScale).coerceAtLeast(4f)
            val idleBob = sin(timeMs / 560.0 + idx * 1.45).toFloat() * 2.8f * uiScale * popScale.coerceIn(0f, 1f)
            val bubbleCy = rawBubbleCy + idleBob

            val ringColor = pin.borderColorHex
            val rgbOnly = ringColor and 0x00FFFFFF

            // 1. Anchor Pulse Ring & Pin Dot on exact map location
            if (pin.showLeaderLine) {
                val pulseWave = ((timeMs + idx * 320L) % 1400L) / 1400f
                val pulseR = (5f + pulseWave * 14f) * uiScale
                strokePaint.color = rgbOnly or (((1f - pulseWave) * 185f * (alphaInt / 255f)).toInt() shl 24)
                strokePaint.strokeWidth = 2.0f * uiScale
                canvas.drawCircle(anchorX, anchorY, pulseR, strokePaint)

                // Connecting leader line from map anchor up to bubble rim
                val dx = bubbleCx - anchorX
                val dy = bubbleCy - anchorY
                val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                if (dist > radius * 0.9f) {
                    val edgeX = bubbleCx - (dx / dist) * (radius + 2f * uiScale)
                    val edgeY = bubbleCy - (dy / dist) * (radius + 2f * uiScale)

                    strokePaint.color = 0x99000000.toInt()
                    strokePaint.strokeWidth = 4.2f * uiScale
                    canvas.drawLine(anchorX, anchorY, edgeX, edgeY, strokePaint)

                    strokePaint.color = rgbOnly or ((alphaInt * 0.90f).toInt() shl 24)
                    strokePaint.strokeWidth = 2.1f * uiScale
                    canvas.drawLine(anchorX, anchorY, edgeX, edgeY, strokePaint)
                }

                // Glowing anchor dot
                fillPaint.color = 0xFFFFFFFF.toInt()
                fillPaint.alpha = alphaInt
                canvas.drawCircle(anchorX, anchorY, 4.6f * uiScale, fillPaint)
                fillPaint.color = ringColor
                fillPaint.alpha = alphaInt
                canvas.drawCircle(anchorX, anchorY, 3.0f * uiScale, fillPaint)
                fillPaint.alpha = 255
            }

            // 2. Soft dark ground drop shadow behind circle bubble
            fillPaint.color = 0xFF000000.toInt()
            fillPaint.alpha = (alphaInt * 0.52f).toInt()
            canvas.drawCircle(bubbleCx, bubbleCy + 4f * uiScale, radius + 3.5f * uiScale, fillPaint)
            fillPaint.alpha = 255

            // 3. Outer atmospheric halo ring
            strokePaint.color = rgbOnly or ((alphaInt * 0.34f).toInt() shl 24)
            strokePaint.strokeWidth = 7.5f * uiScale
            canvas.drawCircle(bubbleCx, bubbleCy, radius + 2.5f * uiScale, strokePaint)

            // 4. Circular Photo Fill (Center-cropped crisp BitmapShader)
            val cached = getCachedPhotoPin(pin.imagePath)
            if (cached != null) {
                val bw = cached.bitmap.width.toFloat().coerceAtLeast(1f)
                val bh = cached.bitmap.height.toFloat().coerceAtLeast(1f)
                val scale = (radius * 2f) / minOf(bw, bh)
                val tx = bubbleCx - (bw * scale) * 0.5f
                val ty = bubbleCy - (bh * scale) * 0.5f
                photoShaderMatrix.reset()
                photoShaderMatrix.setScale(scale, scale)
                photoShaderMatrix.postTranslate(tx, ty)
                cached.shader.setLocalMatrix(photoShaderMatrix)
                photoPaint.shader = cached.shader
                photoPaint.alpha = alphaInt
                canvas.drawCircle(bubbleCx, bubbleCy, radius, photoPaint)
                photoPaint.shader = null
                photoPaint.alpha = 255
            } else {
                // Clean fallback circle if image file is unavailable
                fillPaint.color = 0xFF1E293B.toInt()
                fillPaint.alpha = alphaInt
                canvas.drawCircle(bubbleCx, bubbleCy, radius, fillPaint)
                fillPaint.alpha = 255
                textPaint.textSize = (radius * 0.65f).coerceAtLeast(10f)
                textPaint.color = 0xFFFFFFFF.toInt()
                textPaint.alpha = alphaInt
                val num = "${idx + 1}"
                val nw = textPaint.measureText(num)
                canvas.drawText(num, bubbleCx - nw * 0.5f, bubbleCy + textPaint.textSize * 0.35f, textPaint)
                textPaint.alpha = 255
            }

            // 5. Crisp white inner hairline + colored outer rim
            strokePaint.color = 0xFFFFFFFF.toInt()
            strokePaint.alpha = alphaInt
            strokePaint.strokeWidth = 2.0f * uiScale
            canvas.drawCircle(bubbleCx, bubbleCy, radius - 0.8f * uiScale, strokePaint)

            strokePaint.color = ringColor
            strokePaint.alpha = alphaInt
            strokePaint.strokeWidth = 3.2f * uiScale
            canvas.drawCircle(bubbleCx, bubbleCy, radius + 1.2f * uiScale, strokePaint)
            strokePaint.alpha = 255

            // 6. Optional Bengali / English Caption Pill below the circle
            var hitBottom = bubbleCy + radius + 4f * uiScale
            var hitLeft = bubbleCx - radius - 4f * uiScale
            var hitRight = bubbleCx + radius + 4f * uiScale
            val caption = pin.caption.trim()
            if (caption.isNotEmpty()) {
                val capScale = uiScale * pin.sizeScale.coerceIn(0.65f, 1.55f) * popScale.coerceIn(0.3f, 1.15f)
                textPaint.textSize = 13.5f * capScale
                val tw = textPaint.measureText(caption)
                val padX = 9f * capScale
                val pillW = tw + padX * 2f
                val pillH = 22f * capScale
                val pillLeft = bubbleCx - pillW * 0.5f
                val pillTop = bubbleCy + radius + 6f * uiScale
                val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)

                fillPaint.color = style.labelBgHex
                fillPaint.alpha = (alphaInt * 0.90f).toInt()
                canvas.drawRoundRect(pillRect, 8f * capScale, 8f * capScale, fillPaint)
                fillPaint.alpha = 255

                strokePaint.color = rgbOnly or ((alphaInt * 0.85f).toInt() shl 24)
                strokePaint.strokeWidth = 1.5f * uiScale
                canvas.drawRoundRect(pillRect, 8f * capScale, 8f * capScale, strokePaint)

                textPaint.color = 0xFFFFFFFF.toInt()
                textPaint.alpha = alphaInt
                canvas.drawText(caption, pillLeft + padX, pillTop + 15.5f * capScale, textPaint)
                textPaint.alpha = 255

                hitLeft = minOf(hitLeft, pillLeft)
                hitRight = maxOf(hitRight, pillLeft + pillW)
                hitBottom = maxOf(hitBottom, pillTop + pillH)
            }

            if (recordBounds) {
                val hitRect = RectF(hitLeft, bubbleCy - radius - 4f * uiScale, hitRight, hitBottom)
                recordHitBox(DragOverlayTarget.PhotoPin(idx, caption.ifBlank { "Photo ${idx + 1}" }), hitRect)
            }
        }
    }

    private fun drawTitleCardOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        scene: AnimationScene,
        localTimeMs: Long,
        uiScale: Float = 1f
    ) {
        val fade = easeInOutCubic((localTimeMs / 420f).coerceIn(0f, 1f))
        fillPaint.color = 0xD9060A13.toInt()
        canvas.drawRect(0f, 0f, width, height, fillPaint)

        // Subtle glowing horizontal documentary bar above title
        val accentW = (width * 0.14f) * fade
        fillPaint.color = style.accentHex
        canvas.drawRoundRect(
            RectF(width * 0.5f - accentW * 0.5f, height * 0.36f, width * 0.5f + accentW * 0.5f, height * 0.36f + 5f * uiScale),
            3f * uiScale, 3f * uiScale, fillPaint
        )

        val headline = scene.hookTitleText?.takeIf { it.isNotBlank() } ?: scene.placeName
        textPaint.textSize = (width * if (height > width) 0.055f else 0.042f).coerceIn(24f * uiScale, 54f * uiScale)
        textPaint.color = style.labelTextHex
        textPaint.alpha = (255 * fade).toInt()
        val lines = wrapTextLines(headline, textPaint, width * 0.82f, maxLines = 3)
        val lineH = textPaint.textSize * 1.28f
        val startY = height * 0.47f - ((lines.size - 1) * lineH * 0.5f)
        lines.forEachIndexed { idx, line ->
            val lw = textPaint.measureText(line)
            canvas.drawText(line, (width - lw) * 0.5f, startY + idx * lineH, textPaint)
        }
        textPaint.alpha = 255

        val subText = scene.lowerThirdText?.takeIf { it.isNotBlank() } ?: scene.subtitle
        if (subText.isNotBlank()) {
            monoPaint.textSize = (width * if (height > width) 0.028f else 0.019f).coerceIn(14f * uiScale, 24f * uiScale)
            monoPaint.color = style.accentHex
            monoPaint.alpha = (255 * fade).toInt()
            val sw = monoPaint.measureText(subText)
            canvas.drawText(subText, (width - sw) * 0.5f, startY + lines.size * lineH + 16f * uiScale, monoPaint)
            monoPaint.alpha = 255
        }
    }

    private fun drawMapCalloutOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        callout: MapCalloutOverlay,
        anchorX: Float,
        anchorY: Float,
        progress: Float,
        timeMs: Long,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val reveal = easeInOutCubic((progress / 0.22f).coerceIn(0f, 1f))
        if (reveal <= 0.02f) return

        val ax = anchorX.coerceIn(28f * uiScale, width - 28f * uiScale)
        val ay = anchorY.coerceIn(72f * uiScale, height - 88f * uiScale)
        val badgeColor = if (callout.isAlert) 0xFFFF3B30.toInt() else callout.colorHex

        // Pulsing target anchor beacon
        val pulse = ((timeMs % 1100L) / 1100f)
        strokePaint.color = (badgeColor and 0x00FFFFFF) or (((1f - pulse) * 200f * reveal).toInt() shl 24)
        strokePaint.strokeWidth = 2.6f * uiScale
        canvas.drawCircle(ax, ay, (10f + pulse * 18f) * uiScale, strokePaint)
        fillPaint.color = badgeColor
        fillPaint.alpha = (255 * reveal).toInt()
        canvas.drawCircle(ax, ay, 6.5f * uiScale, fillPaint)
        fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(ax, ay, 2.8f * uiScale, fillPaint)
        fillPaint.alpha = 255

        val cScale = uiScale * callout.textScale.coerceIn(0.6f, 2.0f)
        textPaint.textSize = ((width * if (height > width) 0.028f else 0.019f).coerceIn(15f * uiScale, 24f * uiScale)) * callout.textScale.coerceIn(0.6f, 2.0f)
        val lines = wrapTextLines(callout.text, textPaint, (width * 0.48f).coerceIn(190f * uiScale, 520f * uiScale), maxLines = 2)
        val textW = lines.maxOf { textPaint.measureText(it) }
        val alertIconSpace = (if (callout.isAlert) 34f else 12f) * cScale
        val boxW = (textW + alertIconSpace + 28f * cScale).coerceAtMost(width - 24f * uiScale)
        val boxH = (lines.size * (textPaint.textSize * 1.24f) + 22f * cScale).coerceAtLeast(46f * cScale)

        val placeOnLeft = ax > width * 0.56f
        val placeBelow = ay < height * 0.34f
        val desiredLeft = (if (placeOnLeft) ax - boxW - 44f * uiScale else ax + 44f * uiScale) + callout.offsetX * width
        val desiredTop = (if (placeBelow) ay + 36f * uiScale else ay - boxH - 42f * uiScale) + callout.offsetY * height
        val boxLeft = desiredLeft.coerceIn(12f * uiScale, (width - boxW - 12f * uiScale).coerceAtLeast(12f * uiScale))
        val boxTop = desiredTop.coerceIn(16f * uiScale, (height - boxH - 24f * uiScale).coerceAtLeast(16f * uiScale))
        val boxRect = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)

        // Leader line with animated draw progress + arrowhead into anchor point
        val startX = if (boxRect.centerX() > ax) boxRect.left else boxRect.right
        val startY = if (boxRect.centerY() > ay) boxRect.top + 8f * uiScale else boxRect.bottom - 8f * uiScale
        val midX = (startX + ax) * 0.5f
        val midY = startY
        val leaderPath = Path().apply {
            moveTo(startX, startY)
            quadTo(midX, midY, ax, ay)
        }
        pathMeasure.setPath(leaderPath, false)
        partialPath.reset()
        pathMeasure.getSegment(0f, pathMeasure.length * reveal, partialPath, true)

        strokePaint.color = (badgeColor and 0x00FFFFFF) or 0x66000000
        strokePaint.strokeWidth = 6.5f * uiScale
        canvas.drawPath(partialPath, strokePaint)
        strokePaint.color = badgeColor
        strokePaint.strokeWidth = 2.8f * uiScale
        canvas.drawPath(partialPath, strokePaint)

        // Arrowhead pointing cleanly to anchor
        if (reveal > 0.7f) {
            val ang = atan2((ay - midY).toDouble(), (ax - midX).toDouble())
            val headLen = 12f * uiScale
            val a1 = ang + Math.toRadians(152.0)
            val a2 = ang - Math.toRadians(152.0)
            val arrowPath = Path().apply {
                moveTo(ax, ay)
                lineTo((ax + cos(a1) * headLen).toFloat(), (ay + sin(a1) * headLen).toFloat())
                lineTo((ax + cos(a2) * headLen).toFloat(), (ay + sin(a2) * headLen).toFloat())
                close()
            }
            fillPaint.color = badgeColor
            canvas.drawPath(arrowPath, fillPaint)
        }

        // Card container
        val cardBg = if (callout.isAlert) 0xEC24090B.toInt() else style.labelBgHex
        fillPaint.color = cardBg
        fillPaint.alpha = (238 * reveal).toInt()
        canvas.drawRoundRect(boxRect, 12f * uiScale, 12f * uiScale, fillPaint)
        fillPaint.alpha = 255

        val borderAlpha = if (callout.isAlert) (175 + (sin(timeMs / 160.0) * 65).toInt()).coerceIn(110, 255) else (235 * reveal).toInt()
        strokePaint.color = (badgeColor and 0x00FFFFFF) or (borderAlpha shl 24)
        strokePaint.strokeWidth = (if (callout.isAlert) 2.6f else 2.0f) * uiScale
        canvas.drawRoundRect(boxRect, 12f * uiScale, 12f * uiScale, strokePaint)

        var textStartX = boxLeft + 14f * uiScale
        if (callout.isAlert) {
            // Warning triangle badge
            val tx = boxLeft + 21f * uiScale
            val ty = boxRect.centerY()
            val tri = Path().apply {
                moveTo(tx, ty - 10f * uiScale)
                lineTo(tx - 10f * uiScale, ty + 8f * uiScale)
                lineTo(tx + 10f * uiScale, ty + 8f * uiScale)
                close()
            }
            fillPaint.color = 0xFFFF3B30.toInt()
            canvas.drawPath(tri, fillPaint)
            textPaint.textSize = 13f * uiScale
            textPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawText("!", tx - 2.2f * uiScale, ty + 6f * uiScale, textPaint)
            textStartX = boxLeft + 38f * uiScale
        }

        textPaint.textSize = (width * if (height > width) 0.028f else 0.019f).coerceIn(15f * uiScale, 24f * uiScale)
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.alpha = (255 * reveal).toInt()
        val lineH = textPaint.textSize * 1.24f
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, textStartX, boxTop + 14f * uiScale + textPaint.textSize + idx * lineH, textPaint)
        }
        textPaint.alpha = 255
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.CALLOUT, boxRect)
        }
    }

    private fun drawYearTickerOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        startYear: Int,
        endYear: Int?,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        progress: Float,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val fade = easeInOutCubic((progress / 0.14f).coerceIn(0f, 1f))
        if (fade <= 0.02f) return

        val currentYear = if (endYear != null) {
            val animT = easeInOutCubic(((progress - 0.08f) / 0.80f).coerceIn(0f, 1f))
            (startYear + (endYear - startYear) * animT).roundToInt()
        } else {
            startYear
        }
        val isLocked = endYear == null
        val subTag = if (isLocked) "ERA LOCKED" else "$startYear → $endYear"
        val yearStr = currentYear.toString()

        textPaint.textSize = (width * 0.030f).coerceIn(22f * uiScale, 36f * uiScale)
        monoPaint.textSize = 11.5f * uiScale
        val yw = textPaint.measureText(yearStr)
        val sw = monoPaint.measureText(subTag)
        val boxW = maxOf(yw, sw) + 34f * uiScale
        val boxH = 54f * uiScale
        val padX = (16f * uiScale + offsetX * width).coerceIn(8f * uiScale, (width - boxW - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val padY = (16f * uiScale + offsetY * height).coerceIn(8f * uiScale, (height - boxH - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val rect = RectF(padX, padY, padX + boxW, padY + boxH)

        fillPaint.color = style.labelBgHex
        fillPaint.alpha = (232 * fade).toInt()
        canvas.drawRoundRect(rect, 12f * uiScale, 12f * uiScale, fillPaint)
        fillPaint.alpha = 255

        strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((210 * fade).toInt() shl 24)
        strokePaint.strokeWidth = 2.0f * uiScale
        canvas.drawRoundRect(rect, 12f * uiScale, 12f * uiScale, strokePaint)

        // Vertical glowing indicator bar
        fillPaint.color = if (isLocked) 0xFFFFB300.toInt() else style.accentHex
        fillPaint.alpha = (255 * fade).toInt()
        canvas.drawRoundRect(RectF(padX + 6f * uiScale, padY + 8f * uiScale, padX + 11f * uiScale, padY + 46f * uiScale), 3f * uiScale, 3f * uiScale, fillPaint)

        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.alpha = (255 * fade).toInt()
        canvas.drawText(yearStr, padX + 18f * uiScale, padY + 32f * uiScale, textPaint)
        textPaint.alpha = 255

        monoPaint.color = if (isLocked) 0xFFFFB300.toInt() else style.accentHex
        monoPaint.alpha = (235 * fade).toInt()
        canvas.drawText(subTag, padX + 18f * uiScale, padY + 47f * uiScale, monoPaint)
        monoPaint.alpha = 255
        fillPaint.alpha = 255
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.YEAR_TICKER, rect)
        }
    }

    private fun drawBlocBadgeOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        badgeTitle: String,
        hasYearTickerAbove: Boolean,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        progress: Float,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val fade = easeInOutCubic((progress / 0.16f).coerceIn(0f, 1f))
        if (fade <= 0.02f) return

        textPaint.textSize = (width * 0.017f).coerceIn(13f * uiScale, 20f * uiScale)
        val tw = textPaint.measureText(badgeTitle)
        val boxW = (tw + 32f * uiScale).coerceAtMost(width - 96f * uiScale)
        val boxH = 34f * uiScale
        val left = (16f * uiScale + offsetX * width).coerceIn(8f * uiScale, (width - boxW - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val baseTop = if (hasYearTickerAbove) 78f * uiScale else 16f * uiScale
        val top = (baseTop + offsetY * height).coerceIn(8f * uiScale, (height - boxH - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val rect = RectF(left, top, left + boxW, top + boxH)

        fillPaint.color = style.labelBgHex
        fillPaint.alpha = (228 * fade).toInt()
        canvas.drawRoundRect(rect, 10f * uiScale, 10f * uiScale, fillPaint)
        fillPaint.alpha = 255

        strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((190 * fade).toInt() shl 24)
        strokePaint.strokeWidth = 1.6f * uiScale
        canvas.drawRoundRect(rect, 10f * uiScale, 10f * uiScale, strokePaint)

        fillPaint.color = style.accentHex
        fillPaint.alpha = (255 * fade).toInt()
        canvas.drawCircle(left + 12f * uiScale, rect.centerY(), 4.5f * uiScale, fillPaint)
        fillPaint.alpha = 255

        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.alpha = (255 * fade).toInt()
        canvas.drawText(badgeTitle, left + 22f * uiScale, rect.centerY() + textPaint.textSize * 0.34f, textPaint)
        textPaint.alpha = 255
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.BLOC_BADGE, rect)
        }
    }

    /**
     * Live Animated KPI / Number Counter Card that smoothly counts startValue -> endValue across the clip.
     */
    private fun drawStatCounterOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        counter: StatCounterOverlay,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        progress: Float,
        uiScale: Float,
        recordBounds: Boolean = false
    ) {
        val countT = easeOutExpo((progress / 0.78f).coerceIn(0f, 1f))
        val curVal = counter.startValue + (counter.endValue - counter.startValue) * countT
        val formattedVal = when {
            abs(counter.endValue) >= 1_000_000.0 -> "${"%.1f".format(curVal / 1_000_000.0)}M"
            abs(counter.endValue - counter.startValue) <= 10.0 && counter.endValue % 1.0 != 0.0 -> "%.1f".format(curVal)
            else -> java.text.NumberFormat.getIntegerInstance().format(curVal.toLong())
        } + if (counter.suffix.isNotBlank()) " ${counter.suffix}" else ""

        val titleSize = (12.5f * uiScale).coerceIn(10f, 30f)
        val numSize = (23f * uiScale).coerceIn(17f, 54f)
        monoPaint.textSize = titleSize
        val labelText = counter.label.uppercase()
        val labelW = monoPaint.measureText(labelText)
        textPaint.textSize = numSize
        val valW = textPaint.measureText(formattedVal)

        val padX = 15f * uiScale
        val boxW = maxOf(labelW, valW, 130f * uiScale) + padX * 2f
        val boxH = (64f * uiScale).coerceIn(50f, 154f)
        val rx = (width - boxW - 18f * uiScale + offsetX * width).coerceIn(8f * uiScale, (width - boxW - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val ry = (76f * uiScale + offsetY * height).coerceIn(8f * uiScale, (height - boxH - 8f * uiScale).coerceAtLeast(8f * uiScale))

        val slideAlpha = (progress / 0.16f).coerceIn(0f, 1f)
        val bgAlpha = (224 * slideAlpha).toInt().coerceIn(0, 235)
        fillPaint.color = (bgAlpha shl 24) or 0x000A1322
        val rect = RectF(rx, ry, rx + boxW, ry + boxH)
        canvas.drawRoundRect(rect, 12f * uiScale, 12f * uiScale, fillPaint)

        strokePaint.color = (counter.colorHex and 0x00FFFFFF) or ((210 * slideAlpha).toInt() shl 24)
        strokePaint.strokeWidth = 2f * uiScale
        canvas.drawRoundRect(rect, 12f * uiScale, 12f * uiScale, strokePaint)

        monoPaint.color = style.labelTextHex
        monoPaint.alpha = (210 * slideAlpha).toInt()
        canvas.drawText(labelText, rx + padX, ry + 20f * uiScale, monoPaint)
        monoPaint.alpha = 255

        textPaint.color = counter.colorHex
        textPaint.alpha = (255 * slideAlpha).toInt()
        canvas.drawText(formattedVal, rx + padX, ry + 46f * uiScale, textPaint)
        textPaint.alpha = 255

        val barTop = rect.bottom - 7.5f * uiScale
        val barLeft = rx + padX
        val barMaxW = boxW - padX * 2f
        fillPaint.color = 0x44334155
        canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barMaxW, barTop + 4f * uiScale), 2f, 2f, fillPaint)
        fillPaint.color = counter.colorHex
        canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barMaxW * countT, barTop + 4f * uiScale), 2f, 2f, fillPaint)
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.STAT_COUNTER, rect)
        }
    }

    /**
     * Anamorphic Documentary Cinema Letterbox Bars (smoothly slides in top & bottom).
     */
    private fun drawCinematicFrameOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        progress: Float,
        uiScale: Float
    ) {
        val barScale = easeOutExpo((progress / 0.25f).coerceIn(0f, 1f))
        val barH = height * 0.082f * barScale
        fillPaint.color = 0xFF020409.toInt()
        canvas.drawRect(0f, 0f, width, barH, fillPaint)
        canvas.drawRect(0f, height - barH, width, height, fillPaint)
        strokePaint.color = 0x33FFFFFF
        strokePaint.strokeWidth = 1f * uiScale
        canvas.drawLine(0f, barH, width, barH, strokePaint)
        canvas.drawLine(0f, height - barH, width, height - barH, strokePaint)
    }

    private fun drawHookBannerOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        hookText: String,
        hasTopLeftBadges: Boolean,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        textScale: Float = 1.0f,
        progress: Float,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val fade = easeInOutCubic((progress / 0.18f).coerceIn(0f, 1f))
        if (fade <= 0.02f) return

        val isPortrait = height > width
        val hScale = textScale.coerceIn(0.6f, 2.0f)
        textPaint.textSize = ((width * if (isPortrait) 0.029f else 0.020f).coerceIn(15f * uiScale, 25f * uiScale)) * hScale
        val maxW = (width * if (isPortrait) 0.86f else 0.64f).coerceAtLeast(180f * uiScale)
        val lines = wrapTextLines(hookText, textPaint, maxW - 30f * uiScale, maxLines = 2)
        val textW = lines.maxOf { textPaint.measureText(it) }
        val boxW = (textW + 34f * uiScale).coerceAtMost(maxW)
        val lineH = textPaint.textSize * 1.24f
        val boxH = lines.size * lineH + 18f * uiScale
        val baseTop = if (isPortrait && hasTopLeftBadges) 86f * uiScale else 16f * uiScale
        val top = (baseTop + offsetY * height).coerceIn(8f * uiScale, (height - boxH - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val boxLeft = ((width - boxW) * 0.5f + offsetX * width).coerceIn(8f * uiScale, (width - boxW - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val rect = RectF(boxLeft, top, boxLeft + boxW, top + boxH)

        fillPaint.color = 0xE60B1324.toInt()
        fillPaint.alpha = (232 * fade).toInt()
        canvas.drawRoundRect(rect, 12f * uiScale, 12f * uiScale, fillPaint)
        fillPaint.alpha = 255

        strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((215 * fade).toInt() shl 24)
        strokePaint.strokeWidth = 1.8f * uiScale
        canvas.drawRoundRect(rect, 12f * uiScale, 12f * uiScale, strokePaint)

        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.alpha = (255 * fade).toInt()
        lines.forEachIndexed { idx, line ->
            val lw = textPaint.measureText(line)
            canvas.drawText(line, boxLeft + (boxW - lw) * 0.5f, top + 10f * uiScale + textPaint.textSize + idx * lineH, textPaint)
        }
        textPaint.alpha = 255
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.HOOK_TITLE, rect)
        }
    }

    private fun drawLowerThirdOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        captionText: String,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        textScale: Float = 1.0f,
        progress: Float,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val slide = easeInOutCubic((progress / 0.16f).coerceIn(0f, 1f))
        if (slide <= 0.02f) return

        val isPortrait = height > width
        val lScale = textScale.coerceIn(0.6f, 2.0f)
        textPaint.textSize = ((width * if (isPortrait) 0.027f else 0.018f).coerceIn(14f * uiScale, 23f * uiScale)) * lScale
        val maxTextW = (width * if (isPortrait) 0.80f else 0.68f).coerceAtLeast(180f * uiScale)
        val lines = wrapTextLines(captionText, textPaint, maxTextW, maxLines = 2)
        val lineH = textPaint.textSize * 1.25f
        val textW = lines.maxOf { textPaint.measureText(it) }
        val boxW = (textW + 40f * uiScale).coerceAtMost(width - 24f * uiScale)
        val boxH = lines.size * lineH + 20f * uiScale
        val slideX = (1f - slide) * -36f * uiScale
        val left = (16f * uiScale + offsetX * width + slideX).coerceIn(8f * uiScale, (width - boxW - 8f * uiScale).coerceAtLeast(8f * uiScale))
        val bottom = (height - 54f * uiScale + offsetY * height).coerceIn(boxH + 8f * uiScale, height - 8f * uiScale)
        val top = bottom - boxH
        val rect = RectF(left, top, left + boxW, bottom)

        fillPaint.color = 0xEA08101C.toInt()
        fillPaint.alpha = (238 * slide).toInt()
        canvas.drawRoundRect(rect, 10f * uiScale, 10f * uiScale, fillPaint)
        fillPaint.alpha = 255

        strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((185 * slide).toInt() shl 24)
        strokePaint.strokeWidth = 1.6f * uiScale
        canvas.drawRoundRect(rect, 10f * uiScale, 10f * uiScale, strokePaint)

        // News broadcast left accent stripe
        fillPaint.color = 0xFFFF3B30.toInt()
        fillPaint.alpha = (255 * slide).toInt()
        canvas.drawRoundRect(RectF(left + 4f * uiScale, top + 6f * uiScale, left + 10f * uiScale, bottom - 6f * uiScale), 3f * uiScale, 3f * uiScale, fillPaint)
        fillPaint.alpha = 255

        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.alpha = (255 * slide).toInt()
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, left + 20f * uiScale, top + 12f * uiScale + textPaint.textSize + idx * lineH, textPaint)
        }
        textPaint.alpha = 255
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.LOWER_THIRD, rect)
        }
    }

    private fun wrapTextLines(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val cand = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(cand) <= maxWidth || current.isEmpty()) {
                current = StringBuilder(cand)
            } else {
                lines.add(current.toString())
                current = StringBuilder(word)
                if (lines.size >= maxLines - 1) {
                    val remaining = words.drop(words.indexOf(word))
                    // Join rest safely without clipping early
                    break
                }
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current.toString())
        }
        // Ensure full text isn't dropped if we broke early
        if (lines.size == maxLines - 1 && words.size > 1) {
            val reconstructed = mutableListOf<String>()
            var lineIdx = 0
            var cur = StringBuilder()
            for ((wIdx, w) in words.withIndex()) {
                val cand = if (cur.isEmpty()) w else "$cur $w"
                if (lineIdx < maxLines - 1 && paint.measureText(cand) > maxWidth && cur.isNotEmpty()) {
                    reconstructed.add(cur.toString())
                    cur = StringBuilder(w)
                    lineIdx++
                } else {
                    cur = StringBuilder(cand)
                }
                if (wIdx == words.lastIndex && cur.isNotEmpty()) {
                    reconstructed.add(cur.toString())
                }
            }
            if (reconstructed.isNotEmpty()) return reconstructed
        }
        return lines
    }

    /**
     * Renders an unhurried, broadcast-grade Country Comparison or Single-Country Statistics overlay.
     * Metrics appear strictly in [scene.comparisonMetrics] order with staggered slide-in, count-up
     * numeric tickers, and animated comparison bars across [0.10..0.86], holding cleanly to 1.0.
     */
    private fun drawCountryComparisonOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        scene: AnimationScene,
        progress: Float,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        val metrics = scene.comparisonMetrics.ifEmpty { StatMetric.entries.toList() }
        val countryNames = scene.comparisonCountries.take(4)
        if (countryNames.isEmpty() || metrics.isEmpty()) return

        val profiles = countryNames.map { CountryStatsCatalog.getProfile(it) }
        val colors = countryNames.mapIndexed { idx, name ->
            scene.extraHighlightCountries.firstOrNull { it.countryName.equals(name, ignoreCase = true) }?.colorHex
                ?: when (idx) {
                    0 -> 0xFFFF3B30.toInt()
                    1 -> 0xFF00E5FF.toInt()
                    2 -> 0xFF00E676.toInt()
                    else -> 0xFFFFD600.toInt()
                }
        }

        val cardReveal = easeInOutCubic((progress / 0.11f).coerceIn(0f, 1f))
        if (cardReveal <= 0.01f) return

        val isPortrait = height > width
        val cmpScale = scene.compareCardScale.coerceIn(0.6f, 1.45f)
        val cUi = uiScale * cmpScale
        val rawCardW = (width * if (isPortrait) 0.91f else 0.76f).coerceIn(300f * uiScale, width * 0.88f) * cmpScale
        val cardW = rawCardW.coerceAtMost(width - 16f * uiScale)
        val headerH = (if (isPortrait) 60f else 54f) * cUi
        val maxCardH = (height - 70f * uiScale).coerceAtLeast(160f * cUi)
        val idealRowH = (when {
            profiles.size >= 3 -> 76f
            metrics.size <= 2 -> if (isPortrait) 92f else 84f
            metrics.size <= 4 -> 70f
            else -> 60f
        }) * cUi
        val rowH = ((maxCardH - headerH - 22f * cUi) / metrics.size).coerceAtMost(idealRowH).coerceAtLeast(36f * cUi)
        val cardH = headerH + metrics.size * rowH + 20f * cUi
        val maxLeft = (width - cardW - 8f * uiScale).coerceAtLeast(8f * uiScale)
        val maxTop = (height - cardH - 8f * uiScale).coerceAtLeast(8f * uiScale)
        val cardLeft = ((width - cardW) * 0.5f + scene.compareCardOffsetX * width).coerceIn(8f * uiScale, maxLeft)
        val slideOffset = (1f - cardReveal) * 26f * uiScale
        val cardTop = (height - cardH - 54f * uiScale + slideOffset + scene.compareCardOffsetY * height).coerceIn(8f * uiScale, maxTop)
        val cardRect = RectF(cardLeft, cardTop, cardLeft + cardW, cardTop + cardH)

        if (scene.showCompareCardBg) {
            val panelAlpha = (224 * cardReveal).toInt().coerceIn(0, 232)
            fillPaint.color = (panelAlpha shl 24) or 0x000A1220
            canvas.drawRoundRect(cardRect, 18f * cUi, 18f * cUi, fillPaint)

            strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((165 * cardReveal).toInt() shl 24)
            strokePaint.strokeWidth = 2.0f * uiScale
            canvas.drawRoundRect(cardRect, 18f * cUi, 18f * cUi, strokePaint)

            val hdrRect = RectF(cardLeft + 1f * uiScale, cardTop + 1f * uiScale, cardLeft + cardW - 1f * uiScale, cardTop + headerH)
            fillPaint.color = ((200 * cardReveal).toInt().coerceIn(0, 210) shl 24) or 0x00111D33
            canvas.drawRoundRect(hdrRect, 17f * cUi, 17f * cUi, fillPaint)
        } else {
            textPaint.setShadowLayer(4f * cUi, 0f, 1.5f * cUi, 0xE6000000.toInt())
            monoPaint.setShadowLayer(3.5f * cUi, 0f, 1f * cUi, 0xE6000000.toInt())
        }

        val titleSize = (width * if (isPortrait) 0.032f else 0.020f).coerceIn(14f * uiScale, 25f * uiScale) * cmpScale
        val subSize = (width * if (isPortrait) 0.022f else 0.014f).coerceIn(10.5f * uiScale, 17f * uiScale) * cmpScale

        if (profiles.size == 1) {
            val p = profiles[0]
            val c = colors[0]
            fillPaint.color = c
            fillPaint.alpha = (255 * cardReveal).toInt()
            canvas.drawCircle(cardLeft + 24f * uiScale, cardTop + headerH * 0.5f, 7f * uiScale, fillPaint)
            fillPaint.alpha = 255

            textPaint.textSize = titleSize
            textPaint.color = 0xFFFFFFFF.toInt()
            textPaint.alpha = (255 * cardReveal).toInt()
            canvas.drawText("${p.countryNameBn} (${p.countryNameEn})", cardLeft + 40f * uiScale, cardTop + headerH * 0.56f, textPaint)
            textPaint.alpha = 255

            monoPaint.textSize = subSize
            monoPaint.color = style.accentHex
            monoPaint.alpha = (230 * cardReveal).toInt()
            val badge = "COUNTRY STATS"
            val bw = monoPaint.measureText(badge)
            canvas.drawText(badge, cardLeft + cardW - bw - 18f * uiScale, cardTop + headerH * 0.55f, monoPaint)
            monoPaint.alpha = 255
        } else if (profiles.size == 2) {
            val p0 = profiles[0]
            val p1 = profiles[1]
            val c0 = colors[0]
            val c1 = colors[1]
            val midX = cardLeft + cardW * 0.5f
            val cy = cardTop + headerH * 0.56f

            // VS center pill
            monoPaint.textSize = subSize
            val vsText = "VS"
            val vsW = monoPaint.measureText(vsText) + 18f * uiScale
            fillPaint.color = ((220 * cardReveal).toInt() shl 24) or 0x001E293B
            canvas.drawRoundRect(RectF(midX - vsW * 0.5f, cardTop + headerH * 0.25f, midX + vsW * 0.5f, cardTop + headerH * 0.78f), 10f * uiScale, 10f * uiScale, fillPaint)
            monoPaint.color = style.accentHex
            monoPaint.alpha = (255 * cardReveal).toInt()
            canvas.drawText(vsText, midX - monoPaint.measureText(vsText) * 0.5f, cy, monoPaint)
            monoPaint.alpha = 255

            // Left country (Country 0)
            fillPaint.color = c0
            fillPaint.alpha = (255 * cardReveal).toInt()
            canvas.drawCircle(cardLeft + 22f * uiScale, cardTop + headerH * 0.5f, 7f * uiScale, fillPaint)
            fillPaint.alpha = 255
            textPaint.textSize = titleSize
            textPaint.color = 0xFFFFFFFF.toInt()
            textPaint.alpha = (255 * cardReveal).toInt()
            canvas.drawText(p0.countryNameBn, cardLeft + 36f * uiScale, cy, textPaint)

            // Right country (Country 1)
            val rightLabel = p1.countryNameBn
            val rw = textPaint.measureText(rightLabel)
            fillPaint.color = c1
            fillPaint.alpha = (255 * cardReveal).toInt()
            canvas.drawCircle(cardLeft + cardW - 22f * uiScale, cardTop + headerH * 0.5f, 7f * uiScale, fillPaint)
            fillPaint.alpha = 255
            canvas.drawText(rightLabel, cardLeft + cardW - 36f * uiScale - rw, cy, textPaint)
            textPaint.alpha = 255
        } else {
            // 3 or 4 countries compact header strip
            val slotW = (cardW - 28f * uiScale) / profiles.size
            textPaint.textSize = (titleSize * 0.86f).coerceIn(13f * uiScale, 22f * uiScale)
            profiles.forEachIndexed { idx, prof ->
                val sx = cardLeft + 16f * uiScale + idx * slotW
                fillPaint.color = colors[idx]
                fillPaint.alpha = (255 * cardReveal).toInt()
                canvas.drawCircle(sx + 6f * uiScale, cardTop + headerH * 0.5f, 5.5f * uiScale, fillPaint)
                fillPaint.alpha = 255
                textPaint.color = 0xFFFFFFFF.toInt()
                textPaint.alpha = (255 * cardReveal).toInt()
                canvas.drawText(prof.countryNameBn, sx + 16f * uiScale, cardTop + headerH * 0.56f, textPaint)
            }
            textPaint.alpha = 255
        }

        // Staggered one-by-one metric rows across [0.10..0.86], holding steadily [0.86..1.00]
        val n = metrics.size
        val windowStart = 0.10f
        val windowTotal = 0.76f
        val metricNameSize = (width * if (isPortrait) 0.023f else 0.0145f).coerceIn(10.5f * uiScale, 17f * uiScale) * cmpScale
        val valueSize = (width * if (isPortrait) 0.025f else 0.0155f).coerceIn(11.5f * uiScale, 19f * uiScale) * cmpScale

        metrics.forEachIndexed { idx, metric ->
            val slotStart = if (n == 1) windowStart else windowStart + idx * (windowTotal / n) * 0.80f
            val slotSpan = if (n == 1) 0.70f else maxOf(0.22f, (windowTotal / n) * 1.18f).coerceAtMost(0.90f - slotStart)
            val rawLocal = ((progress - slotStart) / slotSpan.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            if (rawLocal <= 0.005f) return@forEachIndexed

            val rowAlpha = easeInOutCubic((rawLocal / 0.28f).coerceIn(0f, 1f)) * cardReveal
            val rowSlide = (1f - easeInOutCubic((rawLocal / 0.30f).coerceIn(0f, 1f))) * 14f * uiScale
            val countT = 1f - (1f - ((rawLocal - 0.06f) / 0.84f).coerceIn(0f, 1f)).pow(3)
            val barT = easeInOutCubic(((rawLocal - 0.08f) / 0.84f).coerceIn(0f, 1f))

            val rowTop = cardTop + headerH + 8f * cUi + idx * rowH + rowSlide
            val rowRect = RectF(cardLeft + 12f * cUi, rowTop + 2f * cUi, cardLeft + cardW - 12f * cUi, rowTop + rowH - 4f * cUi)
            if (scene.showCompareCardBg) {
                fillPaint.color = ((if (idx % 2 == 0) 95 else 60) * rowAlpha).toInt().shl(24) or 0x001E293B
                canvas.drawRoundRect(rowRect, 10f * cUi, 10f * cUi, fillPaint)
            }

            val padX = rowRect.left + 12f * uiScale
            val rightX = rowRect.right - 12f * uiScale
            val innerW = (rightX - padX).coerceAtLeast(60f * uiScale)

            if (profiles.size == 1) {
                val p0 = profiles[0]
                val targetVal = p0.valueFor(metric)
                val animVal = targetVal * countT
                val formatted = CountryStatsCatalog.formatValue(metric, animVal)

                textPaint.textSize = metricNameSize
                textPaint.color = 0xFFE2E8F0.toInt()
                textPaint.alpha = (255 * rowAlpha).toInt()
                canvas.drawText("${idx + 1}. ${metric.displayBn}", padX, rowRect.top + rowRect.height() * 0.42f, textPaint)

                textPaint.textSize = valueSize
                textPaint.color = colors[0]
                textPaint.alpha = (255 * rowAlpha).toInt()
                val vw = textPaint.measureText(formatted)
                canvas.drawText(formatted, rightX - vw, rowRect.top + rowRect.height() * 0.42f, textPaint)
                textPaint.alpha = 255

                val barTop = rowRect.top + rowRect.height() * 0.62f
                val barBottom = (barTop + 8f * uiScale).coerceAtMost(rowRect.bottom - 6f * uiScale)
                fillPaint.color = ((90 * rowAlpha).toInt() shl 24) or 0x00334155
                canvas.drawRoundRect(RectF(padX, barTop, rightX, barBottom), 4f * uiScale, 4f * uiScale, fillPaint)

                val fillRatio = (0.35f + 0.60f * barT).coerceIn(0f, 1f)
                fillPaint.color = (colors[0] and 0x00FFFFFF) or ((235 * rowAlpha).toInt() shl 24)
                canvas.drawRoundRect(RectF(padX, barTop, padX + innerW * fillRatio, barBottom), 4f * uiScale, 4f * uiScale, fillPaint)
            } else if (profiles.size == 2) {
                val v0 = profiles[0].valueFor(metric)
                val v1 = profiles[1].valueFor(metric)
                val maxV = maxOf(v0, v1, 1.0)
                val txt0 = CountryStatsCatalog.formatValue(metric, v0 * countT)
                val txt1 = CountryStatsCatalog.formatValue(metric, v1 * countT)
                val winnerShow = rawLocal > 0.82f
                val leftWins = v0 > v1
                val rightWins = v1 > v0

                val labelY = rowRect.top + rowRect.height() * 0.44f
                val centerX = rowRect.centerX()

                // Metric label centered
                textPaint.textSize = metricNameSize
                textPaint.color = 0xFFCBD5E1.toInt()
                textPaint.alpha = (245 * rowAlpha).toInt()
                val mLabel = metric.displayBn
                val mw = textPaint.measureText(mLabel)
                canvas.drawText(mLabel, centerX - mw * 0.5f, labelY, textPaint)

                // Left value (Country 0)
                textPaint.textSize = valueSize
                textPaint.color = if (winnerShow && leftWins) 0xFFFFD600.toInt() else 0xFFFFFFFF.toInt()
                textPaint.alpha = (255 * rowAlpha).toInt()
                val prefix0 = if (winnerShow && leftWins) "★ " else ""
                canvas.drawText("$prefix0$txt0", padX, labelY, textPaint)

                // Right value (Country 1)
                textPaint.color = if (winnerShow && rightWins) 0xFFFFD600.toInt() else 0xFFFFFFFF.toInt()
                val suffix1 = if (winnerShow && rightWins) " ★" else ""
                val fullTxt1 = "$txt1$suffix1"
                val w1 = textPaint.measureText(fullTxt1)
                canvas.drawText(fullTxt1, rightX - w1, labelY, textPaint)
                textPaint.alpha = 255

                // Dual opposing center-outward progress bars
                val barTop = rowRect.top + rowRect.height() * 0.64f
                val barBottom = (barTop + 8f * uiScale).coerceAtMost(rowRect.bottom - 5f * uiScale)
                val halfGap = 6f * uiScale
                val halfMaxW = ((innerW * 0.5f) - halfGap).coerceAtLeast(24f * uiScale)

                // Background tracks
                fillPaint.color = ((85 * rowAlpha).toInt() shl 24) or 0x00334155
                canvas.drawRoundRect(RectF(centerX - halfGap - halfMaxW, barTop, centerX - halfGap, barBottom), 4f * uiScale, 4f * uiScale, fillPaint)
                canvas.drawRoundRect(RectF(centerX + halfGap, barTop, centerX + halfGap + halfMaxW, barBottom), 4f * uiScale, 4f * uiScale, fillPaint)

                // Animated fills
                val f0 = ((v0 / maxV).toFloat().coerceIn(0.06f, 1f)) * barT
                val f1 = ((v1 / maxV).toFloat().coerceIn(0.06f, 1f)) * barT

                fillPaint.color = (colors[0] and 0x00FFFFFF) or ((240 * rowAlpha).toInt() shl 24)
                canvas.drawRoundRect(RectF(centerX - halfGap - halfMaxW * f0, barTop, centerX - halfGap, barBottom), 4f * uiScale, 4f * uiScale, fillPaint)

                fillPaint.color = (colors[1] and 0x00FFFFFF) or ((240 * rowAlpha).toInt() shl 24)
                canvas.drawRoundRect(RectF(centerX + halfGap, barTop, centerX + halfGap + halfMaxW * f1, barBottom), 4f * uiScale, 4f * uiScale, fillPaint)
            } else {
                // 3–4 countries multi-bar layout
                textPaint.textSize = metricNameSize
                textPaint.color = style.accentHex
                textPaint.alpha = (255 * rowAlpha).toInt()
                canvas.drawText(metric.displayBn, padX, rowRect.top + 18f * uiScale, textPaint)
                textPaint.alpha = 255

                val maxV = profiles.maxOf { it.valueFor(metric) }.coerceAtLeast(1.0)
                val colW = innerW / profiles.size
                monoPaint.textSize = (subSize * 0.85f).coerceIn(9.5f * uiScale, 14f * uiScale)
                profiles.forEachIndexed { cIdx, prof ->
                    val v = prof.valueFor(metric)
                    val bx = padX + cIdx * colW
                    val bwMax = (colW - 10f * uiScale).coerceAtLeast(18f * uiScale)
                    val ratio = ((v / maxV).toFloat().coerceIn(0.08f, 1f)) * barT
                    val barY = rowRect.top + 26f * uiScale
                    fillPaint.color = ((85 * rowAlpha).toInt() shl 24) or 0x00334155
                    canvas.drawRoundRect(RectF(bx, barY, bx + bwMax, barY + 6f * uiScale), 3f * uiScale, 3f * uiScale, fillPaint)
                    fillPaint.color = (colors[cIdx] and 0x00FFFFFF) or ((235 * rowAlpha).toInt() shl 24)
                    canvas.drawRoundRect(RectF(bx, barY, bx + bwMax * ratio, barY + 6f * uiScale), 3f * uiScale, 3f * uiScale, fillPaint)

                    monoPaint.color = 0xFFFFFFFF.toInt()
                    monoPaint.alpha = (240 * rowAlpha).toInt()
                    canvas.drawText(CountryStatsCatalog.formatValue(metric, v * countT), bx, rowRect.bottom - 6f * uiScale, monoPaint)
                }
                monoPaint.alpha = 255
            }
        }
        if (!scene.showCompareCardBg) {
            textPaint.clearShadowLayer()
            monoPaint.clearShadowLayer()
        }
        if (recordBounds) {
            recordHitBox(DragOverlayTarget.Fixed.COMPARE_CARD, cardRect)
        }
    }

    private fun drawHudOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: VideoProject,
        activeScene: AnimationScene?,
        style: MapStyle,
        cam: CameraState,
        timeMs: Long,
        uiScale: Float = 1f,
        recordBounds: Boolean = false
    ) {
        if (project.showCoordinatesHud) {
            val hudOffX = (activeScene?.hudOffsetX ?: 0f) * width
            val hudOffY = (activeScene?.hudOffsetY ?: 0f) * height
            val latDir = if (cam.lat >= 0) "N" else "S"
            val lonDir = if (cam.lon >= 0) "E" else "W"
            val hudText = "${"%.3f".format(abs(cam.lat))}°$latDir  ${"%.3f".format(abs(cam.lon))}°$lonDir  •  Z${"%.1f".format(cam.zoom)}"
            monoPaint.textSize = 15f * uiScale
            val pad = 16f * uiScale
            val barH = 30f * uiScale
            val w = monoPaint.measureText(hudText) + 22f * uiScale
            val leftBarX = (pad + hudOffX).coerceIn(6f * uiScale, (width - w - 6f * uiScale).coerceAtLeast(6f * uiScale))
            val barY = (height - 44f * uiScale + hudOffY).coerceIn(6f * uiScale, (height - barH - 6f * uiScale).coerceAtLeast(6f * uiScale))
            val leftRect = RectF(leftBarX, barY, leftBarX + w, barY + barH)
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(leftRect, 8f * uiScale, 8f * uiScale, fillPaint)
            monoPaint.color = style.accentHex
            canvas.drawText(hudText, leftBarX + 11f * uiScale, barY + 20f * uiScale, monoPaint)

            val tc = "${formatDurationHms(timeMs)} / ${formatDurationHms(project.totalDurationMs)}"
            val tcW = monoPaint.measureText(tc) + 22f * uiScale
            val rightBarX = (width - tcW - pad + hudOffX).coerceIn(6f * uiScale, (width - tcW - 6f * uiScale).coerceAtLeast(6f * uiScale))
            val rightRect = RectF(rightBarX, barY, rightBarX + tcW, barY + barH)
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(rightRect, 8f * uiScale, 8f * uiScale, fillPaint)
            monoPaint.color = style.labelTextHex
            canvas.drawText(tc, rightBarX + 11f * uiScale, barY + 20f * uiScale, monoPaint)

            if (recordBounds) {
                recordHitBox(DragOverlayTarget.Fixed.HUD_BAR, leftRect)
                recordHitBox(DragOverlayTarget.Fixed.HUD_BAR, rightRect)
            }
        }

        if (project.showCompass) {
            val cr = 20f * uiScale
            val cOffX = (activeScene?.compassOffsetX ?: 0f) * width
            val cOffY = (activeScene?.compassOffsetY ?: 0f) * height
            val cx = (width - 40f * uiScale + cOffX).coerceIn(cr + 6f * uiScale, (width - cr - 6f * uiScale).coerceAtLeast(cr + 6f * uiScale))
            val cy = (42f * uiScale + cOffY).coerceIn(cr + 6f * uiScale, (height - cr - 6f * uiScale).coerceAtLeast(cr + 6f * uiScale))
            fillPaint.color = style.labelBgHex
            canvas.drawCircle(cx, cy, cr, fillPaint)
            strokePaint.color = style.accentHex
            strokePaint.strokeWidth = 1.6f * uiScale
            canvas.drawCircle(cx, cy, cr, strokePaint)

            canvas.save()
            canvas.rotate(-cam.bearing, cx, cy)
            fillPaint.color = 0xFFFF4D6D.toInt()
            val northPath = Path().apply {
                moveTo(cx, cy - 13f * uiScale)
                lineTo(cx - 4.5f * uiScale, cy + 2f * uiScale)
                lineTo(cx + 4.5f * uiScale, cy + 2f * uiScale)
                close()
            }
            canvas.drawPath(northPath, fillPaint)
            fillPaint.color = style.labelTextHex
            val southPath = Path().apply {
                moveTo(cx, cy + 13f * uiScale)
                lineTo(cx - 4.5f * uiScale, cy + 2f * uiScale)
                lineTo(cx + 4.5f * uiScale, cy + 2f * uiScale)
                close()
            }
            canvas.drawPath(southPath, fillPaint)
            canvas.restore()

            if (recordBounds) {
                recordHitBox(DragOverlayTarget.Fixed.COMPASS, RectF(cx - cr, cy - cr, cx + cr, cy + cr))
            }
        }
    }

    private fun drawDayNightLightingOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        mode: DayNightMode,
        progress: Float,
        timeMs: Long,
        uiScale: Float
    ) {
        when (mode) {
            DayNightMode.OFF -> return
            DayNightMode.DAYLIGHT -> {
                val pulse = (sin(timeMs / 1600.0) * 0.04).toFloat()
                val sunX = width * (0.82f - progress * 0.14f)
                val sunY = height * (0.16f + pulse * 0.25f)
                val sunR = maxOf(width, height) * 0.72f
                fxPaint.style = Paint.Style.FILL
                fxPaint.shader = RadialGradient(
                    sunX, sunY, sunR,
                    intArrayOf(0x4CFFF3B0, 0x24FFE082, 0x00FFFFFF),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, fxPaint)
                fxPaint.shader = null
                // Crisp solar flare core
                fxPaint.color = 0x38FFFDE7
                canvas.drawCircle(sunX, sunY, 26f * uiScale, fxPaint)
                fxPaint.color = 0x68FFF59D
                canvas.drawCircle(sunX, sunY, 11f * uiScale, fxPaint)
            }
            DayNightMode.GOLDEN_SUNSET -> {
                val drift = (progress * 0.12f)
                val sunX = width * (0.78f - drift)
                val sunY = height * (0.28f + drift * 0.5f)
                // Diagonal warm amber sun -> deep purple-indigo dusk shadow
                fxPaint.style = Paint.Style.FILL
                fxPaint.shader = LinearGradient(
                    sunX, 0f, width * 0.05f, height,
                    intArrayOf(0x52FF9E44.toInt(), 0x28FF7043.toInt(), 0x421E1B4B.toInt(), 0x62090D1F.toInt()),
                    floatArrayOf(0f, 0.34f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, fxPaint)
                fxPaint.shader = RadialGradient(
                    sunX, sunY, maxOf(width, height) * 0.48f,
                    intArrayOf(0x66FFD54F, 0x30FF8A65, 0x00000000),
                    floatArrayOf(0f, 0.40f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, fxPaint)
                fxPaint.shader = null
            }
            DayNightMode.DAY_TO_NIGHT -> {
                // Smoothly sweeping Earth Day-Night Terminator line from east -> west across clip progress
                val sweep = easeInOutCubic(progress.coerceIn(0f, 1f))
                val termX = width * (1.18f - sweep * 1.36f)
                val band = width * 0.26f
                fxPaint.style = Paint.Style.FILL
                fxPaint.shader = LinearGradient(
                    termX - band, height * 0.15f,
                    termX + band, height * 0.85f,
                    intArrayOf(
                        0x26FFE082,
                        0x40FF9800,
                        0x621A237E.toInt(),
                        0x7C050A18.toInt()
                    ),
                    floatArrayOf(0f, 0.36f, 0.62f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, fxPaint)
                fxPaint.shader = null

                // Warm sun orb on sunlit half
                val sunX = (termX - width * 0.24f).coerceIn(28f * uiScale, width - 28f * uiScale)
                if (termX > width * 0.08f) {
                    fxPaint.color = 0x55FFD54F
                    canvas.drawCircle(sunX, height * 0.17f, 18f * uiScale, fxPaint)
                    fxPaint.color = 0x26FFE082
                    canvas.drawCircle(sunX, height * 0.17f, 34f * uiScale, fxPaint)
                }

                // Twinkling city-lights & stars inside the swept night zone (x > termX + band * 0.25f)
                drawNightAmbientLights(
                    canvas = canvas,
                    width = width,
                    height = height,
                    minX = (termX + band * 0.18f).coerceAtLeast(0f),
                    timeMs = timeMs,
                    uiScale = uiScale
                )
            }
            DayNightMode.NIGHT_SHADOW -> {
                fxPaint.style = Paint.Style.FILL
                fxPaint.shader = RadialGradient(
                    width * 0.5f, height * 0.5f, maxOf(width, height) * 0.78f,
                    intArrayOf(0x520B162C.toInt(), 0x7A040814.toInt(), 0x9202050D.toInt()),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, fxPaint)
                fxPaint.shader = null
                drawNightAmbientLights(
                    canvas = canvas,
                    width = width,
                    height = height,
                    minX = 0f,
                    timeMs = timeMs,
                    uiScale = uiScale
                )
            }
        }
    }

    private fun drawNightAmbientLights(
        canvas: Canvas,
        width: Float,
        height: Float,
        minX: Float,
        timeMs: Long,
        uiScale: Float
    ) {
        if (minX >= width) return
        fxPaint.style = Paint.Style.FILL
        fxPaint.shader = null
        val tSec = timeMs / 1000.0
        for (i in 0 until 26) {
            val h1 = ((i * 2654435761L) ushr 16) and 0xFFFF
            val h2 = (((i + 17) * 2246822519L) ushr 16) and 0xFFFF
            val px = (h1 / 65535f) * width
            if (px < minX) continue
            val py = (0.08f + (h2 / 65535f) * 0.84f) * height
            val twinkle = (0.45 + 0.55 * sin(tSec * (2.1 + (i % 5) * 0.45) + i)).toFloat()
            val alpha = (130 * twinkle).toInt().coerceIn(25, 160)
            val baseColor = if (i % 3 == 0) 0x0080DEEA else 0x00FFD54F
            fxPaint.color = baseColor or (alpha shl 24)
            canvas.drawCircle(px, py, (2.0f + (i % 3) * 0.9f) * uiScale, fxPaint)
            fxPaint.color = baseColor or ((alpha / 3) shl 24)
            canvas.drawCircle(px, py, (6.5f + (i % 3) * 1.8f) * uiScale, fxPaint)
        }
    }

    private fun drawWeatherOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        weather: WeatherEffect,
        timeMs: Long,
        uiScale: Float
    ) {
        val timeSec = timeMs / 1000f
        if (weather == WeatherEffect.SNOW) {
            DocumentaryOverlayRenderer.drawSnowEffect(canvas, width, height, timeMs, uiScale)
            return
        }
        if (weather == WeatherEffect.HEATWAVE) {
            DocumentaryOverlayRenderer.drawHeatwaveEffect(canvas, width, height, timeMs, uiScale)
            return
        }
        if (weather == WeatherEffect.RAIN || weather == WeatherEffect.STORM) {
            // Subtle moody overcast sky tint
            fxPaint.style = Paint.Style.FILL
            fxPaint.shader = null
            fxPaint.color = if (weather == WeatherEffect.STORM) 0x420A1322 else 0x260F172A
            canvas.drawRect(0f, 0f, width, height, fxPaint)
        }

        // Moving Multi-Puff Clouds & Soft Cloud Ground Shadows
        val cloudCount = when (weather) {
            WeatherEffect.CLOUDS -> 11
            WeatherEffect.RAIN -> 9
            WeatherEffect.STORM -> 14
            else -> 0
        }
        val wrapW = width + 320f * uiScale
        fxPaint.style = Paint.Style.FILL
        fxPaint.shader = null
        for (i in 0 until cloudCount) {
            val seedX = ((i * 733 + 119) % 1000) / 1000f
            val seedY = ((i * 419 + 271) % 880) / 1000f + 0.05f
            val speed = (22f + (i % 4) * 11f) * uiScale
            val rawX = seedX * wrapW + timeSec * speed
            val cx = ((rawX % wrapW) + wrapW) % wrapW - 160f * uiScale
            val cy = seedY * height
            val scale = (0.72f + (i % 5) * 0.16f) * uiScale

            // 1. Soft map cloud shadow offset down-right
            val shadowAlpha = when (weather) {
                WeatherEffect.CLOUDS -> 40
                WeatherEffect.RAIN -> 44
                WeatherEffect.STORM -> 66
                else -> 0
            }
            fxPaint.color = (shadowAlpha shl 24) or 0x00020612
            drawCloudCluster(canvas, cx + 16f * scale, cy + 20f * scale, scale, fxPaint)

            // 2. Fluffy translucent cloud body
            val bodyColor = when (weather) {
                WeatherEffect.CLOUDS -> 0x62F8FAFC
                WeatherEffect.RAIN -> 0x4ACBD5E1
                WeatherEffect.STORM -> 0x5E64748B
                else -> 0
            }
            fxPaint.color = bodyColor
            drawCloudCluster(canvas, cx, cy, scale, fxPaint)
        }

        // Diagonal Animated Rain Streaks & Ripple Drops
        if (weather == WeatherEffect.RAIN || weather == WeatherEffect.STORM) {
            val dropCount = if (weather == WeatherEffect.STORM) 120 else 78
            val rainStroke = (if (weather == WeatherEffect.STORM) 1.8f else 1.35f) * uiScale
            val fallSpeed = (if (weather == WeatherEffect.STORM) 640f else 460f) * uiScale
            val windSlope = if (weather == WeatherEffect.STORM) 0.34f else 0.22f
            val streakLen = (if (weather == WeatherEffect.STORM) 26f else 19f) * uiScale
            val wrapH = height + 60f * uiScale

            strokePaint.pathEffect = null
            strokePaint.strokeWidth = rainStroke
            for (i in 0 until dropCount) {
                val sxSeed = ((i * 613 + 79) % 1000) / 1000f
                val sySeed = ((i * 887 + 151) % 1000) / 1000f
                val speedMul = 0.85f + (i % 5) * 0.11f
                val dist = timeSec * fallSpeed * speedMul
                val ry = (((sySeed * wrapH + dist) % wrapH) + wrapH) % wrapH - 30f * uiScale
                val rx = (((sxSeed * width - dist * windSlope) % width) + width) % width
                val alpha = 95 + (i % 4) * 30
                strokePaint.color = (alpha shl 24) or 0x00BAE6FD
                canvas.drawLine(
                    rx,
                    ry,
                    rx - streakLen * windSlope,
                    ry + streakLen,
                    strokePaint
                )
            }

            // Raindrop surface ripples
            val rippleCount = if (weather == WeatherEffect.STORM) 14 else 9
            strokePaint.strokeWidth = 1.2f * uiScale
            for (r in 0 until rippleCount) {
                val cycle = ((timeSec * (1.25f + (r % 3) * 0.25f) + r * 0.37f) % 1f)
                val rx = (((r * 389 + 97) % 920) / 1000f + 0.04f) * width
                val ry = (((r * 641 + 193) % 860) / 1000f + 0.08f) * height
                val alpha = ((1f - cycle) * 115f).toInt().coerceIn(0, 120)
                if (alpha > 8) {
                    strokePaint.color = (alpha shl 24) or 0x00E0F2FE
                    canvas.drawOval(
                        rx - (3f + cycle * 11f) * uiScale,
                        ry - (1.5f + cycle * 5.5f) * uiScale,
                        rx + (3f + cycle * 11f) * uiScale,
                        ry + (1.5f + cycle * 5.5f) * uiScale,
                        strokePaint
                    )
                }
            }

            // Occasional Sheet Lightning Flash in Storm mode
            if (weather == WeatherEffect.STORM) {
                val modMs = timeMs % 4200L
                val flashAlpha = when {
                    modMs in 860L..980L -> 72
                    modMs in 1060L..1140L -> 48
                    else -> 0
                }
                if (flashAlpha > 0) {
                    fxPaint.style = Paint.Style.FILL
                    fxPaint.color = (flashAlpha shl 24) or 0x00E0F2FE
                    canvas.drawRect(0f, 0f, width, height, fxPaint)
                }
            }
        }
    }

    private fun drawCloudCluster(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        paint: Paint
    ) {
        canvas.drawCircle(cx, cy, 24f * scale, paint)
        canvas.drawCircle(cx - 22f * scale, cy + 5f * scale, 18f * scale, paint)
        canvas.drawCircle(cx + 24f * scale, cy + 6f * scale, 19f * scale, paint)
        canvas.drawCircle(cx + 8f * scale, cy - 10f * scale, 17f * scale, paint)
        canvas.drawOval(
            cx - 38f * scale,
            cy + 2f * scale,
            cx + 42f * scale,
            cy + 24f * scale,
            paint
        )
    }

    private fun computeBeatEnergy(project: VideoProject, timeMs: Long): Float {
        val beats = project.audioTrack?.beatTimestampsMs ?: return 0f
        if (beats.isEmpty()) return 0f
        val audioDur = project.audioTrack.durationMs.coerceAtLeast(1L)
        val wrapped = timeMs % audioDur
        var minDelta = Long.MAX_VALUE
        for (b in beats) {
            val d = abs(wrapped - b)
            if (d < minDelta) minDelta = d
        }
        return if (minDelta <= 140L) (1f - minDelta / 140f).pow(2) else 0f
    }

    /**
     * Exact inverse projection from screen pixel (tapX, tapY) back to geographic (lat, lon)
     * accounting for camera center, zoom, 360° bearing, and 3D tilt perspective matrix.
     */
    fun screenToLatLon(
        project: VideoProject,
        timeMs: Long,
        manualCameraOverride: CameraState?,
        width: Float,
        height: Float,
        tapX: Float,
        tapY: Float
    ): Pair<Double, Double>? {
        if (width <= 1f || height <= 1f) return null
        val cam = computeCameraAt(project, timeMs, manualCameraOverride)
        val mapToScreen = buildMapToScreenMatrix(width, height, cam, camera3d, matrix3d)
        val inv = Matrix()
        if (!mapToScreen.invert(inv)) return null
        val pt = floatArrayOf(tapX, tapY)
        inv.mapPoints(pt)

        val pixelsPerWorldWidth = (maxOf(width, height) * 0.62) * 2.0.pow((cam.zoom - 1f).toDouble())
        val centerMx = lonToMercatorX(cam.lon)
        val centerMy = latToMercatorY(cam.lat)

        val mx = centerMx + (pt[0] - width * 0.5f) / pixelsPerWorldWidth
        val my = (centerMy + (pt[1] - height * 0.5f) / pixelsPerWorldWidth).coerceIn(0.02, 0.98)

        var lon = (mx - 0.5) * 360.0
        while (lon > 180.0) lon -= 360.0
        while (lon < -180.0) lon += 360.0
        val n = PI * (1.0 - 2.0 * my)
        val lat = Math.toDegrees(atan(sinh(n))).coerceIn(-82.0, 82.0)
        return lat to lon
    }

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t

    private fun applyEasingCurve(curve: EasingCurve, rawT: Float, transitionBase: Float): Float = when (curve) {
        EasingCurve.CINEMATIC_EASE -> transitionBase
        EasingCurve.SLOW_IN_FAST_OUT -> rawT * rawT * rawT
        EasingCurve.FAST_IN_SLOW_OUT -> 1f - (1f - rawT).pow(3)
        EasingCurve.LINEAR -> rawT
    }

    private fun easeInOutCubic(t: Float): Float =
        if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f

    private fun easeInOutQuint(t: Float): Float =
        if (t < 0.5f) 16f * t * t * t * t * t else 1f - (-2f * t + 2f).pow(5) / 2f

    private fun easeOutExpo(t: Float): Float =
        if (t >= 1f) 1f else 1f - 2f.pow(-10f * t)

    data class TileBounds(
        val minTx: Int,
        val maxTx: Int,
        val minTy: Int,
        val maxTy: Int,
        val tileZ: Int
    )

    companion object {
        internal fun lonToMercatorX(lon: Double): Double = (lon + 180.0) / 360.0

        internal fun latToMercatorY(lat: Double): Double {
            val clamped = lat.coerceIn(-85.0511, 85.0511)
            val rad = Math.toRadians(clamped)
            return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
        }

        fun buildMapToScreenMatrix(
            width: Float,
            height: Float,
            cam: CameraState,
            cam3d: Camera = Camera(),
            scratchMat: Matrix = Matrix()
        ): Matrix {
            val out = Matrix()
            val perspectiveScale = (maxOf(width, height) / 720f).coerceAtLeast(0.8f)
            if (cam.tiltDegrees > 1.0f) {
                val pivotX = width * 0.5f
                val pivotY = height * 0.56f
                cam3d.save()
                cam3d.setLocation(0f, 0f, -10f * perspectiveScale)
                cam3d.rotateX(cam.tiltDegrees.coerceIn(0f, 55f))
                cam3d.getMatrix(scratchMat)
                cam3d.restore()
                scratchMat.preTranslate(-pivotX, -pivotY)
                scratchMat.postTranslate(pivotX, pivotY)
                out.set(scratchMat)
            }
            if (abs(cam.bearing) > 0.05f) {
                out.preRotate(-cam.bearing, width * 0.5f, height * 0.5f)
            }
            return out
        }

        /**
         * Computes tile bounds covering the full screen even under 55° 3D tilt, 360° bearing,
         * and 4K/1080p aspect ratios by inverting [buildMapToScreenMatrix] across padded viewport points.
         */
        fun computeVisibleTileBounds(
            width: Float,
            height: Float,
            cam: CameraState,
            tileZ: Int,
            maxSpanPerAxis: Int = 28
        ): TileBounds {
            val n = 1 shl tileZ
            val pixelsPerWorldWidth = (maxOf(width, height) * 0.62) * 2.0.pow((cam.zoom - 1f).toDouble())
            val centerMx = lonToMercatorX(cam.lon)
            val centerMy = latToMercatorY(cam.lat)

            val padX = width * 0.08f
            val padY = height * 0.08f
            val tiltFlareX = 1.0 + sin(Math.toRadians(cam.tiltDegrees.coerceIn(0f, 55f).toDouble())) * 0.85
            val fallbackHalfW = (width * (0.55 * tiltFlareX + if (abs(cam.bearing) > 1f) 0.25 else 0.04)) / pixelsPerWorldWidth
            val fallbackHalfH = (height * (0.58 * tiltFlareX + if (abs(cam.bearing) > 1f) 0.25 else 0.04)) / pixelsPerWorldWidth

            var minPxX = (width * 0.5f) - (fallbackHalfW * pixelsPerWorldWidth).toFloat()
            var maxPxX = (width * 0.5f) + (fallbackHalfW * pixelsPerWorldWidth).toFloat()
            var minPxY = (height * 0.5f) - (fallbackHalfH * pixelsPerWorldWidth).toFloat()
            var maxPxY = (height * 0.5f) + (fallbackHalfH * pixelsPerWorldWidth).toFloat()

            val mat = buildMapToScreenMatrix(width, height, cam)
            val inv = Matrix()
            if (mat.invert(inv)) {
                val sampleXs = floatArrayOf(-padX, width * 0.25f, width * 0.5f, width * 0.75f, width + padX)
                val sampleYs = floatArrayOf(-padY, height * 0.25f, height * 0.5f, height * 0.75f, height + padY)
                val pt = FloatArray(2)
                var invMinX = Float.MAX_VALUE
                var invMaxX = -Float.MAX_VALUE
                var invMinY = Float.MAX_VALUE
                var invMaxY = -Float.MAX_VALUE
                val maxSaneRadius = maxOf(width, height) * 3.2f
                for (sy in sampleYs) {
                    for (sx in sampleXs) {
                        pt[0] = sx
                        pt[1] = sy
                        inv.mapPoints(pt)
                        val mxPx = pt[0].coerceIn(width * 0.5f - maxSaneRadius, width * 0.5f + maxSaneRadius)
                        val myPx = pt[1].coerceIn(height * 0.5f - maxSaneRadius, height * 0.5f + maxSaneRadius)
                        if (mxPx < invMinX) invMinX = mxPx
                        if (mxPx > invMaxX) invMaxX = mxPx
                        if (myPx < invMinY) invMinY = myPx
                        if (myPx > invMaxY) invMaxY = myPx
                    }
                }
                minPxX = minOf(minPxX, invMinX)
                maxPxX = maxOf(maxPxX, invMaxX)
                minPxY = minOf(minPxY, invMinY)
                maxPxY = maxOf(maxPxY, invMaxY)
            }

            val minMx = centerMx + (minPxX - width * 0.5f) / pixelsPerWorldWidth
            val maxMx = centerMx + (maxPxX - width * 0.5f) / pixelsPerWorldWidth
            val minMy = centerMy + (minPxY - height * 0.5f) / pixelsPerWorldWidth
            val maxMy = centerMy + (maxPxY - height * 0.5f) / pixelsPerWorldWidth

            val centerTx = floor(centerMx * n).toInt()
            val centerTy = floor(centerMy * n).toInt().coerceIn(0, n - 1)
            val halfMax = (maxSpanPerAxis / 2).coerceAtLeast(2)

            val rawMinTx = floor(minMx * n).toInt()
            val rawMaxTx = floor(maxMx * n).toInt()
            val rawMinTy = floor(minMy * n).toInt().coerceIn(0, n - 1)
            val rawMaxTy = floor(maxMy * n).toInt().coerceIn(0, n - 1)

            val minTx = maxOf(rawMinTx, centerTx - halfMax)
            val maxTx = minOf(rawMaxTx, centerTx + halfMax)
            val minTy = maxOf(rawMinTy, (centerTy - halfMax).coerceIn(0, n - 1))
            val maxTy = minOf(rawMaxTy, (centerTy + halfMax).coerceIn(0, n - 1))

            return TileBounds(
                minTx = minOf(minTx, maxTx),
                maxTx = maxOf(minTx, maxTx),
                minTy = minOf(minTy, maxTy),
                maxTy = maxOf(minTy, maxTy),
                tileZ = tileZ
            )
        }

        /**
         * Pure polygon ring unwrapper: eliminates horizontal/diagonal antimeridian & view-seam streak lines
         * by advancing longitude deltas continuously around [-180, +180] per edge and returning screen-space
         * X arrays for each copy overlapping the viewport.
         */
        fun unwrapContinuousGeoRing(
            pts: FloatArray,
            camLon: Double,
            centerMx: Double,
            pixelsPerWorldWidth: Double,
            viewportWidth: Float
        ): List<FloatArray> {
            val count = pts.size / 2
            if (count < 3) return emptyList()

            val unwrappedLons = DoubleArray(count)
            var minLon = pts[0].toDouble()
            var maxLon = minLon
            unwrappedLons[0] = minLon
            for (k in 1 until count) {
                var step = pts[k * 2].toDouble() - pts[(k - 1) * 2].toDouble()
                while (step > 180.0) step -= 360.0
                while (step < -180.0) step += 360.0
                val next = unwrappedLons[k - 1] + step
                unwrappedLons[k] = next
                if (next < minLon) minLon = next
                if (next > maxLon) maxLon = next
            }

            // Align ring centroid closest to active camera longitude
            val midLon = (minLon + maxLon) * 0.5
            var shiftDeg = 0.0
            while (midLon + shiftDeg - camLon > 180.0) shiftDeg -= 360.0
            while (midLon + shiftDeg - camLon < -180.0) shiftDeg += 360.0

            val marginPx = viewportWidth * 1.6f
            val minBoundPx = -marginPx
            val maxBoundPx = viewportWidth + marginPx
            val worldW = pixelsPerWorldWidth.toFloat()

            val baseXs = FloatArray(count) { idx ->
                val mx = (unwrappedLons[idx] + shiftDeg + 180.0) / 360.0
                viewportWidth * 0.5f + ((mx - centerMx) * pixelsPerWorldWidth).toFloat()
            }
            var rMinX = Float.MAX_VALUE
            var rMaxX = -Float.MAX_VALUE
            for (v in baseXs) {
                if (v < rMinX) rMinX = v
                if (v > rMaxX) rMaxX = v
            }

            val result = mutableListOf<FloatArray>()
            for (copy in -1..1) {
                val offset = copy * worldW
                if (rMaxX + offset >= minBoundPx && rMinX + offset <= maxBoundPx) {
                    if (copy == 0) {
                        result.add(baseXs)
                    } else {
                        result.add(FloatArray(count) { idx -> baseXs[idx] + offset })
                    }
                }
            }
            return result
        }

        private fun normalizeLonDeg(lon: Double): Double {
            var res = lon
            while (res > 180.0) res -= 360.0
            while (res < -180.0) res += 360.0
            return res
        }

        private fun unwrapLonNear(lon: Double, reference: Double): Double {
            var res = lon
            while (res - reference > 180.0) res -= 360.0
            while (res - reference < -180.0) res += 360.0
            return res
        }

        private fun catmullRomClamped(p0: Double, p1: Double, p2: Double, p3: Double, u: Double): Double {
            if (abs(p2 - p1) < 1e-7) return p1
            val u2 = u * u
            val u3 = u2 * u
            val raw = 0.5 * (
                (2.0 * p1) +
                    (-p0 + p2) * u +
                    (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * u2 +
                    (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * u3
                )
            val lo = minOf(p1, p2)
            val hi = maxOf(p1, p2)
            val margin = (hi - lo) * 0.12
            return raw.coerceIn(lo - margin, hi + margin)
        }

        /**
         * Smooths noisy touch pan/zoom samples with a 5-tap Gaussian filter (preserving start/end
         * anchors and unwrapping longitudes across +/-180°) and thins stationary hold duplicates.
         */
        fun smoothRecordedKeyframes(raw: List<CameraKeyframe>): List<CameraKeyframe> {
            if (raw.isEmpty()) return emptyList()
            val sorted = raw.sortedBy { it.timeMs }
            val t0 = sorted.first().timeMs
            val normalized = sorted.map { it.copy(timeMs = (it.timeMs - t0).coerceAtLeast(0L)) }
            if (normalized.size <= 2) return normalized

            val unwrappedLons = DoubleArray(normalized.size)
            unwrappedLons[0] = normalizeLonDeg(normalized[0].lon)
            for (i in 1 until normalized.size) {
                unwrappedLons[i] = unwrapLonNear(normalized[i].lon, unwrappedLons[i - 1])
            }

            val weights = doubleArrayOf(0.10, 0.22, 0.36, 0.22, 0.10)
            val smoothed = normalized.mapIndexed { idx, kf ->
                if (idx == 0 || idx == normalized.lastIndex) {
                    kf.copy(lon = normalizeLonDeg(kf.lon))
                } else {
                    var latSum = 0.0
                    var lonSum = 0.0
                    var zoomSum = 0.0
                    var tiltSum = 0.0
                    var wSum = 0.0
                    for (offset in -2..2) {
                        val sIdx = (idx + offset).coerceIn(0, normalized.lastIndex)
                        val w = weights[offset + 2]
                        val s = normalized[sIdx]
                        latSum += s.lat * w
                        lonSum += unwrappedLons[sIdx] * w
                        zoomSum += s.zoom.toDouble() * w
                        tiltSum += s.tiltDegrees.toDouble() * w
                        wSum += w
                    }
                    kf.copy(
                        lat = (latSum / wSum).coerceIn(-85.0, 85.0),
                        lon = normalizeLonDeg(lonSum / wSum),
                        zoom = (zoomSum / wSum).toFloat().coerceIn(1.2f, 17.5f),
                        tiltDegrees = (tiltSum / wSum).toFloat().coerceIn(0f, 55f)
                    )
                }
            }

            // Keep stationary start/end boundaries, thin dense redundant hold samples
            val compacted = ArrayList<CameraKeyframe>(smoothed.size)
            compacted.add(smoothed.first())
            for (i in 1 until smoothed.lastIndex) {
                val prev = compacted.last()
                val cur = smoothed[i]
                val next = smoothed[i + 1]
                val dLat = abs(cur.lat - prev.lat)
                val dLon = abs(unwrapLonNear(cur.lon, prev.lon) - prev.lon)
                val dZoom = abs(cur.zoom - prev.zoom)
                val nextMoving = abs(next.lat - cur.lat) > 0.0005 ||
                    abs(unwrapLonNear(next.lon, cur.lon) - cur.lon) > 0.0005 ||
                    abs(next.zoom - cur.zoom) > 0.015f
                val elapsed = cur.timeMs - prev.timeMs
                if (dLat > 0.0005 || dLon > 0.0005 || dZoom > 0.015f || nextMoving || elapsed >= 400L) {
                    compacted.add(cur)
                }
            }
            compacted.add(smoothed.last())
            return compacted
        }

        fun interpolateCameraKeyframes(
            keyframes: List<CameraKeyframe>,
            localTimeMs: Long,
            sceneDurationMs: Long
        ): CameraKeyframe {
            if (keyframes.isEmpty()) {
                return CameraKeyframe(0L, 23.8103, 90.4125, 6f)
            }
            if (keyframes.size == 1) {
                return keyframes.first()
            }
            val firstT = keyframes.first().timeMs
            val lastT = keyframes.last().timeMs
            val spanT = (lastT - firstT).coerceAtLeast(1L)
            val progress = (localTimeMs.toDouble() / sceneDurationMs.coerceAtLeast(1L)).coerceIn(0.0, 1.0)
            val targetT = firstT + progress * spanT

            var segIdx = 0
            var low = 0
            var high = keyframes.lastIndex
            while (low <= high) {
                val mid = (low + high) ushr 1
                if (keyframes[mid].timeMs <= targetT) {
                    segIdx = mid
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }
            if (segIdx >= keyframes.lastIndex) return keyframes.last()

            val k0 = keyframes[(segIdx - 1).coerceAtLeast(0)]
            val k1 = keyframes[segIdx]
            val k2 = keyframes[(segIdx + 1).coerceAtMost(keyframes.lastIndex)]
            val k3 = keyframes[(segIdx + 2).coerceAtMost(keyframes.lastIndex)]

            val dt = (k2.timeMs - k1.timeMs).toDouble().coerceAtLeast(1.0)
            val u = ((targetT - k1.timeMs) / dt).coerceIn(0.0, 1.0)

            val lon1 = normalizeLonDeg(k1.lon)
            val lon0 = unwrapLonNear(k0.lon, lon1)
            val lon2 = unwrapLonNear(k2.lon, lon1)
            val lon3 = unwrapLonNear(k3.lon, lon2)

            val b1 = k1.bearing.toDouble()
            val b0 = unwrapLonNear(k0.bearing.toDouble(), b1)
            val b2 = unwrapLonNear(k2.bearing.toDouble(), b1)
            val b3 = unwrapLonNear(k3.bearing.toDouble(), b2)

            return CameraKeyframe(
                timeMs = targetT.toLong(),
                lat = catmullRomClamped(k0.lat, k1.lat, k2.lat, k3.lat, u).coerceIn(-85.0, 85.0),
                lon = normalizeLonDeg(catmullRomClamped(lon0, lon1, lon2, lon3, u)),
                zoom = catmullRomClamped(
                    k0.zoom.toDouble(), k1.zoom.toDouble(), k2.zoom.toDouble(), k3.zoom.toDouble(), u
                ).toFloat().coerceIn(1.2f, 17.5f),
                bearing = catmullRomClamped(b0, b1, b2, b3, u).toFloat(),
                tiltDegrees = catmullRomClamped(
                    k0.tiltDegrees.toDouble(), k1.tiltDegrees.toDouble(),
                    k2.tiltDegrees.toDouble(), k3.tiltDegrees.toDouble(), u
                ).toFloat().coerceIn(0f, 55f)
            )
        }

        /**
         * Determines when a circular photo pop-up pin begins bouncing into frame (0f..0.85f).
         */
        fun computePhotoPinStartFraction(
            index: Int,
            totalCount: Int,
            popOrder: PhotoPinPopOrder,
            customAppearFraction: Float? = null
        ): Float {
            if (customAppearFraction != null) return customAppearFraction.coerceIn(0f, 0.85f)
            if (popOrder == PhotoPinPopOrder.SIMULTANEOUS || totalCount <= 1) return 0.04f
            val span = 0.56f
            return (0.04f + (index.toFloat() / (totalCount - 1).coerceAtLeast(1)) * span).coerceIn(0f, 0.80f)
        }

        /**
         * Computes elastic spring pop-out scale (overshoots slightly past 1.0 before settling)
         * so photo bubbles bounce crisply onto the map like GeoLayers / documentary animations.
         */
        fun computePhotoPinPopScale(
            sceneProgress: Float,
            startFraction: Float,
            popWindow: Float = 0.16f
        ): Float {
            if (sceneProgress <= startFraction) return 0f
            val t = ((sceneProgress - startFraction) / popWindow.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            if (t >= 1f) return 1f
            // Classic easeOutBack spring overshoot curve
            val c1 = 1.70158f
            val c3 = c1 + 1f
            val u = t - 1f
            return (1f + c3 * u * u * u + c1 * u * u).coerceIn(0f, 1.25f)
        }
    }
}
