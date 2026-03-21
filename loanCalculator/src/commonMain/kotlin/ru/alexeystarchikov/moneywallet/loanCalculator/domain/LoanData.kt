package ru.alexeystarchikov.moneywallet.loanCalculator.domain

import androidx.compose.runtime.Stable
import kotlinx.datetime.LocalDate

@Stable
data class LoanData(
    val period: Int,
    val month: LocalDate,
    val percents: Double,
    val amountLeft: Double,
    val balance: Double,
    val amount: Double
)
