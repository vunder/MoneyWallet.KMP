package ru.alexeystarchikov.moneywallet.biometrics

import kotlinx.coroutines.flow.Flow

interface BiometricSystemManager {
    fun getAvailability(): BiometricsAvailability
    suspend fun tryToAuthenticate()
    fun cancel()

    val authenticationResult: Flow<BiometricResult>
}