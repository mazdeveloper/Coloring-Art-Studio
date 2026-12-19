package com.aistudio.mazcoloringworld.kxmpzq.data.repositories

import com.aistudio.mazcoloringworld.kxmpzq.data.local.SettingsDataStore
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppSettings
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settings: Flow<AppSettings> = dataStore.settingsFlow

    suspend fun setLanguage(language: AppLanguage) = dataStore.setLanguage(language)

    suspend fun setSoundEffectsEnabled(enabled: Boolean) =
        dataStore.setSoundEffectsEnabled(enabled)

    suspend fun setMusicEnabled(enabled: Boolean) = dataStore.setMusicEnabled(enabled)

    suspend fun setMusicVolume(volume: Float) = dataStore.setMusicVolume(volume)
}
