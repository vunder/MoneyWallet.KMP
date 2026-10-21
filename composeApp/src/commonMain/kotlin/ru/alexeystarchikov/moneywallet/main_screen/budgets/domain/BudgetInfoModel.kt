package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

data class BudgetInfoModel(
    val name: String,
    val periodStart: String,
    val periodEnd: String?,
    val limit: String,
    val spendStatus: AmountSpend,
    val spend: String,
    val spendPart: Float,
    val leftStatus: AmountLeft,
    val left: String,
    /** False for one-time budgets which have a single period */
    val hasPeriods: Boolean = true
)
