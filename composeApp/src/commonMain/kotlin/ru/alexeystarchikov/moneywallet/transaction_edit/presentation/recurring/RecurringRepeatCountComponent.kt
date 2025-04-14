package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.recurring_repeat_count
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RecurringRepeatCountComponent(
    modifier: Modifier = Modifier,
    value: State<String>,
    onValueChange: (String) -> Unit
) {
    TextField(
        modifier = modifier,
        value = value.value,
        onValueChange = onValueChange,
        label = { Text(stringResource(Res.string.recurring_repeat_count)) },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number)
    )
}

//@PreviewLightDark
@Preview
@Composable
private fun PreviewRecurringRepeatCountComponentEmpty() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        RecurringRepeatCountComponent(
            value = remember { mutableStateOf("") },
            onValueChange = {}
        )
    }
}

//@PreviewLightDark
@Composable
private fun PreviewRecurringRepeatCountComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        RecurringRepeatCountComponent(
            value = remember { mutableStateOf("123") },
            onValueChange = {}
        )
    }
}