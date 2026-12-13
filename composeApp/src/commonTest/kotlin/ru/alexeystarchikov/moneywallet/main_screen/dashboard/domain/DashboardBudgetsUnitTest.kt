package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DashboardBudgetsUnitTest {
    private val today = LocalDate(2026, 6, 8)
    private fun b(name: String, percent: Float, upcoming: Boolean = false, completed: Boolean = false, start: LocalDateTime? = LocalDateTime(2026, 6, 1, 0, 0)) =
        BudgetUiModel.Empty.copy(id = Uuid.random(), name = name, percent = percent, isUpcoming = upcoming, isCompleted = completed, periodStart = start)

    @Test
    fun noActiveBudgetsGivesEmpty() {
        val result = DashboardBudgets.select(emptyList(), today, limit = 5)
        assertEquals(0, result.items.size)
        assertEquals(false, result.hasMore)
    }

    @Test
    fun limitThreeWithThreeActiveShowsAllWithoutLink() {
        val result = DashboardBudgets.select((1..3).map { b("b$it", it / 10f) }, today, limit = 3)
        assertEquals(3, result.items.size)
        assertEquals(false, result.hasMore)
    }

    @Test
    fun limitThreeWithFourActiveShowsTopThreeWithLink() {
        val result = DashboardBudgets.select((1..4).map { b("b$it", it / 10f) }, today, limit = 3)
        assertEquals(listOf("b4", "b3", "b2"), result.items.map { it.name })
        assertEquals(4, result.activeCount)
        assertEquals(true, result.hasMore)
    }

    @Test
    fun limitFiveWithFiveActiveShowsAllWithoutLink() {
        val result = DashboardBudgets.select((1..5).map { b("b$it", it / 10f) }, today, limit = 5)
        assertEquals(5, result.items.size)
        assertEquals(false, result.hasMore)
    }

    @Test
    fun limitFiveWithSixActiveShowsTopFiveWithLink() {
        val result = DashboardBudgets.select((1..6).map { b("b$it", it / 10f) }, today, limit = 5)
        assertEquals(listOf("b6", "b5", "b4", "b3", "b2"), result.items.map { it.name })
        assertEquals(6, result.activeCount)
        assertEquals(true, result.hasMore)
    }

    @Test
    fun upcomingAndCompletedAreExcluded() {
        val result = DashboardBudgets.select(
            listOf(
                b("active", 0.2f),
                b("upcomingFlag", 0.9f, upcoming = true),
                b("startsLater", 0.8f, start = LocalDateTime(2026, 6, 12, 0, 0)),
                b("completed", 1.5f, completed = true)
            ),
            today,
            limit = 5
        )
        assertEquals(listOf("active"), result.items.map { it.name })
        assertEquals(1, result.activeCount)
    }

    @Test
    fun sortedByPercentDescendingOverspentFirstTiesKeepTabOrder() {
        val result = DashboardBudgets.select(
            listOf(b("a", 0.5f), b("over", 1.3f), b("b", 0.5f), b("low", 0.1f)),
            today,
            limit = 5
        )
        assertEquals(listOf("over", "a", "b", "low"), result.items.map { it.name })
    }
}
