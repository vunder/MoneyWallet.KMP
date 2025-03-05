package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
sealed class Screen(val route: String) {
    data object BudgetsList : Screen("budgets-list")
    data object BudgetDetails : Screen("budget-details") {
        fun details(budgetId: Uuid) = buildString {
            append(route)
            append('/')
            append(budgetId.asString())
        }
    }

    data object BudgetEdit : Screen("budget-edit") {
        fun edit(budgetId: Uuid) = buildString {
            append(route)
            append("?budgetId=")
            append(budgetId.asString())
        }
    }

    data object BudgetEditAmount : Screen("budget-edit-amount")
    data object BudgetEditCategories : Screen("budget-edit-categories")
    data object BudgetEditDateRange : Screen("budget-edit-date-range")
    data object BudgetEditProjects : Screen("budget-edit-projects")
    data object BudgetEditAccounts : Screen("budget-edit-accounts")
    data object BudgetEditReceivers : Screen("budget-edit-receivers")

    data object BudgetDelete : Screen("budget-delete") {
        fun delete(budgetId: Uuid, budgetName: String) = buildString {
            append(route)
            append('/')
            append(budgetId.asString())
            append('/')
            append(budgetName)
        }
    }
}
