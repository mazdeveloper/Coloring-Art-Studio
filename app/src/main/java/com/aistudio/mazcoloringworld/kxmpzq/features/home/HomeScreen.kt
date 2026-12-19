package com.aistudio.mazcoloringworld.kxmpzq.features.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.BerryPurple
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellow
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.Tangerine
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.PlayfulButton

@Composable
fun HomeScreen(
    onStartColoring: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val floatTransition = rememberInfiniteTransition(label = "mascot_float")
    val mascotOffsetY by floatTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Storybook landscape backdrop
        Image(
            painter = painterResource(id = R.drawable.img_home_backdrop),
            contentDescription = stringResource(R.string.home_backdrop_cd),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Subtle sunlit scrim so typography and buttons always read crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val isCompactLandscape = maxWidth < 740.dp || maxHeight < 420.dp

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 16.dp else 28.dp)
            ) {
                // Left hero section: Logo, title, kid-safe badge, and mascot cat
                Column(
                    modifier = Modifier
                        .weight(if (isCompactLandscape) 0.95f else 1.05f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header brand row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SunnyYellow,
                            shadowElevation = 6.dp,
                            border = BorderStroke(3.dp, Color.White),
                            modifier = Modifier.size(if (isCompactLandscape) 48.dp else 60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (isCompactLandscape) 28.dp else 34.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = if (isCompactLandscape) {
                                    MaterialTheme.typography.headlineMedium
                                } else {
                                    MaterialTheme.typography.displayLarge
                                },
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Hero Panda Character (exact user-supplied artwork with transparency preserved)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = if (isCompactLandscape) 4.dp else 8.dp)
                            .testTag("home_mascot_slot")
                            .graphicsLayer { translationY = mascotOffsetY }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mascot_panda),
                            contentDescription = stringResource(R.string.home_mascot_cd),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("home_mascot_panda")
                        )
                    }

                    // Offline & Kid-Safe pill
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.5.dp, MintGreen)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MintGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.home_offline_badge),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Right action panel: Large Start Coloring CTA + Gallery, Store, Settings
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlayfulButton(
                        text = stringResource(R.string.home_start_coloring),
                        icon = Icons.Rounded.Brush,
                        containerColor = CoralPink,
                        contentColor = Color.White,
                        onClick = {
                            onPlayTap()
                            onStartColoring()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactLandscape) 66.dp else 82.dp),
                        testTag = "home_start_coloring_button",
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(if (isCompactLandscape) 12.dp else 18.dp))

                    PlayfulButton(
                        text = stringResource(R.string.home_gallery),
                        icon = Icons.Rounded.Collections,
                        containerColor = SkyBlue,
                        contentColor = Color.White,
                        onClick = {
                            onPlayTap()
                            onOpenGallery()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactLandscape) 56.dp else 66.dp),
                        testTag = "home_gallery_button"
                    )

                    Spacer(modifier = Modifier.height(if (isCompactLandscape) 10.dp else 14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayfulButton(
                            text = stringResource(R.string.home_store),
                            icon = Icons.Rounded.ShoppingBag,
                            containerColor = Tangerine,
                            contentColor = Color.White,
                            onClick = {
                                onPlayTap()
                                onOpenStore()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isCompactLandscape) 54.dp else 64.dp),
                            testTag = "home_store_button",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        )

                        PlayfulButton(
                            text = stringResource(R.string.home_settings),
                            icon = Icons.Rounded.Settings,
                            containerColor = BerryPurple,
                            contentColor = Color.White,
                            onClick = {
                                onPlayTap()
                                onOpenSettings()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isCompactLandscape) 54.dp else 64.dp),
                            testTag = "home_settings_button",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
