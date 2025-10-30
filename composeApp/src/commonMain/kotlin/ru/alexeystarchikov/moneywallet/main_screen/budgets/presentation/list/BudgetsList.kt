package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun BudgetsList(
    modifier: Modifier,
    budgets: ImmutableList<BudgetUiModel>,
    onItemClick: (BudgetUiModel) -> Unit,
    onItemLongClick: (BudgetUiModel) -> Unit
) {
    LazyColumn(
        modifier = modifier
    ) {
        if (budgets.isEmpty())
            item { NoBudgetsText() }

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
