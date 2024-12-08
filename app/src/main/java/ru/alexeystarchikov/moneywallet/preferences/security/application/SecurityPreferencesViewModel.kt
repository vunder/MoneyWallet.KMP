package ru.alexeystarchikov.moneywallet.preferences.security.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor

class SecurityPreferencesViewModel(
    private val preferenceAccessor: SecurityPreferenceAccessor
) : ViewModel() {
    val passwordProtection
        get() = preferenceAccessor.passwordProtectionFlow
            .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setPasswordProtection(value: Boolean) = runBlocking {
        preferenceAccessor.setPasswordProtection(value)
    }

    val useBiometric
        get() = preferenceAccessor.useBiometricFlow
            .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setUseBiometric(value: Boolean) = runBlocking {
        preferenceAccessor.setUseBiometric(value)
    }

    val lockInBackground
        get() = preferenceAccessor.lockInBackgroundFlow
            .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setLockInBackground(value: Boolean) = runBlocking {
        preferenceAccessor.setLockInBackground(value)
    }

    fun setPin(value: String) = runBlocking {
        preferenceAccessor.setPasswordPin(value)
    }

    suspend fun isCorrectPin(value: String) = preferenceAccessor.passwordPinFlow.first() == value
}
