package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Theme
import javax.inject.Inject

@HiltViewModel
class ApplicationPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    val theme
        get() = preferenceAccessor.themeFlow.stateIn(viewModelScope, SharingStarted.Lazily, Theme.System)

    fun setTheme(value: Theme) {
        preferenceAccessor.theme = value
    }

    val language
        get() = preferenceAccessor.languageFlow.stateIn(viewModelScope, SharingStarted.Lazily, "System")

    fun setLanguage(value: String) {
        preferenceAccessor.language = value
    }
}
