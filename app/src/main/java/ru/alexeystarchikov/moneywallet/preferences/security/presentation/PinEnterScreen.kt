package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinInputMode

@Composable
fun PinEnterScreen(
    mode: PinEnterMode,
    isCorrect: (String) -> Boolean,
    onEnter: (String) -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    val keyboardController = LocalSoftwareKeyboardController.current
    var pinMode by remember { mutableStateOf(PinInputMode.New) }
    val pinsNotEqualError = stringResource(id = R.string.prefs_security_pins_not_equal)
    val pinIncorrectError = stringResource(id = R.string.prefs_security_incorrect_pin)
    if (mode == PinEnterMode.Create) {
        var newPinValue by remember { mutableStateOf("") }
        var newPinConfirmedValue by remember { mutableStateOf("") }

        PinInputComponent(mode = pinMode) {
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
                        snackbarHostState.showSnackbar(pinsNotEqualError)
                    }
                    pinMode = PinInputMode.New
                } else {
                    onEnter(newPinValue)
                }
            }
        }
    } else if (mode == PinEnterMode.AskToDisable) {
        PinInputComponent(mode = PinInputMode.Enter) {
            if (isCorrect(it))
                onEnter("xxxx")
            else {
                keyboardController?.hide()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(pinIncorrectError)
                }
            }
        }
    }
}
