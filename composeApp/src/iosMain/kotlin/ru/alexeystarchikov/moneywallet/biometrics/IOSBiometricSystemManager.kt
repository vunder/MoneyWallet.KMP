package ru.alexeystarchikov.moneywallet.biometrics

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class IOSBiometricSystemManager : BiometricSystemManager {
    override fun getAvailability(): BiometricsAvailability {
        return BiometricsAvailability.UnknownStatus("Not yet implemented")
    }

    override suspend fun tryToAuthenticate() {
//        TODO("Not yet implemented")
    }

    override fun cancel() {
//        TODO("Not yet implemented")
    }

    override val authenticationResult: Flow<BiometricResult>
        get() = flowOf(BiometricResult.Error("Not yet implemented"))
}