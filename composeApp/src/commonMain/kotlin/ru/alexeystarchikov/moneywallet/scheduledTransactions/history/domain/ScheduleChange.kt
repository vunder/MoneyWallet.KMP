package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory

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
    Type,
    RepeatPeriod,
    RepeatCount,
    WorkingDaysOnly,
    ExecuteAutomatically,
    GenerateNumber,
    NextDate,
    Tags
}

/** [oldValue] is null for an added value, [newValue] for a removed one. */
data class ScheduleChange(
    val field: ScheduleField,
    val oldValue: String?,
    val newValue: String?
)

/**
 * Fields are compared with [previous], the last create or edit; nothing to compare without it.
 * The memo is compared as entered, as its templates expand to another text in each entry.
 * The next date is compared with [HistoryItemModel.plannedDateText], as executions and postpones move it between edits.
 */
fun HistoryItemModel.changesSince(previous: HistoryItemModel?): List<ScheduleChange> = buildList {
    fun compare(field: ScheduleField, old: Any?, new: Any?) {
        val oldText = old?.toString()?.ifBlank { null }
        val newText = new?.toString()?.ifBlank { null }
        if (oldText != newText) add(ScheduleChange(field, oldText, newText))
    }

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
        compare(ScheduleField.Memo, previous.memoTemplate, current.memoTemplate)
        compare(ScheduleField.Contact, previous.contact, current.contact)
        compare(ScheduleField.OtherAccount, previous.otherAccountName, current.otherAccountName)
        compare(ScheduleField.Type, previous.type, current.type)
        compare(ScheduleField.RepeatPeriod, previous.repeatPeriod, current.repeatPeriod)
        compare(ScheduleField.RepeatCount, previous.repeatCount, current.repeatCount)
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
