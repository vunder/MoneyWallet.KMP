package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector
import ru.alexeystarchikov.moneywallet.models.Theme

class ApplicationThemeDetectorImpl(
    appPrefs: ApplicationPreferenceAccessor
) : ApplicationThemeDetector {
    override val isDark: Flow<Boolean?> =
        appPrefs.themeFlow
            .map {
                when (it) {
                    Theme.Dark -> true
                    Theme.Light -> false
                    else -> null
                }
            }
}
