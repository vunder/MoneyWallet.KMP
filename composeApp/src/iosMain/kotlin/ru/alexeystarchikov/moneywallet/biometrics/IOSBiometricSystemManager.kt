package ru.alexeystarchikov.moneywallet.biometrics

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import ru.alexeystarchikov.moneywallet.Log
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalForeignApi::class)
class IOSBiometricSystemManager : BiometricSystemManager {
    private val context = LAContext()
    private val resultsChannel = Channel<BiometricResult>()

    override fun getAvailability(): BiometricsAvailability {
        return if (context.canEvaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                null
            )
        ) {
            BiometricsAvailability.Available
        } else {
            BiometricsAvailability.NotEnrolled
        }
    }

    override suspend fun tryToAuthenticate() = suspendCoroutine { continuation ->
        if (context.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, null)) {
            context.evaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                "Authenticate using Face ID or Touch ID"
            ) { success, err ->
                CoroutineScope(Dispatchers.Default).launch {
                    if (success)
                        resultsChannel.send(BiometricResult.Success)
                    else
                        resultsChannel.send(BiometricResult.Error(err?.localizedDescription ?: ""))
                }
                continuation.resume(Unit)
            }
        } else {
            CoroutineScope(Dispatchers.Default).launch {
                resultsChannel.send(BiometricResult.Cancelled)
            }
            // Biometric authentication not available
            continuation.resume(Unit)
        }
    }

    override fun cancel() {
//        TODO("Not yet implemented")
    }

    override val authenticationResult: Flow<BiometricResult> =
        resultsChannel.receiveAsFlow()
}