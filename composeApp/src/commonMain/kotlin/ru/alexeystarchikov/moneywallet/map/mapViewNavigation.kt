package ru.alexeystarchikov.moneywallet.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.map.presentation.TransactionsOnMapScreen
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun EntryProviderScope<NavKey>.mapViewNavigation(navigator: AppNavigator) {
    entry<MainRoutes.MapView> {
        val viewModel = koinViewModel<MapViewModel>()

        TransactionsOnMapScreen(
            modifier = Modifier.fillMaxSize(),
            viewModel = viewModel,
            onMarkerClick = { navigator.navigate(TransactionEditRoutes.Editor.edit(it)) },
            onGoBack = { navigator.navigateUp() }
        )
    }
}
