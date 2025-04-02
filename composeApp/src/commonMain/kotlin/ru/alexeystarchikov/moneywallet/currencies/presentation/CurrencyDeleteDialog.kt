package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.currency_delete
import moneywallet.composeapp.generated.resources.currency_delete_cannot_delete_because_accounts
import moneywallet.composeapp.generated.resources.currency_delete_cannot_delete_main
import moneywallet.composeapp.generated.resources.currency_delete_title
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource

@Composable
fun CurrencyDeleteConfirmationDialog(
    currencyName: String,
    isoCode: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = {
            Text(
                text = stringResource(
                    Res.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        text = {
            Text(
                text = stringResource(
                    Res.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        dismissButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(text = stringResource(Res.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(text = stringResource(Res.string.currency_delete))
            }
        }
    )
}

@Composable
fun CouldNotDeleteCurrencyInUseDialog(
    currencyName: String,
    isoCode: String,
    accounts: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = {
            Text(
                text = stringResource(
                    Res.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        text = {
            Text(
                text = stringResource(
                    Res.string.currency_delete_cannot_delete_because_accounts,
                    accounts
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Composable
fun CouldNotDeletePrimaryCurrencyDialog(
    currencyName: String,
    isoCode: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = {
            Text(
                text = stringResource(
                    Res.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        text = { Text(text = stringResource(Res.string.currency_delete_cannot_delete_main)) },
        confirmButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        }
    )
}
