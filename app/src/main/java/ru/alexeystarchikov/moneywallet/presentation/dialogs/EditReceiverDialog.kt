package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditReceiverDialog(
    n: String,
    d: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(n) }
    var description by remember { mutableStateOf(d) }

    BasicAlertDialog(
        properties = DialogProperties(dismissOnClickOutside = true),
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)) {
            Text(
                text = stringResource(id = if (n.isBlank()) R.string.receiver_new_receiver else R.string.receiver_edit_receiver),
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface)
            )

            Spacer(Modifier.size(8.dp))

            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(id = R.string.receiver_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
            TextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(id = R.string.receiver_description)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(Modifier.size(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(id = R.string.dialog_cancel))
                }
                TextButton(
                    onClick = { onConfirm(name, description) },
                    enabled = name.isNotBlank()
                ) {
                    Text(stringResource(id = R.string.dialog_save))
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewEditReceiverDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        EditReceiverDialog("123", "", { _, _ -> }, {})
    }
}