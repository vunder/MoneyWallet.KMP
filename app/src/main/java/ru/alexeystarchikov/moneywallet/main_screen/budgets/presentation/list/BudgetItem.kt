package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.burnoutcrew.reorderable.ReorderableLazyListState
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BudgetItem(
    budget: BudgetUiModel,
    onClick: (BudgetUiModel) -> Unit,
    onLongClick: (BudgetUiModel) -> Unit,
    modifier: Modifier = Modifier,
    useReorder: Boolean,
    reorderState: ReorderableLazyListState
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = !useReorder,
                onClick = { onClick(budget) },
                onLongClick = { onLongClick(budget) }
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = budget.period,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = budget.name,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = budget.limitText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        modifier = Modifier.padding(top = 5.dp),
                        text = budget.balanceText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            LinearProgressIndicator(
                progress = { budget.percent },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
            Text(
                modifier = Modifier.padding(top = 5.dp),
                text = budget.percentText,
                style = MaterialTheme.typography.bodyLarge
            )
        }

        if (useReorder)
            Icon(
                modifier = Modifier
                    .padding(start = 16.dp)
                    .detectReorder(reorderState),
                imageVector = Icons.Default.Menu,
                contentDescription = null
            )
    }
}

@PreviewLightDark
@Composable
fun PreviewBudgetItem() {
    AppTheme {
        BudgetItem(
            budget = BudgetUiModel(
                id = UUID.randomUUID(),
                period = "november 2023",
                name = "Fun",
                percent = 0.48f,
                percentText = "48.5%",
                limit = BigDecimal.valueOf(1000),
                limitText = "$1,000.00",
                balance = BigDecimal.valueOf(485),
                balanceText = "$495.5"
            ),
            onClick = {},
            onLongClick = {},
            useReorder = false,
            reorderState = rememberReorderableLazyListState({ _, _ -> })
        )
    }
}

@PreviewLightDark
@Composable
fun PreviewBudgetItemReorder() {
    AppTheme {
        BudgetItem(
            budget = BudgetUiModel(
                id = UUID.randomUUID(),
                period = "november 2023",
                name = "Fun",
                percent = 0.48f,
                percentText = "48.5%",
                limit = BigDecimal.valueOf(1000),
                limitText = "$1,000.00",
                balance = BigDecimal.valueOf(485),
                balanceText = "$495.5"
            ),
            onClick = {},
            onLongClick = {},
            useReorder = true,
            reorderState = rememberReorderableLazyListState({ _, _ -> })
        )
    }
}
