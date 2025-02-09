@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BudgetItem(
    budget: BudgetUiModel,
    onClick: (BudgetUiModel) -> Unit,
    onLongClick: (BudgetUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onClick(budget) },
                onLongClick = { onLongClick(budget) }
            )
            .padding(16.dp),
    ) {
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
}

@PreviewLightDark
@Composable
fun PreviewBudgetItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetItem(
            budget = BudgetUiModel(
                id = Uuid.new(),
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
            onLongClick = {}
        )
    }
}

@PreviewLightDark
@Composable
fun PreviewBudgetItemReorder() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetItem(
            budget = BudgetUiModel(
                id = Uuid.new(),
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
            onLongClick = {}
        )
    }
}
