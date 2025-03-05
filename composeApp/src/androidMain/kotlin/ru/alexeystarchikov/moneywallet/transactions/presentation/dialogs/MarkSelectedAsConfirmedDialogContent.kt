package ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun MarkSelectedAsConfirmedDialogContent(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.transaction_confirm_title)) },
        text = {
            Text(
                stringResource(id = R.string.transaction_confirm_several_message, count)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(stringResource(id = R.string.transaction_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_no))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewMarkSelectedAsConfirmedDialogContent() {
    AppTheme {
        MarkSelectedAsConfirmedDialogContent(count = 17, onConfirm = {}, onDismiss = {})
    }
}
