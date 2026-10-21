package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_down_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_up_24
import moneywallet.composeapp.generated.resources.budgets_completed
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun BudgetsList(
    modifier: Modifier,
    budgets: ImmutableList<BudgetUiModel>,
    onItemClick: (BudgetUiModel) -> Unit,
    onItemLongClick: (BudgetUiModel) -> Unit,
    completedBudgets: ImmutableList<BudgetUiModel> = persistentListOf()
) {
    var isCompletedExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier
    ) {
        if (budgets.isEmpty() && completedBudgets.isEmpty())
            item { NoBudgetsText() }

        budgetItems(budgets, onItemClick, onItemLongClick)

        if (completedBudgets.isNotEmpty()) {
            item(key = "completed-header") {
                CompletedHeader(
                    isExpanded = isCompletedExpanded,
                    onClick = { isCompletedExpanded = !isCompletedExpanded },
                    modifier = Modifier.animateItem()
                )
            }
            if (isCompletedExpanded)
                budgetItems(completedBudgets, onItemClick, onItemLongClick)
        }
    }
}

private fun LazyListScope.budgetItems(
    budgets: ImmutableList<BudgetUiModel>,
    onItemClick: (BudgetUiModel) -> Unit,
    onItemLongClick: (BudgetUiModel) -> Unit
) {
    items(items = budgets, key = { it.id }) { item ->
        val clickHandler = remember(item.id) { { onItemClick(item) } }
        val longClickHandler = remember(item.id) { { onItemLongClick(item) } }
        BudgetItem(
            budget = item,
            onClick = clickHandler,
            onLongClick = longClickHandler,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .animateItem()
        )
    }
}

@Composable
private fun CompletedHeader(isExpanded: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.budgets_completed),
            style = MaterialTheme.typography.titleMedium,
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
                    percent = 0.48f,
                    percentText = "48.5%",
                    limit = BigDecimal.fromInt(1000),
                    limitText = "$1,000.00",
                    balance = BigDecimal.fromInt(485),
                    balanceText = "$495.5"
                )
            }.toImmutableList(),
            onItemClick = {},
            onItemLongClick = {}
        )
    }
}
