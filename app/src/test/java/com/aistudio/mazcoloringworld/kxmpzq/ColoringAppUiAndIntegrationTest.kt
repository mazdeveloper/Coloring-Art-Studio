package com.aistudio.mazcoloringworld.kxmpzq

import android.app.Activity
import android.content.Context
import android.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.localization.LocaleHelper
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.LocalArtworkStorage
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MazColoringWorldTheme
import com.aistudio.mazcoloringworld.kxmpzq.data.local.AppDatabase
import com.aistudio.mazcoloringworld.kxmpzq.data.local.SettingsDataStore
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.BillingConnectionState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.models.PurchaseFlowState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.SavedDrawing
import com.aistudio.mazcoloringworld.kxmpzq.data.models.StorePack
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.BillingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.OfflineStoreCatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.SettingsRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.StoreCatalogDefaults
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoriesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoryPagesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.gallery.GalleryScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.gallery.GalleryViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.home.HomeScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.settings.SettingsScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.settings.SettingsViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.store.ParentGateChallenge
import com.aistudio.mazcoloringworld.kxmpzq.features.store.ParentalGateContent
import com.aistudio.mazcoloringworld.kxmpzq.features.store.StoreScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.store.generateParentGateChallenge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ColoringAppUiAndIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `home screen renders Coloring Art Studio title with panda drawable and no cat drawable`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catDrawableId = context.resources.getIdentifier("img_mascot_cat", "drawable", context.packageName)
        val pandaDrawableId = context.resources.getIdentifier("img_mascot_panda", "drawable", context.packageName)
        assertEquals("Old cat mascot drawable must be completely removed", 0, catDrawableId)
        assertTrue("Panda mascot drawable must be present", pandaDrawableId != 0)

        composeRule.setContent {
            MazColoringWorldTheme(isArabic = false) {
                HomeScreen(
                    onStartColoring = {},
                    onOpenGallery = {},
                    onOpenStore = {},
                    onOpenSettings = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_mascot_slot").assertIsDisplayed()
        composeRule.onNodeWithTag("home_mascot_panda").assertIsDisplayed()
        composeRule.onNodeWithTag("home_start_coloring_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_gallery_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_store_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_settings_button").assertIsDisplayed()
        composeRule.onNodeWithText("Coloring Art Studio").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w560dp-h340dp-land")
    fun `home screen displays panda mascot cleanly on compact landscape phone`() {
        composeRule.setContent {
            MazColoringWorldTheme(isArabic = false) {
                HomeScreen(
                    onStartColoring = {},
                    onOpenGallery = {},
                    onOpenStore = {},
                    onOpenSettings = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_mascot_panda").assertIsDisplayed()
        composeRule.onNodeWithTag("home_start_coloring_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `home screen displays panda mascot cleanly on 7 inch landscape tablet`() {
        composeRule.setContent {
            MazColoringWorldTheme(isArabic = false) {
                HomeScreen(
                    onStartColoring = {},
                    onOpenGallery = {},
                    onOpenStore = {},
                    onOpenSettings = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_mascot_panda").assertIsDisplayed()
        composeRule.onNodeWithTag("home_start_coloring_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
    fun `home screen displays panda mascot cleanly on 10 inch landscape tablet`() {
        composeRule.setContent {
            MazColoringWorldTheme(isArabic = false) {
                HomeScreen(
                    onStartColoring = {},
                    onOpenGallery = {},
                    onOpenStore = {},
                    onOpenSettings = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_mascot_panda").assertIsDisplayed()
        composeRule.onNodeWithTag("home_start_coloring_button").assertIsDisplayed()
    }

    @Test
    fun `home screen switches cleanly to Arabic RTL localization with updated branding`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val arabicContext = LocaleHelper.localizedContext(baseContext, AppLanguage.ARABIC)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides arabicContext,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                MazColoringWorldTheme(isArabic = true) {
                    HomeScreen(
                        onStartColoring = {},
                        onOpenGallery = {},
                        onOpenStore = {},
                        onOpenSettings = {},
                        onPlayTap = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("استوديو فن التلوين").assertIsDisplayed()
        composeRule.onNodeWithText("ابدأ التلوين").assertIsDisplayed()
    }

    @Test
    fun `home screen dynamically recomposes from English to Arabic RTL at runtime`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        var currentLang by mutableStateOf(AppLanguage.ENGLISH)

        composeRule.setContent {
            val localizedContext = remember(baseContext, currentLang) {
                LocaleHelper.localizedContext(baseContext, currentLang)
            }
            val layoutDir = if (currentLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalLayoutDirection provides layoutDir
            ) {
                MazColoringWorldTheme(isArabic = currentLang.isRtl) {
                    HomeScreen(
                        onStartColoring = { currentLang = AppLanguage.ARABIC },
                        onOpenGallery = {},
                        onOpenStore = {},
                        onOpenSettings = {},
                        onPlayTap = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Coloring Art Studio").assertIsDisplayed()

        composeRule.onNodeWithTag("home_start_coloring_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("استوديو فن التلوين").assertIsDisplayed()
        composeRule.onNodeWithText("ابدأ التلوين").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w560dp-h340dp-land")
    fun `categories and pages render on small landscape phone`() {
        composeRule.setContent {
            MazColoringWorldTheme {
                CategoriesScreen(
                    onBack = {},
                    onCategorySelected = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_card_animals").assertIsDisplayed()
        composeRule.onNodeWithTag("category_card_vehicles").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
    fun `category pages render cleanly on 10 inch landscape tablet`() {
        composeRule.setContent {
            MazColoringWorldTheme {
                CategoryPagesScreen(
                    categoryId = CategoryId.ANIMALS,
                    onBack = {},
                    onPageSelected = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("page_card_butterfly").assertIsDisplayed()
        composeRule.onNodeWithTag("page_card_lion").assertIsDisplayed()
    }

    @Test
    fun `parent gate generator creates valid multiplication problems within adult range`() {
        val challenges = List(20) { index ->
            generateParentGateChallenge(Random(index + 100))
        }
        challenges.forEach { challenge ->
            assertTrue(challenge.firstFactor in 11..19)
            assertTrue(challenge.secondFactor in 4..9)
            assertEquals(challenge.firstFactor * challenge.secondFactor, challenge.expectedAnswer)
        }
        // Multiple invocations generate varied challenges
        assertTrue(challenges.toSet().size > 5)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w780dp-h380dp-land")
    fun `parental gate validates multiplication, rejects wrong answer, and allows go back`() {
        var passed = false
        var dismissed = false
        composeRule.setContent {
            MazColoringWorldTheme {
                ParentalGateContent(
                    onPassed = { passed = true },
                    onDismiss = { dismissed = true },
                    challengeOverride = ParentGateChallenge(firstFactor = 14, secondFactor = 6)
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Parents Only").assertIsDisplayed()
        composeRule.onNodeWithText("What is 14 × 6 = ?").assertIsDisplayed()

        // Blank fails
        composeRule.onNodeWithTag("parent_gate_submit").performClick()
        composeRule.waitForIdle()
        assertFalse(passed)
        composeRule.onNodeWithTag("parent_gate_error_text").assertIsDisplayed()

        // Wrong answer fails
        composeRule.onNodeWithTag("parent_gate_input").performTextInput("83")
        composeRule.onNodeWithTag("parent_gate_submit").performClick()
        composeRule.waitForIdle()
        assertFalse(passed)
        composeRule.onNodeWithTag("parent_gate_error_text").assertIsDisplayed()

        // Go Back cancels cleanly
        composeRule.onNodeWithTag("parent_gate_cancel").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
        assertFalse(passed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `store purchase flow requires Parent Gate every session and prevents direct bypass`() {
        val spyBilling = SpyBillingRepository(price = "$2.99")
        composeRule.setContent {
            MazColoringWorldTheme {
                StoreScreen(
                    billingRepository = spyBilling,
                    onBack = {},
                    onPlayTap = {},
                    gateChallengeOverride = ParentGateChallenge(firstFactor = 12, secondFactor = 7)
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("store_pack_starter_world").assertIsDisplayed()
        composeRule.onNodeWithTag("store_inspect_space_adventure").assertIsDisplayed()
        composeRule.onNodeWithText("$2.99").assertIsDisplayed()

        // Clicking unlock pack must open Parent Gate first and must NOT launch billing
        composeRule.onNodeWithTag("store_inspect_space_adventure").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("parent_gate_dialog").assertIsDisplayed()
        assertEquals(0, spyBilling.launchCalls)

        // Solving 12 x 7 = 84 opens Purchase Details
        composeRule.onNodeWithTag("parent_gate_input").performTextInput("84")
        composeRule.onNodeWithTag("parent_gate_submit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("purchase_details_dialog").assertIsDisplayed()
        assertEquals(0, spyBilling.launchCalls)

        // Explicit Purchase via Google Play triggers billing flow
        composeRule.onNodeWithTag("purchase_confirm_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, spyBilling.launchCalls)
        assertEquals("space_adventure", spyBilling.lastLaunchedPackId)

        // Closing Purchase Details clears transient Parent Gate verification; clicking again re-gates!
        composeRule.onNodeWithTag("purchase_details_close").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("store_inspect_space_adventure").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("parent_gate_dialog").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `direct navigation to purchase details route still enforces Parent Gate`() {
        val spyBilling = SpyBillingRepository(price = "$1.99")
        composeRule.setContent {
            MazColoringWorldTheme {
                StoreScreen(
                    billingRepository = spyBilling,
                    onBack = {},
                    onPlayTap = {},
                    initialPurchasePackId = "happy_dinosaurs",
                    gateChallengeOverride = ParentGateChallenge(firstFactor = 13, secondFactor = 5)
                )
            }
        }
        composeRule.waitForIdle()
        // Parent gate blocks immediate access even when opened directly for a pack
        composeRule.onNodeWithTag("parent_gate_dialog").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodes(hasTestTag("purchase_details_dialog")).fetchSemanticsNodes().isEmpty()
        )
        assertEquals(0, spyBilling.launchCalls)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `restore purchases in store requires Parent Gate before calling billing restore`() {
        val spyBilling = SpyBillingRepository(price = "$2.99")
        composeRule.setContent {
            MazColoringWorldTheme {
                StoreScreen(
                    billingRepository = spyBilling,
                    onBack = {},
                    onPlayTap = {},
                    gateChallengeOverride = ParentGateChallenge(firstFactor = 15, secondFactor = 4)
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("store_restore_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("parent_gate_dialog").assertIsDisplayed()
        assertEquals(0, spyBilling.restoreCalls)

        composeRule.onNodeWithTag("parent_gate_input").performTextInput("60")
        composeRule.onNodeWithTag("parent_gate_submit").performClick()
        composeRule.waitForIdle()
        assertEquals(1, spyBilling.restoreCalls)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `settings screen renders Parental Controls, Terms, Privacy, and gated actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(SettingsDataStore(context))
        val spyBilling = SpyBillingRepository(price = "$2.99")
        val vm = SettingsViewModel(
            settingsRepository = repo,
            soundManager = SoundManager().apply { soundEffectsEnabled = false },
            billingRepository = spyBilling
        )
        composeRule.setContent {
            MazColoringWorldTheme {
                SettingsScreen(
                    viewModel = vm,
                    onBack = {},
                    onPlayTap = {},
                    gateChallengeOverride = ParentGateChallenge(firstFactor = 11, secondFactor = 8)
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lang_english").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_arabic").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_parental_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_purchased_content").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_restore_purchases_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_open_store_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_privacy_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_terms_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_about_card").performScrollTo().assertIsDisplayed()

        // Terms & Conditions opens properly
        composeRule.onNodeWithTag("settings_terms_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Parental Restore action requires Parent Gate
        composeRule.onNodeWithTag("settings_restore_purchases_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("parent_gate_dialog").assertIsDisplayed()
        assertEquals(0, spyBilling.restoreCalls)

        composeRule.onNodeWithTag("parent_gate_input").performTextInput("88")
        composeRule.onNodeWithTag("parent_gate_submit").performClick()
        composeRule.waitForIdle()
        assertEquals(1, spyBilling.restoreCalls)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `gallery screen shows drawing title category and progress status for saved artwork`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val storage = LocalArtworkStorage(context)
        val repo = DrawingRepository(db.savedDrawingDao(), storage)
        val page = CatalogRepository.getPageById("butterfly")!!

        val bmp = android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val saved = repo.saveDrawing(
            existingDrawingId = null,
            page = page,
            colorLayer = bmp,
            strokeLayer = bmp,
            compositedPreview = bmp,
            status = DrawingStatus.IN_PROGRESS
        )

        val vm = GalleryViewModel(
            drawingRepository = repo,
            soundManager = SoundManager().apply { soundEffectsEnabled = false }
        )

        composeRule.setContent {
            MazColoringWorldTheme {
                GalleryScreen(
                    viewModel = vm,
                    language = AppLanguage.ENGLISH,
                    onBack = {},
                    onContinueDrawing = {},
                    onPickNewDrawing = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasTestTag("gallery_card_${saved.id}"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gallery_card_${saved.id}").assertIsDisplayed()
        composeRule.onNodeWithText("Butterfly").assertIsDisplayed()
        composeRule.onNodeWithText("Animals").assertIsDisplayed()
        composeRule.onNodeWithText("In Progress").assertIsDisplayed()

        bmp.recycle()
        repo.deleteDrawing(saved.id)
        db.close()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
    fun `category pages screen displays continue label when page has saved progress`() {
        val savedButterfly = SavedDrawing(
            id = "saved-butterfly",
            pageId = "butterfly",
            categoryId = CategoryId.ANIMALS,
            sourceAssetPath = "coloring_pages/animals/butterfly.png",
            titleEn = "Butterfly",
            titleAr = "فراشة",
            thumbnailPath = "/tmp/nonexistent.png",
            colorLayerPath = "/tmp/c.png",
            strokeLayerPath = "/tmp/s.png",
            width = 1024,
            height = 1024,
            status = DrawingStatus.COMPLETED,
            createdAtMillis = 1000L,
            updatedAtMillis = 2000L
        )
        composeRule.setContent {
            MazColoringWorldTheme {
                CategoryPagesScreen(
                    categoryId = CategoryId.ANIMALS,
                    savedByPageId = mapOf("butterfly" to savedButterfly),
                    onBack = {},
                    onPageSelected = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertIsDisplayed()
    }

    private class SpyBillingRepository(price: String) : BillingRepository {
        var launchCalls = 0
        var lastLaunchedPackId: String? = null
        var restoreCalls = 0

        private val _storePacks = MutableStateFlow(
            StoreCatalogDefaults.basePacks.mapIndexed { index, pack ->
                if (pack.productSku != null) {
                    val itemPrice = if (index == 1) price else "$${index + 2}.99"
                    pack.copy(formattedPrice = itemPrice)
                } else {
                    pack
                }
            }
        )
        override val storePacks: StateFlow<List<StorePack>> = _storePacks.asStateFlow()

        private val _purchasedSkus = MutableStateFlow<Set<String>>(emptySet())
        override val purchasedSkus: StateFlow<Set<String>> = _purchasedSkus.asStateFlow()

        private val _connectionState = MutableStateFlow(BillingConnectionState.CONNECTED)
        override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

        private val _purchaseState = MutableStateFlow<PurchaseFlowState>(PurchaseFlowState.Idle)
        override val purchaseState: StateFlow<PurchaseFlowState> = _purchaseState.asStateFlow()

        private val _restoreState = MutableStateFlow<RestorePurchasesState>(RestorePurchasesState.Idle)
        override val restoreState: StateFlow<RestorePurchasesState> = _restoreState.asStateFlow()

        override fun isPlayBillingActive(): Boolean = true
        override fun connectAndSync() = Unit
        override fun refreshCatalogAndPurchases() = Unit
        override fun launchPurchaseFlow(activity: Activity?, packId: String) {
            launchCalls += 1
            lastLaunchedPackId = packId
            _purchaseState.value = PurchaseFlowState.Launching(packId)
        }
        override fun restorePurchases() {
            restoreCalls += 1
            _restoreState.value = RestorePurchasesState.Restored(0)
        }
        override fun resetPurchaseState() {
            _purchaseState.value = PurchaseFlowState.Idle
        }
        override fun resetRestoreState() {
            _restoreState.value = RestorePurchasesState.Idle
        }
        override fun endConnection() = Unit
    }
}
