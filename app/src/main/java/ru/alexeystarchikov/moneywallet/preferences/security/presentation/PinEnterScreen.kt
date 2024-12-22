package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinInputMode

@Composable
fun PinEnterScreen(
    modifier: Modifier = Modifier,
    mode: PinEnterMode,
    isCorrect: suspend (String) -> Boolean,
    onEnter: (String) -> Unit,
    useBiometrics: Boolean
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    val keyboardController = LocalSoftwareKeyboardController.current
    val localContext = LocalContext.current as FragmentActivity
    val biometricManager = remember { BiometricManager.from(localContext) }
    val biometricsAccessible =
        remember(useBiometrics) { useBiometrics && biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS }

    val biometricPrompt = remember {
        BiometricPrompt(
            localContext,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onEnter("xxx")
                }

                override fun onAuthenticationError(
                    errorCode: Int, errString: CharSequence
                ) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_CANCELED || errorCode == BiometricPrompt.ERROR_USER_CANCELED || errorCode == BiometricPrompt.ERROR_LOCKOUT || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON)
                        keyboardController?.show()
                    else
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(errString.toString())
                        }
                }
            })
    }

    when (mode) {
        PinEnterMode.Create -> {
            var pinMode by remember { mutableStateOf(PinInputMode.New) }
            var newPinValue by remember { mutableStateOf("") }
            var newPinConfirmedValue by remember { mutableStateOf("") }

            PinInputComponent(
                modifier = modifier,
                mode = pinMode,
                onPinInput = {
                    keyboardController?.hide()
                    if (newPinValue.isEmpty()) {
                        newPinValue = it
                        pinMode = PinInputMode.Confirm
                    } else if (newPinConfirmedValue.isEmpty()) {
                        newPinConfirmedValue = it
                        if (newPinValue != newPinConfirmedValue) {
                            newPinValue = ""
                            newPinConfirmedValue = ""
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_pins_not_equal))
                            }
                            pinMode = PinInputMode.New
                        } else {
                            onEnter(newPinValue)
                        }
                    }
                },
                showBiometricButton = false,
                onBiometricClick = {}
            )
        }

        PinEnterMode.AskToDisable -> {
            val promptInfo = remember {
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(localContext.getString(R.string.prefs_security_biometrics_prompt_title))
                    .setSubtitle(localContext.getString(R.string.prefs_security_biometrics_prompt_subtitle))
                    .setNegativeButtonText(localContext.getString(R.string.prefs_security_enter_pin))
                    .build()
            }

            PinInputComponent(
                modifier = modifier,
                mode = PinInputMode.Enter,
                onPinInput = {
                    coroutineScope.launch {
                        if (isCorrect(it))
                            onEnter("xxx")
                        else {
                            keyboardController?.hide()
                            snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_incorrect_pin))
                        }
                    }
                },
                showBiometricButton = biometricsAccessible,
                onBiometricClick = {
                    if (biometricsAccessible)
                        biometricPrompt.authenticate(promptInfo)
                }
            )
            LaunchedEffect(useBiometrics) {
                if (biometricsAccessible)
                    biometricPrompt.authenticate(promptInfo)
            }
        }

        PinEnterMode.Update -> {
            var pinMode by remember { mutableStateOf(PinInputMode.Enter) }
            var pinAsked by remember { mutableStateOf(false) }
            var newPinValue by remember { mutableStateOf("") }
            var newPinConfirmedValue by remember { mutableStateOf("") }

            PinInputComponent(
                modifier = modifier,
                mode = pinMode,
                onPinInput = {
                    keyboardController?.hide()
                    if (!pinAsked) {
                        coroutineScope.launch {
                            if (isCorrect(it)) {
                                pinMode = PinInputMode.New
                                pinAsked = true
                            } else {
                                snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_incorrect_pin))
                            }
                        }
                    } else if (newPinValue.isEmpty()) {
                        newPinValue = it
                        pinMode = PinInputMode.Confirm
                    } else if (newPinConfirmedValue.isEmpty()) {
                        newPinConfirmedValue = it
                        if (newPinValue != newPinConfirmedValue) {
                            newPinValue = ""
                            newPinConfirmedValue = ""
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_pins_not_equal))
                            }
                            pinMode = PinInputMode.New
                        } else {
                            onEnter(newPinValue)
                        }
                    }
                },
                showBiometricButton = false,
                onBiometricClick = {}
            )
        }

        PinEnterMode.Ask -> {
            val promptInfo = remember {
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(localContext.getString(R.string.prefs_security_biometrics_prompt_title))
                    .setSubtitle(localContext.getString(R.string.prefs_security_biometrics_prompt_subtitle))
                    .setNegativeButtonText(localContext.getString(R.string.dialog_cancel))
                    .build()
            }

            PinInputComponent(
                modifier = modifier,
                mode = PinInputMode.Enter,
                onPinInput = {
                    coroutineScope.launch {
                        if (isCorrect(it)) {
                            onEnter(it)
                        } else {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_incorrect_pin))
                        }
                    }
                },
                showBiometricButton = biometricsAccessible,
                onBiometricClick = {
                    if (biometricsAccessible)
                        biometricPrompt.authenticate(promptInfo)
                }
            )
            LaunchedEffect(useBiometrics) {
                if (biometricsAccessible)
                    biometricPrompt.authenticate(promptInfo)
            }
        }
    }

    DisposableEffect(biometricPrompt) {
        onDispose {
            biometricPrompt.cancelAuthentication()
        }
    }
}
