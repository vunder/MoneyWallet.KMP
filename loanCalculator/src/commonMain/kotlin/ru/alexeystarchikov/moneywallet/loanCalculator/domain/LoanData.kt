package ru.alexeystarchikov.moneywallet.loanCalculator.domain

import androidx.compose.runtime.Stable
import kotlinx.datetime.LocalDate

@Stable
data class LoanData(
    val period: Int,
    val month: LocalDate,
    val monthText: String,
    val paymentAmount: Double,
    val principalAmount: Double,
    val interestAmount: Double,
    val principalPercentage: Double,
    val interestPercentage: Double,
    val remainingBalance: Double
)
