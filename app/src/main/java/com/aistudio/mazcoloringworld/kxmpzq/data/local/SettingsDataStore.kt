package com.aistudio.mazcoloringworld.kxmpzq.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

// Keep DataStore name unchanged to preserve existing user settings across upgrades.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maz_coloring_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val UNLOCKED_PACK_SKUS = stringSetPreferencesKey("unlocked_pack_skus")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val defaultLang = if (Locale.getDefault().language == "ar") {
            AppLanguage.ARABIC
        } else {
            AppLanguage.ENGLISH
        }
        AppSettings(
            language = prefs[Keys.LANGUAGE]?.let { AppLanguage.fromCode(it) } ?: defaultLang,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.45f).coerceIn(0f, 1f)
        )
    }

    val unlockedPackSkusFlow: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.UNLOCKED_PACK_SKUS] ?: emptySet()
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setUnlockedPackSkus(skus: Set<String>) {
        context.settingsDataStore.edit { it[Keys.UNLOCKED_PACK_SKUS] = skus }
    }

    suspend fun addUnlockedPackSkus(skus: Set<String>) {
        if (skus.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_PACK_SKUS] ?: emptySet()
            prefs[Keys.UNLOCKED_PACK_SKUS] = current + skus
        }
    }
}
