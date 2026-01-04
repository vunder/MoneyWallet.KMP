package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_refresh_24
import moneywallet.composeapp.generated.resources.title_activity_currencies
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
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
                    Text(text = stringResource(Res.string.title_activity_currencies))
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshCurrencies() }) {
                        Icon(painterResource(Res.drawable.baseline_refresh_24), null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onCurrencyEdit(emptyGuid()) }) {
                Icon(painterResource(Res.drawable.baseline_add_24), null)
            }
        }
    ) { innerPaddings ->
        CurrencyRateUpdateEventHandler(viewModel.rateUpdateEvent)

        CurrenciesRateUpdateEventHandler(viewModel.currenciesUpdateEventFlow)

        val currencies = viewModel.currencies.collectAsState(initial = persistentListOf())
        CurrenciesListContent(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
            currencies = currencies,
            getUsage = viewModel::getAccountsWithCurrency,
            onCurrencyEdit = onCurrencyEdit,
            onRefreshCurrencyRate = viewModel::refreshCurrencyRate,
            onSetAsPrimary = viewModel::setAsPrimary,
            onDeleteCurrency = viewModel::deleteCurrency
        )
    }
}
