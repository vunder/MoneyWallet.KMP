package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface SecurityPreferenceAccessor {
    var passwordProtection: Boolean
    val passwordProtectionFlow: Flow<Boolean>
    var passwordPin: String
    val passwordPinFlow: Flow<String>
    var useBiometric: Boolean
    val useBiometricFlow: Flow<Boolean>
    var protectQuickInput: Boolean
    val protectQuickInputFlow: Flow<Boolean>
    var lockInBackground: Boolean
    val lockInBackgroundFlow: Flow<Boolean>
}
