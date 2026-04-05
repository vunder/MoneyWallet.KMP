package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import moneywallet.currencies.generated.resources.Res
import moneywallet.currencies.generated.resources.currency_set_as_current_message
import moneywallet.currencies.generated.resources.dialog_cancel
import moneywallet.currencies.generated.resources.dialog_ok
import moneywallet.currencies.generated.resources.title_activity_currencies
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyDeleteEvent
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel
import kotlin.uuid.Uuid

@Composable
fun CurrenciesListContent(
    modifier: Modifier = Modifier,
    currencies: State<ImmutableList<CurrencyModel>>,
    getUsage: suspend (Uuid) -> List<String>,
    onCurrencyEdit: (Uuid) -> Unit,
    onRefreshCurrencyRate: (CurrencyModel) -> Unit,
    onSetAsPrimary: (Uuid) -> Unit,
    onDeleteCurrency: (Uuid) -> Unit
) {
    var bottomSheetCurrency by remember { mutableStateOf<CurrencyModel?>(null) }

    var primaryCurrencyCandidate by remember { mutableStateOf<CurrencyModel?>(null) }
    var currencyDeleteEvent by remember { mutableStateOf<CurrencyDeleteEvent>(CurrencyDeleteEvent.None) }

    if (bottomSheetCurrency != null) {
        val scope = rememberCoroutineScope()

        CurrencyBottomSheet(
            bottomSheetCurrency!!,
            onDismiss = { bottomSheetCurrency = null },
            onRefreshRate = onRefreshCurrencyRate,
            onEdit = { onCurrencyEdit(it.id) },
            onDelete = {
                scope.launch {
                    currencyDeleteEvent = if (it.isMain) {
                        CurrencyDeleteEvent.CouldNotDeletePrimaryCurrency(it.name, it.isoCode)
                    } else {
                        val accounts = getUsage(it.id)

                        if (accounts.isNotEmpty()) {
                            CurrencyDeleteEvent.CouldNotDeleteCurrencyInUse(
                                it.name,
                                it.isoCode,
                                accounts
                            )
                        } else {
                            CurrencyDeleteEvent.CurrencyDeleteConfirmation(it)
                        }
                    }
                }
            },
            onSetAsPrimary = { primaryCurrencyCandidate = it }
        )
    }

    if (primaryCurrencyCandidate != null) {
        AlertDialog(
            onDismissRequest = { primaryCurrencyCandidate = null },
            title = { Text(text = stringResource(Res.string.title_activity_currencies)) },
            text = {
                Text(
                    text = stringResource(
                        Res.string.currency_set_as_current_message,
                        primaryCurrencyCandidate?.name ?: ""
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = primaryCurrencyCandidate?.id
                    primaryCurrencyCandidate = null
                    id?.let { onSetAsPrimary(it) }
                }) {
                    Text(text = stringResource(Res.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { primaryCurrencyCandidate = null }) {
                    Text(text = stringResource(Res.string.dialog_cancel))
                }
            }
        )
    }

    when (currencyDeleteEvent) {
        is CurrencyDeleteEvent.CouldNotDeleteCurrencyInUse -> {
            val currencyEvent =
                currencyDeleteEvent as CurrencyDeleteEvent.CouldNotDeleteCurrencyInUse
            CouldNotDeleteCurrencyInUseDialog(
                currencyEvent.name,
                currencyEvent.isoCode,
                currencyEvent.accounts.joinToString(", ")
            ) { currencyDeleteEvent = CurrencyDeleteEvent.None }
        }

        is CurrencyDeleteEvent.CouldNotDeletePrimaryCurrency -> {
            val currencyEvent =
                currencyDeleteEvent as CurrencyDeleteEvent.CouldNotDeletePrimaryCurrency
            CouldNotDeletePrimaryCurrencyDialog(
                currencyEvent.name,
                currencyEvent.isoCode
            ) { currencyDeleteEvent = CurrencyDeleteEvent.None }
        }

        is CurrencyDeleteEvent.CurrencyDeleteConfirmation -> {
            val currencyEvent =
                currencyDeleteEvent as CurrencyDeleteEvent.CurrencyDeleteConfirmation
            CurrencyDeleteConfirmationDialog(
                currencyName = currencyEvent.currency.name,
                isoCode = currencyEvent.currency.isoCode,
                onDismiss = { currencyDeleteEvent = CurrencyDeleteEvent.None },
                onConfirm = {
                    onDeleteCurrency(currencyEvent.currency.id)
                    currencyDeleteEvent = CurrencyDeleteEvent.None
                }
            )
        }

        else -> {}
    }

    LazyColumn(modifier = modifier) {
        items(items = currencies.value, key = { it.id }) {
            CurrencyListItem(
                modifier = Modifier.fillMaxWidth().animateItem(),
                item = it
            ) { item ->
                bottomSheetCurrency = item
            }
        }
    }
}
