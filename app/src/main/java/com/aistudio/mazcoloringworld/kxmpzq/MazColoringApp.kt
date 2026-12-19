package com.aistudio.mazcoloringworld.kxmpzq

import android.app.Application
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.core.storage.LocalArtworkStorage
import com.aistudio.mazcoloringworld.kxmpzq.data.local.AppDatabase
import com.aistudio.mazcoloringworld.kxmpzq.data.local.SettingsDataStore
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.BillingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.DrawingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.PlayBillingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MazColoringApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val artworkStorage: LocalArtworkStorage by lazy { LocalArtworkStorage(this) }
    val drawingRepository: DrawingRepository by lazy {
        DrawingRepository(database.savedDrawingDao(), artworkStorage)
    }
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(settingsDataStore)
    }
    val billingRepository: BillingRepository by lazy {
        PlayBillingRepository(this, settingsDataStore, persistenceScope)
    }
    val soundManager: SoundManager by lazy { SoundManager() }

    override fun onCreate() {
        super.onCreate()
        billingRepository.connectAndSync()
        appScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                soundManager.soundEffectsEnabled = settings.soundEffectsEnabled
                soundManager.updateMusicState(settings.musicEnabled, settings.musicVolume)
            }
        }
    }
}
