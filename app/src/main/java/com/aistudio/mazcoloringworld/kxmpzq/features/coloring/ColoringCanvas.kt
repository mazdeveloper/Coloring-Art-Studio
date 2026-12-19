package com.aistudio.mazcoloringworld.kxmpzq.features.coloring

import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColoringTool
import com.aistudio.mazcoloringworld.kxmpzq.coloring.DrawingLayerManager
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FreeDrawingEngine
import com.aistudio.mazcoloringworld.kxmpzq.coloring.StrokePoint
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SoftOutline

@Composable
fun ColoringCanvas(
    layerManager: DrawingLayerManager,
    activeTool: ColoringTool,
    selectedColor: Color,
    brushSize: BrushSize,
    canvasRevision: Int,
    onFillTap: (Float, Float) -> Unit,
    onStrokeFinished: (List<StrokePoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStrokePoints = remember { mutableStateListOf<StrokePoint>() }
    val currentTool by rememberUpdatedState(activeTool)
    val currentOnFillTap by rememberUpdatedState(onFillTap)
    val currentOnStrokeFinished by rememberUpdatedState(onStrokeFinished)

    val bitmapPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val ratio = layerManager.aspectRatio.coerceAtLeast(0.2f)
        val paperSizing = if (maxWidth / maxHeight >= ratio) {
            Modifier
                .fillMaxHeight()
                .aspectRatio(ratio)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
        }

        Surface(
            modifier = paperSizing
                .clip(RoundedCornerShape(20.dp))
                .testTag("coloring_canvas"),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(2.5.dp, SoftOutline)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .pointerInput(currentTool) {
                        if (currentTool == ColoringTool.FILL) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                currentOnFillTap(
                                    (offset.x / w).coerceIn(0f, 0.9999f),
                                    (offset.y / h).coerceIn(0f, 0.9999f)
                                )
                            }
                        } else {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    activeStrokePoints.clear()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    activeStrokePoints.add(
                                        StrokePoint(
                                            (startOffset.x / w).coerceIn(0f, 1f),
                                            (startOffset.y / h).coerceIn(0f, 1f)
                                        )
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    activeStrokePoints.add(
                                        StrokePoint(
                                            (change.position.x / w).coerceIn(0f, 1f),
                                            (change.position.y / h).coerceIn(0f, 1f)
                                        )
                                    )
                                },
                                onDragEnd = {
                                    if (activeStrokePoints.isNotEmpty()) {
                                        currentOnStrokeFinished(activeStrokePoints.toList())
                                        activeStrokePoints.clear()
                                    }
                                },
                                onDragCancel = {
                                    activeStrokePoints.clear()
                                }
                            )
                        }
                    }
            ) {
                // Read revision so Compose invalidates whenever bitmaps update
                val rev = canvasRevision
                val dstRect = Rect(0, 0, size.width.toInt(), size.height.toInt())

                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas
                    nativeCanvas.save()
                    nativeCanvas.clipRect(0f, 0f, size.width, size.height)

                    // Layer 1: Flood-filled coloring bitmap
                    layerManager.colorLayer?.takeIf { !it.isRecycled && rev >= 0 }?.let { bmp ->
                        nativeCanvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
                    }

                    // Layer 2: Committed freehand strokes bitmap
                    layerManager.strokeLayer?.takeIf { !it.isRecycled && rev >= 0 }?.let { bmp ->
                        nativeCanvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
                    }

                    // Live in-progress stroke preview (always below Layer 3 black outlines)
                    if (activeStrokePoints.isNotEmpty() && currentTool != ColoringTool.FILL) {
                        val mappedPoints = activeStrokePoints.map { pt ->
                            StrokePoint(pt.x * size.width, pt.y * size.height)
                        }
                        val previewPath = FreeDrawingEngine.buildSmoothPath(mappedPoints)
                        val radiusPx = brushSize.pixelRadius * (size.width / 1024f)
                        val previewColor = if (currentTool == ColoringTool.ERASER) {
                            android.graphics.Color.WHITE
                        } else {
                            selectedColor.toArgb()
                        }
                        val previewPaint = FreeDrawingEngine.createStrokePaint(
                            colorArgb = previewColor,
                            radiusPx = radiusPx,
                            isEraser = false,
                            isPencil = currentTool == ColoringTool.PENCIL
                        )
                        nativeCanvas.drawPath(previewPath, previewPaint)
                    }

                    // Layer 3: Original transparent black line-art (always visible on top)
                    layerManager.lineArtOverlay?.takeIf { !it.isRecycled && rev >= 0 }?.let { bmp ->
                        nativeCanvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
                    }

                    nativeCanvas.restore()
                }
            }
        }
    }
}
