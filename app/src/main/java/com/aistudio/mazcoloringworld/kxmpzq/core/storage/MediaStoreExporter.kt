package com.aistudio.mazcoloringworld.kxmpzq.core.storage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ExportResult {
    data class Success(val uri: Uri, val fileName: String) : ExportResult
    data class Failure(val reason: String) : ExportResult
}

/**
 * Exports composited high-resolution PNG artwork to the Android device Photos / Pictures gallery
 * using MediaStore (zero storage permissions required on Android 10+).
 */
object MediaStoreExporter {

    suspend fun exportPngToGallery(
        context: Context,
        bitmap: Bitmap,
        drawingTitle: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): ExportResult = withContext(Dispatchers.IO) {
        val fileName = buildUniqueFileName(drawingTitle, timestampMillis)
        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/ColoringArtStudio"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        var insertedUri: Uri? = null
        try {
            insertedUri = resolver.insert(collection, values)
                ?: return@withContext ExportResult.Failure("Failed to create MediaStore record")

            val outputStream = resolver.openOutputStream(insertedUri)
                ?: throw IOException("Unable to open output stream for $insertedUri")

            outputStream.use { stream ->
                val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                if (!ok) throw IOException("Bitmap PNG compression returned false")
                stream.flush()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val update = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(insertedUri, update, null, null)
            }

            ExportResult.Success(insertedUri, fileName)
        } catch (e: Exception) {
            insertedUri?.let { uri ->
                runCatching { resolver.delete(uri, null, null) }
            }
            ExportResult.Failure(e.message ?: "Export failed")
        }
    }

    fun buildUniqueFileName(title: String, timestampMillis: Long): String {
        val safeTitle = title
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "coloring" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(timestampMillis))
        return "maz_${safeTitle}_$stamp.png"
    }
}
