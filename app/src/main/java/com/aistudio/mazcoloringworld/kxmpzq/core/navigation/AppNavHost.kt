package com.aistudio.mazcoloringworld.kxmpzq.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aistudio.mazcoloringworld.kxmpzq.MazColoringApp
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoriesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoryPagesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.coloring.ColoringScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.coloring.ColoringViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.gallery.GalleryScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.gallery.GalleryViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.home.HomeScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.settings.SettingsScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.settings.SettingsViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.store.StoreScreen

object MazRoutes {
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val CATEGORY_PAGES = "category_pages/{categoryId}"
    const val COLORING = "coloring/{pageId}?savedId={savedId}"
    const val GALLERY = "gallery"
    const val STORE = "store"
    const val PURCHASE_DETAILS = "purchase_details/{packId}"
    const val SETTINGS = "settings"

    fun categoryPages(categoryId: CategoryId) = "category_pages/${categoryId.name}"

    fun coloring(pageId: String, savedId: String? = null): String {
        return if (savedId.isNullOrBlank()) {
            "coloring/$pageId"
        } else {
            "coloring/$pageId?savedId=$savedId"
        }
    }

    fun purchaseDetails(packId: String) = "purchase_details/$packId"
}

@Composable
fun MazAppNavHost(
    app: MazColoringApp,
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val playTap = { app.soundManager.playTapPop() }
    val savedDrawings by app.drawingRepository.savedDrawings.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val purchasedSkus by app.billingRepository.purchasedSkus.collectAsStateWithLifecycle()
    val savedByPageId = remember(savedDrawings) {
        savedDrawings.associateBy { it.pageId }
    }

    NavHost(
        navController = navController,
        startDestination = MazRoutes.HOME,
        modifier = modifier
    ) {
        composable(MazRoutes.HOME) {
            HomeScreen(
                onStartColoring = { navController.navigate(MazRoutes.CATEGORIES) },
                onOpenGallery = { navController.navigate(MazRoutes.GALLERY) },
                onOpenStore = { navController.navigate(MazRoutes.STORE) },
                onOpenSettings = { navController.navigate(MazRoutes.SETTINGS) },
                onPlayTap = playTap
            )
        }

        composable(MazRoutes.CATEGORIES) {
            CategoriesScreen(
                onBack = { navController.popBackStack() },
                onCategorySelected = { categoryId ->
                    navController.navigate(MazRoutes.categoryPages(categoryId))
                },
                onWhiteboardSelected = {
                    navController.navigate(
                        MazRoutes.coloring(CatalogRepository.WHITEBOARD_PAGE_ID)
                    )
                },
                unlockedSkus = purchasedSkus,
                onLockedPackSelected = { packId ->
                    navController.navigate(MazRoutes.purchaseDetails(packId))
                },
                onPlayTap = playTap
            )
        }

        composable(
            route = MazRoutes.CATEGORY_PAGES,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val rawCategory = backStackEntry.arguments?.getString("categoryId")
            val categoryId = runCatching { CategoryId.valueOf(rawCategory.orEmpty()) }
                .getOrDefault(CategoryId.ANIMALS)
            val isLocked = !CatalogRepository.isCategoryUnlocked(categoryId, purchasedSkus)
            CategoryPagesScreen(
                categoryId = categoryId,
                savedByPageId = savedByPageId,
                isLocked = isLocked,
                onUnlockPack = {
                    navController.navigate(
                        MazRoutes.purchaseDetails(CatalogRepository.SPACE_ADVENTURE_PACK_ID)
                    )
                },
                onBack = { navController.popBackStack() },
                onPageSelected = { page ->
                    if (!CatalogRepository.isPageUnlocked(page.id, purchasedSkus)) {
                        navController.navigate(
                            MazRoutes.purchaseDetails(CatalogRepository.SPACE_ADVENTURE_PACK_ID)
                        )
                    } else {
                        val existingSavedId = savedByPageId[page.id]?.id
                        navController.navigate(MazRoutes.coloring(page.id, existingSavedId))
                    }
                },
                onPlayTap = playTap
            )
        }

        composable(
            route = MazRoutes.COLORING,
            arguments = listOf(
                navArgument("pageId") { type = NavType.StringType },
                navArgument("savedId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val pageId = backStackEntry.arguments?.getString("pageId") ?: "butterfly"
            val savedId = backStackEntry.arguments?.getString("savedId")
            val isUnlocked = CatalogRepository.isPageUnlocked(pageId, purchasedSkus)
            if (!isUnlocked) {
                LaunchedEffect(pageId) {
                    navController.popBackStack()
                    navController.navigate(
                        MazRoutes.purchaseDetails(CatalogRepository.SPACE_ADVENTURE_PACK_ID)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            } else {
                val viewModel: ColoringViewModel = viewModel(
                    key = "coloring_${pageId}_${savedId ?: "new"}",
                    factory = ColoringViewModel.Factory(
                        pageId = pageId,
                        savedDrawingId = savedId,
                        drawingRepository = app.drawingRepository,
                        soundManager = app.soundManager,
                        persistenceScope = app.persistenceScope
                    )
                )
                ColoringScreen(
                    viewModel = viewModel,
                    onBack = {
                        playTap()
                        viewModel.flushAutoSave()
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(MazRoutes.GALLERY) {
            val viewModel: GalleryViewModel = viewModel(
                factory = GalleryViewModel.Factory(
                    drawingRepository = app.drawingRepository,
                    soundManager = app.soundManager
                )
            )
            GalleryScreen(
                viewModel = viewModel,
                language = currentLanguage,
                onBack = { navController.popBackStack() },
                onContinueDrawing = { saved ->
                    if (CatalogRepository.isPageUnlocked(saved.pageId, purchasedSkus)) {
                        navController.navigate(MazRoutes.coloring(saved.pageId, saved.id))
                    } else {
                        navController.navigate(
                            MazRoutes.purchaseDetails(CatalogRepository.SPACE_ADVENTURE_PACK_ID)
                        )
                    }
                },
                onPickNewDrawing = { navController.navigate(MazRoutes.CATEGORIES) },
                onPlayTap = playTap
            )
        }

        composable(MazRoutes.STORE) {
            StoreScreen(
                billingRepository = app.billingRepository,
                onBack = { navController.popBackStack() },
                onPlayTap = playTap,
                onOpenPack = { packId ->
                    CatalogRepository.categoryForPackId(packId)?.let { categoryId ->
                        navController.navigate(MazRoutes.categoryPages(categoryId))
                    }
                }
            )
        }

        composable(
            route = MazRoutes.PURCHASE_DETAILS,
            arguments = listOf(navArgument("packId") { type = NavType.StringType })
        ) { backStackEntry ->
            val packId = backStackEntry.arguments?.getString("packId")
            StoreScreen(
                billingRepository = app.billingRepository,
                onBack = { navController.popBackStack() },
                onPlayTap = playTap,
                initialPurchasePackId = packId,
                onOpenPack = { openPackId ->
                    CatalogRepository.categoryForPackId(openPackId)?.let { categoryId ->
                        navController.navigate(MazRoutes.categoryPages(categoryId))
                    }
                }
            )
        }

        composable(MazRoutes.SETTINGS) {
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    settingsRepository = app.settingsRepository,
                    soundManager = app.soundManager,
                    billingRepository = app.billingRepository
                )
            )
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onPlayTap = playTap,
                onOpenStore = { navController.navigate(MazRoutes.STORE) }
            )
        }
    }
}
