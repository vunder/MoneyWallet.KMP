package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_down_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_up_24
import moneywallet.composeapp.generated.resources.budgets_completed_count
import moneywallet.composeapp.generated.resources.budgets_group_month
import moneywallet.composeapp.generated.resources.budgets_group_one_time
import moneywallet.composeapp.generated.resources.budgets_group_upcoming
import moneywallet.composeapp.generated.resources.budgets_group_week
import moneywallet.composeapp.generated.resources.budgets_group_year
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetGroup
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.firstBudgetWithToday
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

/** FAB (56 dp) with margins, so the last card can be scrolled above it */
private val FabClearance = 88.dp

private val MinColumnWidth = 320.dp

/** Two columns when both fit into the list itself, whatever the window width is: details may be open next to it */
private object BudgetColumns : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val columnWidth = (availableSize - spacing) / 2
        return if (columnWidth >= MinColumnWidth.roundToPx())
            listOf(columnWidth, availableSize - spacing - columnWidth)
        else
            listOf(availableSize)
    }
}

@Composable
fun BudgetsList(
    modifier: Modifier,
    budgets: ImmutableList<BudgetUiModel>,
    today: LocalDate,
    format: (BigDecimal) -> String,
    onItemClick: (BudgetUiModel) -> Unit,
    onItemLongClick: (BudgetUiModel) -> Unit,
    completedBudgets: ImmutableList<BudgetUiModel> = persistentListOf()
) {
    var isCompletedExpanded by rememberSaveable { mutableStateOf(false) }
    val groups = remember(budgets) { BudgetGroup.groupBudgets(budgets) }
    val firstWithToday = remember(groups, today) { firstBudgetWithToday(groups.flatMap { it.second }, today) }
    LazyVerticalGrid(
        columns = BudgetColumns,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        groups.forEach { (group, groupBudgets) ->
            item(key = "group-$group", span = { GridItemSpan(maxLineSpan) }) { GroupHeader(group, Modifier.animateItem()) }
            budgetItems(groupBudgets, today, format, firstWithToday, onItemClick, onItemLongClick)
        }

        if (completedBudgets.isNotEmpty()) {
            item(key = "completed-header", span = { GridItemSpan(maxLineSpan) }) {
                CompletedHeader(
                    count = completedBudgets.size,
                    isExpanded = isCompletedExpanded,
                    onClick = { isCompletedExpanded = !isCompletedExpanded },
                    modifier = Modifier.animateItem()
                )
            }
            if (isCompletedExpanded)
                budgetItems(completedBudgets, today, format, null, onItemClick, onItemLongClick)
        }
    }
}

private fun LazyGridScope.budgetItems(
    budgets: List<BudgetUiModel>,
    today: LocalDate,
    format: (BigDecimal) -> String,
    todayLabelId: Uuid?,
    onItemClick: (BudgetUiModel) -> Unit,
    onItemLongClick: (BudgetUiModel) -> Unit
) {
    // Active and completed budgets come from separate flows, so a budget may be in both for a moment
    items(items = budgets, key = { if (it.isCompleted) "completed-${it.id}" else it.id }) { item ->
        val clickHandler = remember(item) { { onItemClick(item) } }
        val longClickHandler = remember(item) { { onItemLongClick(item) } }
        if (item.isUpcoming || item.isCompleted)
            BudgetCompactItem(
                budget = item,
                today = today,
                format = format,
                onClick = clickHandler,
                onLongClick = longClickHandler,
                modifier = Modifier.animateItem()
            )
        else
            BudgetItem(
                budget = item,
                today = today,
                format = format,
                showTodayLabel = item.id == todayLabelId,
                onClick = clickHandler,
                onLongClick = longClickHandler,
                modifier = Modifier.animateItem()
            )
    }
}

@Composable
internal fun BudgetGroup.title(): String = stringResource(
    when (this) {
        BudgetGroup.Week -> Res.string.budgets_group_week
        BudgetGroup.Month -> Res.string.budgets_group_month
        BudgetGroup.Year -> Res.string.budgets_group_year
        BudgetGroup.OneTime -> Res.string.budgets_group_one_time
        BudgetGroup.Upcoming -> Res.string.budgets_group_upcoming
    }
)

@Composable
private fun GroupHeader(group: BudgetGroup, modifier: Modifier) {
    Text(
        modifier = modifier.padding(top = 8.dp).semantics { heading() },
        text = group.title(),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CompletedHeader(count: Int, isExpanded: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.budgets_completed_count, count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Icon(
            painterResource(
                if (isExpanded) Res.drawable.baseline_keyboard_arrow_up_24
                else Res.drawable.baseline_keyboard_arrow_down_24
            ),
            contentDescription = null
        )
    }
}

@Preview
@Composable
fun PreviewBudgetList() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetsList(
            modifier = Modifier,
            budgets = (1..5).map {
                BudgetUiModel(
                    id = Uuid.new(),
                    period = "november 2023",
                    name = "Fun",
                    limit = BigDecimal.fromInt(1000),
                    balance = BigDecimal.fromInt(-485)
                )
            }.toImmutableList(),
            today = LocalDate(2023, 11, 19),
            format = { "$${it.toPlainString()}" },
            onItemClick = {},
            onItemLongClick = {}
        )
    }
}
