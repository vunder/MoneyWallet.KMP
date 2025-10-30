package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.transactions_change_receiver
import moneywallet.composeapp.generated.resources.transactions_change_receiver_message
import moneywallet.composeapp.generated.resources.transactions_change_receiver_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ChangeReceiverDialog(
    name: String,
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.transactions_change_receiver_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.transactions_change_receiver_message,
                    name,
                    count
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(stringResource(Res.string.transactions_change_receiver))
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
private fun PreviewChangeReceiverDialog() {
    AppTheme {
        ChangeReceiverDialog("Some receiver", 4, {}, {})
    }
}
