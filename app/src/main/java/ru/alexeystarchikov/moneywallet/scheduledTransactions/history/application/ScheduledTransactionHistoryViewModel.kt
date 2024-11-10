package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.map
import com.benasher44.uuid.Uuid
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils.toUiModel
import java.text.DateFormat
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduledTransactionHistoryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _scheduleIdFlow =
        savedStateHandle.getStateFlow("scheduleId", emptyGuid().asString())

    val uiData = _scheduleIdFlow
        .map { it.toUUID() }
        .filter { it.isNotEmpty() }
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

    fun setId(value: Uuid) = savedStateHandle.set("scheduleId", value.asString())

    fun getTransactionId(id: String, action: (Uuid) -> Unit) =
        viewModelScope.launch {
            database.historyScheduledTransactionDao.getTransactionId(id)?.let { action(it) }
        }
}
