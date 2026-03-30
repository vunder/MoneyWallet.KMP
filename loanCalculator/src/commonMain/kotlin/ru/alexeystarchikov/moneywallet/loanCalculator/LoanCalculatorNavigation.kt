package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.module.rememberKoinModules
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.LoanCalculatorScreen

@OptIn(KoinExperimentalAPI::class)
fun NavGraphBuilder.loanCalculatorNavigation(navController: NavController) {
    composable<Routes.LoanCalculator> {
        rememberKoinModules(
            unloadOnForgotten = true,
            modules = { listOf(loanCalculatorModule) }
        )
        val viewModel = koinViewModel<LoanCalculatorViewModel>()
        LoanCalculatorScreen(
            viewModel = viewModel,
            onGoBack = { navController.navigateUp() }
        )
    }
}

fun NavController.navigateToLoanCalculator() =
    navigate(Routes.LoanCalculator)
