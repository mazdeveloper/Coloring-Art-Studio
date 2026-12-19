package com.aistudio.mazcoloringworld.kxmpzq

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.aistudio.mazcoloringworld.kxmpzq.MazColoringApp
import com.aistudio.mazcoloringworld.kxmpzq.core.localization.LocaleHelper
import com.aistudio.mazcoloringworld.kxmpzq.core.navigation.MazAppNavHost
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MazColoringWorldTheme
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.LocalHostActivity
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MazColoringApp

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, settings.language) {
                LocaleHelper.localizedContext(baseContext, settings.language)
            }
            val layoutDirection = if (settings.language.isRtl) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalLayoutDirection provides layoutDirection,
                LocalHostActivity provides this@MainActivity,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity,
                LocalLifecycleOwner provides this@MainActivity,
                LocalSavedStateRegistryOwner provides this@MainActivity
            ) {
                MazColoringWorldTheme(isArabic = settings.language.isRtl) {
                    MazAppNavHost(
                        app = app,
                        currentLanguage = settings.language
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        (application as? MazColoringApp)?.soundManager?.stopBackgroundMusic()
    }

    override fun onResume() {
        super.onResume()
        val app = application as? MazColoringApp ?: return
        app.billingRepository.refreshCatalogAndPurchases()
        // Re-sync music if enabled when returning to foreground
        if (app.soundManager.musicEnabled) {
            app.soundManager.updateMusicState(true, app.soundManager.musicVolume)
        }
    }
}
