package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import moneywallet.composeapp.generated.resources.NumberText
import moneywallet.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun NumberComponent(
    value: State<String>,
    onChange: (String) -> Unit,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        modifier = modifier,
        value = value.value,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.NumberText)) },
        trailingIcon = {
            IconButton(onClick = onGenerate) {
                Icon(Icons.Default.Sync, null)
            }
        },
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
        )
    )
}

@Preview
@Composable
private fun PreviewNumberComponent() {
    AppTheme {
        NumberComponent(remember { mutableStateOf("") }, {}, {})
    }
}
