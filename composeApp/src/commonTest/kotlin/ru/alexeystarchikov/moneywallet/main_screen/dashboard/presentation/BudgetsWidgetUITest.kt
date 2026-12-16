package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_budget_left
import moneywallet.composeapp.generated.resources.dashboard_budget_left_days
import moneywallet.composeapp.generated.resources.dashboard_budget_overspent
import moneywallet.composeapp.generated.resources.dashboard_budget_per_day
import moneywallet.composeapp.generated.resources.dashboard_days
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardBudgets
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest

@OptIn(ExperimentalTestApi::class)
class BudgetsWidgetUITest {
    private val start = LocalDateTime(2026, 6, 1, 0, 0)
    private val end = LocalDateTime(2026, 7, 1, 0, 0)
    private fun budget(limit: Int, balance: Int, start: LocalDateTime = this.start, end: LocalDateTime? = this.end) =
        BudgetUiModel.Empty.copy(id = Uuid.random(), limit = BigDecimal.fromInt(limit), balance = BigDecimal.fromInt(balance), periodStart = start, periodEnd = end)

    @Test
    fun `shows remaining with days and per day hint and overspent captions`() = runComposeUiTest {
        val expected = mutableListOf<String>()
        setContent {
            expected.clear()
            expected += stringResource(Res.string.dashboard_budget_left_days, "560", pluralStringResource(Res.plurals.dashboard_days, 23, 23))
            expected += stringResource(Res.string.dashboard_budget_overspent, "1632")
            expected += stringResource(Res.string.dashboard_budget_left, "90")
            expected += stringResource(Res.string.dashboard_budget_per_day, "24")
            BudgetsWidget(
                budgets = DashboardBudgets(
                    persistentListOf(budget(2000, -1440), budget(6000, -7632), budget(100, -10, end = null)),
                    activeCount = 3
                ),
                today = LocalDate(2026, 6, 8),
                format = { it.toPlainString() },
                onClick = {},
                onAllBudgets = {}
            )
        }
        onAllNodesWithTag("dashboard-budgets-all").assertCountEquals(0)
        val captions = onAllNodesWithTag("dashboard-budget-caption", useUnmergedTree = true)
        (0..2).forEach { captions[it].assertTextEquals(expected[it]) }
        onAllNodesWithTag("dashboard-budget-per-day", useUnmergedTree = true).assertCountEquals(1)
        onAllNodesWithTag("dashboard-budget-per-day", useUnmergedTree = true)[0].assertTextEquals(expected[3])
    }

    @Test
    fun `all link shows active count and opens budgets tab when more than five`() = runComposeUiTest {
        var opened = false
        setContent {
            BudgetsWidget(
                budgets = DashboardBudgets(persistentListOf(*Array(5) { budget(100, -10) }), activeCount = 6),
                today = LocalDate(2026, 6, 8),
                format = { it.toPlainString() },
                onClick = {},
                onAllBudgets = { opened = true }
            )
        }
        onNodeWithTag("dashboard-budgets-all").performClick()
        kotlin.test.assertTrue(opened)
    }
}
