package com.aistudio.mazcoloringworld.kxmpzq

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.DrawingLayerManager
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FloodFillEngine
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FreeDrawingEngine
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FreeStroke
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ImageProcessor
import com.aistudio.mazcoloringworld.kxmpzq.coloring.StrokePoint
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.ExportResult
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.MediaStoreExporter
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FloodFillAndCatalogTest {

    @Test
    fun `flood fill fills enclosed box without leaking outside or onto black wall`() {
        val size = 100
        val lineArt = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            val canvas = Canvas(this)
            val paint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRect(20f, 20f, 80f, 80f, paint)
        }
        val lum = ImageProcessor.extractLuminanceMap(lineArt)
        val colorLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }

        // Tapping directly on black border must NOT fill
        val wallTap = FloodFillEngine.floodFillBitmap(colorLayer, lum, 20, 50, Color.RED)
        assertFalse("Expected tap on outline to be ignored", wallTap.changed)

        // Tapping inside box fills interior only
        val fillRes = FloodFillEngine.floodFillBitmap(colorLayer, lum, 50, 50, Color.RED)
        assertTrue("Expected enclosed box to fill", fillRes.changed)
        assertEquals(Color.RED, colorLayer.getPixel(50, 50))
        assertEquals(Color.RED, colorLayer.getPixel(35, 35))
        // Exterior must remain pure white
        assertEquals(Color.WHITE, colorLayer.getPixel(5, 5))
        assertEquals(Color.WHITE, colorLayer.getPixel(95, 95))

        lineArt.recycle()
        colorLayer.recycle()
    }

    @Test
    fun `flood fill honors color tolerance for slight anti-aliased paper tint`() {
        val size = 40
        val pixels = IntArray(size * size) { Color.WHITE }
        // Slightly off-white pixel inside tolerance (delta = 10)
        pixels[20 * size + 20] = Color.rgb(245, 245, 245)
        // Dark border at x = 10
        for (y in 0 until size) {
            pixels[y * size + 10] = Color.BLACK
        }

        val res = FloodFillEngine.floodFillPixels(
            colorPixels = pixels,
            lineArtLuminance = null,
            width = size,
            height = size,
            startX = 25,
            startY = 20,
            replacementColor = Color.BLUE,
            colorTolerance = 32
        )
        assertTrue(res.changed)
        assertEquals(Color.BLUE, pixels[20 * size + 20])
        assertEquals(Color.WHITE, pixels[20 * size + 3])
    }

    @Test
    fun `image processor converts white to transparent and preserves black outlines over colors`() {
        val size = 80
        val lineArt = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            val canvas = Canvas(this)
            val paint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 8f
            }
            canvas.drawLine(0f, 40f, 80f, 40f, paint)
        }
        val overlay = ImageProcessor.createTransparentLineArtOverlay(lineArt)
        assertEquals(0, Color.alpha(overlay.getPixel(10, 10)))
        assertTrue(Color.alpha(overlay.getPixel(40, 40)) > 220)

        val colorLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.YELLOW)
        }
        val strokeLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.TRANSPARENT)
        }
        FreeDrawingEngine.applyStroke(
            strokeLayer,
            FreeStroke(
                points = listOf(StrokePoint(10f, 10f), StrokePoint(70f, 70f)),
                colorArgb = Color.MAGENTA,
                radiusPx = 6f,
                isEraser = false
            )
        )

        val composited = ImageProcessor.compositeLayers(colorLayer, strokeLayer, overlay)
        // Diagonal stroke pixel (20,20) shows magenta, yellow area (70,10) shows yellow,
        // and black line at (40,40) remains black on top of both!
        assertEquals(Color.MAGENTA, composited.getPixel(20, 20))
        assertEquals(Color.YELLOW, composited.getPixel(70, 10))
        val linePixel = composited.getPixel(40, 40)
        assertTrue(
            "Black outline must stay dark above strokes, got 0x${Integer.toHexString(linePixel)} overlay=0x${Integer.toHexString(overlay.getPixel(40, 40))}",
            Color.red(linePixel) < 30
        )

        lineArt.recycle()
        overlay.recycle()
        colorLayer.recycle()
        strokeLayer.recycle()
        composited.recycle()
    }

    @Test
    fun `undo and redo preserve previous coloring across fill stroke and clear`() = runTest {
        val size = 128
        val lineArt = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            val canvas = Canvas(this)
            val paint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRect(20f, 20f, 108f, 108f, paint)
        }

        val manager = DrawingLayerManager(workSize = size)
        manager.initialize(lineArt)

        assertTrue(manager.floodFillAt(0.5f, 0.5f, Color.GREEN))
        assertEquals(Color.GREEN, manager.colorLayer!!.getPixel(64, 64))

        assertTrue(
            manager.commitStroke(
                listOf(StrokePoint(0.3f, 0.3f), StrokePoint(0.7f, 0.7f)),
                Color.BLUE,
                BrushSize.MEDIUM,
                isEraser = false
            )
        )
        assertEquals(Color.BLUE, manager.strokeLayer!!.getPixel(64, 64))

        // Undo stroke -> stroke gone, fill preserved!
        assertTrue(manager.undo())
        assertEquals(0, Color.alpha(manager.strokeLayer!!.getPixel(64, 64)))
        assertEquals(Color.GREEN, manager.colorLayer!!.getPixel(64, 64))

        // Undo fill -> restored to white
        assertTrue(manager.undo())
        assertEquals(Color.WHITE, manager.colorLayer!!.getPixel(64, 64))

        // Redo fill + stroke
        assertTrue(manager.redo())
        assertEquals(Color.GREEN, manager.colorLayer!!.getPixel(64, 64))
        assertTrue(manager.redo())
        assertEquals(Color.BLUE, manager.strokeLayer!!.getPixel(64, 64))

        // Clear and Undo Clear
        assertTrue(manager.clearAll())
        assertEquals(Color.WHITE, manager.colorLayer!!.getPixel(64, 64))
        assertEquals(0, Color.alpha(manager.strokeLayer!!.getPixel(64, 64)))
        assertTrue(manager.undo())
        assertEquals(Color.GREEN, manager.colorLayer!!.getPixel(64, 64))
        assertEquals(Color.BLUE, manager.strokeLayer!!.getPixel(64, 64))

        manager.release()
        lineArt.recycle()
    }

    @Test
    fun `all 20 coloring pages exist and flood fill without leaking into outer background`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pages = CatalogRepository.pages
        assertEquals("Catalog must contain exactly 20 pages", 20, pages.size)

        for (page in pages) {
            val bmp = context.assets.open(page.assetPath).use { BitmapFactory.decodeStream(it) }
            assertEquals("Page ${page.id} width must be 2048", 2048, bmp.width)
            assertEquals("Page ${page.id} height must be 2048", 2048, bmp.height)

            val manager = DrawingLayerManager(workSize = 512)
            manager.initialize(bmp)

            // Find an interior white pixel that isn't connected to the outer background at (2,2)
            val colorBmp = manager.colorLayer!!
            val lum = ImageProcessor.extractLuminanceMap(
                Bitmap.createScaledBitmap(bmp, 512, 512, true)
            )
            // First mark outer background on a probe copy so we pick a guaranteed interior seed
            val probePixels = IntArray(512 * 512)
            colorBmp.getPixels(probePixels, 0, 512, 0, 0, 512, 512)
            FloodFillEngine.floodFillPixels(probePixels, lum, 512, 512, 2, 2, Color.GRAY)

            var seedX = -1
            var seedY = -1
            outer@ for (y in 80 until 430 step 7) {
                for (x in 80 until 430 step 7) {
                    val idx = y * 512 + x
                    if (probePixels[idx] == Color.WHITE && (lum[idx].toInt() and 0xFF) >= 200) {
                        seedX = x
                        seedY = y
                        break@outer
                    }
                }
            }
            assertTrue("No enclosed interior region found for ${page.id}", seedX >= 0)

            val filled = manager.floodFillAt(seedX / 512f, seedY / 512f, Color.CYAN)
            assertTrue("Flood fill failed for ${page.id}", filled)
            assertEquals(Color.CYAN, manager.colorLayer!!.getPixel(seedX, seedY))
            assertNotEquals(
                "Flood fill leaked to outer corner for ${page.id}",
                Color.CYAN,
                manager.colorLayer!!.getPixel(2, 2)
            )

            manager.release()
            bmp.recycle()
        }
    }

    @Test
    fun `mediastore export creates unique png file name and writes bitmap`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name1 = MediaStoreExporter.buildUniqueFileName("Fire truck", 1700000000000L)
        val name2 = MediaStoreExporter.buildUniqueFileName("Fire truck", 1700000000001L)
        assertTrue(name1.startsWith("maz_fire_truck_"))
        assertTrue(name1.endsWith(".png"))
        assertNotEquals(name1, name2)

        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val result = MediaStoreExporter.exportPngToGallery(context, bmp, "Butterfly")
        assertTrue("Expected MediaStore export success in Robolectric", result is ExportResult.Success)
        bmp.recycle()
    }
}
