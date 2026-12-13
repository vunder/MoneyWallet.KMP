package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_period_day
import moneywallet.composeapp.generated.resources.dashboard_period_month
import moneywallet.composeapp.generated.resources.dashboard_period_week
import moneywallet.composeapp.generated.resources.dashboard_period_year
import moneywallet.composeapp.generated.resources.dashboard_savings_rate
import moneywallet.composeapp.generated.resources.review_week_text
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.SavingsRate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.kpi
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.cards.ExpenseCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.cards.IncomeCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.cards.TotalCard
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

/** KPI header: period selector, total, income/expense of the selected period and savings rate. */
@Composable
fun CardsContent(
    state: State<DashboardValuesState>,
    period: DashboardPeriod,
    onPeriodChange: (DashboardPeriod) -> Unit,
    format: (BigDecimal) -> String,
    onCardClick: (ReviewType) -> Unit
) {
    val animatedTargets = rememberAnimatedTargets()
    KpiHeader(
        state = state.value,
        period = period,
        onPeriodChange = onPeriodChange,
        format = format,
        onCardClick = onCardClick,
        animatedTargets = animatedTargets
    )
}

@Composable
private fun KpiHeader(
    state: DashboardValuesState,
    period: DashboardPeriod,
    onPeriodChange: (DashboardPeriod) -> Unit,
    format: (BigDecimal) -> String,
    onCardClick: (ReviewType) -> Unit,
    animatedTargets: AnimatedTargets
) {
    val kpi = remember(state, period) { state.kpi(period) }
    Column(Modifier.fillMaxWidth()) {
        PeriodSelector(period = period, onPeriodChange = onPeriodChange)

        val t by animateBigDecimal(kpi.total, "total", animatedTargets)
        TotalCard(
            modifier = Modifier.padding(8.dp),
            value = { format(t) },
            onClick = { onCardClick(ReviewType.Total) }
        )

        val title = when (period) {
            DashboardPeriod.DAY -> state.dailyTitle
            DashboardPeriod.WEEK -> stringResource(Res.string.review_week_text, state.weekNumber)
            DashboardPeriod.MONTH -> state.monthTitle
            DashboardPeriod.YEAR -> state.yearlyTitle
        }
        Row(Modifier.fillMaxWidth()) {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            val i by animateBigDecimal(kpi.income, "income", animatedTargets)
            IncomeCard(
                modifier = cardModifier,
                title = title,
                value = { format(i) },
                onClick = { onCardClick(period.incomeReview()) }
            )
            val e by animateBigDecimal(kpi.expense, "expense", animatedTargets)
            ExpenseCard(
                modifier = cardModifier,
                title = title,
                value = { format(e) },
                onClick = { onCardClick(period.expenseReview()) }
            )
        }

        kpi.savingsRate?.let { rate ->
            Text(
                modifier = Modifier
                    .testTag("savings-rate")
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                text = stringResource(Res.string.dashboard_savings_rate, SavingsRate.format(rate)),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
                color = if (rate < 0) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun PeriodSelector(period: DashboardPeriod, onPeriodChange: (DashboardPeriod) -> Unit) {
    val entries = DashboardPeriod.entries
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .testTag("dashboard-period")
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        entries.forEachIndexed { index, item ->
            SegmentedButton(
                modifier = Modifier.testTag("dashboard-period-${item.name}"),
                selected = item == period,
                onClick = { onPeriodChange(item) },
                shape = SegmentedButtonDefaults.itemShape(index, entries.size),
                label = { Text(stringResource(item.label())) }
            )
        }
    }
}

private fun DashboardPeriod.label() = when (this) {
    DashboardPeriod.DAY -> Res.string.dashboard_period_day
    DashboardPeriod.WEEK -> Res.string.dashboard_period_week
    DashboardPeriod.MONTH -> Res.string.dashboard_period_month
    DashboardPeriod.YEAR -> Res.string.dashboard_period_year
}

private fun DashboardPeriod.incomeReview() = when (this) {
    DashboardPeriod.DAY -> ReviewType.DayIncome
    DashboardPeriod.WEEK -> ReviewType.WeekIncome
    DashboardPeriod.MONTH -> ReviewType.MonthIncome
    DashboardPeriod.YEAR -> ReviewType.YearIncome
}

private fun DashboardPeriod.expenseReview() = when (this) {
    DashboardPeriod.DAY -> ReviewType.DayExpense
    DashboardPeriod.WEEK -> ReviewType.WeekExpense
    DashboardPeriod.MONTH -> ReviewType.MonthExpense
    DashboardPeriod.YEAR -> ReviewType.YearExpense
}

@Preview
@Composable
private fun PreviewKpiHeader() {
    AppTheme {
        KpiHeader(
            state = DashboardValuesState.Empty,
            period = DashboardPeriod.MONTH,
            onPeriodChange = {},
            format = { "$$it" },
            onCardClick = {},
            animatedTargets = rememberAnimatedTargets()
        )
    }
}
