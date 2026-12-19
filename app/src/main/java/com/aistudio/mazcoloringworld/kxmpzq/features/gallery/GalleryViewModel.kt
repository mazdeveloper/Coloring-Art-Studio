package com.aistudio.mazcoloringworld.kxmpzq.features.gallery

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ImageProcessor
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.ExportResult
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.MediaStoreExporter
import com.aistudio.mazcoloringworld.kxmpzq.data.models.SavedDrawing
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface GalleryEvent {
    data class ShowMessage(@StringRes val messageRes: Int) : GalleryEvent
    data class LaunchShareIntent(val intent: Intent) : GalleryEvent
}

class GalleryViewModel(
    private val drawingRepository: DrawingRepository,
    private val soundManager: SoundManager
) : ViewModel() {

    val drawings: StateFlow<List<SavedDrawing>> = drawingRepository.savedDrawings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _events = MutableSharedFlow<GalleryEvent>()
    val events: SharedFlow<GalleryEvent> = _events.asSharedFlow()

    fun deleteDrawing(drawingId: String) {
        viewModelScope.launch {
            soundManager.playTapPop()
            drawingRepository.deleteDrawing(drawingId)
        }
    }

    fun exportDrawing(context: Context, drawing: SavedDrawing) {
        viewModelScope.launch {
            val highRes = renderHighResDrawing(drawing)
            if (highRes == null) {
                _events.emit(GalleryEvent.ShowMessage(R.string.export_error))
                return@launch
            }
            try {
                when (MediaStoreExporter.exportPngToGallery(context, highRes, drawing.titleEn)) {
                    is ExportResult.Success -> {
                        soundManager.playSuccessChime()
                        _events.emit(GalleryEvent.ShowMessage(R.string.export_success))
                    }
                    is ExportResult.Failure -> {
                        _events.emit(GalleryEvent.ShowMessage(R.string.export_error))
                    }
                }
            } finally {
                highRes.recycle()
            }
        }
    }

    fun shareDrawing(context: Context, drawing: SavedDrawing) {
        viewModelScope.launch {
            val highRes = renderHighResDrawing(drawing) ?: return@launch
            val shareUri = try {
                withContext(Dispatchers.IO) {
                    val exportDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
                    val shareFile = File(exportDir, "maz_art_${drawing.id}.png")
                    FileOutputStream(shareFile).use { out ->
                        highRes.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.flush()
                    }
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        shareFile
                    )
                }
            } finally {
                highRes.recycle()
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(
                GalleryEvent.LaunchShareIntent(
                    Intent.createChooser(shareIntent, context.getString(R.string.gallery_share_chooser))
                )
            )
        }
    }

    private suspend fun renderHighResDrawing(drawing: SavedDrawing): Bitmap? =
        withContext(Dispatchers.Default) {
            val page = CatalogRepository.getPageById(drawing.pageId) ?: return@withContext null
            val isWhiteboard = page.id == CatalogRepository.WHITEBOARD_PAGE_ID || page.assetPath.isBlank()
            val (colorBmp, strokeBmp) = drawingRepository.loadLayers(drawing)
            if (colorBmp == null || strokeBmp == null) {
                colorBmp?.recycle()
                strokeBmp?.recycle()
                return@withContext null
            }

            if (isWhiteboard) {
                var blankOverlay: Bitmap? = null
                return@withContext try {
                    val outW = colorBmp.width.coerceAtLeast(1)
                    val outH = colorBmp.height.coerceAtLeast(1)
                    blankOverlay = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    ImageProcessor.compositeLayers(
                        colorLayer = colorBmp,
                        strokeLayer = strokeBmp,
                        lineArtOverlay = blankOverlay,
                        targetWidth = outW,
                        targetHeight = outH
                    )
                } finally {
                    colorBmp.recycle()
                    strokeBmp.recycle()
                    blankOverlay?.recycle()
                }
            }

            val sourceLineArt = drawingRepository.loadSourcePageBitmap(page.assetPath)
            if (sourceLineArt == null) {
                colorBmp.recycle()
                strokeBmp.recycle()
                return@withContext null
            }

            var overlay: Bitmap? = null
            try {
                overlay = ImageProcessor.createTransparentLineArtOverlay(sourceLineArt)
                ImageProcessor.compositeLayers(
                    colorLayer = colorBmp,
                    strokeLayer = strokeBmp,
                    lineArtOverlay = overlay,
                    targetWidth = overlay.width,
                    targetHeight = overlay.height
                )
            } finally {
                sourceLineArt.recycle()
                colorBmp.recycle()
                strokeBmp.recycle()
                overlay?.recycle()
            }
        }

    class Factory(
        private val drawingRepository: DrawingRepository,
        private val soundManager: SoundManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GalleryViewModel(drawingRepository, soundManager) as T
        }
    }
}
