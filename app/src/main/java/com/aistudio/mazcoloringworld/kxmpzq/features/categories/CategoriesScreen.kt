package com.aistudio.mazcoloringworld.kxmpzq.features.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.BerryPurple
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlueLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellow
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.Tangerine
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.AssetPreviewImage
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.TopScreenBar
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.ColoringCategory
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository

@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    onCategorySelected: (CategoryId) -> Unit,
    onPlayTap: () -> Unit,
    modifier: Modifier = Modifier,
    onWhiteboardSelected: () -> Unit = {},
    unlockedSkus: Set<String> = emptySet(),
    onLockedPackSelected: (String) -> Unit = {}
) {
    val categories = CatalogRepository.allCategories

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TopScreenBar(
            title = stringResource(R.string.categories_title),
            subtitle = stringResource(R.string.categories_subtitle),
            onBack = {
                onPlayTap()
                onBack()
            }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 680.dp
            val columns = 3

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("categories_grid"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(
                    key = "whiteboard",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    WhiteboardFeaturedCard(
                        isWide = isWide,
                        onClick = {
                            onPlayTap()
                            onWhiteboardSelected()
                        }
                    )
                }

                items(categories, key = { it.id.name }) { category ->
                    val isLocked = !CatalogRepository.isCategoryUnlocked(category.id, unlockedSkus)
                    CategoryCard(
                        category = category,
                        isLocked = isLocked,
                        onClick = {
                            onPlayTap()
                            if (isLocked && category.requiredProductSku == CatalogRepository.SPACE_ADVENTURE_SKU) {
                                onLockedPackSelected(CatalogRepository.SPACE_ADVENTURE_PACK_ID)
                            } else {
                                onCategorySelected(category.id)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WhiteboardFeaturedCard(
    isWide: Boolean,
    onClick: () -> Unit
) {
    val title = stringResource(R.string.whiteboard_title)
    val description = stringResource(R.string.whiteboard_desc)
    val badge = stringResource(R.string.whiteboard_badge)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("category_card_whiteboard"),
        color = SkyBlueLight,
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(2.5.dp, SkyBlue.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isWide) 18.dp else 14.dp, vertical = if (isWide) 14.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 18.dp else 14.dp)
        ) {
            // Attractive blank white drawing canvas preview with pencil doodle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(2.dp, SkyBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .width(if (isWide) 156.dp else 120.dp)
                    .height(if (isWide) 92.dp else 74.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val w = size.width
                        val h = size.height
                        // Subtle cheerful freehand stroke previews suggesting open imagination
                        drawCircle(
                            color = SunnyYellow,
                            radius = h * 0.14f,
                            center = Offset(w * 0.2f, h * 0.26f)
                        )
                        val wave = Path().apply {
                            moveTo(w * 0.12f, h * 0.72f)
                            cubicTo(
                                w * 0.32f, h * 0.36f,
                                w * 0.56f, h * 0.92f,
                                w * 0.78f, h * 0.52f
                            )
                        }
                        drawPath(
                            path = wave,
                            color = CoralPink,
                            style = Stroke(
                                width = 6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        val underline = Path().apply {
                            moveTo(w * 0.26f, h * 0.84f)
                            quadraticTo(w * 0.48f, h * 0.74f, w * 0.68f, h * 0.84f)
                        }
                        drawPath(
                            path = underline,
                            color = MintGreen,
                            style = Stroke(
                                width = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = BerryPurple,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(if (isWide) 32.dp else 26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = title,
                                tint = Color.White,
                                modifier = Modifier.size(if (isWide) 18.dp else 15.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .background(SkyBlue, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    style = if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = if (isWide) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = CoralPink,
                shadowElevation = 3.dp,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: ColoringCategory,
    isLocked: Boolean = false,
    onClick: () -> Unit
) {
    val title = stringResource(category.nameRes)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("category_card_${category.id.folderName}"),
        color = category.containerColor,
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 5.dp,
        border = BorderStroke(
            width = 2.5.dp,
            color = if (isLocked) Tangerine.copy(alpha = 0.7f) else category.accentColor.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.2f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AssetPreviewImage(
                        assetPath = category.thumbnailAssetPath,
                        contentDescription = title,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                    if (isLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Tangerine,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("category_lock_${category.id.folderName}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = stringResource(R.string.pages_locked_badge),
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .background(if (isLocked) Tangerine else category.accentColor, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = if (isLocked) {
                        stringResource(R.string.store_coming_soon)
                    } else {
                        stringResource(R.string.category_pages_count, category.drawingCount)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
