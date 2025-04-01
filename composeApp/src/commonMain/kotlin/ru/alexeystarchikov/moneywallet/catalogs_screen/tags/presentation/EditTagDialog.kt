package ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_save
import moneywallet.composeapp.generated.resources.tag_edit
import moneywallet.composeapp.generated.resources.tag_name
import moneywallet.composeapp.generated.resources.tag_new
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTagDialog(
    n: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(n) }

    BasicAlertDialog(
        properties = DialogProperties(dismissOnClickOutside = true),
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(if (n.isBlank()) Res.string.tag_new else Res.string.tag_edit),
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.size(8.dp))

            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.tag_name)) },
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
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(
                    onClick = { onConfirm(name) },
                    enabled = name.isNotBlank()
                ) {
                    Text(stringResource(Res.string.dialog_save))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewEditTagDialog() {
    AppTheme {
        EditTagDialog(
            n = "",
            onDismiss = {},
            onConfirm = {}
        )
    }
}