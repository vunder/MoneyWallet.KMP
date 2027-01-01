package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.map
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryFormats
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistorySummary
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ScheduleHistoryUiState
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.SeriesProgress
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.withYears
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils.toUiModel

internal class HistoryRowMapper(
    private val database: IMoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) {
    private val previousCache = mutableMapOf<Uuid, HistoryItemModel?>()

    suspend fun map(item: ScheduleHistoryDetails, formats: HistoryFormats): HistoryRowModel {
        val current = item.toUiModel(formats)
        val previous = item.previousHistoryId
            ?.let { previousId ->
                previousCache.getOrPut(previousId) {
                    database.historyScheduledTransactionDao.getHistoryItem(previousId)
                        ?.toUiModel(formats)
                }
            }

        return HistoryRowModel(current = current, previous = previous?.comparableWith(item))
    }

    /** An edit and execute stores its memo with the templates expanded for the due date. */
    private suspend fun HistoryItemModel.comparableWith(item: ScheduleHistoryDetails): HistoryItemModel {
        val dueDate = item.dueDate
        return if (item.schedule.editMode == ScheduleEditHistory.EditAndExecute && dueDate != null)
            copy(memo = memoProcessor.processTemplates(memo, dueDate))
        else
            this
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduledTransactionHistoryViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: IMoneyWalletDatabase,
    private val memoProcessor: MemoProcessor,
    private val platform: Platform,
    transactionPreferences: TransactionPreferenceAccessor
) : ViewModel() {
    private val _scheduleIdFlow =
        savedStateHandle.getStateFlow("scheduleId", emptyGuid().asString())

    private val scheduleId = _scheduleIdFlow
        .map { it.toUUID() }
        .filter { it.isNotEmpty() }

    private val formats = transactionPreferences.preserveDecimalsFlow.map { preserveDecimals ->
        HistoryFormats(platform.getShortMonthNames()) { amount, currency ->
            amount.formatWith(platform, currency, preserveDecimals)
        }
    }

    private val historyFlow = scheduleId
        .flatMapLatest {
            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(
                config = config,
                pagingSourceFactory = { database.historyScheduledTransactionDao.getHistory(it) }
            ).flow
        }
        // The same page is mapped again when the formats change, and a page that is not cached can be read only once
        .cachedIn(viewModelScope)

    val uiData = combine(historyFlow, formats) { history, formats ->
        val mapper = HistoryRowMapper(database, memoProcessor)
        history.map { mapper.map(it, formats) }.withYears()
    }
        .cachedIn(viewModelScope)

    /** What is shown about the schedule itself */
    val summarySource = combine(
        scheduleId.flatMapLatest { database.scheduledTransactionDao.getScheduleDetails(it) },
        formats
    ) { details, formats -> ScheduleHistoryUiState(details?.toSummary(formats)) }

    /** Null until it is loaded */
    val summary = summarySource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun ScheduleDetails.toSummary(formats: HistoryFormats) = HistorySummary(
        schedule = ScheduleUiModel.from(
            details = this,
            amountText = formats.amount(transaction.amount, currency),
            yearProvider = { null },
            dateProvider = { formats.date(it.date) },
            // Not shown here
            overdueProvider = { ScheduleOverdue.Today },
            memoProcessor = memoProcessor,
            hasMemo = false
        ),
        progress = transaction.repeatCount?.takeIf { transaction.type.isRepeatable() }?.let {
            SeriesProgress(passed = transaction.payedCount.coerceAtMost(it), total = it)
        }
    )

    fun setId(value: Uuid) = savedStateHandle.set("scheduleId", value.asString())

    fun getTransactionId(id: Uuid, action: (Uuid) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            database.historyScheduledTransactionDao.getTransactionId(id)?.let {
                action(it)
            }
        }
}
