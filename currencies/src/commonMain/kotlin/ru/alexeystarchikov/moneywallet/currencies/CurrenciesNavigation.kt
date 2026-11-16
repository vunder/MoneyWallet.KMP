package ru.alexeystarchikov.moneywallet.currencies

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRoutes
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyEditScreen
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyListScreen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator

fun EntryProviderScope<NavKey>.currenciesNavigation(navigator: AppNavigator) {
    entry<CurrencyRoutes.List> {
        val viewModel = koinViewModel<CurrencyListViewModel>()

        CurrencyListScreen(
            viewModel = viewModel,
            onCurrencyEdit = {
                navigator.navigate(CurrencyRoutes.Details(it.asString()))
            },
            onGoBack = { navigator.navigateUp() }
        )
    }

    entry<CurrencyRoutes.Details> { route ->
        val currencyViewModel = koinViewModel<CurrencyViewModel>()
        currencyViewModel.setCurrencyId(route.currencyId.toUUID())
        val coroutineScope = rememberCoroutineScope()

        CurrencyEditScreen(
            viewModel = currencyViewModel,
            onGoBack = { coroutineScope.launch { navigator.navigateUp() } }
        )
    }
}

fun AppNavigator.navigateToCurrencies() = this.navigate(CurrencyRoutes.List)
