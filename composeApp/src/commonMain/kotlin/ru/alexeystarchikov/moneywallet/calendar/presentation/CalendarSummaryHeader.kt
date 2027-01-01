package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.calendar_net
import moneywallet.composeapp.generated.resources.calendar_planned_amount
import moneywallet.composeapp.generated.resources.calendar_this_month
import moneywallet.composeapp.generated.resources.dashboard_expense
import moneywallet.composeapp.generated.resources.dashboard_income
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarSummary
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

/** Totals of the month; empty amounts keep the place while [summary] is null. [monthTitle]: null for the current month */
@Composable
internal fun CalendarSummaryHeader(summary: CalendarSummary?, monthTitle: String?, modifier: Modifier = Modifier) {
    // Long amounts go to the next line
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Total(
            label = stringResource(Res.string.dashboard_income),
            amount = summary?.income,
            note = summary?.plannedIncome?.let { stringResource(Res.string.calendar_planned_amount, it) },
            color = customColors.dashboardAmountPositiveColor,
            modifier = Modifier.padding(end = 12.dp)
        )
        Total(
            label = stringResource(Res.string.dashboard_expense),
            amount = summary?.expenses,
            note = summary?.plannedExpenses?.let { stringResource(Res.string.calendar_planned_amount, it) },
            color = customColors.dashboardAmountNegativeColor,
            modifier = Modifier.padding(end = 12.dp)
        )
        Total(
            label = stringResource(Res.string.calendar_net),
            amount = summary?.net,
            note = monthTitle ?: stringResource(Res.string.calendar_this_month),
            color = MaterialTheme.colorScheme.onSurface,
            alignment = Alignment.End
        )
    }
}

@Composable
private fun Total(
    label: String,
    amount: String?,
    note: String?,
    color: Color,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = alignment) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = amount.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = note.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
