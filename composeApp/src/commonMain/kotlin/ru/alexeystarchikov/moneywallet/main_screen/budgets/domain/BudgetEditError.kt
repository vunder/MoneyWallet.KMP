package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

sealed class BudgetEditError {
    data object NoError : BudgetEditError()
    data object EmptyName : BudgetEditError()
    data object NoCategories : BudgetEditError()
    data object InvalidPeriod : BudgetEditError()
}