package ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.transactions_clear_tags
import moneywallet.composeapp.generated.resources.transactions_clear_tags_message
import moneywallet.composeapp.generated.resources.transactions_clear_tags_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ClearTagsDialogContent(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.transactions_clear_tags_title)) },
        text = {
            Text(
                stringResource(Res.string.transactions_clear_tags_message, count)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(stringResource(Res.string.transactions_clear_tags))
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
private fun PreviewClearTagsDialogContent() {
    AppTheme {
        ClearTagsDialogContent(4, {},{})
    }
}
