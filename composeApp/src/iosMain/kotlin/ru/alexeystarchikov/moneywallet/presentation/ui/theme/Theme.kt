package ru.alexeystarchikov.moneywallet.presentation.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
actual fun AppTheme(
    useDarkTheme: Boolean?,// isSystemInDarkTheme(),
    useDynamicColor: Boolean?,
    content: @Composable () -> Unit
) {
    val isDark = useDarkTheme ?: isSystemInDarkTheme()
    val colors = when {
        isDark -> DarkColors
        else -> LightColors
    }

    customColors = if (!isDark) {
        customLightColors
    } else {
        customDarkColors
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}