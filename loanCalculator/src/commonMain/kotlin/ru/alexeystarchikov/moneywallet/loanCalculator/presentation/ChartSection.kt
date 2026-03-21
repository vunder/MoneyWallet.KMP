package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel

@Composable
fun ChartSection(
    modifier: Modifier = Modifier,
    viewModel: LoanCalculatorViewModel
) {
    val chartData by viewModel.chartData.collectAsState()

    ChartContent(
        entries = chartData,
        modifier = modifier
    )
}