package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.AmountText
import moneywallet.composeapp.generated.resources.CategoryText
import moneywallet.composeapp.generated.resources.ContactText
import moneywallet.composeapp.generated.resources.DateText
import moneywallet.composeapp.generated.resources.IsConfirmedText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.NumberText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.category_transfer
import moneywallet.composeapp.generated.resources.recurring_business_days_only
import moneywallet.composeapp.generated.resources.recurring_execute_automatically
import moneywallet.composeapp.generated.resources.recurring_generate_number
import moneywallet.composeapp.generated.resources.recurring_period
import moneywallet.composeapp.generated.resources.recurring_repeat_count
import moneywallet.composeapp.generated.resources.recurring_template
import moneywallet.composeapp.generated.resources.schedule_history_empty_value
import moneywallet.composeapp.generated.resources.schedule_history_planned_date
import moneywallet.composeapp.generated.resources.splits_text
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ScheduleField
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.changesSince

/** One line per change, e.g. "Memo: (empty)->Family plan". */
@Composable
fun buildChangelog(item: HistoryItemModel, prevItem: HistoryItemModel?): String {
    val empty = stringResource(Res.string.schedule_history_empty_value)
    return item.changesSince(prevItem)
        .map { change -> change.field.format("${change.oldValue ?: empty}->${change.newValue ?: empty}") }
        .joinToString("\n")
}

@Composable
private fun ScheduleField.format(values: String): String = when (this) {
    ScheduleField.Date -> "${stringResource(Res.string.DateText)}: $values"
    ScheduleField.Category -> "${stringResource(Res.string.CategoryText)}: $values"
    ScheduleField.Project -> "${stringResource(Res.string.ProjectText)}: $values"
    ScheduleField.Splits -> "${stringResource(Res.string.splits_text)}: $values"
    ScheduleField.Receiver -> "${stringResource(Res.string.ReceiverText)}: $values"
    ScheduleField.Account -> "${stringResource(Res.string.AccountText)}: $values"
    ScheduleField.Amount -> "${stringResource(Res.string.AmountText)}: $values"
    ScheduleField.Confirmed -> "${stringResource(Res.string.IsConfirmedText)}: $values"
    ScheduleField.Number -> "${stringResource(Res.string.NumberText)}: $values"
    ScheduleField.Memo -> "${stringResource(Res.string.MemoText)}: $values"
    ScheduleField.Contact -> "${stringResource(Res.string.ContactText)}: $values"
    ScheduleField.OtherAccount -> stringResource(Res.string.category_transfer, values)
    ScheduleField.Type -> "${stringResource(Res.string.recurring_template)}: $values"
    ScheduleField.RepeatPeriod -> "${stringResource(Res.string.recurring_period)}: $values"
    ScheduleField.RepeatCount -> "${stringResource(Res.string.recurring_repeat_count)}: $values"
    ScheduleField.WorkingDaysOnly -> "${stringResource(Res.string.recurring_business_days_only)}: $values"
    ScheduleField.ExecuteAutomatically ->
        "${stringResource(Res.string.recurring_execute_automatically)}: $values"

    ScheduleField.GenerateNumber -> "${stringResource(Res.string.recurring_generate_number)}: $values"
    // The label ends with a colon
    ScheduleField.PlannedDate -> "${stringResource(Res.string.schedule_history_planned_date)} $values"
    ScheduleField.Tags -> "${stringResource(Res.string.transaction_editor_field_tags)}: $values"
}
