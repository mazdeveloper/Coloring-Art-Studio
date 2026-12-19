package com.aistudio.mazcoloringworld.kxmpzq.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.mazcoloringworld.kxmpzq.core.audio.SoundManager
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppSettings
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.BillingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.OfflineStoreCatalogRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val soundManager: SoundManager,
    private val billingRepository: BillingRepository = OfflineStoreCatalogRepository()
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    val purchasedSkus: StateFlow<Set<String>> = billingRepository.purchasedSkus
    val restoreState: StateFlow<RestorePurchasesState> = billingRepository.restoreState

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            soundManager.playTapPop()
            settingsRepository.setLanguage(language)
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEffectsEnabled(enabled)
            if (enabled) soundManager.playTapPop()
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch {
            soundManager.playTapPop()
            settingsRepository.setMusicEnabled(enabled)
        }
    }

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch {
            settingsRepository.setMusicVolume(volume)
        }
    }

    fun restorePurchases() {
        soundManager.playTapPop()
        billingRepository.restorePurchases()
    }

    fun resetRestoreState() {
        billingRepository.resetRestoreState()
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val soundManager: SoundManager,
        private val billingRepository: BillingRepository = OfflineStoreCatalogRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepository, soundManager, billingRepository) as T
        }
    }
}
