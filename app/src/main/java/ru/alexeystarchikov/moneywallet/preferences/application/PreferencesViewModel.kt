package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class PreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val extendedPreferences
        get() = appPreferenceAccessor.extendedPreferencesFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            appPreferenceAccessor.extendedPreferences
        )

    val proVersionStatus
        get() = preferenceAccessor.proVersionStatusFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.proVersionStatus
        )
    val isProVersion
        get() = preferenceAccessor.isProVersionFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.isProVersion
        )
    val isProVersionValue get() = preferenceAccessor.isProVersion

    val isRussian get() = preferenceAccessor.isRussian

    val isSyncEnabled get() = preferenceAccessor.syncEnabled
}
