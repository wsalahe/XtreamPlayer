package com.wsalahe.xtreamplayer

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {

    fun current(context: Context): String =
        context.getSharedPreferences("xtream", Context.MODE_PRIVATE).getString("lang", "ar") ?: "ar"

    fun wrap(base: Context): Context {
        val code = current(base)
        val locale = Locale(code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
