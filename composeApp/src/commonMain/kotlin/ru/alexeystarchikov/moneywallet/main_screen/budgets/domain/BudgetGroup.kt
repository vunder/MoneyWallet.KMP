package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import ru.alexeystarchikov.moneywallet.models.BudgetType

/** Section of the Budgets list, in display order. Completed budgets are listed separately. */
enum class BudgetGroup {
    Week, Month, Year, OneTime,

    /** One-time budgets whose period hasn't started */
    Upcoming;

    companion object {
        /** Non-empty groups in display order; budgets keep their order inside a group */
        fun groupBudgets(budgets: List<BudgetUiModel>): List<Pair<BudgetGroup, List<BudgetUiModel>>> =
            budgets.groupBy { it.group }.toList().sortedBy { (group, _) -> group }
    }
}

val BudgetUiModel.group: BudgetGroup
    get() = when {
        isUpcoming -> BudgetGroup.Upcoming
        else -> when (type) {
            BudgetType.Weekly -> BudgetGroup.Week
            BudgetType.Monthly -> BudgetGroup.Month
            BudgetType.Yearly -> BudgetGroup.Year
            BudgetType.OneTime -> BudgetGroup.OneTime
        }
    }
