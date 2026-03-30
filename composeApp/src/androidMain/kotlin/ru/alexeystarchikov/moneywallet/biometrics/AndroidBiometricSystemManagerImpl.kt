package ru.alexeystarchikov.moneywallet.biometrics

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_security_biometrics_prompt_subtitle
import moneywallet.composeapp.generated.resources.prefs_security_biometrics_prompt_title
import moneywallet.composeapp.generated.resources.prefs_security_enter_pin
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.CrashLogger

class AndroidBiometricSystemManager(
    private val context: Context,
    private val crashLogger: CrashLogger
) : BiometricSystemManager, AutoCloseable {
    private val biometricManager = BiometricManager.from(context)
    private val resultsChannel = Channel<BiometricResult>()
    private var prompt: BiometricPrompt? = null

    override fun getAvailability(): BiometricsAvailability =
        when (val status =
            biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricsAvailability.Available
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricsAvailability.NoHardware
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricsAvailability.HardwareNotAvailable
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricsAvailability.NotEnrolled
            else -> BiometricsAvailability.UnknownStatus("Error status - $status")
        }

    override suspend fun tryToAuthenticate() {
        if (((context as? AndroidApp)?.activity as? FragmentActivity) == null) {
            crashLogger.d(
                "AndroidBiometricSystemManager.tryToAuthenticate",
                "Necessary activity is null",
                mapOf(
                    "context" to context.javaClass.name,
                    "context.activity" to ((context as? AndroidApp)?.activity?.javaClass?.name
                        ?: ""),
                    "FragmentActivity" to (((context as? AndroidApp)?.activity as? FragmentActivity)?.javaClass?.name
                        ?: ""),
                )
            )
            return
        }

        prompt = BiometricPrompt(
            context.activity as FragmentActivity,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    prompt = null
                    super.onAuthenticationSucceeded(result)

                    CoroutineScope(Dispatchers.Default).launch {
                        resultsChannel.send(BiometricResult.Success)
                    }
                }

                override fun onAuthenticationError(
                    errorCode: Int, errString: CharSequence
                ) {
                    prompt = null
                    super.onAuthenticationError(errorCode, errString)

                    val result = when (errorCode) {
                        BiometricPrompt.ERROR_CANCELED -> BiometricResult.Cancelled
                        BiometricPrompt.ERROR_USER_CANCELED -> BiometricResult.UserCancelled
                        BiometricPrompt.ERROR_LOCKOUT -> BiometricResult.TooManyAttempts
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> BiometricResult.NegativeButton
                        BiometricPrompt.ERROR_TIMEOUT -> BiometricResult.Timeout
                        else -> BiometricResult.Error(errString.toString())
                    }
                    CoroutineScope(Dispatchers.Default).launch {
                        resultsChannel.send(result)
                    }
                }
            })

        prompt?.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(Res.string.prefs_security_biometrics_prompt_title))
                .setSubtitle(getString(Res.string.prefs_security_biometrics_prompt_subtitle))
                .setNegativeButtonText(getString(Res.string.prefs_security_enter_pin))
                .build()
        )
    }

    override fun cancel() {
        prompt?.cancelAuthentication()
        prompt = null
    }

    override fun close() = cancel()

    override val authenticationResult: Flow<BiometricResult> =
        resultsChannel.receiveAsFlow()
}
