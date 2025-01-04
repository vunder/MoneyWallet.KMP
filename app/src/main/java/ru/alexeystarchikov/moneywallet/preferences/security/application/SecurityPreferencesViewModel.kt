package ru.alexeystarchikov.moneywallet.preferences.security.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor

class SecurityPreferencesViewModel(
    private val preferenceAccessor: SecurityPreferenceAccessor
) : ViewModel() {
    val passwordProtection
        get() = preferenceAccessor.passwordProtectionFlow
            .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setPasswordProtection(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setPasswordProtection(value)
    }

    val useBiometric
        get() = preferenceAccessor.useBiometricFlow
            .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setUseBiometric(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setUseBiometric(value)
    }

    val lockInBackground
        get() = preferenceAccessor.lockInBackgroundFlow
            .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setLockInBackground(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setLockInBackground(value)
    }

    fun setPin(value: String) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setPasswordPin(value)
    }

    suspend fun isCorrectPin(value: String) = preferenceAccessor.passwordPinFlow.first() == value
}
