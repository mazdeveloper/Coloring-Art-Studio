package com.aistudio.mazcoloringworld.kxmpzq

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.aistudio.mazcoloringworld.kxmpzq.coloring.BrushSize
import com.aistudio.mazcoloringworld.kxmpzq.coloring.ColoringTool
import com.aistudio.mazcoloringworld.kxmpzq.coloring.StrokePoint
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.LocalArtworkStorage
import com.aistudio.mazcoloringworld.kxmpzq.data.local.AppDatabase
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.DrawingStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import com.aistudio.mazcoloringworld.kxmpzq.features.coloring.ColoringViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ColoringWorkflowIntegrationTest {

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
        while (vm.uiState.value.isLoading && tries < 150) {
            Thread.sleep(20)
            tries++
        }
        assertFalse("ColoringViewModel should finish loading", vm.uiState.value.isLoading)
    }

    private fun buildFreshDiskDb(context: Context, dbName: String): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
    }

    @Test
    fun `full coloring integration workflow fill draw undo redo save and reload`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "workflow_manual_${System.nanoTime()}.db"
        val db = buildFreshDiskDb(context, dbName)
        val storage = LocalArtworkStorage(context)
        val repo = DrawingRepository(db.savedDrawingDao(), storage)
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        val vm1 = ColoringViewModel(
            pageId = "butterfly",
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vm1)

        // Fill left wing Red
        vm1.selectTool(ColoringTool.FILL)
        vm1.selectColor(androidx.compose.ui.graphics.Color.Red)
        vm1.onFillTap(0.28f, 0.38f)
        Thread.sleep(120)

        val workSize = vm1.layerManager.workSize
        assertEquals(
            Color.RED,
            vm1.layerManager.colorLayer!!.getPixel((0.28f * workSize).toInt(), (0.38f * workSize).toInt())
        )
        assertEquals(Color.WHITE, vm1.layerManager.colorLayer!!.getPixel(4, 4))

        // Draw Blue stroke
        vm1.selectTool(ColoringTool.DRAW)
        vm1.selectColor(androidx.compose.ui.graphics.Color.Blue)
        vm1.selectBrushSize(BrushSize.MEDIUM)
        vm1.onStrokeFinished(listOf(StrokePoint(0.45f, 0.50f), StrokePoint(0.55f, 0.50f)))
        Thread.sleep(100)

        // Black outline remains on top
        val composited = vm1.layerManager.renderComposited(highResolution = false)!!
        val strokeY = (0.50f * composited.height).toInt()
        val hasBlackOutlineOnStroke = ((0.40f * composited.width).toInt()..(0.60f * composited.width).toInt())
            .any { px ->
                val c = composited.getPixel(px, strokeY)
                Color.red(c) < 35 && Color.green(c) < 35 && Color.blue(c) < 35
            }
        assertTrue("Black outline must stay visible on top of blue stroke", hasBlackOutlineOnStroke)

        // Undo & Redo
        vm1.undo()
        Thread.sleep(80)
        assertEquals(0, Color.alpha(vm1.layerManager.strokeLayer!!.getPixel(workSize / 2, workSize / 2)))
        vm1.redo()
        Thread.sleep(80)
        assertEquals(Color.BLUE, vm1.layerManager.strokeLayer!!.getPixel(workSize / 2, workSize / 2))

        // Manual save & reload
        vm1.saveToGallery()
        vm1.awaitPendingAutoSave()
        val savedList = repo.savedDrawings.first()
        assertTrue(savedList.isNotEmpty())
        val savedId = vm1.uiState.value.savedDrawingId!!

        val vm2 = ColoringViewModel(
            pageId = "butterfly",
            initialSavedDrawingId = savedId,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vm2)
        assertEquals(
            Color.RED,
            vm2.layerManager.colorLayer!!.getPixel((0.28f * workSize).toInt(), (0.38f * workSize).toInt())
        )
        assertEquals(Color.BLUE, vm2.layerManager.strokeLayer!!.getPixel(workSize / 2, workSize / 2))

        composited.recycle()
        repo.deleteDrawing(savedId)
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `automatic saving without pressing save restores from categories and gallery across process restarts`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "workflow_autosave_${System.nanoTime()}.db"
        var db = buildFreshDiskDb(context, dbName)
        var repo = DrawingRepository(db.savedDrawingDao(), LocalArtworkStorage(context))
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        // 1. Open blank butterfly page
        val vm1 = ColoringViewModel(
            pageId = "butterfly",
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vm1)
        val workSize = vm1.layerManager.workSize

        // 2. Fill two regions with different colors + draw a freehand stroke (NO manual Save press!)
        vm1.selectTool(ColoringTool.FILL)
        vm1.selectColor(androidx.compose.ui.graphics.Color.Red)
        vm1.onFillTap(0.28f, 0.38f)
        Thread.sleep(80)

        vm1.selectColor(androidx.compose.ui.graphics.Color.Green)
        vm1.onFillTap(0.72f, 0.38f)
        Thread.sleep(80)

        vm1.selectTool(ColoringTool.DRAW)
        vm1.selectColor(androidx.compose.ui.graphics.Color.Blue)
        vm1.onStrokeFinished(listOf(StrokePoint(0.45f, 0.50f), StrokePoint(0.55f, 0.50f)))
        Thread.sleep(80)

        // 3. Exit page (triggers flushAutoSave) & await background IO
        vm1.flushAutoSave()
        vm1.awaitPendingAutoSave()

        // 4. Verify Gallery contains colored drawing & thumbnail actually shows colored pixels
        val galleryAfterExit = repo.savedDrawings.first()
        assertEquals(1, galleryAfterExit.size)
        val saved = galleryAfterExit.first()
        assertEquals("butterfly", saved.pageId)
        assertEquals(DrawingStatus.IN_PROGRESS, saved.status)
        assertEquals(workSize, saved.width)
        assertEquals(workSize, saved.height)

        val thumbBmp = BitmapFactory.decodeFile(saved.thumbnailPath)
        assertNotNull("Thumbnail PNG must exist on disk", thumbBmp)
        val thumbWingPixel = thumbBmp!!.getPixel((0.28f * thumbBmp.width).toInt(), (0.38f * thumbBmp.height).toInt())
        assertTrue(
            "Thumbnail must display the red wing instead of blank white",
            Color.red(thumbWingPixel) > 200 && Color.green(thumbWingPixel) < 60
        )
        thumbBmp.recycle()

        // 5. Reopen same page via Categories (initialSavedDrawingId = null) -> must restore progress!
        val vmFromCategories = ColoringViewModel(
            pageId = "butterfly",
            initialSavedDrawingId = null,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vmFromCategories)
        assertEquals(saved.id, vmFromCategories.uiState.value.savedDrawingId)
        assertEquals(
            Color.RED,
            vmFromCategories.layerManager.colorLayer!!.getPixel((0.28f * workSize).toInt(), (0.38f * workSize).toInt())
        )
        assertEquals(
            Color.GREEN,
            vmFromCategories.layerManager.colorLayer!!.getPixel((0.72f * workSize).toInt(), (0.38f * workSize).toInt())
        )
        assertEquals(
            Color.BLUE,
            vmFromCategories.layerManager.strokeLayer!!.getPixel(workSize / 2, workSize / 2)
        )

        // 6. Use Eraser across center stroke -> wait for debounced auto-save
        vmFromCategories.selectTool(ColoringTool.ERASER)
        vmFromCategories.selectBrushSize(BrushSize.LARGE)
        vmFromCategories.onStrokeFinished(listOf(StrokePoint(0.48f, 0.50f), StrokePoint(0.52f, 0.50f)))
        Thread.sleep(550) // Let debounce timer fire automatically without manual flush
        vmFromCategories.awaitPendingAutoSave()

        // 7. Close DB & reopen fresh Room + Repository + ViewModel (simulating full app restart)
        db.close()
        db = buildFreshDiskDb(context, dbName)
        repo = DrawingRepository(db.savedDrawingDao(), LocalArtworkStorage(context))

        val vmAfterRestart = ColoringViewModel(
            pageId = "butterfly",
            initialSavedDrawingId = saved.id,
            drawingRepository = repo,
            soundManager = sound
        )
        waitUntilLoaded(vmAfterRestart)
        assertEquals(
            Color.RED,
            vmAfterRestart.layerManager.colorLayer!!.getPixel((0.28f * workSize).toInt(), (0.38f * workSize).toInt())
        )
        assertEquals(
            Color.GREEN,
            vmAfterRestart.layerManager.colorLayer!!.getPixel((0.72f * workSize).toInt(), (0.38f * workSize).toInt())
        )
        assertEquals(
            "Erased center portion must persist after restart",
            0,
            Color.alpha(vmAfterRestart.layerManager.strokeLayer!!.getPixel(workSize / 2, workSize / 2))
        )

        // 8. Clear drawing -> auto-saves NOT_STARTED & removes blank preview from gallery; Undo brings it back
        vmAfterRestart.clearPage()
        Thread.sleep(80)
        vmAfterRestart.awaitPendingAutoSave()
        assertTrue(repo.savedDrawings.first().isEmpty())

        vmAfterRestart.undo()
        Thread.sleep(80)
        vmAfterRestart.awaitPendingAutoSave()
        assertEquals(1, repo.savedDrawings.first().size)

        // 9. Delete drawing -> removes saved files & DB row while original asset remains intact
        repo.deleteDrawing(saved.id)
        assertTrue(repo.savedDrawings.first().isEmpty())
        assertFalse(File(saved.thumbnailPath).exists())
        val originalAsset = repo.loadSourcePageBitmap("coloring_pages/animals/butterfly.png")
        assertNotNull("Original asset must remain intact after deleting saved drawing", originalAsset)
        originalAsset?.recycle()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `multiple drawings save and restore independently without mixing progress`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "workflow_multi_${System.nanoTime()}.db"
        val db = buildFreshDiskDb(context, dbName)
        val repo = DrawingRepository(db.savedDrawingDao(), LocalArtworkStorage(context))
        val sound = SoundManager().apply { soundEffectsEnabled = false }

        val vmButterfly = ColoringViewModel("butterfly", null, repo, sound)
        val vmCar = ColoringViewModel("car", null, repo, sound)
        val vmApple = ColoringViewModel("apple", null, repo, sound)
        waitUntilLoaded(vmButterfly)
        waitUntilLoaded(vmCar)
        waitUntilLoaded(vmApple)

        vmButterfly.selectColor(androidx.compose.ui.graphics.Color.Red)
        vmButterfly.onFillTap(0.28f, 0.38f)

        vmCar.selectColor(androidx.compose.ui.graphics.Color.Blue)
        vmCar.onFillTap(0.40f, 0.58f)

        vmApple.selectColor(androidx.compose.ui.graphics.Color.Green)
        vmApple.onFillTap(0.50f, 0.55f)

        var waitTries = 0
        while (
            (!vmButterfly.uiState.value.canUndo ||
                !vmCar.uiState.value.canUndo ||
                !vmApple.uiState.value.canUndo) &&
            waitTries < 150
        ) {
            Thread.sleep(20)
            waitTries++
        }
        assertTrue(vmButterfly.uiState.value.canUndo)
        assertTrue(vmCar.uiState.value.canUndo)
        assertTrue(vmApple.uiState.value.canUndo)

        vmButterfly.awaitPendingAutoSave()
        vmCar.awaitPendingAutoSave()
        vmApple.awaitPendingAutoSave()

        vmButterfly.layerManager.release()
        vmCar.layerManager.release()
        vmApple.layerManager.release()

        val saved = repo.savedDrawings.first()
        assertEquals(3, saved.size)
        val byPage = saved.associateBy { it.pageId }
        assertNotEquals(byPage["butterfly"]!!.id, byPage["car"]!!.id)
        assertNotEquals(byPage["car"]!!.id, byPage["apple"]!!.id)
        assertEquals(CategoryId.ANIMALS, byPage["butterfly"]!!.categoryId)
        assertEquals(CategoryId.VEHICLES, byPage["car"]!!.categoryId)
        assertEquals(CategoryId.FRUITS_VEGETABLES, byPage["apple"]!!.categoryId)

        // Reopen each independently and confirm distinct colors
        val reButterfly = ColoringViewModel("butterfly", null, repo, sound)
        val reCar = ColoringViewModel("car", null, repo, sound)
        val reApple = ColoringViewModel("apple", null, repo, sound)
        waitUntilLoaded(reButterfly)
        waitUntilLoaded(reCar)
        waitUntilLoaded(reApple)

        val ws = reButterfly.layerManager.workSize
        assertEquals(Color.RED, reButterfly.layerManager.colorLayer!!.getPixel((0.28f * ws).toInt(), (0.38f * ws).toInt()))
        assertEquals(Color.BLUE, reCar.layerManager.colorLayer!!.getPixel((0.40f * ws).toInt(), (0.58f * ws).toInt()))
        assertEquals(Color.GREEN, reApple.layerManager.colorLayer!!.getPixel((0.50f * ws).toInt(), (0.55f * ws).toInt()))

        reButterfly.layerManager.release()
        reCar.layerManager.release()
        reApple.layerManager.release()
        saved.forEach { repo.deleteDrawing(it.id) }
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `room migration 1 to 2 preserves existing v1 saved drawings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"

        // Create a raw v1 database table with 1 existing record
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS saved_drawings (
                                id TEXT NOT NULL PRIMARY KEY,
                                pageId TEXT NOT NULL,
                                categoryId TEXT NOT NULL,
                                titleEn TEXT NOT NULL,
                                titleAr TEXT NOT NULL,
                                thumbnailPath TEXT NOT NULL,
                                colorLayerPath TEXT NOT NULL,
                                strokeLayerPath TEXT NOT NULL,
                                createdAtMillis INTEGER NOT NULL,
                                updatedAtMillis INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO saved_drawings VALUES (
                                'legacy-1', 'butterfly', 'ANIMALS', 'Butterfly', 'فراشة',
                                '/tmp/t.png', '/tmp/c.png', '/tmp/s.png', 1000, 2000
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(
                        db: androidx.sqlite.db.SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()

        // Open with Room v2 + MIGRATION_1_2
        val upgradedDb = buildFreshDiskDb(context, dbName)
        val repo = DrawingRepository(upgradedDb.savedDrawingDao(), LocalArtworkStorage(context))
        val migrated = repo.getSavedDrawing("legacy-1")
        assertNotNull("Legacy v1 drawing must survive migration to v2", migrated)
        assertEquals("butterfly", migrated!!.pageId)
        assertEquals(DrawingStatus.IN_PROGRESS, migrated.status)
        assertEquals(1024, migrated.width)
        assertEquals(1024, migrated.height)

        upgradedDb.close()
        context.deleteDatabase(dbName)
    }
}
