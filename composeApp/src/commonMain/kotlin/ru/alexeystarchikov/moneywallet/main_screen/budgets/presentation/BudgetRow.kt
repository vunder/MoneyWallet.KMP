package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_upcoming
import moneywallet.composeapp.generated.resources.dashboard_budget_left
import moneywallet.composeapp.generated.resources.dashboard_budget_overspent
import moneywallet.composeapp.generated.resources.dashboard_budget_per_day
import moneywallet.composeapp.generated.resources.dashboard_day_today_label
import moneywallet.composeapp.generated.resources.dashboard_days
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetBar
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetHint
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

private val BarHeight = 8.dp
private val MarkerOverhang = 4.dp

private data class BarColors(val track: Color, val bar: Color, val text: Color)

@Composable
private fun barColors(status: BudgetBar.Status): BarColors = when (status) {
    // The bar is always full here: the part over the limit is drawn with the text color
    BudgetBar.Status.Overspent -> BarColors(
        customColors.budgetOverspentColor,
        customColors.budgetOverspentColor,
        customColors.budgetOverspentTextColor
    )

    BudgetBar.Status.Warning -> BarColors(
        customColors.budgetWarningTrackColor,
        customColors.budgetWarningColor,
        customColors.budgetWarningTextColor
    )

    BudgetBar.Status.Normal -> BarColors(
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.onSurface
    )
}

/** Budget progress shared by the Budgets list and the dashboard widget (#201) */
@Composable
internal fun BudgetRow(
    budget: BudgetUiModel,
    today: LocalDate,
    format: (BigDecimal) -> String,
    modifier: Modifier = Modifier,
    showPeriod: Boolean = false,
    showTodayLabel: Boolean = false
) {
    val bar = remember(budget, today) {
        BudgetBar.of(budget.percent, budget.periodStart, budget.periodEnd, today)
    }
    // Days left and amount per day are counted from today, so they make no sense before the period starts
    val hint = remember(budget, today) {
        BudgetHint.of(budget.limit, budget.balance, budget.periodEnd.takeUnless { budget.isUpcoming }, today)
    }
    val colors = barColors(bar.status)

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = budget.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                modifier = Modifier.padding(start = 8.dp),
                text = "${(budget.percent * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }
        if (showPeriod) {
            Text(
                text = if (budget.isUpcoming)
                    "${stringResource(Res.string.budget_upcoming)} · ${budget.period}"
                else
                    budget.period,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ProgressBar(bar, colors, Modifier.padding(vertical = 4.dp))
        if (showTodayLabel && bar.today != null) {
            Text(
                modifier = Modifier.centerAt(bar.today).testTag("budget-today-label"),
                text = stringResource(Res.string.dashboard_day_today_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                modifier = Modifier.weight(1f).alignByBaseline().testTag("budget-caption"),
                text = caption(hint, format),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (hint is BudgetHint.Overspent)
                    customColors.budgetOverspentTextColor
                else
                    MaterialTheme.colorScheme.onSurface
            )
            Text(
                modifier = Modifier.alignByBaseline().testTag("budget-spent"),
                text = "${format(spent(budget))} / ${format(budget.limit.abs())}",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val days = daysText(hint, format)
        if (days != null) {
            Text(
                modifier = Modifier.padding(top = 2.dp).testTag("budget-days"),
                text = days,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The budget whose today marker gets the label: the first one that has the marker */
internal fun firstBudgetWithToday(budgets: List<BudgetUiModel>, today: LocalDate): Uuid? = budgets.firstOrNull {
    BudgetBar.of(it.percent, it.periodStart, it.periodEnd, today).today != null
}?.id

/** Spending is stored as a negative balance; a positive one (refunds exceed spending) means nothing is spent */
private fun spent(budget: BudgetUiModel): BigDecimal =
    if (budget.balance < BigDecimal.ZERO) budget.balance.abs() else BigDecimal.ZERO

@Composable
private fun caption(hint: BudgetHint, format: (BigDecimal) -> String): String = stringResource(
    when (hint) {
        is BudgetHint.Overspent -> Res.string.dashboard_budget_overspent
        is BudgetHint.Remaining -> Res.string.dashboard_budget_left
    },
    format(hint.amount)
)

/** "12 days · you can spend 24/day"; null when the period is open-ended or not running */
@Composable
private fun daysText(hint: BudgetHint, format: (BigDecimal) -> String): String? {
    val days = hint.days ?: return null
    val daysLeft = pluralStringResource(Res.plurals.dashboard_days, days, days)
    val perDay = (hint as? BudgetHint.Remaining)?.perDay ?: return daysLeft
    return "$daysLeft · ${stringResource(Res.string.dashboard_budget_per_day, format(perDay))}"
}

@Composable
private fun ProgressBar(bar: BudgetBar, colors: BarColors, modifier: Modifier = Modifier) {
    val markerColor = MaterialTheme.colorScheme.onSurface
    val gapColor = MaterialTheme.colorScheme.surfaceContainerLowest
    Canvas(modifier.fillMaxWidth().height(BarHeight + MarkerOverhang * 2)) {
        val top = MarkerOverhang.toPx()
        val barHeight = BarHeight.toPx()
        val radius = CornerRadius(barHeight / 2)

        drawRoundRect(colors.track, Offset(0f, top), Size(size.width, barHeight), radius)
        drawRoundRect(colors.bar, Offset(0f, top), Size(size.width * bar.fill, barHeight), radius)

        if (bar.limit != null) {
            val limitX = size.width * bar.limit
            val gap = 3.dp.toPx()
            drawRoundRect(colors.text, Offset(limitX, top), Size(size.width - limitX, barHeight), radius)
            drawRect(gapColor, Offset(limitX - gap / 2, top), Size(gap, barHeight))
        }
        if (bar.today != null) {
            val width = 2.dp.toPx()
            val outline = 1.dp.toPx()
            val x = (size.width * bar.today - width / 2).coerceIn(0f, size.width - width)
            drawRect(gapColor, Offset(x - outline, 0f), Size(width + outline * 2, size.height))
            drawRect(markerColor, Offset(x, 0f), Size(width, size.height))
        }
    }
}

/** Centers the content horizontally at [fraction] of the available width, keeping it inside */
private fun Modifier.centerAt(fraction: Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val x = (constraints.maxWidth * fraction - placeable.width / 2f).roundToInt()
        .coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
    layout(constraints.maxWidth, placeable.height) { placeable.place(x, 0) }
}

@Preview
@Composable
private fun PreviewBudgetRow() {
    AppTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(6306 to 15000, 1580 to 2000, 3100 to 2440).forEachIndexed { i, (spent, limit) ->
                BudgetRow(
                    budget = BudgetUiModel.Empty.copy(
                        id = Uuid.random(),
                        name = "Budget $i",
                        period = "01.06 - 30.06",
                        percent = spent.toFloat() / limit,
                        limit = BigDecimal.fromInt(limit),
                        balance = BigDecimal.fromInt(-spent),
                        periodStart = LocalDateTime(2026, 6, 1, 0, 0),
                        periodEnd = LocalDateTime(2026, 7, 1, 0, 0)
                    ),
                    today = LocalDate(2026, 6, 19),
                    format = { "${it.toPlainString()} Kč" },
                    showPeriod = true,
                    showTodayLabel = i == 0
                )
            }
        }
    }
}
