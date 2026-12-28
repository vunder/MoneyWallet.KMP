package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_all_count
import moneywallet.composeapp.generated.resources.title_budgets
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.BudgetRow
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.firstBudgetWithToday
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardBudgets
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

/**
 * Budgets widget (#87): active budgets as [BudgetRow]s. Top 5 by percent, "All (N)" when more.
 */
@Composable
internal fun BudgetsWidget(
    budgets: DashboardBudgets,
    today: LocalDate,
    format: (BigDecimal) -> String,
    onClick: (Uuid) -> Unit,
    onAllBudgets: () -> Unit
) {
    if (budgets.items.isEmpty()) return
    ChartCard("dashboard-budgets") {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f).testTag("budgets-title"),
                text = stringResource(Res.string.title_budgets),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (budgets.hasMore) {
                TextButton(
                    modifier = Modifier.testTag("dashboard-budgets-all"),
                    onClick = onAllBudgets
                ) {
                    Text(stringResource(Res.string.dashboard_all_count, budgets.activeCount))
                }
            }
        }
        val firstWithToday = remember(budgets, today) { firstBudgetWithToday(budgets.items, today) }
        budgets.items.forEachIndexed { i, budget ->
            key(budget.id) {
                BudgetRow(
                    budget = budget,
                    today = today,
                    format = format,
                    modifier = Modifier
                        .padding(top = if (i == 0) 0.dp else 14.dp)
                        .clickable { onClick(budget.id) }
                        .testTag("dashboard-budget"),
                    showTodayLabel = budget.id == firstWithToday
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewBudgetsWidget() {
    AppTheme {
        BudgetsWidget(
            budgets = DashboardBudgets(
                persistentListOf(
                    BudgetUiModel(
                        Uuid.random(),
                        "June",
                        "Everyday expenses",
                        1.27f,
                        "127%",
                        BigDecimal.fromInt(6000),
                        "6 000 Kč",
                        BigDecimal.fromInt(-7632),
                        "-7 632 Kč",
                        periodStart = LocalDateTime(2026, 6, 1, 0, 0),
                        periodEnd = LocalDateTime(2026, 7, 1, 0, 0)
                    ),
                    BudgetUiModel(
                        Uuid.random(),
                        "June",
                        "Cafe",
                        0.72f,
                        "72%",
                        BigDecimal.fromInt(2000),
                        "2 000 Kč",
                        BigDecimal.fromInt(-1440),
                        "-1 440 Kč",
                        periodStart = LocalDateTime(2026, 6, 1, 0, 0),
                        periodEnd = LocalDateTime(2026, 7, 1, 0, 0)
                    ),
                    BudgetUiModel(
                        Uuid.random(),
                        "June",
                        "Entertainment",
                        0.15f,
                        "15%",
                        BigDecimal.fromInt(3000),
                        "3 000 Kč",
                        BigDecimal.fromInt(-450),
                        "-450 Kč",
                        periodStart = LocalDateTime(2026, 6, 1, 0, 0)
                    )
                ), activeCount = 7
            ),
            today = LocalDate(2026, 6, 8),
            format = { "${it.toPlainString()} Kč" },
            onClick = {},
            onAllBudgets = {}
        )
    }
}
