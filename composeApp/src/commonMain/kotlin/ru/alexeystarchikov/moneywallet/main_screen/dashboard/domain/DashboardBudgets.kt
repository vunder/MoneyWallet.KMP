package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.toImmutableList

/**
 * Budgets widget content (#87): active budgets only (upcoming and completed hidden), sorted by percent spent
 * descending (ties keep the Budgets tab order), at most `limit` (from [DashboardLayout.budgetLimit]); [activeCount] drives the "All (N)" link.
 */
@Immutable
data class DashboardBudgets(
    val items: ImmutableList<BudgetUiModel> = persistentListOf(),
    val activeCount: Int = 0
) {
    val hasMore: Boolean get() = activeCount > items.size

    companion object {
        fun select(budgets: List<BudgetUiModel>, today: LocalDate, limit: Int): DashboardBudgets {
            val active = budgets.filter { budget ->
                !budget.isCompleted && !budget.isUpcoming && budget.periodStart?.let { it.date > today } != true
            }
            return DashboardBudgets(
                items = active.sortedByDescending { it.percent }.take(limit).toImmutableList(),
                activeCount = active.size
            )
        }
    }
}
