package ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TagDeleteDialog(
    name: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.tag_delete_title)) },
        text = { Text(stringResource(id = R.string.tag_delete_message, name)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(id = R.string.tag_delete_button_yes))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewTagDeleteDialog() {
    AppTheme {
        TagDeleteDialog(
            name = "Tag",
            onDismiss = {},
            onConfirm = {}
        )
    }
}