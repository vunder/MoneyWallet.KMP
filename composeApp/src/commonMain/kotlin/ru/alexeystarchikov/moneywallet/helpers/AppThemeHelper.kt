package ru.alexeystarchikov.moneywallet.helpers

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import ru.alexeystarchikov.moneywallet.models.Theme

object AppThemeHelper {
    @Composable
    fun isDarkTheme(theme: Theme): Boolean {
        return when (theme) {
            Theme.Light -> false
            Theme.Dark -> true
            Theme.System -> isSystemInDarkTheme()
        }
    }
}
