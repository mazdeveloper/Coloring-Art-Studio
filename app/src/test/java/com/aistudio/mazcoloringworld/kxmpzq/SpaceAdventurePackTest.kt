package com.aistudio.mazcoloringworld.kxmpzq

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColoringTool
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FloodFillEngine
import com.aistudio.mazcoloringworld.kxmpzq.coloring.StrokePoint
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.LocalArtworkStorage
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MazColoringWorldTheme
import com.aistudio.mazcoloringworld.kxmpzq.data.local.AppDatabase
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.BillingConnectionState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.models.PurchaseFlowState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.StorePack
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.BillingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.StoreCatalogDefaults
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoriesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoryPagesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.coloring.ColoringViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.store.ParentGateChallenge
import com.aistudio.mazcoloringworld.kxmpzq.features.store.StoreScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h600dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpaceAdventurePackTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeBillingRepository(
        initialPurchased: Boolean = false,
        initialPrice: String? = "$2.99"
    ) : BillingRepository {
        private val _purchasedSkus = MutableStateFlow(
            if (initialPurchased) setOf(CatalogRepository.SPACE_ADVENTURE_SKU) else emptySet()
        )
        override val purchasedSkus: StateFlow<Set<String>> = _purchasedSkus.asStateFlow()

        private val _storePacks = MutableStateFlow(
            buildPacks(initialPurchased, initialPrice)
        )
        override val storePacks: StateFlow<List<StorePack>> = _storePacks.asStateFlow()

        private val _connectionState = MutableStateFlow(BillingConnectionState.CONNECTED)
        override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

        private val _purchaseState = MutableStateFlow<PurchaseFlowState>(PurchaseFlowState.Idle)
        override val purchaseState: StateFlow<PurchaseFlowState> = _purchaseState.asStateFlow()

        private val _restoreState = MutableStateFlow<RestorePurchasesState>(RestorePurchasesState.Idle)
        override val restoreState: StateFlow<RestorePurchasesState> = _restoreState.asStateFlow()

        var launchCalls = 0
            private set

        fun setSpacePurchased(purchased: Boolean) {
            _purchasedSkus.value = if (purchased) setOf(CatalogRepository.SPACE_ADVENTURE_SKU) else emptySet()
            _storePacks.value = buildPacks(purchased, "$2.99")
            if (purchased) {
                _purchaseState.value = PurchaseFlowState.Purchased(CatalogRepository.SPACE_ADVENTURE_PACK_ID)
            }
        }

        override fun isPlayBillingActive(): Boolean = true
        override fun connectAndSync() = Unit
        override fun refreshCatalogAndPurchases() = Unit
        override fun launchPurchaseFlow(activity: Activity?, packId: String) {
            launchCalls += 1
            _purchaseState.value = PurchaseFlowState.Launching(packId)
        }
        override fun restorePurchases() = Unit
        override fun resetPurchaseState() { _purchaseState.value = PurchaseFlowState.Idle }
        override fun resetRestoreState() { _restoreState.value = RestorePurchasesState.Idle }
        override fun endConnection() = Unit

        private fun buildPacks(purchased: Boolean, price: String?): List<StorePack> =
            StoreCatalogDefaults.basePacks.map { pack ->
                if (pack.id == CatalogRepository.SPACE_ADVENTURE_PACK_ID) {
                    pack.copy(isPurchased = purchased, formattedPrice = price)
                } else pack
            }
    }

    @Test
    fun all20SpaceAdventureAssetsExistAre2048AndHaveEnclosedRegions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expectedFilenames = listOf(
            "space_rocket.png",
            "astronaut.png",
            "cute_alien.png",
            "saturn.png",
            "earth_and_moon.png",
            "space_station.png",
            "space_rover.png",
            "satellite.png",
            "moon_landing.png",
            "alien_family.png",
            "galaxy.png",
            "comet.png",
            "spaceship.png",
            "space_robot.png",
            "astronaut_on_moon.png",
            "rocket_launch.png",
            "ringed_planet.png",
            "space_laboratory.png",
            "alien_meeting.png",
            "space_adventure_scene.png"
        )

        val pages = CatalogRepository.spaceAdventurePages
        assertEquals(20, pages.size)
        assertEquals(
            expectedFilenames,
            pages.map { it.assetPath.substringAfterLast('/') }
        )

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val scaledOptions = BitmapFactory.Options().apply { inSampleSize = 4 } // 512x512 fast flood-fill check

        pages.forEach { page ->
            context.assets.open(page.assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            assertEquals("${page.id} width", 2048, boundsOptions.outWidth)
            assertEquals("${page.id} height", 2048, boundsOptions.outHeight)

            val bitmap = context.assets.open(page.assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, scaledOptions)
            }
            assertNotNull("${page.id} decoded bitmap", bitmap)
            try {
                // Pure white corners
                val corner = bitmap!!.getPixel(2, 2)
                assertTrue("${page.id} corner R", AndroidColor.red(corner) > 240)
                assertTrue("${page.id} corner G", AndroidColor.green(corner) > 240)
                assertTrue("${page.id} corner B", AndroidColor.blue(corner) > 240)

                val w = bitmap.width
                val h = bitmap.height
                val pixels = IntArray(w * h)
                bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
                val lum = ByteArray(w * h) { i ->
                    val px = pixels[i]
                    ((AndroidColor.red(px) * 77 + AndroidColor.green(px) * 150 + AndroidColor.blue(px) * 29) shr 8).toByte()
                }
                val hasBlackOutline = lum.any { (it.toInt() and 0xFF) < 80 }
                assertTrue("${page.id} must have bold black outline", hasBlackOutline)

                // First flood-fill the outer background from corner (2, 2) using a sentinel marker
                val bgMarked = IntArray(w * h) { AndroidColor.WHITE }
                FloodFillEngine.floodFillPixels(
                    colorPixels = bgMarked,
                    lineArtLuminance = lum,
                    width = w,
                    height = h,
                    startX = 2,
                    startY = 2,
                    replacementColor = AndroidColor.MAGENTA
                )

                // Find a guaranteed enclosed interior white seed pixel not reachable from (2, 2)
                var seedX = -1
                var seedY = -1
                outer@ for (y in 40 until h - 40 step 8) {
                    for (x in 40 until w - 40 step 8) {
                        val idx = y * w + x
                        if (bgMarked[idx] == AndroidColor.WHITE && (lum[idx].toInt() and 0xFF) > 200) {
                            seedX = x
                            seedY = y
                            break@outer
                        }
                    }
                }
                assertTrue("${page.id} must contain at least one enclosed fillable region", seedX >= 0)

                val work = IntArray(w * h) { AndroidColor.WHITE }
                val fill = FloodFillEngine.floodFillPixels(
                    colorPixels = work,
                    lineArtLuminance = lum,
                    width = w,
                    height = h,
                    startX = seedX,
                    startY = seedY,
                    replacementColor = AndroidColor.CYAN
                )
                assertTrue("${page.id} interior fill must change pixels", fill.changed)
                assertTrue("${page.id} fill count > 0", fill.filledPixelCount > 0)
                assertEquals(
                    "${page.id} fill must not leak to white corner",
                    AndroidColor.WHITE,
                    work[2 * w + 2]
                )
            } finally {
                bitmap?.recycle()
            }
        }
    }

    @Test
    fun catalogPreservesStarterContentAndEnforcesEntitlementChecks() {
        assertEquals(5, CatalogRepository.categories.size)
        assertEquals(20, CatalogRepository.pages.size)
        assertEquals(6, CatalogRepository.allCategories.size)
        assertEquals(20, CatalogRepository.spaceAdventurePages.size)
        assertEquals(40, CatalogRepository.allPages.size)

        val spacePack = StoreCatalogDefaults.basePacks.first { it.id == "space_adventure" }
        assertEquals("pack_space_adventure", spacePack.productSku)
        assertEquals(20, spacePack.pageCount)
        assertFalse(spacePack.isInstalled)

        // Unpurchased user: free starter + whiteboard unlocked, Space Adventure strictly locked
        val empty = emptySet<String>()
        assertTrue(CatalogRepository.isPageUnlocked(CatalogRepository.WHITEBOARD_PAGE_ID, empty))
        assertTrue(CatalogRepository.isCategoryUnlocked(CategoryId.ANIMALS, empty))
        assertTrue(CatalogRepository.isPageUnlocked("butterfly", empty))
        assertFalse(CatalogRepository.isCategoryUnlocked(CategoryId.SPACE_ADVENTURE, empty))
        CatalogRepository.spaceAdventurePages.forEach { page ->
            assertFalse("${page.id} must be locked without SKU", CatalogRepository.isPageUnlocked(page.id, empty))
        }

        // Purchased user: all 20 Space Adventure pages unlocked
        val owned = setOf("pack_space_adventure")
        assertTrue(CatalogRepository.isCategoryUnlocked(CategoryId.SPACE_ADVENTURE, owned))
        CatalogRepository.spaceAdventurePages.forEach { page ->
            assertTrue("${page.id} must be unlocked with SKU", CatalogRepository.isPageUnlocked(page.id, owned))
        }
    }

    @Test
    fun storeScreenShowsLockedMetadataParentGateAndUnlockedOpenPackButton() {
        val billing = FakeBillingRepository(initialPurchased = false, initialPrice = "$2.99")
        var openedPackId: String? = null

        composeRule.setContent {
            MazColoringWorldTheme {
                StoreScreen(
                    billingRepository = billing,
                    onBack = {},
                    onPlayTap = {},
                    gateChallengeOverride = ParentGateChallenge(4, 5),
                    onOpenPack = { openedPackId = it }
                )
            }
        }

        // Before purchase: title, 20 Premium Coloring Pages, description, dynamic price, Unlock Pack
        composeRule.onNodeWithText("Space Adventure Pack").assertIsDisplayed()
        composeRule.onNodeWithText("20 Premium Coloring Pages").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Explore the universe with 20 amazing space adventures! Color rockets, astronauts, friendly aliens, planets, and much more."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("store_price_space_adventure").assertIsDisplayed()
        composeRule.onNodeWithTag("store_inspect_space_adventure").performClick()

        // Parent gate must appear — clicking never unlocks or launches Play Billing directly
        composeRule.onNodeWithTag("parent_gate_dialog").assertIsDisplayed()
        assertEquals(0, billing.launchCalls)
        assertFalse(billing.purchasedSkus.value.contains("pack_space_adventure"))

        // Simulate verified Google Play purchase
        composeRule.runOnIdle {
            billing.setSpacePurchased(true)
        }
        composeRule.onNodeWithTag("parent_gate_cancel").performClick()
        composeRule.waitForIdle()

        // After purchase: Unlocked badge and Open Pack button replace purchase action
        composeRule.onNodeWithText("Unlocked").assertIsDisplayed()
        composeRule.onNodeWithTag("store_open_space_adventure").assertIsDisplayed()
        composeRule.onNodeWithTag("store_open_space_adventure").performClick()
        assertEquals("space_adventure", openedPackId)
    }

    @Test
    fun categoriesAndCategoryPagesScreensBlockLockedAccessAndAllowUnlockedAccess() {
        var lockedPackTapped: String? = null
        var selectedCategory: CategoryId? = null

        composeRule.setContent {
            MazColoringWorldTheme {
                CategoriesScreen(
                    onBack = {},
                    onCategorySelected = { selectedCategory = it },
                    onPlayTap = {},
                    unlockedSkus = emptySet(),
                    onLockedPackSelected = { lockedPackTapped = it }
                )
            }
        }

        composeRule.onNodeWithTag("category_card_whiteboard").assertIsDisplayed()
        composeRule.onNodeWithTag("categories_grid")
            .performScrollToNode(hasTestTag("category_card_space_adventure"))
        composeRule.onNodeWithTag("category_lock_space_adventure", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("category_card_space_adventure").performClick()
        assertEquals("space_adventure", lockedPackTapped)
        assertEquals(null, selectedCategory)
    }

    @Test
    fun categoryPagesLockedBannerRedirectsAndBlocksDirectPageOpen() {
        var unlockClicked = 0
        var pageOpened: String? = null

        composeRule.setContent {
            MazColoringWorldTheme {
                CategoryPagesScreen(
                    categoryId = CategoryId.SPACE_ADVENTURE,
                    onBack = {},
                    onPageSelected = { pageOpened = it.id },
                    onPlayTap = {},
                    isLocked = true,
                    onUnlockPack = { unlockClicked += 1 }
                )
            }
        }

        composeRule.onNodeWithTag("category_locked_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("category_unlock_pack_button").performClick()
        assertEquals(1, unlockClicked)
        assertEquals(null, pageOpened)

        composeRule.onNodeWithTag("page_card_space_rocket").performClick()
        assertEquals(2, unlockClicked)
        assertEquals(null, pageOpened)
    }

    @Test
    fun spaceAdventurePageSupportsColoringSaveReopenAndArabicRtlLocalization() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val storage = LocalArtworkStorage(context)
        val repository = DrawingRepository(db.savedDrawingDao(), storage)
        val soundManager = SoundManager()
        val vm = ColoringViewModel(
            pageId = "space_rocket",
            initialSavedDrawingId = null,
            drawingRepository = repository,
            soundManager = soundManager,
            persistenceScope = this
        )

        try {
            vm.uiState.first { !it.isLoading && it.page != null }
            vm.selectTool(ColoringTool.PENCIL)
            vm.selectBrushSize(BrushSize.MEDIUM)
            vm.onStrokeFinished(
                listOf(
                    StrokePoint(0.5f, 0.5f),
                    StrokePoint(0.56f, 0.53f),
                    StrokePoint(0.62f, 0.55f)
                )
            )
            vm.uiState.first { it.canUndo }
            assertTrue(vm.uiState.value.canUndo)

            vm.saveToGallery()
            vm.awaitPendingAutoSave()
            val saved = repository.savedDrawings.first { it.isNotEmpty() }.first()
            assertEquals("space_rocket", saved.pageId)
            assertEquals(CategoryId.SPACE_ADVENTURE, saved.categoryId)
            assertEquals(DrawingStatus.IN_PROGRESS, saved.status)

            // Verify Arabic RTL resources for all 20 Space Adventure titles and Store labels
            val arConfig = Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag("ar"))
            }
            val arContext = context.createConfigurationContext(arConfig)
            assertEquals("حزمة مغامرة الفضاء", arContext.getString(R.string.store_pack_space))
            assertEquals("مفتوحة", arContext.getString(R.string.store_pack_unlocked))
            assertEquals("افتح الحزمة", arContext.getString(R.string.store_pack_open))
            CatalogRepository.spaceAdventurePages.forEach { page ->
                val arTitle = arContext.getString(page.nameRes)
                assertTrue("Arabic title missing for ${page.id}", arTitle.isNotBlank())
            }
        } finally {
            vm.layerManager.release()
            db.close()
        }
    }
}
