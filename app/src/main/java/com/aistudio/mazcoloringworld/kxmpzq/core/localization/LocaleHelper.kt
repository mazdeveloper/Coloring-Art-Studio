package com.aistudio.mazcoloringworld.kxmpzq.core.localization

import android.content.Context
import android.content.res.Configuration
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import java.util.Locale

object LocaleHelper {

    fun localizedContext(baseContext: Context, language: AppLanguage): Context {
        val locale = Locale.forLanguageTag(language.code)
        Locale.setDefault(locale)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return baseContext.createConfigurationContext(config)
    }
}
