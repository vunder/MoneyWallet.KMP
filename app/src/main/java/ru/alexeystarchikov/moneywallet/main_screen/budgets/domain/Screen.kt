package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import java.util.UUID

sealed class Screen(val route: String) {
    data object BudgetsList : Screen("budgets-list")
    data object BudgetDetails : Screen("budget-details") {
        fun details(budgetId: UUID) = buildString {
            append(route)
            append("/")
            append(budgetId.asString())
        }
    }
    data object BudgetEdit : Screen("budget-edit") {
        fun edit(budgetId: UUID) = buildString {
            append(route)
            append("?budgetId=")
            append(budgetId.asString())
        }
    }

    data object BudgetEditAmount : Screen("budget-edit-amount")

    data object BudgetDelete : Screen("budget-delete") {
        fun delete(budgetId: UUID, budgetName: String) = buildString {
            append(route)
            append("/")
            append(budgetId.asString())
            append("/")
            append(budgetName)
        }
    }
}
