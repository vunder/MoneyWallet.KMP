package ru.alexeystarchikov.moneywallet.currencies.presentation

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
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.CurrencyActivity
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

@Composable
fun CurrencyListScreen(
    modifier: Modifier = Modifier,
    currencies: List<CurrencyWithRate>,
    snackbarHostState: SnackbarHostState
) {
    var bottomSheetCurrency by remember { mutableStateOf<CurrencyWithRate?>(null) }

    LazyColumn(modifier = modifier) {
        items(items = currencies, key = { it.currency.id }) {
            CurrencyItem(it) { item ->
                bottomSheetCurrency = item
            }
        }
    }

    val viewModel = hiltViewModel<CurrencyListViewModel>()
    var primaryCurrencyCandidate by remember { mutableStateOf<Currency?>(null) }

    if (bottomSheetCurrency != null) {
        val localContext = LocalContext.current
        val scope = rememberCoroutineScope()

        CurrencyBottomSheet(
            bottomSheetCurrency!!.currency,
            onDismiss = { bottomSheetCurrency = null },
            onRefreshRate = {
                scope.launch {
                    viewModel.refreshCurrencyRate(it)
                }
            },
            onEdit = {
                val intent = CurrencyActivity.newIntent(localContext, it.id)
                localContext.startActivity(intent)
            },
            onDelete = { },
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
                        viewModel.setAsPrimary(primaryCurrencyCandidate!!)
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrencyItem(item: CurrencyWithRate, onLongClick: (CurrencyWithRate) -> Unit) {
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
                    text = item.currency.isoCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                )
                Text(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                    text = item.currency.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 20.sp,
                    maxLines = 1
                )
            }

            if (item.currency.isMain)
                Text(
                    text = stringResource(id = R.string.currency_maincurrency),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp
                )
        }

        Column(horizontalAlignment = Alignment.End) {
            val rateText = if (item.currency.isMain) {
                ""
            } else {
                item.rate?.let {
                    val format = "%.${max(item.currency.digits, 1) * 2}f"
                    String.format(
                        Locale.getDefault(),
                        format,
                        item.rate?.rate
                    )
                } ?: "-"
            }
            Text(
                text = rateText,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 18.sp,
                maxLines = 1
            )
            val dateText =
                item.rate?.date?.let { SimpleDateFormat.getDateInstance().format(it) } ?: "-"
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
        }
    }
}
