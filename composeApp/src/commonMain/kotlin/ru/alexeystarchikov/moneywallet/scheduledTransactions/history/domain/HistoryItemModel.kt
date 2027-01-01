package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import androidx.compose.runtime.Stable
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.helpers.isLastOccurrence
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType

@Stable
data class HistoryItemModel(
    val id: String,
    val editMode: ScheduleEditHistory,
    /** When it happened, without the year: rows are grouped by [year]. */
    val processingDateText: String,
    val year: Int,
    val receiverName: String?,
    val accountName: String,
    val amount: Amount,
    val categoryName: String?,
    val projectName: String?,
    /** As stored, with its templates not expanded */
    val memo: String?,
    val hasSplits: Boolean,
    val otherAccountName: String?,
    val type: ScheduleType,
    val repeatPeriod: Int?,
    val repeatCount: Int?,
    val nextPayDateText: String,
    /** Date this entry was due by the preceding one; null for the first entry. */
    val plannedDateText: String? = null,
    /** [plannedDateText], without the year when it is [year] */
    val dueText: String? = null,
    /** Next date before this entry, earlier postpones included, without the year when it is [year] */
    val postponedFromText: String? = null,
    /** [nextPayDateText], without the year when it is [year] */
    val postponedToText: String = nextPayDateText,
    val payedCount: Int,
    val dateText: String = "",
    val isConfirmed: Boolean = false,
    val number: String? = null,
    val contact: String? = null,
    val isWorkingDaysOnly: Boolean = false,
    val isExecuteAutomatically: Boolean = false,
    val isGenerateNumber: Boolean = false,
    val tags: List<String> = emptyList(),
    val hasTransaction: Boolean = false,
    /** It had a transaction, which does not exist any more */
    val isTransactionDeleted: Boolean = false
) {
    /** The next pay date shown by this entry is the series' last occurrence. */
    val isLastOccurrence: Boolean get() = isLastOccurrence(type, repeatCount, payedCount)

    /** Nothing is left to pay after this entry, so its next pay date means nothing. */
    val isSeriesFinished: Boolean get() = isNothingToExecute(type, repeatCount, payedCount)
}
