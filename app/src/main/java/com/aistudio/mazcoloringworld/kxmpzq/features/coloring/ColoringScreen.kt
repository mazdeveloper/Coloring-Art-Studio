package com.aistudio.mazcoloringworld.kxmpzq.features.coloring

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColorPalette
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColoringTool
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.BerryPurple
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SoftOutline
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun ColoringScreen(
    viewModel: ColoringViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearDialog by remember { mutableStateOf(false) }
    var showNewDrawingDialog by remember { mutableStateOf(false) }
    var showCustomColorDialog by remember { mutableStateOf(false) }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.exportToPhotos(context)
        } else {
            // Friendly message if denied on Android 7-9
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushAutoSave()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        viewModel.flushAutoSave()
        onBack()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ColoringEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(context.getString(event.messageRes))
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isTabletOrWide = maxWidth >= 780.dp && maxHeight >= 460.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Top action toolbar
                ColoringTopToolbar(
                    title = uiState.page?.let { stringResource(it.nameRes) } ?: "",
                    isWhiteboard = uiState.isWhiteboard,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    isBusy = uiState.isBusy,
                    isCompact = !isTabletOrWide,
                    onBack = onBack,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onClearClick = { showClearDialog = true },
                    onNewDrawingClick = { showNewDrawingDialog = true },
                    onSaveClick = viewModel::saveToGallery,
                    onExportClick = {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            val perm = Manifest.permission.WRITE_EXTERNAL_STORAGE
                            if (ContextCompat.checkSelfPermission(context, perm) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                viewModel.exportToPhotos(context)
                            } else {
                                legacyStoragePermissionLauncher.launch(perm)
                            }
                        } else {
                            viewModel.exportToPhotos(context)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Main 3-pane landscape workspace: Left Tools | Center Canvas | Right Color Palette
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isTabletOrWide) 16.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left tool panel
                    ToolsSidePanel(
                        activeTool = uiState.activeTool,
                        brushSize = uiState.brushSize,
                        isWhiteboard = uiState.isWhiteboard,
                        isTablet = isTabletOrWide,
                        onToolSelected = viewModel::selectTool,
                        onBrushSizeSelected = viewModel::selectBrushSize,
                        onOpenCustomColor = { showCustomColorDialog = true },
                        modifier = Modifier
                            .width(if (isTabletOrWide) 144.dp else 116.dp)
                            .fillMaxHeight()
                    )

                    // Center canvas area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isLoading) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = SkyBlue)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.loading_page),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        } else if (!uiState.loadError) {
                            ColoringCanvas(
                                layerManager = viewModel.layerManager,
                                activeTool = uiState.activeTool,
                                selectedColor = uiState.selectedColor,
                                brushSize = uiState.brushSize,
                                canvasRevision = uiState.canvasRevision,
                                onFillTap = viewModel::onFillTap,
                                onStrokeFinished = viewModel::onStrokeFinished,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Right color palette panel
                    PaletteSidePanel(
                        selectedColor = uiState.selectedColor,
                        isTablet = isTabletOrWide,
                        onColorSelected = viewModel::selectColor,
                        modifier = Modifier
                            .width(if (isTabletOrWide) 148.dp else 76.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.clear_dialog_title)) },
            text = { Text(stringResource(R.string.clear_dialog_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearPage()
                    },
                    modifier = Modifier.testTag("clear_confirm_button")
                ) {
                    Text(stringResource(R.string.clear_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showNewDrawingDialog) {
        AlertDialog(
            onDismissRequest = { showNewDrawingDialog = false },
            title = { Text(stringResource(R.string.new_drawing_dialog_title)) },
            text = { Text(stringResource(R.string.new_drawing_dialog_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showNewDrawingDialog = false
                        viewModel.startNewDrawing()
                    },
                    modifier = Modifier.testTag("new_drawing_confirm_button")
                ) {
                    Text(stringResource(R.string.new_drawing_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewDrawingDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showCustomColorDialog) {
        ColorPickerDialog(
            initialColor = uiState.selectedColor,
            onColorSelected = viewModel::selectColor,
            onDismiss = { showCustomColorDialog = false }
        )
    }
}

@Composable
private fun ColoringTopToolbar(
    title: String,
    isWhiteboard: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isBusy: Boolean,
    isCompact: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearClick: () -> Unit,
    onNewDrawingClick: () -> Unit,
    onSaveClick: () -> Unit,
    onExportClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("back_button"),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.nav_back)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = title,
                style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = stringResource(R.string.tool_undo),
                    enabled = canUndo && !isBusy,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onUndo,
                    testTag = "undo_button"
                )
                ToolbarIconButton(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    label = stringResource(R.string.tool_redo),
                    enabled = canRedo && !isBusy,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onRedo,
                    testTag = "redo_button"
                )
                ToolbarIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    label = stringResource(R.string.tool_clear),
                    enabled = !isBusy,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onClearClick,
                    testTag = "clear_button"
                )
                if (isWhiteboard) {
                    ToolbarActionPill(
                        icon = Icons.AutoMirrored.Rounded.NoteAdd,
                        label = stringResource(R.string.tool_new_drawing),
                        showLabel = !isCompact,
                        enabled = !isBusy,
                        containerColor = CoralPink,
                        onClick = onNewDrawingClick,
                        testTag = "new_drawing_button"
                    )
                }
                ToolbarActionPill(
                    icon = Icons.Rounded.Save,
                    label = stringResource(R.string.tool_save),
                    showLabel = !isCompact,
                    enabled = !isBusy,
                    containerColor = MintGreen,
                    onClick = onSaveClick,
                    testTag = "save_button"
                )
                ToolbarActionPill(
                    icon = Icons.Rounded.Download,
                    label = stringResource(R.string.tool_export),
                    showLabel = !isCompact,
                    enabled = !isBusy,
                    containerColor = SkyBlue,
                    onClick = onExportClick,
                    testTag = "export_button"
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.35f)
        )
    ) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ToolbarActionPill(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    enabled: Boolean,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.45f),
        contentColor = Color.White,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showLabel) 14.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(22.dp))
            if (showLabel) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ToolsSidePanel(
    activeTool: ColoringTool,
    brushSize: BrushSize,
    isWhiteboard: Boolean,
    isTablet: Boolean,
    onToolSelected: (ColoringTool) -> Unit,
    onBrushSizeSelected: (BrushSize) -> Unit,
    onOpenCustomColor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (isTablet) 10.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isWhiteboard) {
                ToolSelectTile(
                    icon = Icons.Rounded.FormatColorFill,
                    label = stringResource(R.string.tool_fill),
                    selected = activeTool == ColoringTool.FILL,
                    accent = CoralPink,
                    showLabel = true,
                    onClick = { onToolSelected(ColoringTool.FILL) },
                    testTag = "tool_fill"
                )
            }
            ToolSelectTile(
                icon = Icons.Rounded.Edit,
                label = stringResource(R.string.tool_pencil),
                selected = activeTool == ColoringTool.PENCIL,
                accent = BerryPurple,
                showLabel = true,
                onClick = { onToolSelected(ColoringTool.PENCIL) },
                testTag = "tool_pencil"
            )
            ToolSelectTile(
                icon = Icons.Rounded.Brush,
                label = stringResource(R.string.tool_draw),
                selected = activeTool == ColoringTool.DRAW,
                accent = SkyBlue,
                showLabel = true,
                onClick = { onToolSelected(ColoringTool.DRAW) },
                testTag = "tool_draw"
            )
            ToolSelectTile(
                icon = Icons.Rounded.AutoFixHigh,
                label = stringResource(R.string.tool_eraser),
                selected = activeTool == ColoringTool.ERASER,
                accent = SunnyYellow,
                showLabel = true,
                onClick = { onToolSelected(ColoringTool.ERASER) },
                testTag = "tool_eraser"
            )

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.tool_brush_size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Brush size buttons (all >= 48dp touch targets)
            val sizeLabels = mapOf(
                BrushSize.SMALL to R.string.brush_small,
                BrushSize.MEDIUM to R.string.brush_medium,
                BrushSize.LARGE to R.string.brush_large,
                BrushSize.XLARGE to R.string.brush_xlarge
            )
            val sizeRows = BrushSize.entries.chunked(2)
            for (rowSizes in sizeRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (sizeOption in rowSizes) {
                        val isSelected = brushSize == sizeOption
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onBrushSizeSelected(sizeOption) }
                                .testTag("brush_size_${sizeOption.name.lowercase()}"),
                            color = if (isSelected) SkyBlue else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(sizeLabels[sizeOption] ?: R.string.brush_medium),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            ToolSelectTile(
                icon = Icons.Rounded.ColorLens,
                label = stringResource(R.string.tool_palette),
                selected = false,
                accent = MintGreen,
                showLabel = isTablet,
                onClick = onOpenCustomColor,
                testTag = "custom_color_button"
            )
        }
    }
}

@Composable
private fun ToolSelectTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    showLabel: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
        border = if (selected) BorderStroke(2.dp, Color.White) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(22.dp))
            if (showLabel) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PaletteSidePanel(
    selectedColor: Color,
    isTablet: Boolean,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isTablet) 2 else 1),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isTablet) 10.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ColorPalette.swatches, key = { it.id }) { swatch ->
                val isSelected = swatch.color == selectedColor
                val checkTint = if (swatch.color.luminance() > 0.65f) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(swatch.color, CircleShape)
                        .border(
                            width = if (isSelected) 3.5.dp else 1.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onBackground else SoftOutline,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(swatch.color) }
                        .testTag("color_swatch_${swatch.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
