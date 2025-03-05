package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class, ExperimentalUuidApi::class)
@Composable
fun CurrencyListScreen(
    viewModel: CurrencyListViewModel,
    onCurrencyEdit: (Uuid) -> Unit,
    onGoBack: () -> Unit
) {
    Log.d("", "composable CurrenciesScreen")

    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(text = stringResource(id = R.string.title_activity_currencies))
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshCurrencies() }) {
                        Icon(Icons.Default.Refresh, null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onCurrencyEdit(emptyGuid()) }) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { innerPaddings ->
        val rateUpdateEvent = viewModel.rateUpdateEvent.collectAsState()
        CurrencyRateUpdateEventHandler(rateUpdateEvent)

        val currenciesUpdateEvent = viewModel.currenciesUpdateEventFlow.collectAsState()
        CurrenciesRateUpdateEventHandler(currenciesUpdateEvent)

        val currencies = viewModel.currencies.collectAsState()
        CurrenciesListContent(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
            currencies = currencies,
            getUsage = { viewModel.getAccountsWithCurrency(it) },
            onCurrencyEdit = onCurrencyEdit,
            onRefreshCurrencyRate = viewModel::refreshCurrencyRate,
            onSetAsPrimary = viewModel::setAsPrimary,
            onDeleteCurrency = viewModel::deleteCurrency
        )
    }
}
