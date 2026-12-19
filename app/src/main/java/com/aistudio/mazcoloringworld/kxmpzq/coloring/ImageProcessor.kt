package com.aistudio.mazcoloringworld.kxmpzq.coloring

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect

/**
 * Handles preprocessing of white-background black-line coloring pages into transparent
 * line-art overlays and compositing the 3-layer stack:
 * Layer 1: Flood-filled coloring bitmap
 * Layer 2: Freehand drawing strokes bitmap
 * Layer 3: Transparent black line-art overlay (always rendered on top)
 */
object ImageProcessor {

    /**
     * Converts a white-background line-art bitmap into a transparent black-ink overlay.
     * Pure white pixels become fully transparent (alpha = 0).
     * Pure black pixels stay solid black (alpha = 255).
     * Anti-aliased gray edge pixels retain smooth partial alpha with black RGB so
     * outlines look crisp over any underlying color without white fringes.
     */
    fun createTransparentLineArtOverlay(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val c = pixels[i]
            val srcAlpha = (c ushr 24) and 0xFF
            if (srcAlpha == 0) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            // Perceived luminance 0 (black) .. 255 (white)
            val luminance = (r * 299 + g * 587 + b * 114) / 1000
            // Treat near-white (>= 240) as completely transparent paper
            val inkAlpha = if (luminance >= 240) {
                0
            } else {
                val scaled = ((245 - luminance) * 255) / 245
                (scaled.coerceIn(0, 255) * srcAlpha) / 255
            }
            pixels[i] = if (inkAlpha == 0) Color.TRANSPARENT else (inkAlpha shl 24)
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
            .copy(Bitmap.Config.ARGB_8888, true)
    }

    /**
     * Extracts per-pixel luminance (0..255) from a line-art bitmap for boundary detection.
     */
    fun extractLuminanceMap(source: Bitmap): ByteArray {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val lum = ByteArray(width * height)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a < 16) {
                lum[i] = 255.toByte()
            } else {
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val l = (r * 299 + g * 587 + b * 114) / 1000
                lum[i] = l.coerceIn(0, 255).toByte()
            }
        }
        return lum
    }

    /**
     * Composites all 3 layers onto a solid white paper background at the requested output size.
     * Passing a high-res source line-art (e.g. 2048x2048) produces razor-sharp exports.
     */
    fun compositeLayers(
        colorLayer: Bitmap,
        strokeLayer: Bitmap,
        lineArtOverlay: Bitmap,
        targetWidth: Int = lineArtOverlay.width,
        targetHeight: Int = lineArtOverlay.height
    ): Bitmap {
        val result = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)

        val dstRect = Rect(0, 0, targetWidth, targetHeight)
        val smoothPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (colorLayer.width == targetWidth && colorLayer.height == targetHeight) {
            canvas.drawBitmap(colorLayer, 0f, 0f, null)
        } else {
            canvas.drawBitmap(colorLayer, null, dstRect, smoothPaint)
        }

        if (strokeLayer.width == targetWidth && strokeLayer.height == targetHeight) {
            canvas.drawBitmap(strokeLayer, 0f, 0f, null)
        } else {
            canvas.drawBitmap(strokeLayer, null, dstRect, smoothPaint)
        }

        if (lineArtOverlay.width == targetWidth && lineArtOverlay.height == targetHeight) {
            canvas.drawBitmap(lineArtOverlay, 0f, 0f, null)
        } else {
            canvas.drawBitmap(lineArtOverlay, null, dstRect, smoothPaint)
        }

        return result
    }
}
