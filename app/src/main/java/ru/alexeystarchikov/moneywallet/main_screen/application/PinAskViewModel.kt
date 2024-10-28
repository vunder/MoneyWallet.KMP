package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class PinAskViewModel @Inject constructor(
    private val preferences: SecurityPreferenceAccessor
):ViewModel() {
    val useBiometrics = preferences.useBiometricFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferences.useBiometric)

    fun lockInBackground() = preferences.passwordProtection && preferences.lockInBackground

    fun isCorrectPin(value: String) = preferences.passwordPin == value
}