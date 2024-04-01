package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.getId
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val applicationPrefsAccessor: ApplicationPreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _reviewTypeFlow = MutableSharedFlow<ReviewType>(1)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")
    private val _selectedIds = savedStateHandle.getStateFlow("selected_ids", emptyList<String>())

    val reviewType = _reviewTypeFlow.asSharedFlow()
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)
    val hasAnyFiltering = combine(filter, _searchPattern) { filter, pattern ->
        filter.isNotNone || pattern.isNotBlank()
    }

    private val commonParameters = combine(
        _reviewTypeFlow,
        _searchPattern,
        filter
    ) { reviewType, pattern, filter -> Triple(reviewType, pattern, filter) }

    val transactions = commonParameters
        .flatMapLatest {
            val factory = database.transactionDao.getReviewTransactions(
                it.first,
                it.second,
                it.third,
                applicationPrefsAccessor.yearlyDashboardValuesMonth
            )
            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
        }
        .map { list ->
            val dateFormat = SimpleDateFormat(
                transactionPrefsAccessor.dateFormat,
                Locale.getDefault()
            )
            val timeFormat = SimpleDateFormat(
                transactionPrefsAccessor.timeFormat,
                Locale.getDefault()
            )
            val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
            val timeProvider: ((Date) -> String) =
                if (transactionPrefsAccessor.showTime) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }
            val currentYear = DateTimeHelper.year
            val yearProvider: ((Date) -> Int?) = {
                val yearValue = it.getDateYear()
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }

            list.map {
                TransactionUiModel.from(
                    it,
                    yearProvider,
                    dateProvider,
                    timeProvider,
                    memoProcessor
                )
            }
        }

    fun getTransactionsOld() = commonParameters
        .flatMapLatest {
            val factory = database.transactionDao.getReviewTransactionsOld(
                it.first,
                it.second,
                it.third,
                applicationPrefsAccessor.yearlyDashboardValuesMonth
            )
            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
        }

    val selectedAmountText = combine(
        database.currencyRepo.mainCurrency,
        _selectedIds
    ) { currency, ids ->
        val amount = database.transactionDao.sumTransactions(ids.map { it.toUUID() })
        currency.amountToText(amount)
    }

    val filterPanelText = commonParameters
        .filter { it.second.isNotBlank() || it.third.isNotNone }
        .flatMapLatest {
            combine(
                database.currencyRepo.mainCurrency,
                database.transactionDao.getReviewSum(
                    it.first,
                    it.second,
                    it.third,
                    applicationPrefsAccessor.yearlyDashboardValuesMonth
                ),
                database.transactionDao.getReviewCount(
                    it.first,
                    it.second,
                    it.third,
                    applicationPrefsAccessor.yearlyDashboardValuesMonth
                )
            ) { currency, amount, count ->
                currency.amountToText(amount) to count
            }
        }

    fun getFilterPanelTextOld() = commonParameters
        .filter { it.second.isNotBlank() || it.third.isNotNone }
        .flatMapLatest {
            combine(
                database.currencyRepo.mainCurrency,
                database.transactionDao.getReviewSum(
                    it.first,
                    it.second,
                    it.third,
                    applicationPrefsAccessor.yearlyDashboardValuesMonth
                ),
                database.transactionDao.getReviewCount(
                    it.first,
                    it.second,
                    it.third,
                    applicationPrefsAccessor.yearlyDashboardValuesMonth
                )
            ) { currency, amount, count ->
                currency.amountToText(amount) to count
            }
        }

    fun setReviewType(value: ReviewType) = viewModelScope.launch {
        _reviewTypeFlow.emit(value)
        savedStateHandle["review"] = value
    }

    fun setSearchPattern(value: String) {
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        savedStateHandle["filter"] = value
    }

    fun resetFilters() {
        setSearchPattern("")
        setFilter(TransactionFilterModeEnum.None)
    }

    fun setSelectedIds(value: List<UUID>) {
        savedStateHandle["selected_ids"] = value.map { it.asString() }
    }

    fun hasSearchPattern() = _searchPattern.value.isNotBlank()
    fun getSearchPattern() = _searchPattern.value
    fun hasAnyFilter() = hasSearchPattern() || filter.value.isNotNone

    val hasFilter = combine(_searchPattern, filter) { s, f ->
        s.isNotBlank() || f != TransactionFilterModeEnum.None
    }
}
