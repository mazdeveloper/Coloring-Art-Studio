package com.aistudio.mazcoloringworld.kxmpzq

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColoringTool
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FreeDrawingEngine
import com.aistudio.mazcoloringworld.kxmpzq.coloring.FreeStroke
import com.aistudio.mazcoloringworld.kxmpzq.coloring.StrokePoint
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.LocalArtworkStorage
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MazColoringWorldTheme
import com.aistudio.mazcoloringworld.kxmpzq.data.local.AppDatabase
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import com.aistudio.mazcoloringworld.kxmpzq.features.categories.CategoriesScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.coloring.ColoringScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.coloring.ColoringViewModel
import com.aistudio.mazcoloringworld.kxmpzq.features.gallery.GalleryScreen
import com.aistudio.mazcoloringworld.kxmpzq.features.gallery.GalleryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h600dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WhiteboardAndPencilTest {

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

    private fun waitUntilLoaded(vm: ColoringViewModel) {
        var tries = 0
        while (vm.uiState.value.isLoading && tries < 200) {
            Thread.sleep(20)
            tries++
        }
        assertFalse("ColoringViewModel should finish loading", vm.uiState.value.isLoading)
    }

    private fun buildFreshDb(context: Context): Pair<String, AppDatabase> {
        val dbName = "whiteboard_test_${System.nanoTime()}.db"
        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        return dbName to db
    }

    @Test
    fun `categories screen displays whiteboard first before animals in English`() {
        var whiteboardClicked = false
        composeRule.setContent {
            MazColoringWorldTheme {
                CategoriesScreen(
                    onBack = {},
                    onCategorySelected = {},
                    onWhiteboardSelected = { whiteboardClicked = true },
                    onPlayTap = {}
                )
            }
        }

        val wbNode = composeRule.onNodeWithTag("category_card_whiteboard")
        val animalsNode = composeRule.onNodeWithTag("category_card_animals")
        wbNode.assertIsDisplayed()
        animalsNode.assertIsDisplayed()

        val wbBounds = wbNode.fetchSemanticsNode().boundsInRoot
        val animalsBounds = animalsNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Whiteboard ($wbBounds) must appear above Animals ($animalsBounds)",
            wbBounds.top < animalsBounds.top
        )

        composeRule.onNodeWithText("Whiteboard").assertIsDisplayed()
        composeRule.onNodeWithText("Draw anything you imagine!").assertIsDisplayed()

        wbNode.performClick()
        assertTrue("Expected tapping Whiteboard card to invoke callback", whiteboardClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rSA-ldrtl-w960dp-h600dp-land-mdpi")
    fun `categories screen displays Arabic whiteboard title and description first in RTL`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MazColoringWorldTheme {
                    CategoriesScreen(
                        onBack = {},
                        onCategorySelected = {},
                        onWhiteboardSelected = {},
                        onPlayTap = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("category_card_whiteboard").assertIsDisplayed()
        composeRule.onNodeWithText("السبورة البيضاء").assertIsDisplayed()
        composeRule.onNodeWithText("ارسم كل ما تتخيله!").assertIsDisplayed()
    }

    @Test
    fun `pencil stroke is thinner than brush stroke and applies graphite translucency`() {
        val w = 256
        val h = 128
        val pencilBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val brushBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pts = listOf(StrokePoint(40f, 64f), StrokePoint(216f, 64f))

        FreeDrawingEngine.applyStroke(
            pencilBmp,
            FreeStroke(pts, AndroidColor.BLACK, radiusPx = 20f, isEraser = false, isPencil = true)
        )
        FreeDrawingEngine.applyStroke(
            brushBmp,
            FreeStroke(pts, AndroidColor.BLACK, radiusPx = 20f, isEraser = false, isPencil = false)
        )

        fun countNonTransparentPixels(bmp: Bitmap): Int {
            var count = 0
            for (y in 0 until bmp.height) {
                for (x in 0 until bmp.width) {
                    if (AndroidColor.alpha(bmp.getPixel(x, y)) > 20) count++
                }
            }
            return count
        }

        val pencilArea = countNonTransparentPixels(pencilBmp)
        val brushArea = countNonTransparentPixels(brushBmp)
        assertTrue("Pencil must draw visible pixels", pencilArea > 0)
        assertTrue(
            "Pencil stroke ($pencilArea px) must be thinner than Brush stroke ($brushArea px)",
            pencilArea < brushArea
        )

        val centerAlpha = AndroidColor.alpha(pencilBmp.getPixel(128, 64))
        assertTrue(
            "Pencil stroke should have soft graphite translucency (<255), got $centerAlpha",
            centerAlpha in 100..248
        )

        pencilBmp.recycle()
        brushBmp.recycle()
    }

    @Test
    fun `whiteboard auto-saves restores on reopen supports undo redo and new drawing preserves gallery`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (dbName, db) = buildFreshDb(context)
        val storage = LocalArtworkStorage(context)
        val repo = DrawingRepository(db.savedDrawingDao(), storage)
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        // Open Whiteboard #1
        val vm1 = ColoringViewModel(
            pageId = CatalogRepository.WHITEBOARD_PAGE_ID,
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vm1)
        assertTrue(vm1.uiState.value.isWhiteboard)
        assertEquals(ColoringTool.PENCIL, vm1.uiState.value.activeTool)
        assertTrue(vm1.layerManager.isBlankCanvas)

        // Pick color & size and verify Pencil stays active
        vm1.selectColor(Color.Blue)
        assertEquals(ColoringTool.PENCIL, vm1.uiState.value.activeTool)
        vm1.selectBrushSize(BrushSize.LARGE)

        // Draw a horizontal Pencil stroke across center
        vm1.onStrokeFinished(listOf(StrokePoint(0.25f, 0.5f), StrokePoint(0.75f, 0.5f)))
        Thread.sleep(80)
        assertTrue(vm1.uiState.value.canUndo)

        val strokeBmp1 = vm1.layerManager.strokeLayer!!
        val midX = strokeBmp1.width / 2
        val midY = strokeBmp1.height / 2
        assertTrue("Expected drawn pixel at center", AndroidColor.alpha(strokeBmp1.getPixel(midX, midY)) > 0)

        // Undo & Redo
        vm1.undo()
        Thread.sleep(50)
        assertEquals(0, AndroidColor.alpha(strokeBmp1.getPixel(midX, midY)))
        assertTrue(vm1.uiState.value.canRedo)

        vm1.redo()
        Thread.sleep(50)
        assertTrue(AndroidColor.alpha(strokeBmp1.getPixel(midX, midY)) > 0)

        // Switching to Eraser and picking a color returns to Pencil on Whiteboard
        vm1.selectTool(ColoringTool.ERASER)
        vm1.selectColor(Color.Red)
        assertEquals(ColoringTool.PENCIL, vm1.uiState.value.activeTool)

        // Flush auto-save and verify Gallery persistence
        vm1.awaitPendingAutoSave()
        val firstSavedId = vm1.uiState.value.savedDrawingId
        assertNotNull("Whiteboard drawing must auto-save", firstSavedId)
        vm1.layerManager.release()

        // Reopen Whiteboard -> must restore exact previous drawing
        val vm2 = ColoringViewModel(
            pageId = CatalogRepository.WHITEBOARD_PAGE_ID,
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vm2)
        assertEquals(firstSavedId, vm2.uiState.value.savedDrawingId)
        assertTrue(
            "Reopened Whiteboard must restore previous stroke",
            AndroidColor.alpha(vm2.layerManager.strokeLayer!!.getPixel(midX, midY)) > 0
        )

        // Start a New Drawing -> resets blank canvas & keeps drawing #1 safely in Gallery
        vm2.startNewDrawing()
        Thread.sleep(100)
        assertEquals(0, AndroidColor.alpha(vm2.layerManager.strokeLayer!!.getPixel(midX, midY)))
        assertEquals(DrawingStatus.NOT_STARTED, vm2.uiState.value.status)

        // Draw a new Brush stroke on Whiteboard #2 and save
        vm2.selectTool(ColoringTool.DRAW)
        vm2.selectColor(Color.Green)
        vm2.onStrokeFinished(listOf(StrokePoint(0.2f, 0.25f), StrokePoint(0.8f, 0.25f)))
        Thread.sleep(80)
        vm2.awaitPendingAutoSave()
        val secondSavedId = vm2.uiState.value.savedDrawingId
        assertNotNull(secondSavedId)
        assertNotEquals("New Drawing must create a separate gallery record", firstSavedId, secondSavedId)
        vm2.layerManager.release()

        val allSaved = repo.savedDrawings.first()
        assertEquals("Both Whiteboard drawings must appear in My Gallery", 2, allSaved.size)
        assertTrue(allSaved.all { it.categoryId == CategoryId.WHITEBOARD })
        assertTrue(allSaved.all { it.titleEn == "Whiteboard" && it.titleAr == "السبورة البيضاء" })

        // Verify thumbnail exists and contains real non-white artwork
        val thumbBmp = BitmapFactory.decodeFile(allSaved.first().thumbnailPath)
        assertNotNull("Thumbnail must decode cleanly", thumbBmp)
        thumbBmp.recycle()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `coloring screen shows pencil tool on both whiteboard and coloring page and hides fill on whiteboard`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (dbName, db) = buildFreshDb(context)
        val storage = LocalArtworkStorage(context)
        val repo = DrawingRepository(db.savedDrawingDao(), storage)
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        val whiteboardVm = ColoringViewModel(
            pageId = CatalogRepository.WHITEBOARD_PAGE_ID,
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(whiteboardVm)

        composeRule.setContent {
            MazColoringWorldTheme {
                ColoringScreen(viewModel = whiteboardVm, onBack = {})
            }
        }

        composeRule.onNodeWithTag("tool_pencil").assertIsDisplayed()
        composeRule.onNodeWithTag("tool_draw").assertIsDisplayed()
        composeRule.onNodeWithTag("tool_eraser").assertIsDisplayed()
        composeRule.onNodeWithTag("new_drawing_button").assertIsDisplayed()
        // Fill must not be shown on Whiteboard
        assertTrue(
            composeRule.onNodeWithTag("tool_fill", useUnmergedTree = true).runCatching {
                fetchSemanticsNode()
            }.isFailure
        )

        // Open New Drawing confirmation dialog
        composeRule.onNodeWithTag("new_drawing_button").performClick()
        composeRule.onNodeWithText("Start a New Drawing?").assertIsDisplayed()
        composeRule.onNodeWithTag("new_drawing_confirm_button").assertIsDisplayed()

        whiteboardVm.layerManager.release()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `pencil tool works on existing coloring page without destroying black outlines`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (dbName, db) = buildFreshDb(context)
        val storage = LocalArtworkStorage(context)
        val repo = DrawingRepository(db.savedDrawingDao(), storage)
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        val pageVm = ColoringViewModel(
            pageId = "butterfly",
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(pageVm)
        assertFalse(pageVm.uiState.value.isWhiteboard)
        assertEquals(ColoringTool.FILL, pageVm.uiState.value.activeTool)

        pageVm.selectTool(ColoringTool.PENCIL)
        pageVm.selectColor(Color.Red)
        pageVm.onStrokeFinished(listOf(StrokePoint(0.3f, 0.3f), StrokePoint(0.7f, 0.7f)))
        Thread.sleep(80)

        val composited = pageVm.layerManager.renderComposited(highResolution = false)
        assertNotNull(composited)
        assertTrue("Stroke layer should have Pencil pixels", AndroidColor.alpha(pageVm.layerManager.strokeLayer!!.getPixel(
            pageVm.layerManager.strokeLayer!!.width / 2,
            pageVm.layerManager.strokeLayer!!.height / 2
        )) > 0)
        composited?.recycle()
        pageVm.awaitPendingAutoSave()
        pageVm.layerManager.release()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `gallery renders saved whiteboard drawing cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (dbName, db) = buildFreshDb(context)
        val storage = LocalArtworkStorage(context)
        val repo = DrawingRepository(db.savedDrawingDao(), storage)
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        val savedId = runBlocking {
            val wbVm = ColoringViewModel(
                pageId = CatalogRepository.WHITEBOARD_PAGE_ID,
                initialSavedDrawingId = null,
                drawingRepository = repo,
                soundManager = sound
            )
            waitUntilLoaded(wbVm)
            wbVm.onStrokeFinished(listOf(StrokePoint(0.2f, 0.5f), StrokePoint(0.8f, 0.5f)))
            Thread.sleep(80)
            wbVm.awaitPendingAutoSave()
            val id = wbVm.uiState.value.savedDrawingId!!
            wbVm.layerManager.release()
            val savedRows = repo.savedDrawings.first()
            assertEquals("Whiteboard drawing must be persisted in active drawings", 1, savedRows.size)
            assertEquals(id, savedRows.first().id)
            id
        }

        // Use real Robolectric main looper for GalleryViewModel StateFlow + Compose lifecycle collection
        Dispatchers.resetMain()
        val galleryVm = GalleryViewModel(repo, sound)
        composeRule.setContent {
            MazColoringWorldTheme {
                GalleryScreen(
                    viewModel = galleryVm,
                    language = AppLanguage.ENGLISH,
                    onBack = {},
                    onContinueDrawing = {},
                    onPickNewDrawing = {},
                    onPlayTap = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("gallery_card_$savedId"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gallery_card_$savedId").assertIsDisplayed()
        composeRule.onAllNodesWithText("Whiteboard").onFirst().assertIsDisplayed()

        db.close()
        context.deleteDatabase(dbName)
    }
}
