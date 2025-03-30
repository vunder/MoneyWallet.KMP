package ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.transaction_delete_several_message
import moneywallet.composeapp.generated.resources.transaction_delete_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DeleteSelectedDialogContent(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.transaction_delete_title)) },
        text = {
            Text(
                stringResource(Res.string.transaction_delete_several_message, count)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(stringResource(Res.string.budget_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_no))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewDeleteSelectedDialogContent() {
    AppTheme {
        DeleteSelectedDialogContent(count = 17, onConfirm = {}, onDismiss = {})
    }
}
