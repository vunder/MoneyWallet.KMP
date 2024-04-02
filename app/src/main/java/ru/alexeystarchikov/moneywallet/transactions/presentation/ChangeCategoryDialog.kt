package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.UUID

@Composable
fun ChangeCategoryDialog(
    name: String,
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.transactions_change_category_title)) },
        text = {
            Text(
                stringResource(
                    id = R.string.transactions_change_category_message,
                    name,
                    count
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(stringResource(id = R.string.transactions_change_category))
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
private fun PreviewChangeCategoryDialog() {
    AppTheme {
        ChangeCategoryDialog("Category1:Category2", 9, {}, {})
    }
}
