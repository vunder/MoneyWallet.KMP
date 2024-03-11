package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinInputMode
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun PinInputComponent(
    mode: PinInputMode,
    onPinInput: (String) -> Unit,
    useBiometrics: Boolean,
    onBiometricsClick: () -> Unit
) {
    var otpValue by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    SideEffect {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(40.dp))
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(
                id = when (mode) {
                    PinInputMode.New -> R.string.prefs_security_enter_new_pin
                    PinInputMode.Confirm -> R.string.prefs_security_confirm_pin
                    PinInputMode.Enter -> R.string.prefs_security_enter_pin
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

        if (useBiometrics) {
            Spacer(modifier = Modifier.height(30.dp))
            IconButton(
                onClick = onBiometricsClick,
                modifier = Modifier
                    .size(60.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(60.dp)
                )
            }
        }
    }
}


@Composable
private fun CharView(
    index: Int,
    text: String
) {
    val isFocused = text.length == index
    val char = when {
        index == text.length -> "|"
        index > text.length -> ""
        else -> "\u2B24"
    }
    Text(
        modifier = Modifier
            .width(50.dp)
            .background(
                color = if (isFocused) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                when {
                    isFocused -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                RoundedCornerShape(8.dp)
            )
            .padding(8.dp),
        text = char,
        style = MaterialTheme.typography.titleLarge,
        color = if (isFocused) {
            MaterialTheme.colorScheme.outlineVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.Center
    )
}

@Preview
@Composable
private fun PreviewPinInputComponentEnterPin() {
    AppTheme {
        PinInputComponent(
            mode = PinInputMode.Enter,
            useBiometrics = true,
            onPinInput = {},
            onBiometricsClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewPinInputComponentNewPin() {
    AppTheme {
        PinInputComponent(
            mode = PinInputMode.New,
            useBiometrics = false,
            onPinInput = {},
            onBiometricsClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewPinInputComponentConfirmPin() {
    AppTheme {
        PinInputComponent(
            mode = PinInputMode.Confirm,
            useBiometrics = false,
            onPinInput = {},
            onBiometricsClick = {}
        )
    }
}
