package com.example.engine

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.WorldAtlasData
import com.example.model.GpsPoint
import com.example.model.MapKeyframe
import com.example.model.MapStyle
import com.example.model.MarkerStyle
import com.example.model.RouteStyle
import com.example.model.TransitionStyle
import com.example.model.VideoProject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Android Canvas Vector Map & GeoLayers-3 Style Animation Renderer.
 * Used identically for 60fps Live Compose Preview and 30fps Offscreen MP4 Video Export.
 */
class MapCanvasRenderer {

    data class CameraState(
        val lat: Double,
        val lon: Double,
        val zoom: Float,
        val bearing: Float,
        val activeKeyframeIndex: Int,
        val segmentProgress: Float,
        val beatEnergy: Float
    )

    private val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val landFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val landGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val cityRoadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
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

    fun computeCameraAt(
        project: VideoProject,
        timeMs: Long,
        manualCameraOverride: CameraState? = null
    ): CameraState {
        val beatEnergy = computeBeatEnergy(project, timeMs)
        if (manualCameraOverride != null) {
            return manualCameraOverride.copy(beatEnergy = beatEnergy)
        }

        val kfs = project.keyframes
        if (kfs.isEmpty()) {
            return CameraState(23.8103, 90.4125, 3.2f, 0f, 0, 0f, beatEnergy)
        }
        if (kfs.size == 1) {
            val k = kfs.first()
            val orbit = if (k.transition == TransitionStyle.ORBIT_SWEEP) {
                (timeMs / project.totalDurationMs.coerceAtLeast(1L).toFloat()) * 45f
            } else 0f
            return CameraState(k.lat, k.lon, k.zoom, k.bearing + orbit, 0, 1f, beatEnergy)
        }

        val clampedTime = timeMs.coerceIn(0L, project.totalDurationMs)
        var fromIdx = 0
        for (i in kfs.indices) {
            if (clampedTime >= kfs[i].timeMs) fromIdx = i else break
        }
        val toIdx = (fromIdx + 1).coerceAtMost(kfs.lastIndex)
        val from = kfs[fromIdx]
        val to = kfs[toIdx]

        if (fromIdx == toIdx) {
            val remaining = (project.totalDurationMs - from.timeMs).coerceAtLeast(1L)
            val tailT = ((clampedTime - from.timeMs).toFloat() / remaining).coerceIn(0f, 1f)
            val gentleZoom = from.zoom + tailT * 0.8f
            val gentleBearing = from.bearing + tailT * 12f
            return CameraState(from.lat, from.lon, gentleZoom, gentleBearing, fromIdx, 1f, beatEnergy)
        }

        val span = (to.timeMs - from.timeMs).coerceAtLeast(1L)
        val holdEnd = from.timeMs + (from.holdMs.coerceAtMost(span / 2))
        val rawT = if (clampedTime <= holdEnd) {
            0f
        } else {
            ((clampedTime - holdEnd).toFloat() / (to.timeMs - holdEnd).coerceAtLeast(1L)).coerceIn(0f, 1f)
        }

        val easedT = when (to.transition) {
            TransitionStyle.BEAT_SNAP -> easeOutExpo(rawT)
            TransitionStyle.SMOOTH_GLIDE -> easeInOutCubic(rawT)
            TransitionStyle.CINEMATIC_ARC, TransitionStyle.ORBIT_SWEEP -> easeInOutQuint(rawT)
        }

        val lat = lerp(from.lat, to.lat, easedT.toDouble())
        val lon = lerp(from.lon, to.lon, easedT.toDouble())

        // Parabolic GeoLayers zoom-out arc proportional to geographic distance!
        val distKm = InAppDecisionEngine.haversineKm(from.lat, from.lon, to.lat, to.lon)
        val dipDepth = when (to.transition) {
            TransitionStyle.CINEMATIC_ARC -> (ln(distKm.coerceAtLeast(10.0)) * 1.15).toFloat().coerceIn(0.8f, 8.5f)
            TransitionStyle.ORBIT_SWEEP -> 2.8f
            TransitionStyle.BEAT_SNAP -> 1.8f
            TransitionStyle.SMOOTH_GLIDE -> 0.5f
        }
        val arcDip = sin(easedT * PI).toFloat() * dipDepth
        val baseZoom = lerp(from.zoom.toDouble(), to.zoom.toDouble(), easedT.toDouble()).toFloat()
        val beatZoomKick = if (project.showBeatPulse) beatEnergy * 0.35f else 0f
        val zoom = (baseZoom - arcDip + beatZoomKick).coerceIn(1.1f, 36f)
        val bearing = lerp(from.bearing.toDouble(), to.bearing.toDouble(), easedT.toDouble()).toFloat()

        return CameraState(lat, lon, zoom, bearing, fromIdx, easedT, beatEnergy)
    }

    fun renderFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: VideoProject,
        timeMs: Long,
        manualCameraOverride: CameraState? = null
    ) {
        val style = project.mapStyle
        val cam = computeCameraAt(project, timeMs, manualCameraOverride)

        // 1. Ocean Gradient Background
        oceanPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            style.oceanTopHex, style.oceanBottomHex, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, oceanPaint)

        // Subtle atmospheric radial spotlight
        val atmosPaint = fillPaint
        atmosPaint.shader = RadialGradient(
            width * 0.5f, height * 0.45f, maxOf(width, height) * 0.7f,
            (style.accentHex and 0x00FFFFFF) or 0x18000000,
            0x00000000,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, atmosPaint)
        atmosPaint.shader = null

        val pixelsPerWorldWidth = maxOf(width, height) * (1.25f.pow(cam.zoom - 1f))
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

        // 2. Graticule Latitude/Longitude Grid
        if (project.showGrid) {
            drawGraticule(canvas, width, height, style, cam, ::projectX, ::projectY)
        }

        // 3. Vector Continents & Islands
        landFillPaint.color = style.landFillHex
        landGlowPaint.color = style.landStrokeHex
        landGlowPaint.strokeWidth = (1.4f + cam.zoom * 0.08f).coerceAtMost(3.5f)

        for (poly in WorldAtlasData.landPolygons) {
            reusablePath.reset()
            val pts = poly.points
            if (pts.size < 4) continue
            var started = false
            for (idx in pts.indices step 2) {
                val px = projectX(pts[idx].toDouble())
                val py = projectY(pts[idx + 1].toDouble())
                if (!started) {
                    reusablePath.moveTo(px, py)
                    started = true
                } else {
                    reusablePath.lineTo(px, py)
                }
            }
            reusablePath.close()
            canvas.drawPath(reusablePath, landFillPaint)
            canvas.drawPath(reusablePath, landGlowPaint)
        }

        // 4. Regional Borders & Major Rivers
        borderPaint.color = (style.landStrokeHex and 0x00FFFFFF) or 0x77000000
        borderPaint.strokeWidth = 1.6f
        for (line in WorldAtlasData.regionalBorders) {
            reusablePath.reset()
            val pts = line.points
            for (idx in pts.indices step 2) {
                val px = projectX(pts[idx].toDouble())
                val py = projectY(pts[idx + 1].toDouble())
                if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
            }
            canvas.drawPath(reusablePath, borderPaint)
        }

        // 5. Procedural City Street Grid & Topographic Contours around Keyframes when zoomed in
        if (cam.zoom >= 6.5f) {
            drawProceduralCityDetails(canvas, style, cam.zoom, project.keyframes, ::projectX, ::projectY)
        }

        // 6. Live GPS Breadcrumb Path (if recorded)
        if (project.gpsTrack.size >= 2) {
            drawGpsTrack(canvas, project.gpsTrack, ::projectX, ::projectY)
        }

        // 7. Animated Geodesic Route Arcs between Keyframes
        if (project.routeStyle != RouteStyle.NONE && project.keyframes.size >= 2) {
            drawAnimatedRoutes(
                canvas = canvas,
                style = style,
                routeStyle = project.routeStyle,
                keyframes = project.keyframes,
                timeMs = timeMs,
                totalDurationMs = project.totalDurationMs,
                beatEnergy = cam.beatEnergy,
                projectX = ::projectX,
                projectY = ::projectY
            )
        }

        // 8. Destination Markers & GeoLayers Callout Badges
        drawKeyframeMarkers(
            canvas = canvas,
            style = style,
            keyframes = project.keyframes,
            timeMs = timeMs,
            beatEnergy = cam.beatEnergy,
            projectX = ::projectX,
            projectY = ::projectY
        )

        canvas.restore()

        // 9. Beat-Reactive Edge Vignette Pulse
        if (project.showBeatPulse && cam.beatEnergy > 0.05f) {
            strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((cam.beatEnergy * 95).toInt() shl 24)
            strokePaint.strokeWidth = 6f + cam.beatEnergy * 8f
            canvas.drawRect(0f, 0f, width, height, strokePaint)
        }

        // 10. GeoLayers Pro HUD Overlay (Compass, Coordinates, Timecode)
        drawHudOverlay(canvas, width, height, project, cam, timeMs)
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
            if (x in -50f..(width + 50f)) {
                canvas.drawLine(x, 0f, x, height, gridPaint)
            }
        }
        for (lat in -75..75 step stepDeg) {
            val y = projectY(lat.toDouble())
            if (y in -50f..(height + 50f)) {
                canvas.drawLine(0f, y, width, y, gridPaint)
            }
        }
    }

    private fun drawProceduralCityDetails(
        canvas: Canvas,
        style: MapStyle,
        zoom: Float,
        keyframes: List<MapKeyframe>,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        val alpha = (((zoom - 6.5f) / 6f).coerceIn(0f, 1f) * 110).toInt()
        cityRoadPaint.color = (style.landStrokeHex and 0x00FFFFFF) or (alpha shl 24)
        cityRoadPaint.strokeWidth = 1.2f

        for (kf in keyframes) {
            val cx = projectX(kf.lon)
            val cy = projectY(kf.lat)
            // Topographic elevation rings around destination
            for (ring in 1..4) {
                val r = ring * (26f + (zoom - 6f) * 6f)
                canvas.drawCircle(cx, cy, r, cityRoadPaint)
            }
            // Radial arterial vector streets
            for (angleDeg in 0 until 360 step 45) {
                val rad = Math.toRadians(angleDeg.toDouble())
                val len = 95f + (zoom - 6f) * 18f
                canvas.drawLine(
                    cx + (cos(rad) * 14f).toFloat(),
                    cy + (sin(rad) * 14f).toFloat(),
                    cx + (cos(rad) * len).toFloat(),
                    cy + (sin(rad) * len).toFloat(),
                    cityRoadPaint
                )
            }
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

    private fun drawAnimatedRoutes(
        canvas: Canvas,
        style: MapStyle,
        routeStyle: RouteStyle,
        keyframes: List<MapKeyframe>,
        timeMs: Long,
        totalDurationMs: Long,
        beatEnergy: Float,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        for (i in 0 until keyframes.lastIndex) {
            val from = keyframes[i]
            val to = keyframes[i + 1]
            if (timeMs < from.timeMs) continue

            val span = (to.timeMs - from.timeMs).coerceAtLeast(1L)
            val progress = ((timeMs - from.timeMs).toFloat() / span).coerceIn(0f, 1f)
            if (progress <= 0.01f) continue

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

            routeGlowPaint.color = (style.routeHex and 0x00FFFFFF) or ((85 + beatEnergy * 90).toInt() shl 24)
            routeGlowPaint.strokeWidth = 10f + beatEnergy * 5f
            canvas.drawPath(reusablePath, routeGlowPaint)

            routePaint.color = style.routeHex
            routePaint.strokeWidth = 4.2f
            routePaint.pathEffect = if (routeStyle == RouteStyle.DASHED_TELEMETRY) {
                DashPathEffect(floatArrayOf(16f, 10f), -(timeMs / 20f))
            } else {
                null
            }
            canvas.drawPath(reusablePath, routePaint)
            routePaint.pathEffect = null

            // Glowing tracer head while flying
            if (progress < 0.99f) {
                fillPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(headX, headY, 6.5f + beatEnergy * 3f, fillPaint)
                fillPaint.color = style.routeHex
                canvas.drawCircle(headX, headY, 12f + beatEnergy * 6f, fillPaint.apply { alpha = 90 })
                fillPaint.alpha = 255
            }
        }
    }

    private fun drawKeyframeMarkers(
        canvas: Canvas,
        style: MapStyle,
        keyframes: List<MapKeyframe>,
        timeMs: Long,
        beatEnergy: Float,
        projectX: (Double) -> Float,
        projectY: (Double) -> Float
    ) {
        keyframes.forEachIndexed { idx, kf ->
            val appearProgress = if (idx == 0) {
                1f
            } else {
                val delta = timeMs - (kf.timeMs - 500L)
                (delta / 500f).coerceIn(0f, 1f)
            }
            if (appearProgress <= 0.02f) return@forEachIndexed

            val x = projectX(kf.lon)
            val y = projectY(kf.lat)
            val pulseRadius = 18f + ((timeMs % 1200L) / 1200f) * 24f + beatEnergy * 10f

            // Outer pulse/reticle
            strokePaint.color = (style.accentHex and 0x00FFFFFF) or ((180 * appearProgress).toInt() shl 24)
            strokePaint.strokeWidth = 2.4f
            when (kf.markerStyle) {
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

            // Core dot
            fillPaint.color = style.accentHex
            canvas.drawCircle(x, y, 7.5f * appearProgress, fillPaint)
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(x, y, 3.2f * appearProgress, fillPaint)

            // Floating Glassmorphic Callout Label
            textPaint.textSize = 24f
            monoPaint.textSize = 15f
            val title = kf.placeName
            val sub = kf.subtitle.ifBlank { "${"%.2f".format(kf.lat)}°, ${"%.2f".format(kf.lon)}°" }
            val titleW = textPaint.measureText(title)
            val subW = monoPaint.measureText(sub)
            val boxW = maxOf(titleW, subW) + 28f
            val boxH = 54f
            val boxLeft = x + 16f
            val boxTop = y - 62f

            fillPaint.color = style.labelBgHex
            fillPaint.alpha = (225 * appearProgress).toInt()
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
    }

    private fun drawHudOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: VideoProject,
        cam: CameraState,
        timeMs: Long
    ) {
        val style = project.mapStyle

        if (project.showCoordinatesHud) {
            val latDir = if (cam.lat >= 0) "N" else "S"
            val lonDir = if (cam.lon >= 0) "E" else "W"
            val hudText = "${"%.3f".format(abs(cam.lat))}°$latDir  ${"%.3f".format(abs(cam.lon))}°$lonDir  •  Z${"%.1f".format(cam.zoom)}"
            monoPaint.textSize = 16f
            val w = monoPaint.measureText(hudText) + 24f
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(RectF(18f, height - 48f, 18f + w, height - 16f), 8f, 8f, fillPaint)
            monoPaint.color = style.accentHex
            canvas.drawText(hudText, 30f, height - 27f, monoPaint)

            // Timecode on bottom right
            val sec = timeMs / 1000.0
            val tc = "${"%.1f".format(sec)}s / ${project.totalDurationMs / 1000}s"
            val tcW = monoPaint.measureText(tc) + 22f
            fillPaint.color = style.labelBgHex
            canvas.drawRoundRect(RectF(width - tcW - 18f, height - 48f, width - 18f, height - 16f), 8f, 8f, fillPaint)
            monoPaint.color = style.labelTextHex
            canvas.drawText(tc, width - tcW - 7f, height - 27f, monoPaint)
        }

        if (project.showCompass) {
            val cx = width - 42f
            val cy = 44f
            fillPaint.color = style.labelBgHex
            canvas.drawCircle(cx, cy, 22f, fillPaint)
            strokePaint.color = style.accentHex
            strokePaint.strokeWidth = 1.6f
            canvas.drawCircle(cx, cy, 22f, strokePaint)

            canvas.save()
            canvas.rotate(-cam.bearing, cx, cy)
            fillPaint.color = 0xFFFF4D6D.toInt()
            val northPath = Path().apply {
                moveTo(cx, cy - 14f)
                lineTo(cx - 5f, cy + 2f)
                lineTo(cx + 5f, cy + 2f)
                close()
            }
            canvas.drawPath(northPath, fillPaint)
            fillPaint.color = style.labelTextHex
            val southPath = Path().apply {
                moveTo(cx, cy + 14f)
                lineTo(cx - 5f, cy + 2f)
                lineTo(cx + 5f, cy + 2f)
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
        return if (minDelta <= 140L) {
            (1f - minDelta / 140f).pow(2)
        } else 0f
    }

    private fun lonToMercatorX(lon: Double): Double = (lon + 180.0) / 360.0

    private fun latToMercatorY(lat: Double): Double {
        val clamped = lat.coerceIn(-85.0, 85.0)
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
