package ru.alexeystarchikov.moneywallet.loanCalculator.domain

import java.time.YearMonth

data class LoanData(
    val period: Int,
    val month: YearMonth,
    val percents: Double,
    val amountLeft: Double,
    val balance: Double,
    val amount: Double
)
