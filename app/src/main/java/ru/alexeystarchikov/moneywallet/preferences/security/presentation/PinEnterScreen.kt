package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.biometric.BiometricManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinInputMode

@Composable
fun PinEnterScreen(
    mode: PinEnterMode,
    isCorrect: (String) -> Boolean,
    onEnter: (String) -> Unit,
    useBiometrics: Boolean = false
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    val keyboardController = LocalSoftwareKeyboardController.current
    val localContext = LocalContext.current as FragmentActivity
    val biometricManager = remember { BiometricManager.from(localContext) }
    val status =
        remember { biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) }

    when (mode) {
        PinEnterMode.Create -> {
            var pinMode by remember { mutableStateOf(PinInputMode.New) }
            var newPinValue by remember { mutableStateOf("") }
            var newPinConfirmedValue by remember { mutableStateOf("") }

            PinInputComponent(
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
                useBiometrics = false,
                onBiometricsClick = {}
            )
        }

        PinEnterMode.AskToDisable -> {
            PinInputComponent(
                mode = PinInputMode.Enter,
                onPinInput = {
                    if (isCorrect(it))
                        onEnter("xxxx")
                    else {
                        keyboardController?.hide()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_incorrect_pin))
                        }
                    }
                },
                useBiometrics = false,
                onBiometricsClick = {}
            )
        }

        PinEnterMode.Update -> {
            var pinMode by remember { mutableStateOf(PinInputMode.Enter) }
            var pinAsked by remember { mutableStateOf(false) }
            var newPinValue by remember { mutableStateOf("") }
            var newPinConfirmedValue by remember { mutableStateOf("") }

            PinInputComponent(
                mode = pinMode,
                onPinInput = {
                    keyboardController?.hide()
                    if (!pinAsked) {
                        if (isCorrect(it)) {
                            pinMode = PinInputMode.New
                            pinAsked = true
                        } else {
                            coroutineScope.launch {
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
                useBiometrics = false,
                onBiometricsClick = {}
            )
        }

        PinEnterMode.Ask -> {
            PinInputComponent(
                mode = PinInputMode.Enter,
                onPinInput = {
                    if (isCorrect(it))
                        onEnter(it)
                    else
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(localContext.getString(R.string.prefs_security_incorrect_pin))
                        }
                },
                useBiometrics = false,
                onBiometricsClick = {}
            )
        }
    }
}
