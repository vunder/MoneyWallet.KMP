package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_fingerprint_24
import moneywallet.composeapp.generated.resources.prefs_security_confirm_pin
import moneywallet.composeapp.generated.resources.prefs_security_enter_new_pin
import moneywallet.composeapp.generated.resources.prefs_security_enter_pin
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinInputMode
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun PinInputComponent(
    modifier: Modifier = Modifier,
    mode: PinInputMode,
    onPinInput: (String) -> Unit,
    showBiometricButton: Boolean,
    onBiometricClick: () -> Unit
) {
    var otpValue by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    SideEffect {
        focusRequester.requestFocus()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(40.dp))
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(
                when (mode) {
                    PinInputMode.New -> Res.string.prefs_security_enter_new_pin
                    PinInputMode.Confirm -> Res.string.prefs_security_confirm_pin
                    PinInputMode.Enter -> Res.string.prefs_security_enter_pin
                }
            ),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(10.dp))
        BasicTextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            value = otpValue,
            onValueChange = {
                otpValue = it.filter { c -> c.isDigit() }
                if (otpValue.length >= 4) {
                    onPinInput(otpValue.take(4))
                    focusRequester.freeFocus()
                    otpValue = ""
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.None
            ),
            decorationBox = {
                Row(horizontalArrangement = Arrangement.Center) {
                    repeat(4) { index ->
                        PinCharComponent(
                            index = index,
                            text = otpValue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }
        )

        if (showBiometricButton) {
            Spacer(modifier = Modifier.height(30.dp))
            IconButton(
                onClick = onBiometricClick,
                modifier = Modifier
                    .size(60.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.baseline_fingerprint_24),
                    contentDescription = null,
                    modifier = Modifier.size(60.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewPinInputComponentEnterPin() {
    AppTheme {
        PinInputComponent(
            mode = PinInputMode.Enter,
            showBiometricButton = true,
            onPinInput = {},
            onBiometricClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewPinInputComponentNewPin() {
    AppTheme {
        PinInputComponent(
            mode = PinInputMode.New,
            showBiometricButton = false,
            onPinInput = {},
            onBiometricClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewPinInputComponentConfirmPin() {
    AppTheme {
        PinInputComponent(
            mode = PinInputMode.Confirm,
            showBiometricButton = false,
            onPinInput = {},
            onBiometricClick = {}
        )
    }
}
