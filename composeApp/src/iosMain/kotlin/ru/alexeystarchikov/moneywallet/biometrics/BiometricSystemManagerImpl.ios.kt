package ru.alexeystarchikov.moneywallet.biometrics

import kotlinx.coroutines.flow.Flow

actual class BiometricSystemManagerImpl : BiometricSystemManager {
    override fun getAvailability(): BiometricsAvailability {
        TODO("Not yet implemented")
    }

    override suspend fun tryToAuthenticate() {
        TODO("Not yet implemented")
    }

    override fun cancel() {
        TODO("Not yet implemented")
    }

    override val authenticationResult: Flow<BiometricResult>
        get() = TODO("Not yet implemented")
}