package com.aistudio.mazcoloringworld.kxmpzq.features.categories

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SuccessGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellow
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellowLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.Tangerine
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.AssetPreviewImage
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.FilePreviewImage
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.TopScreenBar
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.ColoringPage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.models.SavedDrawing
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository

@Composable
fun CategoryPagesScreen(
    categoryId: CategoryId,
    onBack: () -> Unit,
    onPageSelected: (ColoringPage) -> Unit,
    onPlayTap: () -> Unit,
    modifier: Modifier = Modifier,
    savedByPageId: Map<String, SavedDrawing> = emptyMap(),
    isLocked: Boolean = false,
    onUnlockPack: () -> Unit = {}
) {
    val category = CatalogRepository.getCategory(categoryId)
    val pages = CatalogRepository.getPagesByCategory(categoryId)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TopScreenBar(
            title = stringResource(category.nameRes),
            subtitle = stringResource(R.string.category_pages_count, pages.size),
            onBack = {
                onPlayTap()
                onBack()
            }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isLocked) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = SunnyYellowLight,
                            border = BorderStroke(2.dp, SunnyYellow),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("category_locked_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.pages_locked_badge),
                                    tint = Tangerine,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = stringResource(R.string.pages_pack_locked_banner),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onPlayTap()
                                        onUnlockPack()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("category_unlock_pack_button")
                                ) {
                                    Text(stringResource(R.string.store_pack_view_details))
                                }
                            }
                        }
                    }
                }

                items(pages, key = { it.id }) { page ->
                    ColoringPageCard(
                        page = page,
                        savedDrawing = savedByPageId[page.id],
                        accentColor = if (isLocked) Tangerine else category.accentColor,
                        isLocked = isLocked,
                        onClick = {
                            onPlayTap()
                            if (isLocked) onUnlockPack() else onPageSelected(page)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColoringPageCard(
    page: ColoringPage,
    savedDrawing: SavedDrawing?,
    accentColor: Color,
    isLocked: Boolean = false,
    onClick: () -> Unit
) {
    val pageName = stringResource(page.nameRes)
    val hasProgress = !isLocked && savedDrawing != null && savedDrawing.status != DrawingStatus.NOT_STARTED

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("page_card_${page.id}"),
        color = Color.White,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 5.dp,
        border = BorderStroke(2.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color(0xFFFCFCFC), RoundedCornerShape(18.dp))
            ) {
                if (hasProgress) {
                    FilePreviewImage(
                        filePath = savedDrawing.thumbnailPath,
                        cacheKey = savedDrawing.updatedAtMillis,
                        contentDescription = pageName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    AssetPreviewImage(
                        assetPath = page.thumbnailAssetPath,
                        contentDescription = pageName,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                if (isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Tangerine,
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.pages_locked_badge),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                val badgeColor = when {
                    isLocked -> Tangerine
                    savedDrawing?.status == DrawingStatus.COMPLETED -> SuccessGreen
                    savedDrawing?.status == DrawingStatus.IN_PROGRESS -> SkyBlue
                    page.requiredProductSku != null -> accentColor
                    else -> SuccessGreen
                }
                val badgeText = when {
                    isLocked -> stringResource(R.string.pages_locked_badge)
                    savedDrawing?.status == DrawingStatus.COMPLETED -> stringResource(R.string.status_completed)
                    savedDrawing?.status == DrawingStatus.IN_PROGRESS -> stringResource(R.string.status_in_progress)
                    page.requiredProductSku != null -> stringResource(R.string.store_pack_unlocked)
                    else -> stringResource(R.string.pages_free_badge)
                }

                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = badgeText,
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
                    text = pageName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = when {
                        isLocked -> stringResource(R.string.store_pack_view_details)
                        hasProgress -> stringResource(R.string.pages_tap_to_continue)
                        else -> stringResource(R.string.pages_tap_to_color)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}
