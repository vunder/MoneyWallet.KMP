package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinInputMode

@Composable
fun PinEnterScreen(
    mode: PinEnterMode,
    onEnter: (String) -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    if (mode == PinEnterMode.Create) {
        val keyboardController = LocalSoftwareKeyboardController.current
        var newPinValue by remember { mutableStateOf("") }
        var newPinConfirmedValue by remember { mutableStateOf("") }
        var pinMode by remember { mutableStateOf(PinInputMode.New) }

        PinInputComponent(mode = pinMode) {
            coroutineScope.launch {
                keyboardController?.hide()
                if (newPinValue.isEmpty()) {
                    newPinValue = it
                    snackbarHostState.showSnackbar("pin is: $it")
                    pinMode = PinInputMode.Confirm
                } else if (newPinConfirmedValue.isEmpty()) {
                    newPinConfirmedValue = it
                    snackbarHostState.showSnackbar("confirmed pin is: $it")
                    if (newPinValue != newPinConfirmedValue) {
                        newPinValue = ""
                        newPinConfirmedValue = ""
                        snackbarHostState.showSnackbar("pins are not equal")
                        pinMode = PinInputMode.New
                    } else {
                        snackbarHostState.showSnackbar("new pin confirmed")
                        onEnter(newPinValue)
                    }
                }
            }
        }
    }
}
