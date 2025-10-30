package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.transaction_remove_location
import moneywallet.composeapp.generated.resources.transaction_remove_location_message
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun LocationRemoveDialog(
    visibleState: State<Boolean>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (visibleState.value) {
        AlertDialog(
            title = { Text(stringResource(Res.string.transaction_remove_location)) },
            text = { Text(stringResource(Res.string.transaction_remove_location_message)) },
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text(stringResource(Res.string.transaction_remove_location))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
            }
        )
    }
}

@Preview
@Composable
private fun PreviewLocationRemoveDialog() {
    AppTheme {
        LocationRemoveDialog(
            visibleState = remember { mutableStateOf(true) },
            onConfirm = {},
            onDismiss = {}
        )
    }
}