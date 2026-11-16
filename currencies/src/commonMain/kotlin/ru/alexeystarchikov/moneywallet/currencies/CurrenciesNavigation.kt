package ru.alexeystarchikov.moneywallet.currencies

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.toRoute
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

fun NavGraphBuilder.currenciesNavigation(navigator: AppNavigator) {
    navigation<CurrencyRoutes.Root>(startDestination = CurrencyRoutes.List::class) {
        composable<CurrencyRoutes.List> { backStackEntry ->
            val viewModel =
                koinViewModel<CurrencyListViewModel>(viewModelStoreOwner = backStackEntry)

            CurrencyListScreen(
                viewModel = viewModel,
                onCurrencyEdit = {
                    navigator.navigate(CurrencyRoutes.Details(it.asString()))
                },
                onGoBack = { navigator.navigateUp() }
            )
        }

        composable<CurrencyRoutes.Details> { backStackEntry ->
            val route = backStackEntry.toRoute<CurrencyRoutes.Details>()
            val currencyViewModel = koinViewModel<CurrencyViewModel>()
            currencyViewModel.setCurrencyId(route.currencyId.toUUID())
            val coroutineScope = rememberCoroutineScope()

            CurrencyEditScreen(
                viewModel = currencyViewModel,
                onGoBack = { coroutineScope.launch { navigator.navigateUp() } }
            )
        }
    }
}

fun AppNavigator.navigateToCurrencies() = this.navigate(CurrencyRoutes.Root)
