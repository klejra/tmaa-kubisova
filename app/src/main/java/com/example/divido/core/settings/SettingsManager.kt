package com.example.divido.core.settings

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/** Temy z ktorych si uzivatel moze vybrat v nastaveniach. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Podporovane jazyky v aplikacii. */
enum class AppLanguage(val tag: String, val displayName: String) {
    ENGLISH("en", "English"),
    SLOVAK("sk", "Slovenčina"),
    CZECH("cs", "Čeština"),
    SPANISH("es", "Español")
}

/** Ulozisko nastaveni nad SharedPreferences (kluc-hodnota). Hodnoty su spristupnene
 * ako Compose stav, UI sa prekresli pri ich zmene.
 */
object SettingsManager {

    private const val PREFS = "divido_settings"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_LANGUAGE = "language"

    private lateinit var prefs: android.content.SharedPreferences

    // Stav pozorovatelny v Compose
    val themeMode = mutableStateOf(ThemeMode.SYSTEM)
    val language = mutableStateOf(AppLanguage.ENGLISH)

    fun init(context: Context) {
        prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        themeMode.value = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)
        language.value = runCatching {
            AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.name)!!)
        }.getOrDefault(AppLanguage.ENGLISH)
    }

    fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun setLanguage(lang: AppLanguage) {
        language.value = lang
        prefs.edit().putString(KEY_LANGUAGE, lang.name).apply()
    }
}
