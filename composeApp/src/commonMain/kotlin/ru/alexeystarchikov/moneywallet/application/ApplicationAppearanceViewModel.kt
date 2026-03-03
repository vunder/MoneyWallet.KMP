package ru.alexeystarchikov.moneywallet.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector
import ru.alexeystarchikov.moneywallet.models.Theme

@OptIn(ExperimentalCoroutinesApi::class)
class ApplicationAppearanceViewModel(
    private val appThemeDetector: ApplicationThemeDetector,
    appPrefs: ApplicationPreferenceAccessor
) : ViewModel() {
    val isDark = appPrefs.themeFlow
        .flatMapLatest {
            if (it == Theme.System)
                appThemeDetector.isDark
            else
                flowOf(it == Theme.Dark)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)
}
