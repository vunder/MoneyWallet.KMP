package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor

class PreferencesViewModel(
    private val preferenceAccessor: PreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val extendedPreferences
        get() = appPreferenceAccessor.extendedPreferencesFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            appPreferenceAccessor.extendedPreferences
        )

    val isRussian get() = preferenceAccessor.isRussian
}
