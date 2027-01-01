package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.map
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils.toUiModel
import kotlin.uuid.Uuid

internal class HistoryRowMapper(
    private val database: IMoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) {
    private val previousCache = mutableMapOf<Uuid, HistoryItemModel?>()

    suspend fun map(
        item: ScheduleHistoryDetails,
        amountFormatter: (BigDecimal, Currency) -> String,
        dateFormatter: DateTimeFormat<LocalDate>,
        dateTimeFormatter: DateTimeFormat<LocalDateTime>
    ): HistoryRowModel {
        val current = item.toUiModel(
            amountFormatter,
            dateFormatter,
            dateTimeFormatter,
            memoProcessor
        )
        val previous = item.previousHistoryId
            ?.let { previousId ->
                previousCache.getOrPut(previousId) {
                    database.historyScheduledTransactionDao.getHistoryItem(previousId)
                        ?.toUiModel(
                            amountFormatter,
                            dateFormatter,
                            dateTimeFormatter,
                            memoProcessor
                        )
                }
            }

        return HistoryRowModel(current = current, previous = previous?.comparableWith(item))
    }

    /** An edit and execute stores its memo with the templates expanded for the due date. */
    private suspend fun HistoryItemModel.comparableWith(item: ScheduleHistoryDetails): HistoryItemModel {
        val dueDate = item.dueDate
        return if (item.schedule.editMode == ScheduleEditHistory.EditAndExecute && dueDate != null)
            copy(comparedMemo = memoProcessor.processTemplates(comparedMemo, dueDate))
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

    private val historyFlow = _scheduleIdFlow
        .map { it.toUUID() }
        .filter { it.isNotEmpty() }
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

    val uiData = combine(
        historyFlow,
        transactionPreferences.preserveDecimalsFlow
    ) { history, preserveDecimals ->
        history to preserveDecimals
    }
        .map { (history, preserveDecimals) ->
            val dateTimeFormatter = LocalDateTime.Format {
                day()
                char(' ')
                monthName(MonthNames(platform.getShortMonthNames()))
                char(' ')
                year()
                char(' ')
                hour()
                char(':')
                minute()
                char(':')
                second()
            }
            val dateFormatter = LocalDate.Format {
                day()
                char(' ')
                monthName(MonthNames(platform.getShortMonthNames()))
                char(' ')
                year()
            }
            val amountFormatter = { amount: BigDecimal, currency: Currency ->
                amount.formatWith(
                    platform,
                    currency,
                    preserveDecimals
                )
            }
            val mapper = HistoryRowMapper(database, memoProcessor)

            history.map { x ->
                mapper.map(
                    item = x,
                    amountFormatter = amountFormatter,
                    dateFormatter = dateFormatter,
                    dateTimeFormatter = dateTimeFormatter
                )
            }
        }
        .cachedIn(viewModelScope)

    fun setId(value: Uuid) = savedStateHandle.set("scheduleId", value.asString())

    fun getTransactionId(id: Uuid, action: (Uuid) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            database.historyScheduledTransactionDao.getTransactionId(id)?.let {
                action(it)
            }
        }
}
