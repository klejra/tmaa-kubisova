package com.example.divido.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Orange600,
    onPrimary = Color.White,
    primaryContainer = Orange100,
    onPrimaryContainer = Orange900,
    secondary = Orange500,
    onSecondary = Color.White,
    secondaryContainer = Orange200,
    onSecondaryContainer = Orange900,
    tertiary = Orange700,
    onTertiary = Color.White,
    background = Orange50,
    onBackground = Orange950,
    surface = Color(0xFFFFFBF7),
    onSurface = Orange950,
    surfaceVariant = Orange100,
    onSurfaceVariant = Orange800,
    outline = Orange400,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Orange400,
    onPrimary = Orange950,
    primaryContainer = Orange700,
    onPrimaryContainer = Orange100,
    secondary = Orange300,
    onSecondary = Orange950,
    secondaryContainer = Orange800,
    onSecondaryContainer = Orange100,
    tertiary = Orange300,
    onTertiary = Orange950,
    background = Color(0xFF1A1206),
    onBackground = Orange100,
    surface = Color(0xFF241A0C),
    onSurface = Orange100,
    surfaceVariant = Orange900,
    onSurfaceVariant = Orange200,
    outline = Orange600,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun DividoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
