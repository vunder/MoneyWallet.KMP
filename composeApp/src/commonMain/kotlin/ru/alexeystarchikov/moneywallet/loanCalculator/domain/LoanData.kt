package ru.alexeystarchikov.moneywallet.loanCalculator.domain

import kotlinx.datetime.LocalDate

data class LoanData(
    val period: Int,
    val month: LocalDate,
    val percents: Double,
    val amountLeft: Double,
    val balance: Double,
    val amount: Double
)
