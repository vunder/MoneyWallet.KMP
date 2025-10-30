package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.transaction_remove_location
import moneywallet.composeapp.generated.resources.transactions_remove_location_message
import moneywallet.composeapp.generated.resources.transactions_remove_location_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RemoveLocationDataDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.transactions_remove_location_title)) },
        text = { Text(stringResource(Res.string.transactions_remove_location_message, count)) },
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

@Preview
@Composable
private fun PreviewRemoveLocationDataDialog() {
    AppTheme {
        RemoveLocationDataDialog(
            count = 7,
            onConfirm = {},
            onDismiss = {}
        )
    }
}
