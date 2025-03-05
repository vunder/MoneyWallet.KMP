package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AccountBalanceMatchDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        title = { Text(stringResource(id = R.string.account_details_match_balance)) },
        text = {
            Text(
                text = stringResource(id = R.string.account_details_match_balance_description),
                textAlign = TextAlign.Justify
            )
        },
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(id = R.string.account_details_match_balance))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_no))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewAccountBalanceMatchDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountBalanceMatchDialog(
            onDismiss = {},
            onConfirm = {}
        )
    }
}
