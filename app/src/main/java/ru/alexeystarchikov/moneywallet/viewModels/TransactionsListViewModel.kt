package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import javax.inject.Inject

@HiltViewModel
class TransactionsListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _reviewTypeFlow = MutableSharedFlow<ReviewType>(1)
    private val _searchPatternFlow = MutableStateFlow("")
    private val _filterFlow = MutableStateFlow(TransactionFilterModeEnum.None)

    val searchPattern = savedStateHandle.getStateFlow("search", "")
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)

    fun getTransactions() = getCommonParameters()
        .map {
            database.transactionDao.getReviewTransactions(
                it.first,
                it.second,
                it.third
            )
        }

    fun getFilterPanelText() = getCommonParameters()
        .filter { it.second.isNotBlank() || it.third.isNotNone }
        .flatMapMerge {
            combine(
                database.currencyRepo.mainCurrency,
                database.transactionDao.getReviewSum(it.first, it.second, it.third),
                database.transactionDao.getReviewCount(it.first, it.second, it.third)
            ) { currency, amount, count ->
                currency.amountToText(amount) to count
            }
        }

    fun setReviewType(value: ReviewType) = viewModelScope.launch {
        _reviewTypeFlow.emit(value)
        savedStateHandle["review"] = value
    }

    fun setSearchPattern(value: String) {
        _searchPatternFlow.update { value }
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        _filterFlow.update { value }
        savedStateHandle["filter"] = value
    }

    fun resetFilters() {
        setSearchPattern("")
        setFilter(TransactionFilterModeEnum.None)
    }

    fun hasAnyFilter() = _searchPatternFlow.value.isNotBlank() || _filterFlow.value.isNotNone

    private fun getCommonParameters() = combine(
        _reviewTypeFlow,
        _searchPatternFlow,
        _filterFlow
    ) { reviewType, pattern, filter -> Triple(reviewType, pattern, filter) }
}
