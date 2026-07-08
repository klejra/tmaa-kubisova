package com.example.divido

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import com.example.divido.core.settings.AppLanguage
import com.example.divido.core.settings.SettingsManager
import com.example.divido.core.settings.ThemeMode
import com.example.divido.ui.theme.DividoTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    /** Aplikuje ulozeny jazyk aolikacie prepisanim lokalu zakladneho kontextu. */
    override fun attachBaseContext(newBase: Context) {
        SettingsManager.init(newBase)

        val langTag = SettingsManager.language.value.tag

        val locale = Locale(langTag)
        Locale.setDefault(locale)

        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by SettingsManager.themeMode

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DividoTheme(darkTheme = darkTheme) {
                DividoNavHost()
            }
        }
    }
}
