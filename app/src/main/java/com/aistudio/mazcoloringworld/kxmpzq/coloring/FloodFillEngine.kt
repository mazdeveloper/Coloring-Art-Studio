package com.aistudio.mazcoloringworld.kxmpzq.coloring

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.abs

data class FloodFillResult(
    val changed: Boolean,
    val dirtyBounds: Rect,
    val filledPixelCount: Int
)

/**
 * High-performance iterative Scanline Flood Fill engine.
 *
 * Uses both color similarity tolerance on the coloring bitmap AND an immutable
 * line-art luminance barrier so adjacent regions keep strict isolation even when
 * colored with identical colors or along anti-aliased outlines.
 */
object FloodFillEngine {

    private const val DEFAULT_COLOR_TOLERANCE = 36
    private const val DEFAULT_OUTLINE_LUMINANCE_THRESHOLD = 95

    /**
     * Fills the connected region starting at (startX, startY) on [colorPixels] in-place.
     *
     * @param colorPixels Mutable ARGB pixel array of Layer 1 (size = width * height).
     * @param lineArtLuminance Unsigned byte (0..255) luminance map of the line-art layer, or null.
     * @param width Image width in pixels.
     * @param height Image height in pixels.
     * @param startX Seed X coordinate.
     * @param startY Seed Y coordinate.
     * @param replacementColor New ARGB fill color.
     * @param colorTolerance Max per-channel delta allowed against the seed pixel's color.
     * @param outlineLuminanceThreshold Pixels darker than this in [lineArtLuminance] act as walls.
     */
    fun floodFillPixels(
        colorPixels: IntArray,
        lineArtLuminance: ByteArray?,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        replacementColor: Int,
        colorTolerance: Int = DEFAULT_COLOR_TOLERANCE,
        outlineLuminanceThreshold: Int = DEFAULT_OUTLINE_LUMINANCE_THRESHOLD
    ): FloodFillResult {
        if (width <= 0 || height <= 0) return FloodFillResult(false, Rect(), 0)
        if (startX !in 0 until width || startY !in 0 until height) {
            return FloodFillResult(false, Rect(), 0)
        }

        val startIdx = startY * width + startX
        if (isOutlinePixel(lineArtLuminance, startIdx, outlineLuminanceThreshold)) {
            return FloodFillResult(false, Rect(), 0)
        }

        val targetColor = colorPixels[startIdx]
        if (targetColor == replacementColor) {
            return FloodFillResult(false, Rect(), 0)
        }

        val visited = BooleanArray(width * height)
        // Primitive int stack storing packed (y * width + x) indices to avoid boxing overhead
        var stack = IntArray(4096)
        var sp = 0

        fun push(pos: Int) {
            if (sp == stack.size) {
                stack = stack.copyOf(stack.size * 2)
            }
            stack[sp++] = pos
        }

        fun canFill(idx: Int): Boolean {
            if (visited[idx]) return false
            if (isOutlinePixel(lineArtLuminance, idx, outlineLuminanceThreshold)) return false
            return colorsMatch(colorPixels[idx], targetColor, colorTolerance)
        }

        push(startIdx)

        var minX = startX
        var maxX = startX
        var minY = startY
        var maxY = startY
        var filledCount = 0

        while (sp > 0) {
            val pos = stack[--sp]
            if (visited[pos]) continue

            val y = pos / width
            val rowOffset = y * width
            var lx = pos % width

            if (!canFill(rowOffset + lx)) continue

            while (lx > 0 && canFill(rowOffset + lx - 1)) {
                lx--
            }
            var rx = pos % width
            while (rx < width - 1 && canFill(rowOffset + rx + 1)) {
                rx++
            }

            if (lx < minX) minX = lx
            if (rx > maxX) maxX = rx
            if (y < minY) minY = y
            if (y > maxY) maxY = y

            var spanAbove = false
            var spanBelow = false

            for (cx in lx..rx) {
                val idx = rowOffset + cx
                visited[idx] = true
                colorPixels[idx] = replacementColor
                filledCount++

                if (y > 0) {
                    val upIdx = idx - width
                    val upValid = canFill(upIdx)
                    if (!spanAbove && upValid) {
                        push(upIdx)
                        spanAbove = true
                    } else if (spanAbove && !upValid) {
                        spanAbove = false
                    }
                }

                if (y < height - 1) {
                    val downIdx = idx + width
                    val downValid = canFill(downIdx)
                    if (!spanBelow && downValid) {
                        push(downIdx)
                        spanBelow = true
                    } else if (spanBelow && !downValid) {
                        spanBelow = false
                    }
                }
            }
        }

        if (filledCount == 0) {
            return FloodFillResult(false, Rect(), 0)
        }

        // Anti-aliased edge dilation: fill 1px anti-aliased fringe beneath the black line-art
        // overlay so there are no pale/white halos around strokes.
        if (lineArtLuminance != null) {
            val expandMinX = (minX - 1).coerceAtLeast(0)
            val expandMaxX = (maxX + 1).coerceAtMost(width - 1)
            val expandMinY = (minY - 1).coerceAtLeast(0)
            val expandMaxY = (maxY + 1).coerceAtMost(height - 1)

            for (y in expandMinY..expandMaxY) {
                val rowOffset = y * width
                for (x in expandMinX..expandMaxX) {
                    val idx = rowOffset + x
                    if (visited[idx]) {
                        // Bleed 1px into immediate anti-aliased outline neighbor
                        if (x > 0 && !visited[idx - 1] && isOutlinePixel(lineArtLuminance, idx - 1, outlineLuminanceThreshold)) {
                            colorPixels[idx - 1] = replacementColor
                        }
                        if (x < width - 1 && !visited[idx + 1] && isOutlinePixel(lineArtLuminance, idx + 1, outlineLuminanceThreshold)) {
                            colorPixels[idx + 1] = replacementColor
                        }
                        if (y > 0 && !visited[idx - width] && isOutlinePixel(lineArtLuminance, idx - width, outlineLuminanceThreshold)) {
                            colorPixels[idx - width] = replacementColor
                        }
                        if (y < height - 1 && !visited[idx + width] && isOutlinePixel(lineArtLuminance, idx + width, outlineLuminanceThreshold)) {
                            colorPixels[idx + width] = replacementColor
                        }
                    }
                }
            }
            minX = expandMinX
            maxX = expandMaxX
            minY = expandMinY
            maxY = expandMaxY
        }

        return FloodFillResult(
            changed = true,
            dirtyBounds = Rect(minX, minY, maxX + 1, maxY + 1),
            filledPixelCount = filledCount
        )
    }

    /**
     * Convenience wrapper operating directly on an Android [Bitmap].
     */
    fun floodFillBitmap(
        colorBitmap: Bitmap,
        lineArtLuminance: ByteArray?,
        startX: Int,
        startY: Int,
        replacementColor: Int,
        colorTolerance: Int = DEFAULT_COLOR_TOLERANCE
    ): FloodFillResult {
        val w = colorBitmap.width
        val h = colorBitmap.height
        val pixels = IntArray(w * h)
        colorBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val result = floodFillPixels(
            colorPixels = pixels,
            lineArtLuminance = lineArtLuminance,
            width = w,
            height = h,
            startX = startX,
            startY = startY,
            replacementColor = replacementColor,
            colorTolerance = colorTolerance
        )
        if (result.changed) {
            val r = result.dirtyBounds
            colorBitmap.setPixels(
                pixels,
                r.top * w + r.left,
                w,
                r.left,
                r.top,
                r.width(),
                r.height()
            )
        }
        return result
    }

    private fun isOutlinePixel(luminanceMap: ByteArray?, idx: Int, threshold: Int): Boolean {
        if (luminanceMap == null) return false
        val lum = luminanceMap[idx].toInt() and 0xFF
        return lum < threshold
    }

    internal fun colorsMatch(c1: Int, c2: Int, tolerance: Int): Boolean {
        if (c1 == c2) return true
        val a1 = (c1 ushr 24) and 0xFF
        val r1 = (c1 ushr 16) and 0xFF
        val g1 = (c1 ushr 8) and 0xFF
        val b1 = c1 and 0xFF

        val a2 = (c2 ushr 24) and 0xFF
        val r2 = (c2 ushr 16) and 0xFF
        val g2 = (c2 ushr 8) and 0xFF
        val b2 = c2 and 0xFF

        return abs(a1 - a2) <= tolerance &&
            abs(r1 - r2) <= tolerance &&
            abs(g1 - g2) <= tolerance &&
            abs(b1 - b2) <= tolerance
    }
}
