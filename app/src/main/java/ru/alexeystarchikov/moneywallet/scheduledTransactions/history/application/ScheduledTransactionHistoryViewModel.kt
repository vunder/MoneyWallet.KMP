package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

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
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils.toUiModel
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
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(config = config, pagingSourceFactory = factory).flow
        }
        .map {
            val dateTimeFormatter = DateFormat.getDateTimeInstance()
            val dateFormatter = DateFormat.getDateInstance()
            it.map { x -> x.toUiModel(dateFormatter, dateTimeFormatter, memoProcessor) }
        }

    fun setScheduleId(id: UUID) = _scheduleIdFlow.update { id }
}
