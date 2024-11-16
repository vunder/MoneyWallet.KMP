package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface SecurityPreferenceAccessor : SharedPreferenceLoader {
    suspend fun setPasswordProtection(value: Boolean)
    val passwordProtectionFlow: Flow<Boolean>
    suspend fun setPasswordPin(value: String)
    val passwordPinFlow: Flow<String>
    suspend fun setUseBiometric(value: Boolean)
    val useBiometricFlow: Flow<Boolean>
    suspend fun setProtectQuickInput(value: Boolean)
    val protectQuickInputFlow: Flow<Boolean>
    suspend fun setLockInBackground(value: Boolean)
    val lockInBackgroundFlow: Flow<Boolean>
}
