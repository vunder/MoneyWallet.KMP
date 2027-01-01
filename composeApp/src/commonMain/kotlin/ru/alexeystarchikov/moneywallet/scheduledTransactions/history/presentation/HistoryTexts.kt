package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.AmountText
import moneywallet.composeapp.generated.resources.CategoryText
import moneywallet.composeapp.generated.resources.ContactText
import moneywallet.composeapp.generated.resources.IsConfirmedText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.NumberText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.dialog_yes
import moneywallet.composeapp.generated.resources.recurring_business_days_only
import moneywallet.composeapp.generated.resources.recurring_date
import moneywallet.composeapp.generated.resources.recurring_execute_automatically
import moneywallet.composeapp.generated.resources.recurring_generate_number
import moneywallet.composeapp.generated.resources.recurring_repeat_count
import moneywallet.composeapp.generated.resources.schedule_history_due
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_create
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_delete
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_edit
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_execute
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_execute_automatically
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_nothing_to_execute
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_nothing_to_execute_automatically
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_postpone
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_skip
import moneywallet.composeapp.generated.resources.schedule_history_first_payment
import moneywallet.composeapp.generated.resources.schedule_history_next
import moneywallet.composeapp.generated.resources.schedule_history_next_date
import moneywallet.composeapp.generated.resources.schedule_history_no_dates
import moneywallet.composeapp.generated.resources.schedule_history_transaction_deleted
import moneywallet.composeapp.generated.resources.schedule_repeats
import moneywallet.composeapp.generated.resources.schedule_transfer
import moneywallet.composeapp.generated.resources.splits_text
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.repeatRule
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ChangeValue
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ScheduleField

/** What happened, in the past tense */
internal val ScheduleEditHistory.label: StringResource
    get() = when (this) {
        ScheduleEditHistory.Create -> Res.string.schedule_history_edit_type_create
        ScheduleEditHistory.Edit -> Res.string.schedule_history_edit_type_edit
        ScheduleEditHistory.Delete -> Res.string.schedule_history_edit_type_delete
        ScheduleEditHistory.Skip -> Res.string.schedule_history_edit_type_skip
        ScheduleEditHistory.Postpone -> Res.string.schedule_history_edit_type_postpone
        ScheduleEditHistory.Execute -> Res.string.schedule_history_edit_type_execute
        ScheduleEditHistory.EditAndExecute -> Res.string.schedule_history_edit_type_edit_and_execute
        ScheduleEditHistory.ExecuteAutomatically -> Res.string.schedule_history_edit_type_execute_automatically
        ScheduleEditHistory.NothingToExecute -> Res.string.schedule_history_edit_type_nothing_to_execute
        ScheduleEditHistory.NothingToExecuteAutomatically ->
            Res.string.schedule_history_edit_type_nothing_to_execute_automatically
    }

internal val ScheduleEditHistory.isExecution: Boolean
    get() = this == ScheduleEditHistory.Execute ||
        this == ScheduleEditHistory.EditAndExecute ||
        this == ScheduleEditHistory.ExecuteAutomatically

/** The line below the label; null when there is nothing to add. A postpone has its dates instead. */
@Composable
internal fun HistoryItemModel.details(): String? = when (editMode) {
    ScheduleEditHistory.Create -> stringResource(Res.string.schedule_history_first_payment, nextPayDateText)
    ScheduleEditHistory.Skip ->
        if (isSeriesFinished) null else stringResource(Res.string.schedule_history_next, nextPayDateText)
    ScheduleEditHistory.Execute, ScheduleEditHistory.EditAndExecute, ScheduleEditHistory.ExecuteAutomatically ->
        listOfNotNull(
            dueText?.let { stringResource(Res.string.schedule_history_due, it) },
            if (isTransactionDeleted) stringResource(Res.string.schedule_history_transaction_deleted) else null
        ).joinToString(". ").ifEmpty { null }
    ScheduleEditHistory.NothingToExecute, ScheduleEditHistory.NothingToExecuteAutomatically ->
        stringResource(Res.string.schedule_history_no_dates)
    ScheduleEditHistory.Edit, ScheduleEditHistory.Delete, ScheduleEditHistory.Postpone -> null
}

@Composable
internal fun ScheduleField.label(): String = stringResource(
    when (this) {
        ScheduleField.Date -> Res.string.recurring_date
        ScheduleField.Category -> Res.string.CategoryText
        ScheduleField.Project -> Res.string.ProjectText
        ScheduleField.Splits -> Res.string.splits_text
        ScheduleField.Receiver -> Res.string.ReceiverText
        ScheduleField.Account -> Res.string.AccountText
        ScheduleField.Amount -> Res.string.AmountText
        ScheduleField.Confirmed -> Res.string.IsConfirmedText
        ScheduleField.Number -> Res.string.NumberText
        ScheduleField.Memo -> Res.string.MemoText
        ScheduleField.Contact -> Res.string.ContactText
        ScheduleField.OtherAccount -> Res.string.schedule_transfer
        ScheduleField.Repeat -> Res.string.schedule_repeats
        ScheduleField.RepeatCount -> Res.string.recurring_repeat_count
        ScheduleField.WorkingDaysOnly -> Res.string.recurring_business_days_only
        ScheduleField.ExecuteAutomatically -> Res.string.recurring_execute_automatically
        ScheduleField.GenerateNumber -> Res.string.recurring_generate_number
        ScheduleField.NextDate -> Res.string.schedule_history_next_date
        ScheduleField.Tags -> Res.string.transaction_editor_field_tags
    }
    // Some of the labels are written in lower case
).replaceFirstChar { it.titlecase() }

@Composable
internal fun ChangeValue.text(): String = when (this) {
    is ChangeValue.Text -> text
    is ChangeValue.Flag -> stringResource(if (isOn) Res.string.dialog_yes else Res.string.dialog_no)
    is ChangeValue.Repeat -> repeatRule(type, period)
}
