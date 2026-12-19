package com.aistudio.mazcoloringworld.kxmpzq.coloring

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect

enum class LayerTarget {
    COLOR_LAYER,
    STROKE_LAYER
}

/**
 * Compact pixel-patch delta for a single layer modification.
 * Storing only the changed [bounds] keeps undo/redo memory footprint small.
 */
data class LayerDelta(
    val target: LayerTarget,
    val bounds: Rect,
    val beforePixels: IntArray,
    val afterPixels: IntArray
) {
    val byteSize: Int
        get() = (beforePixels.size + afterPixels.size) * 4

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LayerDelta) return false
        return target == other.target &&
            bounds == other.bounds &&
            beforePixels.contentEquals(other.beforePixels) &&
            afterPixels.contentEquals(other.afterPixels)
    }

    override fun hashCode(): Int {
        var result = target.hashCode()
        result = 31 * result + bounds.hashCode()
        result = 31 * result + beforePixels.contentHashCode()
        result = 31 * result + afterPixels.contentHashCode()
        return result
    }
}

data class HistoryEntry(
    val deltas: List<LayerDelta>
) {
    val totalBytes: Int
        get() = deltas.sumOf { it.byteSize }
}

/**
 * Memory-bounded Undo/Redo stack supporting multi-layer operations
 * (Flood Fill, Freehand Draw, Eraser across both layers, and Clear Page).
 */
class UndoRedoManager(
    private val maxEntries: Int = 25,
    private val maxMemoryBytes: Int = 36 * 1024 * 1024
) {
    private val undoStack = ArrayDeque<HistoryEntry>()
    private val redoStack = ArrayDeque<HistoryEntry>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    fun record(entry: HistoryEntry) {
        if (entry.deltas.isEmpty()) return
        redoStack.clear()
        undoStack.addLast(entry)
        trimToBudget()
    }

    fun undo(colorBitmap: Bitmap, strokeBitmap: Bitmap): Boolean {
        val entry = undoStack.removeLastOrNull() ?: return false
        for (delta in entry.deltas.asReversed()) {
            val bmp = if (delta.target == LayerTarget.COLOR_LAYER) colorBitmap else strokeBitmap
            writePatch(bmp, delta.bounds, delta.beforePixels)
        }
        redoStack.addLast(entry)
        return true
    }

    fun redo(colorBitmap: Bitmap, strokeBitmap: Bitmap): Boolean {
        val entry = redoStack.removeLastOrNull() ?: return false
        for (delta in entry.deltas) {
            val bmp = if (delta.target == LayerTarget.COLOR_LAYER) colorBitmap else strokeBitmap
            writePatch(bmp, delta.bounds, delta.afterPixels)
        }
        undoStack.addLast(entry)
        return true
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    private fun trimToBudget() {
        while (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
        var total = undoStack.sumOf { it.totalBytes }
        while (total > maxMemoryBytes && undoStack.size > 1) {
            val removed = undoStack.removeFirst()
            total -= removed.totalBytes
        }
    }

    companion object {
        private val srcCopyPaint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
        }

        fun readPatch(bitmap: Bitmap, bounds: Rect): IntArray {
            if (bounds.isEmpty) return IntArray(0)
            val fullW = bitmap.width
            val fullH = bitmap.height
            val w = bounds.width()
            val h = bounds.height()
            val fullPixels = IntArray(fullW * fullH)
            bitmap.getPixels(fullPixels, 0, fullW, 0, 0, fullW, fullH)
            val patch = IntArray(w * h)
            for (row in 0 until h) {
                val srcOffset = (bounds.top + row) * fullW + bounds.left
                System.arraycopy(fullPixels, srcOffset, patch, row * w, w)
            }
            return patch
        }

        fun writePatch(bitmap: Bitmap, bounds: Rect, pixels: IntArray) {
            if (bounds.isEmpty || pixels.isEmpty()) return
            val fullW = bitmap.width
            val fullH = bitmap.height
            val w = bounds.width()
            val h = bounds.height()
            val fullPixels = IntArray(fullW * fullH)
            bitmap.getPixels(fullPixels, 0, fullW, 0, 0, fullW, fullH)
            for (row in 0 until h) {
                val dstOffset = (bounds.top + row) * fullW + bounds.left
                System.arraycopy(pixels, row * w, fullPixels, dstOffset, w)
            }
            bitmap.setPixels(fullPixels, 0, fullW, 0, 0, fullW, fullH)
        }
    }
}
