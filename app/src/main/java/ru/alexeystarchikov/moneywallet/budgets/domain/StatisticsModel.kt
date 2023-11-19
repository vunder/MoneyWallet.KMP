package ru.alexeystarchikov.moneywallet.budgets.domain

data class StatisticsModel(
    val period: String,
    val amount: String,
    val amountDiff: String,
    val isDiffPositive: Boolean
)
