package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Currency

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
                    id = R.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        text = {
            Text(
                text = stringResource(
                    id = R.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        dismissButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(text = stringResource(id = R.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(text = stringResource(id = R.string.currency_delete))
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
                    id = R.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        text = {
            Text(
                text = stringResource(
                    id = R.string.currency_delete_cannot_delete_because_accounts,
                    accounts
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(text = stringResource(id = R.string.dialog_ok))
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
                    id = R.string.currency_delete_title,
                    currencyName,
                    isoCode
                )
            )
        },
        text = { Text(text = stringResource(id = R.string.currency_delete_cannot_delete_main)) },
        confirmButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(text = stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
