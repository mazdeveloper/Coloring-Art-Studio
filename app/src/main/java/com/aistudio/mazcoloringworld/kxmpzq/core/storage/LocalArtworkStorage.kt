package com.aistudio.mazcoloringworld.kxmpzq.core.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.math.roundToInt

data class SavedLayerPaths(
    val thumbnailPath: String,
    val colorLayerPath: String,
    val strokeLayerPath: String
)

/**
 * Persists user coloring layers, stroke layers, and rendered thumbnails in app-private storage
 * using atomic temp-file replacement so saved drawings survive app restarts or abrupt kills
 * without partial/corrupt PNGs.
 */
class LocalArtworkStorage(private val context: Context) {

    private val drawingsDir: File
        get() = File(context.filesDir, "saved_drawings").apply { mkdirs() }

    suspend fun saveDrawingFiles(
        drawingId: String,
        colorLayer: Bitmap,
        strokeLayer: Bitmap,
        compositedPreview: Bitmap
    ): SavedLayerPaths = withContext(Dispatchers.IO) {
        val folder = File(drawingsDir, drawingId).apply { mkdirs() }
        cleanupStaleTemps(folder)

        val colorFile = File(folder, "color_layer.png")
        val strokeFile = File(folder, "stroke_layer.png")
        val thumbFile = File(folder, "thumbnail.png")

        writePngAtomic(colorLayer, colorFile)
        writePngAtomic(strokeLayer, strokeFile)

        val thumbBitmap = scaleForThumbnail(compositedPreview, maxSide = 512)
        try {
            writePngAtomic(thumbBitmap, thumbFile)
        } finally {
            if (thumbBitmap !== compositedPreview) {
                thumbBitmap.recycle()
            }
        }

        SavedLayerPaths(
            thumbnailPath = thumbFile.absolutePath,
            colorLayerPath = colorFile.absolutePath,
            strokeLayerPath = strokeFile.absolutePath
        )
    }

    suspend fun loadBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching {
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }

    suspend fun loadAssetBitmap(assetPath: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    suspend fun deleteDrawingFiles(drawingId: String) = withContext(Dispatchers.IO) {
        val folder = File(drawingsDir, drawingId)
        if (folder.exists()) {
            folder.deleteRecursively()
        }
    }

    private fun scaleForThumbnail(source: Bitmap, maxSide: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxSide && h <= maxSide) return source
        val scale = maxSide.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * scale).roundToInt().coerceAtLeast(1)
        val targetH = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun cleanupStaleTemps(folder: File) {
        folder.listFiles()?.forEach { child ->
            if (child.name.endsWith(".tmp")) {
                child.delete()
            }
        }
    }

    private fun writePngAtomic(bitmap: Bitmap, targetFile: File) {
        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.${System.nanoTime()}.tmp")
        try {
            FileOutputStream(tmpFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("Failed to compress PNG to ${tmpFile.name}")
                }
                out.flush()
                runCatching { out.fd.sync() }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    Files.move(
                        tmpFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                } catch (_: Exception) {
                    Files.move(
                        tmpFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                }
            } else {
                if (targetFile.exists() && !tmpFile.renameTo(targetFile)) {
                    targetFile.delete()
                }
                if (tmpFile.exists() && !tmpFile.renameTo(targetFile)) {
                    throw IOException("Failed to move ${tmpFile.name} to ${targetFile.name}")
                }
            }
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        }
    }
}
