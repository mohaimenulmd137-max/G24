package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.CutawayImageCard
import com.example.model.CutawayLayoutStyle
import com.example.model.DocumentaryIconType
import com.example.model.SubtitleCue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modular vector renderer for GeoMotion documentary visual layers:
 * - Falling Arctic Snow & Frost Vignette
 * - Thermal Heatwave Haze & Shimmer Bands
 * - Procedural Vector Documentary Icon Badges (Biohazard, Nuclear, Gas, Thermometer, Reindeer...)
 * - Full-Screen / Center-Card / Side-Panel Image Cutaways
 * - Cinema-Style Timed Bengali Subtitles
 */
object DocumentaryOverlayRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rect = RectF()
    private val path = Path()

    fun drawSnowEffect(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeMs: Long,
        uiScale: Float
    ) {
        val timeSec = timeMs / 1000f

        // 1. Subtle Arctic frost vignette around borders
        val frostShader = RadialGradient(
            width * 0.5f,
            height * 0.5f,
            maxOf(width, height) * 0.72f,
            intArrayOf(0x00E0F2FE, 0x10BAE6FD, 0x42E0F2FE),
            floatArrayOf(0.45f, 0.78f, 1.0f),
            Shader.TileMode.CLAMP
        )
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = frostShader
        canvas.drawRect(0f, 0f, width, height, fillPaint)
        fillPaint.shader = null

        // 2. Layered drifting snowflakes (depth parallax + gentle sine sway)
        val wrapH = height + 40f * uiScale
        val flakeCount = 96
        for (i in 0 until flakeCount) {
            val sxSeed = ((i * 613 + 79) % 1000) / 1000f
            val sySeed = ((i * 887 + 151) % 1000) / 1000f
            val layer = i % 3
            val speed = (36f + layer * 24f) * uiScale
            val radius = (1.6f + layer * 1.15f) * uiScale
            val swayAmp = (12f + layer * 9f) * uiScale
            val sway = sin(timeSec * (0.9f + layer * 0.35f) + i * 0.7f) * swayAmp
            val fy = (((sySeed * wrapH + timeSec * speed) % wrapH) + wrapH) % wrapH - 20f * uiScale
            val fx = (((sxSeed * width + timeSec * (14f + layer * 6f) * uiScale + sway) % width) + width) % width
            val alpha = 120 + layer * 42
            fillPaint.color = (alpha shl 24) or 0x00F0F9FF
            canvas.drawCircle(fx, fy, radius, fillPaint)
            if (layer == 2) {
                fillPaint.color = ((alpha / 3) shl 24) or 0x00FFFFFF
                canvas.drawCircle(fx, fy, radius * 2.0f, fillPaint)
            }
        }
    }

    fun drawHeatwaveEffect(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeMs: Long,
        uiScale: Float
    ) {
        val timeSec = timeMs / 1000f
        val pulse = (0.5f + 0.5f * sin(timeSec * 1.8f))

        // 1. Warm scorching solar wash
        val tintAlpha = (28 + (pulse * 18f).toInt()).coerceIn(20, 52)
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(
                (tintAlpha shl 24) or 0x00FF5E1A,
                ((tintAlpha / 2) shl 24) or 0x00FFB300,
                ((tintAlpha + 12) shl 24) or 0x00DC2626
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, fillPaint)
        fillPaint.shader = null

        // 2. Thermal edge glow vignette
        val glow = RadialGradient(
            width * 0.5f,
            height * 0.5f,
            maxOf(width, height) * 0.68f,
            intArrayOf(0x00FF6B35, 0x18FF8C42, 0x48DC2626),
            floatArrayOf(0.4f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        fillPaint.shader = glow
        canvas.drawRect(0f, 0f, width, height, fillPaint)
        fillPaint.shader = null

        // 3. Rising heat shimmer bands
        strokePaint.pathEffect = null
        strokePaint.strokeWidth = 2.6f * uiScale
        val bandCount = 6
        for (b in 0 until bandCount) {
            val baseY = height * (0.20f + b * 0.13f) - ((timeSec * 28f * uiScale + b * 40f) % (height * 0.18f))
            val alpha = (24 + (pulse * 22f).toInt()).coerceIn(14, 48)
            strokePaint.color = (alpha shl 24) or 0x00FDE047
            path.reset()
            var x = 0f
            val step = (width / 22f).coerceAtLeast(16f)
            var first = true
            while (x <= width + step) {
                val wave = sin(x * 0.022f / uiScale + timeSec * 3.4f + b * 1.1f) * 5.5f * uiScale
                if (first) {
                    path.moveTo(x, baseY + wave)
                    first = false
                } else {
                    path.lineTo(x, baseY + wave)
                }
                x += step
            }
            canvas.drawPath(path, strokePaint)
        }
    }

    /**
     * Renders crisp geometric vector symbol centered at (0, 0) with radius [r].
     */
    fun drawIconSymbol(
        canvas: Canvas,
        type: DocumentaryIconType,
        r: Float,
        colorInt: Int
    ) {
        fillPaint.shader = null
        strokePaint.pathEffect = null
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = colorInt
        strokePaint.color = colorInt

        when (type) {
            DocumentaryIconType.BIOHAZARD -> {
                strokePaint.strokeWidth = r * 0.18f
                val d = r * 0.34f
                for (k in 0 until 3) {
                    val a = Math.toRadians(-90.0 + k * 120.0)
                    val ox = (cos(a) * d).toFloat()
                    val oy = (sin(a) * d).toFloat()
                    canvas.drawCircle(ox, oy, r * 0.34f, strokePaint)
                }
                fillPaint.color = 0xFF0A0F1A.toInt()
                canvas.drawCircle(0f, 0f, r * 0.18f, fillPaint)
                strokePaint.strokeWidth = r * 0.12f
                strokePaint.color = colorInt
                canvas.drawCircle(0f, 0f, r * 0.22f, strokePaint)
            }

            DocumentaryIconType.NUCLEAR -> {
                for (k in 0 until 3) {
                    val startDeg = -60f + k * 120f
                    rect.set(-r * 0.72f, -r * 0.72f, r * 0.72f, r * 0.72f)
                    canvas.drawArc(rect, startDeg, 60f, true, fillPaint)
                }
                fillPaint.color = 0xFF0A0F1A.toInt()
                canvas.drawCircle(0f, 0f, r * 0.24f, fillPaint)
                fillPaint.color = colorInt
                canvas.drawCircle(0f, 0f, r * 0.14f, fillPaint)
            }

            DocumentaryIconType.GAS_FLAME -> {
                path.reset()
                path.moveTo(0f, -r * 0.78f)
                path.cubicTo(r * 0.52f, -r * 0.20f, r * 0.56f, r * 0.48f, 0f, r * 0.72f)
                path.cubicTo(-r * 0.56f, r * 0.48f, -r * 0.52f, -r * 0.20f, 0f, -r * 0.78f)
                path.close()
                canvas.drawPath(path, fillPaint)
                fillPaint.color = 0xFFFFFBEB.toInt()
                path.reset()
                path.moveTo(0f, -r * 0.25f)
                path.cubicTo(r * 0.22f, r * 0.05f, r * 0.24f, r * 0.42f, 0f, r * 0.56f)
                path.cubicTo(-r * 0.24f, r * 0.42f, -r * 0.22f, r * 0.05f, 0f, -r * 0.25f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }

            DocumentaryIconType.THERMOMETER -> {
                strokePaint.strokeWidth = r * 0.16f
                strokePaint.color = colorInt
                canvas.drawLine(0f, -r * 0.62f, 0f, r * 0.22f, strokePaint)
                canvas.drawCircle(0f, r * 0.36f, r * 0.30f, fillPaint)
                strokePaint.strokeWidth = r * 0.11f
                strokePaint.color = 0xFFFFFFFF.toInt()
                canvas.drawLine(r * 0.24f, -r * 0.46f, r * 0.44f, -r * 0.46f, strokePaint)
                canvas.drawLine(r * 0.24f, -r * 0.18f, r * 0.40f, -r * 0.18f, strokePaint)
            }

            DocumentaryIconType.REINDEER -> {
                // Stylized deer head + branching antlers
                strokePaint.strokeWidth = r * 0.13f
                strokePaint.color = colorInt
                // Left antler
                canvas.drawLine(-r * 0.18f, -r * 0.16f, -r * 0.56f, -r * 0.66f, strokePaint)
                canvas.drawLine(-r * 0.38f, -r * 0.42f, -r * 0.18f, -r * 0.62f, strokePaint)
                canvas.drawLine(-r * 0.44f, -r * 0.50f, -r * 0.66f, -r * 0.44f, strokePaint)
                // Right antler
                canvas.drawLine(r * 0.18f, -r * 0.16f, r * 0.56f, -r * 0.66f, strokePaint)
                canvas.drawLine(r * 0.38f, -r * 0.42f, r * 0.18f, -r * 0.62f, strokePaint)
                canvas.drawLine(r * 0.44f, -r * 0.50f, r * 0.66f, -r * 0.44f, strokePaint)
                // Head oval
                path.reset()
                path.moveTo(-r * 0.26f, -r * 0.10f)
                path.lineTo(r * 0.26f, -r * 0.10f)
                path.lineTo(r * 0.14f, r * 0.50f)
                path.lineTo(0f, r * 0.64f)
                path.lineTo(-r * 0.14f, r * 0.50f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }

            DocumentaryIconType.SNOWFLAKE -> {
                strokePaint.strokeWidth = r * 0.13f
                for (k in 0 until 6) {
                    val a = Math.toRadians(k * 60.0)
                    val ex = (cos(a) * r * 0.72f).toFloat()
                    val ey = (sin(a) * r * 0.72f).toFloat()
                    canvas.drawLine(0f, 0f, ex, ey, strokePaint)
                    val bx = ex * 0.62f
                    val by = ey * 0.62f
                    val la = a + Math.toRadians(45.0)
                    val ra = a - Math.toRadians(45.0)
                    canvas.drawLine(bx, by, bx + (cos(la) * r * 0.22f).toFloat(), by + (sin(la) * r * 0.22f).toFloat(), strokePaint)
                    canvas.drawLine(bx, by, bx + (cos(ra) * r * 0.22f).toFloat(), by + (sin(ra) * r * 0.22f).toFloat(), strokePaint)
                }
            }

            DocumentaryIconType.WARNING -> {
                path.reset()
                path.moveTo(0f, -r * 0.68f)
                path.lineTo(r * 0.70f, r * 0.54f)
                path.lineTo(-r * 0.70f, r * 0.54f)
                path.close()
                canvas.drawPath(path, fillPaint)
                fillPaint.color = 0xFF0A0F1A.toInt()
                rect.set(-r * 0.09f, -r * 0.26f, r * 0.09f, r * 0.20f)
                canvas.drawRoundRect(rect, r * 0.06f, r * 0.06f, fillPaint)
                canvas.drawCircle(0f, r * 0.36f, r * 0.09f, fillPaint)
            }

            DocumentaryIconType.LAB_CROSS -> {
                rect.set(-r * 0.18f, -r * 0.62f, r * 0.18f, r * 0.62f)
                canvas.drawRoundRect(rect, r * 0.08f, r * 0.08f, fillPaint)
                rect.set(-r * 0.62f, -r * 0.18f, r * 0.62f, r * 0.18f)
                canvas.drawRoundRect(rect, r * 0.08f, r * 0.08f, fillPaint)
            }

            DocumentaryIconType.OIL_DROP -> {
                path.reset()
                path.moveTo(0f, -r * 0.72f)
                path.cubicTo(r * 0.52f, r * 0.02f, r * 0.56f, r * 0.58f, 0f, r * 0.68f)
                path.cubicTo(-r * 0.56f, r * 0.58f, -r * 0.52f, r * 0.02f, 0f, -r * 0.72f)
                path.close()
                canvas.drawPath(path, fillPaint)
                strokePaint.strokeWidth = r * 0.10f
                strokePaint.color = 0xAAFFFFFF.toInt()
                canvas.drawLine(-r * 0.18f, r * 0.18f, -r * 0.08f, r * 0.38f, strokePaint)
            }

            DocumentaryIconType.SHIELD -> {
                path.reset()
                path.moveTo(0f, -r * 0.68f)
                path.lineTo(r * 0.58f, -r * 0.42f)
                path.cubicTo(r * 0.58f, r * 0.22f, r * 0.28f, r * 0.52f, 0f, r * 0.72f)
                path.cubicTo(-r * 0.28f, r * 0.52f, -r * 0.58f, r * 0.22f, -r * 0.58f, -r * 0.42f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
        }
    }

    fun drawCutawayCardOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        card: CutawayImageCard,
        bitmap: Bitmap?,
        sceneProgress: Float,
        isPreviewIdle: Boolean,
        uiScale: Float,
        typeface: Typeface
    ) {
        if (bitmap == null || bitmap.isRecycled) return
        val alphaFactor = if (isPreviewIdle) {
            1f
        } else {
            val start = card.startFraction.coerceIn(0f, 0.85f)
            val end = card.endFraction.coerceIn(start + 0.08f, 1.0f)
            if (sceneProgress < start || sceneProgress > end) return
            val fadeIn = ((sceneProgress - start) / 0.10f).coerceIn(0f, 1f)
            val fadeOut = ((end - sceneProgress) / 0.10f).coerceIn(0f, 1f)
            minOf(fadeIn, fadeOut)
        }
        if (alphaFactor <= 0.01f) return

        val zoomBoost = 1f + (sceneProgress * 0.06f)
        val alphaInt = (alphaFactor * 255f).toInt().coerceIn(0, 255)
        canvas.save()

        when (card.layoutStyle) {
            CutawayLayoutStyle.FULL_SCREEN -> {
                fillPaint.style = Paint.Style.FILL
                fillPaint.shader = null
                fillPaint.color = ((alphaFactor * 235f).toInt() shl 24) or 0x00070C14
                canvas.drawRect(0f, 0f, width, height, fillPaint)
                drawCenterCroppedBitmap(canvas, bitmap, RectF(0f, 0f, width, height), zoomBoost, alphaInt)
                if (card.title.isNotBlank() || card.bodyText.isNotBlank()) {
                    drawCutawayTextBar(canvas, width, height, card, alphaFactor, uiScale, typeface)
                }
            }

            CutawayLayoutStyle.CENTER_CARD -> {
                fillPaint.style = Paint.Style.FILL
                fillPaint.shader = null
                fillPaint.color = ((alphaFactor * 145f).toInt() shl 24) or 0x00050A12
                canvas.drawRect(0f, 0f, width, height, fillPaint)

                val cardW = width * 0.68f
                val cardH = height * 0.62f
                val left = (width - cardW) * 0.5f
                val top = (height - cardH) * 0.44f
                val slideY = (1f - alphaFactor) * 26f * uiScale
                val cardRect = RectF(left, top + slideY, left + cardW, top + cardH + slideY)

                fillPaint.color = ((alphaFactor * 240f).toInt() shl 24) or 0x000E1624
                canvas.drawRoundRect(cardRect, 18f * uiScale, 18f * uiScale, fillPaint)

                val imgRect = RectF(
                    cardRect.left + 8f * uiScale,
                    cardRect.top + 8f * uiScale,
                    cardRect.right - 8f * uiScale,
                    if (card.title.isNotBlank() || card.bodyText.isNotBlank()) cardRect.bottom - 52f * uiScale else cardRect.bottom - 8f * uiScale
                )
                val clipPath = Path().apply {
                    addRoundRect(imgRect, 12f * uiScale, 12f * uiScale, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                drawCenterCroppedBitmap(canvas, bitmap, imgRect, zoomBoost, alphaInt)
                canvas.restore()

                strokePaint.pathEffect = null
                strokePaint.strokeWidth = 2.2f * uiScale
                strokePaint.color = (alphaInt shl 24) or 0x0000E5FF
                canvas.drawRoundRect(cardRect, 18f * uiScale, 18f * uiScale, strokePaint)

                if (card.title.isNotBlank() || card.bodyText.isNotBlank()) {
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.typeface = typeface
                        textAlign = Paint.Align.CENTER
                    }
                    textPaint.textSize = 15f * uiScale
                    textPaint.color = (alphaInt shl 24) or 0x00FFFFFF
                    val cx = cardRect.centerX()
                    if (card.title.isNotBlank()) {
                        canvas.drawText(card.title.take(40), cx, cardRect.bottom - 28f * uiScale, textPaint)
                    }
                    if (card.bodyText.isNotBlank()) {
                        textPaint.textSize = 11.5f * uiScale
                        textPaint.color = ((alphaFactor * 210f).toInt() shl 24) or 0x00CBD5E1
                        canvas.drawText(card.bodyText.take(64), cx, cardRect.bottom - 12f * uiScale, textPaint)
                    }
                }
            }

            CutawayLayoutStyle.SPLIT_RIGHT -> {
                val panelW = width * 0.42f
                val slideX = (1f - alphaFactor) * panelW
                val panelRect = RectF(width - panelW + slideX, height * 0.12f, width - 10f * uiScale + slideX, height * 0.80f)
                fillPaint.style = Paint.Style.FILL
                fillPaint.shader = null
                fillPaint.color = ((alphaFactor * 240f).toInt() shl 24) or 0x000B1320
                canvas.drawRoundRect(panelRect, 16f * uiScale, 16f * uiScale, fillPaint)

                val imgRect = RectF(
                    panelRect.left + 8f * uiScale,
                    panelRect.top + 8f * uiScale,
                    panelRect.right - 8f * uiScale,
                    if (card.title.isNotBlank() || card.bodyText.isNotBlank()) panelRect.bottom - 52f * uiScale else panelRect.bottom - 8f * uiScale
                )
                val clipPath = Path().apply {
                    addRoundRect(imgRect, 12f * uiScale, 12f * uiScale, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                drawCenterCroppedBitmap(canvas, bitmap, imgRect, zoomBoost, alphaInt)
                canvas.restore()

                strokePaint.strokeWidth = 2f * uiScale
                strokePaint.color = (alphaInt shl 24) or 0x00FFB300
                canvas.drawRoundRect(panelRect, 16f * uiScale, 16f * uiScale, strokePaint)

                if (card.title.isNotBlank() || card.bodyText.isNotBlank()) {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.typeface = typeface
                        textAlign = Paint.Align.CENTER
                    }
                    tp.textSize = 13.5f * uiScale
                    tp.color = (alphaInt shl 24) or 0x00FFFFFF
                    canvas.drawText(card.title.take(28), panelRect.centerX(), panelRect.bottom - 28f * uiScale, tp)
                    if (card.bodyText.isNotBlank()) {
                        tp.textSize = 10.5f * uiScale
                        tp.color = ((alphaFactor * 210f).toInt() shl 24) or 0x00CBD5E1
                        canvas.drawText(card.bodyText.take(40), panelRect.centerX(), panelRect.bottom - 12f * uiScale, tp)
                    }
                }
            }
        }
        canvas.restore()
    }

    private fun drawCutawayTextBar(
        canvas: Canvas,
        width: Float,
        height: Float,
        card: CutawayImageCard,
        alphaFactor: Float,
        uiScale: Float,
        typeface: Typeface
    ) {
        val alphaInt = (alphaFactor * 255f).toInt().coerceIn(0, 255)
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = LinearGradient(
            0f, height * 0.58f, 0f, height * 0.86f,
            0x00000000,
            ((alphaFactor * 225f).toInt() shl 24) or 0x00040812,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, height * 0.58f, width, height, fillPaint)
        fillPaint.shader = null

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        if (card.title.isNotBlank()) {
            tp.textSize = 20f * uiScale
            tp.color = (alphaInt shl 24) or 0x00FFFFFF
            canvas.drawText(card.title.take(42), width * 0.5f, height * 0.74f, tp)
        }
        if (card.bodyText.isNotBlank()) {
            tp.textSize = 13f * uiScale
            tp.color = ((alphaFactor * 220f).toInt() shl 24) or 0x00E2E8F0
            canvas.drawText(card.bodyText.take(72), width * 0.5f, height * 0.79f, tp)
        }
    }

    private fun drawCenterCroppedBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        dst: RectF,
        zoomBoost: Float,
        alpha: Int
    ) {
        val bw = bmp.width.toFloat().coerceAtLeast(1f)
        val bh = bmp.height.toFloat().coerceAtLeast(1f)
        val dw = dst.width().coerceAtLeast(1f)
        val dh = dst.height().coerceAtLeast(1f)
        val scale = maxOf(dw / bw, dh / bh) * zoomBoost
        val drawW = bw * scale
        val drawH = bh * scale
        val left = dst.centerX() - drawW * 0.5f
        val top = dst.centerY() - drawH * 0.5f
        imgPaint.alpha = alpha
        canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), imgPaint)
        imgPaint.alpha = 255
    }

    /**
     * Renders sleek cinema-style timed Bengali subtitle pill near the bottom of the frame.
     */
    fun drawSubtitleOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        cue: SubtitleCue,
        cinematicFrame: Boolean,
        uiScale: Float,
        typeface: Typeface
    ) {
        val text = cue.text.trim()
        if (text.isEmpty()) return
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = (13.5f * uiScale).coerceIn(11f, 44f)
            color = 0xFFFFFFFF.toInt()
            textAlign = Paint.Align.CENTER
        }
        val maxLineW = width * 0.84f
        val lines = wrapText(text, tp, maxLineW).take(2)
        if (lines.isEmpty()) return

        val lineH = tp.fontSpacing * 1.12f
        val maxMeasuredW = lines.maxOf { tp.measureText(it) }
        val padX = 16f * uiScale
        val padY = 8f * uiScale
        val boxW = (maxMeasuredW + padX * 2f).coerceAtMost(width * 0.92f)
        val boxH = lines.size * lineH + padY * 2f
        val bottomAnchor = if (cinematicFrame) height * 0.865f else height * 0.915f
        val boxRect = RectF(
            (width - boxW) * 0.5f,
            bottomAnchor - boxH,
            (width + boxW) * 0.5f,
            bottomAnchor
        )

        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        fillPaint.color = 0xC9060B14.toInt()
        canvas.drawRoundRect(boxRect, 10f * uiScale, 10f * uiScale, fillPaint)

        strokePaint.pathEffect = null
        strokePaint.strokeWidth = 1f * uiScale
        strokePaint.color = 0x3800E5FF
        canvas.drawRoundRect(boxRect, 10f * uiScale, 10f * uiScale, strokePaint)

        val baselineStart = boxRect.top + padY - tp.ascent()
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, width * 0.5f, baselineStart + idx * lineH, tp)
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }
}
