package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor

class PinAskViewModel(
    private val preferences: SecurityPreferenceAccessor
) : ViewModel() {
    val useBiometrics = preferences.useBiometricFlow

    fun lockInBackground() = combine(
        preferences.passwordProtectionFlow,
        preferences.lockInBackgroundFlow
    ) { p1, p2 -> p1 && p2 }

    suspend fun isCorrectPin(value: String): Boolean = preferences.passwordPinFlow.first() == value
}