package com.aistudio.mazcoloringworld.kxmpzq.coloring

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

data class PersistenceSnapshot(
    val colorLayer: Bitmap,
    val strokeLayer: Bitmap,
    val compositedPreview: Bitmap,
    val status: DrawingStatus
)

/**
 * Coordinates the 3-layer coloring workspace:
 * - Layer 1: [colorLayer] (opaque white paper + flood-filled regions)
 * - Layer 2: [strokeLayer] (transparent ARGB freehand drawing strokes)
 * - Layer 3: [lineArtOverlay] (transparent black outlines rendered on top)
 *
 * Works at an interactive working size (max side 1024px, preserving source aspect ratio)
 * for instant <25ms flood fills and keeps the original full-res source overlay for crisp exports.
 */
class DrawingLayerManager(
    val workSize: Int = DEFAULT_WORK_SIZE
) {
    private val mutex = Mutex()
    private val history = UndoRedoManager()

    var colorLayer: Bitmap? = null
        private set
    var strokeLayer: Bitmap? = null
        private set
    var lineArtOverlay: Bitmap? = null
        private set
    private var fullResOverlay: Bitmap? = null
    private var lineArtLuminance: ByteArray? = null
    var isBlankCanvas: Boolean = false
        private set
    @Volatile
    private var releasePending: Boolean = false

    val aspectRatio: Float
        get() {
            val c = colorLayer ?: return 1f
            if (c.width <= 0 || c.height <= 0) return 1f
            return c.width.toFloat() / c.height.toFloat()
        }

    val canUndo: Boolean get() = history.canUndo
    val canRedo: Boolean get() = history.canRedo

    suspend fun initialize(
        sourceLineArt: Bitmap,
        restoredColorLayer: Bitmap? = null,
        restoredStrokeLayer: Bitmap? = null
    ) = withContext(Dispatchers.Default) {
        mutex.withLock {
            releaseUnlocked()
            isBlankCanvas = false

            val fullOverlay = ImageProcessor.createTransparentLineArtOverlay(sourceLineArt)
            fullResOverlay = fullOverlay

            val (targetW, targetH) = computeWorkingDimensions(
                sourceLineArt.width,
                sourceLineArt.height,
                workSize
            )

            val scaledLineArt = if (sourceLineArt.width == targetW && sourceLineArt.height == targetH) {
                sourceLineArt
            } else {
                Bitmap.createScaledBitmap(sourceLineArt, targetW, targetH, true)
            }
            lineArtLuminance = ImageProcessor.extractLuminanceMap(scaledLineArt)
            lineArtOverlay = if (fullOverlay.width == targetW && fullOverlay.height == targetH) {
                fullOverlay
            } else {
                Bitmap.createScaledBitmap(fullOverlay, targetW, targetH, true)
            }
            if (scaledLineArt !== sourceLineArt) {
                scaledLineArt.recycle()
            }

            colorLayer = if (restoredColorLayer != null) {
                ensureWorkingSize(
                    restoredColorLayer,
                    targetW,
                    targetH,
                    Bitmap.Config.ARGB_8888,
                    fillWhite = false
                )
            } else {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.WHITE)
                }
            }

            strokeLayer = if (restoredStrokeLayer != null) {
                ensureWorkingSize(
                    restoredStrokeLayer,
                    targetW,
                    targetH,
                    Bitmap.Config.ARGB_8888,
                    fillWhite = false
                )
            } else {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.TRANSPARENT)
                }
            }
            history.clear()
        }
    }

    /**
     * Initializes a completely blank white canvas (no preloaded picture or outlines)
     * for Whiteboard freehand drawing mode, optionally restoring saved artwork layers.
     */
    suspend fun initializeBlank(
        width: Int = DEFAULT_WHITEBOARD_WIDTH,
        height: Int = DEFAULT_WHITEBOARD_HEIGHT,
        restoredColorLayer: Bitmap? = null,
        restoredStrokeLayer: Bitmap? = null
    ) = withContext(Dispatchers.Default) {
        mutex.withLock {
            releaseUnlocked()
            isBlankCanvas = true

            val targetW = width.coerceAtLeast(1)
            val targetH = height.coerceAtLeast(1)
            fullResOverlay = null
            lineArtLuminance = null
            lineArtOverlay = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.TRANSPARENT)
            }

            colorLayer = if (restoredColorLayer != null) {
                ensureWorkingSize(
                    restoredColorLayer,
                    targetW,
                    targetH,
                    Bitmap.Config.ARGB_8888,
                    fillWhite = false
                )
            } else {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.WHITE)
                }
            }

            strokeLayer = if (restoredStrokeLayer != null) {
                ensureWorkingSize(
                    restoredStrokeLayer,
                    targetW,
                    targetH,
                    Bitmap.Config.ARGB_8888,
                    fillWhite = false
                )
            } else {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.TRANSPARENT)
                }
            }
            history.clear()
        }
    }

    suspend fun floodFillAt(normX: Float, normY: Float, colorArgb: Int): Boolean =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                val colorBmp = colorLayer ?: return@withLock false
                val px = (normX.coerceIn(0f, 0.9999f) * colorBmp.width).toInt()
                val py = (normY.coerceIn(0f, 0.9999f) * colorBmp.height).toInt()

                val w = colorBmp.width
                val h = colorBmp.height
                val beforeAll = IntArray(w * h)
                colorBmp.getPixels(beforeAll, 0, w, 0, 0, w, h)
                val working = beforeAll.copyOf()

                val result = FloodFillEngine.floodFillPixels(
                    colorPixels = working,
                    lineArtLuminance = lineArtLuminance,
                    width = w,
                    height = h,
                    startX = px,
                    startY = py,
                    replacementColor = colorArgb
                )
                if (!result.changed) return@withLock false

                val bounds = result.dirtyBounds
                colorBmp.setPixels(
                    working,
                    bounds.top * w + bounds.left,
                    w,
                    bounds.left,
                    bounds.top,
                    bounds.width(),
                    bounds.height()
                )
                val beforePatch = extractSubRect(beforeAll, w, bounds)
                val afterPatch = extractSubRect(working, w, bounds)
                history.record(
                    HistoryEntry(
                        listOf(LayerDelta(LayerTarget.COLOR_LAYER, bounds, beforePatch, afterPatch))
                    )
                )
                true
            }
        }

    suspend fun commitStroke(
        normalizedPoints: List<StrokePoint>,
        colorArgb: Int,
        brushSize: BrushSize,
        isEraser: Boolean,
        isPencil: Boolean = false
    ): Boolean = withContext(Dispatchers.Default) {
        mutex.withLock {
            val strokeBmp = strokeLayer ?: return@withLock false
            val colorBmp = colorLayer ?: return@withLock false
            if (normalizedPoints.isEmpty()) return@withLock false

            val pixelPoints = normalizedPoints.map { pt ->
                StrokePoint(
                    pt.x.coerceIn(0f, 1f) * strokeBmp.width,
                    pt.y.coerceIn(0f, 1f) * strokeBmp.height
                )
            }
            val radiusPx = brushSize.pixelRadius * (strokeBmp.width / 1024f)

            val bounds = computeStrokeBounds(pixelPoints, radiusPx, strokeBmp.width, strokeBmp.height)
            if (bounds.isEmpty) return@withLock false

            val deltas = mutableListOf<LayerDelta>()

            val beforeStroke = UndoRedoManager.readPatch(strokeBmp, bounds)
            FreeDrawingEngine.applyStroke(
                strokeBmp,
                FreeStroke(pixelPoints, colorArgb, radiusPx, isEraser, isPencil)
            )
            val afterStroke = UndoRedoManager.readPatch(strokeBmp, bounds)
            deltas += LayerDelta(LayerTarget.STROKE_LAYER, bounds, beforeStroke, afterStroke)

            if (isEraser) {
                val beforeColor = UndoRedoManager.readPatch(colorBmp, bounds)
                FreeDrawingEngine.eraseColorLayer(colorBmp, pixelPoints, radiusPx)
                val afterColor = UndoRedoManager.readPatch(colorBmp, bounds)
                deltas += LayerDelta(LayerTarget.COLOR_LAYER, bounds, beforeColor, afterColor)
            }

            history.record(HistoryEntry(deltas))
            true
        }
    }

    suspend fun clearAll(): Boolean = withContext(Dispatchers.Default) {
        mutex.withLock {
            val colorBmp = colorLayer ?: return@withLock false
            val strokeBmp = strokeLayer ?: return@withLock false
            val fullRect = Rect(0, 0, colorBmp.width, colorBmp.height)

            val beforeColor = UndoRedoManager.readPatch(colorBmp, fullRect)
            val beforeStroke = UndoRedoManager.readPatch(strokeBmp, fullRect)

            colorBmp.eraseColor(Color.WHITE)
            strokeBmp.eraseColor(Color.TRANSPARENT)

            val afterColor = UndoRedoManager.readPatch(colorBmp, fullRect)
            val afterStroke = UndoRedoManager.readPatch(strokeBmp, fullRect)

            history.record(
                HistoryEntry(
                    listOf(
                        LayerDelta(LayerTarget.COLOR_LAYER, fullRect, beforeColor, afterColor),
                        LayerDelta(LayerTarget.STROKE_LAYER, fullRect, beforeStroke, afterStroke)
                    )
                )
            )
            true
        }
    }

    suspend fun undo(): Boolean = withContext(Dispatchers.Default) {
        mutex.withLock {
            val c = colorLayer ?: return@withLock false
            val s = strokeLayer ?: return@withLock false
            history.undo(c, s)
        }
    }

    suspend fun redo(): Boolean = withContext(Dispatchers.Default) {
        mutex.withLock {
            val c = colorLayer ?: return@withLock false
            val s = strokeLayer ?: return@withLock false
            history.redo(c, s)
        }
    }

    /**
     * Renders a crisp composited bitmap for thumbnail, gallery preview, or full-res PNG export.
     */
    suspend fun renderComposited(highResolution: Boolean): Bitmap? = withContext(Dispatchers.Default) {
        mutex.withLock {
            val c = colorLayer ?: return@withLock null
            val s = strokeLayer ?: return@withLock null
            val overlay = if (highResolution) {
                fullResOverlay ?: lineArtOverlay
            } else {
                lineArtOverlay
            } ?: return@withLock null

            ImageProcessor.compositeLayers(
                colorLayer = c,
                strokeLayer = s,
                lineArtOverlay = overlay,
                targetWidth = overlay.width,
                targetHeight = overlay.height
            )
        }
    }

    suspend fun snapshotLayers(): Pair<Bitmap, Bitmap>? = withContext(Dispatchers.Default) {
        mutex.withLock {
            val c = colorLayer ?: return@withLock null
            val s = strokeLayer ?: return@withLock null
            val cCopy = c.copy(Bitmap.Config.ARGB_8888, false)
            val sCopy = s.copy(Bitmap.Config.ARGB_8888, false)
            cCopy to sCopy
        }
    }

    /**
     * Captures an immutable, self-contained snapshot of all layers, the composited preview,
     * and the evaluated [DrawingStatus] for asynchronous background persistence.
     */
    suspend fun capturePersistenceSnapshot(): PersistenceSnapshot? = withContext(Dispatchers.Default) {
        mutex.withLock {
            try {
                buildSnapshotUnlocked()
            } finally {
                if (releasePending) {
                    releasePending = false
                    releaseUnlocked()
                }
            }
        }
    }

    /**
     * Non-suspending best-effort snapshot used right before releasing layers in ViewModel.onCleared().
     */
    fun capturePersistenceSnapshotImmediate(): PersistenceSnapshot? {
        if (!mutex.tryLock()) return null
        return try {
            buildSnapshotUnlocked()
        } finally {
            mutex.unlock()
        }
    }

    private fun buildSnapshotUnlocked(): PersistenceSnapshot? {
        val c = colorLayer?.takeIf { !it.isRecycled } ?: return null
        val s = strokeLayer?.takeIf { !it.isRecycled } ?: return null
        val overlay = lineArtOverlay?.takeIf { !it.isRecycled } ?: return null

        val status = evaluateStatus(c, s, lineArtLuminance)
        val cCopy = c.copy(Bitmap.Config.ARGB_8888, false)
        val sCopy = s.copy(Bitmap.Config.ARGB_8888, false)
        val preview = ImageProcessor.compositeLayers(
            colorLayer = c,
            strokeLayer = s,
            lineArtOverlay = overlay,
            targetWidth = overlay.width,
            targetHeight = overlay.height
        )
        return PersistenceSnapshot(
            colorLayer = cCopy,
            strokeLayer = sCopy,
            compositedPreview = preview,
            status = status
        )
    }

    private fun evaluateStatus(
        colorBmp: Bitmap,
        strokeBmp: Bitmap,
        luminance: ByteArray?
    ): DrawingStatus {
        val w = colorBmp.width
        val h = colorBmp.height
        val colorPixels = IntArray(w * h)
        val strokePixels = IntArray(w * h)
        colorBmp.getPixels(colorPixels, 0, w, 0, 0, w, h)
        strokeBmp.getPixels(strokePixels, 0, w, 0, 0, w, h)

        var anyColored = false
        var fillableSampled = 0
        var coloredSampled = 0

        for (y in 0 until h) {
            val rowOffset = y * w
            val sampleY = (y and 3) == 0
            for (x in 0 until w) {
                val idx = rowOffset + x
                val c = colorPixels[idx]
                val sAlpha = Color.alpha(strokePixels[idx])
                val isPixelColored = (c != Color.WHITE && Color.alpha(c) > 0) || sAlpha > 0
                if (isPixelColored) {
                    anyColored = true
                }
                if (sampleY && (x and 3) == 0) {
                    val isLineArt = luminance != null && idx < luminance.size &&
                        (luminance[idx].toInt() and 0xFF) < 120
                    if (!isLineArt) {
                        fillableSampled++
                        if (isPixelColored) {
                            coloredSampled++
                        }
                    }
                }
            }
        }

        if (!anyColored) return DrawingStatus.NOT_STARTED
        if (isBlankCanvas) return DrawingStatus.IN_PROGRESS
        val ratio = if (fillableSampled > 0) coloredSampled.toFloat() / fillableSampled else 0f
        return if (ratio >= 0.45f) DrawingStatus.COMPLETED else DrawingStatus.IN_PROGRESS
    }

    fun release() {
        if (mutex.tryLock()) {
            try {
                releasePending = false
                releaseUnlocked()
            } finally {
                mutex.unlock()
            }
        } else {
            releasePending = true
        }
    }

    private fun releaseUnlocked() {
        history.clear()
        colorLayer?.recycle()
        strokeLayer?.recycle()
        val workOverlay = lineArtOverlay
        val fullOverlay = fullResOverlay
        workOverlay?.recycle()
        if (fullOverlay != null && fullOverlay !== workOverlay) {
            fullOverlay.recycle()
        }
        colorLayer = null
        strokeLayer = null
        lineArtOverlay = null
        fullResOverlay = null
        lineArtLuminance = null
        isBlankCanvas = false
    }

    private fun computeWorkingDimensions(srcW: Int, srcH: Int, maxSide: Int): Pair<Int, Int> {
        if (srcW <= 0 || srcH <= 0) return maxSide to maxSide
        if (srcW == srcH) return maxSide to maxSide
        val scale = maxSide.toFloat() / maxOf(srcW, srcH).toFloat()
        return (srcW * scale).roundToInt().coerceAtLeast(1) to
            (srcH * scale).roundToInt().coerceAtLeast(1)
    }

    private fun ensureWorkingSize(
        src: Bitmap,
        targetW: Int,
        targetH: Int,
        config: Bitmap.Config,
        fillWhite: Boolean
    ): Bitmap {
        return if (src.width == targetW && src.height == targetH && src.isMutable) {
            src.copy(config, true)
        } else {
            val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
            if (scaled.isMutable && scaled.config == config) scaled
            else scaled.copy(config, true).also {
                if (scaled !== src) scaled.recycle()
            }
        }.also {
            if (fillWhite) it.eraseColor(Color.WHITE)
        }
    }

    private fun extractSubRect(fullPixels: IntArray, fullWidth: Int, bounds: Rect): IntArray {
        val w = bounds.width()
        val h = bounds.height()
        val out = IntArray(w * h)
        for (row in 0 until h) {
            val srcPos = (bounds.top + row) * fullWidth + bounds.left
            System.arraycopy(fullPixels, srcPos, out, row * w, w)
        }
        return out
    }

    private fun computeStrokeBounds(
        points: List<StrokePoint>,
        radiusPx: Float,
        maxWidth: Int,
        maxHeight: Int
    ): Rect {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
        val pad = ceil(radiusPx + 6f).toInt()
        return Rect(
            (floor(minX).toInt() - pad).coerceIn(0, maxWidth),
            (floor(minY).toInt() - pad).coerceIn(0, maxHeight),
            (ceil(maxX).toInt() + pad).coerceIn(0, maxWidth),
            (ceil(maxY).toInt() + pad).coerceIn(0, maxHeight)
        )
    }

    companion object {
        const val DEFAULT_WORK_SIZE = 1024
        const val DEFAULT_WHITEBOARD_WIDTH = 1280
        const val DEFAULT_WHITEBOARD_HEIGHT = 720
    }
}
