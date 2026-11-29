package com.example.engine

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.WorldAtlasData
import com.example.model.AnimationScene
import com.example.model.GpsPoint
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Renders REAL public Slippy Map Tiles (Satellite, Dark Matter, OSM Street, Terrain Topo)
 * blended seamlessly with GeoLayers-3 vector highlights, country polygon glows,
 * animated flight arcs, title cards, blank pauses, and HUD telemetry.
 */
class MapCanvasRenderer(private val tileEngine: RealMapTileEngine? = null) {

    data class CameraState(
        val lat: Double,
        val lon: Double,
        val zoom: Float,
        val bearing: Float,
        val activeSceneIndex: Int,
        val sceneProgress: Float,
        val beatEnergy: Float
    )

    private val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val landFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val landGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val routeGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
    }

    private val reusablePath = Path()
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
            return CameraState(23.8103, 90.4125, 6.5f, 0f, 0, 0f, beatEnergy)
        }

        val (idx, active, localTimeMs) = findSceneAt(project, timeMs)
        if (active == null) {
            return CameraState(23.8103, 90.4125, 6.5f, 0f, 0, 0f, beatEnergy)
        }

        val prev = if (idx > 0) {
            // Find most recent non-blank scene before idx
            scenes.subList(0, idx).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE } ?: active
        } else {
            active.copy(zoom = (active.zoom - 3.5f).coerceAtLeast(2.0f))
        }

        val sceneProgress = (localTimeMs.toFloat() / active.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val transDur = active.transitionMs.coerceIn(250L, active.durationMs)
        val rawTransT = (localTimeMs.toFloat() / transDur).coerceIn(0f, 1f)

        val easedT = when (active.transition) {
            TransitionStyle.BEAT_SNAP -> easeOutExpo(rawTransT)
            TransitionStyle.SMOOTH_GLIDE -> easeInOutCubic(rawTransT)
            TransitionStyle.CINEMATIC_ARC, TransitionStyle.ORBIT_SWEEP -> easeInOutQuint(rawTransT)
        }

        val lat = lerp(prev.lat, active.lat, easedT.toDouble())
        val lon = lerp(prev.lon, active.lon, easedT.toDouble())

        val distKm = InAppDecisionEngine.haversineKm(prev.lat, prev.lon, active.lat, active.lon)
        val dipDepth = when {
            active.sceneType == SceneType.BLANK_PAUSE || active.sceneType == SceneType.TEXT_TITLE_CARD -> 0f
            active.transition == TransitionStyle.CINEMATIC_ARC ->
                (ln(distKm.coerceAtLeast(10.0)) * 0.75).toFloat().coerceIn(0.4f, 5.5f)
            active.transition == TransitionStyle.BEAT_SNAP -> 1.4f
            else -> 0.4f
        }
        val arcDip = sin(easedT * PI).toFloat() * dipDepth
        val baseZoom = lerp(prev.zoom.toDouble(), active.zoom.toDouble(), easedT.toDouble()).toFloat()
        val slowPushZoom = if (active.sceneType != SceneType.BLANK_PAUSE) sceneProgress * 0.45f else 0f
        val beatZoomKick = if (project.showBeatPulse) beatEnergy * 0.25f else 0f
        val zoom = (baseZoom - arcDip + slowPushZoom + beatZoomKick).coerceIn(1.2f, 17.5f)

        val orbitExtra = if (active.sceneType == SceneType.ORBIT_360) {
            sceneProgress * 360f
        } else if (active.transition == TransitionStyle.ORBIT_SWEEP) {
            sceneProgress * 35f
        } else {
            0f
        }
        val bearing = lerp(prev.bearing.toDouble(), active.bearing.toDouble(), easedT.toDouble()).toFloat() + orbitExtra

        return CameraState(lat, lon, zoom, bearing, idx, sceneProgress, beatEnergy)
    }

    fun renderFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: VideoProject,
        timeMs: Long,
        manualCameraOverride: CameraState? = null,
        isExportMode: Boolean = false
    ) {
        val (sceneIdx, activeScene, localTimeMs) = findSceneAt(project, timeMs)
        val activeStyle = activeScene?.mapStyleOverride ?: project.mapStyle

        // Handle BLANK_PAUSE ("কিছু দেখাবে না") cleanly!
        if (manualCameraOverride == null && activeScene?.sceneType == SceneType.BLANK_PAUSE) {
            canvas.drawColor(0xFF000000.toInt())
            if (!isExportMode) {
                // In studio preview only, show a subtle non-exported guide text so editor knows why screen is blank
                monoPaint.textSize = 18f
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
        if (abs(cam.bearing) > 0.05f) {
            canvas.rotate(-cam.bearing, width * 0.5f, height * 0.5f)
        }

        // 2. Vector Continents Base (Instant zero-latency underlay when offline or before tiles load)
        drawVectorBaseLayer(canvas, activeStyle, cam, ::projectX, ::projectY)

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

        // 5. Country Highlight Polygon Glow (for COUNTRY_HIGHLIGHT scenes!)
        if (activeScene?.sceneType == SceneType.COUNTRY_HIGHLIGHT) {
            val cName = activeScene.highlightCountry ?: activeScene.placeName
            WorldAtlasData.countryHighlights[cName]?.let { poly ->
                drawCountryHighlight(canvas, poly, activeStyle.accentHex, cam.sceneProgress, ::projectX, ::projectY)
            }
        }

        // 6. Live GPS Breadcrumb Path
        if (project.gpsTrack.size >= 2) {
            drawGpsTrack(canvas, project.gpsTrack, ::projectX, ::projectY)
        }

        // 7. Animated Route Arc (for ROUTE_JOURNEY or multi-scene continuity)
        if (project.routeStyle != RouteStyle.NONE && sceneIdx > 0 && activeScene?.sceneType == SceneType.ROUTE_JOURNEY) {
            val prevScene = project.scenes.subList(0, sceneIdx)
                .lastOrNull { it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD }
            if (prevScene != null) {
                val transProgress = (localTimeMs.toFloat() / activeScene.transitionMs.coerceAtLeast(300L)).coerceIn(0f, 1f)
                drawSingleAnimatedRoute(
                    canvas = canvas,
                    style = activeStyle,
                    routeStyle = project.routeStyle,
                    from = prevScene,
                    to = activeScene,
                    progress = transProgress,
                    timeMs = timeMs,
                    beatEnergy = cam.beatEnergy,
                    projectX = ::projectX,
                    projectY = ::projectY
                )
            }
        }

        // 8. Active Destination Pin & GeoLayers Callout
        if (activeScene != null && activeScene.sceneType != SceneType.TEXT_TITLE_CARD) {
            val appear = (localTimeMs / 450f).coerceIn(0f, 1f)
            drawScenePinAndLabel(
                canvas = canvas,
                style = activeStyle,
                scene = activeScene,
                appearProgress = appear,
                timeMs = timeMs,
                beatEnergy = cam.beatEnergy,
                projectX = ::projectX,
                projectY = ::projectY
            )
        }

        canvas.restore()

        // 9. Title Card Overlay (for TEXT_TITLE_CARD scenes)
        if (manualCameraOverride == null && activeScene?.sceneType == SceneType.TEXT_TITLE_CARD) {
            drawTitleCardOverlay(canvas, width, height, activeStyle, activeScene, localTimeMs)
        }

        // 10. Beat-Reactive Edge Pulse
        if (project.showBeatPulse && cam.beatEnergy > 0.05f) {
            strokePaint.color = (activeStyle.accentHex and 0x00FFFFFF) or ((cam.beatEnergy * 95).toInt() shl 24)
            strokePaint.strokeWidth = 6f + cam.beatEnergy * 8f
            canvas.drawRect(0f, 0f, width, height, strokePaint)
        }

        // 11. GeoLayers Pro HUD Overlay
        drawHudOverlay(canvas, width, height, project, activeStyle, cam, timeMs)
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
        val tileZ = floor(cam.zoom.toDouble()).toInt().coerceIn(1, 17)
        val n = 1 shl tileZ

        // Determine visible world bounds (with extra margin when rotated)
        val margin = if (abs(cam.bearing) > 1f) 0.35 else 0.05
        val halfWFrac = (width * (0.5 + margin)) / pixelsPerWorldWidth
        val halfHFrac = (height * (0.5 + margin)) / pixelsPerWorldWidth

        val minTx = floor((centerMx - halfWFrac) * n).toInt()
        val maxTx = floor((centerMx + halfWFrac) * n).toInt()
        val minTy = floor((centerMy - halfHFrac) * n).toInt().coerceIn(0, n - 1)
        val maxTy = floor((centerMy + halfHFrac) * n).toInt().coerceIn(0, n - 1)

        // Guard tile loop bounds
        if ((maxTx - minTx) > 16 || (maxTy - minTy) > 16) return

        for (tx in minTx..maxTx) {
            for (ty in minTy..maxTy) {
                val leftFrac = tx.toDouble() / n
                val topFrac = ty.toDouble() / n
                val rightFrac = (tx + 1).toDouble() / n
                val bottomFrac = (ty + 1).toDouble() / n

                val screenL = (width * 0.5 + (leftFrac - centerMx) * pixelsPerWorldWidth).toFloat()
                val screenT = (height * 0.5 + (topFrac - centerMy) * pixelsPerWorldWidth).toFloat()
                val screenR = (width * 0.5 + (rightFrac - centerMx) * pixelsPerWorldWidth).toFloat()
                val screenB = (height * 0.5 + (bottomFrac - centerMy) * pixelsPerWorldWidth).toFloat()
                dstRect.set(screenL - 0.5f, screenT - 0.5f, screenR + 0.5f, screenB + 0.5f)

                val wrappedTx = ((tx % n) + n) % n
                drawSingleTileLookup(canvas, engine.getTileOrParent(style, tileZ, wrappedTx, ty, false), tileZ, wrappedTx, ty)

                if (style == MapStyle.SATELLITE_HYBRID) {
                    drawSingleTileLookup(canvas, engine.getTileOrParent(style, tileZ, wrappedTx, ty, true), tileZ, wrappedTx, ty)
                }
            }
        }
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
        style: MapStyle,
        cam: CameraState,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        landFillPaint.color = style.landFillHex
        landGlowPaint.color = style.landStrokeHex
        landGlowPaint.strokeWidth = 1.4f

        for (poly in WorldAtlasData.landPolygons) {
            reusablePath.reset()
            val pts = poly.points
            if (pts.size < 4) continue
            for (idx in pts.indices step 2) {
                val px = projectX(pts[idx].toDouble())
                val py = projectY(pts[idx + 1].toDouble())
                if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
            }
            reusablePath.close()
            canvas.drawPath(reusablePath, landFillPaint)
            canvas.drawPath(reusablePath, landGlowPaint)
        }
    }

    private fun drawCountryHighlight(
        canvas: Canvas,
        pts: FloatArray,
        accentHex: Int,
        progress: Float,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        reusablePath.reset()
        for (idx in pts.indices step 2) {
            val px = projectX(pts[idx].toDouble())
            val py = projectY(pts[idx + 1].toDouble())
            if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
        }
        reusablePath.close()

        val pulseAlpha = (45 + (sin(progress * PI * 4) * 20).toInt()).coerceIn(25, 85)
        fillPaint.color = (accentHex and 0x00FFFFFF) or (pulseAlpha shl 24)
        canvas.drawPath(reusablePath, fillPaint)

        strokePaint.color = accentHex
        strokePaint.strokeWidth = 4.2f
        canvas.drawPath(reusablePath, strokePaint)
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
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        reusablePath.reset()
        points.forEachIndexed { idx, pt ->
            val x = projectX(pt.lon)
            val y = projectY(pt.lat)
            if (idx == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
        }
        routeGlowPaint.color = 0x5500E676
        routeGlowPaint.strokeWidth = 10f
        canvas.drawPath(reusablePath, routeGlowPaint)

        routePaint.color = 0xFF00E676.toInt()
        routePaint.strokeWidth = 4f
        routePaint.pathEffect = null
        canvas.drawPath(reusablePath, routePaint)

        val last = points.last()
        fillPaint.color = 0xFF00E676.toInt()
        canvas.drawCircle(projectX(last.lon), projectY(last.lat), 8f, fillPaint)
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
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        if (progress <= 0.01f) return
        val x1 = projectX(from.lon)
        val y1 = projectY(from.lat)
        val x2 = projectX(to.lon)
        val y2 = projectY(to.lat)

        val midX = (x1 + x2) * 0.5f
        val midY = (y1 + y2) * 0.5f
        val distPx = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
        val curveLift = (distPx * 0.22f).coerceIn(18f, 180f)
        val ctrlX = midX
        val ctrlY = midY - curveLift

        reusablePath.reset()
        val steps = 36
        val activeSteps = (steps * progress).toInt().coerceAtLeast(1)
        var headX = x1
        var headY = y1

        for (s in 0..activeSteps) {
            val t = s.toFloat() / steps
            val inv = 1f - t
            val px = inv * inv * x1 + 2f * inv * t * ctrlX + t * t * x2
            val py = inv * inv * y1 + 2f * inv * t * ctrlY + t * t * y2
            if (s == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
            headX = px
            headY = py
        }

        routeGlowPaint.color = (style.routeHex and 0x00FFFFFF) or ((90 + beatEnergy * 90).toInt() shl 24)
        routeGlowPaint.strokeWidth = 10f + beatEnergy * 5f
        canvas.drawPath(reusablePath, routeGlowPaint)

        routePaint.color = style.routeHex
        routePaint.strokeWidth = 4.5f
        routePaint.pathEffect = if (routeStyle == RouteStyle.DASHED_TELEMETRY) {
            DashPathEffect(floatArrayOf(16f, 10f), -(timeMs / 20f))
        } else null
        canvas.drawPath(reusablePath, routePaint)
        routePaint.pathEffect = null

        if (progress < 0.99f) {
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(headX, headY, 6.5f + beatEnergy * 3f, fillPaint)
            fillPaint.color = (style.routeHex and 0x00FFFFFF) or 0x66000000
            canvas.drawCircle(headX, headY, 13f + beatEnergy * 6f, fillPaint)
        }
    }

    private fun drawScenePinAndLabel(
        canvas: Canvas,
        style: MapStyle,
        scene: AnimationScene,
        appearProgress: Float,
        timeMs: Long,
        beatEnergy: Float,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        val x = projectX(scene.lon)
        val y = projectY(scene.lat)
        val pulseRadius = 18f + ((timeMs % 1200L) / 1200f) * 24f + beatEnergy * 10f

        strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((190 * appearProgress).toInt() shl 24)
        strokePaint.strokeWidth = 2.6f
        when (scene.markerStyle) {
            MarkerStyle.PULSE_PIN, MarkerStyle.RADAR_RING -> {
                canvas.drawCircle(x, y, pulseRadius, strokePaint)
                canvas.drawCircle(x, y, pulseRadius * 0.55f, strokePaint)
            }
            MarkerStyle.TARGET_RETICLE -> {
                val r = 20f + beatEnergy * 6f
                canvas.drawCircle(x, y, r, strokePaint)
                canvas.drawLine(x - r - 8f, y, x - r + 5f, y, strokePaint)
                canvas.drawLine(x + r - 5f, y, x + r + 8f, y, strokePaint)
                canvas.drawLine(x, y - r - 8f, x, y - r + 5f, strokePaint)
                canvas.drawLine(x, y + r - 5f, x, y + r + 8f, strokePaint)
            }
            MarkerStyle.BADGE_FLAG -> {
                canvas.drawLine(x, y, x, y - 26f, strokePaint)
            }
        }

        fillPaint.color = style.accentHex
        canvas.drawCircle(x, y, 7.5f * appearProgress, fillPaint)
        fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(x, y, 3.2f * appearProgress, fillPaint)

        textPaint.textSize = 24f
        monoPaint.textSize = 15f
        val title = scene.placeName
        val sub = scene.subtitle.ifBlank { "${"%.2f".format(scene.lat)}°, ${"%.2f".format(scene.lon)}°" }
        val titleW = textPaint.measureText(title)
        val subW = monoPaint.measureText(sub)
        val boxW = maxOf(titleW, subW) + 28f
        val boxH = 54f
        val boxLeft = x + 16f
        val boxTop = y - 62f

        fillPaint.color = style.labelBgHex
        fillPaint.alpha = (230 * appearProgress).toInt()
        val rect = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)
        canvas.drawRoundRect(rect, 12f, 12f, fillPaint)
        fillPaint.alpha = 255

        strokePaint.color = style.accentHex
        strokePaint.strokeWidth = 1.8f
        canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

        textPaint.color = style.labelTextHex
        canvas.drawText(title, boxLeft + 14f, boxTop + 26f, textPaint)

        monoPaint.color = style.accentHex
        canvas.drawText(sub, boxLeft + 14f, boxTop + 45f, monoPaint)
    }

    private fun drawTitleCardOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: MapStyle,
        scene: AnimationScene,
        localTimeMs: Long
    ) {
        val fade = (localTimeMs / 400f).coerceIn(0f, 1f)
        fillPaint.color = (0xCC070B12.toInt())
        canvas.drawRect(0f, 0f, width, height, fillPaint)

        textPaint.textSize = (width * 0.045f).coerceIn(28f, 52f)
        textPaint.color = style.labelTextHex
        textPaint.alpha = (255 * fade).toInt()
        val tw = textPaint.measureText(scene.placeName)
        canvas.drawText(scene.placeName, (width - tw) * 0.5f, height * 0.48f, textPaint)
        textPaint.alpha = 255

        if (scene.subtitle.isNotBlank()) {
            monoPaint.textSize = (width * 0.022f).coerceIn(15f, 24f)
            monoPaint.color = style.accentHex
            monoPaint.alpha = (255 * fade).toInt()
            val sw = monoPaint.measureText(scene.subtitle)
            canvas.drawText(scene.subtitle, (width - sw) * 0.5f, height * 0.56f, monoPaint)
            monoPaint.alpha = 255
        }
    }

    private fun drawHudOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: VideoProject,
        style: MapStyle,
        cam: CameraState,
        timeMs: Long
    ) {
        if (project.showCoordinatesHud) {
            val latDir = if (cam.lat >= 0) "N" else "S"
            val lonDir = if (cam.lon >= 0) "E" else "W"
            val hudText = "${"%.3f".format(abs(cam.lat))}°$latDir  ${"%.3f".format(abs(cam.lon))}°$lonDir  •  Z${"%.1f".format(cam.zoom)}"
            monoPaint.textSize = 15f
            val w = monoPaint.measureText(hudText) + 22f
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(RectF(16f, height - 44f, 16f + w, height - 14f), 8f, 8f, fillPaint)
            monoPaint.color = style.accentHex
            canvas.drawText(hudText, 27f, height - 24f, monoPaint)

            val tc = "${formatDurationHms(timeMs)} / ${formatDurationHms(project.totalDurationMs)}"
            val tcW = monoPaint.measureText(tc) + 22f
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(RectF(width - tcW - 16f, height - 44f, width - 16f, height - 14f), 8f, 8f, fillPaint)
            monoPaint.color = style.labelTextHex
            canvas.drawText(tc, width - tcW - 5f, height - 24f, monoPaint)
        }

        if (project.showCompass) {
            val cx = width - 40f
            val cy = 42f
            fillPaint.color = style.labelBgHex
            canvas.drawCircle(cx, cy, 20f, fillPaint)
            strokePaint.color = style.accentHex
            strokePaint.strokeWidth = 1.6f
            canvas.drawCircle(cx, cy, 20f, strokePaint)

            canvas.save()
            canvas.rotate(-cam.bearing, cx, cy)
            fillPaint.color = 0xFFFF4D6D.toInt()
            val northPath = Path().apply {
                moveTo(cx, cy - 13f)
                lineTo(cx - 4.5f, cy + 2f)
                lineTo(cx + 4.5f, cy + 2f)
                close()
            }
            canvas.drawPath(northPath, fillPaint)
            fillPaint.color = style.labelTextHex
            val southPath = Path().apply {
                moveTo(cx, cy + 13f)
                lineTo(cx - 4.5f, cy + 2f)
                lineTo(cx + 4.5f, cy + 2f)
                close()
            }
            canvas.drawPath(southPath, fillPaint)
            canvas.restore()
        }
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

    private fun lonToMercatorX(lon: Double): Double = (lon + 180.0) / 360.0

    private fun latToMercatorY(lat: Double): Double {
        val clamped = lat.coerceIn(-85.0511, 85.0511)
        val rad = Math.toRadians(clamped)
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
    }

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t

    private fun easeInOutCubic(t: Float): Float =
        if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f

    private fun easeInOutQuint(t: Float): Float =
        if (t < 0.5f) 16f * t * t * t * t * t else 1f - (-2f * t + 2f).pow(5) / 2f

    private fun easeOutExpo(t: Float): Float =
        if (t >= 1f) 1f else 1f - 2f.pow(-10f * t)
}
