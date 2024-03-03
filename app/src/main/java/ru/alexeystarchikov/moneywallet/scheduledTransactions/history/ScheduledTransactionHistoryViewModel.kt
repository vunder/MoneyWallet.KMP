package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.DataUiModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import java.text.DateFormat
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ScheduledTransactionHistoryViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _scheduleIdFlow = MutableStateFlow(emptyGuid())

    @OptIn(ExperimentalCoroutinesApi::class)
    val history
        get() = _scheduleIdFlow
            .filter { it.isNotEmpty() }
            .flatMapLatest { database.historyScheduledTransactionDao.getHistory(it) }
            .map { list ->
                list
                    .mapIndexed { index, item ->
                        val prevItem =
                            if (item.schedule.editMode == ScheduleEditHistory.EditAndExecute) {
                                // Skip all items before current EditAndExecute, including itself
                                // Then skip all EditAndExecute items since they do not have any changes in current schedule
                                list.drop(index + 1)
                                    .dropWhile { it.schedule.editMode == ScheduleEditHistory.EditAndExecute }
                                    .firstOrNull()
                            } else {
                                if (index < (list.size - 1))
                                    list[index + 1]
                                else
                                    null
                            }
                        item to prevItem
                    }
                    .map { HistoryDataModel(it.first, it.second) }
            }

    val uiData
        get() = history
            .map { list ->
                val dateTimeFormatter = DateFormat.getDateTimeInstance()
                val dateFormatter = DateFormat.getDateInstance()
                list.map {
                    DataUiModel(
                        it.current.toUiModel(dateFormatter, dateTimeFormatter, memoProcessor),
                        it.previous?.toUiModel(dateFormatter, dateTimeFormatter, memoProcessor)
                    )
                }
            }

    fun setScheduleId(id: UUID) = _scheduleIdFlow.update { id }

    private fun ScheduleHistoryDetails.toUiModel(
        dateFormat: DateFormat,
        dateTimeFormat: DateFormat,
        memoProcessor: MemoProcessor
    ): HistoryItemModel =
        HistoryItemModel(
            id = schedule.id,
            editMode = schedule.editMode,
            processingDateText = dateTimeFormat.format(schedule.processingDate!!),
            receiverName = receiver?.name,
            accountName = account.name,
            amountText = currency.amountToText(schedule.amount),
            categoryName = category?.name,
            projectName = project?.name,
            memo = memoProcessor.processTemplates(schedule.memo, schedule.nextPayDate),
            hasSplits = hasSplits,
            otherAccountName = otherAccount?.name,
            type = schedule.type,
            repeatPeriod = schedule.repeatPeriod,
            repeatCount = schedule.repeatCount,
            nextPayDate = schedule.nextPayDate,
            nextPayDateText = dateFormat.format(schedule.nextPayDate),
            payedCount = schedule.payedCount,
            dateText = dateTimeFormat.format(schedule.date),
            isConfirmed = schedule.isConfirmed,
            number = schedule.number,
            contact = schedule.contact,
            isWorkingDaysOnly = schedule.isWorkingDaysOnly,
            isExecuteAutomatically = schedule.isExecuteAutomatically,
            isGenerateNumber = schedule.isGenerateNumber,
            isTransfer = schedule.otherId != null,
            amount = schedule.amount
        )
}
