package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType

enum class ScheduleField {
    Date,
    Category,
    Project,
    Splits,
    Receiver,
    Account,
    Amount,
    Confirmed,
    Number,
    Memo,
    Contact,
    OtherAccount,
    Repeat,
    RepeatCount,
    WorkingDaysOnly,
    ExecuteAutomatically,
    GenerateNumber,
    NextDate,
    Tags
}

sealed interface ChangeValue {
    data class Text(val text: String) : ChangeValue
    data class Flag(val isOn: Boolean) : ChangeValue
    data class Repeat(val type: ScheduleType, val period: Int?) : ChangeValue
}

/** [oldValue] is null for an added value, [newValue] for a removed one. */
data class ScheduleChange(
    val field: ScheduleField,
    val oldValue: ChangeValue?,
    val newValue: ChangeValue?
)

/**
 * Fields are compared with [previous], the last create or edit; nothing to compare without it.
 * The memo is compared as entered, as its templates expand to another text in each entry.
 * The next date is compared with [HistoryItemModel.plannedDateText], as executions and postpones move it between edits.
 */
fun HistoryItemModel.changesSince(previous: HistoryItemModel?): List<ScheduleChange> = buildList {
    fun compare(field: ScheduleField, old: ChangeValue?, new: ChangeValue?) {
        if (old != new) add(ScheduleChange(field, old, new))
    }

    fun compare(field: ScheduleField, old: String?, new: String?) =
        compare(field, old?.ifBlank { null }?.let(ChangeValue::Text), new?.ifBlank { null }?.let(ChangeValue::Text))

    fun compare(field: ScheduleField, old: Boolean, new: Boolean) =
        compare(field, ChangeValue.Flag(old), ChangeValue.Flag(new))


    val current = this@changesSince
    if (previous != null) {
        compare(ScheduleField.Date, previous.dateText, current.dateText)
        compare(ScheduleField.Category, previous.categoryName, current.categoryName)
        compare(ScheduleField.Project, previous.projectName, current.projectName)
        compare(ScheduleField.Splits, previous.hasSplits, current.hasSplits)
        compare(ScheduleField.Receiver, previous.receiverName, current.receiverName)
        compare(ScheduleField.Account, previous.accountName, current.accountName)
        compare(ScheduleField.Amount, previous.amount.text, current.amount.text)
        compare(ScheduleField.Confirmed, previous.isConfirmed, current.isConfirmed)
        compare(ScheduleField.Number, previous.number, current.number)
        compare(ScheduleField.Memo, previous.memo, current.memo)
        compare(ScheduleField.Contact, previous.contact, current.contact)
        compare(ScheduleField.OtherAccount, previous.otherAccountName, current.otherAccountName)
        compare(ScheduleField.Repeat, previous.repeat, current.repeat)
        compare(ScheduleField.RepeatCount, previous.repeatCount?.toString(), current.repeatCount?.toString())
        compare(ScheduleField.WorkingDaysOnly, previous.isWorkingDaysOnly, current.isWorkingDaysOnly)
        compare(
            ScheduleField.ExecuteAutomatically,
            previous.isExecuteAutomatically,
            current.isExecuteAutomatically
        )
        compare(ScheduleField.GenerateNumber, previous.isGenerateNumber, current.isGenerateNumber)
    }
    if (current.editMode == ScheduleEditHistory.Edit && current.plannedDateText != null)
        compare(ScheduleField.NextDate, current.plannedDateText, current.nextPayDateText)
    if (previous != null && previous.tags.toSet() != current.tags.toSet())
        compare(ScheduleField.Tags, previous.tags.joinToString(), current.tags.joinToString())
}

/** The same rule has one form: every 1 month is every month, and the period is left out when the type does not use it. */
private val HistoryItemModel.repeat: ChangeValue.Repeat
    get() {
        val isEveryOne = (repeatPeriod ?: 1) == 1
        return when (type) {
            ScheduleType.EveryNDays if isEveryOne -> ChangeValue.Repeat(ScheduleType.EveryDay, null)
            ScheduleType.EveryNWeeks if isEveryOne -> ChangeValue.Repeat(ScheduleType.EveryWeek, null)
            ScheduleType.EveryNMonths if isEveryOne -> ChangeValue.Repeat(ScheduleType.EveryMonth, null)
            ScheduleType.EveryNDays, ScheduleType.EveryNWeeks, ScheduleType.EveryNMonths,
            ScheduleType.EveryDaysOfWeek, ScheduleType.EverySomeDayOfWeekOfMonth ->
                ChangeValue.Repeat(type, repeatPeriod)
            else -> ChangeValue.Repeat(type, null)
        }
    }
