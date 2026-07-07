package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.map
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import androidx.paging.cachedIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils.toUiModel
import kotlin.uuid.Uuid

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
            val previousCache = mutableMapOf<Uuid, HistoryItemModel?>()

            history.map { x ->
                HistoryRowModel(
                    current = x.toUiModel(
                        amountFormatter,
                        dateFormatter,
                        dateTimeFormatter,
                        memoProcessor
                    ),
                    previous = x.previousHistoryId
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
                )
            }
        }
        .cachedIn(viewModelScope)

    fun setId(value: Uuid) = savedStateHandle.set("scheduleId", value.asString())

    fun getTransactionId(id: Uuid, action: (Uuid) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            database.historyScheduledTransactionDao.getTransactionId(id).firstOrNull()
                ?.let {
                    action(it)
                }
        }
}
