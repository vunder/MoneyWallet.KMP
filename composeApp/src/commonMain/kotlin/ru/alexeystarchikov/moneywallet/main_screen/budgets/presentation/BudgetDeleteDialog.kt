package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete_button_yes
import moneywallet.composeapp.generated.resources.budget_delete_message
import moneywallet.composeapp.generated.resources.budget_delete_title
import moneywallet.composeapp.generated.resources.dialog_cancel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BudgetDeleteDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.budget_delete_title)) },
        text = { Text(stringResource(Res.string.budget_delete_message, name)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.budget_delete_button_yes))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewBudgetDeleteDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetDeleteDialog(name = "Some test budget", onConfirm = {}, onDismiss = {})
    }
}
