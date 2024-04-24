package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

data class StatisticsModel(
    val period: String,
    val amount: String,
    val amountDiff: String,
    val isDiffPositive: Boolean
)
