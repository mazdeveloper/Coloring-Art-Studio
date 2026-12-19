package com.aistudio.mazcoloringworld.kxmpzq.coloring

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.ceil
import kotlin.math.floor

data class StrokePoint(val x: Float, val y: Float)

data class FreeStroke(
    val points: List<StrokePoint>,
    val colorArgb: Int,
    val radiusPx: Float,
    val isEraser: Boolean,
    val isPencil: Boolean = false
)

/**
 * Handles smooth quadratic-Bezier freehand drawing and erasing onto Layer 2 (strokeBitmap)
 * clipped strictly within the coloring page bounds.
 */
object FreeDrawingEngine {

    fun buildSmoothPath(points: List<StrokePoint>): Path {
        val path = Path()
        if (points.isEmpty()) return path
        val first = points.first()
        path.moveTo(first.x, first.y)
        if (points.size == 1) {
            path.lineTo(first.x + 0.1f, first.y + 0.1f)
            return path
        }
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) * 0.5f
            val midY = (prev.y + curr.y) * 0.5f
            if (i == 1) {
                path.lineTo(midX, midY)
            } else {
                path.quadTo(prev.x, prev.y, midX, midY)
            }
        }
        val last = points.last()
        path.lineTo(last.x, last.y)
        return path
    }

    private const val PENCIL_GRAIN_SIZE = 64

    @Volatile
    private var cachedPencilShader: BitmapShader? = null

    private fun getPencilGrainShader(): BitmapShader? {
        cachedPencilShader?.let { return it }
        return synchronized(this) {
            cachedPencilShader ?: runCatching {
                val tilePixels = IntArray(PENCIL_GRAIN_SIZE * PENCIL_GRAIN_SIZE)
                // Deterministic lightweight PRNG so graphite grain is consistent and zero-allocation after first use
                var state = 0x5F3759DF
                for (i in tilePixels.indices) {
                    state = state * 1664525 + 1013904223
                    val noise = (state ushr 24) and 0xFF
                    // Subtle tooth variation between 170..252 so strokes stay crisp yet textured
                    val grainAlpha = 170 + (noise * 82) / 255
                    tilePixels[i] = (grainAlpha shl 24) or 0x00FFFFFF
                }
                val tile = Bitmap.createBitmap(
                    tilePixels,
                    PENCIL_GRAIN_SIZE,
                    PENCIL_GRAIN_SIZE,
                    Bitmap.Config.ARGB_8888
                )
                BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            }.getOrNull().also { cachedPencilShader = it }
        }
    }

    fun createStrokePaint(
        colorArgb: Int,
        radiusPx: Float,
        isEraser: Boolean,
        isPencil: Boolean = false
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isDither = true
            when {
                isEraser -> {
                    strokeWidth = (radiusPx * 2f).coerceAtLeast(2f)
                    color = Color.TRANSPARENT
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                isPencil -> {
                    // Thinner, crisp graphite-style stroke with soft translucency and subtle paper-tooth grain
                    strokeWidth = (radiusPx * 0.65f).coerceAtLeast(1.8f)
                    val opaqueColor = colorArgb or (0xFF shl 24)
                    color = opaqueColor
                    alpha = 215
                    val grain = getPencilGrainShader()
                    if (grain != null) {
                        shader = grain
                        colorFilter = PorterDuffColorFilter(opaqueColor, PorterDuff.Mode.SRC_IN)
                    }
                }
                else -> {
                    strokeWidth = (radiusPx * 2f).coerceAtLeast(2f)
                    color = colorArgb
                }
            }
        }
    }

    /**
     * Renders [stroke] onto [targetBitmap] clipped to its bounds and returns the dirty [Rect].
     */
    fun applyStroke(targetBitmap: Bitmap, stroke: FreeStroke): Rect {
        if (stroke.points.isEmpty()) return Rect()
        val canvas = Canvas(targetBitmap)
        canvas.save()
        canvas.clipRect(0, 0, targetBitmap.width, targetBitmap.height)

        val path = buildSmoothPath(stroke.points)
        val paint = createStrokePaint(
            colorArgb = stroke.colorArgb,
            radiusPx = stroke.radiusPx,
            isEraser = stroke.isEraser,
            isPencil = stroke.isPencil
        )
        canvas.drawPath(path, paint)
        canvas.restore()

        val bounds = RectF()
        path.computeBounds(bounds, true)
        val pad = ceil(stroke.radiusPx + 4f).toInt()
        return Rect(
            (floor(bounds.left).toInt() - pad).coerceIn(0, targetBitmap.width),
            (floor(bounds.top).toInt() - pad).coerceIn(0, targetBitmap.height),
            (ceil(bounds.right).toInt() + pad).coerceIn(0, targetBitmap.width),
            (ceil(bounds.bottom).toInt() + pad).coerceIn(0, targetBitmap.height)
        )
    }

    /**
     * Erases inside Layer 1 (colorLayer) to white when using the Eraser so children
     * can erase BOTH freehand strokes AND flood-filled colors cleanly!
     */
    fun eraseColorLayer(colorBitmap: Bitmap, points: List<StrokePoint>, radiusPx: Float): Rect {
        if (points.isEmpty()) return Rect()
        val canvas = Canvas(colorBitmap)
        canvas.save()
        canvas.clipRect(0, 0, colorBitmap.width, colorBitmap.height)

        val path = buildSmoothPath(points)
        val paint = createStrokePaint(Color.WHITE, radiusPx, isEraser = false)
        canvas.drawPath(path, paint)
        canvas.restore()

        val bounds = RectF()
        path.computeBounds(bounds, true)
        val pad = ceil(radiusPx + 4f).toInt()
        return Rect(
            (floor(bounds.left).toInt() - pad).coerceIn(0, colorBitmap.width),
            (floor(bounds.top).toInt() - pad).coerceIn(0, colorBitmap.height),
            (ceil(bounds.right).toInt() + pad).coerceIn(0, colorBitmap.width),
            (ceil(bounds.bottom).toInt() + pad).coerceIn(0, colorBitmap.height)
        )
    }
}
