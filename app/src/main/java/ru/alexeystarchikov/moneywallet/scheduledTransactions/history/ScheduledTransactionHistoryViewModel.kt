package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.lifecycle.ViewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import java.text.DateFormat
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduledTransactionHistoryViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _scheduleIdFlow = MutableStateFlow(emptyGuid())

    val uiData = _scheduleIdFlow
        .filterNotNull()
        .flatMapLatest {
            val factory = database.historyScheduledTransactionDao.getHistory(it)
                .asPagingSourceFactory()
            val config = PagingConfig(
                enablePlaceholders = true,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            Pager(config = config, pagingSourceFactory = factory).flow
        }
        .map {
            val dateTimeFormatter = DateFormat.getDateTimeInstance()
            val dateFormatter = DateFormat.getDateInstance()
            it.map { x -> x.toUiModel(dateFormatter, dateTimeFormatter, memoProcessor) }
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
