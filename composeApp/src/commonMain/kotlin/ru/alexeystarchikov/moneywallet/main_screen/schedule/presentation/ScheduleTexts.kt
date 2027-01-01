package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_tomorrow
import moneywallet.composeapp.generated.resources.recurring_template_every_day
import moneywallet.composeapp.generated.resources.recurring_template_every_day_of_month
import moneywallet.composeapp.generated.resources.recurring_template_every_day_of_week
import moneywallet.composeapp.generated.resources.recurring_template_every_day_of_year
import moneywallet.composeapp.generated.resources.recurring_template_once
import moneywallet.composeapp.generated.resources.schedule_days_late
import moneywallet.composeapp.generated.resources.schedule_every_n_days
import moneywallet.composeapp.generated.resources.schedule_every_n_months
import moneywallet.composeapp.generated.resources.schedule_every_n_weeks
import moneywallet.composeapp.generated.resources.schedule_in_days
import moneywallet.composeapp.generated.resources.schedule_rule_first_business_day
import moneywallet.composeapp.generated.resources.schedule_rule_last_business_day
import moneywallet.composeapp.generated.resources.schedule_rule_last_day
import moneywallet.composeapp.generated.resources.schedule_rule_weekday_first
import moneywallet.composeapp.generated.resources.schedule_rule_weekday_fourth
import moneywallet.composeapp.generated.resources.schedule_rule_weekday_last
import moneywallet.composeapp.generated.resources.schedule_rule_weekday_second
import moneywallet.composeapp.generated.resources.schedule_rule_weekday_third
import moneywallet.composeapp.generated.resources.schedule_transfer
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import moneywallet.transactions_kit.generated.resources.has_splits_text
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

/** Category, or accounts of a transfer from the source to the destination; the receiver or the account without a category */
@Composable
internal fun ScheduleUiModel.title(): String = when {
    amount is Amount.TransferAmount -> transferAccounts(amount)
    !categoryName.isNullOrBlank() -> categoryName
    !receiverName.isNullOrBlank() -> receiverName
    hasSplits -> splitsText()
    else -> accountName.orEmpty()
}

private fun ScheduleUiModel.transferAccounts(amount: Amount.TransferAmount): String {
    val (from, to) = if (amount.isIncome) otherAccountName to accountName else accountName to otherAccountName
    return "${from.orEmpty()} → ${to.orEmpty()}"
}

/** Receiver when it is not in the title already, or a mark of a transfer */
@Composable
internal fun ScheduleUiModel.receiverText(): String? = when {
    amount is Amount.TransferAmount -> stringResource(Res.string.schedule_transfer)
    categoryName.isNullOrBlank() -> null
    else -> receiverName?.ifBlank { null }
}

/** Account that is not in the title already */
@Composable
internal fun ScheduleUiModel.accountText(): String? =
    accountName.takeIf { amount !is Amount.TransferAmount && it != title() }?.ifBlank { null }

@Composable
internal fun ScheduleUiModel.projectText(): String? =
    if (hasSplits) splitsText() else projectName?.ifBlank { null }

@Composable
private fun splitsText() =
    stringResource(moneywallet.transactions_kit.generated.resources.Res.string.has_splits_text)

internal val Amount.color: Color
    @Composable get() = when (this) {
        is Amount.IncomeAmount -> customColors.dashboardAmountPositiveColor
        is Amount.ExpenseAmount -> customColors.dashboardAmountNegativeColor
        is Amount.TransferAmount -> customColors.dashboardAmountTransferColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

/** How often the schedule repeats */
@Composable
internal fun ScheduleUiModel.repeatRule(): String = repeatRule(type, repeatPeriod)

/** [repeatPeriod] is a number, or an encoded weekday for the types that repeat on weekdays */
@Composable
internal fun repeatRule(type: ScheduleType, repeatPeriod: Int?): String {
    val period = repeatPeriod ?: 1
    return when (type) {
        ScheduleType.None -> ""
        ScheduleType.Once -> stringResource(Res.string.recurring_template_once)
        ScheduleType.EveryDay -> stringResource(Res.string.recurring_template_every_day)
        ScheduleType.EveryNDays ->
            if (period == 1) stringResource(Res.string.recurring_template_every_day)
            else pluralStringResource(Res.plurals.schedule_every_n_days, period, period)
        ScheduleType.EveryWeek -> stringResource(Res.string.recurring_template_every_day_of_week)
        ScheduleType.EveryNWeeks ->
            if (period == 1) stringResource(Res.string.recurring_template_every_day_of_week)
            else pluralStringResource(Res.plurals.schedule_every_n_weeks, period, period)
        ScheduleType.EveryMonth, ScheduleType.AccountInterest ->
            stringResource(Res.string.recurring_template_every_day_of_month)
        ScheduleType.EveryNMonths ->
            if (period == 1) stringResource(Res.string.recurring_template_every_day_of_month)
            else pluralStringResource(Res.plurals.schedule_every_n_months, period, period)
        ScheduleType.LastDayOfEveryMonth -> stringResource(Res.string.schedule_rule_last_day)
        ScheduleType.EveryYear -> stringResource(Res.string.recurring_template_every_day_of_year)
        ScheduleType.EveryDaysOfWeek -> daysOfWeek(repeatPeriod)
        ScheduleType.EverySomeDayOfWeekOfMonth -> weekdayOfMonth(repeatPeriod ?: 0)
        ScheduleType.EveryFirstBankingDayOfMonth -> stringResource(Res.string.schedule_rule_first_business_day)
        ScheduleType.EveryLastBankingDayOfMonth -> stringResource(Res.string.schedule_rule_last_business_day)
    }
}

/** [mask]: bit 0 is Sunday, bit 6 is Saturday; every day without a mask */
@Composable
private fun daysOfWeek(mask: Int?): String {
    val names = currentPlatform.getShortWeekNames()
    val days = (1..7).filter { mask == null || mask and (1 shl (it % 7)) != 0 }
    return if (days.size == 7) stringResource(Res.string.recurring_template_every_day)
    else days.joinToString { names[it - 1] }
}

/** [period]: the weekday in the low byte, 0 is Sunday; the index of its occurrence in the next one (ADR 0005) */
@Composable
private fun weekdayOfMonth(period: Int): String {
    val day = currentPlatform.getShortWeekNames()[((period and 0xff) + 6) % 7]
    return stringResource(
        when (period shr 8 and 0xff) {
            0 -> Res.string.schedule_rule_weekday_first
            1 -> Res.string.schedule_rule_weekday_second
            2 -> Res.string.schedule_rule_weekday_third
            3 -> Res.string.schedule_rule_weekday_fourth
            else -> Res.string.schedule_rule_weekday_last
        },
        day
    )
}

@Composable
internal fun daysLateText(date: LocalDate, today: LocalDate): String {
    val days = date.daysUntil(today)
    return pluralStringResource(Res.plurals.schedule_days_late, days, days)
}

/** When [date] is, counted from [today] */
@Composable
internal fun relativeDateText(date: LocalDate, today: LocalDate): String {
    val days = today.daysUntil(date)
    return when {
        days < 0 -> daysLateText(date, today)
        days == 0 -> stringResource(Res.string.notifications_schedule_reminder_today)
        days == 1 -> stringResource(Res.string.notifications_schedule_reminder_tomorrow)
        else -> pluralStringResource(Res.plurals.schedule_in_days, days, days)
    }
}
