package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_upcoming
import moneywallet.composeapp.generated.resources.dashboard_budget_left
import moneywallet.composeapp.generated.resources.dashboard_budget_overspent
import moneywallet.composeapp.generated.resources.dashboard_budget_per_day
import moneywallet.composeapp.generated.resources.dashboard_days
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetsList
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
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
                modifier = Modifier,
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
                modifier = Modifier,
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
                modifier = Modifier,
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

    @Test
    fun `upcoming budget has no days left and no amount per day`() = runComposeUiTest {
        var left = ""
        var upcoming = ""
        setContent {
            left = stringResource(Res.string.dashboard_budget_left, "100")
            upcoming = stringResource(Res.string.budget_upcoming)
            BudgetsList(
                modifier = Modifier,
                budgets = listOf(
                    budget("Trip", 100, 0, 0f).copy(
                        isUpcoming = true,
                        period = "01.08 - 10.08",
                        periodStart = LocalDateTime(2026, 8, 1, 0, 0),
                        periodEnd = LocalDateTime(2026, 8, 11, 0, 0)
                    )
                ).toImmutableList(),
                today = today,
                format = { it.toPlainString() },
                onItemClick = {},
                onItemLongClick = {}
            )
        }

        onNodeWithText("$upcoming · 01.08 - 10.08", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("budget-caption", useUnmergedTree = true).assertTextEquals(left)
        onAllNodesWithTag("budget-days", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `last card can be scrolled clear of the add button`() = runComposeUiTest {
        setContent {
            BudgetsList(
                modifier = Modifier.height(400.dp).testTag("list"),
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
}
