package ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.category_delete
import moneywallet.composeapp.generated.resources.category_delete_message
import moneywallet.composeapp.generated.resources.category_delete_title
import moneywallet.composeapp.generated.resources.dialog_no
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun CategoryDeleteDialog(
    name: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.category_delete_title)) },
        text = { Text(stringResource(Res.string.category_delete_message, name)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.category_delete))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewCategoryDeleteDialog() {
    AppTheme {
        CategoryDeleteDialog(
            name = "Category 123",
            onDismiss = {},
            onConfirm = {}
        )
    }
}