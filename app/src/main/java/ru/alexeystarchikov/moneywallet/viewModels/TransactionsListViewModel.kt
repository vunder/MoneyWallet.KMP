package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val preferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    private val _reviewTypeFlow = MutableSharedFlow<ReviewType>(1)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")

    val reviewType = _reviewTypeFlow.asSharedFlow()
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)
    val hasAnyFiltering = combine(filter, _searchPattern) { filter, pattern ->
        filter.isNotNone || pattern.isNotBlank()
    }

    fun getTransactions() = getCommonParameters()
        .flatMapLatest {
            val factory = database.transactionDao.getReviewTransactions(
                it.first,
                it.second,
                it.third,
                preferenceAccessor.yearlyDashboardValuesMonth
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

    fun getFilterPanelText() = getCommonParameters()
        .filter { it.second.isNotBlank() || it.third.isNotNone }
        .flatMapLatest {
            combine(
                database.currencyRepo.mainCurrency,
                database.transactionDao.getReviewSum(
                    it.first,
                    it.second,
                    it.third,
                    preferenceAccessor.yearlyDashboardValuesMonth
                ),
                database.transactionDao.getReviewCount(
                    it.first,
                    it.second,
                    it.third,
                    preferenceAccessor.yearlyDashboardValuesMonth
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

    fun hasSearchPattern() = _searchPattern.value.isNotBlank()
    fun getSearchPattern() = _searchPattern.value
    fun hasAnyFilter() = hasSearchPattern() || filter.value.isNotNone

    private fun getCommonParameters() = combine(
        _reviewTypeFlow,
        _searchPattern,
        filter
    ) { reviewType, pattern, filter -> Triple(reviewType, pattern, filter) }
}
