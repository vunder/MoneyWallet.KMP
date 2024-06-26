package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DeleteAccountDialog(
    accountName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        title = { Text(stringResource(id = R.string.account_delete_title)) },
        text = { Text(stringResource(id = R.string.account_delete_message, accountName)) },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(id = R.string.account_delete_button_yes))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewDeleteAccountDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DeleteAccountDialog(
            accountName = "Bank account",
            onDismiss = {},
            onConfirm = {}
        )
    }
}
