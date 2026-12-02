package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_settings_24
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsText(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    state: State<String>,
    onSave: (String) -> Unit,
    onCheck: (String) -> Boolean = { true },
    enabled: Boolean = true
) {
    // if the dialog is visible
    var isDialogShown by remember { mutableStateOf(false) }

    // conditional visibility in dependence to state
    if (isDialogShown) {
        BasicAlertDialog(onDismissRequest = {
            // dismiss the dialog on touch outside
            isDialogShown = false
        }) {
            TextEditDialog(name, state, onSave, onCheck) {
                // to dismiss dialog from within
                isDialogShown = false
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { isDialogShown = true }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        icon?.let {
            it()
            Spacer(modifier = Modifier.width(32.dp))
        }
        Column(modifier = Modifier.weight(1.0f)) {
            NameItem(text = name, enabled = enabled)
            // Current value
            ValueItem(text = state.value, enabled = enabled)
        }
//            Spacer(modifier = Modifier.weight(1.0f))
//            Switch(
//                checked = state.value,
//                onCheckedChange = { onClick() }
//            )
    }
}

@Composable
private fun TextEditDialog(
    name: String,
    storedValue: State<String>,
    onSave: (String) -> Unit,
    onCheck: (String) -> Boolean,
    onDismiss: () -> Unit // internal method to dismiss dialog from within
) {

    // storage for new input
    var currentInput by remember {
        mutableStateOf(TextFieldValue(storedValue.value))
    }

    // if the input is valid - run the method for current value
    var isValid by remember {
        mutableStateOf(onCheck(storedValue.value))
    }

    Surface {
        Column(
            modifier = Modifier
                .wrapContentHeight()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(name)
            Spacer(modifier = Modifier.height(8.dp))
            TextField(
                value = currentInput,
                onValueChange = {
                    // check on change, if the value is valid
                    isValid = onCheck(it.text)
                    currentInput = it
                },
                modifier = Modifier.fillMaxWidth()
            )
            Row {
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        // save and dismiss the dialog
                        onSave(currentInput.text)
                        onDismiss()
                    },
                    // disable / enable the button
                    enabled = isValid
                ) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsText() {
    AppTheme {
        SettingsText(
            name = "Device name",
            state = remember { mutableStateOf("My phone") },
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsTextWithIcon() {
    AppTheme {
        SettingsText(
            icon = { Icon(painterResource(Res.drawable.baseline_settings_24), null) },
            name = "Device name",
            state = remember { mutableStateOf("My phone") },
            onSave = {}
        )
    }
}


@Preview
@Composable
private fun PreviewTextEditDialog() {
    AppTheme {
        TextEditDialog(
            name = "Device name",
            storedValue = remember { mutableStateOf("OnePlus") },
            onSave = {},
            onCheck = { true },
            onDismiss = {}
        )
    }
}
