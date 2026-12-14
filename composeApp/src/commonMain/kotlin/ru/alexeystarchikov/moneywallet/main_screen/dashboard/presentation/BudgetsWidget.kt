package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_all_count
import moneywallet.composeapp.generated.resources.dashboard_budget_left
import moneywallet.composeapp.generated.resources.dashboard_budget_left_days
import moneywallet.composeapp.generated.resources.dashboard_budget_overspent
import moneywallet.composeapp.generated.resources.dashboard_budget_per_day
import moneywallet.composeapp.generated.resources.dashboard_days
import moneywallet.composeapp.generated.resources.title_budgets
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.BudgetHint
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardBudgets
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

/**
 * Budgets widget (#87): active and upcoming budgets, each with name + percent, a full-width bar and a caption:
 * "N left · M days" + "you can spend K/day", "N left" or red "Overspent N". Top 5 by percent, "All (N)" when more.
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
        budgets.items.forEachIndexed { i, budget ->
            key(budget.id) {
                BudgetRow(
                    budget = budget,
                    hint = BudgetHint.of(budget.limit, budget.balance, budget.periodEnd, today),
                    format = format,
                    modifier = Modifier.padding(top = if (i == 0) 0.dp else 14.dp),
                    onClick = { onClick(budget.id) }
                )
            }
        }
    }
}

private data class BarColors(val track: Color, val bar: Color, val text: Color)

@Composable
private fun barColors(percent: Float): BarColors = when {
    percent > 1f -> BarColors(Color(0xFFFEE2E2), Color(0xFFDC2626), Color(0xFFB91C1C))
    percent >= 0.7f -> BarColors(Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFFB45309))
    else -> BarColors(
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun BudgetRow(
    budget: BudgetUiModel,
    hint: BudgetHint,
    format: (BigDecimal) -> String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = barColors(budget.percent)
    Column(modifier.fillMaxWidth().clickable(onClick = onClick).testTag("dashboard-budget")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = budget.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${(budget.percent * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }
        Box(
            Modifier
                .padding(vertical = 8.dp)
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.track)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(budget.percent.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.bar)
            )
        }
        val caption = when (hint) {
            is BudgetHint.Overspent -> stringResource(
                Res.string.dashboard_budget_overspent,
                format(hint.amount)
            )

            is BudgetHint.Remaining -> hint.days?.let {
                stringResource(
                    Res.string.dashboard_budget_left_days,
                    format(hint.amount),
                    pluralStringResource(Res.plurals.dashboard_days, it, it)
                )
            } ?: stringResource(Res.string.dashboard_budget_left, format(hint.amount))
        }
        Text(
            modifier = Modifier.testTag("dashboard-budget-caption"),
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (hint is BudgetHint.Overspent) FontWeight.SemiBold else null,
            color = if (hint is BudgetHint.Overspent) colors.text else MaterialTheme.colorScheme.onSurfaceVariant
        )
        val perDay = (hint as? BudgetHint.Remaining)?.perDay
        if (perDay != null) {
            Text(
                modifier = Modifier.padding(top = 2.dp).testTag("dashboard-budget-per-day"),
                text = stringResource(Res.string.dashboard_budget_per_day, format(perDay)),
                style = MaterialTheme.typography.bodySmall,
                color = customColors.dashboardAmountPositiveColor
            )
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
