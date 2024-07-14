package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.LoanCalculatorScreen
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel

fun NavGraphBuilder.loanCalculatorNavigation(navController: NavController) {
    composable("loan-calculator") {
        val viewModel = hiltViewModel<LoanCalculatorViewModel>()
        LoanCalculatorScreen(
            viewModel = viewModel,
            onGoBack = { navController.navigateUp() }
        )
    }
}