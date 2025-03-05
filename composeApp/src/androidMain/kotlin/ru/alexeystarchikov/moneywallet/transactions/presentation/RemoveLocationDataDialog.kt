package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RemoveLocationDataDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.transactions_remove_location_title)) },
        text = { Text(stringResource(id = R.string.transactions_remove_location_message, count)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(id = R.string.transaction_remove_location))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        }
    )
}

@PreviewLightDark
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
