package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_budget_overspent
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetHint
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

/** One-time budget that is not running: only the limit before its period, the final result after it (#203) */
@Composable
internal fun BudgetCompactItem(
    budget: BudgetUiModel,
    today: LocalDate,
    format: (BigDecimal) -> String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val limit = format(budget.limit.abs())
    val overspent = budget.hint(today) as? BudgetHint.Overspent
    BudgetCard(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .testTag("budget-compact")
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = budget.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = budget.period,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    modifier = Modifier.testTag("budget-compact-amount"),
                    text = if (budget.isUpcoming) limit else "${format(budget.used)} / $limit",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (overspent != null) {
                    Text(
                        modifier = Modifier.testTag("budget-compact-overspent"),
                        text = stringResource(Res.string.dashboard_budget_overspent, format(overspent.amount)),
                        style = MaterialTheme.typography.bodySmall,
                        color = customColors.budgetOverspentTextColor
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewBudgetCompactItem() {
    AppTheme {
        BudgetCompactItem(
            budget = BudgetUiModel(
                id = Uuid.random(),
                period = "01.05.2026 - 10.05.2026",
                name = "Old trip",
                limit = BigDecimal.fromInt(-10000),
                balance = BigDecimal.fromInt(-12000),
                isCompleted = true
            ),
            today = LocalDate(2026, 6, 8),
            format = { "${it.toPlainString()} Kč" },
            onClick = {},
            onLongClick = {}
        )
    }
}
