package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.calendar_day_months
import moneywallet.composeapp.generated.resources.calendar_day_total
import moneywallet.composeapp.generated.resources.calendar_no_payments
import moneywallet.composeapp.generated.resources.calendar_payments
import moneywallet.composeapp.generated.resources.calendar_planned
import moneywallet.composeapp.generated.resources.dashboard_overdue
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today
import moneywallet.composeapp.generated.resources.schedule_transfer
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarDayUiModel
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

internal fun YearMonth.title(): String = "${currentPlatform.getMonthNames()[month.number - 1]} $year"

/** Names of months differ after a day in some languages */
@Composable
private fun LocalDate.text(today: LocalDate): String {
    val name = stringArrayResource(Res.array.calendar_day_months).getOrElse(month.number - 1) { "" }
    return listOfNotNull("$day $name", year.takeIf { it != today.year }).joinToString(" ")
}

@Composable
internal fun LocalDate.title(today: LocalDate): String = listOfNotNull(
    if (this == today) stringResource(Res.string.notifications_schedule_reminder_today) else null,
    text(today)
).joinToString()

/** What screen readers say about a day: the date, the number of payments, the total and the marks */
@Composable
internal fun dayDescription(date: LocalDate, today: LocalDate, day: CalendarDayUiModel?): String = listOfNotNull(
    date.title(today),
    if (day == null) stringResource(Res.string.calendar_no_payments)
    else pluralStringResource(Res.plurals.calendar_payments, day.paymentCount, day.paymentCount),
    day?.let { it.total?.let { total -> stringResource(Res.string.calendar_day_total, total) } ?: stringResource(Res.string.schedule_transfer) },
    when {
        day == null || day.planned.isEmpty() -> null
        day.hasOverdue -> stringResource(Res.string.dashboard_overdue)
        else -> stringResource(Res.string.calendar_planned)
    }
).joinToString()

@Composable
internal fun amountColor(sign: Int): Color = when {
    sign > 0 -> customColors.dashboardAmountPositiveColor
    sign < 0 -> customColors.dashboardAmountNegativeColor
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
