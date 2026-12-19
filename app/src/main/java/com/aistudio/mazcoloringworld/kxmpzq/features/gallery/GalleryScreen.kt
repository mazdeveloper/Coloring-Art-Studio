package com.aistudio.mazcoloringworld.kxmpzq.features.gallery

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.DangerRed
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import androidx.compose.foundation.shape.CircleShape
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SoftOutline
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SuccessGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.FilePreviewImage
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.PlayfulButton
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.TopScreenBar
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.models.SavedDrawing
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import kotlinx.coroutines.flow.collectLatest
import java.text.DateFormat
import java.util.Date

@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    language: AppLanguage,
    onBack: () -> Unit,
    onContinueDrawing: (SavedDrawing) -> Unit,
    onPickNewDrawing: () -> Unit,
    onPlayTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawings by viewModel.drawings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<SavedDrawing?>(null) }
    var pendingLegacyExport by remember { mutableStateOf<SavedDrawing?>(null) }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingLegacyExport
        pendingLegacyExport = null
        if (granted && target != null) {
            viewModel.exportDrawing(context, target)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is GalleryEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(context.getString(event.messageRes))
                }
                is GalleryEvent.LaunchShareIntent -> {
                    val intent = event.intent.apply {
                        if (context !is Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    context.startActivity(intent)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TopScreenBar(
                title = stringResource(R.string.gallery_title),
                onBack = {
                    onPlayTap()
                    onBack()
                }
            )

            if (drawings.isEmpty()) {
                GalleryEmptyState(
                    onPickDrawing = {
                        onPlayTap()
                        onPickNewDrawing()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = when {
                        maxWidth >= 920.dp -> 4
                        maxWidth >= 640.dp -> 3
                        else -> 2
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(drawings, key = { it.id }) { drawing ->
                            SavedDrawingCard(
                                drawing = drawing,
                                isArabic = language.isRtl,
                                onEdit = {
                                    onPlayTap()
                                    onContinueDrawing(drawing)
                                },
                                onExport = {
                                    onPlayTap()
                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                        val perm = Manifest.permission.WRITE_EXTERNAL_STORAGE
                                        if (ContextCompat.checkSelfPermission(context, perm) ==
                                            PackageManager.PERMISSION_GRANTED
                                        ) {
                                            viewModel.exportDrawing(context, drawing)
                                        } else {
                                            pendingLegacyExport = drawing
                                            legacyPermissionLauncher.launch(perm)
                                        }
                                    } else {
                                        viewModel.exportDrawing(context, drawing)
                                    }
                                },
                                onShare = {
                                    onPlayTap()
                                    viewModel.shareDrawing(context, drawing)
                                },
                                onDelete = {
                                    onPlayTap()
                                    pendingDelete = drawing
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.gallery_delete_title)) },
            text = { Text(stringResource(R.string.gallery_delete_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDrawing(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.testTag("confirm_delete_drawing")
                ) {
                    Text(stringResource(R.string.gallery_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun GalleryEmptyState(
    onPickDrawing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            border = BorderStroke(2.dp, SoftOutline),
            modifier = Modifier.fillMaxWidth(0.75f)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Collections,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.gallery_empty_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.gallery_empty_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                PlayfulButton(
                    text = stringResource(R.string.gallery_empty_cta),
                    icon = Icons.Rounded.Brush,
                    containerColor = CoralPink,
                    contentColor = Color.White,
                    onClick = onPickDrawing,
                    testTag = "gallery_empty_cta"
                )
            }
        }
    }
}

@Composable
private fun SavedDrawingCard(
    drawing: SavedDrawing,
    isArabic: Boolean,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val title = if (isArabic) drawing.titleAr else drawing.titleEn
    val category = remember(drawing.categoryId) {
        CatalogRepository.getCategory(drawing.categoryId)
    }
    val categoryName = stringResource(category.nameRes)
    val lastModifiedLabel = remember(drawing.updatedAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(drawing.updatedAtMillis))
    }
    val statusText = when (drawing.status) {
        DrawingStatus.COMPLETED -> stringResource(R.string.status_completed)
        DrawingStatus.IN_PROGRESS -> stringResource(R.string.status_in_progress)
        DrawingStatus.NOT_STARTED -> stringResource(R.string.status_not_started)
    }
    val statusColor = when (drawing.status) {
        DrawingStatus.COMPLETED -> SuccessGreen
        DrawingStatus.IN_PROGRESS -> SkyBlue
        DrawingStatus.NOT_STARTED -> SoftOutline
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gallery_card_${drawing.id}"),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 5.dp,
        border = BorderStroke(2.dp, SoftOutline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFCFCFC))
                    .clickable(onClick = onEdit)
            ) {
                FilePreviewImage(
                    filePath = drawing.thumbnailPath,
                    cacheKey = drawing.updatedAtMillis,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = CircleShape,
                    color = statusColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = category.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = lastModifiedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gallery_edit_${drawing.id}"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MintGreen.copy(alpha = 0.16f),
                        contentColor = MintGreen
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.gallery_edit),
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onExport,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gallery_export_${drawing.id}"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = SkyBlue.copy(alpha = 0.16f),
                        contentColor = SkyBlue
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.gallery_export),
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gallery_share_${drawing.id}"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = CoralPink.copy(alpha = 0.16f),
                        contentColor = CoralPink
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.gallery_share),
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gallery_delete_${drawing.id}"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = DangerRed.copy(alpha = 0.14f),
                        contentColor = DangerRed
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.gallery_delete),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
