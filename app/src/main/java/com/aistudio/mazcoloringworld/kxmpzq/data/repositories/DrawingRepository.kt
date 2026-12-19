package com.aistudio.mazcoloringworld.kxmpzq.data.repositories

import android.graphics.Bitmap
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.LocalArtworkStorage
import com.aistudio.mazcoloringworld.kxmpzq.data.local.SavedDrawingDao
import com.aistudio.mazcoloringworld.kxmpzq.data.local.SavedDrawingEntity
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.ColoringPage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.models.SavedDrawing
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

class DrawingRepository(
    private val dao: SavedDrawingDao,
    private val storage: LocalArtworkStorage
) {
    private val saveMutex = Mutex()

    /**
     * Active drawings shown in Gallery and Category progress badges (excludes untouched/cleared blank pages).
     */
    val savedDrawings: Flow<List<SavedDrawing>> = dao.observeActiveDrawings().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getSavedDrawing(id: String): SavedDrawing? =
        dao.getById(id)?.toDomain()

    suspend fun getSavedDrawingByPageId(pageId: String): SavedDrawing? =
        dao.getLatestByPageId(pageId)?.toDomain()

    suspend fun loadLayers(drawing: SavedDrawing): Pair<Bitmap?, Bitmap?> {
        val colorBmp = storage.loadBitmap(drawing.colorLayerPath)
        val strokeBmp = storage.loadBitmap(drawing.strokeLayerPath)
        return colorBmp to strokeBmp
    }

    suspend fun loadSourcePageBitmap(assetPath: String): Bitmap? =
        storage.loadAssetBitmap(assetPath)

    suspend fun saveDrawing(
        existingDrawingId: String?,
        page: ColoringPage,
        colorLayer: Bitmap,
        strokeLayer: Bitmap,
        compositedPreview: Bitmap,
        status: DrawingStatus = DrawingStatus.IN_PROGRESS,
        reuseLatestByPageId: Boolean = true
    ): SavedDrawing = withContext(NonCancellable) {
        saveMutex.withLock {
            val now = System.currentTimeMillis()
            val existing = existingDrawingId?.let { dao.getById(it) }
                ?: if (reuseLatestByPageId) dao.getLatestByPageId(page.id) else null
            val id = existing?.id ?: existingDrawingId ?: UUID.randomUUID().toString()

            val paths = storage.saveDrawingFiles(
                drawingId = id,
                colorLayer = colorLayer,
                strokeLayer = strokeLayer,
                compositedPreview = compositedPreview
            )
            val entity = SavedDrawingEntity(
                id = id,
                pageId = page.id,
                categoryId = page.categoryId.name,
                sourceAssetPath = page.assetPath,
                titleEn = page.englishName,
                titleAr = page.arabicName,
                thumbnailPath = paths.thumbnailPath,
                colorLayerPath = paths.colorLayerPath,
                strokeLayerPath = paths.strokeLayerPath,
                width = colorLayer.width,
                height = colorLayer.height,
                status = status.name,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            dao.upsert(entity)
            entity.toDomain()
        }
    }

    suspend fun deleteDrawing(drawingId: String) = withContext(NonCancellable) {
        saveMutex.withLock {
            dao.deleteById(drawingId)
            storage.deleteDrawingFiles(drawingId)
        }
    }

    private fun SavedDrawingEntity.toDomain(): SavedDrawing {
        val fallbackAsset = CatalogRepository.getPageById(pageId)?.assetPath.orEmpty()
        return SavedDrawing(
            id = id,
            pageId = pageId,
            categoryId = runCatching { CategoryId.valueOf(categoryId) }.getOrDefault(CategoryId.ANIMALS),
            sourceAssetPath = sourceAssetPath.ifBlank { fallbackAsset },
            titleEn = titleEn,
            titleAr = titleAr,
            thumbnailPath = thumbnailPath,
            colorLayerPath = colorLayerPath,
            strokeLayerPath = strokeLayerPath,
            width = if (width > 0) width else 1024,
            height = if (height > 0) height else 1024,
            status = DrawingStatus.fromName(status),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = updatedAtMillis
        )
    }
}
