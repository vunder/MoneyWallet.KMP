package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.UUID

@Composable
fun BudgetsList(
    modifier: Modifier,
    budgets: ImmutableList<BudgetUiModel>?,
    onItemClick: (BudgetUiModel) -> Unit,
    onItemLongClick: (BudgetUiModel) -> Unit,
    isReordering: Boolean,
    onOrderChange: (List<UUID>) -> Unit
) {
    var data by remember { mutableStateOf(budgets?.toList() ?: emptyList()) }
    budgets?.let { data = it.toList() }
    val state = rememberReorderableLazyListState({ from, to ->
        data = data.toMutableList().apply {
            add(to.index, removeAt(from.index))
            onOrderChange(this.map { it.id })
        }
    })

    LazyColumn(
        state = state.listState,
        modifier = modifier.reorderable(state)
    ) {
        if (budgets?.isEmpty() == true)
            item { NoBudgetsText() }

        items(items = data, key = { it.id }) { item ->
            ReorderableItem(state, key = item.id) { isDragging ->
                val elevation =
                    animateDpAsState(if (isDragging) 16.dp else 0.dp, label = "reorder")
                BudgetItem(
                    budget = item,
                    onClick = onItemClick,
                    onLongClick = onItemLongClick,
                    modifier = Modifier
                        .shadow(elevation.value)
                        .background(MaterialTheme.colorScheme.surface),
                    useReorder = isReordering,
                    reorderState = state
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
fun PreviewBudgetList() {
    AppTheme {
        BudgetsList(
            modifier = Modifier,
            budgets = (1..5).map {
                BudgetUiModel(
                    id = UUID.randomUUID(),
                    period = "november 2023",
                    name = "Fun",
                    percent = 0.48f,
                    percentText = "48.5%",
                    limit = BigDecimal.valueOf(1000),
                    limitText = "$1,000.00",
                    balance = BigDecimal.valueOf(485),
                    balanceText = "$495.5"
                )
            }.toPersistentList(),
            onItemClick = {},
            onItemLongClick = {},
            isReordering = false,
            onOrderChange = {}
        )
    }
}
