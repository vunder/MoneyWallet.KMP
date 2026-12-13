package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_expense
import moneywallet.composeapp.generated.resources.dashboard_income
import moneywallet.composeapp.generated.resources.dashboard_period_day
import moneywallet.composeapp.generated.resources.dashboard_period_day_short
import moneywallet.composeapp.generated.resources.dashboard_period_month
import moneywallet.composeapp.generated.resources.dashboard_period_month_short
import moneywallet.composeapp.generated.resources.dashboard_period_week
import moneywallet.composeapp.generated.resources.dashboard_period_week_short
import moneywallet.composeapp.generated.resources.dashboard_period_year
import moneywallet.composeapp.generated.resources.dashboard_period_year_short
import moneywallet.composeapp.generated.resources.dashboard_savings_rate
import moneywallet.composeapp.generated.resources.review_total_balance
import moneywallet.composeapp.generated.resources.review_week_text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardKpi
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.SavingsRate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.kpi
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration

private const val MINUS = '\u2212'

/**
 * KPI header: period selector, then total balance, income/expense of the selected period and
 * savings rate. Phone: one primary card with tiles; wider windows: a row of four cards.
 */
@Composable
fun KpiHeader(
    state: State<DashboardValuesState>,
    period: DashboardPeriod,
    onPeriodChange: (DashboardPeriod) -> Unit,
    format: (BigDecimal) -> String,
    onCardClick: (ReviewType) -> Unit
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val deviceConfiguration =
        remember(windowSizeClass) { DeviceConfiguration.fromWindowSizeClass(windowSizeClass) }
    // Phone portrait: primary card with tiles; tablets/landscape: one-row primary banner; desktop: four cards.
    val compact = deviceConfiguration == DeviceConfiguration.MOBILE_PORTRAIT
    val wide = deviceConfiguration == DeviceConfiguration.DESKTOP
    // Hoisted above the compact/wide branch so rotation (a branch swap on iOS) keeps it.
    val animatedTargets = rememberAnimatedTargets()
    val values = state.value
    val kpi = remember(values, period) { values.kpi(period) }
    val total by animateBigDecimal(kpi.total, "total", animatedTargets)
    val income by animateBigDecimal(kpi.income, "income", animatedTargets)
    val expense by animateBigDecimal(kpi.expense, "expense", animatedTargets)
    val amounts = KpiAmounts(
        total = format(total),
        income = "+" + format(income.abs()),
        expense = MINUS + format(expense.abs())
    )

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PeriodSelector(
            modifier = Modifier.align(Alignment.End),
            period = period,
            compact = deviceConfiguration == DeviceConfiguration.MOBILE_PORTRAIT,
            onPeriodChange = onPeriodChange
        )
        when {
            compact -> CompactHeader(kpi, amounts, period, onCardClick)
            wide -> WideHeader(kpi, amounts, period, periodTitle(values, period), onCardClick)
            else -> BannerHeader(kpi, amounts, period, onCardClick)
        }
    }
}

private data class KpiAmounts(val total: String, val income: String, val expense: String)

@Composable
private fun periodTitle(state: DashboardValuesState, period: DashboardPeriod) = when (period) {
    DashboardPeriod.DAY -> state.dailyTitle
    DashboardPeriod.WEEK -> stringResource(Res.string.review_week_text, state.weekNumber)
    DashboardPeriod.MONTH -> state.monthTitle
    DashboardPeriod.YEAR -> state.yearlyTitle
}

@Composable
private fun CompactHeader(
    kpi: DashboardKpi,
    amounts: KpiAmounts,
    period: DashboardPeriod,
    onCardClick: (ReviewType) -> Unit
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Card(
        modifier = Modifier.fillMaxWidth().testTag("kpi-header"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = onPrimary
        )
    ) {
        // Card itself is not clickable: balance, income and expense are separate targets.
        Column(Modifier.padding(12.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCardClick(ReviewType.Total) }
                    .padding(4.dp)
            ) {
                Text(
                    text = stringResource(Res.string.review_total_balance),
                    fontSize = 13.sp,
                    color = onPrimary.copy(alpha = .85f)
                )
                Text(
                    modifier = Modifier.padding(top = 4.dp).testTag("kpi-total"),
                    text = amounts.total,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Tile(
                    modifier = Modifier.weight(1f).testTag("kpi-income"),
                    label = stringResource(Res.string.dashboard_income),
                    value = amounts.income,
                    onClick = { onCardClick(period.incomeReview()) }
                )
                Tile(
                    modifier = Modifier.weight(1f).testTag("kpi-expense"),
                    label = stringResource(Res.string.dashboard_expense),
                    value = amounts.expense,
                    onClick = { onCardClick(period.expenseReview()) }
                )
            }
            kpi.savingsRate?.let { rate ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_savings_rate),
                        fontSize = 12.sp,
                        color = onPrimary.copy(alpha = .85f)
                    )
                    SavingsRateText(
                        rate,
                        fontSize = 12,
                        positiveColor = onPrimary,
                        negativeColor = MaterialTheme.colorScheme.errorContainer
                    )
                }
                Box(Modifier.padding(horizontal = 4.dp)) {
                    SavingsBar(rate, color = onPrimary, trackColor = onPrimary.copy(alpha = .25f))
                }
            }
        }
    }
}

@Composable
private fun BannerHeader(
    kpi: DashboardKpi,
    amounts: KpiAmounts,
    period: DashboardPeriod,
    onCardClick: (ReviewType) -> Unit
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Card(
        modifier = Modifier.fillMaxWidth().testTag("kpi-header"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = onPrimary
        )
    ) {
        // Card itself is not clickable: balance, income and expense are separate targets.
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCardClick(ReviewType.Total) }
                    .padding(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.review_total_balance),
                    fontSize = 13.sp,
                    color = onPrimary.copy(alpha = .85f)
                )
                Text(
                    modifier = Modifier.padding(top = 4.dp).testTag("kpi-total"),
                    text = amounts.total,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.padding(start = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BannerStat(
                    modifier = Modifier.testTag("kpi-income").clip(RoundedCornerShape(12.dp)).clickable { onCardClick(period.incomeReview()) }.padding(8.dp),
                    label = stringResource(Res.string.dashboard_income)
                ) { BannerValue(amounts.income, onPrimary) }
                BannerStat(
                    modifier = Modifier.testTag("kpi-expense").clip(RoundedCornerShape(12.dp)).clickable { onCardClick(period.expenseReview()) }.padding(8.dp),
                    label = stringResource(Res.string.dashboard_expense)
                ) { BannerValue(amounts.expense, onPrimary) }
                kpi.savingsRate?.let { rate ->
                    BannerStat(modifier = Modifier.padding(8.dp), label = stringResource(Res.string.dashboard_savings_rate)) {
                        SavingsRateText(
                            rate,
                            fontSize = 20,
                            positiveColor = onPrimary,
                            negativeColor = MaterialTheme.colorScheme.errorContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerStat(modifier: Modifier, label: String, value: @Composable () -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f)
        )
        value()
    }
}

@Composable
private fun BannerValue(value: String, color: Color) {
    Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
}

@Composable
private fun Tile(modifier: Modifier, label: String, value: String, onClick: () -> Unit) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(onPrimary.copy(alpha = .14f))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Text(text = label, fontSize = 12.sp, color = onPrimary.copy(alpha = .85f))
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onPrimary)
    }
}

@Composable
private fun WideHeader(
    kpi: DashboardKpi,
    amounts: KpiAmounts,
    period: DashboardPeriod,
    title: String,
    onCardClick: (ReviewType) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("kpi-header"),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val cardModifier = Modifier.fillMaxHeight()
        Card(
            modifier = cardModifier.weight(1.4f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            onClick = { onCardClick(ReviewType.Total) }
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.review_total_balance),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f)
                )
                Text(
                    modifier = Modifier.padding(top = 6.dp).testTag("kpi-total"),
                    text = amounts.total,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        WideCard(
            modifier = cardModifier.weight(1f).testTag("kpi-income"),
            label = stringResource(Res.string.dashboard_income) + " · " + title,
            onClick = { onCardClick(period.incomeReview()) }
        ) {
            WideValue(amounts.income, customColors.amountPositiveColor)
        }
        WideCard(
            modifier = cardModifier.weight(1f).testTag("kpi-expense"),
            label = stringResource(Res.string.dashboard_expense) + " · " + title,
            onClick = { onCardClick(period.expenseReview()) }
        ) {
            WideValue(amounts.expense, customColors.amountNegativeColor)
        }
        // Keeps four equal slots so the layout doesn't jump when the rate is hidden.
        Box(cardModifier.weight(1f)) {
            kpi.savingsRate?.let { rate ->
                WideCard(
                    modifier = Modifier.fillMaxHeight(),
                    label = stringResource(Res.string.dashboard_savings_rate),
                    onClick = null
                ) {
                    SavingsRateText(
                        rate,
                        fontSize = 24,
                        positiveColor = MaterialTheme.colorScheme.onSurface,
                        negativeColor = MaterialTheme.colorScheme.error
                    )
                    SavingsBar(
                        rate,
                        color = customColors.amountPositiveColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WideCard(
    modifier: Modifier,
    label: String,
    onClick: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    val colors =
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    val shape = RoundedCornerShape(16.dp)
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            content()
        }
    }
    val border =
        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        border = border,
        onClick = onClick
    ) { body() }
    else Card(modifier = modifier, shape = shape, colors = colors, border = border) { body() }
}

@Composable
private fun WideValue(value: String, color: Color) {
    Text(
        modifier = Modifier.padding(top = 6.dp),
        text = value,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1
    )
}

@Composable
private fun SavingsRateText(rate: Int, fontSize: Int, positiveColor: Color, negativeColor: Color) {
    Text(
        modifier = Modifier.testTag("savings-rate"),
        text = SavingsRate.format(rate),
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Bold,
        color = if (rate < 0) negativeColor else positiveColor
    )
}

@Composable
private fun SavingsBar(rate: Int, color: Color, trackColor: Color) {
    LinearProgressIndicator(
        progress = { rate.coerceIn(0, 100) / 100f },
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp),
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

@Composable
private fun PeriodSelector(
    modifier: Modifier,
    period: DashboardPeriod,
    compact: Boolean,
    onPeriodChange: (DashboardPeriod) -> Unit
) {
    Surface(
        modifier = modifier.testTag("dashboard-period"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(Modifier.padding(3.dp)) {
            DashboardPeriod.entries.forEach { item ->
                val selected = item == period
                Text(
                    modifier = Modifier
                        .testTag("dashboard-period-${item.name}")
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .clickable { onPeriodChange(item) }
                        .padding(horizontal = if (compact) 9.dp else 14.dp, vertical = 7.dp),
                    text = stringResource(item.label(compact)),
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun DashboardPeriod.label(short: Boolean): StringResource = when (this) {
    DashboardPeriod.DAY -> if (short) Res.string.dashboard_period_day_short else Res.string.dashboard_period_day
    DashboardPeriod.WEEK -> if (short) Res.string.dashboard_period_week_short else Res.string.dashboard_period_week
    DashboardPeriod.MONTH -> if (short) Res.string.dashboard_period_month_short else Res.string.dashboard_period_month
    DashboardPeriod.YEAR -> if (short) Res.string.dashboard_period_year_short else Res.string.dashboard_period_year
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
private fun PreviewPeriodSelector() {
    AppTheme {
        PeriodSelector(
            modifier = Modifier,
            period = DashboardPeriod.MONTH,
            compact = false,
            onPeriodChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewPeriodSelectorCompact() {
    AppTheme {
        PeriodSelector(
            modifier = Modifier,
            period = DashboardPeriod.MONTH,
            compact = true,
            onPeriodChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewCompactHeader() {
    AppTheme {
        CompactHeader(
            kpi = DashboardValuesState.Empty.kpi(DashboardPeriod.MONTH).copy(savingsRate = 96),
            amounts = KpiAmounts("250 493,55", "+220 872", "\u22127 981,5"),
            period = DashboardPeriod.MONTH,
            onCardClick = {}
        )
    }
}

@Preview(widthDp = 800)
@Composable
private fun PreviewWideHeader() {
    AppTheme {
        WideHeader(
            kpi = DashboardValuesState.Empty.kpi(DashboardPeriod.MONTH).copy(savingsRate = 96),
            amounts = KpiAmounts("250 493,55", "+220 872", "\u22127 981,5"),
            period = DashboardPeriod.MONTH,
            title = "Custom",
            onCardClick = {}
        )
    }
}

@Preview(widthDp = 600)
@Composable
private fun PreviewBannerHeader() {
    AppTheme {
        BannerHeader(
            kpi = DashboardValuesState.Empty.kpi(DashboardPeriod.MONTH).copy(savingsRate = 96),
            amounts = KpiAmounts("250 493,55", "+220 872", "\u22127 981,5"),
            period = DashboardPeriod.MONTH,
            onCardClick = {}
        )
    }
}
