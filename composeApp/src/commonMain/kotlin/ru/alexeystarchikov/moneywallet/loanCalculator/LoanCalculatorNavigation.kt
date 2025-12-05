package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.LoanCalculatorScreen
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes

fun NavGraphBuilder.loanCalculatorNavigation(navController: NavController) {
    composable<MainRoutes.LoanCalculator> {
        val viewModel = koinViewModel<LoanCalculatorViewModel>()
        LoanCalculatorScreen(
            viewModel = viewModel,
            onGoBack = { navController.navigateUp() }
        )
    }
}
