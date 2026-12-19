package com.aistudio.mazcoloringworld.kxmpzq.features.coloring

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColorPalette
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColoringTool
import com.aistudio.mazcoloringworld.kxmpzq.coloring.DrawingLayerManager
import com.aistudio.mazcoloringworld.kxmpzq.coloring.PersistenceSnapshot
import com.aistudio.mazcoloringworld.kxmpzq.coloring.StrokePoint
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.ExportResult
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.MediaStoreExporter
import com.aistudio.mazcoloringworld.kxmpzq.data.models.ColoringPage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ColoringUiState(
    val isLoading: Boolean = true,
    val isWhiteboard: Boolean = false,
    val page: ColoringPage? = null,
    val savedDrawingId: String? = null,
    val status: DrawingStatus = DrawingStatus.NOT_STARTED,
    val activeTool: ColoringTool = ColoringTool.FILL,
    val selectedColor: Color = ColorPalette.defaultColor,
    val brushSize: BrushSize = BrushSize.MEDIUM,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isBusy: Boolean = false,
    val isSaving: Boolean = false,
    val canvasRevision: Int = 0,
    val loadError: Boolean = false
)

sealed interface ColoringEvent {
    data class ShowMessage(@StringRes val messageRes: Int) : ColoringEvent
}

class ColoringViewModel(
    private val pageId: String,
    private val initialSavedDrawingId: String?,
    private val drawingRepository: DrawingRepository,
    private val soundManager: SoundManager,
    private val persistenceScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : ViewModel() {

    val layerManager = DrawingLayerManager()

    private val isWhiteboard: Boolean = pageId == CatalogRepository.WHITEBOARD_PAGE_ID

    private val _uiState = MutableStateFlow(
        ColoringUiState(
            isWhiteboard = isWhiteboard,
            activeTool = if (isWhiteboard) ColoringTool.PENCIL else ColoringTool.FILL,
            savedDrawingId = initialSavedDrawingId
        )
    )
    val uiState: StateFlow<ColoringUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ColoringEvent>()
    val events: SharedFlow<ColoringEvent> = _events.asSharedFlow()

    private val persistMutex = Mutex()
    private var debounceJob: Job? = null
    private var activePersistJob: Job? = null
    @Volatile
    private var hasPendingAutoSave: Boolean = false
    @Volatile
    private var loadedPage: ColoringPage? = null
    @Volatile
    private var currentSavedDrawingId: String? = initialSavedDrawingId
    @Volatile
    private var reuseLatestByPageId: Boolean = true

    init {
        loadWorkspace()
    }

    private fun loadWorkspace() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = false, isWhiteboard = isWhiteboard) }
            val page = CatalogRepository.getPageById(pageId)
            if (page == null) {
                _uiState.update { it.copy(isLoading = false, loadError = true) }
                return@launch
            }

            // Always restore existing local progress for this drawing/page unless cleared
            val savedRecord = initialSavedDrawingId?.let { drawingRepository.getSavedDrawing(it) }
                ?: drawingRepository.getSavedDrawingByPageId(pageId)
            val restoredLayers = savedRecord?.let { drawingRepository.loadLayers(it) }

            if (isWhiteboard) {
                try {
                    layerManager.initializeBlank(
                        restoredColorLayer = restoredLayers?.first,
                        restoredStrokeLayer = restoredLayers?.second
                    )
                } finally {
                    restoredLayers?.first?.recycle()
                    restoredLayers?.second?.recycle()
                }
            } else {
                val sourceBmp = drawingRepository.loadSourcePageBitmap(page.assetPath)
                if (sourceBmp == null) {
                    restoredLayers?.first?.recycle()
                    restoredLayers?.second?.recycle()
                    _uiState.update { it.copy(isLoading = false, loadError = true) }
                    return@launch
                }

                try {
                    layerManager.initialize(
                        sourceLineArt = sourceBmp,
                        restoredColorLayer = restoredLayers?.first,
                        restoredStrokeLayer = restoredLayers?.second
                    )
                } finally {
                    sourceBmp.recycle()
                    restoredLayers?.first?.recycle()
                    restoredLayers?.second?.recycle()
                }
            }

            loadedPage = page
            currentSavedDrawingId = savedRecord?.id
            reuseLatestByPageId = true
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isWhiteboard = isWhiteboard,
                    page = page,
                    savedDrawingId = savedRecord?.id,
                    status = savedRecord?.status ?: DrawingStatus.NOT_STARTED,
                    activeTool = if (isWhiteboard && it.activeTool == ColoringTool.FILL) {
                        ColoringTool.PENCIL
                    } else {
                        it.activeTool
                    },
                    canUndo = layerManager.canUndo,
                    canRedo = layerManager.canRedo,
                    canvasRevision = it.canvasRevision + 1
                )
            }
        }
    }

    fun selectTool(tool: ColoringTool) {
        if (isWhiteboard && tool == ColoringTool.FILL) return
        soundManager.playTapPop()
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun selectColor(color: Color) {
        soundManager.playTapPop()
        _uiState.update { state ->
            val nextTool = if (state.activeTool == ColoringTool.ERASER) {
                if (isWhiteboard) ColoringTool.PENCIL else ColoringTool.DRAW
            } else {
                state.activeTool
            }
            state.copy(selectedColor = color, activeTool = nextTool)
        }
    }

    fun selectBrushSize(size: BrushSize) {
        soundManager.playTapPop()
        _uiState.update { it.copy(brushSize = size) }
    }

    fun onFillTap(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.isLoading || state.isBusy || state.activeTool != ColoringTool.FILL) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val changed = layerManager.floodFillAt(
                normX = normX,
                normY = normY,
                colorArgb = state.selectedColor.toArgb()
            )
            if (changed) {
                soundManager.playFillSplash()
                scheduleAutoSave(AUTO_SAVE_FILL_DEBOUNCE_MS)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    canUndo = layerManager.canUndo,
                    canRedo = layerManager.canRedo,
                    canvasRevision = if (changed) it.canvasRevision + 1 else it.canvasRevision
                )
            }
        }
    }

    fun onStrokeFinished(normalizedPoints: List<StrokePoint>) {
        val state = _uiState.value
        if (state.isLoading || normalizedPoints.isEmpty()) return
        val isEraser = state.activeTool == ColoringTool.ERASER
        val isPencil = state.activeTool == ColoringTool.PENCIL
        if (state.activeTool != ColoringTool.DRAW && !isPencil && !isEraser) return

        viewModelScope.launch {
            val changed = layerManager.commitStroke(
                normalizedPoints = normalizedPoints,
                colorArgb = state.selectedColor.toArgb(),
                brushSize = state.brushSize,
                isEraser = isEraser,
                isPencil = isPencil
            )
            if (changed) {
                scheduleAutoSave(AUTO_SAVE_STROKE_DEBOUNCE_MS)
            }
            _uiState.update {
                it.copy(
                    canUndo = layerManager.canUndo,
                    canRedo = layerManager.canRedo,
                    canvasRevision = if (changed) it.canvasRevision + 1 else it.canvasRevision
                )
            }
        }
    }

    fun undo() {
        viewModelScope.launch {
            if (layerManager.undo()) {
                soundManager.playTapPop()
                scheduleAutoSave(AUTO_SAVE_HISTORY_DEBOUNCE_MS)
                _uiState.update {
                    it.copy(
                        canUndo = layerManager.canUndo,
                        canRedo = layerManager.canRedo,
                        canvasRevision = it.canvasRevision + 1
                    )
                }
            }
        }
    }

    fun redo() {
        viewModelScope.launch {
            if (layerManager.redo()) {
                soundManager.playTapPop()
                scheduleAutoSave(AUTO_SAVE_HISTORY_DEBOUNCE_MS)
                _uiState.update {
                    it.copy(
                        canUndo = layerManager.canUndo,
                        canRedo = layerManager.canRedo,
                        canvasRevision = it.canvasRevision + 1
                    )
                }
            }
        }
    }

    fun clearPage() {
        viewModelScope.launch {
            if (layerManager.clearAll()) {
                soundManager.playTapPop()
                scheduleAutoSave(AUTO_SAVE_HISTORY_DEBOUNCE_MS)
                _uiState.update {
                    it.copy(
                        canUndo = layerManager.canUndo,
                        canRedo = layerManager.canRedo,
                        canvasRevision = it.canvasRevision + 1
                    )
                }
            }
        }
    }

    /**
     * Whiteboard New Drawing: preserves the current artwork in My Gallery (if non-blank),
     * then starts a fresh blank white canvas with a new drawing ID.
     */
    fun startNewDrawing() {
        if (!isWhiteboard) return
        val page = loadedPage ?: _uiState.value.page ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                debounceJob?.cancel()
                if (hasPendingAutoSave) {
                    hasPendingAutoSave = false
                    val snapshot = layerManager.capturePersistenceSnapshot()
                    if (snapshot != null) {
                        activePersistJob?.join()
                        persistSnapshot(page, snapshot)
                    }
                } else {
                    activePersistJob?.join()
                }

                layerManager.initializeBlank()
                currentSavedDrawingId = null
                reuseLatestByPageId = false
                soundManager.playTapPop()
                _uiState.update {
                    it.copy(
                        savedDrawingId = null,
                        status = DrawingStatus.NOT_STARTED,
                        activeTool = ColoringTool.PENCIL,
                        canUndo = false,
                        canRedo = false,
                        canvasRevision = it.canvasRevision + 1
                    )
                }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    /**
     * Explicit Save button: flushes immediately on background IO and gives user feedback.
     */
    fun saveToGallery() {
        val page = loadedPage ?: _uiState.value.page ?: return
        if (_uiState.value.isLoading) return

        debounceJob?.cancel()
        hasPendingAutoSave = false

        activePersistJob = persistenceScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val snapshot = layerManager.capturePersistenceSnapshot()
                if (snapshot == null) {
                    _events.emit(ColoringEvent.ShowMessage(R.string.save_error))
                    return@launch
                }
                val saved = persistSnapshot(page, snapshot)
                if (saved) {
                    soundManager.playSuccessChime()
                    _events.emit(ColoringEvent.ShowMessage(R.string.save_success))
                } else {
                    _events.emit(ColoringEvent.ShowMessage(R.string.save_error))
                }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    /**
     * Flushes any debounced edit asynchronously on [persistenceScope] without blocking the UI thread.
     * Safe to call on screen exit, ON_PAUSE, or ON_STOP.
     */
    fun flushAutoSave() {
        val page = loadedPage ?: _uiState.value.page ?: return
        if (!hasPendingAutoSave) return
        debounceJob?.cancel()
        hasPendingAutoSave = false

        activePersistJob = persistenceScope.launch {
            val snapshot = layerManager.capturePersistenceSnapshot() ?: return@launch
            persistSnapshot(page, snapshot)
        }
    }

    /**
     * Flushes any pending auto-save and suspends until all active disk/DB writes complete.
     */
    suspend fun awaitPendingAutoSave() {
        flushAutoSave()
        activePersistJob?.join()
    }

    private fun scheduleAutoSave(debounceMillis: Long) {
        hasPendingAutoSave = true
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(debounceMillis)
            val page = loadedPage ?: _uiState.value.page ?: return@launch
            hasPendingAutoSave = false
            activePersistJob = persistenceScope.launch {
                val snapshot = layerManager.capturePersistenceSnapshot() ?: return@launch
                persistSnapshot(page, snapshot)
            }
        }
    }

    private suspend fun persistSnapshot(
        page: ColoringPage,
        snapshot: PersistenceSnapshot
    ): Boolean = withContext(NonCancellable) {
        persistMutex.withLock {
            try {
                // Skip creating an empty DB/file record if the user has never saved this page and it is blank
                if (snapshot.status == DrawingStatus.NOT_STARTED && currentSavedDrawingId == null) {
                    return@withLock true
                }
                val saved = drawingRepository.saveDrawing(
                    existingDrawingId = currentSavedDrawingId,
                    page = page,
                    colorLayer = snapshot.colorLayer,
                    strokeLayer = snapshot.strokeLayer,
                    compositedPreview = snapshot.compositedPreview,
                    status = snapshot.status,
                    reuseLatestByPageId = if (isWhiteboard) reuseLatestByPageId else true
                )
                currentSavedDrawingId = saved.id
                reuseLatestByPageId = true
                _uiState.update {
                    it.copy(savedDrawingId = saved.id, status = saved.status)
                }
                true
            } catch (_: Exception) {
                false
            } finally {
                snapshot.colorLayer.recycle()
                snapshot.strokeLayer.recycle()
                snapshot.compositedPreview.recycle()
            }
        }
    }

    fun exportToPhotos(context: Context) {
        val state = _uiState.value
        val page = state.page ?: return
        if (state.isBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            var highResBitmap: Bitmap? = null
            try {
                highResBitmap = layerManager.renderComposited(highResolution = true)
                if (highResBitmap == null) {
                    _events.emit(ColoringEvent.ShowMessage(R.string.export_error))
                    return@launch
                }
                when (MediaStoreExporter.exportPngToGallery(context, highResBitmap, page.englishName)) {
                    is ExportResult.Success -> {
                        soundManager.playSuccessChime()
                        _events.emit(ColoringEvent.ShowMessage(R.string.export_success))
                    }
                    is ExportResult.Failure -> {
                        _events.emit(ColoringEvent.ShowMessage(R.string.export_error))
                    }
                }
            } finally {
                highResBitmap?.recycle()
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        val page = loadedPage
        if (hasPendingAutoSave && page != null) {
            debounceJob?.cancel()
            hasPendingAutoSave = false
            val snapshot = layerManager.capturePersistenceSnapshotImmediate()
            if (snapshot != null) {
                activePersistJob = persistenceScope.launch {
                    persistSnapshot(page, snapshot)
                }
            }
        }
        layerManager.release()
    }

    class Factory(
        private val pageId: String,
        private val savedDrawingId: String?,
        private val drawingRepository: DrawingRepository,
        private val soundManager: SoundManager,
        private val persistenceScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ColoringViewModel(
                pageId = pageId,
                initialSavedDrawingId = savedDrawingId,
                drawingRepository = drawingRepository,
                soundManager = soundManager,
                persistenceScope = persistenceScope
            ) as T
        }
    }

    companion object {
        const val AUTO_SAVE_FILL_DEBOUNCE_MS = 180L
        const val AUTO_SAVE_STROKE_DEBOUNCE_MS = 450L
        const val AUTO_SAVE_HISTORY_DEBOUNCE_MS = 220L
    }
}
