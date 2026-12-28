package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budgets_completed_count
import moneywallet.composeapp.generated.resources.budgets_group_month
import moneywallet.composeapp.generated.resources.budgets_group_upcoming
import moneywallet.composeapp.generated.resources.budgets_group_week
import moneywallet.composeapp.generated.resources.budgets_group_year
import moneywallet.composeapp.generated.resources.dashboard_budget_left
import moneywallet.composeapp.generated.resources.dashboard_budget_overspent
import moneywallet.composeapp.generated.resources.dashboard_budget_per_day
import moneywallet.composeapp.generated.resources.dashboard_days
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetsList
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class BudgetsListUITest {
    private val today = LocalDate(2026, 6, 8)

    private fun budget(name: String, limit: Int, balance: Int, percent: Float) = BudgetUiModel.Empty.copy(
        id = Uuid.random(),
        name = name,
        period = "01.06 - 30.06",
        percent = percent,
        limit = BigDecimal.fromInt(limit),
        balance = BigDecimal.fromInt(balance),
        periodStart = LocalDateTime(2026, 6, 1, 0, 0),
        periodEnd = LocalDateTime(2026, 7, 1, 0, 0)
    )

    @Test
    fun `card shows amount left and spent of limit without minus signs`() = runComposeUiTest {
        var left = ""
        var days = ""
        setContent {
            left = stringResource(Res.string.dashboard_budget_left, "560")
            days = pluralStringResource(Res.plurals.dashboard_days, 23, 23) + " · " +
                    stringResource(Res.string.dashboard_budget_per_day, "24")
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(budget("Cafe", -2000, -1440, 0.7196f)).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        onNodeWithText("Cafe", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("72%", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("01.06 - 30.06", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("budget-caption", useUnmergedTree = true).assertTextEquals(left)
        onNodeWithTag("budget-days", useUnmergedTree = true).assertTextEquals(days)
        onNodeWithTag("budget-spent", useUnmergedTree = true).assertTextEquals("1440 / 2000")
    }

    @Test
    fun `overspent card shows the overspent amount`() = runComposeUiTest {
        var overspent = ""
        var days = ""
        setContent {
            overspent = stringResource(Res.string.dashboard_budget_overspent, "660")
            days = pluralStringResource(Res.plurals.dashboard_days, 23, 23)
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(budget("Fun", 2440, -3100, 1.27f)).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        onNodeWithText("127%", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("budget-caption", useUnmergedTree = true).assertTextEquals(overspent)
        onNodeWithTag("budget-days", useUnmergedTree = true).assertTextEquals(days)
        onNodeWithTag("budget-spent", useUnmergedTree = true).assertTextEquals("3100 / 2440")
    }

    @Test
    fun `only the first card with a today marker has the today label`() = runComposeUiTest {
        val upcoming = budget("Trip", 100, 0, 0f).copy(
            isUpcoming = true,
            periodStart = LocalDateTime(2026, 8, 1, 0, 0),
            periodEnd = LocalDateTime(2026, 8, 11, 0, 0)
        )
        setContent {
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(upcoming, budget("Cafe", 100, -10, 0.1f), budget("Fun", 100, -10, 0.1f)).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        onAllNodesWithTag("budget-today-label", useUnmergedTree = true).assertCountEquals(1)
        val label = onNodeWithTag("budget-today-label", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(label.top > onNodeWithText("Cafe", useUnmergedTree = true).getUnclippedBoundsInRoot().bottom)
        assertTrue(label.bottom < onNodeWithText("Fun", useUnmergedTree = true).getUnclippedBoundsInRoot().top)
    }

    private fun oneTime(name: String, limit: Int, balance: Int) = budget(name, limit, balance, 0f)
        .copy(type = BudgetType.OneTime, period = "01.05 - 10.05", percent = 0f)

    @Test
    fun `active budgets are shown under group headers`() = runComposeUiTest {
        var week = ""
        var month = ""
        var year = ""
        setContent {
            week = stringResource(Res.string.budgets_group_week)
            month = stringResource(Res.string.budgets_group_month)
            year = stringResource(Res.string.budgets_group_year)
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(
                    budget("Lunch", 100, -10, 0.1f).copy(type = BudgetType.Weekly),
                    budget("Grocery", 100, -10, 0.1f),
                    budget("Cafe", 100, -10, 0.1f)
                ).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        val tops = listOf(week, "Lunch", month, "Grocery", "Cafe")
            .map { onNodeWithText(it, useUnmergedTree = true).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        onNodeWithText(year, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `upcoming budget is a compact row with period and limit`() = runComposeUiTest {
        var header = ""
        var clicked = ""
        var longClicked = ""
        setContent {
            header = stringResource(Res.string.budgets_group_upcoming)
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(oneTime("Trip", -20000, 0).copy(isUpcoming = true)).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = { clicked = it.name },
                onItemLongClick = { longClicked = it.name }
            )
        }

        onNodeWithText(header, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("01.05 - 10.05", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("budget-compact-amount", useUnmergedTree = true).assertTextEquals("20000")
        onAllNodesWithTag("budget-bar", useUnmergedTree = true).assertCountEquals(0)

        onNodeWithTag("budget-compact").performClick()
        assertEquals("Trip", clicked)
        onNodeWithTag("budget-compact").performTouchInput { longClick() }
        assertEquals("Trip", longClicked)
    }

    @Test
    fun `completed budgets are compact rows under a header with their count`() = runComposeUiTest {
        var header = ""
        var overspent = ""
        setContent {
            header = stringResource(Res.string.budgets_completed_count, 2)
            overspent = stringResource(Res.string.dashboard_budget_overspent, "50")
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = persistentListOf(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {},
                completedBudgets = listOf(oneTime("Trip", -10000, -9200), oneTime("Party", -100, -150))
                    .map { it.copy(isCompleted = true) }.toImmutableList()
            )
        }

        onAllNodesWithTag("budget-compact").assertCountEquals(0)
        onNodeWithText(header).performClick()

        val amounts = onAllNodesWithTag("budget-compact-amount", useUnmergedTree = true)
        amounts.assertCountEquals(2)
        amounts[0].assertTextEquals("9200 / 10000")
        amounts[1].assertTextEquals("150 / 100")
        onAllNodesWithTag("budget-compact-overspent", useUnmergedTree = true).assertCountEquals(1)
        onNodeWithTag("budget-compact-overspent", useUnmergedTree = true).assertTextEquals(overspent)
    }

    @Test
    fun `today label is on the first card on screen whatever the order of budgets is`() = runComposeUiTest {
        setContent {
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(
                    budget("Grocery", 100, -10, 0.1f),
                    budget("Lunch", 100, -10, 0.1f).copy(type = BudgetType.Weekly)
                ).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        val label = onNodeWithTag("budget-today-label", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(label.top > onNodeWithText("Lunch", useUnmergedTree = true).getUnclippedBoundsInRoot().bottom)
        assertTrue(label.bottom < onNodeWithText("Grocery", useUnmergedTree = true).getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `budget that has just been completed may be in both lists for a moment`() = runComposeUiTest {
        val active = oneTime("Trip", -100, -10)
        var header = ""
        var clicked = false
        var longClicked = false
        setContent {
            header = stringResource(Res.string.budgets_completed_count, 1)
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp),
                budgets = listOf(active).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = { clicked = it.isCompleted },
                onItemLongClick = { longClicked = it.isCompleted },
                completedBudgets = listOf(active.copy(isCompleted = true)).toImmutableList()
            )
        }

        onNodeWithText(header).performClick()

        onNodeWithTag("budget-compact").performClick()
        onNodeWithTag("budget-compact").performTouchInput { longClick() }
        assertTrue(clicked && longClicked)
    }

    @Test
    fun `last card can be scrolled clear of the add button`() = runComposeUiTest {
        setContent {
            BudgetsList(
                modifier = Modifier.requiredWidth(400.dp).height(400.dp).testTag("list"),
                budgets = List(8) { budget("Budget $it", 100, -10, 0.1f) }.toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        repeat(6) { onNodeWithTag("list").performTouchInput { swipeUp() } }

        // FAB: 56 dp + 16 dp margin
        val days = onAllNodesWithTag("budget-days", useUnmergedTree = true)
        val last = days[days.fetchSemanticsNodes().lastIndex].getUnclippedBoundsInRoot()
        onNodeWithText("Budget 7", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(last.bottom <= 400.dp - 72.dp, "last card ends at ${last.bottom}")
    }

    @Test
    fun `narrow list has one column`() = runComposeUiTest {
        setContent { ColumnsList(width = 600.dp) }

        val (grocery, cafe) = listOf("Grocery", "Cafe")
            .map { onNodeWithText(it, useUnmergedTree = true).getUnclippedBoundsInRoot() }
        assertEquals(grocery.left, cafe.left)
        assertTrue(cafe.top > grocery.bottom)
    }

    @Test
    fun `wide list has two columns and headers span both`() = runComposeUiTest {
        var month = ""
        var completed = ""
        setContent {
            month = stringResource(Res.string.budgets_group_month)
            completed = stringResource(Res.string.budgets_completed_count, 1)
            ColumnsList(width = 700.dp)
        }

        fun bounds(text: String) = onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(bounds("Grocery").top, bounds("Cafe").top)
        assertTrue(bounds("Cafe").left > bounds("Grocery").right)
        // The third budget starts a new row; the only weekly budget doesn't share its row with the next group
        assertEquals(bounds("Grocery").left, bounds("Fun").left)
        assertTrue(bounds(month).top > bounds("Lunch").bottom)
        val header = onNodeWithText(completed).getUnclippedBoundsInRoot()
        assertEquals(700.dp - 32.dp, header.right - header.left)
    }

    @Test
    fun `last row of a wide list can be scrolled clear of the add button`() = runComposeUiTest {
        setContent {
            BudgetsList(
                modifier = Modifier.requiredWidth(700.dp).height(400.dp).testTag("list"),
                budgets = List(12) { budget("Budget $it", 100, -10, 0.1f) }.toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        repeat(6) { onNodeWithTag("list").performTouchInput { swipeUp() } }

        val days = onAllNodesWithTag("budget-days", useUnmergedTree = true)
        onNodeWithText("Budget 11", useUnmergedTree = true).assertIsDisplayed()
        val last = days[days.fetchSemanticsNodes().lastIndex].getUnclippedBoundsInRoot()
        assertTrue(last.bottom <= 400.dp - 72.dp, "last row ends at ${last.bottom}")
    }

    @Composable
    private fun ColumnsList(width: Dp) = BudgetsList(
        modifier = Modifier.requiredWidth(width),
        budgets = listOf(
            budget("Lunch", 100, -10, 0.1f).copy(type = BudgetType.Weekly),
            budget("Grocery", 100, -10, 0.1f),
            budget("Cafe", 100, -10, 0.1f),
            budget("Fun", 100, -10, 0.1f)
        ).toImmutableList(),
        today = today,
        format = { it.toPlainString() },
        onItemClick = {},
        onItemLongClick = {},
        completedBudgets = listOf(oneTime("Trip", -100, -10).copy(isCompleted = true)).toImmutableList()
    )
}
