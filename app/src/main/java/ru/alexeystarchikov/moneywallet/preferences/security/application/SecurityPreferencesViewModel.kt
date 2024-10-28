package ru.alexeystarchikov.moneywallet.preferences.security.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class SecurityPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: SecurityPreferenceAccessor
) : ViewModel() {
    val passwordProtection
        get() = preferenceAccessor.passwordProtectionFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.passwordProtection
            )

    fun setPasswordProtection(value: Boolean) {
        preferenceAccessor.passwordProtection = value
    }

    val useBiometric
        get() = preferenceAccessor.useBiometricFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.useBiometric
            )
    val useBiometricValue get() = preferenceAccessor.useBiometric

    fun setUseBiometric(value: Boolean) {
        preferenceAccessor.useBiometric = value
    }

    val lockInBackground
        get() = preferenceAccessor.lockInBackgroundFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.lockInBackground
            )

    fun setLockInBackground(value: Boolean) {
        preferenceAccessor.lockInBackground = value
    }

    fun setPin(value: String) {
        preferenceAccessor.passwordPin = value
    }

    fun isCorrectPin(value: String) = preferenceAccessor.passwordPin == value
}
