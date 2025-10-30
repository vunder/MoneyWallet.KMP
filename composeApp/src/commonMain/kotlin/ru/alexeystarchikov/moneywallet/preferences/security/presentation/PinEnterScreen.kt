package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_security_incorrect_pin
import moneywallet.composeapp.generated.resources.prefs_security_pins_not_equal
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.biometrics.BiometricResult
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.BiometricsAvailability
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
    val biometricManager = koinInject<BiometricSystemManager>()
    val biometricsAccessible =
        remember(useBiometrics) { useBiometrics && biometricManager.getAvailability() == BiometricsAvailability.Available }

    LaunchedEffect(Unit) {
        biometricManager.authenticationResult.collect {
            when (it) {
                BiometricResult.Success -> onEnter("xxx")
                is BiometricResult.Error -> coroutineScope.launch {
                    snackbarHostState.showSnackbar(it.error)
                }

                else -> keyboardController?.show()
            }
        }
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
                                snackbarHostState.showSnackbar(getString(Res.string.prefs_security_pins_not_equal))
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
            PinInputComponent(
                modifier = modifier,
                mode = PinInputMode.Enter,
                onPinInput = {
                    coroutineScope.launch {
                        if (isCorrect(it))
                            onEnter("xxx")
                        else {
                            keyboardController?.hide()
                            snackbarHostState.showSnackbar(getString(Res.string.prefs_security_incorrect_pin))
                        }
                    }
                },
                showBiometricButton = biometricsAccessible,
                onBiometricClick = {
                    if (biometricsAccessible)
                        coroutineScope.launch {
                            biometricManager.tryToAuthenticate()
                        }
                }
            )
            LaunchedEffect(useBiometrics) {
                if (biometricsAccessible)
                    biometricManager.tryToAuthenticate()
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
                                snackbarHostState.showSnackbar(getString(Res.string.prefs_security_incorrect_pin))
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
                                snackbarHostState.showSnackbar(getString(Res.string.prefs_security_pins_not_equal))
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
            PinInputComponent(
                modifier = modifier,
                mode = PinInputMode.Enter,
                onPinInput = {
                    coroutineScope.launch {
                        if (isCorrect(it)) {
                            onEnter(it)
                        } else {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(getString(Res.string.prefs_security_incorrect_pin))
                        }
                    }
                },
                showBiometricButton = biometricsAccessible,
                onBiometricClick = {
                    if (biometricsAccessible)
                        coroutineScope.launch {
                            biometricManager.tryToAuthenticate()
                        }
                }
            )
            LaunchedEffect(useBiometrics) {
                if (biometricsAccessible)
                    biometricManager.tryToAuthenticate()
            }
        }
    }

    DisposableEffect(biometricManager) {
        onDispose {
            biometricManager.cancel()
        }
    }
}
