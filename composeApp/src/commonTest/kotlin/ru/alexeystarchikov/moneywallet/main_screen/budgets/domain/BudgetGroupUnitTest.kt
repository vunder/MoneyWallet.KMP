package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import ru.alexeystarchikov.moneywallet.models.BudgetType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class BudgetGroupUnitTest {
    private fun budget(name: String, type: BudgetType, isUpcoming: Boolean = false) =
        BudgetUiModel.Empty.copy(id = Uuid.random(), name = name, type = type, isUpcoming = isUpcoming)

    @Test
    fun `budgets are grouped by period and keep their order inside a group`() {
        val groups = BudgetGroup.groupBudgets(
            listOf(
                budget("Trip", BudgetType.OneTime, isUpcoming = true),
                budget("Transport", BudgetType.Yearly),
                budget("Grocery", BudgetType.Monthly),
                budget("Renovation", BudgetType.OneTime),
                budget("Lunch", BudgetType.Weekly),
                budget("Cafe", BudgetType.Monthly)
            )
        )

        assertEquals(
            listOf(
                BudgetGroup.Week to listOf("Lunch"),
                BudgetGroup.Month to listOf("Grocery", "Cafe"),
                BudgetGroup.Year to listOf("Transport"),
                BudgetGroup.OneTime to listOf("Renovation"),
                BudgetGroup.Upcoming to listOf("Trip")
            ),
            groups.map { (group, budgets) -> group to budgets.map { it.name } }
        )
    }

    @Test
    fun `empty groups are left out`() {
        assertEquals(
            listOf(BudgetGroup.Month),
            BudgetGroup.groupBudgets(listOf(budget("Grocery", BudgetType.Monthly))).map { it.first }
        )
        assertEquals(emptyList(), BudgetGroup.groupBudgets(emptyList()))
    }
}
