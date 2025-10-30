package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_match_balance
import moneywallet.composeapp.generated.resources.account_details_match_balance_description
import moneywallet.composeapp.generated.resources.dialog_no
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AccountBalanceMatchDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        title = { Text(stringResource(Res.string.account_details_match_balance)) },
        text = {
            Text(
                text = stringResource(Res.string.account_details_match_balance_description),
                textAlign = TextAlign.Justify
            )
        },
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(Res.string.account_details_match_balance))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_no))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewAccountBalanceMatchDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountBalanceMatchDialog(
            onDismiss = {},
            onConfirm = {}
        )
    }
}
