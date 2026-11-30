package com.example.engine

import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.WorldAtlasData
import com.example.model.AnimationScene
import com.example.model.EasingCurve
import com.example.model.GpsPoint
import com.example.model.MapStyle
import com.example.model.MarchingUnitLayer
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.TransitionStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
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
class MapCanvasRenderer(private val tileEngine: RealMapTileEngine? = null) {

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
            return CameraState(23.8103, 90.4125, 6.5f, 0f, 18f, 0, 0f, beatEnergy)
        }

        val (idx, active, localTimeMs) = findSceneAt(project, timeMs)
        if (active == null) {
            return CameraState(23.8103, 90.4125, 6.5f, 0f, 18f, 0, 0f, beatEnergy)
        }

        val prev = if (idx > 0) {
            scenes.subList(0, idx).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE } ?: active
        } else {
            active.copy(zoom = (active.zoom - 3.5f).coerceAtLeast(2.0f), tiltDegrees = 0f)
        }

        val sceneProgress = (localTimeMs.toFloat() / active.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val transDur = active.transitionMs.coerceIn(250L, active.durationMs)
        val rawTransT = (localTimeMs.toFloat() / transDur).coerceIn(0f, 1f)

        val transitionBase = when (active.transition) {
            TransitionStyle.BEAT_SNAP -> easeOutExpo(rawTransT)
            TransitionStyle.SMOOTH_GLIDE -> easeInOutCubic(rawTransT)
            TransitionStyle.CINEMATIC_ARC, TransitionStyle.ORBIT_SWEEP -> easeInOutQuint(rawTransT)
        }
        val rawEased = applyEasingCurve(active.easingCurve, rawTransT, transitionBase)
        // If emerging from the origin map, linger slightly near origin while squad rises up, then pan smoothly
        val easedT = if (active.emergeOriginFromMap && active.sceneType == SceneType.ROUTE_JOURNEY) {
            if (rawTransT < 0.24f) {
                easeInOutCubic(rawTransT / 0.24f) * 0.08f
            } else {
                0.08f + easeInOutCubic(((rawTransT - 0.24f) / 0.76f).coerceIn(0f, 1f)) * 0.92f
            }
        } else {
            rawEased
        }

        val lat: Double
        val lon: Double
        val wpLat = active.waypointLat
        val wpLon = active.waypointLon
        if (active.vehicleType == VehicleType.MISSILE && wpLat != null && wpLon != null && active.sceneType == SceneType.ROUTE_JOURNEY) {
            val flightT = (rawTransT / 0.76f).coerceIn(0f, 1f)
            if (flightT < 0.5f) {
                val subT = easeInOutCubic(flightT * 2f)
                lat = lerp(prev.lat, wpLat, subT.toDouble())
                lon = lerpShortestLon(prev.lon, wpLon, subT.toDouble())
            } else {
                val subT = easeInOutCubic(((flightT - 0.5f) * 2f).coerceIn(0f, 1f))
                lat = lerp(wpLat, active.lat, subT.toDouble())
                lon = lerpShortestLon(wpLon, active.lon, subT.toDouble())
            }
        } else {
            lat = lerp(prev.lat, active.lat, easedT.toDouble())
            lon = lerpShortestLon(prev.lon, active.lon, easedT.toDouble())
        }

        val distKm = InAppDecisionEngine.haversineKm(prev.lat, prev.lon, active.lat, active.lon)
        val dipDepth = when {
            active.sceneType == SceneType.BLANK_PAUSE || active.sceneType == SceneType.TEXT_TITLE_CARD -> 0f
            active.vehicleType == VehicleType.MISSILE -> 3.8f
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
        val tilt = lerp(prev.tiltDegrees.toDouble(), active.tiltDegrees.toDouble(), easedT.toDouble())
            .toFloat()
            .coerceIn(0f, 55f)

        // Micro camera shake during missile detonation impact
        val impactShake = if ((active.impactCraterFire || active.vehicleType == VehicleType.MISSILE) && rawTransT in 0.76f..0.90f) {
            sin((timeMs / 28.0)).toFloat() * 0.45f * (1f - (rawTransT - 0.76f) / 0.14f)
        } else 0f

        return CameraState(lat + impactShake, lon + impactShake, zoom, bearing, tilt, idx, sceneProgress, beatEnergy)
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
        // 3D Perspective Camera Tilt (GeoLayers-3 Horizon Depth!)
        if (cam.tiltDegrees > 1.0f) {
            val pivotX = width * 0.5f
            val pivotY = height * 0.56f
            camera3d.save()
            camera3d.setLocation(0f, 0f, -14f)
            camera3d.rotateX(cam.tiltDegrees.coerceIn(0f, 55f))
            camera3d.getMatrix(matrix3d)
            camera3d.restore()
            matrix3d.preTranslate(-pivotX, -pivotY)
            matrix3d.postTranslate(pivotX, pivotY)
            canvas.concat(matrix3d)
        }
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

        // 5. Country Highlight Polygon Glow + Animated Border Reveal (All 200+ Countries, Multi-Color & Compare!)
        if (activeScene != null) {
            val drawHighlight = activeScene.sceneType == SceneType.COUNTRY_HIGHLIGHT ||
                activeScene.highlightCountry != null ||
                activeScene.extraHighlightCountries.isNotEmpty()
            if (drawHighlight) {
                activeScene.extraHighlightCountries.forEach { layer ->
                    WorldAtlasData.findCountryHighlight(layer.countryName)?.let { poly ->
                        drawCountryHighlight(
                            canvas = canvas,
                            pts = poly,
                            accentHex = layer.colorHex,
                            progress = cam.sceneProgress,
                            slowDraw = activeScene.borderDrawSpeedSlow,
                            projectX = ::projectX,
                            projectY = ::projectY
                        )
                    }
                }
                val primaryName = activeScene.highlightCountry
                    ?: if (activeScene.sceneType == SceneType.COUNTRY_HIGHLIGHT) activeScene.placeName else null
                if (primaryName != null && activeScene.extraHighlightCountries.none { it.countryName.equals(primaryName, ignoreCase = true) }) {
                    WorldAtlasData.findCountryHighlight(primaryName)?.let { poly ->
                        val cHex = activeScene.borderColorHex ?: activeScene.accentColorHex
                        drawCountryHighlight(
                            canvas = canvas,
                            pts = poly,
                            accentHex = cHex,
                            progress = cam.sceneProgress,
                            slowDraw = activeScene.borderDrawSpeedSlow,
                            projectX = ::projectX,
                            projectY = ::projectY
                        )
                    }
                }
            }
        }

        // 6. Live GPS Breadcrumb Path
        if (project.gpsTrack.size >= 2) {
            drawGpsTrack(canvas, project.gpsTrack, ::projectX, ::projectY)
        }

        // 7. Animated Route Arc + Moving Vehicle / Marching Squad + Distance Info
        var legDistanceKm: Double? = null
        if (project.routeStyle != RouteStyle.NONE && sceneIdx > 0 && activeScene?.sceneType == SceneType.ROUTE_JOURNEY) {
            val prevScene = project.scenes.subList(0, sceneIdx)
                .lastOrNull { it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD }
            if (prevScene != null) {
                legDistanceKm = InAppDecisionEngine.haversineKm(prevScene.lat, prevScene.lon, activeScene.lat, activeScene.lon)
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
                    pixelsPerWorldWidth = pixelsPerWorldWidth,
                    centerMx = centerMx,
                    width = width,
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
                projectX = ::projectX,
                projectY = ::projectY
            )
        }

        // 8. Active Destination Pin & GeoLayers Callout (skip midpoint pin if dual overview has country labels)
        if (activeScene != null && activeScene.sceneType != SceneType.TEXT_TITLE_CARD && activeScene.dualMarchUnits.isEmpty()) {
            if (activeScene.impactCraterFire && (sceneIdx == 0 || activeScene.sceneType != SceneType.ROUTE_JOURNEY)) {
                val impactT = ((cam.sceneProgress - 0.25f) / 0.35f).coerceIn(0f, 1f)
                if (impactT > 0.01f) {
                    drawImpactCraterAndFire(
                        canvas = canvas,
                        x = projectX(activeScene.lon),
                        y = projectY(activeScene.lat),
                        impactT = impactT,
                        timeMs = timeMs
                    )
                }
            }
            val appear = (localTimeMs / 450f).coerceIn(0f, 1f)
            drawScenePinAndLabel(
                canvas = canvas,
                style = activeStyle,
                scene = activeScene,
                appearProgress = appear,
                timeMs = timeMs,
                beatEnergy = cam.beatEnergy,
                legDistanceKm = legDistanceKm,
                projectX = ::projectX,
                projectY = ::projectY
            )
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
        slowDraw: Boolean = false,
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

        val revealWindow = if (slowDraw) 0.78f else 0.38f
        val revealT = (progress / revealWindow).coerceIn(0f, 1f)
        val fillFade = ((progress - 0.1f) / 0.35f).coerceIn(0f, 1f)
        val pulseAlpha = ((52 + (sin(progress * PI * 4) * 20).toInt()) * fillFade).toInt().coerceIn(0, 95)
        if (pulseAlpha > 0) {
            fillPaint.color = (accentHex and 0x00FFFFFF) or (pulseAlpha shl 24)
            canvas.drawPath(reusablePath, fillPaint)
        }

        // Animated progressive border/underline draw via PathMeasure
        pathMeasure.setPath(reusablePath, false)
        partialPath.reset()
        val drawDist = pathMeasure.length * revealT
        pathMeasure.getSegment(0f, drawDist, partialPath, true)

        strokePaint.color = (accentHex and 0x00FFFFFF) or 0x66000000
        strokePaint.strokeWidth = 11f
        canvas.drawPath(partialPath, strokePaint)

        strokePaint.color = accentHex
        strokePaint.strokeWidth = 4.6f
        canvas.drawPath(partialPath, strokePaint)

        // Glowing pen-tip dot while drawing the country border
        if (revealT in 0.02f..0.99f && pathMeasure.length > 0f) {
            val pos = FloatArray(2)
            pathMeasure.getPosTan(drawDist, pos, null)
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(pos[0], pos[1], 5.5f, fillPaint)
            fillPaint.color = (accentHex and 0x00FFFFFF) or 0x88000000.toInt()
            canvas.drawCircle(pos[0], pos[1], 11f, fillPaint)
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
        pixelsPerWorldWidth: Double,
        centerMx: Double,
        width: Float,
        projectY: (Double) -> Float
    ) {
        if (progress <= 0.01f) return
        val x1 = projectWrappedX(from.lon, centerMx, pixelsPerWorldWidth, width)
        val y1 = projectY(from.lat)
        val targetDeltaX = shortestLonDeltaNorm(from.lon, to.lon) * pixelsPerWorldWidth
        val x2 = x1 + targetDeltaX.toFloat()
        val y2 = projectY(to.lat)

        val isMissile = to.vehicleType == VehicleType.MISSILE
        val isGroundMarch = to.vehicleType == VehicleType.ARMY || to.vehicleType == VehicleType.PEOPLE
        val emergeMode = (to.emergeOriginFromMap || isGroundMarch) && !isMissile

        val riseT = if (emergeMode) (progress / 0.24f).coerceIn(0f, 1f) else 1f
        val rawAdvanceT = when {
            isMissile -> (progress / 0.76f).coerceIn(0f, 1f)
            emergeMode -> ((progress - 0.18f) / 0.82f).coerceIn(0f, 1f)
            else -> progress
        }
        // Safe Zone Stop for marching squads: halt at 78% standoff BEFORE entering destination country!
        val safeCap = if (isGroundMarch) 0.78f else 1.0f
        val walkT = (rawAdvanceT * safeCap).coerceIn(0f, safeCap)

        // Expanding spawn portal ring on the origin country map while squad rises up
        if (emergeMode && progress < 0.36f) {
            drawMapEmergePortal(canvas, x1, y1, to.borderColorHex ?: style.accentHex, riseT)
        }

        val midX = (x1 + x2) * 0.5f
        val midY = (y1 + y2) * 0.5f
        val distPx = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
        val isAerial = to.vehicleType == VehicleType.AIRPLANE || to.vehicleType == VehicleType.DRONE || isMissile
        val curveLift = when {
            isMissile -> (distPx * 0.42f).coerceIn(48f, 320f)
            isAerial -> (distPx * 0.25f).coerceIn(22f, 200f)
            isGroundMarch -> (distPx * 0.04f).coerceIn(4f, 28f)
            else -> (distPx * 0.08f).coerceIn(8f, 55f)
        }

        val wpLat = to.waypointLat
        val wpLon = to.waypointLon
        val (ctrlX, ctrlY) = if (isMissile && wpLat != null && wpLon != null) {
            val wpX = x1 + (shortestLonDeltaNorm(from.lon, wpLon) * pixelsPerWorldWidth).toFloat()
            val wpY = projectY(wpLat) - curveLift
            (2f * wpX - 0.5f * (x1 + x2)) to (2f * wpY - 0.5f * (y1 + y2))
        } else {
            midX to (midY - curveLift)
        }

        // Draw subtle ground shadow line for aerial / missile routes
        if (isAerial) {
            strokePaint.color = 0x44000000
            strokePaint.strokeWidth = 3f
            canvas.drawLine(
                x1,
                y1,
                lerp(x1.toDouble(), x2.toDouble(), walkT.toDouble()).toFloat(),
                lerp(y1.toDouble(), y2.toDouble(), walkT.toDouble()).toFloat(),
                strokePaint
            )
        }

        val effectivePathColor = when {
            isMissile -> 0xFFFF6D00.toInt()
            else -> to.borderColorHex ?: style.routeHex
        }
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
            routeGlowPaint.color = (effectivePathColor and 0x00FFFFFF) or ((110 + beatEnergy * 90).toInt() shl 24)
            routeGlowPaint.strokeWidth = if (isMissile) 13f else 10f + beatEnergy * 5f
            canvas.drawPath(reusablePath, routeGlowPaint)

            routePaint.color = if (isMissile) 0xFFFFD600.toInt() else effectivePathColor
            routePaint.strokeWidth = if (isGroundMarch) 4f else 4.5f
            routePaint.pathEffect = if (routeStyle == RouteStyle.DASHED_TELEMETRY || isGroundMarch) {
                DashPathEffect(floatArrayOf(12f, 10f), -(timeMs / 22f))
            } else null
            canvas.drawPath(reusablePath, routePaint)
            routePaint.pathEffect = null
        }

        // Draw Safe Zone Hold Barrier marker so squad stops cleanly outside target country!
        if (isGroundMarch && walkT >= 0.35f) {
            val invS = 1f - safeCap
            val stopX = invS * invS * x1 + 2f * invS * safeCap * ctrlX + safeCap * safeCap * x2
            val stopY = invS * invS * y1 + 2f * invS * safeCap * ctrlY + safeCap * safeCap * y2
            val stopAngle = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            drawSafeZoneHoldMarker(canvas, stopX, stopY, stopAngle, to.borderColorHex ?: style.accentHex)
        }

        val angleDeg = if (walkT <= 0.02f) {
            Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
        } else {
            Math.toDegrees(atan2((headY - prevHeadY).toDouble(), (headX - prevHeadX).toDouble())).toFloat()
        }

        if (isMissile) {
            if (progress < 0.77f) {
                drawRouteVehicle(
                    canvas = canvas,
                    x = if (walkT <= 0.01f) x1 else headX,
                    y = if (walkT <= 0.01f) y1 else headY,
                    angleDeg = angleDeg,
                    vehicle = VehicleType.MISSILE,
                    style = style,
                    teamColorHex = effectivePathColor,
                    riseProgress = 1f,
                    isWalking = true,
                    beatEnergy = beatEnergy,
                    timeMs = timeMs
                )
            }
            if (progress >= 0.75f || to.impactCraterFire) {
                if (progress >= 0.75f) {
                    val impactT = ((progress - 0.75f) / 0.25f).coerceIn(0f, 1f)
                    drawImpactCraterAndFire(canvas, x2, y2, impactT, timeMs)
                }
            }
        } else if (isGroundMarch || progress < 0.99f) {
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
                timeMs = timeMs
            )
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
            drawCountryForceBadge(canvas, x1, y1, u.originName, u.colorHex, style)
            if (u.emergeFromMap && localP < 0.40f) {
                drawMapEmergePortal(canvas, x1, y1, u.colorHex, riseT)
            }

            // Slight curved ground path
            val distPx = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
            val ctrlX = (x1 + x2) * 0.5f
            val ctrlY = (y1 + y2) * 0.5f - (distPx * 0.05f).coerceIn(6f, 36f) + (if (idx % 2 == 1) 18f else -10f)

            // Draw faint full planned route line up to Safe Zone perimeter
            val invS = 1f - safeCap
            val safeEndX = invS * invS * x1 + 2f * invS * safeCap * ctrlX + safeCap * safeCap * x2
            val safeEndY = invS * invS * y1 + 2f * invS * safeCap * ctrlY + safeCap * safeCap * y2

            reusablePath.reset()
            reusablePath.moveTo(x1, y1)
            reusablePath.quadTo((x1 + safeEndX) * 0.5f, (y1 + safeEndY) * 0.5f - 8f, safeEndX, safeEndY)
            strokePaint.color = (u.colorHex and 0x00FFFFFF) or 0x44000000
            strokePaint.strokeWidth = 2.4f
            strokePaint.pathEffect = DashPathEffect(floatArrayOf(8f, 10f), 0f)
            canvas.drawPath(reusablePath, strokePaint)
            strokePaint.pathEffect = null

            val routeAngle = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            drawSafeZoneHoldMarker(canvas, safeEndX, safeEndY, routeAngle, u.colorHex)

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
                routeGlowPaint.strokeWidth = 9f
                canvas.drawPath(reusablePath, routeGlowPaint)

                routePaint.color = u.colorHex
                routePaint.strokeWidth = 3.8f
                routePaint.pathEffect = DashPathEffect(floatArrayOf(12f, 8f), -(timeMs / 24f))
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
                timeMs = timeMs + idx * 170L
            )
        }
    }

    private fun drawSafeZoneHoldMarker(canvas: Canvas, x: Float, y: Float, angleDeg: Float, colorHex: Int) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        strokePaint.color = (colorHex and 0x00FFFFFF) or 0xAA000000.toInt()
        strokePaint.strokeWidth = 2.6f
        canvas.drawLine(0f, -20f, 0f, 20f, strokePaint)
        strokePaint.color = 0xCCFFFFFF.toInt()
        strokePaint.strokeWidth = 1.4f
        canvas.drawLine(0f, -15f, 0f, 15f, strokePaint)
        canvas.restore()
    }

    private fun drawMapEmergePortal(canvas: Canvas, x: Float, y: Float, colorHex: Int, riseT: Float) {
        val alpha = ((1f - riseT * 0.65f) * 210f).toInt().coerceIn(0, 220)
        val r = 10f + riseT * 26f
        strokePaint.color = (colorHex and 0x00FFFFFF) or (alpha shl 24)
        strokePaint.strokeWidth = 3f
        canvas.drawOval(RectF(x - r, y - r * 0.55f, x + r, y + r * 0.55f), strokePaint)
        strokePaint.color = 0xAAFFFFFF.toInt()
        strokePaint.strokeWidth = 1.6f
        canvas.drawOval(RectF(x - r * 0.6f, y - r * 0.33f, x + r * 0.6f, y + r * 0.33f), strokePaint)
    }

    private fun drawCountryForceBadge(
        canvas: Canvas,
        x: Float,
        y: Float,
        label: String,
        colorHex: Int,
        style: MapStyle
    ) {
        fillPaint.color = colorHex
        canvas.drawCircle(x, y, 6f, fillPaint)
        fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(x, y, 2.5f, fillPaint)

        monoPaint.textSize = 16f
        val tw = monoPaint.measureText(label) + 18f
        val bx = x - tw * 0.5f
        val by = y + 14f
        fillPaint.color = style.labelBgHex
        canvas.drawRoundRect(RectF(bx, by, bx + tw, by + 24f), 8f, 8f, fillPaint)
        strokePaint.color = colorHex
        strokePaint.strokeWidth = 1.5f
        canvas.drawRoundRect(RectF(bx, by, bx + tw, by + 24f), 8f, 8f, strokePaint)
        monoPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawText(label, bx + 9f, by + 17f, monoPaint)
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
        timeMs: Long
    ) {
        if (vehicle == VehicleType.NONE) {
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(x, y, 6.5f + beatEnergy * 3f, fillPaint)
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
                timeMs = timeMs
            )
            return
        }

        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        val scale = (1.0f + beatEnergy * 0.16f) * riseProgress.coerceIn(0.2f, 1f)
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
            VehicleType.NONE, VehicleType.ARMY, VehicleType.PEOPLE -> {}
        }
        canvas.restore()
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
        timeMs: Long
    ) {
        val grow = easeOutBack((impactT * 2.5f).coerceIn(0f, 1f))
        val craterR = 26f * grow

        // 1. Expanding golden-white detonation shockwave ring
        if (impactT < 0.55f) {
            val waveP = (impactT / 0.55f).coerceIn(0f, 1f)
            val waveR = 14f + waveP * 76f
            val alpha = ((1f - waveP) * 230f).toInt().coerceIn(0, 230)
            strokePaint.color = 0x00FF9100 or (alpha shl 24)
            strokePaint.strokeWidth = 5f * (1f - waveP * 0.6f)
            canvas.drawOval(RectF(x - waveR, y - waveR * 0.62f, x + waveR, y + waveR * 0.62f), strokePaint)
        }

        // 2. Scorched earth outer ring + jagged terrain crater pit
        fillPaint.color = 0xCC3E2723.toInt()
        canvas.drawOval(RectF(x - craterR * 1.45f, y - craterR * 0.9f, x + craterR * 1.45f, y + craterR * 0.9f), fillPaint)

        // Radial fracture cracks around crater
        strokePaint.color = 0xFF1A0F0A.toInt()
        strokePaint.strokeWidth = 2.4f
        for (k in 0 until 8) {
            val ang = k * (PI / 4.0) + 0.2
            val r1 = craterR * 0.7f
            val r2 = craterR * (1.4f + (k % 2) * 0.35f)
            canvas.drawLine(
                x + (cos(ang) * r1).toFloat(),
                y + (sin(ang) * r1 * 0.62).toFloat(),
                x + (cos(ang) * r2).toFloat(),
                y + (sin(ang) * r2 * 0.62).toFloat(),
                strokePaint
            )
        }

        // Deep burnt crater pit
        fillPaint.color = 0xFF140B08.toInt()
        canvas.drawOval(RectF(x - craterR, y - craterR * 0.6f, x + craterR, y + craterR * 0.6f), fillPaint)
        strokePaint.color = 0xFFFF6D00.toInt()
        strokePaint.strokeWidth = 2.2f
        canvas.drawOval(RectF(x - craterR, y - craterR * 0.6f, x + craterR, y + craterR * 0.6f), strokePaint)

        // 3. Animated drifting smoke puffs
        for (s in 0 until 4) {
            val phase = ((timeMs / 900.0) + s * 0.25) % 1.0
            val sx = x + sin(phase * 6.0 + s).toFloat() * 12f
            val sy = y - 16f - phase.toFloat() * 44f
            val sAlpha = ((1.0 - phase) * 140.0).toInt().coerceIn(0, 140)
            fillPaint.color = 0x00475569 or (sAlpha shl 24)
            canvas.drawCircle(sx, sy, 8f + phase.toFloat() * 14f, fillPaint)
        }

        // 4. Multi-layered flickering flames ("আগুন ধরে যাবে")
        val f1 = sin(timeMs / 85.0).toFloat() * 4f
        val f2 = cos(timeMs / 65.0).toFloat() * 3.5f

        // Outer crimson flame
        fillPaint.color = 0xE6FF3B30.toInt()
        reusablePath.reset()
        reusablePath.moveTo(x - 18f * grow, y)
        reusablePath.quadTo(x - 16f, y - 24f - f1, x - 4f, y - 40f * grow - f2)
        reusablePath.quadTo(x + 6f, y - 52f * grow + f1, x + 12f, y - 28f * grow - f2)
        reusablePath.quadTo(x + 22f, y - 18f, x + 18f * grow, y)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)

        // Middle bright orange flame
        fillPaint.color = 0xF2FF9100.toInt()
        reusablePath.reset()
        reusablePath.moveTo(x - 12f * grow, y)
        reusablePath.quadTo(x - 8f, y - 22f + f2, x + f1 * 0.5f, y - 34f * grow + f1)
        reusablePath.quadTo(x + 12f, y - 18f, x + 12f * grow, y)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)

        // Inner hot yellow-white core
        fillPaint.color = 0xFFFFEA00.toInt()
        reusablePath.reset()
        reusablePath.moveTo(x - 6f * grow, y)
        reusablePath.quadTo(x - 3f, y - 14f - f1, x, y - 22f * grow + f2)
        reusablePath.quadTo(x + 6f, y - 12f, x + 6f * grow, y)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)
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
        timeMs: Long
    ) {
        val dirRad = Math.toRadians(angleDeg.toDouble())
        val facingSign = if (cos(dirRad) >= 0) 1f else -1f
        val riseEased = easeOutBack(riseProgress.coerceIn(0f, 1f))
        val popScale = (0.12f + riseEased * 0.92f) * (1f + beatEnergy * 0.1f)

        // Squad halo ring on map ground
        fillPaint.color = (teamColorHex and 0x00FFFFFF) or 0x33000000
        canvas.drawOval(RectF(x - 26f, y - 10f, x + 26f, y + 10f), fillPaint)

        // 5-figure formation offsets (dx relative to squad center, dy depth offset)
        val formation = listOf(
            Triple(-16f * facingSign, -6f, 0.86f),
            Triple(-14f * facingSign, 7f, 0.92f),
            Triple(-2f * facingSign, -8f, 0.92f),
            Triple(0f, 6f, 0.98f),
            Triple(12f * facingSign, 0f, 1.08f) // Squad leader in front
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
        style: MapStyle,
        scene: AnimationScene,
        appearProgress: Float,
        timeMs: Long,
        beatEnergy: Float,
        legDistanceKm: Double?,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        val x = projectX(scene.lon)
        val y = projectY(scene.lat)
        val effectiveAccent = scene.borderColorHex ?: style.accentHex
        val pulseRadius = 18f + ((timeMs % 1200L) / 1200f) * 24f + beatEnergy * 10f

        strokePaint.color = (effectiveAccent and 0x00FFFFFF) or ((190 * appearProgress).toInt() shl 24)
        strokePaint.strokeWidth = if (scene.borderColorHex != null) 3.4f else 2.6f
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

        fillPaint.color = effectiveAccent
        canvas.drawCircle(x, y, 7.5f * appearProgress, fillPaint)
        fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(x, y, 3.2f * appearProgress, fillPaint)

        textPaint.textSize = 24f
        monoPaint.textSize = 15f
        val title = scene.placeName
        val baseSub = scene.subtitle.ifBlank { "${"%.2f".format(scene.lat)}°, ${"%.2f".format(scene.lon)}°" }
        val distSuffix = if (scene.showCalloutDistance && legDistanceKm != null && legDistanceKm >= 1.0) {
            val vLabel = if (scene.vehicleType != VehicleType.NONE) " • ${scene.vehicleType.displayName}" else ""
            " • ${legDistanceKm.roundToInt()} km$vLabel"
        } else ""
        val sub = baseSub + distSuffix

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

        strokePaint.color = effectiveAccent
        strokePaint.strokeWidth = if (scene.borderColorHex != null) 2.4f else 1.8f
        canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

        textPaint.color = style.labelTextHex
        canvas.drawText(title, boxLeft + 14f, boxTop + 26f, textPaint)

        if (scene.borderColorHex != null && scene.highlightCountry == null) {
            strokePaint.color = effectiveAccent
            strokePaint.strokeWidth = 3.0f
            canvas.drawLine(boxLeft + 14f, boxTop + 30f, boxLeft + 14f + titleW * appearProgress, boxTop + 30f, strokePaint)
        }

        monoPaint.color = effectiveAccent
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
}
