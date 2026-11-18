package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.LoanCalculatorScreen
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator

fun EntryProviderScope<NavKey>.loanCalculatorNavigation(navigator: AppNavigator) {
    entry<Routes.LoanCalculator> {
        val viewModel = koinViewModel<LoanCalculatorViewModel>()
        LoanCalculatorScreen(
            viewModel = viewModel,
            onGoBack = { navigator.navigateUp() }
        )
    }
}

fun AppNavigator.navigateToLoanCalculator() =
    navigate(Routes.LoanCalculator)
