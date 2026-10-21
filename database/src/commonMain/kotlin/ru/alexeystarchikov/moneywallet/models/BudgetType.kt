package ru.alexeystarchikov.moneywallet.models

enum class BudgetType {
    Weekly, Monthly, Yearly,

    /** Non-recurring budget limited by [Budget.periodStart] and [Budget.periodEnd] */
    OneTime
}