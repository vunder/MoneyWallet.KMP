package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyDeleteEvent
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.UUID

@Composable
fun CurrenciesListContent(
    modifier: Modifier = Modifier,
//    currencies: PersistentList<CurrencyModel>,
    snackbarHostState: SnackbarHostState,
    onCurrencyEdit: (UUID) -> Unit
) {
    var bottomSheetCurrency by remember { mutableStateOf<CurrencyModel?>(null) }
    val viewModel = hiltViewModel<CurrencyListViewModel>()
    Log.d("compose", "CurrenciesListContent with CurrencyListViewModel[${viewModel.hashCode()}]")
    val currencies by viewModel.currencies.collectAsState()

    LazyColumn(modifier = modifier) {
        items(items = currencies, key = { it.id }) {
            CurrencyItem(it) { item ->
                bottomSheetCurrency = item
            }
        }
    }

    var primaryCurrencyCandidate by remember { mutableStateOf<CurrencyModel?>(null) }
    var currencyDeleteEvent by remember { mutableStateOf<CurrencyDeleteEvent>(CurrencyDeleteEvent.None) }

    if (bottomSheetCurrency != null) {
        val scope = rememberCoroutineScope()

        CurrencyBottomSheet(
            bottomSheetCurrency!!,
            onDismiss = { bottomSheetCurrency = null },
            onRefreshRate = {
                scope.launch {
                    viewModel.refreshCurrencyRate(it)
                }
            },
            onEdit = { onCurrencyEdit(it.id) },
            onDelete = {
                scope.launch {
                    val mainCurrency = viewModel.mainCurrency.first()
                    currencyDeleteEvent = if (it.isMain || it.id == mainCurrency.id) {
                        CurrencyDeleteEvent.CouldNotDeletePrimaryCurrency(it.name, it.isoCode)
                    } else {
                        val accounts = viewModel.getAccountsWithCurrency(it.id)

                        if (accounts.isNotEmpty()) {
                            CurrencyDeleteEvent.CouldNotDeleteCurrencyInUse(
                                it.name,
                                it.isoCode,
                                accounts.map { it.name })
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
        val scope = rememberCoroutineScope()
        val localContext = LocalContext.current

        AlertDialog(
            onDismissRequest = { primaryCurrencyCandidate = null },
            title = { Text(text = stringResource(id = R.string.title_activity_currencies)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.currency_set_as_current_message,
                        primaryCurrencyCandidate!!.name
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        viewModel.setAsPrimary(primaryCurrencyCandidate!!.id)
                        // Clearing "Review" data
                        PreferencesHelper.resetDashboard(localContext)

                        primaryCurrencyCandidate = null
                    }
                }) {
                    Text(text = stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { primaryCurrencyCandidate = null }) {
                    Text(text = stringResource(id = R.string.dialog_cancel))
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
            val localContext = LocalContext.current
            CurrencyDeleteConfirmationDialog(
                currencyName = currencyEvent.currency.name,
                isoCode = currencyEvent.currency.isoCode,
                onDismiss = { currencyDeleteEvent = CurrencyDeleteEvent.None },
                onConfirm = {
                    viewModel.deleteCurrency(currencyEvent.currency.id)
                    // Clearing "Review" data
                    PreferencesHelper.resetDashboard(localContext)

                    currencyDeleteEvent = CurrencyDeleteEvent.None
                }
            )
        }

        else -> {}
    }

    val rateUpdateEvent by viewModel.rateUpdateEvent.collectAsState()

    when (rateUpdateEvent) {
        is RateUpdateEvent.GettingValue -> {
            val text = stringResource(id = R.string.currency_refreshing_rate)
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    text,
                    duration = SnackbarDuration.Indefinite
                )
            }
        }

        is RateUpdateEvent.Error -> LaunchedEffect(true) {
            snackbarHostState.showSnackbar("Error while getting currency rate\n${(rateUpdateEvent as RateUpdateEvent.Error).message}")
        }

        is RateUpdateEvent.NotFound -> LaunchedEffect(true) {
            snackbarHostState.showSnackbar("Rate for ${(rateUpdateEvent as RateUpdateEvent.NotFound).isoCode} not found")
        }

        is RateUpdateEvent.Updated -> PreferencesHelper.resetDashboard(LocalContext.current)

        else -> snackbarHostState.currentSnackbarData?.dismiss()
    }

    val currenciesUpdateEvent by viewModel.currenciesUpdateEventFlow.collectAsState()

    when (currenciesUpdateEvent) {
        is RateUpdateEvent.GettingValue -> {
            val text = stringResource(id = R.string.currency_refreshing_rates)
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    text,
                    duration = SnackbarDuration.Indefinite
                )
            }
        }

        is RateUpdateEvent.Error -> LaunchedEffect(true) {
            snackbarHostState.showSnackbar("Error while updating currencies rates\n${(rateUpdateEvent as RateUpdateEvent.Error).message}")
        }

        is RateUpdateEvent.Updated -> {
            if ((currenciesUpdateEvent as RateUpdateEvent.Updated).updatedCount > 0)
                PreferencesHelper.resetDashboard(LocalContext.current)
            if (snackbarHostState.currentSnackbarData?.visuals?.duration == SnackbarDuration.Indefinite)
                snackbarHostState.currentSnackbarData?.dismiss()
        }

        else -> {}
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrencyItem(item: CurrencyModel, onLongClick: (CurrencyModel) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { onLongClick(item) }
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row {
                Text(
                    text = item.isoCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                )
                Text(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                    maxLines = 1
                )
            }

            if (item.isMain)
                Text(
                    text = stringResource(id = R.string.currency_maincurrency),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp
                )
        }

        if (!item.isMain)
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = item.rateText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 18.sp,
                    maxLines = 1
                )
                Text(
                    text = item.dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
            }
    }
}
