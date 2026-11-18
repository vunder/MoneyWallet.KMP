package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.LoanCalculatorScreen
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator

fun NavGraphBuilder.loanCalculatorNavigation(navigator: AppNavigator) {
    composable<Routes.LoanCalculator> {
        val viewModel = koinViewModel<LoanCalculatorViewModel>()
        LoanCalculatorScreen(
            viewModel = viewModel,
            onGoBack = { navigator.navigateUp() }
        )
    }
}

fun AppNavigator.navigateToLoanCalculator() =
    navigate(Routes.LoanCalculator)
